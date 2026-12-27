#!/usr/bin/env python3
"""Playable 3D breadboard: place parts, power it, LEDs glow or burn, four challenges. Run from the repo root."""
from pathlib import Path
import sys

UI = "app/src/main/java/com/wisdomtower/academy/ui/"
SCREEN = Path(UI + "labgames/LabGamesScreen.kt")
GAME = Path(UI + "bread3d/BreadGame.kt")
VIEW = Path(UI + "bread3d/BreadGameView.kt")

if GAME.exists():
    print("already patched")
    sys.exit(0)

screen = SCREEN.read_text(encoding="utf-8")
OLD = "AndroidView(factory = { BreadView(it) }, modifier = Modifier.fillMaxSize())"
if screen.count(OLD) != 1:
    sys.exit("STOP: LabGamesScreen.kt has changed")
screen = screen.replace(OLD, "com.wisdomtower.academy.ui.bread3d.BreadGame()")

game = r'''package com.wisdomtower.academy.ui.bread3d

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
'''

view = r'''package com.wisdomtower.academy.ui.bread3d

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

private const val CUBE = 0
private const val CYLINDER = 1
private const val SPHERE = 2

internal class Item(val shape: Int, val model: FloatArray, val color: FloatArray, val glow: Float = 0f, val alpha: Float = 1f)

private class P(val x: Float, val y: Float, val z: Float)

private fun rgb(hex: Long) = floatArrayOf(((hex shr 16) and 255) / 255f, ((hex shr 8) and 255) / 255f, (hex and 255) / 255f)

private val METAL = rgb(0xC9CDD3)
private val BANDS = longArrayOf(0x111111, 0x7A4A24, 0xD32F2F, 0xF57C00, 0xFBC02D, 0x388E3C, 0x1976D2, 0x7B1FA2, 0x757575, 0xEEEEEE)

private fun block(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: FloatArray, shape: Int = CUBE, glow: Float = 0f, alpha: Float = 1f) =
    Item(shape, floatArrayOf(w, 0f, 0f, 0f, 0f, h, 0f, 0f, 0f, 0f, d, 0f, x, y, z, 1f), color, glow, alpha)

/** A round rod from [a] to [b]. */
private fun rod(a: P, b: P, radius: Float, color: FloatArray): Item {
    val x = b.x - a.x
    val y = b.y - a.y
    val z = b.z - a.z
    val len = max(sqrt(x * x + y * y + z * z), 1e-4f)
    val nx = x / len
    val ny = y / len
    val nz = z / len
    var ux = if (abs(ny) < 0.9f) -nz else 0f
    var uy = if (abs(ny) < 0.9f) 0f else nz
    var uz = if (abs(ny) < 0.9f) nx else -ny
    val ul = sqrt(ux * ux + uy * uy + uz * uz)
    ux /= ul; uy /= ul; uz /= ul
    val vx = uy * nz - uz * ny
    val vy = uz * nx - ux * nz
    val vz = ux * ny - uy * nx
    val d = radius * 2
    return Item(CYLINDER, floatArrayOf(
        ux * d, uy * d, uz * d, 0f, x, y, z, 0f, vx * d, vy * d, vz * d, 0f,
        (a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2, 1f
    ), color)
}

private fun baseBoard(): List<Item> {
    val out = ArrayList<Item>()
    out.add(block(0f, -0.65f, 0f, 32.4f, 1.1f, 20.4f, rgb(0xC9C6BA)))
    out.add(block(0f, -0.1f, 0f, 32f, 0.2f, 20f, rgb(0xF1EFE6)))
    out.add(block(0f, 0.01f, 0f, 30.5f, 0.04f, 1.2f, rgb(0xB7B4AA)))
    listOf(-9.2f to 0xD83A3AL, -6.8f to 0x2767D1L, 6.8f to 0xD83A3AL, 9.2f to 0x2767D1L).forEach {
        out.add(block(0f, 0.02f, it.first, 30f, 0.04f, 0.14f, rgb(it.second)))
    }
    allHoles().forEach {
        val p = it.position()
        out.add(block(p.x, 0.01f, p.z, 0.52f, 0.04f, 0.52f, rgb(0xD5D2C6)))
        out.add(block(p.x, 0.025f, p.z, 0.32f, 0.04f, 0.32f, rgb(0x202226)))
    }
    return out
}

private val BASE by lazy { baseBoard() }

internal fun breadScene(board: BreadBoard, solved: Solved, first: Hole?, burnt: Set<String>, pressed: Boolean, power: Boolean): List<Item> {
    val out = ArrayList<Item>(BASE)
    fun top(h: Hole, y: Float = 0f) = h.position().let { P(it.x, y, it.z) }

    // 9 V battery beside the board, leads into the top rails.
    out.add(block(-19f, 0.9f, -8f, 3.2f, 2.6f, 4.4f, rgb(0x23262C)))
    out.add(block(-19f, 1.6f, -8f, 3.25f, 0.8f, 4.45f, rgb(0xD4AF37)))
    out.add(block(-18.2f, 2.35f, -9f, 0.8f, 0.4f, 0.8f, METAL, CYLINDER))
    out.add(block(-18.2f, 2.35f, -7f, 1f, 0.4f, 1f, METAL, CYLINDER))
    out.add(block(-19f, 2.3f, -6.1f, 0.5f, 0.2f, 0.5f, rgb(0x39E36B), SPHERE, if (power) 1f else 0f))
    listOf(Triple(Hole.Rail(RailId.TOP_PLUS, 1), -9f, 0xD32F2FL), Triple(Hole.Rail(RailId.TOP_MINUS, 1), -7f, 0x15171AL)).forEach {
        val end = top(it.first, 1.4f)
        out.add(rod(P(-18.2f, 2.4f, it.second), end, 0.16f, rgb(it.third)))
        out.add(rod(end, top(it.first), 0.12f, METAL))
    }

    board.jumpers.forEachIndexed { i, j ->
        val a = top(j.from)
        val b = top(j.to)
        val color = rgb(longArrayOf(0x2E9E4F, 0xF2C230, 0x2979D9, 0xE8742C, 0x8E44AD)[i % 5])
        val lift = 0.9f + hypot(b.x - a.x, b.z - a.z) * 0.1f
        var last = a
        for (s in 1..14) {
            val t = s / 14f
            val p = P(a.x + (b.x - a.x) * t, lift * sqrt(sin(PI * t).toFloat().coerceAtLeast(0f)), a.z + (b.z - a.z) * t)
            out.add(rod(last, p, 0.15f, color))
            last = p
        }
    }

    board.parts.forEach { part ->
        val a = top(part.holes[0])
        val b = top(part.holes[1])
        val cx = (a.x + b.x) / 2
        val cz = (a.z + b.z) / 2
        val dead = part.id in burnt
        out.add(block(cx + 0.25f, 0.06f, cz + 0.25f, 1.5f, 0.02f, 1.5f, rgb(0x000000), CYLINDER, 0f, 0.22f))
        fun legs(from: P, to: P) {
            out.add(rod(a, P(a.x, from.y, a.z), 0.09f, METAL))
            out.add(rod(P(a.x, from.y, a.z), from, 0.09f, METAL))
            out.add(rod(to, P(b.x, to.y, b.z), 0.09f, METAL))
            out.add(rod(P(b.x, to.y, b.z), b, 0.09f, METAL))
        }
        when (part.type) {
            "resistor" -> {
                val len = max(hypot(b.x - a.x, b.z - a.z), 1e-3f)
                val half = (len * 0.3f).coerceIn(0.55f, 1.3f) / len
                fun along(t: Float) = P(cx + (b.x - a.x) * t, 0.9f, cz + (b.z - a.z) * t)
                legs(along(-half), along(half))
                out.add(rod(along(-half), along(half), 0.42f, rgb(if (dead) 0x2B211BL else 0xD8B98AL)))
                var ohms = (part.params["r"] ?: 470.0).toInt()
                var zeros = 0
                while (ohms >= 100) { ohms /= 10; zeros++ }
                if (!dead) listOf(ohms / 10 to -0.6f, ohms % 10 to -0.25f, zeros to 0.1f).forEach { (d, t) ->
                    out.add(rod(along(half * t), along(half * (t + 0.18f)), 0.44f, rgb(BANDS[d])))
                }
                if (!dead) out.add(rod(along(half * 0.6f), along(half * 0.78f), 0.44f, rgb(0xC9A227)))
            }
            "led" -> {
                val glow = ((solved.current[part.id] ?: 0.0) / 0.015).toFloat().coerceIn(0f, 1f)
                val color = if (dead) rgb(0x2A1D1D) else floatArrayOf(0.55f + 0.45f * glow, 0.04f + 0.25f * glow, 0.05f + 0.15f * glow)
                legs(P(cx - 0.25f, 0.9f, cz), P(cx + 0.25f, 0.9f, cz))
                out.add(block(cx, 1f, cz, 1.45f, 0.2f, 1.45f, color, CYLINDER, glow))
                out.add(block(cx, 1.55f, cz, 1.2f, 1f, 1.2f, color, CYLINDER, glow))
                out.add(block(cx, 2.05f, cz, 1.2f, 1.2f, 1.2f, color, SPHERE, glow))
                if (glow > 0f) {
                    out.add(block(cx, 1.9f, cz, 2.6f, 2.6f, 2.6f, rgb(0xFF3B30), SPHERE, 1f, 0.22f * glow))
                    out.add(block(cx, 1.8f, cz, 4.4f, 4.4f, 4.4f, rgb(0xFF3B30), SPHERE, 1f, 0.10f * glow))
                }
            }
            else -> {
                legs(P(cx, 0.4f, cz), P(cx, 0.4f, cz))
                out.add(block(cx, 0.65f, cz, 1.8f, 0.7f, 1.8f, rgb(0x1B1D21)))
                out.add(block(cx, 1.03f, cz, 1.6f, 0.08f, 1.6f, METAL))
                out.add(block(cx, if (pressed) 1.17f else 1.35f, cz, 1f, 0.55f, 1f, rgb(0xD32F2F), CYLINDER))
            }
        }
    }
    first?.let {
        val p = it.position()
        out.add(block(p.x, 0.12f, p.z, 0.8f, 0.1f, 0.8f, rgb(0x00E5FF), CYLINDER, 1f))
    }
    return out
}

/** Triangles as x y z nx ny nz. */
private fun meshes(): List<FloatArray> {
    fun build(block: (MutableList<Float>) -> Unit) = ArrayList<Float>().also(block).toFloatArray()
    fun MutableList<Float>.v(vararg f: Float) { f.forEach { add(it) } }
    val quad = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 0, 1 to 1, 0 to 1)
    val cube = build { out ->
        for (axis in 0..2) for (s in listOf(-1f, 1f)) for ((i, j) in quad) {
            val p = FloatArray(6)
            p[axis] = s * 0.5f
            p[(axis + 1) % 3] = i - 0.5f
            p[(axis + 2) % 3] = j - 0.5f
            p[3 + axis] = s
            out.v(*p)
        }
    }
    val cylinder = build { out ->
        for (k in 0 until 20) for ((i, j) in quad) {
            val a = ((k + i) * PI / 10).toFloat()
            out.v(cos(a) / 2, j - 0.5f, sin(a) / 2, cos(a), 0f, sin(a))
        }
        for (k in 0 until 20) for (y in listOf(-0.5f, 0.5f)) {
            out.v(0f, y, 0f, 0f, y * 2, 0f)
            for (i in 0..1) {
                val a = ((k + i) * PI / 10).toFloat()
                out.v(cos(a) / 2, y, sin(a) / 2, 0f, y * 2, 0f)
            }
        }
    }
    val sphere = build { out ->
        for (lat in 0 until 10) for (k in 0 until 20) for ((i, j) in quad) {
            val t = ((lat + j) * PI / 10 - PI / 2).toFloat()
            val a = ((k + i) * PI / 10).toFloat()
            val x = cos(t) * cos(a)
            val y = sin(t)
            val z = cos(t) * sin(a)
            out.v(x / 2, y / 2, z / 2, x, y, z)
        }
    }
    return listOf(cube, cylinder, sphere)
}

private const val VS = """
uniform mat4 vp;
uniform mat4 model;
attribute vec3 pos;
attribute vec3 normal;
varying vec3 n;
void main() {
  vec3 a = model[0].xyz; vec3 b = model[1].xyz; vec3 c = model[2].xyz;
  n = a * (normal.x / dot(a, a)) + b * (normal.y / dot(b, b)) + c * (normal.z / dot(c, c));
  gl_Position = vp * model * vec4(pos, 1.0);
}
"""

private const val FS = """
precision mediump float;
uniform vec3 color;
uniform float glow;
uniform float alpha;
varying vec3 n;
void main() {
  vec3 N = normalize(n);
  vec3 L = normalize(vec3(0.4, 0.85, 0.35));
  float d = max(dot(N, L), 0.0);
  float s = pow(max(dot(N, normalize(L + vec3(0.0, 0.8, 0.5))), 0.0), 40.0);
  vec3 lit = color * (0.42 + 0.62 * d) + vec3(0.25 * s);
  gl_FragColor = vec4(mix(lit, color * 1.25, glow), alpha);
}
"""

private class GameRenderer : GLSurfaceView.Renderer {
    @Volatile var items: List<Item> = emptyList()
    @Volatile var yaw = 90f
    @Volatile var pitch = 58f
    @Volatile var zoom = 1.4f
    private var program = 0
    private var aspect = 1f
    private var buffers = IntArray(3)
    private var counts = IntArray(3)

    fun camera(ratio: Float): FloatArray {
        val radius = 20f
        val distance = radius / sin(Math.toRadians(17.5)).toFloat() / min(ratio, 1f) / zoom
        val projection = FloatArray(16)
        Matrix.perspectiveM(projection, 0, 35f, ratio, max(distance - radius * 1.5f, 1f), distance + radius * 2f)
        val view = FloatArray(16)
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, 0f, 0f, -distance)
        Matrix.rotateM(view, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(view, 0, yaw, 0f, 1f, 0f)
        return FloatArray(16).also { Matrix.multiplyMM(it, 0, projection, 0, view, 0) }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GLES20.glCreateProgram()
        listOf(GLES20.GL_VERTEX_SHADER to VS, GLES20.GL_FRAGMENT_SHADER to FS).forEach { (type, source) ->
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            GLES20.glAttachShader(program, shader)
        }
        GLES20.glLinkProgram(program)
        GLES20.glGenBuffers(3, buffers, 0)
        meshes().forEachIndexed { i, data ->
            val floats = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            floats.put(data).position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[i])
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, floats, GLES20.GL_STATIC_DRAW)
            counts[i] = data.size / 6
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / max(height, 1)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glDepthMask(true)
        GLES20.glClearColor(0.10f, 0.09f, 0.08f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "vp"), 1, false, camera(aspect), 0)
        val pos = GLES20.glGetAttribLocation(program, "pos")
        val normal = GLES20.glGetAttribLocation(program, "normal")
        val model = GLES20.glGetUniformLocation(program, "model")
        val color = GLES20.glGetUniformLocation(program, "color")
        val glow = GLES20.glGetUniformLocation(program, "glow")
        val alpha = GLES20.glGetUniformLocation(program, "alpha")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glEnableVertexAttribArray(normal)
        val (solid, clear) = items.partition { it.alpha >= 1f }
        for (list in listOf(solid, clear)) {
            if (list === clear) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
            } else GLES20.glDisable(GLES20.GL_BLEND)
            list.forEach {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[it.shape])
                GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 24, 0)
                GLES20.glVertexAttribPointer(normal, 3, GLES20.GL_FLOAT, false, 24, 12)
                GLES20.glUniformMatrix4fv(model, 1, false, it.model, 0)
                GLES20.glUniform3fv(color, 1, it.color, 0)
                GLES20.glUniform1f(glow, it.glow)
                GLES20.glUniform1f(alpha, it.alpha)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, counts[it.shape])
            }
        }
    }
}

/** Drag to turn, pinch to zoom, tap a hole. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class BreadGameView(context: Context) : GLSurfaceView(context) {
    var onHole: (Hole) -> Unit = {}
    private val renderer = GameRenderer()
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false
    private val pinch = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.zoom = (renderer.zoom * detector.scaleFactor).coerceIn(0.8f, 6f)
            requestRender()
            return true
        }
    })

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun show(items: List<Item>) {
        renderer.items = items
        requestRender()
    }

    /** The hole nearest to where the tap's ray meets the board surface. */
    private fun holeAt(x: Float, y: Float): Hole? {
        val inverse = FloatArray(16)
        if (!Matrix.invertM(inverse, 0, renderer.camera(width.toFloat() / max(height, 1)), 0)) return null
        fun unproject(z: Float): FloatArray {
            val out = FloatArray(4)
            Matrix.multiplyMV(out, 0, inverse, 0, floatArrayOf(x / width * 2 - 1, 1 - y / height * 2, z, 1f), 0)
            return floatArrayOf(out[0] / out[3], out[1] / out[3], out[2] / out[3])
        }
        val a = unproject(-1f)
        val b = unproject(1f)
        if (abs(a[1] - b[1]) < 1e-5f) return null
        val t = a[1] / (a[1] - b[1])
        val px = a[0] + (b[0] - a[0]) * t
        val pz = a[2] + (b[2] - a[2]) * t
        fun distance(h: Hole) = h.position().let { hypot(it.x - px, it.z - pz) }
        return allHoles().minByOrNull { distance(it) }?.takeIf { distance(it) < 0.7f }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(event)
        val density = resources.displayMetrics.density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                moved = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> moved = true
            MotionEvent.ACTION_MOVE -> {
                if (hypot(event.x - downX, event.y - downY) > 8 * density) moved = true
                if (moved && event.pointerCount == 1 && !pinch.isInProgress) {
                    renderer.yaw += (event.x - lastX) / density * 0.5f
                    renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.5f).coerceIn(20f, 89f)
                    requestRender()
                }
            }
            MotionEvent.ACTION_UP -> if (!moved) holeAt(event.x, event.y)?.let { onHole(it) }
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
'''

GAME.write_text(game, encoding="utf-8")
VIEW.write_text(view, encoding="utf-8")
SCREEN.write_text(screen, encoding="utf-8")
print("patched breadboard game")
