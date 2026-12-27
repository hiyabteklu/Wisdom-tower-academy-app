package com.wisdomtower.academy.ui.bread3d

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.ui.lab.LabColors
import kotlin.math.abs

internal const val SUPPLY_VOLTS = 9.0
private val PLUS = Hole.Rail(RailId.TOP_PLUS, 1)
private val MINUS = Hole.Rail(RailId.TOP_MINUS, 1)

private class Tool(val label: String, val type: String, val ohms: Double = 0.0)

private val TOOLS = listOf(
    Tool("Wire", "wire"), Tool("220\u03a9", "resistor", 220.0), Tool("470\u03a9", "resistor", 470.0),
    Tool("1k\u03a9", "resistor", 1000.0), Tool("10k\u03a9", "resistor", 10000.0),
    Tool("LED", "led"), Tool("Button", "push_switch"), Tool("Remove", "erase")
)

private val GOALS = listOf(
    "Light an LED safely (5 to 20 mA) using a resistor.",
    "Make a button switch an LED on only while pressed.",
    "Light two LEDs in series.",
    "Light two LEDs in parallel, each with its own path."
)

internal class Solved(
    val current: Map<String, Double>,
    val overloaded: Set<String>,
    val short: Boolean,
    val node: (Hole) -> String
)

/** DC nodal solver for this slice: resistors, buttons and LEDs on a 9 V supply. */
internal fun solveBread(board: BreadBoard, power: Boolean, pressed: Boolean, burnt: Set<String>): Solved {
    val parent = HashMap<String, String>()
    fun find(k: String): String {
        var c = k
        while (true) c = parent[c] ?: return c
    }
    board.jumpers.forEach {
        val a = find(it.from.stripKey())
        val b = find(it.to.stripKey())
        if (a != b) parent[a] = b
    }
    val node: (Hole) -> String = { find(it.stripKey()) }
    val plus = node(PLUS)
    val minus = node(MINUS)
    if (!power || plus == minus) return Solved(emptyMap(), emptySet(), power && plus == minus, node)

    val free = board.parts.flatMap { p -> p.holes.map(node) }.distinct().filter { it != plus && it != minus }
    val at = free.withIndex().associate { it.value to it.index }
    val on = HashSet<String>()
    var volts = DoubleArray(free.size)
    fun v(n: String) = if (n == plus) SUPPLY_VOLTS else if (n == minus) 0.0 else volts[at.getValue(n)]

    repeat(40) {
        val size = free.size
        val m = Array(size) { r -> DoubleArray(size + 1).also { it[r] = 1e-9 } }
        fun stamp(a: String, b: String, g: Double, source: Double) {
            for ((x, y, s) in listOf(Triple(a, b, source), Triple(b, a, -source))) {
                val r = at[x] ?: continue
                m[r][r] += g
                m[r][size] += s
                val c = at[y]
                if (c != null) m[r][c] -= g else m[r][size] += g * v(y)
            }
        }
        board.parts.forEach { p ->
            if (p.id in burnt) return@forEach
            val a = node(p.holes[0])
            val b = node(p.holes[1])
            when (p.type) {
                "resistor" -> stamp(a, b, 1.0 / (p.params["r"] ?: 470.0), 0.0)
                "push_switch" -> stamp(a, b, if (pressed) 20.0 else 1e-9, 0.0)
                "led" -> if (p.id in on) stamp(a, b, 1.0 / 15, 2.0 / 15) else stamp(a, b, 1e-9, 0.0)
            }
        }
        for (i in 0 until size) {
            var best = i
            for (r in i + 1 until size) if (abs(m[r][i]) > abs(m[best][i])) best = r
            val swap = m[i]; m[i] = m[best]; m[best] = swap
            for (r in 0 until size) if (r != i && m[r][i] != 0.0) {
                val f = m[r][i] / m[i][i]
                for (c in i..size) m[r][c] -= f * m[i][c]
            }
        }
        volts = DoubleArray(size) { m[it][size] / m[it][it] }
        var changed = false
        for (p in board.parts) {
            if (p.type != "led" || p.id in burnt) continue
            val drop = v(node(p.holes[0])) - v(node(p.holes[1]))
            if (p.id !in on && drop > 2.0) { on.add(p.id); changed = true }
            else if (p.id in on && drop < 2.0) { on.remove(p.id); changed = true }
            if (changed) break
        }
        if (!changed) {
            val current = HashMap<String, Double>()
            val over = HashSet<String>()
            board.parts.filter { it.id !in burnt }.forEach { p ->
                val d = v(node(p.holes[0])) - v(node(p.holes[1]))
                if (p.type == "led" && p.id in on) {
                    current[p.id] = (d - 2.0) / 15
                    if ((d - 2.0) / 15 > 0.030) over.add(p.id)
                }
                if (p.type == "resistor" && d * d / (p.params["r"] ?: 470.0) > 0.25) over.add(p.id)
            }
            return Solved(current, over, false, node)
        }
    }
    return Solved(emptyMap(), emptySet(), false, node)
}

