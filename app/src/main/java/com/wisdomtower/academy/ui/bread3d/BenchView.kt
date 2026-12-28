package com.wisdomtower.academy.ui.bread3d

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.view.MotionEvent
import com.wisdomtower.academy.ui.labgames.GlbMesh
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

private const val BOX = 0
private const val TUBE = 1
private const val BALL = 2

/** Starting camera for a stage. [shiftY] moves the picture in screen units of -1..1. */
internal class BenchCamera(
    val radius: Float,
    val yaw: Float,
    val pitch: Float,
    val shiftY: Float = 0f,
    val orbit: Boolean = true,
    val minPitch: Float = -180f,
    val maxPitch: Float = 180f
)

private fun shapes(): List<FloatArray> {
    fun build(fill: (MutableList<Float>) -> Unit) = ArrayList<Float>().also(fill).toFloatArray()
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
    val tube = build { out ->
        for (k in 0 until 32) for ((i, j) in quad) {
            val a = ((k + i) * PI / 16).toFloat()
            out.v(cos(a) / 2, j - 0.5f, sin(a) / 2, cos(a), 0f, sin(a))
        }
        for (k in 0 until 32) for (y in listOf(-0.5f, 0.5f)) {
            out.v(0f, y, 0f, 0f, y * 2, 0f)
            for (i in 0..1) {
                val a = ((k + i) * PI / 16).toFloat()
                out.v(cos(a) / 2, y, sin(a) / 2, 0f, y * 2, 0f)
            }
        }
    }
    val ball = build { out ->
        for (lat in 0 until 16) for (k in 0 until 32) for ((i, j) in quad) {
            val t = ((lat + j) * PI / 16 - PI / 2).toFloat()
            val a = ((k + i) * PI / 16).toFloat()
            val x = cos(t) * cos(a)
            val y = sin(t)
            val z = cos(t) * sin(a)
            out.v(x / 2, y / 2, z / 2, x, y, z)
        }
    }
    return listOf(cube, tube, ball)
}

private const val BENCH_VS = """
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

private const val BENCH_FS = """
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

private class BenchRenderer : GLSurfaceView.Renderer {
    @Volatile var items: List<Item> = emptyList()
    @Volatile var models: List<Model> = emptyList()
    @Volatile var radius = 14f
    @Volatile var yaw = 0f
    @Volatile var pitch = 30f
    @Volatile var roll = 0f
    @Volatile var zoom = 1f
    @Volatile var shiftX = 0f
    @Volatile var shiftY = 0f
    @Volatile var clearR = 0.10f
    @Volatile var clearG = 0.11f
    @Volatile var clearB = 0.13f
    private var program = 0
    private var aspect = 1f
    private val buffers = IntArray(3)
    private val counts = IntArray(3)
    private val uploaded = java.util.IdentityHashMap<GlbMesh, IntArray>()

