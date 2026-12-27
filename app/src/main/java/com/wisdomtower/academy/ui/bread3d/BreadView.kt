package com.wisdomtower.academy.ui.bread3d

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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val VERTEX = """
uniform mat4 mvp;
attribute vec3 pos;
attribute vec3 normal;
varying vec3 vNormal;
void main() { vNormal = normal; gl_Position = mvp * vec4(pos, 1.0); }
"""

private const val FRAGMENT = """
precision mediump float;
uniform vec3 color;
uniform vec3 light;
varying vec3 vNormal;
void main() {
  float d = abs(dot(normalize(vNormal), light));
  gl_FragColor = vec4(color * (0.55 + 0.5 * d), 1.0);
}
"""

/** One coloured box: centre and size in board units. */
private class Box3(
    val x: Float, val y: Float, val z: Float,
    val w: Float, val h: Float, val d: Float,
    val color: FloatArray
)

private fun boardBoxes(): List<Box3> {
    val body = floatArrayOf(0.90f, 0.89f, 0.84f)
    val channel = floatArrayOf(0.66f, 0.65f, 0.61f)
    val socket = floatArrayOf(0.16f, 0.17f, 0.19f)
    val red = floatArrayOf(0.85f, 0.22f, 0.22f)
    val blue = floatArrayOf(0.18f, 0.42f, 0.85f)
    val out = ArrayList<Box3>()
    out.add(Box3(0f, -0.6f, 0f, 32f, 1.2f, 20f, body))
    out.add(Box3(0f, 0.02f, 0f, 30.5f, 0.06f, 1.2f, channel))
    listOf(-9.2f to red, -6.8f to blue, 6.8f to red, 9.2f to blue).forEach { (z, color) ->
        out.add(Box3(0f, 0.02f, z, 30f, 0.06f, 0.14f, color))
    }
    allHoles().forEach {
        val p = it.position()
        out.add(Box3(p.x, 0.03f, p.z, 0.42f, 0.08f, 0.42f, socket))
    }
    return out
}

/** Unit cube as 36 vertices: x y z nx ny nz. */
private fun cube(): FloatArray {
    val corners = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to -1f, 1f to 1f, -1f to 1f)
    val data = FloatArray(36 * 6)
    var at = 0
    for (axis in 0..2) {
        for (sign in listOf(-1f, 1f)) {
            for ((a, b) in corners) {
                data[at + axis] = sign * 0.5f
                data[at + (axis + 1) % 3] = a * 0.5f
                data[at + (axis + 2) % 3] = b * 0.5f
                data[at + 3 + axis] = sign
                at += 6
            }
        }
    }
    return data
}

private class BoardRenderer : GLSurfaceView.Renderer {
    @Volatile var yaw = 90f
    @Volatile var pitch = 65f
    @Volatile var zoom = 1.3f
    private val boxes = boardBoxes()
    private var program = 0
    private var buffer = 0
    private var aspect = 1f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GLES20.glCreateProgram()
        listOf(GLES20.GL_VERTEX_SHADER to VERTEX, GLES20.GL_FRAGMENT_SHADER to FRAGMENT).forEach { (type, source) ->
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            GLES20.glAttachShader(program, shader)
        }
        GLES20.glLinkProgram(program)
        val data = cube()
        val floats = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        floats.put(data).position(0)
        val id = IntArray(1)
        GLES20.glGenBuffers(1, id, 0)
        buffer = id[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, floats, GLES20.GL_STATIC_DRAW)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / max(height, 1)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClearColor(0.07f, 0.08f, 0.10f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(program)

        val radius = 19f
        val distance = radius / sin(Math.toRadians(17.5)).toFloat() / min(aspect, 1f) / zoom
        val projection = FloatArray(16)
        Matrix.perspectiveM(projection, 0, 35f, aspect, max(distance - radius * 1.5f, 1f), distance + radius * 2f)
        val view = FloatArray(16)
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, 0f, 0f, -distance)
        Matrix.rotateM(view, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(view, 0, yaw, 0f, 1f, 0f)
        val viewProjection = FloatArray(16)
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "light"), view[2], view[6], view[10])

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        val pos = GLES20.glGetAttribLocation(program, "pos")
        val normal = GLES20.glGetAttribLocation(program, "normal")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glEnableVertexAttribArray(normal)
        GLES20.glVertexAttribPointer(normal, 3, GLES20.GL_FLOAT, false, 24, 12)

        val mvpAt = GLES20.glGetUniformLocation(program, "mvp")
        val colorAt = GLES20.glGetUniformLocation(program, "color")
        val model = FloatArray(16)
        val mvp = FloatArray(16)
        boxes.forEach { box ->
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, box.x, box.y, box.z)
            Matrix.scaleM(model, 0, box.w, box.h, box.d)
            Matrix.multiplyMM(mvp, 0, viewProjection, 0, model, 0)
            GLES20.glUniformMatrix4fv(mvpAt, 1, false, mvp, 0)
            GLES20.glUniform3fv(colorAt, 1, box.color, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        }
    }
}

/** The empty 3D breadboard. Drag to turn, pinch to zoom. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class BreadView(context: Context) : GLSurfaceView(context) {
    private val renderer = BoardRenderer()
    private var lastX = 0f
    private var lastY = 0f
    private var pinched = false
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

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_DOWN) pinched = false
        if (event.pointerCount > 1) pinched = true
        if (event.actionMasked == MotionEvent.ACTION_MOVE && !pinched) {
            val density = resources.displayMetrics.density
            renderer.yaw += (event.x - lastX) / density * 0.6f
            renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.6f).coerceIn(20f, 89f)
            requestRender()
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
