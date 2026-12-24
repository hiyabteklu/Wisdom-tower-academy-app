package com.wisdomtower.academy.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabUndoStack
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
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

data class LabScopeState(
    val visible: Boolean = false,
    val targetPartId: String? = null,
    val targetPin: Int = 0,
    val timeDivMs: Double = 5.0,
    val voltDiv: Double = 2.0,
    val samples: List<ScopeSample> = emptyList()
)

/**
 * Holds the active Virtual Lab circuit across rotation and runs [Simulator] on [Dispatchers.Default],
 * publishing UI snapshots at ~30 fps. Stops cleanly on pause/background/exit.
 */
class LabViewModel : ViewModel() {
    private val undoStack = LabUndoStack(60)
    private var simJob: Job? = null
    private var simulator: Simulator? = null
    private val scopeBuffer = ArrayDeque<ScopeSample>(320)

    private val _circuit = MutableStateFlow(LabExperiments.all[1].build()) // Start with Voltage Divider (Exp 2)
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

    private val _powerPulseTick = MutableStateFlow(0)
    val powerPulseTick: StateFlow<Int> = _powerPulseTick.asStateFlow()

    init {
        rebuildSimulator(resetScope = true)
    }

    private fun commitEdit(next: LabCircuit, recordUndo: Boolean = true) {
        if (next == _circuit.value) return
        if (recordUndo) undoStack.push(_circuit.value)
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        rebuildSimulator(resetScope = false)
    }

    private fun rebuildSimulator(resetScope: Boolean) {
        val wasRunning = _running.value
        val sim = Simulator(_circuit.value)
        simulator = sim
        if (resetScope) {
            scopeBuffer.clear()
            updateScopeSnapshot()
        }
        _snapshot.value = sim.snapshot(running = wasRunning)
    }

    fun toggleRun() {
        if (_running.value) pause() else start()
    }

    fun start() {
        if (_running.value) return
        if (simulator == null) rebuildSimulator(resetScope = false)
        _running.value = true
        _powerPulseTick.value += 1
        simJob?.cancel()
        simJob = viewModelScope.launch(Dispatchers.Default) {
            val frameMs = 33L // ~30 fps snapshot publish
            while (isActive && _running.value) {
                val sim = simulator ?: break
                val settings = _circuit.value.settings
                val dt = settings.timeStepSec.coerceIn(1e-9, 0.05)
                val targetAdvanceSec = (frameMs / 1000.0) * settings.simSpeed.coerceIn(0.1, 10.0) * 0.05
                val steps = (targetAdvanceSec / dt).toInt().coerceIn(1, 250)

                val ok = sim.step(steps)
                val snap = sim.snapshot(running = ok && _running.value)
                recordScopeSample(sim, snap)
                _snapshot.value = snap
                if (!ok) {
                    _running.value = false
                    break
                }
                delay(frameMs)
            }
        }
    }

    fun pause() {
        _running.value = false
        simJob?.cancel()
        simJob = null
        simulator?.let { _snapshot.value = it.snapshot(running = false) }
    }

    fun reset() {
        pause()
        scopeBuffer.clear()
        simulator?.reset()
        simulator?.let { _snapshot.value = it.snapshot(running = false) }
        updateScopeSnapshot()
    }

    fun addPart(type: String, gridX: Int, gridY: Int) {
        val (next, added) = LabEditorOps.addPart(_circuit.value, type, gridX, gridY)
        commitEdit(next)
        _selectedPartId.value = added.id
        _selectedWireId.value = null
        _pendingWirePin.value = null
    }

    fun movePart(partId: String, newX: Int, newY: Int, recordUndo: Boolean = false) {
        val next = LabEditorOps.movePart(_circuit.value, partId, newX, newY)
        commitEdit(next, recordUndo = recordUndo)
    }

    fun beginDragSnapshot() {
        undoStack.push(_circuit.value)
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
    }

    fun rotateSelected() {
        val id = _selectedPartId.value ?: return
        commitEdit(LabEditorOps.rotatePart(_circuit.value, id, 90))
    }

    fun duplicateSelected() {
        val id = _selectedPartId.value ?: return
        val (next, copy) = LabEditorOps.duplicatePart(_circuit.value, id)
        if (copy != null) {
            commitEdit(next)
            _selectedPartId.value = copy.id
        }
    }

    fun deleteSelected() {
        val partId = _selectedPartId.value
        val wireId = _selectedWireId.value
        when {
            partId != null -> {
                commitEdit(LabEditorOps.deletePart(_circuit.value, partId))
                _selectedPartId.value = null
            }
            wireId != null -> {
                commitEdit(LabEditorOps.deleteWire(_circuit.value, wireId))
                _selectedWireId.value = null
            }
        }
    }

