package com.wisdomtower.academy.ui.bread3d

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import android.opengl.Matrix
import com.wisdomtower.academy.ui.lab.LabChrome
import com.wisdomtower.academy.ui.labgames.GlbMesh
import com.wisdomtower.academy.ui.labgames.readGlb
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.ui.lab.LabColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val PLUS = Hole.Rail(RailId.TOP_PLUS, 1)
private val MINUS = Hole.Rail(RailId.TOP_MINUS, 1)
private const val SAMPLES = 400

internal class Solved(val current: Map<String, Double>)

private class Tool(val label: String, val type: String, val params: Map<String, Double> = emptyMap()) {
    val pins get() = when (type) { "npn" -> 3; "probe1", "probe2", "remove", "pick" -> 1; else -> 2 }
}

private val TOOLS = listOf(
    Tool("Wire", "wire"), Tool("Pick up", "pick"), Tool("Remove", "remove"),
    Tool("CH1 probe", "probe1"), Tool("CH2 probe", "probe2"),
    Tool("220\u03a9", "resistor", mapOf("r" to 220.0)), Tool("470\u03a9", "resistor", mapOf("r" to 470.0)),
    Tool("1k\u03a9", "resistor", mapOf("r" to 1000.0)), Tool("10k\u03a9", "resistor", mapOf("r" to 10000.0)),
    Tool("100nF", "capacitor", mapOf("c" to 1e-7)), Tool("100\u00b5F", "capacitor", mapOf("c" to 1e-4, "pol" to 1.0)),
    Tool("LED", "led"), Tool("Diode", "diode"), Tool("NPN", "npn", mapOf("beta" to 100.0)), Tool("Button", "push_switch")
)

private val SOURCES = listOf("dc_source" to "DC 9 V", "ac_source" to "Sine", "square_source" to "Square", "triangle_source" to "Triangle")
private val FREQS = listOf(1.0, 10.0, 100.0, 1000.0, 5000.0, 10000.0)
private val AMPS = listOf(2.0, 5.0)

private class Trace(val v: FloatArray) {
    private val real = v.filter { !it.isNaN() }
    val on = real.isNotEmpty()
    val min = real.minOrNull() ?: 0f
    val max = real.maxOrNull() ?: 0f
    val avg = if (on) real.average().toFloat() else 0f
    val pp = max - min
}

private class Frame(
    val ledMa: Map<String, Double> = emptyMap(),
    val burnt: Set<String> = emptySet(),
    val ch1: FloatArray = FloatArray(SAMPLES) { Float.NaN },
    val ch2: FloatArray = FloatArray(SAMPLES) { Float.NaN },
    val failed: Boolean = false
)

private fun roots(board: BreadBoard): (Hole) -> String {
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
    return { find(it.stripKey()) }
}

private class Kind(val label: String, val type: String, val span: Int, val params: Map<String, Double> = emptyMap())

private val KIT = listOf(
    Kind("470\u03a9", "resistor", 4, mapOf("r" to 470.0)), Kind("10k", "resistor", 4, mapOf("r" to 10000.0)),
    Kind("LED", "led", 1), Kind("Diode", "diode", 4), Kind("100\u00b5F", "capacitor", 2, mapOf("c" to 1e-4, "pol" to 1.0)),
    Kind("100nF", "capacitor", 2, mapOf("c" to 1e-7)), Kind("10nF", "capacitor", 2, mapOf("c" to 1e-8)),
    Kind("10mH", "inductor", 3, mapOf("l" to 0.01)), Kind("NPN", "npn", 1, mapOf("beta" to 100.0)),
    Kind("7805", "reg_7805", 1), Kind("Button", "push_switch", 2), Kind("CH1", "probe1", 0), Kind("CH2", "probe2", 0)
)
private val OHMS = listOf(220.0, 470.0, 1000.0, 10000.0, 47000.0)
private val FILES = listOf("led", "resistor_axial", "resistor_axial_blue", "capacitor_electrolytic", "capacitor_ceramic",
    "capacitor_film", "inductor_radial", "diode_switching", "to92", "to220", "push_button")