    /** Zoom narrows the lens instead of moving the camera, so close zoom never cuts into the model. */
    fun camera(ratio: Float): FloatArray {
        val half = tan(Math.toRadians(17.5)).toFloat()
        val distance = radius / half
        val vertical = half / zoom / min(ratio, 1f)
        val fov = (2.0 * Math.toDegrees(atan(vertical.toDouble()))).toFloat()
        val projection = FloatArray(16)
        Matrix.perspectiveM(projection, 0, fov, ratio, max(distance - radius * 2.6f, distance * 0.05f), distance + radius * 3f)
        val shift = FloatArray(16)
        Matrix.setIdentityM(shift, 0)
        shift[12] = shiftX
        shift[13] = shiftY
        val lens = FloatArray(16)
        Matrix.multiplyMM(lens, 0, shift, 0, projection, 0)
        val view = FloatArray(16)
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, 0f, 0f, -distance)
        Matrix.rotateM(view, 0, roll, 0f, 0f, 1f)
        Matrix.rotateM(view, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(view, 0, yaw, 0f, 1f, 0f)
        return FloatArray(16).also { Matrix.multiplyMM(it, 0, lens, 0, view, 0) }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GLES20.glCreateProgram()
        listOf(GLES20.GL_VERTEX_SHADER to BENCH_VS, GLES20.GL_FRAGMENT_SHADER to BENCH_FS).forEach { (type, source) ->
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            GLES20.glAttachShader(program, shader)
        }
        GLES20.glLinkProgram(program)
        uploaded.clear()
        GLES20.glGenBuffers(3, buffers, 0)
        shapes().forEachIndexed { i, data ->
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
        GLES20.glClearColor(clearR, clearG, clearB, 1f)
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

/**
 * One finger turns, two fingers zoom, move and twist, double tap resets, a quick side flick changes page.
 * [onGrab] may claim a touch (switch, probe, battery) before the camera uses it.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class BenchView(context: Context) : GLSurfaceView(context) {
    var onGrab: (Float, Float) -> Boolean = { _, _ -> false }
    var onHold: (Float, Float) -> Unit = { _, _ -> }
    var onRelease: (Float, Float) -> Unit = { _, _ -> }
    var onTap: (Float, Float) -> Unit = { _, _ -> }
    var onFlick: (Int) -> Unit = {}
    var onCamera: () -> Unit = {}
    private val renderer = BenchRenderer()
    private var home: BenchCamera? = null
    private val density = resources.displayMetrics.density
    private var startX = 0f
    private var startY = 0f
    private var startTime = 0L
    private var startYaw = 0f
    private var startPitch = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var span = 0f
    private var angle = 0f
    private var claimed = false
    private var multi = false
    private var lastTap = 0L
    private var introRunning = false
    private var introStartMs = 0L
    private val introDurationMs = 950L
    private val introTicker = object : Runnable {
        override fun run() {
            val camera = home ?: run {
                introRunning = false
                return
            }
            if (!introRunning) return
            val elapsed = SystemClock.uptimeMillis() - introStartMs
            val t = (elapsed.toFloat() / introDurationMs).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            val startYaw = camera.yaw - 125f
            val startPitch = (camera.pitch - 30f).coerceIn(camera.minPitch, camera.maxPitch)
            renderer.yaw = startYaw + (camera.yaw - startYaw) * eased
            renderer.pitch = startPitch + (camera.pitch - startPitch) * eased
            renderer.zoom = 0.88f + 0.12f * eased
            changed()
            if (t < 1f) {
                postOnAnimation(this)
            } else {
                introRunning = false
            }
        }
    }

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun frame(camera: BenchCamera, animateIntro: Boolean = true) {
        if (home != null) return
        home = camera
        renderer.radius = camera.radius
        renderer.shiftY = camera.shiftY
        renderer.shiftX = 0f
        renderer.roll = 0f
        if (animateIntro) {
            introStartMs = SystemClock.uptimeMillis()
            introRunning = true
            renderer.yaw = camera.yaw - 125f
            renderer.pitch = (camera.pitch - 30f).coerceIn(camera.minPitch, camera.maxPitch)
            renderer.zoom = 0.88f
            changed()
            removeCallbacks(introTicker)
            postOnAnimation(introTicker)
        } else {
            reset()
        }
    }

    private fun cancelIntro() {
        if (!introRunning) return
        introRunning = false
        removeCallbacks(introTicker)
    }

    override fun onDetachedFromWindow() {
        cancelIntro()
        super.onDetachedFromWindow()
    }

    private fun reset() {
        cancelIntro()
        val camera = home ?: return
        renderer.radius = camera.radius
        renderer.yaw = camera.yaw
        renderer.pitch = camera.pitch
        renderer.shiftY = camera.shiftY
        renderer.shiftX = 0f
        renderer.roll = 0f
        renderer.zoom = 1f
        changed()
    }

    private fun changed() {
        requestRender()
        post { onCamera() }
    }

    fun setClearColor(r: Float, g: Float, b: Float) {
        if (renderer.clearR == r && renderer.clearG == g && renderer.clearB == b) return
        renderer.clearR = r
        renderer.clearG = g
        renderer.clearB = b
        requestRender()
    }

    fun show(items: List<Item>, models: List<Model>) {
        renderer.items = items
        renderer.models = models
        requestRender()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        post { onCamera() }
    }

    private fun matrix() = renderer.camera(width.toFloat() / max(height, 1))

    /** Screen position of a world point, or null when it is behind the camera. */
    fun screenOf(x: Float, y: Float, z: Float): Pair<Float, Float>? {
        if (width == 0 || height == 0) return null
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, matrix(), 0, floatArrayOf(x, y, z, 1f), 0)
        if (out[3] <= 0f) return null
        return (out[0] / out[3] + 1f) / 2f * width to (1f - out[1] / out[3]) / 2f * height
    }

    fun holeAt(x: Float, y: Float): Hole? {
        if (width == 0 || height == 0) return null
        val inverse = FloatArray(16)
        if (!Matrix.invertM(inverse, 0, matrix(), 0)) return null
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
        return allHoles().minByOrNull { distance(it) }?.takeIf { distance(it) < 0.9f }
    }

    private fun pair(event: MotionEvent): FloatArray {
        val dx = event.getX(1) - event.getX(0)
        val dy = event.getY(1) - event.getY(0)
        return floatArrayOf((event.getX(0) + event.getX(1)) / 2, (event.getY(0) + event.getY(1)) / 2,
            max(hypot(dx, dy), 1f), Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat())
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        val camera = home ?: return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelIntro()
                startX = event.x
                startY = event.y
                lastX = event.x
                lastY = event.y
                startTime = event.eventTime
                startYaw = renderer.yaw
                startPitch = renderer.pitch
                multi = false
                claimed = onGrab(event.x, event.y)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                cancelIntro()
                if (claimed) onRelease(-1f, -1f)
                claimed = false
                multi = true
                val p = pair(event)
                lastX = p[0]
                lastY = p[1]
                span = p[2]
                angle = p[3]
            }
            MotionEvent.ACTION_MOVE -> if (claimed) {
                onHold(event.x, event.y)
            } else if (event.pointerCount >= 2) {
                val p = pair(event)
                val next = (renderer.zoom * p[2] / span).coerceIn(0.5f, 30f)
                val factor = next / renderer.zoom
                val focusX = p[0] / width * 2 - 1
                val focusY = 1 - p[1] / height * 2
                renderer.shiftX = focusX + (renderer.shiftX - focusX) * factor + (p[0] - lastX) * 2 / width
                renderer.shiftY = focusY + (renderer.shiftY - focusY) * factor - (p[1] - lastY) * 2 / height
                renderer.zoom = next
                if (camera.orbit) {
                    var turn = p[3] - angle
                    if (turn > 180f) turn -= 360f
                    if (turn < -180f) turn += 360f
                    renderer.roll -= turn
                }
                lastX = p[0]
                lastY = p[1]
                span = p[2]
                angle = p[3]
                changed()
            } else if (!multi) {
                if (camera.orbit) {
                    renderer.yaw += (event.x - lastX) / density * 0.6f
                    renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.6f).coerceIn(camera.minPitch, camera.maxPitch)
                    changed()
                }
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_UP -> if (claimed) {
                claimed = false
                onRelease(event.x, event.y)
            } else if (!multi) {
                val dx = event.x - startX
                val dy = event.y - startY
                if (event.eventTime - startTime < 260 && abs(dx) > 70 * density && abs(dx) > 2 * abs(dy)) {
                    renderer.yaw = startYaw
                    renderer.pitch = startPitch
                    changed()
                    onFlick(if (dx < 0) 1 else -1)
                } else if (hypot(dx, dy) < 10 * density) {
                    if (event.eventTime - lastTap < 300) reset() else onTap(event.x, event.y)
                    lastTap = event.eventTime
                }
            }
            MotionEvent.ACTION_CANCEL -> if (claimed) {
                claimed = false
                onRelease(-1f, -1f)
            }
        }
        return true
    }
}