private fun passed(goal: Int, board: BreadBoard, burnt: Set<String>): Boolean {
    val up = solveBread(board, true, false, burnt)
    val down = solveBread(board, true, true, burnt)
    if (up.short || down.short || up.overloaded.isNotEmpty() || down.overloaded.isNotEmpty()) return false
    val leds = board.parts.filter { it.type == "led" }
    fun lit(s: Solved, p: PlacedPart) = (s.current[p.id] ?: 0.0) > 0.001
    val on = leds.filter { lit(up, it) }
    val series = on.any { a -> on.any { b -> a !== b && up.node(a.holes[1]) == up.node(b.holes[0]) } }
    return when (goal) {
        0 -> on.any { (up.current[it.id] ?: 0.0) in 0.005..0.020 }
        1 -> leds.any { !lit(up, it) && lit(down, it) }
        2 -> series
        else -> on.size >= 2 && !series && on.map { up.node(it.holes[0]) }.distinct().size >= 2
    }
}

/** The playable breadboard: tap two holes to place the chosen part. */
@Composable
fun BreadGame() {
    var board by remember { mutableStateOf(BreadBoard()) }
    var tool by remember { mutableStateOf(TOOLS[0]) }
    var first by remember { mutableStateOf<Hole?>(null) }
    var power by remember { mutableStateOf(false) }
    var burnt by remember { mutableStateOf(emptySet<String>()) }
    var goal by remember { mutableIntStateOf(0) }
    var next by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val solved = solveBread(board, power, pressed, burnt)
    LaunchedEffect(solved.overloaded) { if (solved.overloaded.isNotEmpty()) burnt = burnt + solved.overloaded }
    val done = power && passed(goal, board, burnt)

    fun tap(hole: Hole) {
        note = ""
        if (tool.type == "erase") {
            val part = board.parts.firstOrNull { hole in it.holes }
            board = if (part != null) board.remove(part.id)
            else board.copy(jumpers = board.jumpers.filterNot { it.from == hole || it.to == hole })
            return
        }
        if (hole == PLUS || hole == MINUS || !board.isFree(hole)) {
            note = "That hole is taken."
            return
        }
        val start = first
        if (start == null) { first = hole; return }
        first = null
        if (start == hole) return
        val placed = if (tool.type == "wire") board.connect(start, hole)
        else board.place(PlacedPart("p${next++}", tool.type, listOf(start, hole), if (tool.ohms > 0) mapOf("r" to tool.ohms) else emptyMap()))
        if (placed != null) board = placed
    }

    val scene = breadScene(board, solved, first, burnt, pressed, power)
    val status = when {
        solved.short -> "Short circuit! The supply rails are joined."
        burnt.isNotEmpty() -> "A part burned out. Remove it and check your resistor."
        note.isNotEmpty() -> note
        first != null -> if (tool.type == "led") "Now tap the hole for the short leg (\u2212)." else "Now tap the second hole."
        done -> "\u2713 Challenge passed!"
        tool.type == "led" -> "Tap the hole for the long leg (+) first."
        else -> solved.current.values.maxOrNull()?.let { "LED current: %.1f mA".format(it * 1000) } ?: "Rails: red is +9 V, blue is 0 V."
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        OutlinedButton(onClick = { goal = (goal + 1) % GOALS.size }, modifier = Modifier.fillMaxWidth()) {
            Text("${goal + 1}/${GOALS.size}  ${GOALS[goal]}  \u203a", color = LabColors.title, fontSize = 12.sp)
        }
        AndroidView(
            factory = { BreadGameView(it) },
            update = { it.onHole = ::tap; it.show(scene) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Text(status, color = LabColors.title, fontSize = 13.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TOOLS.forEach { t ->
                if (t === tool) Button(onClick = {}) { Text(t.label) }
                else OutlinedButton(onClick = { tool = t; first = null }) { Text(t.label, color = LabColors.title) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { power = !power }) { Text(if (power) "Power ON" else "Power OFF") }
            Button(onClick = {}, interactionSource = press) { Text("Hold to press") }
            OutlinedButton(onClick = { board = BreadBoard(); burnt = emptySet(); first = null; power = false }) {
                Text("Clear", color = LabColors.title)
            }
        }
    }
}
