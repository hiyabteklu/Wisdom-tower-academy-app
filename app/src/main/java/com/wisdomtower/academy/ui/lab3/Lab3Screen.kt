package com.wisdomtower.academy.ui.lab3

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2ValueKnobDialog

/** Lab3 workspace. The instruments sit on the board and zoom with it. */
@Composable
fun Lab3Screen(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val circuit by vm.circuit.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val partId by vm.selectedPartId.collectAsState()
    val wireId by vm.selectedWireId.collectAsState()
    val pin by vm.selectedPin.collectAsState()
    val controller = remember { Lab2SimController(vm.circuit.value) }
    val sim by controller.state.collectAsState()
    val viewport = remember { BoardViewport() }
    val bench = remember { Lab3BenchLayout() }
    val editor = remember { Lab3Editor(vm, controller, viewport, density, bench) }
    val dots = remember { Lab3Dots() }
    var cameraTick by remember { mutableIntStateOf(0) }
    var showLibrary by remember { mutableStateOf(false) }
    var dockTab by remember { mutableStateOf<Int?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showScopeSheet by remember { mutableStateOf(false) }
    var knobPartId by remember { mutableStateOf<String?>(null) }
    var synced by remember { mutableStateOf(circuit) }
    val onUserScaled = rememberLab3AutoScale(controller, circuit.name, sim.scopeState, sim.renderTick)
    val probes = sim.scopeState.channels.mapNotNull { ch ->
        val id = ch.partId
        if (ch.isConnected && id != null) ch.index to PinRef(id, ch.pin) else null
    }
    // all three instruments stay on the bench
    LaunchedEffect(sim.scopeState.visible) {
        if (!sim.scopeState.visible) controller.mutateScope { setScopeVisible(true) }
    }

    fun benchBounds() = bench.bounds(controller.core.scopeState.visible)

    fun fit() {
        val current = vm.circuit.value
        viewport.recomputeBoardBounds(current)
        bench.placeIfNeeded(viewport.circuitBounds, current)
        lab3Fit(viewport, current, density, benchBounds())
        cameraTick++
    }

    fun benchMoved() {
        viewport.recomputeBoardBounds(vm.circuit.value, benchBounds())
        cameraTick++
    }

    LaunchedEffect(Unit) {
        vm.pause()
        vm.clearSelection()
        lab3Load(controller, vm.circuit.value)
        fit()
    }
    LaunchedEffect(sim.scopeState.visible) { fit() }
    LaunchedEffect(circuit) {
        if (circuit != synced) {
            val newCircuit = circuit.name != synced.name
            synced = circuit
            if (newCircuit) {
                editor.cancel()
                lab3Load(controller, circuit)
                bench.reset()
                fit()
            } else {
                controller.syncCircuit(circuit, carryState = true, resetScope = false)
                viewport.recomputeBoardBounds(circuit, benchBounds())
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
    BackHandler(enabled = showLibrary || showScopeSheet || dockTab != null) {
        showLibrary = false
        showScopeSheet = false
        dockTab = null
    }

    fun loadExperiment(exp: LabExperiment) {
        val next = exp.build()
        editor.cancel()
        vm.loadCircuit(next, null, exp)
        synced = next
        controller.loadCircuit(next, exp.defaultTimeDivSec, lab3Presets(exp))
        controller.mutateScope { setScopeVisible(true) }
        bench.reset()
        fit()
        showLibrary = false
        dockTab = null
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().then(
                if (dockTab == null) Modifier.lab3Pinch(viewport, bench, sim.scopeState.visible, { cameraTick++ }, ::benchMoved)
                else Modifier
            )) {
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
                    onResized = ::fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (sim.scopeState.visible) {
                    Lab3Instrument(
                        viewport = viewport,
                        cameraTick = cameraTick,
                        position = bench.scope,
                        zoom = bench.scopeZoom,
                        onZoom = bench::zoomScope,
                        modifier = Modifier.zIndex(bench.z(0)),
                        onFront = { bench.raise(0) },
                        onMove = { bench.scope += it },
                        onMoveEnd = ::benchMoved
                    ) {
                        Lab3ScopePane(
                            controller = controller,
                            state = sim.scopeState,
                            tick = sim.renderTick,
                            onUserScaled = onUserScaled,
                            onSettings = { showScopeSheet = true }
                        )
                    }
                }
                run {
                    Lab3Instrument(
                        viewport = viewport,
                        cameraTick = cameraTick,
                        position = bench.generator,
                        zoom = bench.generatorZoom,
                        onZoom = bench::zoomGenerator,
                        modifier = Modifier.zIndex(bench.z(1)),
                        onFront = { bench.raise(1) },
                        onMove = { bench.generator += it },
                        onMoveEnd = ::benchMoved,
                        onHeightDp = { bench.generatorHeightDp = it }
                    ) {
                        Lab3Generator(vm)
                    }
                }
                Lab3Meter(viewport, cameraTick, controller, bench, sim.renderTick, ::benchMoved)
                Box(Modifier.fillMaxSize().zIndex(1f)) {
                Lab3Cables(circuit, viewport, cameraTick, probes, editor.tipDrag, bench, sim.scopeState.visible)
                Lab3MeterLeads(circuit, viewport, cameraTick, bench, editor.meterDrag)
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
                Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                    Lab3RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Exit lab") {
                        controller.pause()
                        onExit()
                    }
                }
                Row(
                    Modifier.align(Alignment.TopEnd).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!sim.scopeState.visible) {
                        FilledTonalButton(onClick = { controller.mutateScope { setScopeVisible(true) } }) {
                            Text("Scope")
                        }
                    }
                    if (canUndo) {
                        Lab3RoundButton(Icons.AutoMirrored.Filled.Undo, "Undo") { editor.undo() }
                    }
                    Lab3RoundButton(Icons.Default.MoreVert, "Menu") { showMenu = true }
                }
                sim.snapshot.error?.let { Lab3ErrorCard(it, Modifier.align(Alignment.TopCenter)) }
                dockTab?.let { tab ->
                    Lab3DockSheet(
                        tab = tab,
                        onInstrument = { dockTab = null; onOpenInstrumentDoc(it) },
                        onExample = ::loadExperiment,
                        onGuide = { dockTab = null; onOpenExampleDoc(it) },
                        onComponent = { dockTab = null; onOpenPartDoc(it) },
                        onSaved = { file ->
                            LabStore.load(context, file.fileName)?.let {
                                editor.cancel()
                                vm.loadCircuit(it, file.fileName, null)
                                dockTab = null
                            }
                        }
                    )
                }
                }
            }
            // Tapping the open section again returns to the board.
            Lab3Dock(dockTab) { dockTab = if (dockTab == it) null else it }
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
