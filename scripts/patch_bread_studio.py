#!/usr/bin/env python3
"""Full-screen breadboard studio: real GLB parts, drag and drop, free build, circuit recipes."""
from pathlib import Path
import sys

D = "app/src/main/java/com/wisdomtower/academy/ui/"
GAME, VIEW, SCREEN = (Path(D + p) for p in ("bread3d/BreadGame.kt", "bread3d/BreadGameView.kt", "labgames/LabGamesScreen.kt"))
game, view, screen = (p.read_text(encoding="utf-8") for p in (GAME, VIEW, SCREEN))

if "fun BreadStudio" in game:
    print("already patched")
    sys.exit(0)


def cut(text, start, end=None):
    a = text.find(start)
    b = len(text) if end is None else text.find(end)
    if a < 0 or b < a:
        sys.exit(f"STOP: marker not found: {start[:50]!r}")
    return a, b


def sub(text, old, new):
    if text.count(old) != 1:
        sys.exit(f"STOP: expected 1 match: {old[:60]!r}")
    return text.replace(old, new)


# Screen: breadboard takes the whole screen, no "Full set" tab.
screen = sub(screen, "com.wisdomtower.academy.ui.bread3d.BreadGame()", "Unit")
screen = sub(screen, 'Chips(listOf("Parts", "Full set", "Name that part", "Breadboard"), mode) { mode = it }',
             'Chips(listOf("Parts", "Name that part", "Breadboard"), listOf(0, 2, 3).indexOf(mode)) { mode = listOf(0, 2, 3)[it] }')
screen = sub(screen, "    BackHandler(onBack = onBack)\n",
             "    BackHandler(onBack = onBack)\n\n"
             "    if (mode == 3) {\n"
             "        BackHandler { mode = 0 }\n"
             "        com.wisdomtower.academy.ui.bread3d.BreadStudio(onBack = { mode = 0 })\n"
             "        return\n"
             "    }\n")

# View: textured GLB models, drag callbacks, two-finger pan and zoom.
view = sub(view, "attribute vec3 normal;\nvarying vec3 n;", "attribute vec3 normal;\nattribute vec2 uv;\nvarying vec2 vUv;\nvarying vec3 n;")
view = sub(view, "  gl_Position = vp * model", "  vUv = uv;\n  gl_Position = vp * model")
view = sub(view, "uniform float alpha;\n", "uniform float alpha;\nuniform sampler2D tex;\nuniform float textured;\nvarying vec2 vUv;\n")
view = sub(view, "  vec3 lit = color * (0.42 + 0.62 * d) + vec3(0.25 * s);\n  gl_FragColor = vec4(mix(lit, color * 1.25, glow), alpha);",
           "  vec3 base = color * mix(vec3(1.0), texture2D(tex, vUv).rgb, textured);\n"
           "  vec3 lit = base * (0.42 + 0.62 * d) + vec3(0.25 * s);\n  gl_FragColor = vec4(mix(lit, base * 1.6, glow), alpha);")
a, _ = cut(view, "private class GameRenderer")
b = view.find("/** A scope probe clipped")
if b < a:
    sys.exit("STOP: probe block not found")

renderer = r'''internal class Model(val meshes: List<GlbMesh>, val matrix: FloatArray, val glow: Float)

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

'''
view = view[:a] + renderer + view[b:]
view = sub(view, "import android.view.ScaleGestureDetector\n",
           "import android.view.ScaleGestureDetector\nimport com.wisdomtower.academy.ui.labgames.GlbMesh\n")

# Game: keep the simulator loop, replace the interface.
sim_a, sim_b = cut(game, "    LaunchedEffect(board, power", "    fun change(next")
sim = game[sim_a:sim_b]
goal_a, _ = cut(game, "private class Goal(")
game = sub(game[:goal_a], "listOf(1.0, 10.0, 100.0, 1000.0, 10000.0)", "listOf(1.0, 10.0, 100.0, 1000.0, 5000.0, 10000.0)")

