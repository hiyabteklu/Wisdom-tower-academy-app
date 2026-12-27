#!/usr/bin/env python3
"""Lab cards: a physical oscilloscope, four cut-out 3D parts turning on the card itself,
and Back returns from workspace/games to the two cards. Run from the repo root."""
from pathlib import Path
import sys

J = "app/src/main/java/com/wisdomtower/academy/ui/"
LAND = J + "labgames/LabLanding.kt"
GLB = J + "labgames/GlbView.kt"
HOST = J + "lab/LabHost.kt"
SWITCH = J + "lab3/Lab3Switch.kt"
SPIN = J + "labgames/SpinningParts.kt"

files = {p: Path(p).read_text(encoding="utf-8") for p in (LAND, GLB, HOST, SWITCH)}

if Path(SPIN).exists():
    print("already patched")
    sys.exit(0)


def replace(path, old, new):
    count = files[path].count(old)
    if count != 1:
        sys.exit(f"STOP: expected 1 match, found {count} in {path}: {old[:60]!r}")
    files[path] = files[path].replace(old, new)


# Back button
replace(SWITCH, "@Composable\nfun LabScreenSwitch(",
        "/** Back from the workspace or games returns to the two cards. False when already there. */\n"
        "fun labBackToLanding(): Boolean {\n"
        "    if (labSection == \"landing\") return false\n"
        "    labSection = \"landing\"\n"
        "    return true\n"
        "}\n\n"
        "@Composable\nfun LabScreenSwitch(")
replace(HOST,
        "                vm.pause()\n                onExit()\n",
        "                vm.pause()\n                if (!com.wisdomtower.academy.ui.lab3.labBackToLanding()) onExit()\n")

# Transparent GL background
replace(GLB, "private class PartRenderer", "internal class PartRenderer")
replace(GLB, "GLES20.glClearColor(clear[0], clear[1], clear[2], 1f)",
        "GLES20.glClearColor(clear[0], clear[1], clear[2], if (clear.size > 3) clear[3] else 1f)")

# Physical scope (replaces the screen-only art and the single-part viewer)
scope = r'''/** A bench oscilloscope drawn as a physical instrument: handle, case, screen, knobs, sockets, probes. */
private fun DrawScope.drawScopeArt() {
    val w = size.width
    val h = size.height
    fun box(x: Float, y: Float, bw: Float, bh: Float, r: Float, color: Color) =
        drawRoundRect(color, Offset(w * x, h * y), Size(w * bw, h * bh), CornerRadius(h * r))

    // shadow, handle, feet, case
    box(0.135f, 0.285f, 0.755f, 0.53f, 0.05f, Color(0x88000000))
    drawRoundRect(Color(0xFF5B616B), Offset(w * 0.30f, h * 0.225f), Size(w * 0.40f, h * 0.11f),
        CornerRadius(h * 0.04f), style = Stroke(h * 0.022f))
    box(0.18f, 0.77f, 0.08f, 0.04f, 0.01f, Color(0xFF2B2E34))
    box(0.74f, 0.77f, 0.08f, 0.04f, 0.01f, Color(0xFF2B2E34))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFE9E6DC), Color(0xFFB9B5A8)), startY = h * 0.26f, endY = h * 0.79f),
        Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.53f), CornerRadius(h * 0.05f)
    )

    // screen in a dark bezel
    val left = w * 0.165f
    val top = h * 0.32f
    val sw = w * 0.41f
    val sh = h * 0.39f
    box(0.145f, 0.295f, 0.45f, 0.44f, 0.03f, Color(0xFF34373E))
    drawRoundRect(Color(0xFF06140F), Offset(left, top), Size(sw, sh), CornerRadius(h * 0.015f))
    for (i in 1..7) drawLine(Color(0x2200FFAA), Offset(left + sw * i / 8, top), Offset(left + sw * i / 8, top + sh))
    for (i in 1..3) drawLine(Color(0x2200FFAA), Offset(left, top + sh * i / 4), Offset(left + sw, top + sh * i / 4))
    val sine = Path()
    val square = Path()
    for (i in 0..100) {
        val x = left + sw * i / 100
        val s = sin(i / 100f * 4 * PI).toFloat()
        val a = top + sh * 0.3f - s * sh * 0.2f
        val b = top + sh * 0.74f - (if (s >= 0) 1 else -1) * sh * 0.13f
        if (i == 0) {
            sine.moveTo(x, a)
            square.moveTo(x, b)
        } else {
            sine.lineTo(x, a)
            square.lineTo(x, b)
        }
    }
    drawPath(sine, Color(0xFFFFD54A), style = Stroke(h * 0.012f))
    drawPath(square, Color(0xFF4FC3F7), style = Stroke(h * 0.012f))

    // knobs
    fun knob(x: Float, y: Float, r: Float, cap: Color) {
        val c = Offset(w * x, h * y)
        drawCircle(Color(0x55000000), h * r, Offset(c.x + h * 0.008f, c.y + h * 0.012f))
        drawCircle(Color(0xFF3A3E46), h * r, c)
        drawCircle(cap, h * r * 0.68f, c)
        drawLine(Color.White, c, Offset(c.x + h * r * 0.45f, c.y - h * r * 0.45f), h * 0.008f)
    }
    knob(0.66f, 0.37f, 0.042f, Color(0xFFFFC83D))
    knob(0.74f, 0.37f, 0.042f, Color(0xFF3FA9F5))
    knob(0.82f, 0.37f, 0.042f, Color(0xFF8B919C))
    knob(0.70f, 0.50f, 0.055f, Color(0xFF6B717C))
    knob(0.80f, 0.50f, 0.055f, Color(0xFF6B717C))

    // buttons
    listOf(Color(0xFFFFC83D), Color(0xFF3FA9F5), Color(0xFF39C27A), Color(0xFFE5484D)).forEachIndexed { i, color ->
        box(0.632f + i * 0.055f, 0.59f, 0.04f, 0.035f, 0.008f, color)
    }

    // sockets with probe leads
    listOf(0.67f to Color(0xFFFFC83D), 0.79f to Color(0xFF3FA9F5)).forEach { (x, color) ->
        val c = Offset(w * x, h * 0.70f)
        val lead = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x, h * 0.82f, w * (x + 0.09f), h * 0.84f, w * (x + 0.14f), h * 0.76f)
        }
        drawCircle(Color(0xFF777C85), h * 0.036f, c)
        drawCircle(Color(0xFF22252B), h * 0.022f, c)
        drawPath(lead, color, style = Stroke(h * 0.016f))
    }
}
'''
text = files[LAND]
a = text.find("/** A scope with a sine and a square trace")
if a < 0 or "private fun SpinningParts()" not in text[a:]:
    sys.exit("STOP: LabLanding.kt has changed")
files[LAND] = text[:a] + scope
replace(LAND, "import androidx.compose.ui.geometry.CornerRadius\n",
        "import androidx.compose.ui.geometry.CornerRadius\nimport androidx.compose.ui.graphics.Brush\n")

spin = r'''package com.wisdomtower.academy.ui.labgames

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
'''

for path, content in files.items():
    Path(path).write_text(content, encoding="utf-8")
    print("patched", path)
Path(SPIN).write_text(spin, encoding="utf-8")
print("created", SPIN)
