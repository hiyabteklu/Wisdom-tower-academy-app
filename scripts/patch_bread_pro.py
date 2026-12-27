#!/usr/bin/env python3
"""Breadboard game, stage 2: real solver, function generator, scope and meter, capacitors, diodes,
transistor, pick up and refit parts, hints and fault-finding challenges. Run AFTER patch_bread_game.py."""
from pathlib import Path
import sys

D = "app/src/main/java/com/wisdomtower/academy/ui/bread3d/"
GAME = Path(D + "BreadGame.kt")
VIEW = Path(D + "BreadGameView.kt")

if not GAME.exists():
    sys.exit("STOP: run patch_bread_game.py first")
view = VIEW.read_text(encoding="utf-8")
if "fun probeItems" in view:
    print("already patched")
    sys.exit(0)

MARK = "            else -> {\n                legs(P(cx, 0.4f, cz), P(cx, 0.4f, cz))\n"
if view.count(MARK) != 1:
    sys.exit("STOP: BreadGameView.kt has changed")

parts = r'''            "capacitor" -> if (part.params["pol"] == 1.0) {
                legs(P(cx - 0.2f, 0.5f, cz), P(cx + 0.2f, 0.5f, cz))
                out.add(block(cx, 1.4f, cz, 1.5f, 1.9f, 1.5f, rgb(if (dead) 0x2A2A2AL else 0x1F4FA8L), CYLINDER))
                out.add(block(cx, 2.38f, cz, 1.3f, 0.08f, 1.3f, METAL, CYLINDER))
                val side = if (b.x >= a.x) 0.72f else -0.72f
                out.add(block(cx + side, 1.4f, cz, 0.12f, 1.8f, 0.5f, rgb(0xD9DDE3L)))
            } else {
                legs(P(cx - 0.2f, 1.1f, cz), P(cx + 0.2f, 1.1f, cz))
                out.add(block(cx, 1.4f, cz, 1.3f, 1.3f, 0.6f, rgb(0xE08A2EL), SPHERE))
            }
            "diode" -> {
                val len = max(hypot(b.x - a.x, b.z - a.z), 1e-3f)
                val half = 0.65f / len
                fun along(t: Float) = P(cx + (b.x - a.x) * t, 0.8f, cz + (b.z - a.z) * t)
                legs(along(-half), along(half))
                out.add(rod(along(-half), along(half), 0.32f, rgb(0x17181BL)))
                out.add(rod(along(half * 0.45f), along(half * 0.75f), 0.34f, METAL))
            }
            "npn" -> {
                val pins = part.holes.map { top(it) }
                val mx = pins.map { it.x }.average().toFloat()
                val mz = pins.map { it.z }.average().toFloat()
                pins.forEachIndexed { i, p ->
                    val neck = P(mx + (i - 1) * 0.35f, 1.1f, mz)
                    out.add(rod(p, P(p.x, 0.5f, p.z), 0.09f, METAL))
                    out.add(rod(P(p.x, 0.5f, p.z), neck, 0.09f, METAL))
                }
                out.add(block(mx, 1.75f, mz, 1.5f, 1.4f, 1.2f, rgb(0x1A1B1EL), CYLINDER))
                out.add(block(mx, 1.75f, mz + 0.5f, 1.3f, 1.4f, 0.25f, rgb(0x2A2C31L)))
            }
'''
view = view.replace(MARK, parts + MARK)
view += r'''
/** A scope probe clipped into a hole, with its lead running off the board. */
internal fun probeItems(hole: Hole, hex: Long): List<Item> {
    val p = hole.position()
    val color = rgb(hex)
    val tip = P(p.x, 0f, p.z)
    val grip = P(p.x + 0.7f, 2.2f, p.z + 0.7f)
    val end = P(p.x + 2.2f, 4f, p.z + 2.6f)
    return listOf(rod(tip, P(p.x + 0.2f, 0.7f, p.z + 0.2f), 0.08f, METAL), rod(P(p.x + 0.2f, 0.7f, p.z + 0.2f), grip, 0.28f, color),
        rod(grip, end, 0.14f, rgb(0x202226L)))
}
'''