private fun tint(hex: Long) = floatArrayOf(((hex shr 16) and 255) / 255f, ((hex shr 8) and 255) / 255f, (hex and 255) / 255f)

private fun solid(shape: Int, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Long, glow: Float = 0f, alpha: Float = 1f) =
    Item(shape, floatArrayOf(w, 0f, 0f, 0f, 0f, h, 0f, 0f, 0f, 0f, d, 0f, x, y, z, 1f), tint(color), glow, alpha)

/** A screw-base lamp standing at (x, 0, z). [glow] is 0..1. */
internal fun bulbItems(x: Float, z: Float, glow: Float): List<Item> {
    val out = ArrayList<Item>()
    out.add(solid(TUBE, x, 0.3f, z, 0.7f, 0.5f, 0.7f, 0x2A2C31L))
    out.add(solid(TUBE, x, 1.05f, z, 1.5f, 1.1f, 1.5f, 0xB9A77CL))
    listOf(0.75f, 1.05f, 1.35f).forEach { out.add(solid(TUBE, x, it, z, 1.66f, 0.12f, 1.66f, 0x8D7D57L)) }
    out.add(leadItem(x - 0.25f, 1.5f, z, x - 0.55f, 3.5f, z))
    out.add(leadItem(x + 0.25f, 1.5f, z, x + 0.55f, 3.5f, z))
    out.add(solid(BOX, x, 3.5f, z, 1.2f, 0.14f, 0.14f, if (glow > 0.02f) 0xFFF4C2L else 0x6B5A48L, glow))
    val glass = if (glow > 0.02f) 0xFFC53DL else 0xCFE3F0L
    out.add(solid(BALL, x, 2.1f, z, 1.8f, 1.6f, 1.8f, glass, glow, 0.25f + 0.2f * glow))
    out.add(solid(BALL, x, 3.5f, z, 3.4f, 3.4f, 3.4f, glass, glow, 0.25f + 0.25f * glow))
    if (glow > 0.02f) {
        out.add(solid(BALL, x, 3.5f, z, 5.2f, 5.2f, 5.2f, 0xFFD86BL, 1f, 0.16f * glow))
        out.add(solid(BALL, x, 3.5f, z, 8f, 8f, 8f, 0xFFD86BL, 1f, 0.08f * glow))
    }
    return out
}

