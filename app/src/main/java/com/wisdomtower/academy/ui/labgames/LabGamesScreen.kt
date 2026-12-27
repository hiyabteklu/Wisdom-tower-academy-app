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

private typealias Library = Map<String, List<GlbMesh>>

/** Lab Games: a shelf of 3D parts, then wired circuits. */
@Composable
fun LabGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var inspect by remember { mutableStateOf<Int?>(null) }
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
            key(page) { Stage(circuit, library, ::turn) }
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

@Composable
private fun Stage(circuit: BenchCircuit, library: Library, onFlick: (Int) -> Unit) {
    val density = LocalDensity.current.density
    val board = remember { circuit.board() }
    var closed by remember { mutableStateOf(emptySet<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var power by remember { mutableStateOf(true) }
    var glows by remember { mutableStateOf(emptyMap<String, Float>()) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    // Circuits that need a signal get it from a source that is not drawn.
    val wave = circuit.wave

    LaunchedEffect(power, closed, held) {
        val source = if (wave != null) PlacedPart("src", wave, listOf(benchHole("+1"), benchHole("-1")), mapOf("amp" to circuit.amp, "f" to circuit.freq))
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
        val dt = if (wave == null) 0.001 else LabScopeEngine.recommendedDtSec(
            LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, 0.25 / circuit.freq, 0), 1.0 / circuit.freq
        )
        sim.setTimeStep(dt)
        previous[0] = sim
        val steps = if (wave == null) 33 else if (circuit.freq < 20) (0.033 / dt).roundToInt().coerceIn(1, 2000)
        else (1.0 / circuit.freq / dt).roundToInt().coerceIn(50, 2000)
        while (true) {
            glows = withContext(Dispatchers.Default) {
                val light = HashMap<String, Double>()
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
    }
    val base = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), null, emptySet(), held != null, power)
    // The battery is the last nine items of an empty board; it is left out when a signal source drives.
    val batteryEnd = breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size
    val scene = (if (wave != null) base.filterIndexed { i, _ -> i < batteryEnd - 9 || i >= batteryEnd } else base) +
        leads + extra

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
                if (wave == null && near(x, y, -19f, 2f, -8f, 48f)) {
                    power = !power
                    return@grab true
                }
                false
            }
            v.onRelease = { _, _ -> held = null }
            v.show(scene, models)
        },
        modifier = Modifier.fillMaxSize()
    )
}
