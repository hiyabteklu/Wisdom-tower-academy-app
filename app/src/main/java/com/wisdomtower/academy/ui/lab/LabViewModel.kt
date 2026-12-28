package com.wisdomtower.academy.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabNet
import com.wisdomtower.academy.data.lab.LabNets
import com.wisdomtower.academy.data.lab.LabUndoStack
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.sim.Simulator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Identifies one draggable end of a coaxial oscilloscope probe cable. */
data class ProbeHandle(
    val channel: Int,
    val isGroundClip: Boolean
)

enum class DmmMode(val label: String, val unit: String) {
    VOLT("V", "V"),
    AMP("A", "A"),
    OHM("\u03A9", "\u03A9")
}

enum class FuncGenWave(val label: String, val partType: String) {
    SINE("SIN", "ac_source"),
    SQUARE("SQR", "square_source"),
    TRIANGLE("TRI", "triangle_source"),
    SAWTOOTH("SAW", "sawtooth_source")
}

enum class CameraJumpTarget {
    CIRCUIT,
    SCOPE,
    FIT
}

data class CameraJumpEvent(
    val target: CameraJumpTarget,
    val token: Long
)

/** Standard real-world electronics insulated hookup wire colors (ARGB hex). */
val LAB_WIRE_COLORS: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "Red" to 0xFFD93B3B,
    "Black" to 0xFF23282E,
    "Yellow" to 0xFFE6B82E,
    "Green" to 0xFF2FA85A,
    "Blue" to 0xFF2E79D6,
    "Orange" to 0xFFE6782E,
    "Purple" to 0xFF8C52CC,
    "White" to 0xFFEAECEF,
    "Brown" to 0xFF8A5532,
    "Gray" to 0xFF8A949E
)

/**
 * Holds the active Virtual Lab circuit across rotation and drives [Simulator] off the main thread.
 * Uses [LabScopeEngine] for trigger-locked 4-channel oscilloscope waveforms directly on the board.
 * Enforces ECE package edit locking via [requireEdit] on every mutating operation.
 */
class LabViewModel : ViewModel() {
    private val undoStack = LabUndoStack(60)
    private var simJob: Job? = null
    private var simulator: Simulator? = null
    private var dragWasRunning = false
    private val simLock = Any()

    /** Authoritative 4-channel oscilloscope ring-buffer engine with trigger lock & peak detection. */
    val scopeEngine = LabScopeEngine(capacityPerChannel = 8192)

    private val _circuit = MutableStateFlow(LabExperiments.all[0].build())
    val circuit: StateFlow<LabCircuit> = _circuit.asStateFlow()

    private val _snapshot = MutableStateFlow(LabSnapshot())
    val snapshot: StateFlow<LabSnapshot> = _snapshot.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _selectedPartId = MutableStateFlow<String?>(null)
    val selectedPartId: StateFlow<String?> = _selectedPartId.asStateFlow()

    private val _selectedWireId = MutableStateFlow<String?>(null)
    val selectedWireId: StateFlow<String?> = _selectedWireId.asStateFlow()

    private val _selectedPin = MutableStateFlow<PinRef?>(null)
    val selectedPin: StateFlow<PinRef?> = _selectedPin.asStateFlow()

    private val _highlightedNet = MutableStateFlow<LabNet?>(null)
    val highlightedNet: StateFlow<LabNet?> = _highlightedNet.asStateFlow()

    private val _pendingWirePin = MutableStateFlow<PinRef?>(null)
    val pendingWirePin: StateFlow<PinRef?> = _pendingWirePin.asStateFlow()

    /** True while the user explicitly activated the Wire pill tool. */
    private val _wireMode = MutableStateFlow(false)
    val wireMode: StateFlow<Boolean> = _wireMode.asStateFlow()

    /** When non-null, tapping any pin attaches the chosen scope probe end (+tip or -clip) there. */
    private val _activeProbeHandle = MutableStateFlow<ProbeHandle?>(null)
    val activeProbeHandle: StateFlow<ProbeHandle?> = _activeProbeHandle.asStateFlow()

    /** Default wire color (null = auto soft white / navy). */
    private val _defaultWireColorHex = MutableStateFlow<Long?>(null)
    val defaultWireColorHex: StateFlow<Long?> = _defaultWireColorHex.asStateFlow()

    /** Tracks junction parts created in the active dot-wiring chain so "Back one point" removes 1 point cleanly. */
    private val wiringJunctions = ArrayList<String>()

    /** True after Run has been pressed on the current circuit; drives amber open-pin warnings. */
    private val _runAttempted = MutableStateFlow(false)
    val runAttempted: StateFlow<Boolean> = _runAttempted.asStateFlow()

    private val _openPinWarning = MutableStateFlow<String?>(null)
    val openPinWarning: StateFlow<String?> = _openPinWarning.asStateFlow()

    private val _undoNotice = MutableStateFlow<String?>(null)
    val undoNotice: StateFlow<String?> = _undoNotice.asStateFlow()

    private val _unsaved = MutableStateFlow(false)
    val unsaved: StateFlow<Boolean> = _unsaved.asStateFlow()

    private val _currentFileName = MutableStateFlow<String?>(null)
    val currentFileName: StateFlow<String?> = _currentFileName.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _scopeConfig = MutableStateFlow(ScopeConfig())
    val scopeConfig: StateFlow<ScopeConfig> = _scopeConfig.asStateFlow()

    /** Tick bumped when new scope samples arrive so the scope canvas redraws cheaply. */
    private val _scopeTick = MutableStateFlow(0L)
    val scopeTick: StateFlow<Long> = _scopeTick.asStateFlow()