/** A white wall switch with a rocker that tilts when on. */
internal fun switchItems(x: Float, z: Float, on: Boolean): List<Item> {
    val rocker = FloatArray(16)
    Matrix.setIdentityM(rocker, 0)
    Matrix.translateM(rocker, 0, x, 0.85f, z)
    Matrix.rotateM(rocker, 0, if (on) -13f else 13f, 0f, 0f, 1f)
    Matrix.scaleM(rocker, 0, 1.8f, 0.55f, 1.6f)
    return listOf(
        solid(BOX, x, 0.35f, z, 3.4f, 0.6f, 2.4f, 0xDADCE0L),
        solid(TUBE, x - 1.35f, 0.68f, z, 0.35f, 0.1f, 0.35f, 0x8A9099L),
        solid(TUBE, x + 1.35f, 0.68f, z, 0.35f, 0.1f, 0.35f, 0x8A9099L),
        Item(BOX, rocker, tint(0xFAFAFAL), 0f, 1f)
    )
}

/** Moves finished items by [group]. */
internal fun transformed(items: List<Item>, group: FloatArray): List<Item> = items.map {
    val out = FloatArray(16)
    Matrix.multiplyMM(out, 0, group, 0, it.model, 0)
    Item(it.shape, out, it.color, it.glow, it.alpha)
}

private fun bounds(meshes: List<GlbMesh>): Pair<FloatArray, FloatArray> {
    val low = FloatArray(3) { Float.MAX_VALUE }
    val high = FloatArray(3) { -Float.MAX_VALUE }
    meshes.forEach { m ->
        for (i in m.data.indices step 8) for (c in 0..2) {
            low[c] = min(low[c], m.data[i + c])
            high[c] = max(high[c], m.data[i + c])
        }
    }
    return low to high
}

/** A part centred on the origin of [group] and scaled so its longest side is [size]. */
internal fun showcaseModel(meshes: List<GlbMesh>, group: FloatArray, size: Float): Model {
    val (low, high) = bounds(meshes)
    val long = maxOf(high[0] - low[0], high[1] - low[1], high[2] - low[2], 1e-6f)
    val matrix = group.copyOf()
    Matrix.scaleM(matrix, 0, size / long, size / long, size / long)
    Matrix.translateM(matrix, 0, -(low[0] + high[0]) / 2, -(low[1] + high[1]) / 2, -(low[2] + high[2]) / 2)
    return Model(meshes, matrix, 0f)
}

/** Puts the real GLB model on its holes. Leads are added so both ends reach the board. */
internal fun mountedModel(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean, leads: MutableList<Item>): Model {
    val (low, high) = bounds(meshes)
    val ex = high[0] - low[0]
    val ey = high[1] - low[1]
    val ez = high[2] - low[2]
    val first = part.holes.first().position()
    val last = part.holes.last().position()
    val dx = last.x - first.x
    val dz = last.z - first.z
    val gap = hypot(dx, dz)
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
    val yaw = Math.toDegrees(atan2(-dz.toDouble(), dx.toDouble())).toFloat() + if (ez > ex) 90f else 0f
    val matrix = FloatArray(16)
    Matrix.setIdentityM(matrix, 0)
    Matrix.translateM(matrix, 0, cx, lift, cz)
    Matrix.rotateM(matrix, 0, yaw, 0f, 1f, 0f)
    Matrix.scaleM(matrix, 0, scale, scale, scale)
    Matrix.translateM(matrix, 0, -(low[0] + high[0]) / 2, -low[1], -(low[2] + high[2]) / 2)
    val reach = min(long * scale / 2, gap / 2)
    part.holes.forEachIndexed { i, hole ->
        val p = hole.position()
        val t = if (part.holes.size == 1 || gap == 0f) 0f else i.toFloat() / (part.holes.size - 1) * 2 - 1
        val endX = cx + dx / max(gap, 1e-3f) * reach * t
        val endZ = cz + dz / max(gap, 1e-3f) * reach * t
        leads.add(leadItem(p.x, 0f, p.z, endX, if (lying) lift + ey * scale / 2 else 0.5f, endZ))
    }
    return Model(meshes, matrix, glow)
}
