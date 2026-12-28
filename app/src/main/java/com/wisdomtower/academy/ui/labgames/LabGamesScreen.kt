package com.wisdomtower.academy.ui.labgames

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.provider.Settings
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.TextureView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.ui.bread3d.*
import com.wisdomtower.academy.ui.lab.LabChrome
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val PARTS_PATH = "lab_games/parts"

private class Part(val file: String, val label: String)

private val PARTS = listOf(
    Part("led", "LED"),
    Part("resistor_axial", "Resistor"),
    Part("resistor_axial_blue", "Resistor (blue)"),
    Part("capacitor_ceramic", "Ceramic capacitor"),
    Part("capacitor_film", "Film capacitor"),
    Part("capacitor_electrolytic", "Electrolytic capacitor"),
    Part("inductor_radial", "Inductor"),
    Part("diode_switching", "Switching diode"),
    Part("to92", "TO-92 transistor"),
    Part("to220", "TO-220 regulator"),
    Part("push_button", "Push button"),
    Part("breadboard", "Breadboard")
)

/** A part the user can add to a board; [columns] are pin offsets. */
private class Kit(val label: String, val type: String, val columns: List<Int>, val params: Map<String, Double> = emptyMap())

private val KITS = listOf(
    Kit("Resistor", "resistor", listOf(0, 4), mapOf("r" to 470.0)),
    Kit("10k", "resistor", listOf(0, 4), mapOf("r" to 10000.0)),
    Kit("LED", "led", listOf(0, 2)),
    Kit("Diode", "diode", listOf(0, 5)),
    Kit("Capacitor", "capacitor", listOf(0, 3), mapOf("c" to 1e-7)),
    Kit("Electrolytic", "capacitor", listOf(0, 2), mapOf("c" to 1e-4, "pol" to 1.0)),
    Kit("Inductor", "inductor", listOf(0, 3), mapOf("l" to 0.01)),
    Kit("Button", "push_switch", listOf(0, 3)),
    Kit("Switch", "spst_switch", listOf(0, 4)),
    Kit("Transistor", "npn", listOf(0, 1, 2), mapOf("beta" to 100.0)),
    Kit("7805", "reg_7805", listOf(0, 1, 2))
)

private val SLIDES = BENCH_CIRCUITS + BenchCircuit("Your own circuit", emptyList(), emptyList())

private val HINTS = listOf(
    "A switch must close the loop before current flows.",
    "The resistor limits the LED current. Try the 10k one.",
    "A push button conducts only while you hold it.",
    "Series parts share one current.",
    "Each parallel branch needs its own resistor.",
    "Equal resistors split the voltage in half.",
    "The capacitor stores charge and feeds the LED after release.",
    "A small base current switches a larger collector current.",
    "The 7805 turns 9 V into a steady 5 V.",
    "A diode passes only one half of an AC wave.",
    "The capacitor fills the gaps between the peaks.",
    "The diode limits one side of the wave.",
    "A low-pass filter weakens fast signals.",
    "Time constant = R x C.",
    "A high-pass filter passes sudden changes.",
    "An inductor resists changes in current.",
    "L and C exchange energy at the resonant frequency.",
    "The two LEDs face opposite ways, so they take turns.",
    "Add parts, then use Wire to join them to the + and - rails."
)

private typealias Library = Map<String, List<GlbMesh>>

/**
 * Lab Games: follows the app theme (Transparent / Night / Day), showcases one big auto-rotating
 * 3D component at a time (drag to rotate, pinch to zoom, looping swipe left/right), and offers a
 * prominent "Build a circuit" action button leading to the interactive breadboard circuits.
 */
