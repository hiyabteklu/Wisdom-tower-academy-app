package com.wisdomtower.academy.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabUndoStack
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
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

data class ScopeSample(
    val timeSec: Double,
    val value: Double
)

data class ScopeTrace(
    val targetPartId: String? = null,
    val targetPin: Int = 0,
    val voltDiv: Double = 2.0,
    val samples: List<ScopeSample> = emptyList()
)

data class LabScopeState(
    val visible: Boolean = false,
    val activeChannel: Int = 0,
    val timeDivMs: Double = 0.5,
    val traces: List<ScopeTrace> = List(4) { ScopeTrace() }
)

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
    SCOPE,
    CIRCUIT,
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
 * Holds the active Virtual Lab circuit across rotation and drives [Simulator] off the main thread
 * with a 20 ms frame budget, preallocated 4-channel [LabScopeEngine] ring buffers, dual-ended
 * coaxial CRO probes (Signal Hook Tip + Ground Alligator Clip), on-board Function Generator and
 * Multimeter, dot-wiring trail, wire color selection, and pure top-view camera jumps.
 */
class LabViewModel : ViewModel() {
    private val undoStack = LabUndoStack(60)
    private var simJob: Job? = null
    private var simulator: Simulator? = null
    private var dragWasRunning = false
    private val simLock = Any()

    /** Preallocated zero-alloc 4-channel ring-buffer scope engine rendered live on the board. */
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

    private val _pendingWirePin = MutableStateFlow<PinRef?>(null)
    val pendingWirePin: StateFlow<PinRef?> = _pendingWirePin.asStateFlow()

    /** When non-null, tapping any pin attaches the chosen CRO probe end (+tip or -clip) there. */
    private val _activeProbeHandle = MutableStateFlow<ProbeHandle?>(null)
    val activeProbeHandle: StateFlow<ProbeHandle?> = _activeProbeHandle.asStateFlow()

    /** Default PVC color for newly drawn jumper wires (null = automatic voltage color). */
    private val _defaultWireColorHex = MutableStateFlow<Long?>(null)
    val defaultWireColorHex: StateFlow<Long?> = _defaultWireColorHex.asStateFlow()

    /** Tracks junction parts created in the active dot-wiring chain so Undo removes 1 point cleanly. */
    private val wiringJunctions = ArrayList<String>()

    private val _unsaved = MutableStateFlow(false)
    val unsaved: StateFlow<Boolean> = _unsaved.asStateFlow()

    private val _currentFileName = MutableStateFlow<String?>(null)
    val currentFileName: StateFlow<String?> = _currentFileName.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _scopeState = MutableStateFlow(LabScopeState())
    val scopeState: StateFlow<LabScopeState> = _scopeState.asStateFlow()

    private val _scopeConfig = MutableStateFlow(ScopeConfig())
    val scopeConfig: StateFlow<ScopeConfig> = _scopeConfig.asStateFlow()

    /** Tick bumped when new scope samples arrive so the scope canvas layer redraws without recomposing the screen. */
    private val _scopeTick = MutableStateFlow(0L)
    val scopeTick: StateFlow<Long> = _scopeTick.asStateFlow()

    private val _dmmMode = MutableStateFlow(DmmMode.VOLT)
    val dmmMode: StateFlow<DmmMode> = _dmmMode.asStateFlow()

    private val _funcGenEnabled = MutableStateFlow(true)
    val funcGenEnabled: StateFlow<Boolean> = _funcGenEnabled.asStateFlow()

    private val _cameraJump = MutableStateFlow<CameraJumpEvent?>(null)
    val cameraJump: StateFlow<CameraJumpEvent?> = _cameraJump.asStateFlow()
    private var jumpToken = 0L

    private val _powerPulseTick = MutableStateFlow(0)
    val powerPulseTick: StateFlow<Int> = _powerPulseTick.asStateFlow()

    /** Editing requires any ECE package (Year 1-5). Default false until verified by LabActivity. */
    private val _canEdit = MutableStateFlow(false)
    val canEdit: StateFlow<Boolean> = _canEdit.asStateFlow()

    /** One-shot locked-edit event consumed by LabActivity to show the ECE enrollment message. */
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

    private fun requireEdit(): Boolean {
        if (_canEdit.value) return true
        _editLocked.value = true
        return false
    }