private fun fileFor(p: PlacedPart) = when (p.type) {
    "resistor" -> if ((p.params["r"] ?: 0.0) >= 10000) "resistor_axial_blue" else "resistor_axial"
    "capacitor" -> if (p.params["pol"] == 1.0) "capacitor_electrolytic" else if ((p.params["c"] ?: 0.0) > 5e-8) "capacitor_film" else "capacitor_ceramic"
    "led" -> "led"
    "diode" -> "diode_switching"
    "inductor" -> "inductor_radial"
    "npn" -> "to92"
    "reg_7805" -> "to220"
    else -> "push_button"
}

private fun moved(h: Hole, n: Int): Hole = when (h) {
    is Hole.Main -> Hole.Main(h.row, h.column + n)
    is Hole.Rail -> Hole.Rail(h.rail, h.column + n)
}

private fun holesFor(kind: Kind, at: Hole): List<Hole> {
    val offsets = if (kind.type == "npn" || kind.type == "reg_7805") listOf(0, 1, 2) else listOf(0, kind.span)
    val start = moved(at, minOf(0, BREAD_COLUMNS - offsets.last() - at.column))
    return offsets.map { moved(start, it) }
}

private fun nameOf(h: Hole) = when (h) {
    is Hole.Main -> "${h.row}${h.column}"
    is Hole.Rail -> (if (h.rail.name.endsWith("PLUS")) "+ rail " else "\u2212 rail ") + h.column
}

/** Puts the real GLB model on its holes. Leads are added so both ends reach the board. */
private fun modelFor(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean, leads: MutableList<Item>): Model {
    val low = FloatArray(3) { Float.MAX_VALUE }
    val high = FloatArray(3) { -Float.MAX_VALUE }
    meshes.forEach { m ->
        for (i in m.data.indices step 8) for (c in 0..2) {
            low[c] = minOf(low[c], m.data[i + c])
            high[c] = maxOf(high[c], m.data[i + c])
        }
    }
    val ex = high[0] - low[0]
    val ey = high[1] - low[1]
    val ez = high[2] - low[2]
    val first = part.holes.first().position()
    val last = part.holes.last().position()
    val dx = last.x - first.x
    val dz = last.z - first.z
    val gap = kotlin.math.hypot(dx, dz)
    val long = maxOf(ex, ez, 1e-6f)
    val lying = long > ey * 1.2f && part.type != "push_switch"
    val scale = when {
        lying -> gap.coerceIn(2.5f, 5f) / long
        part.type == "push_switch" -> 2.4f / long
        else -> (if (part.type == "reg_7805") 4.5f else 3.2f) / maxOf(ey, 1e-6f)
    }
    val lift = if (lying) 0.15f else if (part.type == "push_switch" && pressed) -0.55f else -0.35f
    val cx = (first.x + last.x) / 2
    val cz = (first.z + last.z) / 2
    val yaw = Math.toDegrees(kotlin.math.atan2(-dz.toDouble(), dx.toDouble())).toFloat() + if (ez > ex) 90f else 0f
    val matrix = FloatArray(16)
    Matrix.setIdentityM(matrix, 0)
    Matrix.translateM(matrix, 0, cx, lift, cz)
    Matrix.rotateM(matrix, 0, yaw, 0f, 1f, 0f)
    Matrix.scaleM(matrix, 0, scale, scale, scale)
    Matrix.translateM(matrix, 0, -(low[0] + high[0]) / 2, -low[1], -(low[2] + high[2]) / 2)
    val reach = minOf(long * scale / 2, gap / 2)
    part.holes.forEachIndexed { i, hole ->
        val p = hole.position()
        val t = if (part.holes.size == 1 || gap == 0f) 0f else i.toFloat() / (part.holes.size - 1) * 2 - 1
        val endX = cx + dx / maxOf(gap, 1e-3f) * reach * t
        val endZ = cz + dz / maxOf(gap, 1e-3f) * reach * t
        leads.add(leadItem(p.x, 0f, p.z, endX, if (lying) lift + ey * scale / 2 else 0.5f, endZ))
    }
    return Model(meshes, matrix, glow)
}

