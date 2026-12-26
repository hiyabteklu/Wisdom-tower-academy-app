package com.wisdomtower.academy.ui.lab3

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2SpeedPresets
import com.wisdomtower.academy.ui.lab2.Lab2ValueKnobDialog

/** Lab3 workspace. Scope and board are siblings in a Column; see docs/lab3/RULES.md. */
@Composable
fun Lab3Screen(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val circuit by vm.circuit.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val partId by vm.selectedPartId.collectAsState()
    val wireId by vm.selectedWireId.collectAsState()
    val pin by vm.selectedPin.collectAsState()
    val controller = remember { Lab2SimController(vm.circuit.value) }
    val sim by controller.state.collectAsState()
    val viewport = remember { BoardViewport() }
    val editor = remember { Lab3Editor(vm, controller, viewport, density) }
    val dots = remember { Lab3Dots() }
    var cameraTick by remember { mutableIntStateOf(0) }
    var showLibrary by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showScopeSheet by remember { mutableStateOf(false) }
    var knobPartId by remember { mutableStateOf<String?>(null) }
    var synced by remember { mutableStateOf(circuit) }
    var graphBounds by remember { mutableStateOf(Rect.Zero) }
    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    val onUserScaled = rememberLab3AutoScale(controller, circuit.name, sim.scopeState, sim.renderTick)
    val probes = sim.scopeState.channels.mapNotNull { ch ->
        val id = ch.partId
        if (ch.isConnected && id != null) ch.index to PinRef(id, ch.pin) else null
    }

    fun fit() {
        lab3Fit(viewport, vm.circuit.value, density)
        cameraTick++
    }

    LaunchedEffect(Unit) {
        vm.pause()
        vm.clearSelection()
        lab3Load(controller, vm.circuit.value)
        fit()
    }
    LaunchedEffect(circuit) {
        if (circuit != synced) {
            val newCircuit = circuit.name != synced.name
            synced = circuit
            if (newCircuit) {
                editor.cancel()
                lab3Load(controller, circuit)
                fit()
            } else {
                controller.syncCircuit(circuit, carryState = true, resetScope = false)
                viewport.recomputeBoardBounds(circuit)
                cameraTick++
            }
        }
    }
    DisposableEffect(controller) { onDispose { controller.dispose() } }
    LaunchedEffect(controller) {
        while (true) withFrameNanos { now ->
            controller.onFrameNanos(now)
            val latest = controller.state.value
            dots.advance(now, vm.circuit.value, latest.running, latest.snapshot.partCurrents)
        }
    }
    BackHandler(enabled = showLibrary || showScopeSheet) {
        showLibrary = false
        showScopeSheet = false
    }

    fun loadExperiment(exp: LabExperiment) {
        val next = exp.build()
        editor.cancel()
        vm.loadCircuit(next, null, exp)
        synced = next
        controller.loadCircuit(next, exp.defaultTimeDivSec, lab3Presets(exp))
        controller.mutateScope { setScopeVisible(true) }
        lab3Fit(viewport, next, density)
        cameraTick++
        showLibrary = false
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Lab3TopBar(
                name = circuit.name,
                status = "t = ${formatEngineering(sim.simTimeSec, "s")} · ${Lab2SpeedPresets.format(sim.simTimePerRealSec)}",
                isError = false,
                canUndo = canUndo,
                onBack = {
                    controller.pause()
                    onExit()
                },
                onUndo = { editor.undo() },
                onMenu = { showMenu = true },
                onScope = if (sim.scopeState.visible) null else {
                    { controller.mutateScope { setScopeVisible(true) } }
                }
            )
            if (sim.scopeState.visible) {
                Lab3ScopePane(
                    controller = controller,
                    state = sim.scopeState,
                    tick = sim.renderTick,
                    onUserScaled = onUserScaled,
                    onGraphBounds = { graphBounds = it },
                    onSettings = { showScopeSheet = true },
                    modifier = Modifier.fillMaxWidth().weight(0.38f)
                )
            }
            Box(
                Modifier.fillMaxWidth().weight(0.62f)
                    .onGloballyPositioned { boardBounds = it.boundsInRoot() }
                    .clipToBounds()
            ) {
                Lab3Board(
                    circuit = circuit,
                    viewport = viewport,
                    cameraTick = cameraTick,
                    marks = Lab3Marks(
                        partId = partId,
                        wireId = wireId,
                        pin = pin,
                        wireStart = editor.wireStart,
                        bends = editor.bends,
                        probes = probes,
                        showProbeMarks = !sim.scopeState.visible
                    ),
                    voltages = sim.snapshot.wireVoltages,
                    dots = dots,
                    onTap = editor::tap,
                    onDragStart = editor::dragStart,
                    onCameraChange = { cameraTick++ },
                    modifier = Modifier.fillMaxSize()
                )
                Lab3Actions(
                    vm = vm,
                    controller = controller,
                    editor = editor,
                    running = sim.running,
                    onValue = { knobPartId = it },
                    onOpenPartDoc = onOpenPartDoc,
                    onFit = ::fit,
                    onAdd = {
                        editor.cancel()
                        showLibrary = true
                    }
                )
                sim.snapshot.error?.let { Lab3ErrorCard(it, Modifier.align(Alignment.TopCenter)) }
            }
        }
        if (sim.scopeState.visible) {
            Lab3Cables(circuit, viewport, cameraTick, probes, editor.tipDrag, graphBounds, boardBounds)
        }
        if (showScopeSheet && sim.scopeState.visible) {
            Lab3ScopeSheet(controller, sim.scopeState, onUserScaled) { showScopeSheet = false }
        }
        if (showLibrary) {
            Lab3Library(
                vm = vm,
                viewport = viewport,
                onLoadExperiment = ::loadExperiment,
                onOpenPartDoc = onOpenPartDoc,
                onOpenInstrumentDoc = onOpenInstrumentDoc,
                onOpenExampleDoc = onOpenExampleDoc,
                onClose = { showLibrary = false }
            )
        }
        if (showMenu) {
            Lab3Menu(vm, controller, sim.simTimePerRealSec) { showMenu = false }
        }
        val knobPart = circuit.parts.firstOrNull { it.id == knobPartId }
        if (knobPart != null) {
            Lab2ValueKnobDialog(
                part = knobPart,
                onApplyParam = { key, value -> vm.updateParam(knobPart.id, key, value) },
                onApplyLabel = { label -> vm.updateLabel(knobPart.id, label) },
                onDismiss = { knobPartId = null }
            )
        }
    }
}
