package com.wisdomtower.academy.ui.lab

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabUndoStack
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.board3d.BoardCamera
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.route.CircuitTidy
import com.wisdomtower.academy.data.lab.route.RoutedWire
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.scope.ScopeConstants
import com.wisdomtower.academy.data.lab.scope.ScopeFrame
import com.wisdomtower.academy.data.lab.scope.ScopeProbeRef
import com.wisdomtower.academy.data.lab.scope.ScopeRingBuffer
import com.wisdomtower.academy.data.lab.scope.ScopeSettings
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.LabError
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.sim.Simulator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class LabTool { SELECT, WIRE }

data class LabUiState(
    val circuit: LabCircuit = LabCircuit(),
    val snapshot: LabSnapshot = LabSnapshot(),
    val routedWires: Map<String, RoutedWire> = emptyMap(),
    val scopeSettings: ScopeSettings = ScopeSettings(),
    val scopeFrame: ScopeFrame = ScopeFrame(),
    val scopeOpen: Boolean = false,
    val showMiniScope: Boolean = true,
    val selectedPartIds: Set<String> = emptySet(),
    val selectedWireId: String? = null,
    val highlightedNet: Int? = null,
    val netReadout: String? = null,
    val errorPartId: String? = null,
    val errorMessage: String? = null,
    val tool: LabTool = LabTool.SELECT,
    val pendingWirePin: PinRef? = null,
    val assignProbeChannel: Int? = null, // 1 or 2 when waiting for tap on pin/wire
    val camera: BoardCamera = BoardCamera.ISO_3D,
    val viewLocked: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val savedFileName: String? = null,
    val savedFiles: List<SavedLabFile> = emptyList(),
    val statusToast: String? = null,
    val coachStep: Int = 0 // 0=hidden, 1..3=active first-open coach mark
)

private sealed interface LabCommand {
    data class LoadCircuit(val circuit: LabCircuit, val fileName: String?) : LabCommand
    data class AddPart(val type: String, val x: Int, val y: Int) : LabCommand
    data class MovePart(val partId: String, val x: Int, val y: Int, val pushUndo: Boolean) : LabCommand
    data class MoveGroup(val partIds: Set<String>, val dx: Int, val dy: Int, val pushUndo: Boolean) : LabCommand
    data class RotatePart(val partId: String) : LabCommand
    data class FlipPart(val partId: String) : LabCommand
    data class DuplicatePart(val partId: String) : LabCommand
    data class DeletePart(val partId: String) : LabCommand
    data class DeleteGroup(val partIds: Set<String>) : LabCommand
    data class AlignGroup(val partIds: Set<String>, val horizontal: Boolean) : LabCommand
    data class UpdateParam(val partId: String, val key: String, val value: Double) : LabCommand
    data class UpdateLabel(val partId: String, val label: String) : LabCommand
    data class ToggleSwitch(val partId: String) : LabCommand
    data class AddWire(val from: PinRef, val to: PinRef) : LabCommand
    data class DeleteWire(val wireId: String) : LabCommand
    data class SetWireColor(val wireId: String, val color: String) : LabCommand
    data class UpdateSettings(val settings: LabSettings) : LabCommand
    data object Tidy : LabCommand
    data object Undo : LabCommand
    data object Redo : LabCommand
    data object ToggleRun : LabCommand
    data object SetPaused : LabCommand
    data object ResetSim : LabCommand
    data class SelectPart(val partId: String?, val additive: Boolean = false) : LabCommand
    data class SelectParts(val partIds: Set<String>) : LabCommand
    data class SelectWire(val wireId: String?) : LabCommand
    data class UpdateScope(val transform: (ScopeSettings) -> ScopeSettings) : LabCommand
    data object ScopeAutoScale : LabCommand
    data object ScopeForceTrigger : LabCommand
    data object ScopeSingle : LabCommand
    data object ScopeToggleRun : LabCommand
    data object ScopeStoreRef : LabCommand
    data class AssignProbe(val channel: Int, val ref: ScopeProbeRef) : LabCommand
    data class HighlightNetFromPin(val ref: PinRef) : LabCommand
}

