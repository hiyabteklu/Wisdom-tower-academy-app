package com.wisdomtower.academy.ui.lab2

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab.SavedLabFile
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.performWisdomHaptic

/**
 * Rebuilt Virtual Lab workspace (`ui/lab2`).
 * - Full-screen dotted board with floating glass controls; NO second bottom navigation bar.
 * - Single `withFrameNanos` clock driving [Lab2SimController] off the main thread.
 * - Bottom contextual action bar when a part is selected: **Value | Manual | Rotate | Scope | Delete**.
 * - Unified Library drawer: Parts, Examples (+ Saved Circuits), Manuals, with persistent search.
 */
@Composable
fun Lab2Screen(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density

    val circuit by vm.circuit.collectAsState()
    val selectedPartId by vm.selectedPartId.collectAsState()
    val selectedWireId by vm.selectedWireId.collectAsState()
    val selectedPin by vm.selectedPin.collectAsState()
    val pendingWirePin by vm.pendingWirePin.collectAsState()
    val wireMode by vm.wireMode.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val runAttempted by vm.runAttempted.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()

    val controller = remember { Lab2SimController(vm.circuit.value) }
    val simState by controller.state.collectAsState()
    val viewport = remember { BoardViewport() }

    var attachingProbe by remember { mutableStateOf<Lab2ProbeTarget?>(null) }
    var showValueKnobFor by remember { mutableStateOf<String?>(null) }
    var showLibrary by remember { mutableStateOf(false) }
    var libraryInitialTab by remember { mutableIntStateOf(0) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }
    var dotPhase by remember { mutableFloatStateOf(0f) }

    // Ensure the legacy ViewModel loop stays stopped while Lab2 drives the single simulation clock.
    LaunchedEffect(Unit) {
        vm.pause()
        controller.loadCircuit(vm.circuit.value)
        viewport.fitCircuit(vm.circuit.value)
    }

    // Keep Lab2SimController in sync whenever the user edits the circuit through vm (preserving ECE lock checks).
    var lastSyncedCircuit by remember { mutableStateOf(circuit) }
    LaunchedEffect(circuit) {
        if (circuit != lastSyncedCircuit) {
            lastSyncedCircuit = circuit
            controller.syncCircuit(circuit, carryState = true, resetScope = false)
            viewport.recomputeBoardBounds(circuit)
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.dispose() }
    }

    // SINGLE `withFrameNanos` clock driving both real-time simulation AND moving current dots.
    LaunchedEffect(controller) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                controller.onFrameNanos(ns)
                if (lastNs > 0L && controller.core.running) {
                    val dt = ((ns - lastNs) / 1_000_000_000.0).coerceIn(0.0, 0.05).toFloat()
                    dotPhase = (dotPhase + dt * 1.1f) % 1000f
                }
                lastNs = ns
            }
        }
    }

    val selectedPart = remember(circuit, selectedPartId) {
        selectedPartId?.let { id -> circuit.parts.firstOrNull { it.id == id } }
    }
    val selectedWire = remember(circuit, selectedWireId) {
        selectedWireId?.let { id -> circuit.wires.firstOrNull { it.id == id } }
    }
    val bottomControlsHeightDp = when {
        simState.scopeState.visible -> 86f
        selectedPart != null || selectedWire != null || selectedPin != null -> 76f
        else -> 16f
    }
    val safeTopPx = 112f * density
    val safeBottomPx = bottomControlsHeightDp * density

    fun loadExperiment(exp: LabExperiment) {
        val nextCircuit = exp.build()
        vm.loadCircuit(nextCircuit, null, exp)
        lastSyncedCircuit = nextCircuit
        val presets = exp.defaultProbes.map {
            Lab2ProbePreset(it.channel, it.partId, it.pin, it.voltDiv, it.refPartId, it.refPin)
        }
        controller.loadCircuit(nextCircuit, exp.defaultTimeDivSec, presets)
        viewport.fitCircuit(nextCircuit)
        showLibrary = false
        attachingProbe = null
    }

    fun loadSavedFile(file: SavedLabFile) {
        val loaded = LabStore.load(context, file.fileName) ?: return
        vm.loadCircuit(loaded, file.fileName, null)
        lastSyncedCircuit = loaded
        controller.loadCircuit(loaded)
        viewport.fitCircuit(loaded)
        showLibrary = false
        attachingProbe = null
    }

    fun saveCurrentCircuit() {
        val savedName = LabStore.save(context, circuit, currentFileName)
        vm.markSaved(savedName, circuit.name)
        performWisdomHaptic(view, WisdomHaptic.Confirm)
    }

    fun shareCircuitJson(name: String, json: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, name)
            putExtra(Intent.EXTRA_TEXT, json)
        }
        context.startActivity(Intent.createChooser(send, "Share circuit"))
    }

    fun probeSelectedPart(partId: String) {
        val part = circuit.parts.firstOrNull { it.id == partId } ?: return
        val def = PartCatalog.get(part.type) ?: return
        val targetPin = def.pins.firstOrNull()?.index ?: 0
        controller.mutateScope { probeTargetWithSmartChannel(PinRef(partId, targetPin)) }
        performWisdomHaptic(view, WisdomHaptic.Confirm)
    }

    fun probeSelectedWire(wireId: String) {
        val wire = circuit.wires.firstOrNull { it.id == wireId } ?: return
        controller.mutateScope { probeTargetWithSmartChannel(wire.from) }
        performWisdomHaptic(view, WisdomHaptic.Confirm)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. FULL-SCREEN BOARD CANVAS (edge-to-edge, probes + scope share the exact Canvas layer)
        Lab2BoardCanvas(
            circuit = circuit,
            snapshot = simState.snapshot,
            wireCurrents = simState.wireCurrents,
            scopeState = simState.scopeState,
            scopeEngine = controller.core.scopeEngine,
            viewport = viewport,
            dotPhase = dotPhase,
            renderTick = simState.renderTick,
            selectedPartId = selectedPartId,
            selectedWireId = selectedWireId,
            selectedPin = selectedPin,
            pendingWirePin = pendingWirePin,
            attachingProbe = attachingProbe,
            runAttempted = runAttempted,
            safeTopPx = safeTopPx,
            safeBottomPx = safeBottomPx,
            onTapPart = { id -> vm.selectPart(id) },
            onDoubleTapPart = { id ->
                val p = circuit.parts.firstOrNull { it.id == id }
                val def = p?.let { PartCatalog.get(it.type) }
                if (def?.isToggleable == true) {
                    vm.toggleSelectedOrPart(id)
                } else {
                    vm.selectPart(id)
                    showValueKnobFor = id
                }
            },
            onTapPin = { ref -> vm.tapPin(ref) },
            onTapWire = { wId, gx, gy -> vm.tapWire(wId, gx, gy) },
            onTapEmptyDot = { gx, gy ->
                if (attachingProbe != null) {
                    attachingProbe = null
                } else {
                    vm.tapEmptyDot(gx, gy)
                }
            },
            onBeginDragPart = { vm.beginDragSnapshot() },
            onMovePart = { id, gx, gy -> vm.movePart(id, gx, gy, recordUndo = false) },
            onEndDragPart = { vm.endDrag(commitRebuild = false) },
            onDropProbeOnPin = { target, pin ->
                controller.mutateScope {
                    if (target.isGroundClip) attachGroundClip(target.channel, pin)
                    else attachProbeTip(target.channel, pin)
                }
                attachingProbe = null
            },
            onDropProbeOnWire = { target, wireId, _, _ ->
                val wire = circuit.wires.firstOrNull { it.id == wireId }
                if (wire != null) {
                    controller.mutateScope {
                        if (target.isGroundClip) attachGroundClip(target.channel, wire.from)
                        else attachProbeTip(target.channel, wire.from)
                    }
                }
                attachingProbe = null
            },
            onUnplugProbe = { target ->
                controller.mutateScope {
                    if (target.isGroundClip) disconnectGroundClip(target.channel)
                    else disconnectProbeTip(target.channel)
                }
                attachingProbe = null
            },
            onMoveCrosshair = { which, frac ->
                controller.mutateScope { setCrosshair(which, frac) }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. FLOATING TOP BAR & PLAY STRIP
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        controller.pause()
                        onExit()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit lab",
                        tint = Lab2Colors.title,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            renameDraft = circuit.name
                            showRenameDialog = true
                        }
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = circuit.name,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Lab2Colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "t = ${formatEngineering(simState.simTimeSec, "s")} · ${Lab2SpeedPresets.format(simState.simTimePerRealSec)}",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 10.sp,
                        color = Lab2Colors.gold
                    )
                }
                IconButton(
                    onClick = { vm.undo() },
                    enabled = canUndo,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Lab2Colors.title else Lab2Colors.secondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        libraryInitialTab = 0
                        showLibrary = true
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Open library",
                        tint = Lab2Colors.gold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = { showMoreSheet = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = Lab2Colors.title,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Floating compact action strip (Run, Reset, Speed, Wire, Scope, Fit)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Primary gold Run/Pause pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Lab2Colors.gold)
                        .clickable {
                            controller.toggleRun()
                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (simState.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Lab2Colors.onGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (simState.running) "Pause" else "Run",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Lab2Colors.onGold
                    )
                }
                FloatingPill(Icons.Default.Refresh, "Reset", false) {
                    controller.reset()
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                }
                FloatingPill(Icons.Default.Timeline, if (wireMode) "Stop wire" else "Wire", wireMode) {
                    attachingProbe = null
                    vm.toggleWireMode()
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                }
                FloatingPill(Icons.Default.ShowChart, "Scope", simState.scopeState.visible) {
                    controller.mutateScope { toggleScopeVisible() }
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                }
                FloatingPill(Icons.Default.CenterFocusStrong, "Fit", false) {
                    viewport.fitCircuit(circuit)
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                }
                // Explicit simulation speed control (strictly independent of scope time/div)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "−",
                        color = Lab2Colors.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { controller.stepSimSpeed(-1) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Text(
                        text = Lab2SpeedPresets.format(simState.simTimePerRealSec),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Lab2Colors.gold
                    )
                    Text(
                        text = "+",
                        color = Lab2Colors.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { controller.stepSimSpeed(+1) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Live error banner
            simState.snapshot.error?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Lab2Colors.error.copy(alpha = 0.92f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = err.message,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            // Contextual wiring / probe-attachment guidance pill
            if (wireMode || pendingWirePin != null || attachingProbe != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Lab2Colors.blue.copy(alpha = 0.94f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val activeAttach = attachingProbe
                    Text(
                        text = when {
                            activeAttach != null -> {
                                val end = if (activeAttach.isGroundClip) "ground clip (−)" else "probe tip (+)"
                                "Tap any pin or wire to plug CH${activeAttach.channel + 1} $end"
                            }
                            pendingWirePin != null -> "Tap pin, wire, or empty dot to connect"
                            else -> "Tap any pin or dot to start wiring"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Lab2Colors.onBlue,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Done",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Lab2Colors.onBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                            .clickable {
                                attachingProbe = null
                                vm.finishWiring()
                            }
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // 3. FLOATING BOTTOM STACK (Contextual Action Bar OR Scope Controls — NO second bottom nav bar!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Contextual Bottom Action Bar when a component is selected: Value, Manual, Rotate, Scope, Delete
            if (selectedPart != null && selectedPart.type != NodeBuilder.JUNCTION_TYPE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomActionItem(Icons.Default.Tune, "Value", Lab2Colors.gold) {
                        showValueKnobFor = selectedPart.id
                    }
                    BottomActionItem(Icons.AutoMirrored.Filled.MenuBook, "Manual", Lab2Colors.blue) {
                        onOpenPartDoc(selectedPart.type)
                    }
                    BottomActionItem(Icons.AutoMirrored.Filled.RotateRight, "Rotate", Lab2Colors.title) {
                        vm.rotateSelected()
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                    }
                    BottomActionItem(Icons.Default.ShowChart, "Scope", Lab2Colors.positive) {
                        probeSelectedPart(selectedPart.id)
                    }
                    BottomActionItem(Icons.Default.Delete, "Delete", Lab2Colors.error) {
                        vm.deleteSelected()
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                    }
                }
            } else if (selectedWire != null) {
                // Wire colour swatch bar + Scope + Delete
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Lab2Colors.wireSwatches.forEach { (label, hex) ->
                            val swatchColor = hex?.let { Color(it) } ?: Lab2Colors.neutralWire
                            val active = selectedWire.colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) Lab2Colors.gold else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { vm.setWireColor(selectedWire.id, hex) }
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        BottomActionItem(Icons.Default.ShowChart, "Scope", Lab2Colors.positive) {
                            probeSelectedWire(selectedWire.id)
                        }
                        BottomActionItem(Icons.Default.Delete, "Delete", Lab2Colors.error) {
                            vm.deleteSelected()
                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                        }
                    }
                }
            } else if (selectedPin != null) {
                val pinRef = selectedPin
                if (pinRef != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WisdomPopupFill)
                            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomActionItem(Icons.Default.Timeline, "Wire", Lab2Colors.gold) {
                            vm.startWiringFromPin(pinRef)
                        }
                        BottomActionItem(Icons.Default.ShowChart, "Probe +", Lab2Colors.positive) {
                            controller.mutateScope { probeTargetWithSmartChannel(pinRef) }
                        }
                        BottomActionItem(Icons.Default.ShowChart, "Ref −", Lab2Colors.secondary) {
                            controller.mutateScope { attachGroundClip(scopeState.activeChannel, pinRef) }
                        }
                    }
                }
            }

            if (simState.scopeState.visible) {
                Lab2ScopeControlsBar(
                    scopeState = simState.scopeState,
                    attachingTarget = attachingProbe,
                    onSelectChannel = { ch -> controller.mutateScope { selectChannel(ch) } },
                    onAddChannel = { controller.mutateScope { addChannel() } },
                    onToggleChannel = { ch -> controller.mutateScope { toggleChannelEnabled(ch) } },
                    onBeginMoveProbe = { ch, isGnd ->
                        attachingProbe = if (attachingProbe?.channel == ch && attachingProbe?.isGroundClip == isGnd) {
                            null
                        } else {
                            vm.finishWiring()
                            Lab2ProbeTarget(ch, isGnd)
                        }
                    },
                    onDisconnectProbe = { ch, isGnd ->
                        controller.mutateScope {
                            if (isGnd) disconnectGroundClip(ch) else disconnectProbeTip(ch)
                        }
                    },
                    onStepVoltDiv = { ch, d -> controller.mutateScope { stepVoltDiv(ch, d) } },
                    onStepTimeDiv = { d -> controller.mutateScope { stepTimeDiv(d) } },
                    onCycleCoupling = { ch -> controller.mutateScope { cycleCoupling(ch) } },
                    onToggleAtten = { ch -> controller.mutateScope { toggleAtten(ch) } },
                    onToggleInvert = { ch -> controller.mutateScope { toggleInvert(ch) } },
                    onToggleMath = { controller.mutateScope { toggleMath() } },
                    onCycleTriggerMode = { controller.mutateScope { cycleTriggerMode() } },
                    onToggleTriggerEdge = { controller.mutateScope { toggleTriggerEdge() } },
                    onCycleTriggerChannel = { controller.mutateScope { cycleTriggerChannel() } },
                    onToggleRunStop = { controller.mutateScope { toggleScopeRunStop() } },
                    onArmSingle = { controller.mutateScope { armSingleTrigger() } },
                    onToggleCrosshair = { controller.mutateScope { toggleCrosshair() } },
                    onAutoScale = { controller.mutateScope { autoScale() } },
                    onToggleTall = { controller.mutateScope { toggleScopeTall() } },
                    onHide = { controller.mutateScope { setScopeVisible(false) } }
                )
            }
        }

        // 4. UNIFIED LIBRARY DRAWER (Parts, Examples + Saved, Manuals)
        AnimatedVisibility(visible = showLibrary, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .pointerInput(Unit) { }
                    .clickable { showLibrary = false }
            )
        }
        AnimatedVisibility(
            visible = showLibrary,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Lab2LibraryDrawer(
                    initialTab = libraryInitialTab,
                    iecSymbols = circuit.settings.iecSymbols,
                    onAddPart = { type ->
                        val (cx, cy) = viewport.centerGridCell()
                        val (fx, fy) = viewport.findNearestFreeSpot(circuit, type, cx, cy)
                        vm.addPart(type, fx, fy)
                        showLibrary = false
                    },
                    onOpenExperiment = ::loadExperiment,
                    onOpenSavedCircuit = ::loadSavedFile,
                    onSaveCurrentCircuit = ::saveCurrentCircuit,
                    onShareSavedCircuit = { file ->
                        val loaded = LabStore.load(context, file.fileName)
                        if (loaded != null) shareCircuitJson(loaded.name, LabJsonCodec.encode(loaded))
                    },
                    onOpenPartManual = { partType ->
                        showLibrary = false
                        onOpenPartDoc(partType)
                    },
                    onOpenInstrumentManual = { instId ->
                        showLibrary = false
                        onOpenInstrumentDoc(instId)
                    },
                    onOpenExampleDoc = { exp ->
                        showLibrary = false
                        onOpenExampleDoc(exp)
                    },
                    onClose = { showLibrary = false }
                )
            }
        }

        // 5. ROTARY VALUE KNOB DIALOG
        val knobPartId = showValueKnobFor
        val knobPart = remember(circuit, knobPartId) {
            knobPartId?.let { id -> circuit.parts.firstOrNull { it.id == id } }
        }
        if (knobPart != null) {
            Lab2ValueKnobDialog(
                part = knobPart,
                onApplyParam = { key, value -> vm.updateParam(knobPart.id, key, value) },
                onApplyLabel = { label -> vm.updateLabel(knobPart.id, label) },
                onDismiss = { showValueKnobFor = null }
            )
        }

        // 6. COMPACT MORE MENU DIALOG (display toggles, integration method, save & share)
        if (showMoreSheet) {
            val isDark = AppThemeMode.isDark
            val dialogBg = if (isDark) Color(0xF50E1726) else Color(0xF5F8F5EE)
            val dialogShape = RoundedCornerShape(24.dp)
            Dialog(
                onDismissRequest = { showMoreSheet = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .clip(dialogShape)
                        .background(dialogBg)
                        .border(1.dp, WisdomGlassBorder, dialogShape)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Board & Settings",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = WisdomInk
                    )
                    SettingToggleRow("Show voltage badges", circuit.settings.showVoltages) {
                        vm.updateSettings(circuit.settings.copy(showVoltages = it))
                    }
                    SettingToggleRow("Moving current dots", circuit.settings.showCurrentDots) {
                        vm.updateSettings(circuit.settings.copy(showCurrentDots = it))
                    }
                    SettingToggleRow("Show labels", circuit.settings.showLabels) {
                        vm.updateSettings(circuit.settings.copy(showLabels = it))
                    }
                    SettingToggleRow("Show values", circuit.settings.showValues) {
                        vm.updateSettings(circuit.settings.copy(showValues = it))
                    }
                    SettingToggleRow("IEC symbols", circuit.settings.iecSymbols) {
                        vm.updateSettings(circuit.settings.copy(iecSymbols = it))
                    }
                    val isTrap = circuit.settings.integration == IntegrationMethod.TRAPEZOIDAL
                    SettingToggleRow("Trapezoidal solver", isTrap) { on ->
                        vm.updateSettings(
                            circuit.settings.copy(
                                integration = if (on) IntegrationMethod.TRAPEZOIDAL else IntegrationMethod.BACKWARD_EULER
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.15f))
                                .border(1.dp, WisdomCyan.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                                .clickable {
                                    saveCurrentCircuit()
                                    showMoreSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Save", color = WisdomCyan, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isDark) Color(0x1FFFFFFF) else Color(0x140B1B33))
                                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                                .clickable {
                                    shareCircuitJson(circuit.name, LabJsonCodec.encode(circuit))
                                    showMoreSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Share", color = WisdomInk, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33))
                                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                                .clickable { showMoreSheet = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Close", color = WisdomMuted, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 7. RENAME CIRCUIT DIALOG
        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Rename circuit", fontFamily = OutfitFontFamily, color = Lab2Colors.title) },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Circuit name") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.renameCircuit(renameDraft)
                        showRenameDialog = false
                    }) {
                        Text("Save", color = Lab2Colors.gold, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("Cancel", color = Lab2Colors.secondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun FloatingPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) Lab2Colors.blue else WisdomPopupFill)
            .border(1.dp, if (active) Lab2Colors.blue else WisdomGlassBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Lab2Colors.onBlue else Lab2Colors.title,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Lab2Colors.onBlue else Lab2Colors.title
        )
    }
}

@Composable
private fun BottomActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val isDark = AppThemeMode.isDark
    val rowBg = if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = WisdomInk
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WisdomDarkOnCyan,
                checkedTrackColor = WisdomCyan,
                checkedBorderColor = WisdomCyan,
                uncheckedThumbColor = if (isDark) Color(0xFFB6C2D2) else Color(0xFF64748B),
                uncheckedTrackColor = if (isDark) Color(0x28FFFFFF) else Color(0x220B1B33),
                uncheckedBorderColor = WisdomGlassBorder
            )
        )
    }
}
