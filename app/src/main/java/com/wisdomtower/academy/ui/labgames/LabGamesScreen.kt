package com.wisdomtower.academy.ui.labgames

import android.opengl.Matrix
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.ui.bread3d.*
import com.wisdomtower.academy.ui.lab.LabChrome
import com.wisdomtower.academy.ui.lab.LabColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val PARTS_PATH = "lab_games/parts"

private class Part(val file: String, val label: String)

private val PARTS = listOf(
    Part("led", "LED"), Part("resistor_axial", "Resistor"), Part("resistor_axial_blue", "Resistor (blue)"),
    Part("capacitor_ceramic", "Ceramic capacitor"), Part("capacitor_film", "Film capacitor"),
    Part("capacitor_electrolytic", "Electrolytic capacitor"), Part("inductor_radial", "Inductor"),
    Part("diode_switching", "Switching diode"), Part("to92", "TO-92 transistor"), Part("to220", "TO-220 regulator"),
    Part("push_button", "Push button"), Part("breadboard", "Breadboard"), Part("switch", "Switch")
)

/** A part the user can add to a board; [columns] are pin offsets. */
private class Kit(val label: String, val type: String, val columns: List<Int>, val params: Map<String, Double> = emptyMap())

private val KITS = listOf(
    Kit("Resistor", "resistor", listOf(0, 4), mapOf("r" to 470.0)),
    Kit("10k", "resistor", listOf(0, 4), mapOf("r" to 10000.0)),
    Kit("LED", "led", listOf(0, 2)),
    Kit("Diode", "diode", listOf(0, 5)),
    Kit("Capacitor", "capacitor", listOf(0, 3), mapOf("c" to 1e-7)),
    Kit("Electrolytic", "capacitor", listOf(0, 2), mapOf("c" to 1e-4, "pol" to 1.0)),
    Kit("Inductor", "inductor", listOf(0, 3), mapOf("l" to 0.01)),
    Kit("Button", "push_switch", listOf(0, 3)),
    Kit("Switch", "spst_switch", listOf(0, 4)),
    Kit("Transistor", "npn", listOf(0, 1, 2), mapOf("beta" to 100.0)),
    Kit("7805", "reg_7805", listOf(0, 1, 2))
)

private val SLIDES = BENCH_CIRCUITS + BenchCircuit("Your own circuit", emptyList(), emptyList())

private val HINTS = listOf(
    "A switch must close the loop before current flows.",
    "The resistor limits the LED current. Try the 10k one.",
    "A push button conducts only while you hold it.",
    "Series parts share one current.",
    "Each parallel branch needs its own resistor.",
    "Equal resistors split the voltage in half.",
    "The capacitor stores charge and feeds the LED after release.",
    "A small base current switches a larger collector current.",
    "The 7805 turns 9 V into a steady 5 V.",
    "A diode passes only one half of an AC wave.",
    "The capacitor fills the gaps between the peaks.",
    "The diode limits one side of the wave.",
    "A low-pass filter weakens fast signals.",
    "Time constant = R x C.",
    "A high-pass filter passes sudden changes.",
    "An inductor resists changes in current.",
    "L and C exchange energy at the resonant frequency.",
    "The two LEDs face opposite ways, so they take turns.",
    "Add parts, then use Wire to join them to the + and - rails."
)

private typealias Library = Map<String, List<GlbMesh>>

