package com.wisdomtower.academy.ui.labgames

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.provider.Settings
import android.view.MotionEvent
import android.view.TextureView
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.abs
import kotlin.math.floor

/** Triangles of a box, tilted by [tilt] around the z axis. */
private fun box(cx: Float, cy: Float, w: Float, h: Float, d: Float, tilt: Float, color: FloatArray): GlbMesh {
    val data = ArrayList<Float>()
    val cos = kotlin.math.cos(tilt)
    val sin = kotlin.math.sin(tilt)
    val half = floatArrayOf(w / 2, h / 2, d / 2)
    val quad = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to -1f, 1f to 1f, -1f to 1f)
    for (axis in 0..2) for (side in listOf(-1f, 1f)) for ((i, j) in quad) {
        val p = FloatArray(3)
        val n = FloatArray(3)
        p[axis] = side * half[axis]
        p[(axis + 1) % 3] = i * half[(axis + 1) % 3]
        p[(axis + 2) % 3] = j * half[(axis + 2) % 3]
        n[axis] = side
        data.addAll(listOf(
            cx + p[0] * cos - p[1] * sin, cy + p[0] * sin + p[1] * cos, p[2],
            n[0] * cos - n[1] * sin, n[0] * sin + n[1] * cos, n[2], 0f, 0f
        ))
    }
    return GlbMesh(data.toFloatArray(), color, null)
}

/** The toggle switch has no model file, so its icon is built here. */
private val SWITCH_MESHES by lazy {
    listOf(
        box(0f, 0f, 3.4f, 0.8f, 2.4f, 0f, floatArrayOf(0.62f, 0.65f, 0.7f)),
        box(0f, 0.65f, 1.9f, 0.6f, 1.6f, 0.25f, floatArrayOf(0.97f, 0.97f, 0.97f))
    )
}

/** An endless row of turning parts. It drifts by itself, can be dragged, and a tap picks one. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
private class PartStripView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    @Volatile var parts: List<List<GlbMesh>> = emptyList()
    var names: List<String> = emptyList()
    var onPick: (Int) -> Unit = {}

    private val density = resources.displayMetrics.density
    private val tile = (76 * density).toInt()
    private val animate =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    @Volatile private var scroll = 0f
    @Volatile private var restUntil = 0L
    @Volatile private var running = false
    @Volatile private var wide = 0
    @Volatile private var high = 0
    private var thread: Thread? = null
    private var downX = 0f
    private var lastX = 0f
    private var dragged = false

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        wide = width
        high = height
        running = true
        thread = Thread { draw(surface) }.also { it.start() }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        wide = width
        high = height
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        running = false
        thread?.join(500)
        thread = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                lastX = event.x
                dragged = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - downX) > 8 * density) dragged = true
                if (dragged) scroll += lastX - event.x
                lastX = event.x
            }
            MotionEvent.ACTION_UP -> if (!dragged && parts.isNotEmpty()) {
                val index = floor((scroll + event.x) / tile).toInt().mod(parts.size)
                Toast.makeText(context, names.getOrElse(index) { "" }, Toast.LENGTH_SHORT).show()
                onPick(index)
            }
        }
        restUntil = System.currentTimeMillis() + 2500L
        return true
    }

    private fun draw(surface: SurfaceTexture) {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(display, version, 0, version, 1)
        val wanted = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, 16, EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val found = IntArray(1)
        EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, found, 0)
        val config = configs[0] ?: return
        val egl = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
        )
        val window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        EGL14.eglMakeCurrent(display, window, window, egl)

        val slots = ArrayList<PartRenderer>()
        var yaw = 0f
        while (running) {
            val shown = parts
            if (windowVisibility == View.VISIBLE && shown.isNotEmpty() && wide > 0) {
                while (slots.size < shown.size) {
                    slots.add(PartRenderer().also {
                        it.clear = floatArrayOf(0f, 0f, 0f, 0f)
                        it.onSurfaceCreated(null, null)
                    })
                }
                if (animate && System.currentTimeMillis() > restUntil) scroll += 0.6f * density
                val from = scroll
                var i = floor(from / tile).toInt()
                GLES20.glEnable(GLES20.GL_SCISSOR_TEST)
                while (i * tile - from < wide) {
                    val index = i.mod(shown.size)
                    val renderer = slots[index]
                    if (renderer.meshes !== shown[index]) {
                        renderer.meshes = shown[index]
                        renderer.dirty = true
                    }
                    val left = (i * tile - from).toInt()
                    renderer.yaw = yaw + index * 30f
                    renderer.pitch = 25f
                    renderer.onSurfaceChanged(null, tile, high)
                    GLES20.glViewport(left, 0, tile, high)
                    GLES20.glScissor(left, 0, tile, high)
                    renderer.onDrawFrame(null)
                    i++
                }
                EGL14.eglSwapBuffers(display, window)
                if (animate) yaw = (yaw + 2f) % 360f
            }
            try {
                Thread.sleep(32)
            } catch (e: InterruptedException) {
                break
            }
        }
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, window)
        EGL14.eglDestroyContext(display, egl)
        EGL14.eglReleaseThread()
    }
}

/** [files] names a model in [library] for each item, or "switch" for the built-in toggle. */
@Composable
internal fun PartStrip(
    files: List<String>,
    names: List<String>,
    library: Map<String, List<GlbMesh>>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { PartStripView(it) },
        update = { view ->
            view.names = names
            view.onPick = onPick
            view.parts = files.map { if (it == "switch") SWITCH_MESHES else library[it].orEmpty() }
        },
        modifier = modifier.height(72.dp)
    )
}