studio = r'''private class Kind(val label: String, val type: String, val span: Int, val params: Map<String, Double> = emptyMap())

private val KIT = listOf(
    Kind("470\u03a9", "resistor", 4, mapOf("r" to 470.0)), Kind("10k", "resistor", 4, mapOf("r" to 10000.0)),
    Kind("LED", "led", 1), Kind("Diode", "diode", 4), Kind("100\u00b5F", "capacitor", 2, mapOf("c" to 1e-4, "pol" to 1.0)),
    Kind("100nF", "capacitor", 2, mapOf("c" to 1e-7)), Kind("10nF", "capacitor", 2, mapOf("c" to 1e-8)),
    Kind("10mH", "inductor", 3, mapOf("l" to 0.01)), Kind("NPN", "npn", 1, mapOf("beta" to 100.0)),
    Kind("7805", "reg_7805", 1), Kind("Button", "push_switch", 2), Kind("CH1", "probe1", 0), Kind("CH2", "probe2", 0)
)
private val OHMS = listOf(220.0, 470.0, 1000.0, 10000.0, 47000.0)
private val FILES = listOf("led", "resistor_axial", "resistor_axial_blue", "capacitor_electrolytic", "capacitor_ceramic",
    "capacitor_film", "inductor_radial", "diode_switching", "to92", "to220", "push_button")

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

private fun moved(h: Hole, n: Int): Hole = when (h) {
    is Hole.Main -> Hole.Main(h.row, h.column + n)
    is Hole.Rail -> Hole.Rail(h.rail, h.column + n)
}

private fun holesFor(kind: Kind, at: Hole): List<Hole> {
    val offsets = if (kind.type == "npn" || kind.type == "reg_7805") listOf(0, 1, 2) else listOf(0, kind.span)
    val start = moved(at, minOf(0, BREAD_COLUMNS - offsets.last() - at.column))
    return offsets.map { moved(start, it) }
}

private fun nameOf(h: Hole) = when (h) {
    is Hole.Main -> "${h.row}${h.column}"
    is Hole.Rail -> (if (h.rail.name.endsWith("PLUS")) "+ rail " else "\u2212 rail ") + h.column
}

/** Puts the real GLB model on its holes. Leads are added so both ends reach the board. */
private fun modelFor(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean, leads: MutableList<Item>): Model {
    val low = FloatArray(3) { Float.MAX_VALUE }
    val high = FloatArray(3) { -Float.MAX_VALUE }
    meshes.forEach { m ->
        for (i in m.data.indices step 8) for (c in 0..2) {
            low[c] = minOf(low[c], m.data[i + c])
            high[c] = maxOf(high[c], m.data[i + c])
        }
    }
    val ex = high[0] - low[0]
    val ey = high[1] - low[1]
    val ez = high[2] - low[2]
    val first = part.holes.first().position()
    val last = part.holes.last().position()
    val dx = last.x - first.x
    val dz = last.z - first.z
    val gap = kotlin.math.hypot(dx, dz)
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
    val yaw = Math.toDegrees(kotlin.math.atan2(-dz.toDouble(), dx.toDouble())).toFloat() + if (ez > ex) 90f else 0f
    val matrix = FloatArray(16)
    Matrix.setIdentityM(matrix, 0)
    Matrix.translateM(matrix, 0, cx, lift, cz)
    Matrix.rotateM(matrix, 0, yaw, 0f, 1f, 0f)
    Matrix.scaleM(matrix, 0, scale, scale, scale)
    Matrix.translateM(matrix, 0, -(low[0] + high[0]) / 2, -low[1], -(low[2] + high[2]) / 2)
    val reach = minOf(long * scale / 2, gap / 2)
    part.holes.forEachIndexed { i, hole ->
        val p = hole.position()
        val t = if (part.holes.size == 1 || gap == 0f) 0f else i.toFloat() / (part.holes.size - 1) * 2 - 1
        val endX = cx + dx / maxOf(gap, 1e-3f) * reach * t
        val endZ = cz + dz / maxOf(gap, 1e-3f) * reach * t
        leads.add(leadItem(p.x, 0f, p.z, endX, if (lying) lift + ey * scale / 2 else 0.5f, endZ))
    }
    return Model(meshes, matrix, glow)
}

private val RECIPES = """
The first hole you drop on is shown in brackets. Red rail is +, blue is \u2212.

1. LED light: wire + to a5. 470\u03a9 [b5]. LED [c9]. Wire a10 to \u2212. Power on.

2. Button light: wire + to a3. Button [b3]. 470\u03a9 [c5]. LED [d9]. Wire a10 to \u2212. Hold button.

3. Fade-out light: build 2, add 100\u00b5F [e5], wire a7 to \u2212. Press and release.

4. Transistor switch: wire + to a2. 470\u03a9 [b2]. LED [c6]. Wire a7 to a10. NPN [d10]. Wire a12 to \u2212. 470\u03a9 [e11], tap it until 10k. Button [d15]. Wire a17 to +. Hold button.

5. Rectifier (Sine): wire + to a5. Diode [b5]. 10k [c9]. Wire a13 to \u2212. CH1 on column 5, CH2 on column 9. Add 100\u00b5F [d9] and wire a11 to \u2212 to smooth it.

6. Low-pass filter (Sine): wire + to a5. 470\u03a9 [b5], tap to 1k. 100nF [c9]. Wire a11 to \u2212. CH1 column 5, CH2 column 9. Raise the frequency.

7. LC resonance (Sine): wire + to a5. 1k [b5]. 10mH [c9]. 100nF [d12]. Wire a14 to \u2212. CH2 column 9. Try 5000 Hz: CH2 dips.

8. 5 V supply (DC): 7805 [c10]. Wire + to a10 and a11 to \u2212. 470\u03a9 [b12]. LED [c16]. Wire a17 to \u2212. CH1 column 12 reads 5 V.
""".trimIndent()

/** Full-screen free-build bench. */
@Composable
internal fun BreadStudio(onBack: () -> Unit) {
    val context = LocalContext.current
    var board by remember { mutableStateOf(BreadBoard()) }
    var history by remember { mutableStateOf(listOf<BreadBoard>()) }
    var probe1 by remember { mutableStateOf<Hole?>(null) }
    var probe2 by remember { mutableStateOf<Hole?>(null) }
    var power by remember { mutableStateOf(false) }
    var source by remember { mutableIntStateOf(0) }
    var freq by remember { mutableIntStateOf(3) }
    var amp by remember { mutableIntStateOf(1) }
    var burnt by remember { mutableStateOf(emptySet<String>()) }
    var frame by remember { mutableStateOf(Frame()) }
    var serial by remember { mutableIntStateOf(0) }
    var scopeShown by remember { mutableStateOf(false) }
    var recipes by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("Drag a part from the tray onto a hole.") }
    var hover by remember { mutableStateOf<Hole?>(null) }
    var carried by remember { mutableStateOf<Kind?>(null) }
    var startHole by remember { mutableStateOf<Hole?>(null) }
    var view by remember { mutableStateOf<BreadGameView?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val ac = SOURCES[source].first != "dc_source"
    val library by produceState(emptyMap<String, List<GlbMesh>>()) {
        value = withContext(Dispatchers.IO) {
            FILES.mapNotNull { name ->
                runCatching {
                    name to readGlb(context.assets.open("lab_games/parts/$name.glb").use { it.readBytes() }, keepLayout = false)
                }.getOrNull()
            }.toMap()
        }
    }

    DisposableEffect(Unit) {
        LabChrome.fullScreen = true
        onDispose { LabChrome.fullScreen = false }
    }

//SIM
    fun change(next: BreadBoard) {
        history = (history + board).takeLast(30)
        board = next
    }

    fun drop(kind: Kind, hole: Hole) {
        if (kind.type == "probe1") { probe1 = hole; return }
        if (kind.type == "probe2") { probe2 = hole; return }
        val holes = holesFor(kind, hole)
        val next = if (holes.any { it == PLUS || it == MINUS }) null
        else board.place(PlacedPart("s${serial++}", kind.type, holes, kind.params))
        if (next != null) {
            change(next)
            note = "${kind.label} in " + holes.joinToString { nameOf(it) }
        } else note = "No room there. Those holes are taken."
    }

    fun partAt(h: Hole) = board.parts.firstOrNull { h in it.holes } ?: board.parts.firstOrNull { p ->
        val a = p.holes.first().position()
        val b = p.holes.last().position()
        val t = h.position()
        kotlin.math.hypot(t.x - (a.x + b.x) / 2, t.z - (a.z + b.z) / 2) < 1.1f
    }

    fun tapPart(part: PlacedPart) {
        val next = when {
            part.type == "resistor" -> part.copy(params = mapOf("r" to OHMS[(OHMS.indexOf(part.params["r"]) + 1) % OHMS.size]))
            part.type == "led" || part.type == "diode" || part.params["pol"] == 1.0 -> part.copy(holes = part.holes.reversed())
            else -> part
        }
        change(board.copy(parts = board.parts.map { if (it.id == part.id) next else it }))
        burnt = burnt - part.id
        note = if (next.type == "resistor") "Resistor: ${next.params["r"]?.toInt()} \u03a9"
        else "${next.type}: first leg (+) in ${nameOf(next.holes[0])}"
    }

    fun release(end: Hole?, away: Boolean) {
        val start = startHole ?: return
        startHole = null
        hover = null
        if (start == probe1 && board.isFree(start)) { probe1 = if (away) null else end ?: start; return }
        if (start == probe2 && board.isFree(start)) { probe2 = if (away) null else end ?: start; return }
        val part = partAt(start)
        val wire = board.jumpers.firstOrNull { it.from == start || it.to == start }
        if (part != null) {
            val rest = board.remove(part.id)
            if (away) { change(rest); burnt = burnt - part.id; note = "Removed."; return }
            if (end == null) return
            if (end == start) { tapPart(part); return }
            val index = part.holes.indexOf(start)
            val holes = if (index >= 0) part.holes.toMutableList().also { it[index] = end }
            else holesFor(Kind("", part.type, kotlin.math.abs(part.holes.last().column - part.holes.first().column)), end)
            val next = if (holes.any { it == PLUS || it == MINUS }) null else rest.place(part.copy(holes = holes))
            if (next != null) change(next)
        } else if (wire != null) {
            val rest = board.copy(jumpers = board.jumpers - wire)
            if (away || end == start) { change(rest); note = "Wire removed."; return }
            if (end == null) return
            val other = if (wire.from == start) wire.to else wire.from
            rest.connect(other, end)?.let { change(it) }
        } else if (end != null && end != start && end != PLUS && end != MINUS) {
            board.connect(start, end)?.let { change(it); note = "Wire ${nameOf(start)} to ${nameOf(end)}" }
        }
    }

    val glows = frame.ledMa.mapValues { (it.value / 15).toFloat().coerceIn(0f, 1f) }
    val leads = ArrayList<Item>()
    val ghost = carried?.let { kind -> hover?.let { h -> if (kind.span > 0 || kind.type == "npn" || kind.type == "reg_7805") PlacedPart("ghost", kind.type, holesFor(kind, h), kind.params) else null } }
    val models = (board.parts + listOfNotNull(ghost)).mapNotNull { p ->
        library[fileFor(p)]?.let { modelFor(p, it, glows[p.id] ?: 0f, pressed, leads) }
    }
    val scene = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), hover, burnt, pressed, power) + leads +
        board.parts.filter { (glows[it.id] ?: 0f) > 0f }.map { haloItem(it.holes, glows.getValue(it.id)) } +
        (probe1?.let { probeItems(it, 0xF2C230L) } ?: emptyList()) + (probe2?.let { probeItems(it, 0x2FC4E8L) } ?: emptyList())
    val one = Trace(frame.ch1)
    val two = Trace(frame.ch2)

    if (recipes) AlertDialog(
        onDismissRequest = { recipes = false },
        confirmButton = { TextButton(onClick = { recipes = false }) { Text("Close") } },
        title = { Text("Circuits to build") },
        text = { Text(RECIPES, fontSize = 13.sp, modifier = Modifier.verticalScroll(rememberScrollState())) }
    )

    Column(Modifier.fillMaxSize().background(Color(0xFF1A1714)).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onBack) { Text("\u2190", color = Color.White) }
            Button(onClick = { power = !power }) { Text(if (power) "ON" else "OFF") }
            Button(onClick = {}, interactionSource = press) { Text("Press") }
            OutlinedButton(onClick = { source = (source + 1) % SOURCES.size }) { Text(SOURCES[source].second, color = Color.White) }
            if (ac) {
                OutlinedButton(onClick = { freq = (freq + 1) % FREQS.size }) { Text("${FREQS[freq].toInt()} Hz", color = Color.White) }
                OutlinedButton(onClick = { amp = (amp + 1) % AMPS.size }) { Text("${AMPS[amp].toInt()} V", color = Color.White) }
            }
            OutlinedButton(onClick = { scopeShown = !scopeShown }) { Text("Scope", color = Color.White) }
            OutlinedButton(onClick = { recipes = true }) { Text("Circuits", color = Color.White) }
            OutlinedButton(onClick = { history.lastOrNull()?.let { board = it; history = history.dropLast(1); burnt = emptySet() } }) { Text("Undo", color = Color.White) }
            OutlinedButton(onClick = { change(BreadBoard()); burnt = emptySet(); probe1 = null; probe2 = null }) { Text("Clear", color = Color.White) }
        }
        if (scopeShown) {
            val span = maxOf(kotlin.math.abs(one.min), kotlin.math.abs(one.max), kotlin.math.abs(two.min), kotlin.math.abs(two.max), 1f)
            Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                drawRect(Color(0xFF06140F))
                for (i in 1..9) drawLine(Color(0x2200FFAA), Offset(size.width * i / 10, 0f), Offset(size.width * i / 10, size.height))
                listOf(frame.ch1 to Color(0xFFFFD54A), frame.ch2 to Color(0xFF4FC3F7)).forEach { (data, color) ->
                    fun point(i: Int) = Offset(size.width * i / (SAMPLES - 1), size.height / 2 * (1 - data[i] / (span * 1.1f)))
                    for (i in 1 until SAMPLES) if (!data[i].isNaN() && !data[i - 1].isNaN()) drawLine(color, point(i - 1), point(i), 2.dp.toPx())
                }
            }
            Text("CH1 %.2f Vpp %.2f Vdc   CH2 %.2f Vpp %.2f Vdc".format(one.pp, one.avg, two.pp, two.avg), color = Color.LightGray, fontSize = 10.sp)
        }
        AndroidView(
            factory = { BreadGameView(it).also { made -> view = made } },
            update = {
                it.onDown = { h ->
                    val used = partAt(h) != null || !board.isFree(h) || h == probe1 || h == probe2 || (h != PLUS && h != MINUS)
                    if (used) { startHole = h; hover = h; note = nameOf(h) }
                    used
                }
                it.onDrag = { h -> hover = h; if (h != null) note = nameOf(h) }
                it.onUp = ::release
                it.show(scene, models)
            },
            modifier = Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { origin = it.positionInWindow() }
        )
        Text(if (frame.failed) "Cannot solve: check for a short." else if (burnt.isNotEmpty()) "A part burned out. Drag it away." else note,
            color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
        KIT.chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { kind ->
                    var spot by remember { mutableStateOf(Offset.Zero) }
                    Box(
                        Modifier.weight(1f).height(40.dp).background(Color(0xFF2C313A), RoundedCornerShape(8.dp))
                            .onGloballyPositioned { spot = it.positionInWindow() }
                            .pointerInput(kind.label) {
                                detectDragGestures(
                                    onDragStart = { carried = kind; note = "Drop ${kind.label} on a hole" },
                                    onDragEnd = { hover?.let { drop(kind, it) }; carried = null; hover = null },
                                    onDragCancel = { carried = null; hover = null }
                                ) { touch, _ ->
                                    touch.consume()
                                    // Aim a little above the finger so the hole stays visible.
                                    val at = spot + touch.position - origin - Offset(0f, 48.dp.toPx())
                                    hover = view?.holeAt(at.x, at.y)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(kind.label, color = Color.White, fontSize = 11.sp) }
                }
                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
'''
game += studio.replace("//SIM\n", sim)