/** Lab Games: a drifting tray of 3D parts, then editable circuits. */
@Composable
fun LabGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var building by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    var inspect by remember { mutableStateOf<Int?>(null) }
    var version by remember { mutableIntStateOf(0) }
    val boards = remember { mutableStateMapOf<Int, BreadBoard>() }
    val library by produceState<Library>(emptyMap()) {
        value = withContext(Dispatchers.IO) {
            PARTS.mapNotNull { part ->
                runCatching {
                    val bytes = context.assets.open("$PARTS_PATH/${part.file}.glb").use { it.readBytes() }
                    part.file to readGlb(bytes, keepLayout = false)
                }.getOrNull()
            }.toMap()
        }
    }

    DisposableEffect(Unit) {
        LabChrome.fullScreen = true
        onDispose { LabChrome.fullScreen = false }
    }
    BackHandler {
        if (inspect != null) inspect = null else if (building) building = false else onBack()
    }

    fun turn(by: Int) { page = (page + by).coerceIn(0, SLIDES.size - 1) }

    Box(Modifier.fillMaxSize().background(Color(0xFF1A1C21)).statusBarsPadding().navigationBarsPadding()) {
        val chosen = inspect
        if (library.isEmpty()) {
            Text("Loading parts", color = LabColors.secondary, modifier = Modifier.align(Alignment.Center))
        } else if (chosen != null) {
            key("part", chosen) { Inspector(PARTS[chosen], library) }
            FadingName(PARTS[chosen].label)
            Chip("Close", Modifier.align(Alignment.TopEnd).padding(8.dp)) { inspect = null }
        } else if (!building) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Tray(library) { inspect = it }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("Tap a part to view it in 3D", color = LabColors.secondary, fontSize = 14.sp)
                }
                Chip("Build a circuit", Modifier.padding(16.dp)) { building = true }
            }
        } else {
            val circuit = SLIDES[page]
            key(page, version) {
                val original = remember { circuit.board() }
                Stage(
                    circuit, boards[page] ?: original, HINTS.getOrElse(page) { "" }, library,
                    onBoard = { boards[page] = it },
                    onReset = { boards.remove(page); version++ },
                    onFlick = ::turn
                )
            }
        }
    }
}