game = r'''package com.wisdomtower.academy.ui.bread3d

import androidx.compose.foundation.Canvas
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
private val FREQS = listOf(1.0, 10.0, 100.0, 1000.0, 10000.0)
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

private class Goal(val text: String, val help: String, val start: BreadBoard = BreadBoard(), val source: Int = 0,
    val check: (BreadBoard, Frame) -> Boolean)

private fun lit(f: Frame) = f.ledMa.values.any { it in 3.0..25.0 }
private fun has(b: BreadBoard, type: String) = b.parts.any { it.type == type }
private fun at(row: Char, col: Int) = Hole.Main(row, col)
private fun faulty(reversed: Boolean, returnWire: Boolean) = BreadBoard(
    parts = listOf(
        PlacedPart("f1", "resistor", listOf(at('b', 5), at('b', 9)), mapOf("r" to 470.0)),
        PlacedPart("f2", "led", if (reversed) listOf(at('c', 12), at('c', 9)) else listOf(at('c', 9), at('c', 12)))
    ),
    jumpers = listOf(Jumper(Hole.Rail(RailId.TOP_PLUS, 5), at('a', 5))) +
        if (returnWire) listOf(Jumper(at('a', 12), Hole.Rail(RailId.TOP_MINUS, 12))) else emptyList()
)

private val GOALS = listOf(
    Goal("Light an LED with a resistor.", "Red rail, wire, resistor, LED long leg, LED short leg, wire, blue rail.") { b, f -> lit(f) && has(b, "resistor") },
    Goal("Switch an LED with a push button.", "Put the button in series with the resistor and LED, then hold it.") { b, f -> lit(f) && has(b, "push_switch") },
    Goal("Charge a capacitor and watch it on CH1.", "10k from the red rail to the capacitor's + leg, \u2212 leg to blue, CH1 on the + column.") { b, f -> has(b, "capacitor") && has(b, "resistor") && Trace(f.ch1).max > 6f },
    Goal("Half-wave rectifier: show the output on CH2.", "Sine source, diode from the red rail to a resistor to blue. Probe between diode and resistor.", source = 1) { b, f ->
        val t = Trace(f.ch2); has(b, "diode") && t.max > 2f && t.min > -0.5f },
    Goal("Low-pass filter: CH2 smaller than CH1.", "Sine at 1 kHz or more. 1k from red to a column, 100nF from it to blue. CH1 input, CH2 that column.", source = 1) { b, f ->
        val i = Trace(f.ch1); val o = Trace(f.ch2); has(b, "capacitor") && i.pp > 1f && o.on && o.pp > 0.05f && o.pp < 0.75f * i.pp },
    Goal("Use an NPN transistor to switch an LED.", "Pins are tapped C, B, E. LED and resistor to C, E to blue, B to red through 10k.") { b, f -> has(b, "npn") && lit(f) },
    Goal("FAULT 1: this LED stays dark. Fix it.", "Check which way round the LED is.", faulty(true, true)) { _, f -> lit(f) },
    Goal("FAULT 2: find why nothing lights.", "Follow the path from red to blue. Where does it stop?", faulty(false, false)) { _, f -> lit(f) }
)

/** The most useful thing to tell the student now, and the hole it is about. */
private fun diagnose(board: BreadBoard, f: Frame, power: Boolean, goal: Goal): Pair<String, Hole?> {
    val node = roots(board)
    if (node(PLUS) == node(MINUS)) return "Short circuit: the red and blue rails are joined. Remove that link." to null
    if (f.burnt.isNotEmpty()) {
        val p = board.parts.firstOrNull { it.id in f.burnt }
        if (p != null) return "A ${p.type} was damaged: too much current or wrong polarity. Remove it." to p.holes[0]
    }
    if (!power) return "The power is off." to null
    val pins = board.parts.flatMap { p -> p.holes.map { node(it) } }
    val probes = board.jumpers
    if (board.parts.isNotEmpty()) {
        if (node(PLUS) !in pins) return "Nothing is connected to the red (+) rail." to PLUS
        if (node(MINUS) !in pins) return "Nothing returns to the blue (0 V) rail." to MINUS
    }
    board.parts.forEach { p ->
        if (p.holes.map(node).distinct().size < p.holes.size) return "Two legs of this ${p.type} are in joined holes, so it is bypassed." to p.holes[0]
        p.holes.forEach { h ->
            val n = node(h)
            if (n != node(PLUS) && n != node(MINUS) && pins.count { it == n } == 1) return "This leg connects to nothing else (column ${h.column})." to h
        }
    }
    board.parts.firstOrNull { it.type == "led" && (f.ledMa[it.id] ?: 0.0) < 0.1 && node(it.holes[1]) == node(PLUS) }
        ?.let { return "This LED is the wrong way round." to it.holes[0] }
    if (probes.isEmpty() && board.parts.isEmpty()) return goal.help to null
    return goal.help to null
}

/** The playable breadboard. */
@Composable
fun BreadGame() {
    var level by remember { mutableIntStateOf(0) }
    var board by remember { mutableStateOf(BreadBoard()) }
    var history by remember { mutableStateOf(listOf<BreadBoard>()) }
    var tool by remember { mutableStateOf(TOOLS[0]) }
    var picks by remember { mutableStateOf(listOf<Hole>()) }
    var probe1 by remember { mutableStateOf<Hole?>(null) }
    var probe2 by remember { mutableStateOf<Hole?>(null) }
    var power by remember { mutableStateOf(false) }
    var source by remember { mutableIntStateOf(0) }
    var freq by remember { mutableIntStateOf(3) }
    var amp by remember { mutableIntStateOf(1) }
    var burnt by remember { mutableStateOf(emptySet<String>()) }
    var frame by remember { mutableStateOf(Frame()) }
    var hint by remember { mutableStateOf<Pair<String, Hole?>?>(null) }
    var serial by remember { mutableIntStateOf(0) }
    var scopeShown by remember { mutableStateOf(true) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val goal = GOALS[level]
    val ac = SOURCES[source].first != "dc_source"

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
        hint = null
    }

    fun load(index: Int) {
        level = index
        board = GOALS[index].start
        source = GOALS[index].source
        history = emptyList(); picks = emptyList(); burnt = emptySet(); hint = null
        probe1 = null; probe2 = null; power = false; previous[0] = null
    }

    fun tap(hole: Hole) {
        hint = null
        val part = board.parts.firstOrNull { hole in it.holes }
        fun without() = if (part != null) board.remove(part.id)
        else board.copy(jumpers = board.jumpers.filterNot { it.from == hole || it.to == hole })
        when (tool.type) {
            "probe1" -> probe1 = hole
            "probe2" -> probe2 = hole
            "remove" -> {
                change(without())
                if (part != null) burnt = burnt - part.id
            }
            "pick" -> if (part != null) {
                tool = TOOLS.firstOrNull { it.type == part.type && it.params == part.params }
                    ?: Tool(part.type, part.type, part.params)
                change(without())
                burnt = burnt - part.id
            }
            else -> {
                if (hole == PLUS || hole == MINUS || !board.isFree(hole) || hole in picks) return
                val all = picks + hole
                if (all.size < tool.pins) { picks = all; return }
                picks = emptyList()
                val next = if (tool.type == "wire") board.connect(all[0], all[1])
                else board.place(PlacedPart("p${level}_${serial++}", tool.type, all, tool.params))
                if (next != null) change(next)
            }
        }
    }

    val scene = breadScene(board, Solved(frame.ledMa.mapValues { it.value / 1000 }), picks.lastOrNull() ?: hint?.second, burnt, pressed, power) +
        (probe1?.let { probeItems(it, 0xF2C230L) } ?: emptyList()) + (probe2?.let { probeItems(it, 0x2FC4E8L) } ?: emptyList())
    val one = Trace(frame.ch1)
    val two = Trace(frame.ch2)
    val done = power && goal.check(board, frame)
    val next = if (picks.isEmpty()) "" else if (tool.type == "npn") listOf("", "Tap the Base hole.", "Tap the Emitter hole.")[picks.size] else "Tap the second hole."
    val status = when {
        frame.failed -> "Cannot solve this circuit. Check for a short."
        done -> "\u2713 Challenge passed!"
        next.isNotEmpty() -> next
        hint != null -> hint!!.first
        burnt.isNotEmpty() -> "Something burned. Tap Hint."
        tool.type == "led" || tool.type == "diode" || tool.params["pol"] == 1.0 -> "Tap the + / anode hole first."
        else -> frame.ledMa.values.maxOrNull()?.let { "LED: %.1f mA".format(it) } ?: "Red rail is the source, blue is 0 V."
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        OutlinedButton(onClick = { load((level + 1) % GOALS.size) }, modifier = Modifier.fillMaxWidth()) {
            Text("${level + 1}/${GOALS.size}  ${goal.text}  \u203a", color = LabColors.title, fontSize = 12.sp)
        }
        if (scopeShown) {
            val span = maxOf(abs(one.min), abs(one.max), abs(two.min), abs(two.max), 1f)
            val scale = listOf(2f, 5f, 10f, 20f, 50f).firstOrNull { it >= span * 1.1f } ?: 100f
            Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                drawRect(Color(0xFF06140F))
                for (i in 1..9) drawLine(Color(0x2200FFAA), Offset(size.width * i / 10, 0f), Offset(size.width * i / 10, size.height))
                for (i in 1..3) drawLine(Color(0x2200FFAA), Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4))
                listOf(frame.ch1 to Color(0xFFFFD54A), frame.ch2 to Color(0xFF4FC3F7)).forEach { (data, color) ->
                    fun point(i: Int) = Offset(size.width * i / (SAMPLES - 1), size.height / 2 * (1 - data[i] / scale))
                    for (i in 1 until SAMPLES) if (!data[i].isNaN() && !data[i - 1].isNaN()) drawLine(color, point(i - 1), point(i), 2.dp.toPx())
                }
            }
            val meter = if (one.on && two.on) "  Meter CH1\u2212CH2 %.2f V".format(one.avg - two.avg) else ""
            Text("%.1f V/div  CH1 %.2f Vpp %.2f Vdc  CH2 %.2f Vpp".format(scale / 2, one.pp, one.avg, two.pp) + meter,
                color = LabColors.secondary, fontSize = 10.sp)
        }
        AndroidView(
            factory = { BreadGameView(it) },
            update = { it.onHole = ::tap; it.show(scene) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Text(status, color = LabColors.title, fontSize = 13.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TOOLS.forEach { t ->
                if (t.label == tool.label) Button(onClick = {}) { Text(t.label) }
                else OutlinedButton(onClick = { tool = t; picks = emptyList() }) { Text(t.label, color = LabColors.title) }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { power = !power }) { Text(if (power) "Power ON" else "Power OFF") }
            Button(onClick = {}, interactionSource = press) { Text("Hold button") }
            Button(onClick = { hint = diagnose(board, frame.let { Frame(it.ledMa, burnt, it.ch1, it.ch2) }, power, goal) }) { Text("Hint") }
            OutlinedButton(onClick = { source = (source + 1) % SOURCES.size }) { Text(SOURCES[source].second, color = LabColors.title) }
            if (ac) {
                OutlinedButton(onClick = { freq = (freq + 1) % FREQS.size }) { Text("${FREQS[freq].toInt()} Hz", color = LabColors.title) }
                OutlinedButton(onClick = { amp = (amp + 1) % AMPS.size }) { Text("${AMPS[amp].toInt()} V peak", color = LabColors.title) }
            }
            OutlinedButton(onClick = { history.lastOrNull()?.let { board = it; history = history.dropLast(1); burnt = emptySet() } }) { Text("Undo", color = LabColors.title) }
            OutlinedButton(onClick = { load(level) }) { Text("Reset", color = LabColors.title) }
            OutlinedButton(onClick = { scopeShown = !scopeShown }) { Text("Scope", color = LabColors.title) }
        }
    }
}
'''

GAME.write_text(game, encoding="utf-8")
VIEW.write_text(view, encoding="utf-8")
print("patched breadboard game, stage 2")
