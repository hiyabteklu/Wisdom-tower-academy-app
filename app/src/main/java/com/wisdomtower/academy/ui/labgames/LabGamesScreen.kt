package com.wisdomtower.academy.ui.labgames

import android.opengl.Matrix
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.ui.bread3d.*
import com.wisdomtower.academy.ui.lab.BoardInstrumentsLayout
import com.wisdomtower.academy.ui.lab.InstrumentHit
import com.wisdomtower.academy.ui.lab.LabChrome
import com.wisdomtower.academy.ui.lab.LabColors
import com.wisdomtower.academy.ui.lab.ScopeKnob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val PARTS_PATH = "lab_games/parts"

private class Part(val file: String, val label: String)

private val PARTS = listOf(
    Part("led", "LED"), Part("resistor_axial", "Resistor"), Part("resistor_axial_blue", "Resistor (blue)"),
    Part("capacitor_ceramic", "Ceramic capacitor"), Part("capacitor_film", "Film capacitor"),
    Part("capacitor_electrolytic", "Electrolytic capacitor"), Part("inductor_radial", "Inductor"),
    Part("diode_switching", "Switching diode"), Part("to92", "TO-92 transistor"), Part("to220", "TO-220 regulator"),
    Part("push_button", "Push button"), Part("breadboard", "Breadboard"), Part("bulb", "Bulb"), Part("switch", "Switch")
)

private typealias Library = Map<String, List<GlbMesh>>

/** Where the movable instruments sit; kept while moving between circuits. */
private class Desk {
    var scope by mutableStateOf<Offset?>(null)
    var generator by mutableStateOf<Offset?>(null)
    var wide by mutableStateOf(false)
}

/** Lab Games: a shelf of 3D parts, then wired circuits with the lab's scope and function generator. */
@Composable
fun LabGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var inspect by remember { mutableStateOf<Int?>(null) }
    val desk = remember { Desk() }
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
        if (inspect != null) inspect = null else if (page > 0) page = 0 else onBack()
    }

    fun turn(by: Int) { page = (page + by).coerceIn(0, BENCH_CIRCUITS.size) }

    Box(Modifier.fillMaxSize().background(Color(0xFF1A1C21)).statusBarsPadding().navigationBarsPadding()) {
        val chosen = inspect
        if (library.isEmpty()) {
            Text("Loading parts", color = LabColors.secondary, modifier = Modifier.align(Alignment.Center))
        } else if (chosen != null) {
            key("part", chosen) { Inspector(PARTS[chosen], library) }
            FadingName(PARTS[chosen].label)
        } else if (page == 0) {
            Shelf(library, onPick = { inspect = it }, onFlick = ::turn)
            PageArrow(forward = true, modifier = Modifier.align(Alignment.CenterEnd)) { turn(1) }
        } else {
            val circuit = BENCH_CIRCUITS[page - 1]
            key(page) { Stage(circuit, library, desk, ::turn) }
            FadingName(circuit.name)
            PageArrow(forward = false, modifier = Modifier.align(Alignment.CenterStart)) { turn(-1) }
            if (page < BENCH_CIRCUITS.size) {
                PageArrow(forward = true, modifier = Modifier.align(Alignment.CenterEnd)) { turn(1) }
            }
        }
    }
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
    val slide by rememberInfiniteTransition(label = "arrow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "slide"
    )
    Canvas(modifier.size(36.dp, 72.dp).clickable(onClick = onClick)) {
        val nudge = if (forward) -slide * 8.dp.toPx() else 0f
        val tip = if (forward) size.width * 0.3f else size.width * 0.7f
        val tail = if (forward) size.width * 0.7f else size.width * 0.3f
        val color = Color.White.copy(alpha = if (forward) 0.85f else 0.35f)
        // Forward points the way to swipe (left); back points the other way.
        drawLine(color, Offset(tail + nudge, size.height * 0.32f), Offset(tip + nudge, size.height / 2), 4.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(tip + nudge, size.height / 2), Offset(tail + nudge, size.height * 0.68f), 4.dp.toPx(), StrokeCap.Round)
    }
}

private fun partScene(part: Part, library: Library, group: FloatArray, size: Float, items: MutableList<Item>, models: MutableList<Model>) {
    if (part.file == "bulb" || part.file == "switch") {
        val own = group.copyOf()
        val scale = size / if (part.file == "bulb") 5.2f else 3.6f
        Matrix.scaleM(own, 0, scale, scale, scale)
        Matrix.translateM(own, 0, 0f, if (part.file == "bulb") -2.6f else -0.6f, 0f)
        items.addAll(transformed(if (part.file == "bulb") bulbItems(0f, 0f, 0.8f) else switchItems(0f, 0f, true), own))
    } else {
        library[part.file]?.let { models.add(showcaseModel(it, group, size)) }
    }
}