@Composable
private fun Chip(label: String, modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit) {
    Text(
        label, color = Color.White, fontSize = 14.sp,
        modifier = modifier.clip(RoundedCornerShape(18.dp))
            .background(if (active) Color(0xFF2F7D5B) else Color(0xFF2C3038))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/** The name shows for a moment, then leaves the screen clean. */
@Composable
private fun BoxScope.FadingName(name: String) {
    var visible by remember(name) { mutableStateOf(true) }
    LaunchedEffect(name) {
        delay(2200)
        visible = false
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(500), label = "name")
    Text(name, color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).alpha(alpha))
}

@Composable
private fun PageArrow(forward: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Canvas(modifier.size(32.dp, 64.dp).clickable(onClick = onClick)) {
        val tip = if (forward) size.width * 0.7f else size.width * 0.3f
        val tail = if (forward) size.width * 0.3f else size.width * 0.7f
        val color = Color.White.copy(alpha = 0.6f)
        drawLine(color, Offset(tail, size.height * 0.32f), Offset(tip, size.height / 2), 4.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(tip, size.height / 2), Offset(tail, size.height * 0.68f), 4.dp.toPx(), StrokeCap.Round)
    }
}

private fun partScene(part: Part, library: Library, group: FloatArray, size: Float, items: MutableList<Item>, models: MutableList<Model>) {
    if (part.file == "switch") {
        val own = group.copyOf()
        val scale = size / 3.6f
        Matrix.scaleM(own, 0, scale, scale, scale)
        Matrix.translateM(own, 0, 0f, -0.6f, 0f)
        items.addAll(transformed(switchItems(0f, 0f, true), own))
    } else {
        library[part.file]?.let { models.add(showcaseModel(it, group, size)) }
    }
}

/** Small parts drifting right to left. A touch pauses the drift. */
@Composable
private fun Tray(library: Library, onPick: (Int) -> Unit) {
    val density = LocalDensity.current.density
    val gap = 6f
    val total = PARTS.size * gap
    var offset by remember { mutableFloatStateOf(total / 2 - 9f) }
    val pausedUntil = remember { LongArray(1) }
    val shapes = remember(library) {
        PARTS.map { part ->
            val group = FloatArray(16)
            Matrix.setIdentityM(group, 0)
            Matrix.rotateM(group, 0, 22f, 1f, 0f, 0f)
            Matrix.rotateM(group, 0, 30f, 0f, 1f, 0f)
            val items = ArrayList<Item>()
            val models = ArrayList<Model>()
            partScene(part, library, group, 4.5f, items, models)
            items to models
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(33)
            if (System.currentTimeMillis() > pausedUntil[0]) offset = (offset + 0.05f) % total
        }
    }
    fun place(i: Int) = ((i * gap - offset) % total + total) % total - total / 2
    val items = ArrayList<Item>()
    val models = ArrayList<Model>()
    shapes.forEachIndexed { i, shape ->
        val move = FloatArray(16)
        Matrix.setIdentityM(move, 0)
        Matrix.translateM(move, 0, place(i), 0f, 0f)
        items.addAll(transformed(shape.first, move))
        shape.second.forEach { m ->
            val out = FloatArray(16)
            Matrix.multiplyMM(out, 0, move, 0, m.matrix, 0)
            models.add(Model(m.meshes, out, 0f))
        }
    }
    AndroidView(
        factory = { BenchView(it) },
        update = { view ->
            view.frame(BenchCamera(radius = 3f, yaw = 0f, pitch = 0f, orbit = false))
            view.onGrab = { _, _ ->
                pausedUntil[0] = System.currentTimeMillis() + 2500
                false
            }
            view.onTap = { x, y ->
                val near = PARTS.indices.mapNotNull { i ->
                    view.screenOf(place(i), 0f, 0f)?.let { i to hypot(it.first - x, it.second - y) }
                }.minByOrNull { it.second }
                if (near != null && near.second < 56 * density) onPick(near.first)
            }
            view.show(items, models)
        },
        modifier = Modifier.fillMaxWidth().height(96.dp)
    )
}

@Composable
private fun Inspector(part: Part, library: Library) {
    val items = ArrayList<Item>()
    val models = ArrayList<Model>()
    val group = FloatArray(16)
    Matrix.setIdentityM(group, 0)
    partScene(part, library, group, 10f, items, models)
    AndroidView(
        factory = { BenchView(it) },
        update = { view ->
            view.frame(BenchCamera(radius = 7f, yaw = 30f, pitch = 22f))
            view.show(items, models)
        },
        modifier = Modifier.fillMaxSize()
    )
}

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

/** Puts a new part on the first free holes, or returns null when the board is full. */
private fun add(board: BreadBoard, kit: Kit): BreadBoard? {
    var n = 0
    while (board.parts.any { it.id == "u$n" }) n++
    for (row in listOf('c', 'h', 'a', 'f')) {
        for (column in 3..(BREAD_COLUMNS - kit.columns.last())) {
            val holes: List<Hole> = kit.columns.map { Hole.Main(row, column + it) }
            board.place(PlacedPart("u$n", kit.type, holes, kit.params))?.let { return it }
        }
    }
    return null
}

/** Moves a part so its first pin lands on [target]; null if it does not fit. */
private fun moved(board: BreadBoard, part: PlacedPart, target: Hole): BreadBoard? {
    val anchor = part.holes.first()
    if (anchor !is Hole.Main || target !is Hole.Main) return null
    val holes = part.holes.map { hole ->
        if (hole !is Hole.Main) return null
        val row = hole.row + (target.row - anchor.row)
        val column = hole.column + (target.column - anchor.column)
        if (row !in 'a'..'j' || column !in 1..BREAD_COLUMNS) return null
        Hole.Main(row, column)
    }
    return board.remove(part.id).place(part.copy(holes = holes))
}

private class Drag {
    var id: String? = null
    var x = 0f
    var y = 0f
    var moved = false
}

@Composable
private fun Stage(
    circuit: BenchCircuit, board: BreadBoard, hint: String, library: Library,
    onBoard: (BreadBoard) -> Unit, onReset: () -> Unit, onFlick: (Int) -> Unit
) {
    val density = LocalDensity.current.density
    var closed by remember { mutableStateOf(emptySet<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var power by remember { mutableStateOf(true) }
    var wiring by remember { mutableStateOf(false) }
    var wireStart by remember { mutableStateOf<Hole?>(null) }
    var showHint by remember { mutableStateOf(false) }
    var glows by remember { mutableStateOf(emptyMap<String, Float>()) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val drag = remember { Drag() }
    // Circuits that need a signal get it from a source that is not drawn.
    val wave = circuit.wave

    LaunchedEffect(board, power, closed, held) {
        val source = if (wave != null) PlacedPart("src", wave, listOf(benchHole("+1"), benchHole("-1")), mapOf("amp" to circuit.amp, "f" to circuit.freq))
        else PlacedPart("src", "dc_source", listOf(benchHole("+1"), benchHole("-1")), mapOf("v" to if (power) 9.0 else 0.0))
        val live = board.parts.map {
            if (it.type == "push_switch" || it.type == "spst_switch") {
                it.copy(params = mapOf("closed" to if (it.id in closed || it.id == held) 1.0 else 0.0))
            } else it
        }
        val full = board.copy(parts = listOf(source) + live)
        val dt = if (wave == null) 0.001 else LabScopeEngine.recommendedDtSec(
            LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, 0.25 / circuit.freq, 0), 1.0 / circuit.freq
        )
        val sim = withContext(Dispatchers.Default) {
            runCatching {
                Simulator(full.toCircuit()).also { made ->
                    previous[0]?.let { made.carryStateFrom(it) }
                    made.setTimeStep(dt)
                }
            }.getOrNull()
        }
        if (sim == null) {
            glows = emptyMap()
            return@LaunchedEffect
        }
        previous[0] = sim
        val steps = if (wave == null) 33 else if (circuit.freq < 20) (0.033 / dt).roundToInt().coerceIn(1, 2000)
        else (1.0 / circuit.freq / dt).roundToInt().coerceIn(50, 2000)
        while (true) {
            glows = withContext(Dispatchers.Default) {
                val light = HashMap<String, Double>()
                runCatching {
                    for (s in 0 until steps) {
                        if (!sim.stepSingle()) break
                        live.forEach { p ->
                            if (p.type == "led" || p.type == "bulb") {
                                val v = sim.pinVoltage(p.id, 0) - sim.pinVoltage(p.id, 1)
                                val level = if (p.type == "bulb") abs(v) / 7.0 else if (v > 0) abs(sim.partCurrent(p.id)) / 0.012 else 0.0
                                light[p.id] = (light[p.id] ?: 0.0) + level / steps
                            }
                        }
                    }
                }
                light.mapValues { it.value.toFloat().coerceIn(0f, 1f) }
            }
            delay(33)
        }
    }

    // 3D scene
    val leads = ArrayList<Item>()
    val extra = ArrayList<Item>()
    val models = ArrayList<Model>()
    board.parts.forEach { p ->
        val a = p.holes.first().position()
        val b = p.holes.last().position()
        val glow = glows[p.id] ?: 0f
        if (p.type == "bulb" || p.type == "spst_switch") {
            val x = (a.x + b.x) / 2
            val z = (a.z + b.z) / 2
            leads.add(leadItem(a.x, 0f, a.z, x, 0.4f, z))
            leads.add(leadItem(b.x, 0f, b.z, x, 0.4f, z))
            extra.addAll(if (p.type == "bulb") bulbItems(x, z, glow) else switchItems(x, z, p.id in closed))
        } else {
            library[fileFor(p)]?.let { models.add(mountedModel(p, it, if (p.type == "led") glow else 0f, p.id == held, leads)) }
            if (p.type == "led" && glow > 0f) extra.add(haloItem(p.holes, glow))
        }
        if (p.id == selected) extra.add(haloItem(p.holes, 0.5f))
    }
    wireStart?.let { extra.add(haloItem(listOf(it), 0.8f)) }
    val base = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), null, emptySet(), held != null, power)
    // The battery is the last nine items of an empty board; it is left out when a signal source drives.
    val batteryEnd = breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size
    val scene = (if (wave != null) base.filterIndexed { i, _ -> i < batteryEnd - 9 || i >= batteryEnd } else base) +
        leads + extra

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KITS.forEach { kit -> Chip("+ " + kit.label) { add(board, kit)?.let(onBoard) } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { BenchView(it) },
                update = { v ->
                    v.frame(BenchCamera(radius = 13f, yaw = 90f, pitch = 62f, minPitch = 5f, maxPitch = 90f))
                    v.onFlick = onFlick
                    fun near(x: Float, y: Float, wx: Float, wy: Float, wz: Float, reach: Float): Boolean {
                        val at = v.screenOf(wx, wy, wz) ?: return false
                        return hypot(at.first - x, at.second - y) < reach * density
                    }
                    v.onGrab = grab@{ x, y ->
                        if (wiring) return@grab false
                        for (part in board.parts) {
                            val a = part.holes.first().position()
                            val b = part.holes.last().position()
                            if (near(x, y, (a.x + b.x) / 2, 1f, (a.z + b.z) / 2, 32f)) {
                                drag.id = part.id
                                drag.x = x
                                drag.y = y
                                drag.moved = false
                                if (part.type == "push_switch") held = part.id
                                return@grab true
                            }
                        }
                        if (wave == null && near(x, y, -19f, 2f, -8f, 48f)) {
                            power = !power
                            return@grab true
                        }
                        false
                    }
                    v.onHold = hold@{ x, y ->
                        val part = board.parts.firstOrNull { it.id == drag.id } ?: return@hold
                        if (!drag.moved && hypot(x - drag.x, y - drag.y) < 12 * density) return@hold
                        drag.moved = true
                        held = null
                        selected = part.id
                        v.holeAt(x, y)?.let { hole -> moved(board, part, hole)?.let(onBoard) }
                    }
                    v.onRelease = { x, _ ->
                        val part = board.parts.firstOrNull { it.id == drag.id }
                        if (part != null && !drag.moved && x >= 0f) {
                            selected = part.id
                            if (part.type == "spst_switch") closed = if (part.id in closed) closed - part.id else closed + part.id
                        }
                        drag.id = null
                        held = null
                    }
                    v.onTap = tap@{ x, y ->
                        if (!wiring) {
                            selected = null
                            return@tap
                        }
                        val hole = v.holeAt(x, y) ?: return@tap
                        val start = wireStart
                        val old = board.jumpers.firstOrNull { it.from == hole || it.to == hole }
                        if (start == null && old != null) onBoard(board.copy(jumpers = board.jumpers - old))
                        else if (start == null) {
                            if (board.isFree(hole)) wireStart = hole
                        } else {
                            board.connect(start, hole)?.let(onBoard)
                            wireStart = null
                        }
                    }
                    v.show(scene, models)
                },
                modifier = Modifier.fillMaxSize()
            )
            PageArrow(forward = false, modifier = Modifier.align(Alignment.CenterStart)) { onFlick(-1) }
            PageArrow(forward = true, modifier = Modifier.align(Alignment.CenterEnd)) { onFlick(1) }
            FadingName(circuit.name)
            if (showHint || wiring) {
                Text(
                    if (wiring) "Tap two holes to add a wire. Tap a wire end to remove it." else hint,
                    color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xE62C3038)).padding(10.dp)
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (wave == null) Chip(if (power) "Power on" else "Power off", active = power) { power = !power }
            Chip("Wire", active = wiring) {
                wiring = !wiring
                wireStart = null
            }
            Chip("Hint", active = showHint) { showHint = !showHint }
            Chip("Reset") { onReset() }
            selected?.let { id ->
                Chip("Remove") {
                    onBoard(board.remove(id))
                    selected = null
                }
            }
        }
    }
}