    private val _dmmMode = MutableStateFlow(DmmMode.VOLT)
    val dmmMode: StateFlow<DmmMode> = _dmmMode.asStateFlow()

    private val _dmmPositivePin = MutableStateFlow<PinRef?>(null)
    val dmmPositivePin: StateFlow<PinRef?> = _dmmPositivePin.asStateFlow()

    private val _dmmNegativePin = MutableStateFlow<PinRef?>(null)
    val dmmNegativePin: StateFlow<PinRef?> = _dmmNegativePin.asStateFlow()

    private val _activeDmmProbe = MutableStateFlow<Boolean?>(null)
    val activeDmmProbe: StateFlow<Boolean?> = _activeDmmProbe.asStateFlow()

    private val _dmmVoltage = MutableStateFlow<Double?>(null)
    val dmmVoltage: StateFlow<Double?> = _dmmVoltage.asStateFlow()

    private val _funcGenEnabled = MutableStateFlow(true)
    val funcGenEnabled: StateFlow<Boolean> = _funcGenEnabled.asStateFlow()

    private val _cameraJump = MutableStateFlow<CameraJumpEvent?>(null)
    val cameraJump: StateFlow<CameraJumpEvent?> = _cameraJump.asStateFlow()
    private var jumpToken = 0L

    private val _powerPulseTick = MutableStateFlow(0)
    val powerPulseTick: StateFlow<Int> = _powerPulseTick.asStateFlow()

    /** Editing requires any ECE package (Year 1-5). Default false until verified by LabHost. */
    private val _canEdit = MutableStateFlow(false)
    val canEdit: StateFlow<Boolean> = _canEdit.asStateFlow()

    /** One-shot locked-edit event consumed by LabHost to show the ECE enrollment message. */
    private val _editLocked = MutableStateFlow(false)
    val editLocked: StateFlow<Boolean> = _editLocked.asStateFlow()

    fun setCanEdit(allowed: Boolean) {
        _canEdit.value = allowed
    }

    fun requestEditLocked() {
        _editLocked.value = true
    }

    fun consumeEditLocked() {
        _editLocked.value = false
    }

    fun dismissUndoNotice() {
        _undoNotice.value = null
    }

    private fun requireEdit(): Boolean {
        if (_canEdit.value) return true
        _editLocked.value = true
        return false
    }

    init {
        applyExperimentPresets(LabExperiments.all[0])
        rebuildSimulator(resetScope = true, carryState = false)
    }

    private fun clearHighlights() {
        _selectedPartId.value = null
        _selectedWireId.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
    }