private fun cell(i: Int) = Offset((i % 3 - 1) * 8f, (2 - i / 3) * 8f)

@Composable
private fun Shelf(library: Library, onPick: (Int) -> Unit, onFlick: (Int) -> Unit) {
    val density = LocalDensity.current.density
    val items = ArrayList<Item>()
    val models = ArrayList<Model>()
    PARTS.forEachIndexed { i, part ->
        val group = FloatArray(16)
        Matrix.setIdentityM(group, 0)
        Matrix.translateM(group, 0, cell(i).x, cell(i).y, 0f)
        Matrix.rotateM(group, 0, 22f, 1f, 0f, 0f)
        Matrix.rotateM(group, 0, 30f, 0f, 1f, 0f)
        partScene(part, library, group, 5.5f, items, models)
    }
    AndroidView(
        factory = { BenchView(it) },
        update = { view ->
            view.frame(BenchCamera(radius = 12.5f, yaw = 0f, pitch = 0f, orbit = false))
            view.onFlick = onFlick
            view.onTap = { x, y ->
                val near = PARTS.indices.mapNotNull { i ->
                    view.screenOf(cell(i).x, cell(i).y, 0f)?.let { i to hypot(it.first - x, it.second - y) }
                }.minByOrNull { it.second }
                if (near != null && near.second < 64 * density) onPick(near.first)
            }
            view.show(items, models)
        },
        modifier = Modifier.fillMaxSize()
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

/** Holes that share one electrical node get the same key. */
private fun nodesOf(board: BreadBoard): (Hole) -> String {
    val parent = HashMap<String, String>()
    fun find(key: String): String {
        var current = key
        while (true) current = parent[current] ?: return current
    }
    board.jumpers.forEach {
        val a = find(it.from.stripKey())
        val b = find(it.to.stripKey())
        if (a != b) parent[a] = b
    }
    return { find(it.stripKey()) }
}

private val FREQUENCIES = listOf(1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0)
private val WAVES = listOf("ac_source", "square_source", "triangle_source")

private fun nameOfHole(h: Hole) = when (h) {
    is Hole.Main -> "${h.row}${h.column}"
    is Hole.Rail -> (if (h.rail.name.endsWith("PLUS")) "+" else "-") + h.column
}

@Composable
private fun Stage(circuit: BenchCircuit, library: Library, desk: Desk, onFlick: (Int) -> Unit) {
    val density = LocalDensity.current.density
    val board = remember { circuit.board() }
    val engine = remember { LabScopeEngine() }
    var closed by remember { mutableStateOf(emptySet<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var power by remember { mutableStateOf(true) }
    var generatorOn by remember { mutableStateOf(circuit.wave != null) }
    var wave by remember { mutableStateOf(circuit.wave ?: "ac_source") }
    var freq by remember { mutableDoubleStateOf(circuit.freq) }
    var amp by remember { mutableDoubleStateOf(circuit.amp) }
    var tips by remember { mutableStateOf(listOf(circuit.ch1?.let { benchHole(it) }, circuit.ch2?.let { benchHole(it) }, null, null)) }
    var clips by remember { mutableStateOf(listOf<Hole?>(null, null, null, null)) }
    var scope by remember {
        val window = if (circuit.wave == null) 0.2 else LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, 0.25 / circuit.freq, 0)
        mutableStateOf(ScopeConfig(timeDivSec = window))
    }
    var angles by remember { mutableStateOf(emptyMap<ScopeKnob, Float>()) }
    var glows by remember { mutableStateOf(emptyMap<String, Float>()) }
    var tick by remember { mutableIntStateOf(0) }
    var camera by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf<Triple<Int, Boolean, Offset>?>(null) }
    var view by remember { mutableStateOf<BenchView?>(null) }
    val clock = remember { doubleArrayOf(0.0) }
    val armedAt = remember { doubleArrayOf(-1.0) }
    val previous = remember { arrayOfNulls<Simulator>(1) }

    LaunchedEffect(power, generatorOn, wave, freq, amp, closed, held, scope.timeDivSec) {
        val source = if (generatorOn) PlacedPart("src", wave, listOf(benchHole("+1"), benchHole("-1")), mapOf("amp" to amp, "f" to freq))
        else PlacedPart("src", "dc_source", listOf(benchHole("+1"), benchHole("-1")), mapOf("v" to if (power) 9.0 else 0.0))
        val live = board.parts.map {
            if (it.type == "push_switch" || it.type == "spst_switch") {
                it.copy(params = mapOf("closed" to if (it.id in closed || it.id == held) 1.0 else 0.0))
            } else it
        }
        val full = board.copy(parts = listOf(source) + live)
        val sim = withContext(Dispatchers.Default) {
            Simulator(full.toCircuit()).also { made -> previous[0]?.let { made.carryStateFrom(it) } }
        }
        val dt = if (generatorOn) LabScopeEngine.recommendedDtSec(scope.timeDivSec, 1.0 / freq) else 0.001
        sim.setTimeStep(dt)
        previous[0] = sim
        val steps = if (!generatorOn) 33 else if (freq < 20) (0.033 / dt).roundToInt().coerceIn(1, 2000)
        else (1.0 / freq / dt).roundToInt().coerceIn(50, 2000)
        val node = nodesOf(full)
        fun pinAt(hole: Hole?): Pair<String, Int>? {
            if (hole == null) return null
            full.parts.forEach { p ->
                val pins = PartCatalog.get(p.type)?.pins ?: return@forEach
                p.holes.forEachIndexed { i, x -> if (node(x) == node(hole)) return p.id to pins[i].index }
            }
            return null
        }
        while (true) {
            val plus = tips.map { pinAt(it) }
            val minus = clips.map { pinAt(it) }
            val running = scope.running
            val stride = ceil(scope.windowSec / dt / 4000.0).toInt().coerceAtLeast(1)
            val next = withContext(Dispatchers.Default) {
                val light = HashMap<String, Double>()
                for (s in 0 until steps) {
                    if (!sim.stepSingle()) break
                    clock[0] += dt
                    live.forEach { p ->
                        if (p.type == "led" || p.type == "bulb") {
                            val v = sim.pinVoltage(p.id, 0) - sim.pinVoltage(p.id, 1)
                            val level = if (p.type == "bulb") abs(v) / 7.0 else if (v > 0) abs(sim.partCurrent(p.id)) / 0.012 else 0.0
                            light[p.id] = (light[p.id] ?: 0.0) + level / steps
                        }
                    }
                    if (running && s % stride == 0) {
                        for (ch in 0..3) {
                            val tip = plus[ch] ?: continue
                            val reference = minus[ch]?.let { sim.pinVoltage(it.first, it.second) } ?: 0.0
                            engine.record(ch, clock[0], sim.pinVoltage(tip.first, tip.second) - reference)
                        }
                    }
                }
                light.mapValues { it.value.toFloat().coerceIn(0f, 1f) }
            }
            glows = next
            if (armedAt[0] >= 0.0 && clock[0] - armedAt[0] >= scope.windowSec) {
                armedAt[0] = -1.0
                scope = scope.copy(running = false, singleArmed = false)
            }
            tick++
            delay(33)
        }
    }

    fun knob(which: ScopeKnob, step: Int) {
        angles = angles + (which to (angles[which] ?: -1.2f) + step * 0.35f)
        fun channel(i: Int, volts: Int, offset: Float) {
            scope = scope.copy(channels = scope.channels.mapIndexed { n, c ->
                if (n != i) c else c.copy(
                    voltDiv = LabScopeEngine.stepValue(LabScopeEngine.VOLT_DIV_STEPS, c.voltDiv, volts),
                    offsetDiv = (c.offsetDiv + offset).coerceIn(-4f, 4f)
                )
            })
        }
        when (which) {
            ScopeKnob.CH1_VDIV -> channel(0, step, 0f)
            ScopeKnob.CH2_VDIV -> channel(1, step, 0f)
            ScopeKnob.CH1_OFFSET -> channel(0, 0, step * 0.5f)
            ScopeKnob.CH2_OFFSET -> channel(1, 0, step * 0.5f)
            ScopeKnob.ACTIVE_VDIV -> channel(scope.activeChannel, step, 0f)
            ScopeKnob.ACTIVE_OFFSET -> channel(scope.activeChannel, 0, step * 0.5f)
            ScopeKnob.TIME_DIV -> {
                engine.clearAll()
                scope = scope.copy(timeDivSec = LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, scope.timeDivSec, step))
            }
            ScopeKnob.H_POS -> scope = scope.copy(hOffsetDiv = scope.hOffsetDiv + step * 0.5f)
            ScopeKnob.TRIG_LEVEL -> scope = scope.copy(triggerLevelV = scope.triggerLevelV + step * 0.25)
            ScopeKnob.FG_FREQ -> freq = LabScopeEngine.stepValue(FREQUENCIES.toDoubleArray(), freq, step)
            ScopeKnob.FG_AMP -> amp = (amp + step * 0.5).coerceIn(0.0, 10.0)
        }
    }

    fun autoScale() {
        val start = engine.computeWindowStart(scope) ?: return
        var period = Double.NaN
        val channels = scope.channels.mapIndexed { i, c ->
            if (tips[i] == null || !c.enabled) return@mapIndexed c
            val m = engine.measureChannel(i, start, scope.windowSec)
            if (period.isNaN()) period = m.periodSec
            c.copy(voltDiv = LabScopeEngine.autoScaleVoltDiv(maxOf(abs(m.vMax), abs(m.vMin)) * 2), offsetDiv = 0f)
        }
        if (period.isNaN() && generatorOn) period = 1.0 / freq
        val time = if (period.isNaN()) scope.timeDivSec else LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, period / 4, 0)
        engine.clearAll()
        scope = scope.copy(channels = channels, timeDivSec = time, running = true)
    }

    fun press(hit: InstrumentHit) {
        when (hit) {
            InstrumentHit.ScopeRunStop -> scope = scope.copy(running = !scope.running, singleArmed = false)
            InstrumentHit.ScopeAutoScale -> autoScale()
            InstrumentHit.ScopeSingle -> {
                engine.clearAll()
                armedAt[0] = clock[0]
                scope = scope.copy(running = true, singleArmed = true)
            }
            InstrumentHit.ScopeTriggerMode -> scope = scope.copy(
                triggerMode = TriggerMode.entries[(scope.triggerMode.ordinal + 1) % TriggerMode.entries.size]
            )
            InstrumentHit.ScopeTriggerEdge -> scope = scope.copy(
                triggerEdge = if (scope.triggerEdge == TriggerEdge.RISING) TriggerEdge.FALLING else TriggerEdge.RISING
            )
            InstrumentHit.ScopeCursors -> scope = scope.copy(showCursors = !scope.showCursors)
            InstrumentHit.ScopeMath -> scope = scope.copy(mathEnabled = !scope.mathEnabled)
            InstrumentHit.ScopeExpandFull -> desk.wide = !desk.wide
            InstrumentHit.FgTogglePower -> {
                engine.clearAll()
                generatorOn = !generatorOn
            }
            InstrumentHit.FgCycleWave -> wave = WAVES[(WAVES.indexOf(wave) + 1) % WAVES.size]
            is InstrumentHit.SelectChannel -> scope = scope.copy(
                activeChannel = hit.channel,
                channels = scope.channels.mapIndexed { i, c -> if (i == hit.channel) c.copy(enabled = true) else c }
            )
            is InstrumentHit.ToggleChannel -> scope = scope.copy(
                channels = scope.channels.mapIndexed { i, c -> if (i == hit.channel) c.copy(enabled = !c.enabled) else c }
            )
            else -> Unit
        }
    }

    fun dragProbe(channel: Int, ground: Boolean, position: Offset, done: Boolean) {
        if (!done) {
            dragging = Triple(channel, ground, position)
            return
        }
        dragging = null
        // The probe lands a little above the finger so the hole stays visible.
        val hole = view?.holeAt(position.x, position.y - 40 * density)
        engine.clearChannel(channel)
        if (ground) clips = clips.mapIndexed { i, h -> if (i == channel) hole else h }
        else {
            tips = tips.mapIndexed { i, h -> if (i == channel) hole else h }
            if (hole != null) scope = scope.copy(channels = scope.channels.mapIndexed { i, c -> if (i == channel) c.copy(enabled = true) else c })
        }
    }

    val shown = scope.copy(channels = scope.channels.mapIndexed { i, c ->
        c.copy(partId = tips[i]?.let { nameOfHole(it) }, refPartId = clips[i]?.let { nameOfHole(it) })
    })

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
    }
    val base = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), null, emptySet(), held != null, power)
    // The battery is the last nine items of an empty board; it leaves the bench while the generator drives.
    val batteryEnd = breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size
    val scene = (if (generatorOn) base.filterIndexed { i, _ -> i < batteryEnd - 9 || i >= batteryEnd } else base) +
        leads + extra +
        tips.flatMapIndexed { i, h -> if (h == null) emptyList() else probeItems(h, if (i == 0) 0xF2C230L else 0x2FC4E8L) } +
        clips.flatMap { h -> if (h == null) emptyList() else probeItems(h, 0x3A3F47L) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val scopeWidth = width * if (desk.wide) 0.99f else 0.78f
        val generatorWidth = width * 0.52f
        val scopeAt = desk.scope ?: Offset(width * 0.01f, 4 * density)
        val generatorAt = desk.generator
            ?: Offset(width * 0.01f, scopeAt.y + width * 0.78f / SCOPE_CROP.width * SCOPE_CROP.height + 6 * density)

        AndroidView(
            factory = { BenchView(it).also { made -> view = made } },
            update = { v ->
                v.frame(BenchCamera(radius = 13f, yaw = 90f, pitch = 62f, shiftY = -0.36f, minPitch = 5f, maxPitch = 90f))
                v.onCamera = { camera++ }
                v.onFlick = onFlick
                fun near(x: Float, y: Float, wx: Float, wy: Float, wz: Float, reach: Float): Boolean {
                    val at = v.screenOf(wx, wy, wz) ?: return false
                    return hypot(at.first - x, at.second - y) < reach * density
                }
                v.onGrab = grab@{ x, y ->
                    for (i in 0..3) {
                        for (ground in listOf(false, true)) {
                            val hole = (if (ground) clips[i] else tips[i]) ?: continue
                            val p = hole.position()
                            if (near(x, y, p.x + 0.7f, 2.2f, p.z + 0.7f, 26f)) {
                                if (ground) clips = clips.mapIndexed { n, h -> if (n == i) null else h }
                                else tips = tips.mapIndexed { n, h -> if (n == i) null else h }
                                dragging = Triple(i, ground, Offset(x, y))
                                return@grab true
                            }
                        }
                    }
                    for (part in board.parts) {
                        if (part.type != "push_switch" && part.type != "spst_switch") continue
                        val a = part.holes.first().position()
                        val b = part.holes.last().position()
                        if (near(x, y, (a.x + b.x) / 2, 1f, (a.z + b.z) / 2, 40f)) {
                            if (part.type == "push_switch") held = part.id
                            else closed = if (part.id in closed) closed - part.id else closed + part.id
                            return@grab true
                        }
                    }
                    if (!generatorOn && near(x, y, -19f, 2f, -8f, 48f)) {
                        power = !power
                        return@grab true
                    }
                    false
                }
                v.onHold = { x, y -> dragging?.let { dragging = Triple(it.first, it.second, Offset(x, y)) } }
                v.onRelease = { x, y ->
                    held = null
                    dragging?.let { dragProbe(it.first, it.second, Offset(x, y), true) }
                }
                v.show(scene, models)
            },
            modifier = Modifier.fillMaxSize()
        )

        Canvas(Modifier.fillMaxSize()) {
            camera
            val v = view ?: return@Canvas
            fun screen(x: Float, y: Float, z: Float) = v.screenOf(x, y, z)?.let { Offset(it.first, it.second) }
            for (i in 0..3) {
                val color = LabColors.scopeTraces[i]
                val jack = BoardInstrumentsLayout.BNC_JACKS[i]
                val from = deckPoint(SCOPE_CROP, scopeAt, scopeWidth, jack.first, jack.second)
                tips[i]?.let { hole ->
                    val p = hole.position()
                    screen(p.x + 2.2f, 4f, p.z + 2.6f)?.let { benchCable(from, it, color) }
                }
                clips[i]?.let { hole ->
                    val p = hole.position()
                    screen(p.x + 2.2f, 4f, p.z + 2.6f)?.let { benchCable(from, it, Color(0xFF6B7280)) }
                }
                dragging?.let { if (it.first == i) benchCable(from, it.third, if (it.second) Color(0xFF9CA3AF) else color) }
            }
            if (generatorOn) {
                val from = deckPoint(GENERATOR_CROP, generatorAt, generatorWidth, 11.9f, -15.9f)
                screen(benchHole("+1").position().x, 0.3f, benchHole("+1").position().z)?.let { benchCable(from, it, Color(0xFFD32F2F)) }
                screen(benchHole("-1").position().x, 0.3f, benchHole("-1").position().z)?.let { benchCable(from, it, Color(0xFF2B323C)) }
            }
        }

        val generator = PartCatalog.createPart("fg", wave, 0, 0, overrides = mapOf("amp" to amp, "f" to freq))
        InstrumentPanel(
            SCOPE_CROP, scopeAt, scopeWidth, shown, engine, generatorOn, generator, angles, { tick },
            onMove = { desk.scope = (desk.scope ?: scopeAt) + it }, onPress = ::press, onKnob = ::knob, onProbe = ::dragProbe
        )
        InstrumentPanel(
            GENERATOR_CROP, generatorAt, generatorWidth, shown, engine, generatorOn, generator, angles, { tick },
            onMove = { desk.generator = (desk.generator ?: generatorAt) + it }, onPress = ::press, onKnob = ::knob, onProbe = ::dragProbe
        )
    }
}