    init {
        applyExperimentPresets(LabExperiments.all[0])
        rebuildSimulator(resetScope = true, carryState = false)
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
        _scopeConfig.value = current.copy(
            timeDivSec = exp.defaultTimeDivSec,
            hOffsetDiv = 0f,
            activeChannel = 0,
            triggerChannel = 0,
            channels = channels,
            singleTriggered = false
        )
        syncLegacyScopeState()
    }

    private fun syncLegacyScopeState() {
        val cfg = _scopeConfig.value
        _scopeState.value = _scopeState.value.copy(
            activeChannel = cfg.activeChannel,
            timeDivMs = cfg.timeDivSec * 1000.0,
            traces = cfg.channels.mapIndexed { idx, ch ->
                ScopeTrace(
                    targetPartId = ch.partId,
                    targetPin = ch.pin,
                    voltDiv = ch.voltDiv,
                    samples = _scopeState.value.traces.getOrNull(idx)?.samples ?: emptyList()
                )
            }
        )
    }

    private fun commitEdit(next: LabCircuit, recordUndo: Boolean = true, carryState: Boolean = true) {
        if (next == _circuit.value) return
        if (recordUndo) undoStack.push(_circuit.value)
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        rebuildSimulator(resetScope = !carryState, carryState = carryState)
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
            sim.setTimeStep(minOf(userDt, idealDt).coerceIn(1e-9, 0.05))
            simulator = sim
            if (resetScope) {
                scopeEngine.clearAll()
            }
            _snapshot.value = sim.snapshot(running = wasRunning)
        }
        _scopeTick.value += 1L
    }

    fun toggleRun() {
        if (_running.value) pause() else start()
    }

    fun start() {
        if (_running.value) return
        if (simulator == null) rebuildSimulator(resetScope = false, carryState = false)
        _running.value = true
        _powerPulseTick.value += 1
        simJob?.cancel()
        simJob = viewModelScope.launch(Dispatchers.Default) {
            val frameTargetMs = 33L
            val stepBudgetNs = 20_000_000L // 20 ms wall-clock cap per frame for 2 GB phones
            while (isActive && _running.value) {
                val frameStartNs = System.nanoTime()
                var ok = true
                var snap: LabSnapshot? = null

                synchronized(simLock) {
                    val sim = simulator ?: return@synchronized
                    val settings = _circuit.value.settings
                    val cfg = _scopeConfig.value
                    val recommended = LabScopeEngine.recommendedDtSec(cfg.timeDivSec, sim.shortestSourcePeriodSec())
                    val dt = minOf(settings.timeStepSec, recommended).coerceIn(1e-9, 0.05)
                    sim.setTimeStep(dt)

                    val speedMul = settings.simSpeed.coerceIn(0.1, 10.0)
                    val targetAdvance = (cfg.timeDivSec * 0.6) * speedMul * 0.25
                    val maxSteps = (targetAdvance / dt).toInt().coerceIn(8, 2000)

                    val recordScope = cfg.running && !(cfg.triggerMode == TriggerMode.SINGLE && cfg.singleTriggered)
                    val chConfigs = cfg.channels
                    var done = 0
                    while (ok && done < maxSteps) {
                        ok = sim.stepSingle()
                        if (ok && recordScope) {
                            val t = sim.timeSec
                            for (c in 0..3) {
                                val ch = chConfigs[c]
                                if (!ch.enabled) continue
                                val pid = ch.partId ?: continue
                                // True differential coaxial reading: V(signal tip) - V(ground alligator clip)
                                val vTip = sim.pinVoltage(pid, ch.pin)
                                val vRef = if (ch.refPartId != null) sim.pinVoltage(ch.refPartId, ch.refPin) else 0.0
                                val vDiff = vTip - vRef
                                if (vDiff.isFinite()) scopeEngine.record(c, t, vDiff)
                            }
                        }
                        done++
                        if ((done and 31) == 0 && (System.nanoTime() - frameStartNs) >= stepBudgetNs) {
                            break
                        }
                    }

                    if (cfg.triggerMode == TriggerMode.SINGLE && cfg.singleArmed && !cfg.singleTriggered) {
                        val trigStart = scopeEngine.computeWindowStart(cfg)
                        if (trigStart != null) {
                            _scopeConfig.value = cfg.copy(singleTriggered = true, singleArmed = false, running = false)
                        }
                    }
                    snap = sim.snapshot(running = ok && _running.value)
                }

                snap?.let { _snapshot.value = it }
                _scopeTick.value += 1L

                if (!ok) {
                    _running.value = false
                    break
                }
                val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
                val sleepMs = (frameTargetMs - elapsedMs).coerceAtLeast(8L)
                delay(sleepMs)
            }
        }
    }

    fun pause() {
        _running.value = false
        simJob?.cancel()
        simJob = null
        synchronized(simLock) {
            simulator?.let { _snapshot.value = it.snapshot(running = false) }
        }
    }

    fun reset() {
        pause()
        synchronized(simLock) {
            scopeEngine.clearAll()
            simulator?.reset()
            simulator?.let { _snapshot.value = it.snapshot(running = false) }
        }
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(singleTriggered = false)
        _scopeTick.value += 1L
    }

    fun addPart(type: String, gridX: Int, gridY: Int) {
        if (!requireEdit()) return
        val (next, added) = LabEditorOps.addPart(_circuit.value, type, gridX, gridY)
        commitEdit(next)
        _selectedPartId.value = added.id
        _selectedWireId.value = null
        _activeProbeHandle.value = null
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

    fun endDrag() {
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
        }
    }

    /** Deletes ONLY the selected component (wires remain anchored at their pin dots) or selected wire. */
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
                // Detach any probe handle that pointed to the deleted part cleanly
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
                    syncLegacyScopeState()
                }
                commitEdit(next)
                _selectedPartId.value = null
            }
            wireId != null -> {
                commitEdit(LabEditorOps.deleteWire(_circuit.value, wireId))
                _selectedWireId.value = null
            }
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
        if (partId != null) {
            _selectedWireId.value = null
            _activeProbeHandle.value = null
        }
        if (partId != null && _pendingWirePin.value != null) {
            cancelWiring()
        }
    }

    fun selectWire(wireId: String?) {
        _selectedWireId.value = wireId
        if (wireId != null) {
            _selectedPartId.value = null
            _activeProbeHandle.value = null
        }
    }

    fun tapPin(ref: PinRef) {
        // If user is moving a CRO coaxial probe end (+tip or -ground alligator clip), attach it here!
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
        if (!requireEdit()) return

        val start = _pendingWirePin.value
        if (start == null) {
            _pendingWirePin.value = ref
            wiringJunctions.clear()
            _selectedPartId.value = null
            _selectedWireId.value = null
        } else if (start == ref) {
            finishWiring()
        } else {
            commitEdit(LabEditorOps.addWire(_circuit.value, start, ref, colorHex = _defaultWireColorHex.value))
            finishWiring()
        }
    }

    /** Dot-wiring: start on an empty grid dot OR drop a junction dot and continue chaining. */
    fun tapEmptyDot(gridX: Int, gridY: Int) {
        if (_activeProbeHandle.value != null) {
            _activeProbeHandle.value = null
            return
        }
        val start = _pendingWirePin.value
        if (start == null) {
            if (_selectedPartId.value != null || _selectedWireId.value != null) {
                _selectedPartId.value = null
                _selectedWireId.value = null
                return
            }
            if (!requireEdit()) return
            val (next, jPart) = LabEditorOps.addJunctionAt(_circuit.value, gridX, gridY, null)
            commitEdit(next)
            _pendingWirePin.value = PinRef(jPart.id, 0)
            wiringJunctions.clear()
            wiringJunctions.add(jPart.id)
        } else {
            if (!requireEdit()) return
            val curPart = _circuit.value.parts.firstOrNull { it.id == start.partId }
            if (curPart != null && curPart.type == NodeBuilder.JUNCTION_TYPE && curPart.x == gridX && curPart.y == gridY) {
                finishWiring()
                return
            }
            val (next, jPart) = LabEditorOps.addJunctionAt(_circuit.value, gridX, gridY, start)
            val colored = _defaultWireColorHex.value?.let { hex ->
                val newest = next.wires.lastOrNull()
                if (newest != null && newest.colorHex == null) LabEditorOps.updateWireColor(next, newest.id, hex) else next
            } ?: next
            commitEdit(colored)
            _pendingWirePin.value = PinRef(jPart.id, 0)
            wiringJunctions.add(jPart.id)
        }
    }

    fun tapWire(wireId: String, gridX: Int, gridY: Int) {
        val pending = _pendingWirePin.value
        if (pending != null) {
            if (!requireEdit()) return
            val (next, jPart) = LabEditorOps.addJunctionOnWire(_circuit.value, wireId, gridX, gridY, pending)
            if (jPart != null) commitEdit(next)
            finishWiring()
        } else {
            selectWire(wireId)
        }
    }

    /** Undo one dot/point while wiring, or fall back to full undo stack. */
    fun undoWiringPointOrEdit() {
        if (!requireEdit()) return
        if (_pendingWirePin.value != null) {
            if (wiringJunctions.isNotEmpty()) {
                val lastJ = wiringJunctions.removeAt(wiringJunctions.lastIndex)
                val prev = undoStack.undo(_circuit.value)
                if (prev != null) {
                    _circuit.value = prev
                    _canUndo.value = undoStack.canUndo
                    _canRedo.value = undoStack.canRedo
                    rebuildSimulator(resetScope = false, carryState = true)
                } else {
                    commitEdit(LabEditorOps.deletePart(_circuit.value, lastJ), recordUndo = false)
                }
                val nextStart = wiringJunctions.lastOrNull()?.let { PinRef(it, 0) }
                _pendingWirePin.value = nextStart
            } else {
                cancelWiring()
            }
        } else {
            undo()
        }
    }

    fun finishWiring() {
        _pendingWirePin.value = null
        wiringJunctions.clear()
    }

    fun cancelWiring() {
        _pendingWirePin.value = null
        wiringJunctions.clear()
    }

    fun undo() {
        if (!requireEdit()) return
        val prev = undoStack.undo(_circuit.value) ?: return
        _circuit.value = prev
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        _selectedPartId.value = null
        _selectedWireId.value = null
        rebuildSimulator(resetScope = false, carryState = true)
    }

    fun redo() {
        if (!requireEdit()) return
        val next = undoStack.redo(_circuit.value) ?: return
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        _selectedPartId.value = null
        _selectedWireId.value = null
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
        _selectedPartId.value = null
        _selectedWireId.value = null
        _activeProbeHandle.value = null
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
            _scopeConfig.value = cfg.copy(channels = channels, singleTriggered = false, hOffsetDiv = 0f)
            syncLegacyScopeState()
        }
        rebuildSimulator(resetScope = true, carryState = false)
        requestJump(CameraJumpTarget.CIRCUIT)
    }

    fun markSaved(fileName: String, name: String) {
        _currentFileName.value = fileName
        _circuit.value = _circuit.value.copy(name = name)
        _unsaved.value = false
    }

    // ---------- Dual-ended CRO Coaxial Probe controls ----------

    fun beginAttachProbe(channel: Int, isGroundClip: Boolean) {
        val idx = channel.coerceIn(0, 3)
        val cur = _activeProbeHandle.value
        if (cur != null && cur.channel == idx && cur.isGroundClip == isGroundClip) {
            _activeProbeHandle.value = null
        } else {
            _selectedPartId.value = null
            _selectedWireId.value = null
            cancelWiring()
            _activeProbeHandle.value = ProbeHandle(idx, isGroundClip)
        }
    }

    fun cancelAttachProbe() {
        _activeProbeHandle.value = null
    }

    fun toggleScope() {
        val cur = _scopeState.value
        val defaultTarget = _scopeConfig.value.channels.firstOrNull()?.partId
            ?: _selectedPartId.value
            ?: _circuit.value.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }?.id
            ?: _circuit.value.parts.firstOrNull { it.type != "ground" && it.type != "junction" }?.id
        if (_scopeConfig.value.channels[0].partId == null && defaultTarget != null) {
            setScopeTarget(defaultTarget, 0, 0)
        }
        _scopeState.value = cur.copy(visible = !cur.visible)
        requestJump(CameraJumpTarget.SCOPE)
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
        syncLegacyScopeState()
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
        syncLegacyScopeState()
        _scopeTick.value += 1L
    }

    fun setScopeGroundRef(partId: String, pin: Int = 0, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        scopeEngine.clearChannel(idx)
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        list[idx] = list[idx].copy(refPartId = partId, refPin = pin, enabled = true)
        _scopeConfig.value = cfg.copy(channels = list, activeChannel = idx)
        syncLegacyScopeState()
        _scopeTick.value += 1L
    }

    fun cycleScopePin(channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val ch = _scopeConfig.value.channels[idx]
        val part = _circuit.value.parts.firstOrNull { it.id == ch.partId } ?: return
        val pinCount = PartCatalog.get(part.type)?.pins?.size ?: return
        if (pinCount <= 1) return
        setScopeTarget(part.id, (ch.pin + 1) % pinCount, idx)
    }

    fun stepScopeVoltDiv(delta: Int, channel: Int = _scopeConfig.value.activeChannel) {
        val idx = channel.coerceIn(0, 3)
        val cfg = _scopeConfig.value
        val ch = cfg.channels[idx]
        val next = LabScopeEngine.stepValue(LabScopeEngine.VOLT_DIV_STEPS, ch.voltDiv, delta)
        val list = cfg.channels.toMutableList()
        list[idx] = ch.copy(voltDiv = next)
        _scopeConfig.value = cfg.copy(channels = list)
        syncLegacyScopeState()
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
        _scopeConfig.value = cfg.copy(hOffsetDiv = (cfg.hOffsetDiv + deltaDiv).coerceIn(-5f, 5f))
        _scopeTick.value += 1L
    }

    fun stepScopeTimeDiv(delta: Int) {
        val cfg = _scopeConfig.value
        val next = LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, cfg.timeDivSec, delta)
        _scopeConfig.value = cfg.copy(timeDivSec = next)
        syncLegacyScopeState()
        _scopeTick.value += 1L
    }

    fun setScopeScale(timeDivMs: Double? = null, voltDiv: Double? = null) {
        val cfg = _scopeConfig.value
        val list = cfg.channels.toMutableList()
        if (voltDiv != null) {
            val idx = cfg.activeChannel.coerceIn(0, 3)
            list[idx] = list[idx].copy(voltDiv = voltDiv.coerceIn(0.05, 50.0))
        }
        _scopeConfig.value = cfg.copy(
            timeDivSec = (timeDivMs?.div(1000.0) ?: cfg.timeDivSec).coerceIn(1e-6, 0.5),
            channels = list
        )
        syncLegacyScopeState()
        _scopeTick.value += 1L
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

    fun toggleScopeRunStop() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(running = !cfg.running, singleTriggered = false)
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

    fun setTriggerTo50Percent() {
        val cfg = _scopeConfig.value
        val start = scopeEngine.computeWindowStart(cfg) ?: return
        val m = scopeEngine.measureChannel(cfg.triggerChannel, start, cfg.windowSec)
        if (m.sampleCount >= 2) {
            _scopeConfig.value = cfg.copy(triggerLevelV = 0.5 * (m.vMin + m.vMax))
            _scopeTick.value += 1L
        }
    }

    fun forceTrigger() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(running = true, singleTriggered = false)
        _scopeTick.value += 1L
    }

    fun toggleScopeCursors() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(showCursors = !cfg.showCursors)
        _scopeTick.value += 1L
    }

    fun toggleScopeMenu() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(showMenu = !cfg.showMenu)
        _scopeTick.value += 1L
    }

    fun toggleScopeMeasure() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(showMeasure = !cfg.showMeasure)
        _scopeTick.value += 1L
    }

    fun toggleScopeMath() {
        val cfg = _scopeConfig.value
        _scopeConfig.value = cfg.copy(mathEnabled = !cfg.mathEnabled)
        _scopeTick.value += 1L
    }

    fun defaultScopeSetup() {
        val cfg = _scopeConfig.value
        val list = cfg.channels.map { it.copy(voltDiv = 2.0, offsetDiv = 0f) }
        _scopeConfig.value = cfg.copy(
            timeDivSec = 1e-3,
            hOffsetDiv = 0f,
            triggerLevelV = 0.0,
            triggerEdge = TriggerEdge.RISING,
            triggerMode = TriggerMode.AUTO,
            showCursors = false,
            showMeasure = true,
            mathEnabled = false,
            channels = list,
            running = true,
            singleArmed = false,
            singleTriggered = false
        )
        syncLegacyScopeState()
        _scopeTick.value += 1L
    }

    fun autoScaleScope() {
        val cfg = _scopeConfig.value
        val start = scopeEngine.computeWindowStart(cfg) ?: return
        val list = cfg.channels.toMutableList()
        for (i in 0..3) {
            if (!list[i].enabled || list[i].partId == null) continue
            val m = scopeEngine.measureChannel(i, start, cfg.windowSec)
            if (m.sampleCount >= 2 && m.vpp > 1e-4) {
                list[i] = list[i].copy(voltDiv = LabScopeEngine.autoScaleVoltDiv(m.vpp), offsetDiv = 0f)
            }
        }
        _scopeConfig.value = cfg.copy(channels = list, hOffsetDiv = 0f)
        syncLegacyScopeState()
        _scopeTick.value += 1L
    }

    // ---------- On-board Multimeter & Function Generator ----------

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

    // ---------- Top-View Camera Jumps (no 3D skew) ----------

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