/**
 * Single-owner simulation & state coordinator for Virtual Lab V2.
 * All mutations and reads of [Simulator] and [ScopeRingBuffer] happen EXCLUSIVELY inside
 * the owner coroutine reading [commands], eliminating every race condition.
 */
class LabViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("virtual_lab_v2", Context.MODE_PRIVATE)
    private val _ui = MutableStateFlow(LabUiState())
    val ui: StateFlow<LabUiState> = _ui.asStateFlow()

    private val commands = Channel<LabCommand>(Channel.UNLIMITED)
    private val undoStack = LabUndoStack()

    // Owned EXCLUSIVELY by the single simulation coroutine below.
    private var simCircuit: LabCircuit = LabExperiments.all[4].build() // RC High-Pass default for live scope demo
    private var simulator: Simulator = Simulator(simCircuit)
    private var routedWires: Map<String, RoutedWire> = WireRouter.routeAll(simCircuit)
    private val scopeRing = ScopeRingBuffer(ScopeConstants.DEFAULT_BUFFER_SIZE)
    private var scopeSettings: ScopeSettings = defaultScopeFor(simCircuit)
    private var simRunning: Boolean = true
    private var slowMoFlag: Boolean = false
    private var singleShotArmed: Boolean = false
    private var lastFrameColumns: Int = 360
    private var lastSavedFileName: String? = null
    private var lastSnapshotEmitMs: Long = 0L

    init {
        val coachDone = prefs.getBoolean("coach_done_v2", false)
        _ui.value = _ui.value.copy(
            circuit = simCircuit,
            routedWires = routedWires,
            scopeSettings = scopeSettings,
            savedFiles = LabStore.list(application),
            coachStep = if (coachDone) 0 else 1
        )
        syncDynamicDt()
        startOwnerLoop()
    }

    private fun defaultScopeFor(circuit: LabCircuit): ScopeSettings {
        val src = circuit.parts.firstOrNull {
            it.type == "ac_source" || it.type == "square_source" || it.type == "dc_source" || it.type == "triangle_source"
        }
        val probeNode = circuit.parts.firstOrNull { it.type == "probe" }
        val ch1Probe = src?.let { ScopeProbeRef(it.id, 0) }
        val ch2Probe = probeNode?.let { ScopeProbeRef(it.id, 0) }
        val freq = src?.param("f", 1000.0) ?: 1000.0
        val tDiv = ScopeConstants.nearestTimeDiv((3.0 / freq.coerceAtLeast(1.0)) / ScopeConstants.GRID_COLS)
        return ScopeSettings(
            ch1 = ScopeSettings().ch1.copy(probe = ch1Probe, voltsPerDiv = 2.0, offsetDiv = 1.0f),
            ch2 = ScopeSettings().ch2.copy(probe = ch2Probe, voltsPerDiv = 2.0, offsetDiv = -1.0f, enabled = ch2Probe != null),
            timePerDivSec = tDiv
        )
    }

    private fun startOwnerLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            val frameBudgetNanos = 20_000_000L // 20 ms solver budget per ~33 ms frame
            while (isActive) {
                // 1. Drain all queued UI commands before stepping
                while (true) {
                    val cmd = commands.tryReceive().getOrNull() ?: break
                    handleCommand(cmd)
                }

                // 2. Step simulation under strict wall-clock budget, sampling EVERY step
                if (simRunning && simulator.lastError == null) {
                    val dt = simulator.currentTimeStep()
                    val t0 = System.nanoTime()
                    val speedFactor = simCircuit.settings.simSpeed.coerceIn(0.1, 10.0)
                    // Target enough steps per 33 ms frame for comfortable real-time / slow-mo progress
                    val targetSteps = ((0.033 * speedFactor) / dt).toInt().coerceIn(8, 25000)
                    var stepsDone = 0
                    val p1 = scopeSettings.ch1.probe
                    val p2 = scopeSettings.ch2.probe
                    val chunk = 16
                    var ok = true
                    while (stepsDone < targetSteps && ok) {
                        val batch = minOf(chunk, targetSteps - stepsDone)
                        ok = simulator.stepWithCallback(batch) { sim ->
                            val v1 = if (p1 != null) {
                                val vp = sim.pinVoltage(p1.partId, p1.pin)
                                val vn = if (p1.refPartId != null) sim.pinVoltage(p1.refPartId, p1.refPin) else 0.0
                                vp - vn
                            } else 0.0
                            val v2 = if (p2 != null) {
                                val vp = sim.pinVoltage(p2.partId, p2.pin)
                                val vn = if (p2.refPartId != null) sim.pinVoltage(p2.refPartId, p2.refPin) else 0.0
                                vp - vn
                            } else 0.0
                            scopeRing.push(v1, v2, dt)
                        }
                        stepsDone += batch
                        if (System.nanoTime() - t0 >= frameBudgetNanos) break
                    }
                    slowMoFlag = stepsDone < targetSteps && dt < 2e-4
                }

                // 3. Emit UI snapshot + scope frame (~30 fps)
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastSnapshotEmitMs >= 30L) {
                    lastSnapshotEmitMs = nowMs
                    emitState()
                }
                delay(16L)
            }
        }
    }

    private fun handleCommand(cmd: LabCommand) {
        when (cmd) {
            is LabCommand.LoadCircuit -> {
                undoStack.clear()
                simCircuit = cmd.circuit
                lastSavedFileName = cmd.fileName
                simulator = Simulator(simCircuit)
                routedWires = WireRouter.routeAll(simCircuit)
                scopeSettings = defaultScopeFor(simCircuit)
                scopeRing.clear(ScopeRingBuffer.computeDt(scopeSettings.timePerDivSec, simulator.shortestSourcePeriodSec()))
                syncDynamicDt()
                simRunning = true
                _ui.value = _ui.value.copy(
                    selectedPartIds = emptySet(),
                    selectedWireId = null,
                    highlightedNet = null,
                    netReadout = null,
                    pendingWirePin = null,
                    assignProbeChannel = null,
                    savedFileName = lastSavedFileName
                )
                emitState(forceFull = true)
            }

            is LabCommand.AddPart -> {
                undoStack.push(simCircuit)
                val (next, part) = LabEditorOps.addPart(simCircuit, cmd.type, cmd.x, cmd.y)
                applyTopologyChange(next, movedIds = setOf(part.id), preserveState = true)
                _ui.value = _ui.value.copy(selectedPartIds = setOf(part.id), selectedWireId = null)
                emitState(forceFull = true)
            }

            is LabCommand.MovePart -> {
                if (cmd.pushUndo) undoStack.push(simCircuit)
                val next = LabEditorOps.movePart(simCircuit, cmd.partId, cmd.x, cmd.y)
                // ZERO simulator rebuild on pure move!
                simCircuit = next
                routedWires = WireRouter.routeIncremental(simCircuit, routedWires, setOf(cmd.partId))
                emitState(forceFull = true)
            }

            is LabCommand.MoveGroup -> {
                if (cmd.pushUndo) undoStack.push(simCircuit)
                val next = LabEditorOps.moveParts(simCircuit, cmd.partIds, cmd.dx, cmd.dy)
                simCircuit = next
                routedWires = WireRouter.routeIncremental(simCircuit, routedWires, cmd.partIds)
                emitState(forceFull = true)
            }

            is LabCommand.RotatePart -> {
                undoStack.push(simCircuit)
                simCircuit = LabEditorOps.rotatePart(simCircuit, cmd.partId, 90)
                routedWires = WireRouter.routeIncremental(simCircuit, routedWires, setOf(cmd.partId))
                emitState(forceFull = true)
            }

            is LabCommand.FlipPart -> {
                undoStack.push(simCircuit)
                simCircuit = LabEditorOps.flipPart(simCircuit, cmd.partId)
                routedWires = WireRouter.routeIncremental(simCircuit, routedWires, setOf(cmd.partId))
                emitState(forceFull = true)
            }

            is LabCommand.DuplicatePart -> {
                undoStack.push(simCircuit)
                val (next, copy) = LabEditorOps.duplicatePart(simCircuit, cmd.partId, 2, 2)
                if (copy != null) {
                    applyTopologyChange(next, movedIds = setOf(copy.id), preserveState = true)
                    _ui.value = _ui.value.copy(selectedPartIds = setOf(copy.id), selectedWireId = null)
                }
                emitState(forceFull = true)
            }

            is LabCommand.DeletePart -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.deletePart(simCircuit, cmd.partId)
                applyTopologyChange(next, movedIds = emptySet(), preserveState = true, fullRoute = true)
                _ui.value = _ui.value.copy(selectedPartIds = emptySet(), highlightedNet = null, netReadout = null)
                emitState(forceFull = true)
            }

            is LabCommand.DeleteGroup -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.deleteParts(simCircuit, cmd.partIds)
                applyTopologyChange(next, movedIds = emptySet(), preserveState = true, fullRoute = true)
                _ui.value = _ui.value.copy(selectedPartIds = emptySet(), highlightedNet = null, netReadout = null)
                emitState(forceFull = true)
            }

            is LabCommand.AlignGroup -> {
                undoStack.push(simCircuit)
                simCircuit = LabEditorOps.alignParts(simCircuit, cmd.partIds, cmd.horizontal)
                routedWires = WireRouter.routeIncremental(simCircuit, routedWires, cmd.partIds)
                emitState(forceFull = true)
            }

            is LabCommand.UpdateParam -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.updateParam(simCircuit, cmd.partId, cmd.key, cmd.value)
                // Carry reactive & time state across value edits!
                val prev = simulator
                simCircuit = next
                simulator = Simulator(simCircuit).also { it.carryStateFrom(prev) }
                syncDynamicDt()
                emitState(forceFull = true)
            }

            is LabCommand.UpdateLabel -> {
                undoStack.push(simCircuit)
                // ZERO simulator rebuild on rename!
                simCircuit = LabEditorOps.updateLabel(simCircuit, cmd.partId, cmd.label)
                emitState(forceFull = true)
            }

            is LabCommand.ToggleSwitch -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.togglePart(simCircuit, cmd.partId)
                val prev = simulator
                simCircuit = next
                simulator = Simulator(simCircuit).also { it.carryStateFrom(prev) }
                syncDynamicDt()
                emitState(forceFull = true)
            }

            is LabCommand.AddWire -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.addWire(simCircuit, cmd.from, cmd.to)
                applyTopologyChange(next, movedIds = emptySet(), preserveState = true, fullRoute = true)
                _ui.value = _ui.value.copy(pendingWirePin = null)
                emitState(forceFull = true)
            }

            is LabCommand.DeleteWire -> {
                undoStack.push(simCircuit)
                val next = LabEditorOps.deleteWire(simCircuit, cmd.wireId)
                applyTopologyChange(next, movedIds = emptySet(), preserveState = true, fullRoute = true)
                _ui.value = _ui.value.copy(selectedWireId = null, highlightedNet = null, netReadout = null)
                emitState(forceFull = true)
            }

            is LabCommand.SetWireColor -> {
                undoStack.push(simCircuit)
                simCircuit = LabEditorOps.updateWireColor(simCircuit, cmd.wireId, cmd.color)
                emitState(forceFull = true)
            }

            is LabCommand.UpdateSettings -> {
                undoStack.push(simCircuit)
                val prev = simulator
                val integChanged = cmd.settings.integration != simCircuit.settings.integration
                simCircuit = LabEditorOps.updateSettings(simCircuit, cmd.settings)
                if (integChanged) {
                    simulator = Simulator(simCircuit).also { it.carryStateFrom(prev) }
                }
                syncDynamicDt()
                emitState(forceFull = true)
            }

            LabCommand.Tidy -> {
                undoStack.push(simCircuit)
                simCircuit = CircuitTidy.tidy(simCircuit)
                routedWires = WireRouter.routeAll(simCircuit)
                emitState(forceFull = true)
            }

            LabCommand.Undo -> {
                undoStack.undo(simCircuit)?.let { prevCircuit ->
                    val prevSim = simulator
                    simCircuit = prevCircuit
                    simulator = Simulator(simCircuit).also { it.carryStateFrom(prevSim) }
                    routedWires = WireRouter.routeAll(simCircuit)
                    syncDynamicDt()
                    emitState(forceFull = true)
                }
            }

            LabCommand.Redo -> {
                undoStack.redo(simCircuit)?.let { nextCircuit ->
                    val prevSim = simulator
                    simCircuit = nextCircuit
                    simulator = Simulator(simCircuit).also { it.carryStateFrom(prevSim) }
                    routedWires = WireRouter.routeAll(simCircuit)
                    syncDynamicDt()
                    emitState(forceFull = true)
                }
            }

            LabCommand.ToggleRun -> {
                simRunning = !simRunning
                emitState(forceFull = true)
            }

            LabCommand.SetPaused -> {
                simRunning = false
                emitState(forceFull = true)
            }

            LabCommand.ResetSim -> {
                simulator.reset()
                scopeRing.clear(simulator.currentTimeStep())
                simRunning = true
                emitState(forceFull = true)
            }

            is LabCommand.SelectPart -> {
                val id = cmd.partId
                val nextIds = when {
                    id == null -> emptySet()
                    cmd.additive -> if (id in _ui.value.selectedPartIds) _ui.value.selectedPartIds - id else _ui.value.selectedPartIds + id
                    else -> setOf(id)
                }
                val net = if (id != null && nextIds.size == 1) simulator.netOfPin(id, 0).takeIf { it >= 0 } else null
                val readout = if (id != null && nextIds.size == 1) buildPartReadout(id) else null
                _ui.value = _ui.value.copy(
                    selectedPartIds = nextIds,
                    selectedWireId = null,
                    highlightedNet = net,
                    netReadout = readout
                )
            }

            is LabCommand.SelectParts -> {
                _ui.value = _ui.value.copy(
                    selectedPartIds = cmd.partIds,
                    selectedWireId = null,
                    highlightedNet = null,
                    netReadout = null
                )
            }

            is LabCommand.SelectWire -> {
                val net = cmd.wireId?.let { simulator.wireNet(it) }?.takeIf { it >= 0 }
                val readout = net?.let { "Net $it  V = ${formatEngineering(simulator.nodeVoltage(it), "V")}" }
                _ui.value = _ui.value.copy(
                    selectedPartIds = emptySet(),
                    selectedWireId = cmd.wireId,
                    highlightedNet = net,
                    netReadout = readout
                )
            }

            is LabCommand.UpdateScope -> {
                val prevTDiv = scopeSettings.timePerDivSec
                scopeSettings = cmd.transform(scopeSettings)
                if (abs(scopeSettings.timePerDivSec - prevTDiv) > prevTDiv * 0.01) {
                    syncDynamicDt()
                }
                emitState(forceFull = true)
            }

            LabCommand.ScopeAutoScale -> {
                val frame = scopeRing.buildFrame(scopeSettings, lastFrameColumns, slowMoFlag, simulator.shortestSourcePeriodSec())
                val (tDiv, vDiv1, trigLevel) = ScopeRingBuffer.autoScale(frame.ch1Meas, frame.ch2Meas, scopeSettings.timePerDivSec)
                val vDiv2 = if (frame.ch2Meas.vpp.isFinite() && frame.ch2Meas.vpp > 1e-4) {
                    ScopeConstants.nearestVoltDiv(frame.ch2Meas.vpp / 5.0)
                } else vDiv1
                scopeSettings = scopeSettings.copy(
                    timePerDivSec = tDiv,
                    horizOffsetDiv = 0f,
                    ch1 = scopeSettings.ch1.copy(voltsPerDiv = vDiv1),
                    ch2 = scopeSettings.ch2.copy(voltsPerDiv = vDiv2),
                    trigger = scopeSettings.trigger.copy(levelVolts = trigLevel)
                )
                syncDynamicDt()
                emitState(forceFull = true)
            }

            LabCommand.ScopeForceTrigger -> {
                emitState(forceFull = true)
            }

            LabCommand.ScopeSingle -> {
                singleShotArmed = true
                scopeSettings = scopeSettings.copy(
                    running = true,
                    trigger = scopeSettings.trigger.copy(mode = TriggerMode.SINGLE)
                )
                simRunning = true
                emitState(forceFull = true)
            }

            LabCommand.ScopeToggleRun -> {
                val nextRun = !scopeSettings.running
                scopeSettings = scopeSettings.copy(running = nextRun)
                simRunning = nextRun
                emitState(forceFull = true)
            }

            LabCommand.ScopeStoreRef -> {
                val frame = scopeRing.buildFrame(scopeSettings, lastFrameColumns, slowMoFlag, simulator.shortestSourcePeriodSec())
                val mid = FloatArray(frame.ch1Min.size) { i -> (frame.ch1Min[i] + frame.ch1Max[i]) * 0.5f }
                scopeRing.storeRef(mid)
                scopeSettings = scopeSettings.copy(refVisible = true)
                emitState(forceFull = true)
            }

            is LabCommand.AssignProbe -> {
                scopeSettings = if (cmd.channel == 2) {
                    scopeSettings.copy(ch2 = scopeSettings.ch2.copy(probe = cmd.ref, enabled = true))
                } else {
                    scopeSettings.copy(ch1 = scopeSettings.ch1.copy(probe = cmd.ref, enabled = true))
                }
                _ui.value = _ui.value.copy(assignProbeChannel = null, statusToast = "CH${cmd.channel} clipped to ${cmd.ref.partId}")
                emitState(forceFull = true)
            }

            is LabCommand.HighlightNetFromPin -> {
                val net = simulator.netOfPin(cmd.ref.partId, cmd.ref.pin).takeIf { it >= 0 }
                _ui.value = _ui.value.copy(highlightedNet = net, netReadout = buildPartReadout(cmd.ref.partId))
            }
        }
    }

    private fun applyTopologyChange(
        next: LabCircuit,
        movedIds: Set<String>,
        preserveState: Boolean,
        fullRoute: Boolean = false
    ) {
        val prev = simulator
        simCircuit = next
        simulator = Simulator(simCircuit).also { if (preserveState) it.carryStateFrom(prev) }
        routedWires = if (fullRoute) WireRouter.routeAll(simCircuit)
        else WireRouter.routeIncremental(simCircuit, routedWires, movedIds)
        syncDynamicDt()
    }

    private fun syncDynamicDt() {
        val shortest = simulator.shortestSourcePeriodSec()
        val ideal = ScopeRingBuffer.computeDt(scopeSettings.timePerDivSec, shortest)
        simulator.setTimeStep(ideal)
    }

    private fun buildPartReadout(partId: String): String {
        val part = simCircuit.parts.firstOrNull { it.id == partId } ?: return ""
        val def = PartCatalog.get(part.type)
        val v0 = simulator.pinVoltage(partId, 0)
        val v1 = if ((def?.pins?.size ?: 0) >= 2) simulator.pinVoltage(partId, 1) else 0.0
        val dv = v0 - v1
        val cur = simulator.partCurrent(partId)
        val pwr = abs(dv * cur)
        return "${part.label.ifBlank { part.id }}  V ${formatEngineering(dv, "V")}  I ${formatEngineering(cur, "A")}  P ${formatEngineering(pwr, "W")}"
    }

    private fun emitState(forceFull: Boolean = false) {
        val snap = simulator.snapshot(simRunning)
        val frame = if (scopeSettings.running || forceFull) {
            scopeRing.buildFrame(scopeSettings, lastFrameColumns, slowMoFlag, simulator.shortestSourcePeriodSec())
        } else _ui.value.scopeFrame

        // Handle SINGLE shot auto-stop once trigger fires
        if (singleShotArmed && frame.triggered) {
            singleShotArmed = false
            scopeSettings = scopeSettings.copy(running = false)
            simRunning = false
        }

        val errInfo = describeError(snap.error)
        val activeSel = _ui.value.selectedPartIds
        val updatedReadout = if (activeSel.size == 1) buildPartReadout(activeSel.first()) else _ui.value.netReadout

        _ui.value = _ui.value.copy(
            circuit = simCircuit,
            snapshot = snap,
            routedWires = routedWires,
            scopeSettings = scopeSettings,
            scopeFrame = frame,
            errorPartId = errInfo.first,
            errorMessage = errInfo.second,
            netReadout = updatedReadout,
            canUndo = undoStack.canUndo,
            canRedo = undoStack.canRedo
        )
    }

    private fun describeError(err: LabError?): Pair<String?, String?> = when (err) {
        null -> null to null
        LabError.NoParts -> null to "Add components to start building your circuit."
        LabError.MissingGround -> simCircuit.parts.firstOrNull { it.type.contains("source") }?.id to
            "Missing Ground: add a Ground part and connect it to the negative rail."
        LabError.ShortCircuitedSource -> {
            val bad = simCircuit.parts.firstOrNull {
                it.type.contains("source") && simulator.netOfPin(it.id, 0) == simulator.netOfPin(it.id, 1)
            }?.id
            bad to "Short circuit on ${bad ?: "voltage source"}: add a resistor or load between its pins."
        }
        LabError.Unsolvable -> null to "Circuit could not settle. Check for floating loops or remove a short."
    }

    // ---- Public UI API ----
    fun loadCircuit(circuit: LabCircuit, fileName: String? = null) { commands.trySend(LabCommand.LoadCircuit(circuit, fileName)) }
    fun addPart(type: String, x: Int = 0, y: Int = 0) { commands.trySend(LabCommand.AddPart(type, x, y)) }
    fun movePart(partId: String, x: Int, y: Int, pushUndo: Boolean) { commands.trySend(LabCommand.MovePart(partId, x, y, pushUndo)) }
    fun moveGroup(partIds: Set<String>, dx: Int, dy: Int, pushUndo: Boolean) { commands.trySend(LabCommand.MoveGroup(partIds, dx, dy, pushUndo)) }
    fun rotatePart(partId: String) { commands.trySend(LabCommand.RotatePart(partId)) }
    fun flipPart(partId: String) { commands.trySend(LabCommand.FlipPart(partId)) }
    fun duplicatePart(partId: String) { commands.trySend(LabCommand.DuplicatePart(partId)) }
    fun deletePart(partId: String) { commands.trySend(LabCommand.DeletePart(partId)) }
    fun deleteGroup(partIds: Set<String>) { commands.trySend(LabCommand.DeleteGroup(partIds)) }
    fun alignGroup(partIds: Set<String>, horizontal: Boolean) { commands.trySend(LabCommand.AlignGroup(partIds, horizontal)) }
    fun updateParam(partId: String, key: String, value: Double) { commands.trySend(LabCommand.UpdateParam(partId, key, value)) }
    fun updateLabel(partId: String, label: String) { commands.trySend(LabCommand.UpdateLabel(partId, label)) }
    fun toggleSwitch(partId: String) { commands.trySend(LabCommand.ToggleSwitch(partId)) }
    fun addWire(from: PinRef, to: PinRef) { commands.trySend(LabCommand.AddWire(from, to)) }
    fun deleteWire(wireId: String) { commands.trySend(LabCommand.DeleteWire(wireId)) }
    fun setWireColor(wireId: String, color: String) { commands.trySend(LabCommand.SetWireColor(wireId, color)) }
    fun updateSettings(settings: LabSettings) { commands.trySend(LabCommand.UpdateSettings(settings)) }
    fun tidy() { commands.trySend(LabCommand.Tidy) }
    fun undo() { commands.trySend(LabCommand.Undo) }
    fun redo() { commands.trySend(LabCommand.Redo) }
    fun toggleRun() { commands.trySend(LabCommand.ToggleRun) }
    fun pause() { commands.trySend(LabCommand.SetPaused) }
    fun resetSim() { commands.trySend(LabCommand.ResetSim) }
    fun selectPart(partId: String?, additive: Boolean = false) { commands.trySend(LabCommand.SelectPart(partId, additive)) }
    fun selectParts(partIds: Set<String>) { commands.trySend(LabCommand.SelectParts(partIds)) }
    fun selectWire(wireId: String?) { commands.trySend(LabCommand.SelectWire(wireId)) }
    fun updateScope(transform: (ScopeSettings) -> ScopeSettings) { commands.trySend(LabCommand.UpdateScope(transform)) }
    fun scopeAutoScale() { commands.trySend(LabCommand.ScopeAutoScale) }
    fun scopeForceTrigger() { commands.trySend(LabCommand.ScopeForceTrigger) }
    fun scopeSingle() { commands.trySend(LabCommand.ScopeSingle) }
    fun scopeToggleRun() { commands.trySend(LabCommand.ScopeToggleRun) }
    fun scopeStoreRef() { commands.trySend(LabCommand.ScopeStoreRef) }
    fun assignProbe(channel: Int, ref: ScopeProbeRef) { commands.trySend(LabCommand.AssignProbe(channel, ref)) }

    fun setTool(tool: LabTool) { _ui.value = _ui.value.copy(tool = tool, pendingWirePin = null, assignProbeChannel = null) }
    fun setPendingWirePin(pin: PinRef?) { _ui.value = _ui.value.copy(pendingWirePin = pin) }
    fun startProbeAssign(channel: Int) { _ui.value = _ui.value.copy(assignProbeChannel = channel, tool = LabTool.SELECT, statusToast = "Tap any pin or wire to clip CH$channel") }
    fun setScopeOpen(open: Boolean) { _ui.value = _ui.value.copy(scopeOpen = open) }
    fun toggleMiniScope() { _ui.value = _ui.value.copy(showMiniScope = !_ui.value.showMiniScope) }
    fun setCamera(camera: BoardCamera) { _ui.value = _ui.value.copy(camera = camera.clamped()) }
    fun toggleViewLock() { _ui.value = _ui.value.copy(viewLocked = !_ui.value.viewLocked) }
    fun clearToast() { _ui.value = _ui.value.copy(statusToast = null) }
    fun toggleBreadboardMode() {
        val next = !_ui.value.circuit.settings.breadboardMode
        updateSettings(_ui.value.circuit.settings.copy(breadboardMode = next))
        if (!next) setCamera(BoardCamera.TOP)
    }

    fun advanceCoachMark() {
        val next = _ui.value.coachStep + 1
        if (next > 3) {
            prefs.edit().putBoolean("coach_done_v2", true).apply()
            _ui.value = _ui.value.copy(coachStep = 0)
        } else {
            _ui.value = _ui.value.copy(coachStep = next)
        }
    }

    fun saveCircuit(name: String? = null) {
        val ctx = getApplication<Application>()
        val target = if (!name.isNullOrBlank()) _ui.value.circuit.copy(name = name) else _ui.value.circuit
        val file = LabStore.save(ctx, target, lastSavedFileName)
        lastSavedFileName = file
        _ui.value = _ui.value.copy(
            circuit = target,
            savedFileName = file,
            savedFiles = LabStore.list(ctx),
            statusToast = "Saved ${target.name}"
        )
    }

    fun loadSavedFile(fileName: String) {
        val ctx = getApplication<Application>()
        val loaded = LabStore.load(ctx, fileName) ?: return
        loadCircuit(loaded, fileName)
    }

    fun deleteSavedFile(fileName: String) {
        val ctx = getApplication<Application>()
        LabStore.delete(ctx, fileName)
        _ui.value = _ui.value.copy(savedFiles = LabStore.list(ctx))
    }

    fun refreshSavedFiles() {
        val ctx = getApplication<Application>()
        _ui.value = _ui.value.copy(savedFiles = LabStore.list(ctx))
    }
}