@Composable
fun LabGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var building by remember { mutableStateOf(false) }
    var partIndex by remember { mutableIntStateOf(0) }
    var interactPausedUntilMs by remember { mutableLongStateOf(0L) }
    var page by remember { mutableIntStateOf(0) }
    var version by remember { mutableIntStateOf(0) }
    val boards = remember { mutableStateMapOf<Int, BreadBoard>() }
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
    val showcaseParts = remember(library) { PARTS.filter { library.containsKey(it.file) } }
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }

    LaunchedEffect(showcaseParts.size, animate, building) {
        if (building || !animate || showcaseParts.size <= 1) return@LaunchedEffect
        while (true) {
            delay(2200L)
            if (System.currentTimeMillis() > interactPausedUntilMs) {
                partIndex = (partIndex + 1) % showcaseParts.size
            }
        }
    }

    DisposableEffect(Unit) {
        LabChrome.fullScreen = true
        onDispose { LabChrome.fullScreen = false }
    }
    BackHandler {
        if (building) building = false else onBack()
    }

    fun stepPart(by: Int, userTriggered: Boolean = true) {
        if (showcaseParts.isEmpty()) return
        if (userTriggered) interactPausedUntilMs = System.currentTimeMillis() + 4500L
        partIndex = ((partIndex + by) % showcaseParts.size + showcaseParts.size) % showcaseParts.size
    }

    fun turnCircuit(by: Int) {
        page = (page + by).coerceIn(0, SLIDES.size - 1)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Follows Night, Transparent, and Day automatically across the whole Lab Games section.
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when {
                library.isEmpty() || showcaseParts.isEmpty() -> {
                    Text(
                        text = "Loading 3D parts\u2026",
                        color = WisdomMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                !building -> {
                    val safeIndex = partIndex % showcaseParts.size
                    val activePart = showcaseParts[safeIndex]
                    val meshes = library[activePart.file].orEmpty()

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top bar with back button, component title, and position counter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isDark = AppThemeMode.isDark
                            val pillBacking = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(pillBacking)
                                    .border(BorderStroke(1.dp, WisdomGlassBorder), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = WisdomInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = activePart.label,
                                    color = WisdomInk,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${safeIndex + 1} / ${showcaseParts.size}",
                                    color = WisdomMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.size(40.dp))
                        }

                        // Large single 3D component stage with auto-rotate, drag, pinch-zoom, and looping swipe
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            PartShowcaseAndroidView(
                                meshes = meshes,
                                animate = animate,
                                onSwipe = { stepPart(it, userTriggered = true) },
                                onInteract = { interactPausedUntilMs = System.currentTimeMillis() + 4500L },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Left & right arrows for easy looping navigation alongside swipe
                            NavChevronButton(
                                forward = false,
                                onClick = { stepPart(-1, userTriggered = true) },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 12.dp)
                            )
                            NavChevronButton(
                                forward = true,
                                onClick = { stepPart(1, userTriggered = true) },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp)
                            )
                        }

                        // Subtle dots indicating position inside the looping component carousel
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                        ) {
                            showcaseParts.indices.forEach { idx ->
                                val selected = idx == safeIndex
                                Box(
                                    modifier = Modifier
                                        .size(width = if (selected) 18.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) WisdomCyan else WisdomInk.copy(alpha = 0.25f))
                                        .clickable {
                                            interactPausedUntilMs = System.currentTimeMillis() + 4500L
                                            partIndex = idx
                                        }
                                )
                            }
                        }

                        Text(
                            text = "Drag to rotate \u00B7 Pinch to zoom \u00B7 Swipe to browse",
                            color = WisdomMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )

                        // Big, prominent brand capsule button positioned higher up
                        val isDark = AppThemeMode.isDark
                        val ctaBacking = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
                        Button(
                            onClick = { building = true },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.15f),
                                contentColor = WisdomCyan
                            ),
                            border = BorderStroke(1.5.dp, WisdomCyan.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 58.dp)
                                .fillMaxWidth(0.84f)
                                .height(60.dp)
                                .background(ctaBacking, RoundedCornerShape(999.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Build your own circuit",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                else -> {
                    val circuit = SLIDES[page]
                    key(page, version) {
                        val original = remember { circuit.board() }
                        Stage(
                            circuit = circuit,
                            pageIndex = page,
                            totalPages = SLIDES.size,
                            animateIntro = animate,
                            board = boards[page] ?: original,
                            hint = HINTS.getOrElse(page) { "" },
                            library = library,
                            onBackToParts = { building = false },
                            onBoard = { boards[page] = it },
                            onReset = { boards.remove(page); version++ },
                            onFlick = ::turnCircuit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavChevronButton(
    forward: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    enabled: Boolean = true
) {
    val isDark = AppThemeMode.isDark
    val backing = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
    val move = rememberInfiniteTransition(label = "arrow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "nudge"
    )
    val strong = big && enabled
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .offset { IntOffset(if (strong) ((if (forward) 6 else -6).dp.toPx() * move.value).roundToInt() else 0, 0) }
            .alpha(if (enabled) 1f else 0.30f)
            .size(if (big) 50.dp else 42.dp)
            .clip(CircleShape)
            .background(backing)
            .background(if (strong) WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.14f) else Color.Transparent)
            .border(BorderStroke(1.dp, if (strong) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder), CircleShape)
    ) {
        Icon(
            imageVector = if (forward) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = if (forward) "Next" else "Previous",
            tint = if (strong) WisdomCyan else WisdomInk,
            modifier = Modifier.size(if (big) 32.dp else 26.dp)
        )
    }
}

@Composable
private fun Chip(label: String, modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit) {
    val isDark = AppThemeMode.isDark
    val shape = RoundedCornerShape(999.dp)
    val activeFill = WisdomCyan.copy(alpha = if (isDark) 0.20f else 0.14f)
    val idleFill = if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
    Text(
        text = label,
        maxLines = 1,
        color = if (active) WisdomCyan else WisdomInk,
        fontSize = 12.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        modifier = modifier
            .clip(shape)
            .background(if (active) activeFill else idleFill)
            .border(BorderStroke(1.dp, if (active) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/**
 * Translucent OpenGL TextureView showing one large 3D GLB model over [AtmosphereBackground].
 * Auto-rotates smoothly on open, pauses during touch interaction, supports drag-rotate,
 * pinch-zoom, double-tap reset, and horizontal swipe left/right to loop through components.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
private class PartShowcaseView(
    context: Context,
    private val animate: Boolean
) : TextureView(context), TextureView.SurfaceTextureListener {

    var onSwipe: (Int) -> Unit = {}
    var onInteract: () -> Unit = {}

    private val renderer = PartRenderer().apply {
        clear = floatArrayOf(0f, 0f, 0f, 0f)
        yaw = 28f
        pitch = 20f
        zoom = 1.0f
    }

    @Volatile private var running = false
    @Volatile private var wide = 0
    @Volatile private var high = 0
    @Volatile private var interactPausedUntil = 0L
    @Volatile private var currentMeshes: List<GlbMesh> = emptyList()
    private var thread: Thread? = null

    private val density = resources.displayMetrics.density
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var pinched = false
    private var lastTap = 0L

    private val pinchDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.zoom = (renderer.zoom * detector.scaleFactor).coerceIn(0.55f, 4.5f)
            interactPausedUntil = System.currentTimeMillis() + 2600L
            return true
        }
    })

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun show(meshes: List<GlbMesh>) {
        if (currentMeshes === meshes) return
        currentMeshes = meshes
        renderer.meshes = meshes
        renderer.yaw = 28f
        renderer.pitch = 22f
        renderer.zoom = 1.0f
        renderer.dirty = true
        interactPausedUntil = 0L
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        wide = width
        high = height
        running = true
        thread = Thread { drawLoop(surface) }.also { it.start() }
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

    private fun drawLoop(surface: SurfaceTexture) {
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

        renderer.clear = floatArrayOf(0f, 0f, 0f, 0f)
        renderer.onSurfaceCreated(null, null)

        while (running) {
            if (windowVisibility == View.VISIBLE && wide > 0 && high > 0 && renderer.meshes.isNotEmpty()) {
                renderer.onSurfaceChanged(null, wide, high)
                GLES20.glViewport(0, 0, wide, high)
                if (animate && System.currentTimeMillis() > interactPausedUntil) {
                    renderer.yaw = (renderer.yaw + 1.65f) % 360f
                    renderer.pitch = (renderer.pitch + 0.85f) % 360f
                }
                renderer.onDrawFrame(null)
                EGL14.eglSwapBuffers(display, window)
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

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinchDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                downTime = event.eventTime
                pinched = false
                interactPausedUntil = System.currentTimeMillis() + 3600L
                onInteract()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                pinched = true
                interactPausedUntil = System.currentTimeMillis() + 3600L
                onInteract()
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount > 1) pinched = true
                if (!pinched) {
                    renderer.yaw = (renderer.yaw + (event.x - lastX) / density * 0.65f) % 360f
                    renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.55f) % 360f
                    interactPausedUntil = System.currentTimeMillis() + 3600L
                    onInteract()
                }
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_UP -> {
                if (!pinched) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val elapsed = event.eventTime - downTime
                    if (elapsed < 340L && abs(dx) > 64f * density && abs(dx) > abs(dy) * 1.4f) {
                        onSwipe(if (dx < 0f) 1 else -1)
                    } else if (hypot(dx, dy) < 12f * density) {
                        if (event.eventTime - lastTap < 300L) {
                            renderer.yaw = 28f
                            renderer.pitch = 22f
                            renderer.zoom = 1.0f
                            interactPausedUntil = 0L
                        }
                        lastTap = event.eventTime
                    }
                }
                interactPausedUntil = System.currentTimeMillis() + 3600L
                onInteract()
            }
        }
        return true
    }
}

@Composable
private fun PartShowcaseAndroidView(
    meshes: List<GlbMesh>,
    animate: Boolean,
    onSwipe: (Int) -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            PartShowcaseView(ctx, animate).apply {
                this.onSwipe = onSwipe
                this.onInteract = onInteract
                show(meshes)
            }
        },
        update = { view ->
            view.onSwipe = onSwipe
            view.onInteract = onInteract
            view.show(meshes)
        },
        modifier = modifier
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

/** Puts a new part on the first free holes, or returns null when the board is full. */
private fun add(board: BreadBoard, kit: Kit): BreadBoard? {
    var n = 0
    while (board.parts.any { it.id == "u$n" }) n++
    for (row in listOf('c', 'h', 'a', 'f')) {
        for (column in 3..(BREAD_COLUMNS - kit.columns.last())) {
            val holes: List<Hole> = kit.columns.map { Hole.Main(row, column + it) }
            board.place(PlacedPart("u$n", kit.type, holes, kit.params))?.let { return it }
        }
    }
    return null
}

/** Moves a part so its first pin lands on [target]; null if it does not fit. */
private fun moved(board: BreadBoard, part: PlacedPart, target: Hole): BreadBoard? {
    val anchor = part.holes.first()
    if (anchor !is Hole.Main || target !is Hole.Main) return null
    val holes = part.holes.map { hole ->
        if (hole !is Hole.Main) return null
        val row = hole.row + (target.row - anchor.row)
        val column = hole.column + (target.column - anchor.column)
        if (row !in 'a'..'j' || column !in 1..BREAD_COLUMNS) return null
        Hole.Main(row, column)
    }
    return board.remove(part.id).place(part.copy(holes = holes))
}

private class Drag {
    var id: String? = null
    var x = 0f
    var y = 0f
    var moved = false
}

@Composable
private fun Stage(
    circuit: BenchCircuit,
    pageIndex: Int,
    totalPages: Int,
    animateIntro: Boolean,
    board: BreadBoard,
    hint: String,
    library: Library,
    onBackToParts: () -> Unit,
    onBoard: (BreadBoard) -> Unit,
    onReset: () -> Unit,
    onFlick: (Int) -> Unit
) {
    val density = LocalDensity.current.density
    val backdropBase = AppBackground.selected.base
    var closed by remember { mutableStateOf(emptySet<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var power by remember { mutableStateOf(true) }
    var wiring by remember { mutableStateOf(false) }
    var wireStart by remember { mutableStateOf<Hole?>(null) }
    var showHint by remember { mutableStateOf(false) }
    var glows by remember { mutableStateOf(emptyMap<String, Float>()) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val drag = remember { Drag() }
    val wave = circuit.wave

    LaunchedEffect(board, power, closed, held) {
        val source = if (wave != null) PlacedPart("src", wave, listOf(benchHole("+1"), benchHole("-1")), mapOf("amp" to circuit.amp, "f" to circuit.freq))
        else PlacedPart("src", "dc_source", listOf(benchHole("+1"), benchHole("-1")), mapOf("v" to if (power) 9.0 else 0.0))
        val live = board.parts.map {
            if (it.type == "push_switch" || it.type == "spst_switch") {
                it.copy(params = mapOf("closed" to if (it.id in closed || it.id == held) 1.0 else 0.0))
            } else it
        }
        val full = board.copy(parts = listOf(source) + live)
        val dt = if (wave == null) 0.001 else LabScopeEngine.recommendedDtSec(
            LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, 0.25 / circuit.freq, 0), 1.0 / circuit.freq
        )
        val sim = withContext(Dispatchers.Default) {
            runCatching {
                Simulator(full.toCircuit()).also { made ->
                    previous[0]?.let { made.carryStateFrom(it) }
                    made.setTimeStep(dt)
                }
            }.getOrNull()
        }
        if (sim == null) {
            glows = emptyMap()
            return@LaunchedEffect
        }
        previous[0] = sim
        val steps = if (wave == null) 33 else if (circuit.freq < 20) (0.033 / dt).roundToInt().coerceIn(1, 2000)
        else (1.0 / circuit.freq / dt).roundToInt().coerceIn(50, 2000)
        while (true) {
            glows = withContext(Dispatchers.Default) {
                val light = HashMap<String, Double>()
                runCatching {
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
                }
                light.mapValues { it.value.toFloat().coerceIn(0f, 1f) }
            }
            delay(33)
        }
    }

    val leads = ArrayList<Item>()
    val extra = ArrayList<Item>()
    val models = ArrayList<Model>()
    library["breadboard"]?.let { models.add(boardModel(it)) }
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
            val shaped = library[fileFor(p)]?.let { fittedModel(p, it, if (p.type == "led") glow else 0f, p.id == held, leads) }
            if (shaped != null) models.add(shaped)
            else extra.addAll(breadScene(BreadBoard().copy(parts = listOf(p)), Solved(emptyMap()), null, emptySet(), p.id == held, power)
                .drop(breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size))
            if (p.type == "led" && glow > 0f) extra.add(haloItem(p.holes, glow))
        }
        if (p.id == selected) p.holes.forEach { extra.add(ringItem(it)) }
    }
    wireStart?.let { extra.add(ringItem(it)) }
    val base = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), null, emptySet(), held != null, power)
    val batteryEnd = breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size
    val scene = (if (wave != null) base.filterIndexed { i, _ -> i < batteryEnd - 9 || i >= batteryEnd } else base).drop(if (library["breadboard"] != null) boardItemCount else 0) +
        leads + extra

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Chip("3D Parts") { onBackToParts() }
            PartStrip(
                files = KITS.map { kit ->
                    if (kit.type == "spst_switch") "switch"
                    else fileFor(PlacedPart("icon", kit.type, kit.columns.map { Hole.Main('a', 1 + it) }, kit.params))
                },
                names = KITS.map { it.label },
                library = library,
                onPick = { add(board, KITS[it])?.let(onBoard) },
                modifier = Modifier.weight(1f)
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { BenchView(it) },
                update = { v ->
                    v.setClearColor(backdropBase.red, backdropBase.green, backdropBase.blue)
                    v.frame(
                        BenchCamera(radius = 13f, yaw = 90f, pitch = 62f, minPitch = 5f, maxPitch = 90f),
                        animateIntro = animateIntro
                    )
                    v.onFlick = onFlick
                    fun near(x: Float, y: Float, wx: Float, wy: Float, wz: Float, reach: Float): Boolean {
                        val at = v.screenOf(wx, wy, wz) ?: return false
                        return hypot(at.first - x, at.second - y) < reach * density
                    }
                    v.onGrab = grab@{ x, y ->
                        if (wiring) return@grab false
                        for (part in board.parts) {
                            val a = part.holes.first().position()
                            val b = part.holes.last().position()
                            if (near(x, y, (a.x + b.x) / 2, 1f, (a.z + b.z) / 2, 32f)) {
                                drag.id = part.id
                                drag.x = x
                                drag.y = y
                                drag.moved = false
                                if (part.type == "push_switch") held = part.id
                                return@grab true
                            }
                        }
                        if (wave == null && near(x, y, 19f, 2f, -8f, 48f)) {
                            power = !power
                            return@grab true
                        }
                        false
                    }
                    v.onHold = hold@{ x, y ->
                        val part = board.parts.firstOrNull { it.id == drag.id } ?: return@hold
                        if (!drag.moved && hypot(x - drag.x, y - drag.y) < 12 * density) return@hold
                        drag.moved = true
                        held = null
                        selected = part.id
                        v.holeAt(x, y)?.let { hole -> moved(board, part, hole)?.let(onBoard) }
                    }
                    v.onRelease = { x, _ ->
                        val part = board.parts.firstOrNull { it.id == drag.id }
                        if (part != null && !drag.moved && x >= 0f) {
                            selected = part.id
                            if (part.type == "spst_switch") closed = if (part.id in closed) closed - part.id else closed + part.id
                        }
                        drag.id = null
                        held = null
                    }
                    v.onTap = tap@{ x, y ->
                        if (!wiring) {
                            selected = null
                            return@tap
                        }
                        val hole = v.holeAt(x, y) ?: return@tap
                        val start = wireStart
                        val old = board.jumpers.firstOrNull { it.from == hole || it.to == hole }
                        if (start == null && old != null) onBoard(board.copy(jumpers = board.jumpers - old))
                        else if (start == null) {
                            if (board.isFree(hole)) wireStart = hole
                        } else {
                            board.connect(start, hole)?.let(onBoard)
                            wireStart = null
                        }
                    }
                    v.show(scene, models)
                },
                modifier = Modifier.fillMaxSize()
            )
            NavChevronButton(
                forward = false,
                onClick = { onFlick(-1) },
                big = true,
                enabled = pageIndex > 0,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp)
            )
            NavChevronButton(
                forward = true,
                onClick = { onFlick(1) },
                big = true,
                enabled = pageIndex < totalPages - 1,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)
            )
            if (showHint || wiring) {
                val isDark = AppThemeMode.isDark
                val bannerBg = if (isDark) Color(0xEC0E1726) else Color(0xF0F8F5EE)
                Text(
                    text = if (wiring) "Tap two holes to add a wire. Tap a wire end to remove it." else hint,
                    color = WisdomInk,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bannerBg)
                        .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        val isDark = AppThemeMode.isDark
        val barBacking = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
        val canGoNext = pageIndex < totalPages - 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = circuit.name,
                    color = WisdomInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pageIndex + 1} / $totalPages",
                    color = WisdomMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .alpha(if (canGoNext) 1f else 0.35f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barBacking)
                    .background(WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.15f))
                    .border(BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                    .clickable(enabled = canGoNext) { onFlick(1) }
                    .padding(start = 18.dp, end = 12.dp)
            ) {
                Text(
                    text = "Next",
                    color = WisdomCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next circuit",
                    tint = WisdomCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Row(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(barBacking)
                .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(999.dp))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (wave == null) Chip(if (power) "Power on" else "Power off", active = power) { power = !power }
            Chip("Wire", active = wiring) {
                wiring = !wiring
                wireStart = null
            }
            Chip("Hint", active = showHint) { showHint = !showHint }
            Chip("Reset") { onReset() }
            selected?.let { id ->
                Chip("Remove") {
                    onBoard(board.remove(id))
                    selected = null
                }
            }
        }
    }
}
