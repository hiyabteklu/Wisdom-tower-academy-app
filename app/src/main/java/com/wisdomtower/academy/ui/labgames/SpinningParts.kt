package com.wisdomtower.academy.ui.labgames

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.provider.Settings
import android.view.TextureView
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Four parts side by side on a transparent surface, so the card stays visible behind them. */
private class PartRowView(context: Context, private val animate: Boolean) :
    TextureView(context), TextureView.SurfaceTextureListener {

    @Volatile var group: List<List<GlbMesh>> = emptyList()
    @Volatile private var running = false
    @Volatile private var wide = 0
    @Volatile private var high = 0
    private var thread: Thread? = null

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

        val slots = List(4) {
            PartRenderer().also {
                it.clear = floatArrayOf(0f, 0f, 0f, 0f)
                it.onSurfaceCreated(null, null)
            }
        }
        var yaw = 0f
        while (running) {
            val parts = group
            if (windowVisibility == View.VISIBLE && parts.size == 4) {
                val slot = wide / 4
                GLES20.glEnable(GLES20.GL_SCISSOR_TEST)
                slots.forEachIndexed { i, renderer ->
                    if (renderer.meshes !== parts[i]) {
                        renderer.meshes = parts[i]
                        renderer.dirty = true
                    }
                    renderer.yaw = yaw + i * 45f
                    renderer.onSurfaceChanged(null, slot, high)
                    GLES20.glViewport(i * slot, 0, slot, high)
                    GLES20.glScissor(i * slot, 0, slot, high)
                    renderer.onDrawFrame(null)
                }
                EGL14.eglSwapBuffers(display, window)
                if (animate) yaw += 1.2f
            }
            try {
                Thread.sleep(16)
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

@Composable
internal fun SpinningParts() {
    val context = LocalContext.current
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    var view by remember { mutableStateOf<PartRowView?>(null) }

    AndroidView(
        factory = { PartRowView(it, animate).also { created -> view = created } },
        modifier = Modifier.fillMaxSize()
    )

    LaunchedEffect(view) {
        val target = view ?: return@LaunchedEffect
        val parts = withContext(Dispatchers.IO) {
            listOf(
                "led", "resistor_axial", "capacitor_electrolytic", "to92",
                "inductor_radial", "diode_switching", "capacitor_ceramic", "to220",
                "resistor_axial_blue", "push_button", "capacitor_film", "breadboard"
            ).mapNotNull { file ->
                runCatching {
                    val bytes = context.assets.open("lab_games/parts/$file.glb").use { it.readBytes() }
                    readGlb(bytes, keepLayout = false)
                }.getOrNull()
            }
        }
        val groups = parts.chunked(4).filter { it.size == 4 }
        if (groups.isEmpty()) return@LaunchedEffect
        var index = 0
        while (true) {
            target.group = groups[index % groups.size]
            if (!animate) break
            delay(5000)
            index++
        }
    }
}
