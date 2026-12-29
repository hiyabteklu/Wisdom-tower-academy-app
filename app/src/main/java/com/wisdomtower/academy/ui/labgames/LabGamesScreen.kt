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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.wisdomtower.academy.ui.lab.LabExport
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomBarFill
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomPillBar
import com.wisdomtower.academy.ui.theme.WisdomPillItem
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    "The two LEDs face opposite ways, so they take turns."
)

private val GAMES_TABS = listOf(
    WisdomPillItem("Components", Icons.Default.Memory),
    WisdomPillItem("Examples", Icons.Default.Science),
    WisdomPillItem("New project", Icons.Default.AddCircleOutline),
    WisdomPillItem("History", Icons.Default.History),
    WisdomPillItem("Guide", Icons.AutoMirrored.Filled.HelpOutline)
)

private typealias Library = Map<String, List<GlbMesh>>

/**
 * 3D Games / Build your own circuit section using the exact same [WisdomPillBar] bottom nav:
 * 0 = Components (3D viewer, auto-rotates until user touches),
 * 1 = Examples (tapping opens on breadboard; first edit copies to New project),
 * 2 = New project (empty or edited breadboard with floating transparent actions),
 * 3 = History (saved designs with Open, Rename, Delete, Export PDF, Export image),
 * 4 = Guide (wiring/controls help + steps and hints for the open example).
 */