    private fun applyExperimentPresets(exp: LabExperiment) {
        val current = _scopeConfig.value
        val channels = current.channels.toMutableList()
        val gndPartId = _circuit.value.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        for (i in 0..3) {
            channels[i] = channels[i].copy(
                partId = null,
                pin = 0,
                refPartId = gndPartId,
                refPin = 0,
                enabled = false
            )
        }
        exp.defaultProbes.forEach { preset ->
            val idx = preset.channel.coerceIn(0, 3)
            val resolvedRef = preset.refPartId?.takeIf { rid -> _circuit.value.parts.any { it.id == rid } } ?: gndPartId
            channels[idx] = channels[idx].copy(
                partId = preset.partId,
                pin = preset.pin,
                refPartId = resolvedRef,
                refPin = preset.refPin,
                voltDiv = preset.voltDiv,
                enabled = true
            )
        }
        if (exp.defaultProbes.isEmpty()) {
            val first = _circuit.value.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }
                ?: _circuit.value.parts.firstOrNull { it.type != "ground" && it.type != "junction" }
            if (first != null) {
                channels[0] = channels[0].copy(
                    partId = first.id,
                    pin = 0,
                    refPartId = gndPartId,
                    refPin = 0,
                    enabled = true
                )
            }
        }
        val nextCfg = current.copy(
            timeDivSec = exp.defaultTimeDivSec,
            hOffsetDiv = 0f,
            activeChannel = 0,
            triggerChannel = 0,
            channels = channels,
            singleTriggered = false,
            singleArmed = false,
            running = true
        )
        _scopeConfig.value = nextCfg
        scopeEngine.clearAll()
    }

    private fun commitEdit(next: LabCircuit, recordUndo: Boolean = true, carryState: Boolean = true) {
        if (next == _circuit.value) return
        if (recordUndo) undoStack.push(_circuit.value)
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        if (_runAttempted.value) updateOpenPinWarning(next)
        rebuildSimulator(resetScope = !carryState, carryState = carryState)
    }

    private fun updateOpenPinWarning(circuit: LabCircuit) {
        val open = LabEditorOps.unconnectedPins(circuit)
        if (open.isEmpty()) {
            _openPinWarning.value = null
            return
        }
        val partNames = open.map { ref ->
            val p = circuit.parts.firstOrNull { it.id == ref.partId }
            val name = p?.label?.takeIf { it.isNotBlank() } ?: ref.partId
            name
        }.distinct()
        _openPinWarning.value = if (partNames.size == 1) {
            "Open pin on ${partNames[0]}"
        } else {
            "Open pins on ${partNames.take(3).joinToString(", ")}" +
                if (partNames.size > 3) " +${partNames.size - 3} more" else ""
        }
    }

    private fun rebuildSimulator(resetScope: Boolean, carryState: Boolean) {
        val wasRunning = _running.value
        synchronized(simLock) {
            val prev = simulator
            val sim = Simulator(_circuit.value)
            if (carryState && prev != null && sim.lastError == null) {
                sim.carryStateFrom(prev)
            }
            val cfg = _scopeConfig.value
            val idealDt = LabScopeEngine.recommendedDtSec(cfg.timeDivSec, sim.shortestSourcePeriodSec())
            val userDt = _circuit.value.settings.timeStepSec
            sim.setTimeStep(minOf(userDt, idealDt).coerceIn(1e-9, 0.01))
            simulator = sim
            if (resetScope) {
                scopeEngine.clearAll()
            }
            _snapshot.value = sim.snapshot(running = wasRunning)
            updateDmmVoltage(sim)
        }
        _scopeTick.value += 1L
    }

    fun toggleRun() {
        if (_running.value) pause() else start()
    }

    fun start() {
        if (_running.value) return
        if (simulator == null) rebuildSimulator(resetScope = false, carryState = false)
        _runAttempted.value = true
        updateOpenPinWarning(_circuit.value)
        _running.value = true
        _powerPulseTick.value += 1
        simJob?.cancel()
        simJob = viewModelScope.launch(Dispatchers.Default) {
            val frameTargetMs = 16L
            val stepBudgetNs = 14_000_000L
            var lastWallNs = System.nanoTime()
            var simTimeDebt = 0.0

            while (isActive && _running.value) {
                val frameStartNs = System.nanoTime()
                val frameSeconds = ((frameStartNs - lastWallNs) / 1_000_000_000.0).coerceIn(0.001, 0.05)
                lastWallNs = frameStartNs
                var ok = true
                var snap: LabSnapshot? = null

                synchronized(simLock) {
                    val sim = simulator ?: return@synchronized
                    val cfg = _scopeConfig.value
                    val dt = LabScopeEngine.recommendedDtSec(cfg.timeDivSec, sim.shortestSourcePeriodSec())
                    sim.setTimeStep(dt)

                    // Smooth real-time pacing scaled to active scope window so AC & RC traces fill crisply
                    val speedMul = _circuit.value.settings.simSpeed.coerceIn(0.1, 10.0)
                    val targetAdvance = (cfg.windowSec * frameSeconds * 1.4).coerceAtLeast(dt * 8.0) * speedMul
                    simTimeDebt += targetAdvance

                    val recordScope = cfg.running
                    var stepped = 0
                    while (ok && simTimeDebt >= dt) {
                        ok = sim.stepSingle()
                        simTimeDebt -= dt
                        if (ok && recordScope) {
                            val t = sim.timeSec
                            for (c in 0..3) {
                                val ch = cfg.channels[c]
                                if (!ch.enabled || ch.partId == null) continue
                                val vTip = sim.pinVoltage(ch.partId, ch.pin)
                                val vRef = if (ch.refPartId != null) sim.pinVoltage(ch.refPartId, ch.refPin) else 0.0
                                scopeEngine.record(c, t, vTip - vRef)
                            }
                        }
                        stepped++
                        if ((stepped and 31) == 0 && (System.nanoTime() - frameStartNs) >= stepBudgetNs) {
                            simTimeDebt = 0.0
                            break
                        }
                    }

                    // Lock SINGLE capture automatically once a trigger event fills the window
                    if (cfg.triggerMode == TriggerMode.SINGLE && cfg.singleArmed && cfg.running) {
                        val winStart = scopeEngine.computeWindowStart(cfg)
                        if (winStart != null && scopeEngine.latestTime() >= winStart + cfg.windowSec) {
                            _scopeConfig.value = cfg.copy(running = false, singleTriggered = true, singleArmed = false)
                        }
                    }
                    snap = sim.snapshot(running = ok && _running.value)
                    updateDmmVoltage(sim)
                }

                snap?.let { _snapshot.value = it }
                _scopeTick.value += 1L

                if (!ok) {
                    _running.value = false
                    break
                }
                val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
                val sleepMs = (frameTargetMs - elapsedMs).coerceAtLeast(4L)
                delay(sleepMs)
            }
        }
    }

    fun pause() {
        _running.value = false
        simJob?.cancel()
        simJob = null
        synchronized(simLock) {
            simulator?.let {
                _snapshot.value = it.snapshot(running = false)
                updateDmmVoltage(it)
            }
        }
        _scopeTick.value += 1L
    }

    fun reset() {
        pause()
        _runAttempted.value = false
        _openPinWarning.value = null
        synchronized(simLock) {
            scopeEngine.clearAll()
            simulator?.reset()
            simulator?.let { _snapshot.value = it.snapshot(running = false) }
        }
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(singleTriggered = false, singleArmed = false, running = true)
        _scopeTick.value += 1L
    }

    fun toggleWireMode() {
        if (!requireEdit()) return
        val next = !_wireMode.value
        _wireMode.value = next
        if (!next) cancelWiring() else clearHighlights()
    }

    fun addPart(type: String, gridX: Int, gridY: Int) {
        if (!requireEdit()) return
        val (next, added) = LabEditorOps.addPart(_circuit.value, type, gridX, gridY)
        commitEdit(next)
        _selectedPartId.value = added.id
        _selectedWireId.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
        _activeProbeHandle.value = null
        _wireMode.value = false
        cancelWiring()
    }

    fun movePart(partId: String, newX: Int, newY: Int, recordUndo: Boolean = false) {
        if (!requireEdit()) return
        val next = LabEditorOps.movePart(_circuit.value, partId, newX, newY)
        if (next == _circuit.value) return
        if (recordUndo) undoStack.push(_circuit.value)
        _circuit.value = next
        _unsaved.value = true
        if (recordUndo) {
            _canUndo.value = undoStack.canUndo
            _canRedo.value = undoStack.canRedo
        }
    }

    fun beginDragSnapshot() {
        if (!requireEdit()) return
        dragWasRunning = _running.value
        if (dragWasRunning) pause()
        undoStack.push(_circuit.value)
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
    }

    fun endDrag(commitRebuild: Boolean = true) {
        if (commitRebuild) {
            rebuildSimulator(resetScope = false, carryState = true)
        }
        if (dragWasRunning) {
            dragWasRunning = false
            start()
        }
    }

    fun rotateSelected() {
        if (!requireEdit()) return
        val id = _selectedPartId.value ?: return
        commitEdit(LabEditorOps.rotatePart(_circuit.value, id, 90))
    }

    fun duplicateSelected() {
        if (!requireEdit()) return
        val id = _selectedPartId.value ?: return
        val (next, copy) = LabEditorOps.duplicatePart(_circuit.value, id)
        if (copy != null) {
            commitEdit(next)
            _selectedPartId.value = copy.id
            _selectedWireId.value = null
            _selectedPin.value = null
            _highlightedNet.value = null
        }
    }

    /** Duplicates one or more parts with their values into free space in a single Undo step. */
    fun duplicateParts(
        partIds: Set<String>,
        findSpot: (LabCircuit, String, Int, Int) -> Pair<Int, Int>
    ): List<String> {
        if (!requireEdit()) return emptyList()
        if (partIds.isEmpty()) return emptyList()
        val (next, created) = LabEditorOps.duplicateParts(_circuit.value, partIds, findSpot)
        if (created.isNotEmpty()) {
            commitEdit(next)
            _selectedPartId.value = created.lastOrNull()
            _selectedWireId.value = null
            _selectedPin.value = null
            _highlightedNet.value = null
        }
        return created
    }

    /** Replaces the selected part with [newType] in place, keeping compatible connections (one Undo step). */
    fun replaceSelectedPart(newType: String) {
        if (!requireEdit()) return
        val id = _selectedPartId.value ?: return
        val (next, replacement) = LabEditorOps.replacePart(_circuit.value, id, newType)
        if (replacement != null && next != _circuit.value) {
            commitEdit(next)
            _selectedPartId.value = replacement.id
            _selectedWireId.value = null
            _selectedPin.value = null
            _highlightedNet.value = null
        }
    }

    /** Deletes multiple parts in one Undo step while preserving surrounding wires. */
    fun deleteParts(partIds: Set<String>) {
        if (!requireEdit()) return
        if (partIds.isEmpty()) return
        val next = LabEditorOps.deleteParts(_circuit.value, partIds)
        val cfg = _scopeConfig.value
        var changedScope = false
        val updatedCh = cfg.channels.map { ch ->
            var c = ch
            if (c.partId != null && c.partId in partIds) {
                c = c.copy(partId = null)
                changedScope = true
            }
            if (c.refPartId != null && c.refPartId in partIds) {
                c = c.copy(refPartId = null)
                changedScope = true
            }
            c
        }
        if (changedScope) _scopeConfig.value = cfg.copy(channels = updatedCh)
        partIds.forEach { clearDmmPinsForPart(it) }
        commitEdit(next)
        clearHighlights()
    }

    /** Adds a batch of parts upright (rotation = 0) into non-overlapping free spots in one Undo step. */
    fun addPartsBatch(
        types: List<String>,
        centerX: Int,
        centerY: Int,
        findSpot: (LabCircuit, String, Int, Int) -> Pair<Int, Int>
    ) {
        if (!requireEdit()) return
        if (types.isEmpty()) return
        var next = _circuit.value
        var lastId: String? = null
        for (type in types) {
            val (fx, fy) = findSpot(next, type, centerX, centerY)
            val (updated, part) = LabEditorOps.addPart(next, type, fx, fy, rotation = 0)
            next = updated
            lastId = part.id
        }
        commitEdit(next)
        _selectedPartId.value = lastId
        _selectedWireId.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
    }

    /** Deletes ONLY the selected component (wires remain anchored at pin dots) or selected wire (+ orphan junctions). */
    fun deleteSelected() {
        if (!requireEdit()) return
        val partId = _selectedPartId.value
        val wireId = _selectedWireId.value
        when {
            partId != null -> {
                val p = _circuit.value.parts.firstOrNull { it.id == partId }
                val next = if (p?.type == NodeBuilder.JUNCTION_TYPE) {
                    LabEditorOps.deleteJunction(_circuit.value, partId)
                } else {
                    LabEditorOps.deletePart(_circuit.value, partId)
                }
                val cfg = _scopeConfig.value
                var changedScope = false
                val updatedCh = cfg.channels.map { ch ->
                    var c = ch
                    if (c.partId == partId) {
                        c = c.copy(partId = null)
                        changedScope = true
                    }
                    if (c.refPartId == partId) {
                        c = c.copy(refPartId = null)
                        changedScope = true
                    }
                    c
                }
                if (changedScope) {
                    _scopeConfig.value = cfg.copy(channels = updatedCh)
                }
                clearDmmPinsForPart(partId)
                commitEdit(next)
                clearHighlights()
            }
            wireId != null -> {
                commitEdit(LabEditorOps.deleteWire(_circuit.value, wireId))
                clearHighlights()
            }
        }
    }

    fun deleteWire(wireId: String, showUndoNotice: Boolean = false) {
        if (!requireEdit()) return
        commitEdit(LabEditorOps.deleteWire(_circuit.value, wireId))
        clearHighlights()
        if (showUndoNotice) {
            _undoNotice.value = "Wire removed"
        }
    }

    fun moveWireEnd(wireId: String, moveFromEnd: Boolean, newPin: PinRef) {
        if (!requireEdit()) return
        val next = LabEditorOps.moveWireEnd(_circuit.value, wireId, moveFromEnd, newPin)
        if (next != _circuit.value) {
            commitEdit(next)
            _highlightedNet.value = LabNets.netForWire(next, wireId)
        }
    }

    fun setWireColor(wireId: String, colorHex: Long?) {
        if (!requireEdit()) return
        _defaultWireColorHex.value = colorHex
        commitEdit(LabEditorOps.updateWireColor(_circuit.value, wireId, colorHex), carryState = true)
    }

    fun setDefaultWireColor(colorHex: Long?) {
        _defaultWireColorHex.value = colorHex
    }

    fun toggleSelectedOrPart(partId: String) {
        if (!requireEdit()) return
        commitEdit(LabEditorOps.togglePart(_circuit.value, partId), carryState = true)
    }

    fun updateParam(partId: String, key: String, value: Double) {
        if (!requireEdit()) return
        commitEdit(LabEditorOps.updateParam(_circuit.value, partId, key, value), carryState = true)
    }

    fun updateLabel(partId: String, label: String) {
        if (!requireEdit()) return
        commitEdit(LabEditorOps.updateLabel(_circuit.value, partId, label), carryState = true)
    }

    fun renameCircuit(name: String) {
        if (!requireEdit()) return
        commitEdit(LabEditorOps.renameCircuit(_circuit.value, name), carryState = true)
    }

    fun updateSettings(settings: LabSettings) {
        commitEdit(LabEditorOps.updateSettings(_circuit.value, settings), carryState = true)
    }

    fun selectPart(partId: String?) {
        _selectedPartId.value = partId
        _selectedWireId.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
        if (partId != null) {
            _activeProbeHandle.value = null
            if (_pendingWirePin.value != null) cancelWiring()
        }
    }

    fun selectWire(wireId: String?) {
        _selectedWireId.value = wireId
        _selectedPartId.value = null
        _selectedPin.value = null
        _activeProbeHandle.value = null
        _highlightedNet.value = if (wireId != null) LabNets.netForWire(_circuit.value, wireId) else null
    }

    fun clearSelection() {
        clearHighlights()
    }

    /** Connects [fromPin] directly to [toPin] in a single undo step (used by drag-to-wire). */
    fun connectPins(fromPin: PinRef, toPin: PinRef) {
        if (!requireEdit()) return
        if (fromPin == toPin) return
        commitEdit(LabEditorOps.addWire(_circuit.value, fromPin, toPin, colorHex = _defaultWireColorHex.value))
        finishWiring()
    }

    /** Connects [fromPin] to an existing wire by splitting it with a junction dot. */
    fun connectPinToWire(fromPin: PinRef, wireId: String, gx: Int, gy: Int) {
        if (!requireEdit()) return
        val (next, jPart) = LabEditorOps.addJunctionOnWire(_circuit.value, wireId, gx, gy, fromPin)
        if (jPart != null) commitEdit(next)
        finishWiring()
    }

    /** Drops a junction corner at ([gx], [gy]) while dragging/drawing a wire and keeps wiring active. */
    fun addWiringCorner(fromPin: PinRef, gx: Int, gy: Int) {
        if (!requireEdit()) return
        val curPart = _circuit.value.parts.firstOrNull { it.id == fromPin.partId }
        if (curPart != null && curPart.type == NodeBuilder.JUNCTION_TYPE && curPart.x == gx && curPart.y == gy) {
            finishWiring()
            return
        }
        val (next, jPart) = LabEditorOps.addJunctionAt(_circuit.value, gx, gy, fromPin)
        val colored = _defaultWireColorHex.value?.let { hex ->
            val newest = next.wires.lastOrNull()
            if (newest != null && newest.colorHex == null) LabEditorOps.updateWireColor(next, newest.id, hex) else next
        } ?: next
        commitEdit(colored)
        _pendingWirePin.value = PinRef(jPart.id, 0)
        wiringJunctions.add(jPart.id)
    }

    fun startWiringFromPin(ref: PinRef) {
        if (!requireEdit()) return
        _activeProbeHandle.value = null
        _wireMode.value = true
        _pendingWirePin.value = ref
        _selectedPin.value = ref
        _selectedPartId.value = null
        _selectedWireId.value = null
        _highlightedNet.value = LabNets.netForPin(_circuit.value, ref)
        wiringJunctions.clear()
    }

    fun tapPin(ref: PinRef) {
        val dmmProbe = _activeDmmProbe.value
        if (dmmProbe != null) {
            if (dmmProbe) _dmmPositivePin.value = ref else _dmmNegativePin.value = ref
            _activeDmmProbe.value = null
            updateDmmVoltage(simulator)
            return
        }

        val handle = _activeProbeHandle.value
        if (handle != null) {
            if (handle.isGroundClip) {
                setScopeGroundRef(ref.partId, ref.pin, handle.channel)
            } else {
                setScopeTarget(ref.partId, ref.pin, handle.channel)
            }
            _activeProbeHandle.value = null
            return
        }

        // Outside explicit Wire mode, tapping a pin ONLY selects/highlights the pin and its net — never starts stray wiring.
        val start = _pendingWirePin.value
        if (!_wireMode.value && start == null) {
            _selectedPin.value = ref
            _selectedPartId.value = null
            _selectedWireId.value = null
            _highlightedNet.value = LabNets.netForPin(_circuit.value, ref)
            return
        }

        if (!requireEdit()) return
        if (start == null) {
            _pendingWirePin.value = ref
            _selectedPin.value = ref
            _selectedPartId.value = null
            _selectedWireId.value = null
            _highlightedNet.value = LabNets.netForPin(_circuit.value, ref)
            wiringJunctions.clear()
        } else if (start == ref) {
            finishWiring()
        } else {
            connectPins(start, ref)
        }
    }

    fun tapEmptyDot(gridX: Int, gridY: Int) {
        if (_activeProbeHandle.value != null) {
            _activeProbeHandle.value = null
            return
        }
        val start = _pendingWirePin.value
        if (start == null) {
            if (_selectedPartId.value != null || _selectedWireId.value != null || _selectedPin.value != null) {
                clearHighlights()
                return
            }
            if (!_wireMode.value) return
            if (!requireEdit()) return
            val (next, jPart) = LabEditorOps.addJunctionAt(_circuit.value, gridX, gridY, null)
            commitEdit(next)
            _pendingWirePin.value = PinRef(jPart.id, 0)
            wiringJunctions.clear()
            wiringJunctions.add(jPart.id)
        } else {
            addWiringCorner(start, gridX, gridY)
        }
    }

    fun tapWire(wireId: String, gridX: Int, gridY: Int) {
        val pending = _pendingWirePin.value
        if (pending != null) {
            connectPinToWire(pending, wireId, gridX, gridY)
        } else {
            selectWire(wireId)
        }
    }

    /** Back one point while wiring, or fall back to full undo stack. */
    fun undoWiringPointOrEdit() {
        if (!requireEdit()) return
        if (_pendingWirePin.value != null) {
            if (wiringJunctions.isNotEmpty()) {
                wiringJunctions.removeAt(wiringJunctions.lastIndex)
                val prev = undoStack.undo(_circuit.value)
                if (prev != null) {
                    _circuit.value = prev
                    _canUndo.value = undoStack.canUndo
                    _canRedo.value = undoStack.canRedo
                    rebuildSimulator(resetScope = false, carryState = true)
                }
                _pendingWirePin.value = wiringJunctions.lastOrNull()?.let { PinRef(it, 0) }
            } else {
                cancelWiring()
            }
        } else {
            undo()
        }
    }

    fun finishWiring() {
        _pendingWirePin.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
        wiringJunctions.clear()
        _wireMode.value = false
    }

    fun cancelWiring() {
        _pendingWirePin.value = null
        _selectedPin.value = null
        _highlightedNet.value = null
        wiringJunctions.clear()
        _wireMode.value = false
    }

    fun undo() {
        if (!requireEdit()) return
        val prev = undoStack.undo(_circuit.value) ?: return
        _circuit.value = prev
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        _undoNotice.value = null
        clearHighlights()
        if (_runAttempted.value) updateOpenPinWarning(prev)
        rebuildSimulator(resetScope = false, carryState = true)
    }

    fun redo() {
        if (!requireEdit()) return
        val next = undoStack.redo(_circuit.value) ?: return
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        clearHighlights()
        if (_runAttempted.value) updateOpenPinWarning(next)
        rebuildSimulator(resetScope = false, carryState = true)
    }

    fun loadCircuit(newCircuit: LabCircuit, fileName: String? = null, experiment: LabExperiment? = null) {
        pause()
        undoStack.clear()
        _circuit.value = newCircuit
        _currentFileName.value = fileName
        _unsaved.value = false
        _canUndo.value = false
        _canRedo.value = false
        _runAttempted.value = false
        _openPinWarning.value = null
        _undoNotice.value = null
        clearHighlights()
        _activeProbeHandle.value = null
        _activeDmmProbe.value = null
        _dmmPositivePin.value = null
        _dmmNegativePin.value = null
        _dmmVoltage.value = null
        cancelWiring()
        if (experiment != null) {
            applyExperimentPresets(experiment)
        } else {
            val defaultProbe = newCircuit.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }
                ?: newCircuit.parts.firstOrNull { it.type != "ground" && it.type != "junction" }
            val gndId = newCircuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
            val cfg = _scopeConfig.value
            val channels = cfg.channels.toMutableList()
            channels[0] = channels[0].copy(
                partId = defaultProbe?.id,
                pin = 0,
                refPartId = gndId,
                refPin = 0,
                enabled = defaultProbe != null
            )
            for (i in 1..3) channels[i] = channels[i].copy(partId = null, refPartId = gndId, refPin = 0, enabled = false)
            val nextCfg = cfg.copy(channels = channels, singleTriggered = false, singleArmed = false, hOffsetDiv = 0f, running = true)
            _scopeConfig.value = nextCfg
            scopeEngine.clearAll()
        }
        rebuildSimulator(resetScope = true, carryState = false)
        requestJump(CameraJumpTarget.FIT)
    }

    fun markSaved(fileName: String, name: String) {
        _currentFileName.value = fileName
        _circuit.value = _circuit.value.copy(name = name)
        _unsaved.value = false
    }

    // ---------- Scope Probe & Sweep Controls ----------

    fun beginAttachProbe(channel: Int, isGroundClip: Boolean) {
        val idx = channel.coerceIn(0, 3)
        val cur = _activeProbeHandle.value
        if (cur != null && cur.channel == idx && cur.isGroundClip == isGroundClip) {
            _activeProbeHandle.value = null
        } else {
            clearHighlights()
            cancelWiring()
            _activeProbeHandle.value = ProbeHandle(idx, isGroundClip)
        }
    }

    fun cancelAttachProbe() {
        _activeProbeHandle.value = null
    }

    /** Select which physical DMM lead is being connected to the circuit. */
    fun beginAttachDmmProbe(positive: Boolean) {
        _activeProbeHandle.value = null
        cancelWiring()
        _activeDmmProbe.value = if (_activeDmmProbe.value == positive) null else positive
    }

    fun cancelAttachDmmProbe() {
        _activeDmmProbe.value = null
    }

    fun setDmmProbe(positive: Boolean, pin: PinRef) {
        if (positive) _dmmPositivePin.value = pin else _dmmNegativePin.value = pin
        _activeDmmProbe.value = null
        updateDmmVoltage(simulator)
    }

    private fun updateDmmVoltage(sim: Simulator?) {
        synchronized(simLock) {
            val positive = _dmmPositivePin.value
            val negative = _dmmNegativePin.value
            _dmmVoltage.value = if (sim != null && positive != null && negative != null) {
                sim.pinVoltage(positive.partId, positive.pin) -
                    sim.pinVoltage(negative.partId, negative.pin)
            } else null
        }
    }

    private fun clearDmmPinsForPart(partId: String) {
        if (_dmmPositivePin.value?.partId == partId) _dmmPositivePin.value = null
        if (_dmmNegativePin.value?.partId == partId) _dmmNegativePin.value = null
        updateDmmVoltage(simulator)
    }

    fun selectScopeChannel(channel: Int) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        if (!list[idx].enabled) {
            val gndId = _circuit.value.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
            list[idx] = list[idx].copy(enabled = true, refPartId = list[idx].refPartId ?: gndId)
        }
        _scopeConfig.value = cfg.copy(activeChannel = idx, channels = list)
        _scopeTick.value += 1L
    }

    fun setScopeTarget(partId: String, pin: Int = 0, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        scopeEngine.clearChannel(idx)
        val cfg = _scopeConfig.value
        val gndId = _circuit.value.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        val list = cfg.channels.toMutableList()
        val existingRef = list[idx].refPartId?.takeIf { rid -> _circuit.value.parts.any { it.id == rid } } ?: gndId
        list[idx] = list[idx].copy(partId = partId, pin = pin, refPartId = existingRef, enabled = true)
        _scopeConfig.value = cfg.copy(channels = list, activeChannel = idx)
        _scopeTick.value += 1L
    }

    fun setScopeGroundRef(partId: String, pin: Int = 0, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        scopeEngine.clearChannel(idx)
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        list[idx] = list[idx].copy(refPartId = partId, refPin = pin, enabled = true)
        _scopeConfig.value = cfg.copy(channels = list, activeChannel = idx)
        _scopeTick.value += 1L
    }

    fun unplugScopeTip(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        scopeEngine.clearChannel(idx)
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        list[idx] = list[idx].copy(partId = null, enabled = true)
        _scopeConfig.value = cfg.copy(channels = list, activeChannel = idx)
        _scopeTick.value += 1L
    }

    fun unplugScopeGroundClip(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        scopeEngine.clearChannel(idx)
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        list[idx] = list[idx].copy(refPartId = null, enabled = true)
        _scopeConfig.value = cfg.copy(channels = list, activeChannel = idx)
        _scopeTick.value += 1L
    }

    fun cycleScopeCoupling(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val next = when (ch.coupling) {
            ScopeCoupling.DC -> ScopeCoupling.AC
            ScopeCoupling.AC -> ScopeCoupling.GND
            ScopeCoupling.GND -> ScopeCoupling.DC
        }
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(coupling = next)
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    fun toggleScopeProbeAtten(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(probeAtten = if (ch.probeAtten == 1) 10 else 1)
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    fun toggleScopeInvert(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(inverted = !ch.inverted)
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    /** Clips the active channel +probe tip onto the currently selected pin, component, or wire (with -clip defaulted to GND). */
    fun attachScopeToSelected(channel: Int = _scopeConfig.value.activeChannel): Boolean {
        val pin = _selectedPin.value
        if (pin != null) {
            setScopeTarget(pin.partId, pin.pin, channel)
            return true
        }
        val partId = _selectedPartId.value
        if (partId != null) {
            val part = _circuit.value.parts.firstOrNull { it.id == partId } ?: return false
            val def = PartCatalog.get(part.type)
            val bestPin = def?.pins?.firstOrNull { p ->
                val n = p.name.uppercase()
                n == "OUT" || n == "VOUT" || n == "VO" || n == "Q" || n == "+" || n == "P"
            } ?: def?.pins?.firstOrNull()
            setScopeTarget(part.id, bestPin?.index ?: 0, channel)
            return true
        }
        val wireId = _selectedWireId.value
        if (wireId != null) {
            val wire = _circuit.value.wires.firstOrNull { it.id == wireId } ?: return false
            setScopeTarget(wire.from.partId, wire.from.pin, channel)
            return true
        }
        return false
    }

    fun toggleScopeChannelEnabled(channel: Int) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(enabled = !ch.enabled)
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    /** Changing volts/div ONLY rescales the trace; never clears existing samples. */
    fun stepScopeVoltDiv(delta: Int, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val next = LabScopeEngine.stepValue(LabScopeEngine.VOLT_DIV_STEPS, ch.voltDiv, delta)
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(voltDiv = next)
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    fun stepScopeOffset(deltaDiv: Float, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(offsetDiv = (ch.offsetDiv + deltaDiv).coerceIn(-3.5f, 3.5f))
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    fun stepScopeHOffset(deltaDiv: Float) {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(hOffsetDiv = (cfg.hOffsetDiv + deltaDiv).coerceIn(-5f, 10f))
        _scopeTick.value += 1L
    }

    /** Horizontal position slider for full-screen bench scope. */
    fun setScopeHDelayDiv(delayDiv: Float) {
        val clamped = delayDiv.coerceIn(-5f, 10f)
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(hOffsetDiv = clamped)
        _scopeTick.value += 1L
    }

    /** Changing time/div smoothly updates the display window across captured samples. */
    fun stepScopeTimeDiv(delta: Int) {
        val cfg = _scopeConfig.value
        val next = LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, cfg.timeDivSec, delta)
        _scopeConfig.value = cfg.copy(timeDivSec = next)
        _scopeTick.value += 1L
    }

    fun toggleScopeRunStop() {
        val cfg = _scopeConfig.value
        val nextRun = !cfg.running
        _scopeConfig.value = cfg.copy(running = nextRun, singleTriggered = false, singleArmed = false)
        _scopeTick.value += 1L
    }

    fun armScopeSingle() {
        val cfg = _scopeConfig.value
        scopeEngine.clearAll()
        _scopeConfig.value = cfg.copy(
            triggerMode = TriggerMode.SINGLE,
            singleArmed = true,
            singleTriggered = false,
            running = true
        )
        if (!_running.value) start()
        _scopeTick.value += 1L
    }

    fun cycleTriggerMode() {
        val cfg = _scopeConfig.value
        val next = when (cfg.triggerMode) {
            TriggerMode.AUTO -> TriggerMode.NORMAL
            TriggerMode.NORMAL -> TriggerMode.SINGLE
            TriggerMode.SINGLE -> TriggerMode.AUTO
        }
        _scopeConfig.value = cfg.copy(triggerMode = next, singleArmed = next == TriggerMode.SINGLE, singleTriggered = false)
        _scopeTick.value += 1L
    }

    fun toggleTriggerEdge() {
        val cfg = _scopeConfig.value
        val next = if (cfg.triggerEdge == TriggerEdge.RISING) TriggerEdge.FALLING else TriggerEdge.RISING
        _scopeConfig.value = cfg.copy(triggerEdge = next)
        _scopeTick.value += 1L
    }

    fun stepTriggerLevel(deltaV: Double) {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(triggerLevelV = (cfg.triggerLevelV + deltaV).coerceIn(-50.0, 50.0))
        _scopeTick.value += 1L
    }

    fun setTriggerChannel(ch: Int) {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(triggerChannel = ch.coerceIn(0, 3))
        _scopeTick.value += 1L
    }

    fun forceTrigger() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(running = true, singleTriggered = false, singleArmed = false)
        _scopeTick.value += 1L
    }

    fun autoScaleScope() {
        val cfg = _scopeConfig.value
        val startTime = scopeEngine.computeWindowStart(cfg) ?: (scopeEngine.latestTime() - cfg.windowSec).coerceAtLeast(0.0)
        val list = cfg.channels.toMutableList()
        for (i in 0..3) {
            if (!list[i].enabled || list[i].partId == null) continue
            val m = scopeEngine.measureChannel(i, startTime, cfg.windowSec, list[i].coupling, list[i].inverted)
            if (m.sampleCount >= 2 && m.vpp > 1e-4) {
                list[i] = list[i].copy(voltDiv = LabScopeEngine.autoScaleVoltDiv(m.vpp), offsetDiv = 0f)
            }
        }
        _scopeConfig.value = cfg.copy(channels = list)
        _scopeTick.value += 1L
    }

    fun toggleScopeCursors() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(showCursors = !cfg.showCursors)
        _scopeTick.value += 1L
    }

    fun toggleScopeMath() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(mathEnabled = !cfg.mathEnabled)
        _scopeTick.value += 1L
    }

    // ---------- Multimeter & Function Generator ----------

    fun setDmmMode(mode: DmmMode) {
        _dmmMode.value = mode
    }

    fun activeFuncGenPart() = _circuit.value.parts.firstOrNull {
        it.type == "ac_source" || it.type == "square_source" || it.type == "triangle_source" ||
            it.type == "sawtooth_source" || it.type == "pulse_source"
    }

    fun toggleFuncGenEnabled() {
        if (!requireEdit()) return
        _funcGenEnabled.value = !_funcGenEnabled.value
        val src = activeFuncGenPart() ?: return
        val key = if (src.type == "pulse_source") "vHigh" else "amp"
        val cur = src.param(key, 5.0)
        if (!_funcGenEnabled.value && cur > 0.0) {
            updateParam(src.id, key, 0.0)
        } else if (_funcGenEnabled.value && cur == 0.0) {
            updateParam(src.id, key, 5.0)
        }
    }

    fun cycleFuncGenWave() {
        if (!requireEdit()) return
        val src = activeFuncGenPart() ?: return
        val idx = FuncGenWave.entries.indexOfFirst { it.partType == src.type }.coerceAtLeast(0)
        val nextWave = FuncGenWave.entries[(idx + 1) % FuncGenWave.entries.size]
        val freq = src.param("f", 1000.0)
        val amp = src.param(if (src.type == "pulse_source") "vHigh" else "amp", 5.0)
        val updated = _circuit.value.copy(
            parts = _circuit.value.parts.map { p ->
                if (p.id == src.id) {
                    p.copy(type = nextWave.partType, params = mapOf("amp" to amp, "f" to freq, "offset" to 0.0, "duty" to 0.5))
                } else p
            }
        )
        commitEdit(updated, carryState = true)
    }

    fun stepFuncGenFreq(factor: Double) {
        if (!requireEdit()) return
        val src = activeFuncGenPart() ?: return
        val cur = src.param("f", 1000.0)
        updateParam(src.id, "f", (cur * factor).coerceIn(1.0, 1e6))
    }

    fun stepFuncGenAmp(delta: Double) {
        if (!requireEdit()) return
        val src = activeFuncGenPart() ?: return
        val key = if (src.type == "pulse_source") "vHigh" else "amp"
        updateParam(src.id, key, (src.param(key, 5.0) + delta).coerceIn(0.1, 100.0))
    }

    // ---------- Camera Fit ----------

    fun requestJump(target: CameraJumpTarget) {
        jumpToken++
        _cameraJump.value = CameraJumpEvent(target, jumpToken)
    }

    fun consumeCameraJump(token: Long) {
        if (_cameraJump.value?.token == token) _cameraJump.value = null
    }

    override fun onCleared() {
        pause()
        super.onCleared()
    }
}