    fun toggleSelectedOrPart(partId: String) {
        commitEdit(LabEditorOps.togglePart(_circuit.value, partId))
    }

    fun updateParam(partId: String, key: String, value: Double) {
        commitEdit(LabEditorOps.updateParam(_circuit.value, partId, key, value))
    }

    fun updateLabel(partId: String, label: String) {
        commitEdit(LabEditorOps.updateLabel(_circuit.value, partId, label))
    }

    fun updateSettings(settings: LabSettings) {
        commitEdit(LabEditorOps.updateSettings(_circuit.value, settings))
    }

    fun selectPart(partId: String?) {
        _selectedPartId.value = partId
        if (partId != null) _selectedWireId.value = null
        _pendingWirePin.value = null
    }

    fun selectWire(wireId: String?) {
        _selectedWireId.value = wireId
        if (wireId != null) _selectedPartId.value = null
    }

    fun tapPin(ref: PinRef) {
        val start = _pendingWirePin.value
        if (start == null) {
            _pendingWirePin.value = ref
            _selectedPartId.value = null
            _selectedWireId.value = null
        } else if (start == ref) {
            _pendingWirePin.value = null
        } else {
            commitEdit(LabEditorOps.addWire(_circuit.value, start, ref))
            _pendingWirePin.value = null
        }
    }

    fun tapWire(wireId: String, gridX: Int, gridY: Int) {
        val pending = _pendingWirePin.value
        if (pending != null) {
            val (next, jPart) = LabEditorOps.addJunctionOnWire(_circuit.value, wireId, gridX, gridY, pending)
            if (jPart != null) commitEdit(next)
            _pendingWirePin.value = null
        } else {
            selectWire(wireId)
        }
    }

    fun cancelWiring() {
        _pendingWirePin.value = null
    }

    fun undo() {
        val prev = undoStack.undo(_circuit.value) ?: return
        _circuit.value = prev
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        _selectedPartId.value = null
        _selectedWireId.value = null
        rebuildSimulator(resetScope = false)
    }

    fun redo() {
        val next = undoStack.redo(_circuit.value) ?: return
        _circuit.value = next
        _unsaved.value = true
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
        _selectedPartId.value = null
        _selectedWireId.value = null
        rebuildSimulator(resetScope = false)
    }

    fun loadCircuit(newCircuit: LabCircuit, fileName: String? = null) {
        pause()
        undoStack.clear()
        _circuit.value = newCircuit
        _currentFileName.value = fileName
        _unsaved.value = false
        _canUndo.value = false
        _canRedo.value = false
        _selectedPartId.value = null
        _selectedWireId.value = null
        _pendingWirePin.value = null
        rebuildSimulator(resetScope = true)
    }

    fun markSaved(fileName: String, name: String) {
        _currentFileName.value = fileName
        _circuit.value = _circuit.value.copy(name = name)
        _unsaved.value = false
    }

    fun toggleScope() {
        val cur = _scopeState.value
        val defaultTarget = cur.targetPartId
            ?: _selectedPartId.value
            ?: _circuit.value.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }?.id
            ?: _circuit.value.parts.firstOrNull { it.type != "ground" && it.type != "junction" }?.id
        _scopeState.value = cur.copy(visible = !cur.visible, targetPartId = defaultTarget)
    }

    fun setScopeTarget(partId: String, pin: Int = 0) {
        scopeBuffer.clear()
        _scopeState.value = _scopeState.value.copy(targetPartId = partId, targetPin = pin, samples = emptyList())
    }

    fun setScopeScale(timeDivMs: Double? = null, voltDiv: Double? = null) {
        _scopeState.value = _scopeState.value.copy(
            timeDivMs = (timeDivMs ?: _scopeState.value.timeDivMs).coerceIn(0.05, 500.0),
            voltDiv = (voltDiv ?: _scopeState.value.voltDiv).coerceIn(0.1, 100.0)
        )
    }

    private fun recordScopeSample(sim: Simulator, snap: LabSnapshot) {
        val scope = _scopeState.value
        val targetId = scope.targetPartId ?: return
        val valNow = sim.pinVoltage(targetId, scope.targetPin)
        if (!valNow.isFinite()) return
        if (scopeBuffer.size >= 240) scopeBuffer.removeFirst()
        scopeBuffer.addLast(ScopeSample(snap.timeSec, valNow))
        if (scope.visible) updateScopeSnapshot()
    }

    private fun updateScopeSnapshot() {
        _scopeState.value = _scopeState.value.copy(samples = scopeBuffer.toList())
    }

    override fun onCleared() {
        pause()
        super.onCleared()
    }
}
