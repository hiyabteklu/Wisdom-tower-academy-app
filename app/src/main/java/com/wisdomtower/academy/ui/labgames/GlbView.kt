package com.wisdomtower.academy.ui.labgames

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val VERTEX = """
uniform mat4 mvp;
attribute vec3 pos;
attribute vec3 normal;
attribute vec2 uv;
varying vec3 vNormal;
varying vec2 vUv;
void main() { vNormal = normal; vUv = uv; gl_Position = mvp * vec4(pos, 1.0); }
"""

private const val FRAGMENT = """
precision mediump float;
uniform vec3 color;
uniform vec3 light;
uniform sampler2D tex;
uniform float textured;
varying vec3 vNormal;
varying vec2 vUv;
void main() {
  vec3 base = color * mix(vec3(1.0), texture2D(tex, vUv).rgb, textured);
  float d = abs(dot(normalize(vNormal), light));
  gl_FragColor = vec4(base * (0.45 + 0.65 * d), 1.0);
}
"""

private class Uploaded(val vbo: Int, val count: Int, val texture: Int, val color: FloatArray)

internal class PartRenderer : GLSurfaceView.Renderer {
    @Volatile var meshes: List<GlbMesh> = emptyList()
    @Volatile var dirty = false
    @Volatile var yaw = 0f
    @Volatile var pitch = 25f
    @Volatile var zoom = 1f
    @Volatile var clear = floatArrayOf(0.11f, 0.12f, 0.15f)
    private var program = 0
    private var aspect = 1f
    private var radius = 1f
    private val center = FloatArray(3)
    private var uploaded = emptyList<Uploaded>()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GLES20.glCreateProgram()
        listOf(GLES20.GL_VERTEX_SHADER to VERTEX, GLES20.GL_FRAGMENT_SHADER to FRAGMENT).forEach { (type, source) ->
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            GLES20.glAttachShader(program, shader)
        }
        GLES20.glLinkProgram(program)
        uploaded = emptyList()
        dirty = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / max(height, 1)
    }

    private fun upload() {
        uploaded.forEach {
            GLES20.glDeleteBuffers(1, intArrayOf(it.vbo), 0)
            if (it.texture != 0) GLES20.glDeleteTextures(1, intArrayOf(it.texture), 0)
        }
        val low = FloatArray(3) { Float.MAX_VALUE }
        val high = FloatArray(3) { -Float.MAX_VALUE }
        uploaded = meshes.map { mesh ->
            for (i in mesh.data.indices step 8) for (c in 0..2) {
                low[c] = min(low[c], mesh.data[i + c])
                high[c] = max(high[c], mesh.data[i + c])
            }
            val floats = ByteBuffer.allocateDirect(mesh.data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            floats.put(mesh.data).position(0)
            val id = IntArray(1)
            GLES20.glGenBuffers(1, id, 0)
            val vbo = id[0]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, mesh.data.size * 4, floats, GLES20.GL_STATIC_DRAW)
            var texture = 0
            mesh.texture?.let { bitmap ->
                GLES20.glGenTextures(1, id, 0)
                texture = id[0]
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
                val pot = bitmap.width and (bitmap.width - 1) == 0 && bitmap.height and (bitmap.height - 1) == 0
                val wrap = if (pot) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            }
            Uploaded(vbo, mesh.data.size / 8, texture, mesh.color)
        }
        if (uploaded.isNotEmpty()) {
            for (c in 0..2) center[c] = (low[c] + high[c]) / 2f
            val x = high[0] - low[0]
            val y = high[1] - low[1]
            val z = high[2] - low[2]
            radius = max(sqrt(x * x + y * y + z * z) / 2f, 1e-4f)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        if (dirty) { dirty = false; upload() }
        GLES20.glClearColor(clear[0], clear[1], clear[2], if (clear.size > 3) clear[3] else 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(program)

        val distance = radius / sin(Math.toRadians(17.5)).toFloat() / min(aspect, 1f) / zoom
        val projection = FloatArray(16)
        Matrix.perspectiveM(projection, 0, 35f, aspect, max(distance - radius * 1.5f, radius * 0.05f), distance + radius * 2f)
        val view = FloatArray(16)
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, 0f, 0f, -distance)
        Matrix.rotateM(view, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(view, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(view, 0, -center[0], -center[1], -center[2])
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "mvp"), 1, false, mvp, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "light"), view[2], view[6], view[10])

        val attributes = listOf("pos" to 3, "normal" to 3, "uv" to 2).map { GLES20.glGetAttribLocation(program, it.first) to it.second }
        uploaded.forEach { mesh ->
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vbo)
            var offset = 0
            attributes.forEach { (location, size) ->
                if (location >= 0) {
                    GLES20.glEnableVertexAttribArray(location)
                    GLES20.glVertexAttribPointer(location, size, GLES20.GL_FLOAT, false, 32, offset)
                }
                offset += size * 4
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mesh.texture)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "textured"), if (mesh.texture == 0) 0f else 1f)
            GLES20.glUniform3fv(GLES20.glGetUniformLocation(program, "color"), 1, mesh.color, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.count)
        }
    }
}

/** Drag to rotate, pinch to zoom. Draws only when something changes. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class GlbView(context: Context) : GLSurfaceView(context) {
    private val renderer = PartRenderer()
    private var lastX = 0f
    private var lastY = 0f
    private var pinched = false

    fun setBackdrop(gray: Float) {
        renderer.clear = floatArrayOf(gray, gray, gray)
    }
    private val pinch = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.zoom = (renderer.zoom * detector.scaleFactor).coerceIn(0.5f, 5f)
            requestRender()
            return true
        }
    })

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun show(meshes: List<GlbMesh>) {
        if (renderer.meshes === meshes) return
        renderer.meshes = meshes
        renderer.yaw = 0f
        renderer.pitch = 25f
        renderer.zoom = 1f
        renderer.dirty = true
        requestRender()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_DOWN) pinched = false
        if (event.pointerCount > 1) pinched = true
        if (event.actionMasked == MotionEvent.ACTION_MOVE && !pinched) {
            val density = resources.displayMetrics.density
            renderer.yaw += (event.x - lastX) / density * 0.6f
            renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.6f).coerceIn(-85f, 85f)
            requestRender()
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
