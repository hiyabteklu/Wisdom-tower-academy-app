package com.wisdomtower.academy.ui.lab3

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabDocRequest
import com.wisdomtower.academy.ui.lab.LabDocScreen
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2ValueKnobDialog

private const val VIRTUAL_FGEN_ID = "__lab3_fgen__"

/** Open manual or guide overlay inside the workspace. */
private data class Lab3Doc(val kind: String, val key: String)

/**
 * Builds the circuit copy passed to the simulator:
 * - If the circuit already has a signal source and generator tips are attached to it, returns [base] unchanged.
 * - If the user pulled either generator tip off that built-in source, zeroes its output in the simulation copy.
 * - If no built-in source is driven and BOTH generator tips are attached with power ON, injects a virtual source.
 */
private fun buildSimCircuit(base: LabCircuit, bench: Lab3BenchLayout): LabCircuit {
    val src = lab3Source(base)
    val sig = bench.genSigPin
    val gnd = bench.genGndPin
    val onBuiltin = src != null && sig?.partId == src.id && gnd?.partId == src.id
    if (onBuiltin) return base

    val parts = if (src != null) {
        val ampKey = if (src.type == "pulse_source") "vHigh" else "amp"
        base.parts.map { p ->
            if (p.id == src.id) p.copy(params = p.params + (ampKey to 0.0)) else p
        }
    } else base.parts

    val sigOk = sig != null && parts.any { it.id == sig.partId }
    val gndOk = gnd != null && parts.any { it.id == gnd.partId }
    if (!bench.genPowerOn || !sigOk || !gndOk || sig == null || gnd == null || sig == gnd) {
        return if (src != null) base.copy(parts = parts) else base
    }

    val vPart = LabPart(
        id = VIRTUAL_FGEN_ID,
        type = bench.genWave.partType,
        x = -200,
        y = -200,
        params = mapOf(
            "amp" to bench.genAmp,
            "f" to bench.genFreq,
            "offset" to bench.genOffset,
            "duty" to bench.genDuty
        )
    )
    val wSig = Wire(id = "__lab3_fgen_sig__", from = PinRef(VIRTUAL_FGEN_ID, 0), to = sig)
    val wGnd = Wire(id = "__lab3_fgen_gnd__", from = PinRef(VIRTUAL_FGEN_ID, 1), to = gnd)
    return base.copy(parts = parts + vPart, wires = base.wires + wSig + wGnd)
}

