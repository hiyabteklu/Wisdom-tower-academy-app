package com.wisdomtower.academy.ui.bread3d

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.wisdomtower.academy.ui.labgames.GlbMesh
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
internal val boardItemCount: Int get() = BASE.size

internal fun breadScene(board: BreadBoard, solved: Solved, first: Hole?, burnt: Set<String>, pressed: Boolean, power: Boolean): List<Item> {
    val out = ArrayList<Item>(BASE)
    fun top(h: Hole, y: Float = 0f) = h.position().let { P(it.x, y, it.z) }

    // 9 V battery beside the board, leads into the top rails.
    out.add(block(19f, 0.9f, -8f, 3.2f, 2.6f, 4.4f, rgb(0x23262C)))
    out.add(block(19f, 1.6f, -8f, 3.25f, 0.8f, 4.45f, rgb(0xD4AF37)))
    out.add(block(18.2f, 2.35f, -9f, 0.8f, 0.4f, 0.8f, METAL, CYLINDER))
    out.add(block(18.2f, 2.35f, -7f, 1f, 0.4f, 1f, METAL, CYLINDER))
    out.add(block(19f, 2.3f, -6.1f, 0.5f, 0.2f, 0.5f, rgb(0x39E36B), SPHERE, if (power) 1f else 0f))
    listOf(Triple(Hole.Rail(RailId.TOP_PLUS, 1), -9f, 0xD32F2FL), Triple(Hole.Rail(RailId.TOP_MINUS, 1), -7f, 0x15171AL)).forEach {
        val end = top(it.first, 1.4f)
        out.add(rod(P(18.2f, 2.4f, it.second), end, 0.16f, rgb(it.third)))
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
            "capacitor" -> if (part.params["pol"] == 1.0) {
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
            "npn", "reg_7805" -> {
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
attribute vec2 uv;
varying vec2 vUv;
varying vec3 n;
void main() {
  vec3 a = model[0].xyz; vec3 b = model[1].xyz; vec3 c = model[2].xyz;
  n = a * (normal.x / dot(a, a)) + b * (normal.y / dot(b, b)) + c * (normal.z / dot(c, c));
  vUv = uv;
  gl_Position = vp * model * vec4(pos, 1.0);
}
"""

private const val FS = """
precision mediump float;
uniform vec3 color;
uniform float glow;
uniform float alpha;
uniform sampler2D tex;
uniform float textured;
varying vec2 vUv;
varying vec3 n;
void main() {
  vec3 N = normalize(n);
  vec3 L = normalize(vec3(0.4, 0.85, 0.35));
  float d = max(dot(N, L), 0.0);
  float s = pow(max(dot(N, normalize(L + vec3(0.0, 0.8, 0.5))), 0.0), 40.0);
  vec3 base = color * mix(vec3(1.0), texture2D(tex, vUv).rgb, textured);
  vec3 lit = base * (0.42 + 0.62 * d) + vec3(0.25 * s);
  gl_FragColor = vec4(mix(lit, base * 1.6, glow), alpha);
}
"""

internal class Model(val meshes: List<GlbMesh>, val matrix: FloatArray, val glow: Float)

private class GameRenderer : GLSurfaceView.Renderer {
    @Volatile var items: List<Item> = emptyList()
    @Volatile var models: List<Model> = emptyList()
    @Volatile var yaw = 90f
    @Volatile var pitch = 68f
    @Volatile var zoom = 1.6f
    @Volatile var panX = 0f
    @Volatile var panY = 0f
    private var program = 0
    private var aspect = 1f
    private var buffers = IntArray(3)
    private var counts = IntArray(3)
    private val uploaded = java.util.IdentityHashMap<GlbMesh, IntArray>()

    fun camera(ratio: Float): FloatArray {
        val radius = 20f
        val distance = radius / sin(Math.toRadians(17.5)).toFloat() / min(ratio, 1f) / zoom
        val projection = FloatArray(16)
        Matrix.perspectiveM(projection, 0, 35f, ratio, max(distance - radius * 2f, 1f), distance + radius * 3f)
        val view = FloatArray(16)
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, panX * distance * 0.63f, panY * distance * 0.63f, -distance)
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
        uploaded.clear()
        GLES20.glGenBuffers(3, buffers, 0)
        meshes().forEachIndexed { i, data ->
            fill(buffers[i], data)
            counts[i] = data.size / 6
        }
    }

    private fun fill(buffer: Int, data: FloatArray) {
        val floats = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        floats.put(data).position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, floats, GLES20.GL_STATIC_DRAW)
    }

    private fun upload(mesh: GlbMesh): IntArray = uploaded.getOrPut(mesh) {
        val id = IntArray(1)
        GLES20.glGenBuffers(1, id, 0)
        val vbo = id[0]
        fill(vbo, mesh.data)
        var texture = 0
        mesh.texture?.let { bitmap ->
            GLES20.glGenTextures(1, id, 0)
            texture = id[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            android.opengl.GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        }
        intArrayOf(vbo, texture)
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
        val uv = GLES20.glGetAttribLocation(program, "uv")
        val model = GLES20.glGetUniformLocation(program, "model")
        val color = GLES20.glGetUniformLocation(program, "color")
        val glow = GLES20.glGetUniformLocation(program, "glow")
        val alpha = GLES20.glGetUniformLocation(program, "alpha")
        val textured = GLES20.glGetUniformLocation(program, "textured")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glEnableVertexAttribArray(normal)
        fun draw(list: List<Item>) = list.forEach {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[it.shape])
            GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 24, 0)
            GLES20.glVertexAttribPointer(normal, 3, GLES20.GL_FLOAT, false, 24, 12)
            GLES20.glUniformMatrix4fv(model, 1, false, it.model, 0)
            GLES20.glUniform3fv(color, 1, it.color, 0)
            GLES20.glUniform1f(glow, it.glow)
            GLES20.glUniform1f(alpha, it.alpha)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, counts[it.shape])
        }
        val (solid, see) = items.partition { it.alpha >= 1f }
        GLES20.glDisable(GLES20.GL_BLEND)
        if (uv >= 0) GLES20.glDisableVertexAttribArray(uv)
        GLES20.glUniform1f(textured, 0f)
        draw(solid)
        if (uv >= 0) GLES20.glEnableVertexAttribArray(uv)
        models.forEach { placed ->
            placed.meshes.forEach { mesh ->
                val ids = upload(mesh)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
                GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 32, 0)
                GLES20.glVertexAttribPointer(normal, 3, GLES20.GL_FLOAT, false, 32, 12)
                if (uv >= 0) GLES20.glVertexAttribPointer(uv, 2, GLES20.GL_FLOAT, false, 32, 24)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[1])
                GLES20.glUniform1f(textured, if (ids[1] == 0) 0f else 1f)
                GLES20.glUniformMatrix4fv(model, 1, false, placed.matrix, 0)
                GLES20.glUniform3fv(color, 1, mesh.color, 0)
                GLES20.glUniform1f(glow, placed.glow)
                GLES20.glUniform1f(alpha, 1f)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.data.size / 8)
            }
        }
        if (uv >= 0) GLES20.glDisableVertexAttribArray(uv)
        GLES20.glUniform1f(textured, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        draw(see)
    }
}

/** Drag from a hole or part to work on it; drag beside the board to turn; two fingers move and zoom. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class BreadGameView(context: Context) : GLSurfaceView(context) {
    var onDown: (Hole) -> Boolean = { false }
    var onDrag: (Hole?) -> Unit = {}
    var onUp: (Hole?, Boolean) -> Unit = { _, _ -> }
    private val renderer = GameRenderer()
    private var lastX = 0f
    private var lastY = 0f
    private var claimed = false
    private var two = false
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

    fun show(items: List<Item>, models: List<Model>) {
        renderer.items = items
        renderer.models = models
        requestRender()
    }

    fun holeAt(x: Float, y: Float): Hole? {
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
        return allHoles().minByOrNull { distance(it) }?.takeIf { distance(it) < 0.8f }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(event)
        var x = 0f
        var y = 0f
        for (i in 0 until event.pointerCount) {
            x += event.getX(i) / event.pointerCount
            y += event.getY(i) / event.pointerCount
        }
        val density = resources.displayMetrics.density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                two = false
                claimed = holeAt(x, y)?.let(onDown) ?: false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                two = true
                if (claimed) onUp(null, false)
                claimed = false
            }
            MotionEvent.ACTION_MOVE -> if (claimed) onDrag(holeAt(x, y)) else {
                if (event.pointerCount > 1) {
                    renderer.panX += (x - lastX) / max(height, 1)
                    renderer.panY -= (y - lastY) / max(height, 1)
                } else if (!two) {
                    renderer.yaw += (x - lastX) / density * 0.5f
                    renderer.pitch = (renderer.pitch + (y - lastY) / density * 0.5f).coerceIn(25f, 89f)
                }
                requestRender()
            }
            MotionEvent.ACTION_UP -> if (claimed) onUp(holeAt(x, y), y > height)
            MotionEvent.ACTION_CANCEL -> if (claimed) onUp(null, false)
        }
        if (event.actionMasked == MotionEvent.ACTION_POINTER_UP) {
            val rest = if (event.actionIndex == 0) 1 else 0
            x = event.getX(rest)
            y = event.getY(rest)
        }
        lastX = x
        lastY = y
        return true
    }
}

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

internal fun leadItem(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Item =
    rod(P(x1, y1, z1), P(x2, y2, z2), 0.08f, METAL)

internal fun haloItem(holes: List<Hole>, glow: Float): Item {
    val a = holes.first().position()
    val b = holes.last().position()
    return block((a.x + b.x) / 2, 2.2f, (a.z + b.z) / 2, 3.6f, 3.6f, 3.6f, rgb(0xFF3B30L), SPHERE, 1f, 0.25f * glow)
}