private val RECIPES = """
The first hole you drop on is shown in brackets. Red rail is +, blue is \u2212.

1. LED light: wire + to a5. 470\u03a9 [b5]. LED [c9]. Wire a10 to \u2212. Power on.

2. Button light: wire + to a3. Button [b3]. 470\u03a9 [c5]. LED [d9]. Wire a10 to \u2212. Hold button.

3. Fade-out light: build 2, add 100\u00b5F [e5], wire a7 to \u2212. Press and release.

4. Transistor switch: wire + to a2. 470\u03a9 [b2]. LED [c6]. Wire a7 to a10. NPN [d10]. Wire a12 to \u2212. 470\u03a9 [e11], tap it until 10k. Button [d15]. Wire a17 to +. Hold button.

5. Rectifier (Sine): wire + to a5. Diode [b5]. 10k [c9]. Wire a13 to \u2212. CH1 on column 5, CH2 on column 9. Add 100\u00b5F [d9] and wire a11 to \u2212 to smooth it.

6. Low-pass filter (Sine): wire + to a5. 470\u03a9 [b5], tap to 1k. 100nF [c9]. Wire a11 to \u2212. CH1 column 5, CH2 column 9. Raise the frequency.

7. LC resonance (Sine): wire + to a5. 1k [b5]. 10mH [c9]. 100nF [d12]. Wire a14 to \u2212. CH2 column 9. Try 5000 Hz: CH2 dips.

8. 5 V supply (DC): 7805 [c10]. Wire + to a10 and a11 to \u2212. 470\u03a9 [b12]. LED [c16]. Wire a17 to \u2212. CH1 column 12 reads 5 V.
""".trimIndent().replace("\\u2212", "\u2212").replace("\\u03a9", "\u03a9").replace("\\u00b5", "\u00b5")