/** Lab3 workspace. Each instrument and its probes share one z-layer. */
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
    var replaceMode by remember { mutableStateOf(false) }
    var dockTab by remember { mutableStateOf<Int?>(null) }
    var activeDoc by remember { mutableStateOf<Lab3Doc?>(null) }
    val listStates = remember { List(4) { LazyListState() } }
    fun switchTab(next: Int?) {
        dockTab = next
        activeDoc = null
    }
    fun openDoc(kind: String, key: String) {
        activeDoc = Lab3Doc(kind, key)
    }
    fun autosaveAndExit() {
        if (vm.unsaved.value) {
            val savedName = LabStore.save(context, vm.circuit.value, vm.currentFileName.value)
            vm.markSaved(savedName, vm.circuit.value.name)
        }
        controller.pause()
        onExit()
    }
    var showMenu by remember { mutableStateOf(false) }
    var showScopeSheet by remember { mutableStateOf(false) }
    var knobPartId by remember { mutableStateOf<String?>(null) }
    var synced by remember { mutableStateOf(circuit) }
    var syncedGenRev by remember { mutableIntStateOf(bench.genRevision) }
    val onUserScaled = rememberLab3AutoScale(controller, circuit.name, sim.scopeState, sim.renderTick)

    val routes: Map<String, List<Offset>> = remember(circuit.parts, circuit.wires) {
        WireRouter.routeAll(circuit, useAStar = true).first.entries.associate { entry ->
            entry.key to entry.value.map { Offset(it.x.toFloat(), it.y.toFloat()) }
        }
    }
    val hitAt: (Offset) -> Lab3Hit = { at -> lab3HitTest(circuit, viewport, routes, at, density) }

    val probes = sim.scopeState.channels.mapNotNull { ch ->
        val id = ch.partId
        if (ch.isConnected && id != null) ch.index to PinRef(id, ch.pin) else null
    }
    val groundProbes = sim.scopeState.channels.map { ch ->
        val refId = ch.refPartId
        ch.index to (if (refId != null) PinRef(refId, ch.refPin) else null)
    }

    // Auto-attach generator tips to an existing source once per circuit (never creating a duplicate).
    fun autoAttachGenIfNeeded(target: LabCircuit) {
        if (bench.genAutoAttachedFor == target.name) return
        bench.genAutoAttachedFor = target.name
        val src = lab3Source(target)
        if (src != null) {
            val ampKey = if (src.type == "pulse_source") "vHigh" else "amp"
            bench.genSigPin = PinRef(src.id, 0)
            bench.genGndPin = PinRef(src.id, 1)
            bench.genPowerOn = src.param(ampKey, 5.0) > 0.0
        } else {
            bench.genSigPin = null
            bench.genGndPin = null
        }
    }

    // All three instruments stay on the bench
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
        autoAttachGenIfNeeded(vm.circuit.value)
        lab3Load(controller, buildSimCircuit(vm.circuit.value, bench))
        fit()
    }
    LaunchedEffect(sim.scopeState.visible) { fit() }
    LaunchedEffect(circuit, bench.genRevision, bench.genSigPin, bench.genGndPin, bench.genPowerOn) {
        val newCircuit = circuit.name != synced.name
        if (circuit != synced || bench.genRevision != syncedGenRev) {
            val types = setOf("ac_source", "square_source", "triangle_source", "sawtooth_source", "pulse_source")
            val added = circuit.parts.lastOrNull { p -> p.type in types && synced.parts.none { it.id == p.id } }
            if (!newCircuit) {
                if (circuit.parts.none { it.id == bench.genSigPin?.partId }) bench.genSigPin = null
                if (circuit.parts.none { it.id == bench.genGndPin?.partId }) bench.genGndPin = null
                if (added != null) {
                    bench.genSigPin = PinRef(added.id, 0)
                    bench.genGndPin = PinRef(added.id, 1)
                    bench.genPowerOn = true
                }
            }
            synced = circuit
            syncedGenRev = bench.genRevision
            if (newCircuit) {
                editor.cancelAll()
                bench.reset()
                autoAttachGenIfNeeded(circuit)
                lab3Load(controller, buildSimCircuit(circuit, bench))
                fit()
            } else {
                controller.syncCircuit(buildSimCircuit(circuit, bench), carryState = true, resetScope = false)
                viewport.recomputeBoardBounds(circuit, benchBounds())
                cameraTick++
            }
        }
    }
    // Tapping a source while the generator leads are free plugs them into it.
    LaunchedEffect(partId) {
        val src = circuit.parts.firstOrNull { it.id == partId }
        val types = setOf("ac_source", "square_source", "triangle_source", "sawtooth_source", "pulse_source")
        if (src != null && src.type in types && bench.genSigPin == null && bench.genGndPin == null) {
            bench.genSigPin = PinRef(src.id, 0)
            bench.genGndPin = PinRef(src.id, 1)
            bench.genPowerOn = true
            bench.genRevision++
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
    BackHandler(enabled = true) {
        when {
            showMenu -> showMenu = false
            knobPartId != null -> knobPartId = null
            showLibrary -> { showLibrary = false; replaceMode = false }
            showScopeSheet -> showScopeSheet = false
            dockTab == null && editor.selectedPartIds.isNotEmpty() -> editor.clearMultiSelect()
            activeDoc != null -> activeDoc = null
            else -> autosaveAndExit()
        }
    }

    fun loadExperiment(exp: LabExperiment) {
        val next = exp.build()
        editor.cancelAll()
        vm.loadCircuit(next, null, exp)
        synced = next
        bench.reset()
        autoAttachGenIfNeeded(next)
        controller.loadCircuit(buildSimCircuit(next, bench), exp.defaultTimeDivSec, lab3Presets(exp))
        controller.mutateScope { setScopeVisible(true) }
        fit()
        showLibrary = false
        replaceMode = false
        switchTab(null)
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.fillMaxSize().clipToBounds().then(
                if (dockTab == null) Modifier.lab3Pinch(viewport, bench, sim.scopeState.visible, { cameraTick++ }, ::benchMoved)
                    .lab3TipGrab(circuit, viewport, bench, editor, sim.scopeState.visible, probes, groundProbes, hitAt)
                else Modifier
            )) {
                Lab3Board(
                    circuit = circuit,
                    viewport = viewport,
                    cameraTick = cameraTick,
                    marks = Lab3Marks(
                        partId = partId,
                        selectedPartIds = editor.selectedPartIds,
                        burnedParts = sim.snapshot.burnedParts,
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
                    onLongPress = editor::longPress,
                    onDragStart = editor::dragStart,
                    onCameraChange = { cameraTick++ },
                    onResized = ::fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Layer 0: Oscilloscope + its own leads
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
                    Lab3ScopeLeads(
                        circuit = circuit,
                        viewport = viewport,
                        cameraTick = cameraTick,
                        probes = probes,
                        groundProbes = groundProbes,
                        drag = editor.tipDrag,
                        bench = bench,
                        onFront = { bench.raise(0) },
                        onDragChange = { editor.tipDrag = it },
                        onDropSignal = { ch, pos -> editor.dropScopeSignal(ch, editor.resolvePinAt(pos, hitAt)) },
                        onDropGround = { ch, pos -> editor.dropScopeGround(ch, editor.resolvePinAt(pos, hitAt)) },
                        modifier = Modifier.zIndex(bench.z(0) + 0.01f)
                    )
                }

                // Layer 1: Function Generator + its own leads (always present)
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
                    Lab3Generator(vm, bench)
                }
                Lab3GenLeads(
                    circuit = circuit,
                    viewport = viewport,
                    cameraTick = cameraTick,
                    bench = bench,
                    drag = editor.genDrag,
                    onFront = { bench.raise(1) },
                    onDragChange = { editor.genDrag = it },
                    onDropTip = { isSig, pos -> editor.dropGenTip(isSig, editor.resolvePinAt(pos, hitAt)) },
                    modifier = Modifier.zIndex(bench.z(1) + 0.01f)
                )

                // Layer 2: Multimeter + its own leads
                Lab3Meter(viewport, cameraTick, controller, bench, sim.renderTick, ::benchMoved)
                Lab3MeterLeads(
                    circuit = circuit,
                    viewport = viewport,
                    cameraTick = cameraTick,
                    bench = bench,
                    drag = editor.meterDrag,
                    onFront = { bench.raise(2) },
                    onDragChange = { editor.meterDrag = it },
                    onDropTip = { red, pos -> editor.dropMeterTip(red, editor.resolvePinAt(pos, hitAt)) },
                    modifier = Modifier.zIndex(bench.z(2) + 0.01f)
                )

                // Top chrome & floating controls stay above all instruments and leads.
                Box(Modifier.fillMaxSize().zIndex(1f)) {
                    Lab3Actions(
                        vm = vm,
                        controller = controller,
                        editor = editor,
                        viewport = viewport,
                        cameraTick = cameraTick,
                        running = sim.running,
                        onValue = { knobPartId = it },
                        onOpenPartDoc = { openDoc("part", it) },
                        onReplace = {
                            editor.cancel()
                            replaceMode = true
                            showLibrary = true
                        },
                        onFit = ::fit,
                        onAdd = {
                            editor.cancel()
                            replaceMode = false
                            showLibrary = true
                        }
                    )
                    // Quick value gauge: appears the moment a single component with a value is selected.
                    val gaugePart = circuit.parts.firstOrNull {
                        it.id == partId && it.type != NodeBuilder.JUNCTION_TYPE
                    }
                    if (gaugePart != null && editor.selectedPartIds.isEmpty() &&
                        editor.wireStart == null && knobPartId == null
                    ) {
                        Lab3ValuePanel(
                            part = gaugePart,
                            onValueChange = { key, value -> vm.updateParam(gaugePart.id, key, value) },
                            onMore = { knobPartId = gaugePart.id }
                        )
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
                }
            }

            // Tabs, manuals and guides fill the space above the dock, so the dock stays in reach.
            val request = activeDoc?.let { doc ->
                when (doc.kind) {
                    "part" -> LabManualCatalog.component(doc.key)?.let { LabDocRequest.Part(it) }
                    "instrument" -> LabManualCatalog.instrument(doc.key)?.let { LabDocRequest.Instrument(it) }
                    "example" -> LabExperiments.byId(doc.key)?.let { LabDocRequest.Example(it) }
                    else -> null
                }
            }
            if (request != null) {
                LabDocScreen(
                    request = request,
                    iecSymbols = circuit.settings.iecSymbols,
                    onTryExample = { id -> LabExperiments.byId(id)?.let(::loadExperiment) },
                    onBack = { activeDoc = null },
                    embedded = true
                )
            } else dockTab?.let { tab ->
                Lab3DockSheet(
                    tab = tab,
                    iecSymbols = circuit.settings.iecSymbols,
                    listState = listStates[tab],
                    onInstrument = { openDoc("instrument", it) },
                    onExample = ::loadExperiment,
                    onGuide = { openDoc("example", it.id) },
                    onComponent = { openDoc("part", it) },
                    onImportComponents = { types ->
                        val (cx, cy) = viewport.centerGridCell()
                        vm.addPartsBatch(types, cx, cy, viewport::findNearestFreeSpot)
                        switchTab(null)
                    },
                    onSaved = { file ->
                        LabStore.load(context, file.fileName)?.let {
                            editor.cancelAll()
                            vm.loadCircuit(it, file.fileName, null)
                            switchTab(null)
                        }
                    }
                )
            }
            }
            Lab3Dock(dockTab) { switchTab(it) }
        }
        if (showScopeSheet && sim.scopeState.visible) {
            Lab3ScopeSheet(controller, sim.scopeState, onUserScaled) { showScopeSheet = false }
        }
        if (showLibrary) {
            Lab3Library(
                vm = vm,
                viewport = viewport,
                replaceMode = replaceMode,
                onLoadExperiment = ::loadExperiment,
                onOpenPartDoc = { openDoc("part", it) },
                onOpenInstrumentDoc = { openDoc("instrument", it) },
                onOpenExampleDoc = { openDoc("example", it.id) },
                onClose = {
                    showLibrary = false
                    replaceMode = false
                }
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
