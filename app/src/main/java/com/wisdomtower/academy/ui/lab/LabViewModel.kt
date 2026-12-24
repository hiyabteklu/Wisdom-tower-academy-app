package com.wisdomtower.academy.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.PartCatalog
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

/**
 * Holds the active Virtual Lab circuit across rotation and runs [Simulator] on [Dispatchers.Default],
 * publishing UI snapshots at ~30 fps. Stops cleanly on pause/background/exit.
 */
class LabViewModel : ViewModel() {
    private val undoStack = LabUndoStack(60)
    private var simJob: Job? = null
    private var simulator: Simulator? = null
    private var dragWasRunning = false
    private val scopeBuffers = Array(4) { ArrayDeque<ScopeSample>(2500) }
    private var scopeSkip = 0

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
        scopeBuffers.forEach { buffer -> synchronized(buffer) { buffer.clear() } }
        scopeSkip = 0
        // A rebuilt solver starts a fresh timeline; never leave stale scope samples on screen.
        updateScopeSnapshot()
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

                var ok = true
                if (_scopeState.value.visible) {
                    // Sample inside the solver loop to preserve waveform detail at fast time steps.
                    var done = 0
                    while (ok && done < steps) {
                        ok = sim.step(1)
                        if (ok) recordScopeSample(sim, dt)
                        done++
                    }
                    updateScopeSnapshot()
                } else {
                    ok = sim.step(steps)
                }
                val snap = sim.snapshot(running = ok && _running.value)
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
        scopeBuffers.forEach { buffer -> synchronized(buffer) { buffer.clear() } }
        scopeSkip = 0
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
        if (next == _circuit.value) return
        // Position-only updates are cheap while the finger is moving. Rebuild the
        // electrical solver once, when the drag ends, instead of once per frame.
        if (recordUndo) undoStack.push(_circuit.value)
        _circuit.value = next
        _unsaved.value = true
        if (recordUndo) {
            _canUndo.value = undoStack.canUndo
            _canRedo.value = undoStack.canRedo
        }
    }

    fun beginDragSnapshot() {
        dragWasRunning = _running.value
        if (dragWasRunning) pause()
        undoStack.push(_circuit.value)
        _canUndo.value = undoStack.canUndo
        _canRedo.value = undoStack.canRedo
    }

    fun endDrag() {
        // Moving a symbol does not change circuit topology or electrical parameters.
        // Keep the same solver instance so simulation time, reactive state and scope traces survive.
        if (dragWasRunning) {
            dragWasRunning = false
            start()
        }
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
        val defaultTarget = cur.traces.firstOrNull()?.targetPartId
            ?: _selectedPartId.value
            ?: _circuit.value.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }?.id
            ?: _circuit.value.parts.firstOrNull { it.type != "ground" && it.type != "junction" }?.id
        val traces = cur.traces.toMutableList()
        if (traces[0].targetPartId == null && defaultTarget != null) {
            traces[0] = traces[0].copy(targetPartId = defaultTarget)
        }
        _scopeState.value = cur.copy(visible = !cur.visible, traces = traces)
    }

    fun selectScopeChannel(channel: Int) {
        _scopeState.value = _scopeState.value.copy(activeChannel = channel.coerceIn(0, 3))
    }

    fun setScopeTarget(partId: String, pin: Int = 0, channel: Int = _scopeState.value.activeChannel) {
        val index = channel.coerceIn(0, 3)
        synchronized(scopeBuffers[index]) { scopeBuffers[index].clear() }
        scopeSkip = 0
        val traces = _scopeState.value.traces.toMutableList()
        traces[index] = traces[index].copy(targetPartId = partId, targetPin = pin, samples = emptyList())
        _scopeState.value = _scopeState.value.copy(traces = traces, activeChannel = index)
    }

    fun cycleScopePin(channel: Int = _scopeState.value.activeChannel) {
        val index = channel.coerceIn(0, 3)
        val trace = _scopeState.value.traces[index]
        val part = _circuit.value.parts.firstOrNull { it.id == trace.targetPartId } ?: return
        val pinCount = PartCatalog.get(part.type)?.pins?.size ?: return
        if (pinCount <= 1) return
        val nextPin = (trace.targetPin + 1) % pinCount
        setScopeTarget(part.id, nextPin, index)
    }

    fun setScopeScale(timeDivMs: Double? = null, voltDiv: Double? = null) {
        if (timeDivMs != null) {
            scopeBuffers.forEach { buffer -> synchronized(buffer) { buffer.clear() } }
            scopeSkip = 0
        }
        val current = _scopeState.value
        val traces = if (voltDiv != null) {
            current.traces.toMutableList().also { list ->
                val index = current.activeChannel.coerceIn(0, 3)
                list[index] = list[index].copy(voltDiv = voltDiv.coerceIn(0.1, 100.0))
            }
        } else current.traces
        _scopeState.value = current.copy(
            timeDivMs = (timeDivMs ?: current.timeDivMs).coerceIn(0.05, 500.0),
            traces = traces
        )
        updateScopeSnapshot()
    }

    /** Keep a useful number of samples across the six visible horizontal divisions. */
    private fun scopeStride(dt: Double): Int =
        kotlin.math.ceil(_scopeState.value.timeDivMs * 6e-3 / dt / 1200.0).toInt().coerceAtLeast(1)

    private fun recordScopeSample(sim: Simulator, dt: Double) {
        if (++scopeSkip < scopeStride(dt)) return
        scopeSkip = 0
        val scope = _scopeState.value
        scope.traces.forEachIndexed { index, trace ->
            val targetId = trace.targetPartId ?: return@forEachIndexed
            val value = sim.pinVoltage(targetId, trace.targetPin)
            if (!value.isFinite()) return@forEachIndexed
            val buffer = scopeBuffers[index]
            synchronized(buffer) {
                buffer.addLast(ScopeSample(sim.timeSec, value))
                val windowSec = scope.timeDivMs * 6e-3
                while (buffer.size > 2500 ||
                    (buffer.isNotEmpty() && sim.timeSec - buffer.first().timeSec > windowSec * 2.0)
                ) {
                    buffer.removeFirst()
                }
            }
        }
    }

    /** Publish synchronized time windows for all four scope channels. */
    private fun updateScopeSnapshot() {
        val scope = _scopeState.value
        val windowSec = scope.timeDivMs * 6e-3
        val allBuffers = scopeBuffers.map { buffer -> synchronized(buffer) { buffer.toList() } }
        val endTime = allBuffers.mapNotNull { it.lastOrNull()?.timeSec }.maxOrNull()
        val startTime = endTime?.minus(windowSec)
        val traces = scope.traces.mapIndexed { index, trace ->
            val all = allBuffers[index]
            val shown = if (startTime == null) emptyList() else all.filter {
                it.timeSec >= startTime && it.timeSec <= (endTime ?: it.timeSec)
            }
            trace.copy(samples = shown)
        }
        _scopeState.value = scope.copy(traces = traces)
    }

    override fun onCleared() {
        pause()
        super.onCleared()
    }
}