@Composable
fun LabGamesScreen(
    onBack: () -> Unit,
    canEdit: Boolean = false,
    onEditLocked: () -> Unit = {}
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0..4, no tab history back stack
    var partIndex by remember { mutableIntStateOf(0) }

    // Breadboard workspace state
    var board by remember { mutableStateOf(BreadBoard()) }
    var undoStack by remember { mutableStateOf<List<BreadBoard>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<BreadBoard>>(emptyList()) }
    var projectName by remember { mutableStateOf("New project") }
    var savedFileName by remember { mutableStateOf<String?>(null) }
    var isExampleUnedited by remember { mutableStateOf(false) }
    var guideExampleIndex by remember { mutableStateOf<Int?>(null) }
    var activeWave by remember { mutableStateOf<String?>(null) }
    var activeFreq by remember { mutableStateOf(1000.0) }
    var activeAmp by remember { mutableStateOf(5.0) }
    var dirty by remember { mutableStateOf(false) }
    var boardVersion by remember { mutableIntStateOf(0) }

    // History state
    var savedFiles by remember { mutableStateOf(BreadStore.list(context)) }
    var renameTarget by remember { mutableStateOf<SavedBreadFile?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SavedBreadFile?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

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

    DisposableEffect(Unit) {
        LabChrome.fullScreen = true
        onDispose { LabChrome.fullScreen = false }
    }

    fun requireEdit(): Boolean {
        if (canEdit) return true
        onEditLocked()
        return false
    }

    fun autosaveIfNeeded() {
        if (!canEdit) return
        if (dirty && !isExampleUnedited && (board.parts.isNotEmpty() || board.jumpers.isNotEmpty())) {
            val saved = BreadStore.save(context, projectName, board, savedFileName)
            savedFileName = saved
            dirty = false
            savedFiles = BreadStore.list(context)
        }
    }

    fun applyEdit(next: BreadBoard, recordUndo: Boolean = true) {
        if (!requireEdit()) return
        if (next == board) return
        if (recordUndo) {
            undoStack = (undoStack + board).takeLast(40)
            redoStack = emptyList()
        }
        // First edit to an opened example turns it into a new copy; original example stays unchanged.
        if (isExampleUnedited) {
            isExampleUnedited = false
            savedFileName = null
            projectName = "$projectName (copy)"
        }
        board = next
        dirty = true
    }

    fun pushUndoSnapshot(snapshot: BreadBoard) {
        if (!canEdit) return
        if (undoStack.lastOrNull() != snapshot) {
            undoStack = (undoStack + snapshot).takeLast(40)
            redoStack = emptyList()
        }
    }

    fun undo() {
        if (!requireEdit()) return
        val prev = undoStack.lastOrNull() ?: return
        undoStack = undoStack.dropLast(1)
        redoStack = (redoStack + board).takeLast(40)
        board = prev
        dirty = true
    }

    fun redo() {
        if (!requireEdit()) return
        val next = redoStack.lastOrNull() ?: return
        redoStack = redoStack.dropLast(1)
        undoStack = (undoStack + board).takeLast(40)
        board = next
        dirty = true
    }

    fun openEmptyProject() {
        autosaveIfNeeded()
        board = BreadBoard()
        undoStack = emptyList()
        redoStack = emptyList()
        projectName = "New project"
        savedFileName = null
        isExampleUnedited = false
        guideExampleIndex = null
        activeWave = null
        activeFreq = 1000.0
        activeAmp = 5.0
        dirty = false
        boardVersion++
    }

    fun openExample(index: Int) {
        autosaveIfNeeded()
        val ex = BENCH_CIRCUITS[index]
        board = ex.board()
        undoStack = emptyList()
        redoStack = emptyList()
        projectName = ex.name
        savedFileName = null
        isExampleUnedited = true
        guideExampleIndex = index
        activeWave = ex.wave
        activeFreq = ex.freq
        activeAmp = ex.amp
        dirty = false
        boardVersion++
        tab = 2
    }

    fun openSaved(file: SavedBreadFile) {
        autosaveIfNeeded()
        val loaded = BreadStore.load(context, file.fileName) ?: return
        board = loaded.second
        undoStack = emptyList()
        redoStack = emptyList()
        projectName = loaded.first
        savedFileName = file.fileName
        isExampleUnedited = false
        guideExampleIndex = null
        activeWave = null
        activeFreq = 1000.0
        activeAmp = 5.0
        dirty = false
        boardVersion++
        tab = 2
    }

    fun stepPart(by: Int) {
        if (showcaseParts.isEmpty()) return
        partIndex = ((partIndex + by) % showcaseParts.size + showcaseParts.size) % showcaseParts.size
    }

    BackHandler(enabled = true) {
        when {
            confirmReset -> confirmReset = false
            renameTarget != null -> renameTarget = null
            deleteTarget != null -> deleteTarget = null
            else -> {
                autosaveIfNeeded()
                onBack()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (tab) {
                    0 -> {
                        if (library.isEmpty() || showcaseParts.isEmpty()) {
                            Text(
                                text = "Loading 3D parts\u2026",
                                color = WisdomMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            val safeIndex = partIndex % showcaseParts.size
                            val activePart = showcaseParts[safeIndex]
                            val meshes = library[activePart.file].orEmpty()

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${activePart.label} \u00B7 ${safeIndex + 1} / ${showcaseParts.size}",
                                    color = WisdomMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    PartShowcaseAndroidView(
                                        meshes = meshes,
                                        animate = animate,
                                        onSwipe = { stepPart(it) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    NavChevronButton(
                                        forward = false,
                                        onClick = { stepPart(-1) },
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 12.dp)
                                    )
                                    NavChevronButton(
                                        forward = true,
                                        onClick = { stepPart(1) },
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 12.dp)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                ) {
                                    showcaseParts.indices.forEach { idx ->
                                        val selected = idx == safeIndex
                                        Box(
                                            modifier = Modifier
                                                .size(width = if (selected) 18.dp else 6.dp, height = 6.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) WisdomCyan else WisdomInk.copy(alpha = 0.25f))
                                                .clickable { partIndex = idx }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "examples_label") {
                                Text(
                                    text = "Examples",
                                    color = WisdomMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            itemsIndexed(BENCH_CIRCUITS) { idx, ex ->
                                val shape = RoundedCornerShape(14.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(WisdomGlassFill)
                                        .border(1.dp, WisdomGlassBorder, shape)
                                        .clickable { openExample(idx) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.name,
                                            color = WisdomInk,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${ex.parts.size} parts \u00B7 ${ex.wires.size} wires",
                                            color = WisdomMuted,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(WisdomAccentEmerald.copy(alpha = 0.14f))
                                            .border(1.dp, WisdomAccentEmerald.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                                            .clickable { openExample(idx) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Open", color = WisdomAccentEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (library.isEmpty()) {
                            Text(
                                text = "Loading 3D breadboard\u2026",
                                color = WisdomMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            key(boardVersion) {
                                Stage(
                                    projectName = projectName,
                                    wave = activeWave,
                                    freq = activeFreq,
                                    amp = activeAmp,
                                    animateIntro = animate,
                                    board = board,
                                    canUndo = undoStack.isNotEmpty(),
                                    canRedo = redoStack.isNotEmpty(),
                                    hint = guideExampleIndex?.let { HINTS.getOrNull(it) }
                                        ?: "Add parts, tap Wire to connect two holes, or tap a part/wire to select and Delete.",
                                    library = library,
                                    canEdit = canEdit,
                                    onEditLocked = onEditLocked,
                                    onBoardEdit = { next, recordUndo -> applyEdit(next, recordUndo) },
                                    onPushUndoSnapshot = ::pushUndoSnapshot,
                                    onUndo = ::undo,
                                    onRedo = ::redo,
                                    onRequestReset = { if (requireEdit()) confirmReset = true }
                                )
                            }
                        }
                    }

                    3 -> {
                        val date = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()) }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "history_label") {
                                Text(
                                    text = "History",
                                    color = WisdomMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            if (savedFiles.isEmpty()) {
                                item(key = "history_empty") {
                                    Text(
                                        text = "Saved breadboard designs appear here.",
                                        color = WisdomMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                items(savedFiles, key = { it.fileName }) { file ->
                                    val shape = RoundedCornerShape(14.dp)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(WisdomGlassFill)
                                            .border(1.dp, WisdomGlassBorder, shape)
                                            .clickable { openSaved(file) }
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column {
                                            Text(file.name, color = WisdomInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${date.format(Date(file.modifiedMs))} \u00B7 ${file.partCount} parts \u00B7 ${file.wireCount} wires",
                                                color = WisdomMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(WisdomButtonFill)
                                                    .border(1.dp, WisdomButtonEdge, RoundedCornerShape(999.dp))
                                                    .clickable { openSaved(file) }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Open", color = WisdomOnButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(
                                                onClick = {
                                                    if (!requireEdit()) return@IconButton
                                                    renameTarget = file
                                                    renameDraft = file.name
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Rename", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    BreadStore.load(context, file.fileName)?.let { (name, savedBoard) ->
                                                        LabExport.exportBreadboardPdf(context, name, savedBoard)
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    BreadStore.load(context, file.fileName)?.let { (name, savedBoard) ->
                                                        LabExport.exportBreadboardPng(context, name, savedBoard)
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Default.Image, contentDescription = "Export image", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(WisdomAccentRose.copy(alpha = 0.14f))
                                                    .border(1.dp, WisdomAccentRose.copy(alpha = 0.48f), CircleShape)
                                                    .clickable { if (requireEdit()) deleteTarget = file },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = WisdomAccentRose, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val openExample = guideExampleIndex?.let { BENCH_CIRCUITS.getOrNull(it) }
                        val openHint = guideExampleIndex?.let { HINTS.getOrNull(it) }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "guide_label") {
                                Text(
                                    text = "Guide",
                                    color = WisdomMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            item(key = "guide_controls") {
                                val shape = RoundedCornerShape(14.dp)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(WisdomGlassFill)
                                        .border(1.dp, WisdomGlassBorder, shape)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Wiring & controls", color = WisdomInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("• One finger drags the camera or a grabbed part.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Two fingers pinch to zoom, pan, and twist.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Double tap resets the camera view.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Tap Wire, then tap two holes to connect them.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Tap a part or wire to select it, then tap Delete.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Undo and Redo cover add, move, wire, and delete.", color = WisdomMuted, fontSize = 13.sp)
                                    Text("• Red rail is +, blue rail is \u2212. Rows a\u2013e and f\u2013j are joined in columns.", color = WisdomMuted, fontSize = 13.sp)
                                }
                            }
                            if (openExample != null) {
                                item(key = "guide_example") {
                                    val shape = RoundedCornerShape(14.dp)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(WisdomGlassFill)
                                            .border(1.dp, WisdomGlassBorder, shape)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(openExample.name, color = WisdomInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        openHint?.let {
                                            Text("Hint: $it", color = WisdomCyan, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Text("Parts", color = WisdomInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                                        openExample.parts.forEachIndexed { idx, part ->
                                            Text(
                                                "${idx + 1}. ${part.type} at ${part.pins.joinToString(", ")}",
                                                color = WisdomMuted,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                        if (openExample.wires.isNotEmpty()) {
                                            Text("Wires", color = WisdomInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                                            openExample.wires.forEachIndexed { idx, (a, b) ->
                                                Text(
                                                    "${idx + 1}. Connect $a to $b",
                                                    color = WisdomMuted,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Shared 5-tab bottom navigation composable (exact same bar as main app & lab workspace)
            WisdomPillBar(
                items = GAMES_TABS,
                selectedIndex = tab,
                onItemSelected = { next ->
                    if (next == 2 && tab != 2 && isExampleUnedited && board.parts.isEmpty() && board.jumpers.isEmpty()) {
                        openEmptyProject()
                    } else if (next == 3) {
                        autosaveIfNeeded()
                        savedFiles = BreadStore.list(context)
                    } else if (next == 2 && tab != 2 && guideExampleIndex == null && savedFileName == null && !dirty) {
                        openEmptyProject()
                    }
                    tab = next
                },
                selectionAccent = WisdomCyan,
                reselectable = false
            )
        }

        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                containerColor = WisdomPopupFill,
                title = { Text("Reset breadboard?", color = WisdomInk) },
                text = {
                    Text(
                        if (guideExampleIndex != null) "Restore this circuit to its original state?"
                        else "Clear all parts and wires from the board?",
                        color = WisdomMuted
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmReset = false
                        val gIdx = guideExampleIndex
                        if (gIdx != null) {
                            board = BENCH_CIRCUITS[gIdx].board()
                            isExampleUnedited = true
                            projectName = BENCH_CIRCUITS[gIdx].name
                            savedFileName = null
                        } else {
                            board = BreadBoard()
                        }
                        undoStack = emptyList()
                        redoStack = emptyList()
                        dirty = false
                        boardVersion++
                    }) {
                        Text("Reset", color = WisdomAccentRose, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) {
                        Text("Cancel", color = WisdomMuted)
                    }
                }
            )
        }

        renameTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { renameTarget = null },
                containerColor = WisdomPopupFill,
                title = { Text("Rename design", color = WisdomInk) },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Name") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        BreadStore.rename(context, target.fileName, renameDraft)
                        savedFiles = BreadStore.list(context)
                        renameTarget = null
                    }) {
                        Text("Save", color = WisdomCyan, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { renameTarget = null }) {
                        Text("Cancel", color = WisdomMuted)
                    }
                }
            )
        }

        deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                containerColor = WisdomPopupFill,
                title = { Text("Delete design?", color = WisdomInk) },
                text = { Text("Remove \"${target.name}\" from saved history?", color = WisdomMuted) },
                confirmButton = {
                    TextButton(onClick = {
                        BreadStore.delete(context, target.fileName)
                        if (savedFileName == target.fileName) savedFileName = null
                        savedFiles = BreadStore.list(context)
                        deleteTarget = null
                    }) {
                        Text("Delete", color = WisdomAccentRose, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) {
                        Text("Cancel", color = WisdomMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun NavChevronButton(
    forward: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.30f)
            .size(42.dp)
            .clip(CircleShape)
            .background(WisdomBarFill)
            .border(BorderStroke(1.dp, WisdomGlassBorder), CircleShape)
    ) {
        Icon(
            imageVector = if (forward) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = if (forward) "Next" else "Previous",
            tint = WisdomInk,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun FloatingBoardAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    tint: Color = if (active) WisdomCyan else WisdomInk,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.32f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Translucent OpenGL TextureView showing one large 3D GLB model over [AtmosphereBackground].
 * Auto-rotates until the user touches it; after that, the user controls rotation and zoom.
 * Swipe left/right moves through the parts in order.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
private class PartShowcaseView(
    context: Context,
    private val animate: Boolean
) : TextureView(context), TextureView.SurfaceTextureListener {

    var onSwipe: (Int) -> Unit = {}

    private val renderer = PartRenderer().apply {
        clear = floatArrayOf(0f, 0f, 0f, 0f)
        yaw = 28f
        pitch = 20f
        zoom = 1.0f
    }

    @Volatile private var running = false
    @Volatile private var wide = 0
    @Volatile private var high = 0
    @Volatile private var userTouched = false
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
            userTouched = true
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
        userTouched = false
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
                if (animate && !userTouched) {
                    renderer.yaw = (renderer.yaw + 1.4f) % 360f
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
                userTouched = true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                pinched = true
                userTouched = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount > 1) pinched = true
                if (!pinched) {
                    renderer.yaw = (renderer.yaw + (event.x - lastX) / density * 0.65f) % 360f
                    renderer.pitch = (renderer.pitch + (event.y - lastY) / density * 0.55f) % 360f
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
                        }
                        lastTap = event.eventTime
                    }
                }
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
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            PartShowcaseView(ctx, animate).apply {
                this.onSwipe = onSwipe
                show(meshes)
            }
        },
        update = { view ->
            view.onSwipe = onSwipe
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

private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}

private class Drag {
    var id: String? = null
    var x = 0f
    var y = 0f
    var moved = false
    var snapshot: BreadBoard? = null
}

@Composable
private fun Stage(
    projectName: String,
    wave: String?,
    freq: Double,
    amp: Double,
    animateIntro: Boolean,
    board: BreadBoard,
    canUndo: Boolean,
    canRedo: Boolean,
    hint: String,
    library: Library,
    canEdit: Boolean,
    onEditLocked: () -> Unit,
    onBoardEdit: (BreadBoard, Boolean) -> Unit,
    onPushUndoSnapshot: (BreadBoard) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestReset: () -> Unit
) {
    val density = LocalDensity.current.density
    val backdropBase = AppBackground.selected.base
    var closed by remember { mutableStateOf(emptySet<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var selectedPartId by remember { mutableStateOf<String?>(null) }
    var selectedWireIndex by remember { mutableStateOf<Int?>(null) }
    var power by remember { mutableStateOf(true) }
    var wiring by remember { mutableStateOf(false) }
    var wireStart by remember { mutableStateOf<Hole?>(null) }
    var showHint by remember { mutableStateOf(false) }
    var glows by remember { mutableStateOf(emptyMap<String, Float>()) }
    val previous = remember { arrayOfNulls<Simulator>(1) }
    val drag = remember { Drag() }

    LaunchedEffect(board, power, closed, held, wave, freq, amp) {
        val source = if (wave != null) PlacedPart("src", wave, listOf(benchHole("+1"), benchHole("-1")), mapOf("amp" to amp, "f" to freq))
        else PlacedPart("src", "dc_source", listOf(benchHole("+1"), benchHole("-1")), mapOf("v" to if (power) 9.0 else 0.0))
        val live = board.parts.map {
            if (it.type == "push_switch" || it.type == "spst_switch") {
                it.copy(params = mapOf("closed" to if (it.id in closed || it.id == held) 1.0 else 0.0))
            } else it
        }
        val full = board.copy(parts = listOf(source) + live)
        val dt = if (wave == null) 0.001 else LabScopeEngine.recommendedDtSec(
            LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, 0.25 / freq, 0), 1.0 / freq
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
        val steps = if (wave == null) 33 else if (freq < 20) (0.033 / dt).roundToInt().coerceIn(1, 2000)
        else (1.0 / freq / dt).roundToInt().coerceIn(50, 2000)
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
        if (p.id == selectedPartId) p.holes.forEach { extra.add(ringItem(it)) }
    }
    selectedWireIndex?.let { idx ->
        board.jumpers.getOrNull(idx)?.let { j ->
            extra.add(ringItem(j.from))
            extra.add(ringItem(j.to))
        }
    }
    wireStart?.let { extra.add(ringItem(it)) }
    val base = breadScene(board.copy(parts = emptyList()), Solved(emptyMap()), null, emptySet(), held != null, power)
    val batteryEnd = breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size
    val scene = (if (wave != null) base.filterIndexed { i, _ -> i < batteryEnd - 9 || i >= batteryEnd } else base)
        .drop(if (library["breadboard"] != null) boardItemCount else 0) + leads + extra

    val hasSelection = selectedPartId != null || (selectedWireIndex != null && selectedWireIndex in board.jumpers.indices)

    Column(Modifier.fillMaxSize()) {
        PartStrip(
            files = KITS.map { kit ->
                if (kit.type == "spst_switch") "switch"
                else fileFor(PlacedPart("icon", kit.type, kit.columns.map { Hole.Main('a', 1 + it) }, kit.params))
            },
            names = KITS.map { it.label },
            library = library,
            onPick = {
                if (!canEdit) onEditLocked()
                else add(board, KITS[it])?.let { next -> onBoardEdit(next, true) }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { BenchView(it) },
                update = { v ->
                    v.setClearColor(backdropBase.red, backdropBase.green, backdropBase.blue)
                    v.frame(
                        BenchCamera(radius = 13f, yaw = 90f, pitch = 62f, minPitch = 5f, maxPitch = 90f),
                        animateIntro = animateIntro
                    )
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
                                drag.snapshot = board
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
                        if (!canEdit) {
                            drag.id = null
                            drag.snapshot = null
                            held = null
                            onEditLocked()
                            return@hold
                        }
                        if (!drag.moved) {
                            drag.snapshot?.let(onPushUndoSnapshot)
                        }
                        drag.moved = true
                        held = null
                        selectedPartId = part.id
                        selectedWireIndex = null
                        v.holeAt(x, y)?.let { hole ->
                            moved(board, part, hole)?.let { next -> onBoardEdit(next, false) }
                        }
                    }
                    v.onRelease = { x, _ ->
                        val part = board.parts.firstOrNull { it.id == drag.id }
                        if (part != null && !drag.moved && x >= 0f) {
                            selectedPartId = part.id
                            selectedWireIndex = null
                            if (part.type == "spst_switch") closed = if (part.id in closed) closed - part.id else closed + part.id
                        }
                        drag.id = null
                        drag.snapshot = null
                        held = null
                    }
                    v.onTap = tap@{ x, y ->
                        if (wiring) {
                            val hole = v.holeAt(x, y) ?: return@tap
                            val start = wireStart
                            val old = board.jumpers.firstOrNull { it.from == hole || it.to == hole }
                            if (start == null && old != null) {
                                onBoardEdit(board.copy(jumpers = board.jumpers - old), true)
                            } else if (start == null) {
                                if (board.isFree(hole)) wireStart = hole
                            } else {
                                board.connect(start, hole)?.let { onBoardEdit(it, true) }
                                wireStart = null
                            }
                            return@tap
                        }
                        // Tap a part to select it
                        val hitPart = board.parts.firstOrNull { part ->
                            val a = part.holes.first().position()
                            val b = part.holes.last().position()
                            near(x, y, (a.x + b.x) / 2, 1f, (a.z + b.z) / 2, 30f)
                        }
                        if (hitPart != null) {
                            selectedPartId = hitPart.id
                            selectedWireIndex = null
                            return@tap
                        }
                        // Tap a wire to select it
                        val hitWireIdx = board.jumpers.indexOfFirst { jumper ->
                            val a = jumper.from.position()
                            val b = jumper.to.position()
                            val sa = v.screenOf(a.x, 0.5f, a.z) ?: return@indexOfFirst false
                            val sb = v.screenOf(b.x, 0.5f, b.z) ?: return@indexOfFirst false
                            distToSegment(x, y, sa.first, sa.second, sb.first, sb.second) < 18f * density
                        }
                        if (hitWireIdx >= 0) {
                            selectedPartId = null
                            selectedWireIndex = hitWireIdx
                        } else {
                            selectedPartId = null
                            selectedWireIndex = null
                        }
                    }
                    v.show(scene, models)
                },
                modifier = Modifier.fillMaxSize()
            )

            // Floating transparent action buttons along the outer edges (not a second bar or grid, never covering the board)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingBoardAction(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = canUndo, onClick = onUndo)
                FloatingBoardAction(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = canRedo, onClick = onRedo)
                FloatingBoardAction(
                    icon = Icons.Default.Delete,
                    label = "Delete",
                    enabled = hasSelection,
                    tint = if (hasSelection) WisdomAccentRose else WisdomMuted,
                    onClick = {
                        val pid = selectedPartId
                        val wIdx = selectedWireIndex
                        when {
                            pid != null -> {
                                onBoardEdit(board.remove(pid), true)
                                selectedPartId = null
                            }
                            wIdx != null && wIdx in board.jumpers.indices -> {
                                val nextWires = board.jumpers.toMutableList().also { it.removeAt(wIdx) }
                                onBoardEdit(board.copy(jumpers = nextWires), true)
                                selectedWireIndex = null
                            }
                        }
                    }
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingBoardAction(Icons.Default.Timeline, "Wire", active = wiring) {
                    if (!canEdit) {
                        onEditLocked()
                    } else {
                        wiring = !wiring
                        wireStart = null
                    }
                }
                if (wave == null) {
                    FloatingBoardAction(Icons.Default.Bolt, "Power", active = power) { power = !power }
                }
                FloatingBoardAction(Icons.Default.Lightbulb, "Hint", active = showHint) { showHint = !showHint }
                FloatingBoardAction(Icons.Default.Refresh, "Reset", onClick = onRequestReset)
            }

            if (showHint || wiring) {
                Text(
                    text = if (wiring) "Tap two holes to add a wire. Tap a wire end to remove it." else "$projectName: $hint",
                    color = WisdomInk,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WisdomPopupFill)
                        .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