/** Full-screen free-build bench. */
@Composable
internal fun BreadStudio(onBack: () -> Unit) {
    val context = LocalContext.current
    var board by remember { mutableStateOf(BreadBoard()) }
    var history by remember { mutableStateOf(listOf<BreadBoard>()) }
    var probe1 by remember { mutableStateOf<Hole?>(null) }
    var probe2 by remember { mutableStateOf<Hole?>(null) }
    var power by remember { mutableStateOf(false) }
    var source by remember { mutableIntStateOf(0) }
    var freq by remember { mutableIntStateOf(3) }
    var amp by remember { mutableIntStateOf(1) }
    var burnt by remember { mutableStateOf(emptySet<String>()) }
    var frame by remember { mutableStateOf(Frame()) }
    var serial by remember { mutableIntStateOf(0) }
    var scopeShown by remember { mutableStateOf(false) }
    var recipes by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("Drag a part from the tray onto a hole.") }
    var hover by remember { mutableStateOf<Hole?>(null) }
    var carried by remember { mutableStateOf<Kind?>(null) }
    var startHole by remember { mutableStateOf<Hole?>(null) }
    var view by remember { mutableStateOf<BreadGameView?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val ac = SOURCES[source].first != "dc_source"
    val library by produceState(emptyMap<String, List<GlbMesh>>()) {
        value = withContext(Dispatchers.IO) {
            FILES.mapNotNull { name ->
                runCatching {
                    name to readGlb(context.assets.open("lab_games/parts/$name.glb").use { it.readBytes() }, keepLayout = false)
                }.getOrNull()
            }.toMap()
        }
    }

    DisposableEffect(Unit) {
        LabChrome.fullScreen = true
        onDispose { LabChrome.fullScreen = false }
    }

    LaunchedEffect(board, power, source, freq, amp, pressed, burnt, probe1, probe2) {
        val kind = SOURCES[source].first
        val supply = if (kind == "dc_source") mapOf("v" to if (power) 9.0 else 0.0)
        else mapOf("amp" to if (power) AMPS[amp] else 0.0, "f" to FREQS[freq])
        val live = board.parts.filter { it.id !in burnt }.map {
            if (it.type == "push_switch") it.copy(params = mapOf("closed" to if (pressed) 1.0 else 0.0)) else it
        }
        val full = board.copy(parts = listOf(PlacedPart("src", kind, listOf(PLUS, MINUS), supply)) + live)
        val sim = withContext(Dispatchers.Default) {
            Simulator(full.toCircuit()).also { s -> previous[0]?.let { s.carryStateFrom(it) } }
        }
        val dt = if (ac) 1.0 / FREQS[freq] / 200 else 0.001
        sim.setTimeStep(dt)
        previous[0] = sim
        val node = roots(full)
        fun pinAt(h: Hole?): Pair<String, Int>? {
            if (h == null) return null
            full.parts.forEach { p -> p.holes.forEachIndexed { i, x -> if (node(x) == node(h)) return p.id to i } }
            return null
        }
        val a = pinAt(probe1)
        val b = pinAt(probe2)
        val one = FloatArray(SAMPLES) { Float.NaN }
        val two = FloatArray(SAMPLES) { Float.NaN }
        var tick = 0
        while (true) {
            val next = withContext(Dispatchers.Default) {
                val steps = if (ac) SAMPLES else 33
                val every = if (ac) 1 else 8
                val ma = HashMap<String, Double>()
                val watts = HashMap<String, Double>()
                val over = HashSet<String>()
                var ok = true
                for (s in 0 until steps) {
                    if (!sim.stepSingle()) { ok = false; break }
                    live.forEach { p ->
                        val d = sim.pinVoltage(p.id, 0) - sim.pinVoltage(p.id, 1)
                        if (p.type == "led") {
                            val i = if (d > 0) abs(sim.partCurrent(p.id)) * 1000 else 0.0
                            if (i > 40) over.add(p.id)
                            ma[p.id] = (ma[p.id] ?: 0.0) + i / steps
                        }
                        if (p.type == "resistor") watts[p.id] = (watts[p.id] ?: 0.0) + d * d / (p.params["r"] ?: 470.0) / steps
                        if (p.params["pol"] == 1.0 && d < -1.0) over.add(p.id)
                    }
                    if (tick++ % every == 0) {
                        System.arraycopy(one, 1, one, 0, SAMPLES - 1)
                        System.arraycopy(two, 1, two, 0, SAMPLES - 1)
                        one[SAMPLES - 1] = a?.let { sim.pinVoltage(it.first, it.second).toFloat() } ?: Float.NaN
                        two[SAMPLES - 1] = b?.let { sim.pinVoltage(it.first, it.second).toFloat() } ?: Float.NaN
                    }
                }
                watts.forEach { (id, w) -> if (w > 0.25) over.add(id) }
                Frame(ma, over, one.copyOf(), two.copyOf(), !ok)
            }
            frame = next
            if (next.burnt.isNotEmpty()) { burnt = burnt + next.burnt; break }
            if (next.failed) break
            delay(33)
        }
    }

    fun change(next: BreadBoard) {
        history = (history + board).takeLast(30)
        board = next
    }

    fun drop(kind: Kind, hole: Hole) {
        if (kind.type == "probe1") { probe1 = hole; return }
        if (kind.type == "probe2") { probe2 = hole; return }
        val holes = holesFor(kind, hole)
        val next = if (holes.any { it == PLUS || it == MINUS }) null
        else board.place(PlacedPart("s${serial++}", kind.type, holes, kind.params))
        if (next != null) {
            change(next)
            note = "${kind.label} in " + holes.joinToString { nameOf(it) }
        } else note = "No room there. Those holes are taken."
    }

    fun partAt(h: Hole) = board.parts.firstOrNull { h in it.holes } ?: board.parts.firstOrNull { p ->
        val a = p.holes.first().position()
        val b = p.holes.last().position()
        val t = h.position()
        kotlin.math.hypot(t.x - (a.x + b.x) / 2, t.z - (a.z + b.z) / 2) < 1.1f
    }

    fun tapPart(part: PlacedPart) {
        val next = when {
            part.type == "resistor" -> part.copy(params = mapOf("r" to OHMS[(OHMS.indexOf(part.params["r"]) + 1) % OHMS.size]))
            part.type == "led" || part.type == "diode" || part.params["pol"] == 1.0 -> part.copy(holes = part.holes.reversed())
            else -> part
        }
        change(board.copy(parts = board.parts.map { if (it.id == part.id) next else it }))
        burnt = burnt - part.id
        note = if (next.type == "resistor") "Resistor: ${next.params["r"]?.toInt()} \u03a9"
        else "${next.type}: first leg (+) in ${nameOf(next.holes[0])}"
    }

    fun release(end: Hole?, away: Boolean) {
        val start = startHole ?: return
        startHole = null
        hover = null
        if (start == probe1 && board.isFree(start)) { probe1 = if (away) null else end ?: start; return }
        if (start == probe2 && board.isFree(start)) { probe2 = if (away) null else end ?: start; return }
        val part = partAt(start)
        val wire = board.jumpers.firstOrNull { it.from == start || it.to == start }
        if (part != null) {
            val rest = board.remove(part.id)
            if (away) { change(rest); burnt = burnt - part.id; note = "Removed."; return }
            if (end == null) return
            if (end == start) { tapPart(part); return }
            val index = part.holes.indexOf(start)
            val holes = if (index >= 0) part.holes.toMutableList().also { it[index] = end }
            else holesFor(Kind("", part.type, kotlin.math.abs(part.holes.last().column - part.holes.first().column)), end)
            val next = if (holes.any { it == PLUS || it == MINUS }) null else rest.place(part.copy(holes = holes))
            if (next != null) change(next)
        } else if (wire != null) {
            val rest = board.copy(jumpers = board.jumpers - wire)
            if (away || end == start) { change(rest); note = "Wire removed."; return }
            if (end == null) return
            val other = if (wire.from == start) wire.to else wire.from
            rest.connect(other, end)?.let { change(it) }
        } else if (end != null && end != start && end != PLUS && end != MINUS) {
            board.connect(start, end)?.let { change(it); note = "Wire ${nameOf(start)} to ${nameOf(end)}" }
        }
    }

    val glows = frame.ledMa.mapValues { (it.value / 15).toFloat().coerceIn(0f, 1f) }
    val leads = ArrayList<Item>()
    val ghost = carried?.let { kind -> hover?.let { h -> if (kind.span > 0 || kind.type == "npn" || kind.type == "reg_7805") PlacedPart("ghost", kind.type, holesFor(kind, h), kind.params) else null } }
    val models = (board.parts + listOfNotNull(ghost)).mapNotNull { p ->
        library[fileFor(p)]?.let { modelFor(p, it, glows[p.id] ?: 0f, pressed, leads) }
    }
    val scene = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), hover, burnt, pressed, power) + leads +
        board.parts.filter { (glows[it.id] ?: 0f) > 0f }.map { haloItem(it.holes, glows.getValue(it.id)) } +
        (probe1?.let { probeItems(it, 0xF2C230L) } ?: emptyList()) + (probe2?.let { probeItems(it, 0x2FC4E8L) } ?: emptyList())
    val one = Trace(frame.ch1)
    val two = Trace(frame.ch2)

    if (recipes) AlertDialog(
        onDismissRequest = { recipes = false },
        confirmButton = { TextButton(onClick = { recipes = false }) { Text("Close") } },
        title = { Text("Circuits to build") },
        text = { Text(RECIPES, fontSize = 13.sp, modifier = Modifier.verticalScroll(rememberScrollState())) }
    )

    Column(Modifier.fillMaxSize().background(Color(0xFF1A1714)).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onBack) { Text("\u2190", color = Color.White) }
            Button(onClick = { power = !power }) { Text(if (power) "ON" else "OFF") }
            Button(onClick = {}, interactionSource = press) { Text("Press") }
            OutlinedButton(onClick = { source = (source + 1) % SOURCES.size }) { Text(SOURCES[source].second, color = Color.White) }
            if (ac) {
                OutlinedButton(onClick = { freq = (freq + 1) % FREQS.size }) { Text("${FREQS[freq].toInt()} Hz", color = Color.White) }
                OutlinedButton(onClick = { amp = (amp + 1) % AMPS.size }) { Text("${AMPS[amp].toInt()} V", color = Color.White) }
            }
            OutlinedButton(onClick = { scopeShown = !scopeShown }) { Text("Scope", color = Color.White) }
            OutlinedButton(onClick = { recipes = true }) { Text("Circuits", color = Color.White) }
            OutlinedButton(onClick = { history.lastOrNull()?.let { board = it; history = history.dropLast(1); burnt = emptySet() } }) { Text("Undo", color = Color.White) }
            OutlinedButton(onClick = { change(BreadBoard()); burnt = emptySet(); probe1 = null; probe2 = null }) { Text("Clear", color = Color.White) }
        }
        if (scopeShown) {
            val span = maxOf(kotlin.math.abs(one.min), kotlin.math.abs(one.max), kotlin.math.abs(two.min), kotlin.math.abs(two.max), 1f)
            Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                drawRect(Color(0xFF06140F))
                for (i in 1..9) drawLine(Color(0x2200FFAA), Offset(size.width * i / 10, 0f), Offset(size.width * i / 10, size.height))
                listOf(frame.ch1 to Color(0xFFFFD54A), frame.ch2 to Color(0xFF4FC3F7)).forEach { (data, color) ->
                    fun point(i: Int) = Offset(size.width * i / (SAMPLES - 1), size.height / 2 * (1 - data[i] / (span * 1.1f)))
                    for (i in 1 until SAMPLES) if (!data[i].isNaN() && !data[i - 1].isNaN()) drawLine(color, point(i - 1), point(i), 2.dp.toPx())
                }
            }
            Text("CH1 %.2f Vpp %.2f Vdc   CH2 %.2f Vpp %.2f Vdc".format(one.pp, one.avg, two.pp, two.avg), color = Color.LightGray, fontSize = 10.sp)
        }
        AndroidView(
            factory = { BreadGameView(it).also { made -> view = made } },
            update = {
                it.onDown = { h ->
                    val used = partAt(h) != null || !board.isFree(h) || h == probe1 || h == probe2 || (h != PLUS && h != MINUS)
                    if (used) { startHole = h; hover = h; note = nameOf(h) }
                    used
                }
                it.onDrag = { h -> hover = h; if (h != null) note = nameOf(h) }
                it.onUp = ::release
                it.show(scene, models)
            },
            modifier = Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { origin = it.positionInWindow() }
        )
        Text(if (frame.failed) "Cannot solve: check for a short." else if (burnt.isNotEmpty()) "A part burned out. Drag it away." else note,
            color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
        KIT.chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { kind ->
                    var spot by remember { mutableStateOf(Offset.Zero) }
                    Box(
                        Modifier.weight(1f).height(40.dp).background(Color(0xFF2C313A), RoundedCornerShape(8.dp))
                            .onGloballyPositioned { spot = it.positionInWindow() }
                            .pointerInput(kind.label) {
                                detectDragGestures(
                                    onDragStart = { carried = kind; note = "Drop ${kind.label} on a hole" },
                                    onDragEnd = { hover?.let { drop(kind, it) }; carried = null; hover = null },
                                    onDragCancel = { carried = null; hover = null }
                                ) { touch, _ ->
                                    touch.consume()
                                    // Aim a little above the finger so the hole stays visible.
                                    val at = spot + touch.position - origin - Offset(0f, 48.dp.toPx())
                                    hover = view?.holeAt(at.x, at.y)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(kind.label, color = Color.White, fontSize = 11.sp) }
                }
                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