imports = """foundation.background foundation.gestures.detectDragGestures foundation.shape.RoundedCornerShape
foundation.verticalScroll material3.AlertDialog material3.TextButton ui.Alignment ui.layout.onGloballyPositioned
ui.layout.positionInWindow ui.input.pointer.pointerInput ui.platform.LocalContext""".split()
extra = "".join(f"import androidx.compose.{n}\n" for n in imports)
extra += ("import android.opengl.Matrix\nimport com.wisdomtower.academy.ui.lab.LabChrome\n"
          "import com.wisdomtower.academy.ui.labgames.GlbMesh\nimport com.wisdomtower.academy.ui.labgames.readGlb\n")
game = sub(game, "import androidx.compose.foundation.Canvas\n", "import androidx.compose.foundation.Canvas\n" + extra)

view += r'''
internal fun leadItem(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Item =
    rod(P(x1, y1, z1), P(x2, y2, z2), 0.08f, METAL)

internal fun haloItem(holes: List<Hole>, glow: Float): Item {
    val a = holes.first().position()
    val b = holes.last().position()
    return block((a.x + b.x) / 2, 2.2f, (a.z + b.z) / 2, 3.6f, 3.6f, 3.6f, rgb(0xFF3B30L), SPHERE, 1f, 0.25f * glow)
}
'''

GAME.write_text(game, encoding="utf-8")
VIEW.write_text(view, encoding="utf-8")
SCREEN.write_text(screen, encoding="utf-8")
print("patched breadboard studio")
