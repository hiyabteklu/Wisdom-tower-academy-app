package com.wisdomtower.academy.ui.lab3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.roundToInt

/** Part types that flip state with one tap on the board. */
private val TAP_TOGGLE_TYPES = setOf(
    "spst_switch", "push_switch", "spdt_switch", "dpdt_switch", "logic_in"
)

/**
 * Turns taps, long presses and drags into selection, multi-selection, wiring, moving and probing.
 * Instrument probes are handled in their own z-ordered lead layers so touch follows visibility.
 */
class Lab3Editor(
    private val vm: LabViewModel,
    private val controller: Lab2SimController,
    private val viewport: BoardViewport,
    private val density: Float,
    private val bench: Lab3BenchLayout
) {
    var wireStart by mutableStateOf<PinRef?>(null)
        private set
    var bends by mutableStateOf<List<Pair<Int, Int>>>(emptyList())
        private set
    var tipDrag by mutableStateOf<Lab3TipDrag?>(null)
    var genDrag by mutableStateOf<Lab3GenTipDrag?>(null)
    var meterDrag by mutableStateOf<Lab3MeterDrag?>(null)
    var selectedPartIds by mutableStateOf<Set<String>>(emptySet())
        private set

    fun cancel() {
        wireStart = null
        bends = emptyList()
    }

    fun clearMultiSelect() {
        selectedPartIds = emptySet()
    }

    /** The X button: drops the preview, multi-select, and selection. */
    fun cancelAll() {
        cancel()
        selectedPartIds = emptySet()
        vm.clearSelection()
    }

    fun undo() {
        cancel()
        selectedPartIds = emptySet()
        vm.undo()
    }

    fun isJoint(ref: PinRef?): Boolean =
        ref != null && vm.circuit.value.parts.any { it.id == ref.partId && it.type == NodeBuilder.JUNCTION_TYPE }

    fun delete() {
        if (selectedPartIds.isNotEmpty()) {
            val ids = selectedPartIds
            selectedPartIds = emptySet()
            cancel()
            vm.deleteParts(ids)
            vm.clearSelection()
            return
        }
        val pin = vm.selectedPin.value
        if (pin != null && isJoint(pin)) vm.selectPart(pin.partId)
        cancel()
        vm.deleteSelected()
        vm.clearSelection()
    }

    fun copySelected() {
        val ids = when {
            selectedPartIds.isNotEmpty() -> selectedPartIds
            vm.selectedPartId.value != null -> setOf(vm.selectedPartId.value!!)
            else -> return
        }
        cancel()
        vm.duplicateParts(ids, viewport::findNearestFreeSpot)
    }

    fun resolvePinAt(position: Offset, hitAt: (Offset) -> Lab3Hit): PinRef? {
        val circuit = vm.circuit.value
        return when (val hit = hitAt(position)) {
            is Lab3Hit.Pin -> hit.ref
            is Lab3Hit.Wire -> circuit.wires.firstOrNull { it.id == hit.id }?.from
            is Lab3Hit.Part -> lab3ProbePin(circuit, hit.id)
            is Lab3Hit.Empty -> null
        }
    }

    fun dropScopeSignal(channel: Int, target: PinRef?) {
        controller.mutateScope {
            if (target == null) disconnectProbeTip(channel) else attachProbeTip(channel, target)
        }
    }

    fun dropScopeGround(channel: Int, target: PinRef?) {
        controller.mutateScope {
            if (target == null) disconnectGroundClip(channel) else attachGroundClip(channel, target)
        }
    }

    fun dropGenTip(isSignal: Boolean, target: PinRef?) {
        if (isSignal) bench.genSigPin = target else bench.genGndPin = target
        bench.genRevision++
    }

    fun dropMeterTip(red: Boolean, target: PinRef?) {
        if (red) bench.meterRed = target else bench.meterBlack = target
    }

    fun longPress(hit: Lab3Hit) {
        val id = when (hit) {
            is Lab3Hit.Part -> hit.id
            is Lab3Hit.Pin -> hit.ref.partId
            else -> return
        }
        if (vm.circuit.value.parts.none { it.id == id && it.type != NodeBuilder.JUNCTION_TYPE }) return
        cancel()
        vm.clearSelection()
        selectedPartIds = if (id in selectedPartIds) selectedPartIds - id else selectedPartIds + id
    }

    /** True when [id] is a switch-like part that one tap should flip. */
    private fun isTapToggle(id: String): Boolean =
        vm.circuit.value.parts.any { it.id == id && it.type in TAP_TOGGLE_TYPES }

    /** Flips the part with one tap and keeps it selected so its action bar stays available. */
    private fun toggleByTap(id: String) {
        vm.toggleSelectedOrPart(id)
        vm.selectPart(id)
    }

    fun tap(hit: Lab3Hit) {
        // In multi-select mode, tapping a part toggles it; tapping empty clears.
        if (selectedPartIds.isNotEmpty()) {
            when (hit) {
                is Lab3Hit.Part -> {
                    if (vm.circuit.value.parts.any { it.id == hit.id && it.type != NodeBuilder.JUNCTION_TYPE }) {
                        selectedPartIds = if (hit.id in selectedPartIds) selectedPartIds - hit.id else selectedPartIds + hit.id
                    }
                }
                is Lab3Hit.Pin -> {
                    val id = hit.ref.partId
                    if (vm.circuit.value.parts.any { it.id == id && it.type != NodeBuilder.JUNCTION_TYPE }) {
                        selectedPartIds = if (id in selectedPartIds) selectedPartIds - id else selectedPartIds + id
                    }
                }
                else -> selectedPartIds = emptySet()
            }
            return
        }

        val start = wireStart
        if (start != null) {
            when (hit) {
                is Lab3Hit.Pin -> if (hit.ref == start) cancelAll() else finish(start, hit)
                is Lab3Hit.Wire -> finish(start, hit)
                is Lab3Hit.Empty -> {
                    val bend = hit.gx to hit.gy
                    if (bends.lastOrNull() != bend) bends = bends + bend
                }
                is Lab3Hit.Part -> {
                    cancel()
                    vm.selectPart(hit.id)
                }
            }
            return
        }
        when (hit) {
            is Lab3Hit.Pin -> {
                vm.clearSelection()
                vm.tapPin(hit.ref)
                wireStart = hit.ref
            }
            is Lab3Hit.Part -> {
                // One tap flips a switch, push button or logic input. Other parts are just selected.
                if (isTapToggle(hit.id)) toggleByTap(hit.id) else vm.selectPart(hit.id)
            }
            is Lab3Hit.Wire -> vm.selectWire(hit.id)
            is Lab3Hit.Empty -> vm.clearSelection()
        }
    }

    /** Replays the preview into the ViewModel. Each bend is its own undo step. */
    private fun finish(start: PinRef, end: Lab3Hit) {
        val path = bends
        cancel()
        vm.startWiringFromPin(start)
        for ((x, y) in path) vm.tapEmptyDot(x, y)
        if (end is Lab3Hit.Pin) vm.tapPin(end.ref)
        if (end is Lab3Hit.Wire) vm.tapWire(end.id, end.gx, end.gy)
    }

    /** The pin the Scope button would probe, if anything is selected. */
    fun selectionPin(): PinRef? {
        vm.selectedPin.value?.let { return it }
        val circuit = vm.circuit.value
        vm.selectedWireId.value?.let { id -> return circuit.wires.firstOrNull { it.id == id }?.from }
        return vm.selectedPartId.value?.let { lab3ProbePin(circuit, it) }
    }

    fun probeSelection() {
        val target = selectionPin() ?: return
        cancel()
        lab3Probe(controller, target)
    }

    /** Part bodies drag parts; empty space pans (null). Probes are handled by their own lead layers. */
    fun dragStart(start: Offset, hitAt: (Offset) -> Lab3Hit): Lab3Drag? {
        if (selectedPartIds.isNotEmpty()) return null
        return when (val hit = hitAt(start)) {
            is Lab3Hit.Pin -> partDragger(hit.ref.partId)
            is Lab3Hit.Part -> partDragger(hit.id)
            else -> null
        }
    }

    private fun partDragger(id: String): Lab3Drag? {
        val part = vm.circuit.value.parts.firstOrNull { it.id == id } ?: return null
        val startX = part.x
        val startY = part.y
        return object : Lab3Drag {
            private var total = Offset.Zero
            private var started = false

            override fun move(position: Offset, delta: Offset) {
                total += delta
                val x = startX + (total.x / viewport.cellPx).roundToInt()
                val y = startY + (total.y / viewport.cellPx).roundToInt()
                val now = vm.circuit.value.parts.firstOrNull { it.id == id } ?: return
                if (now.x == x && now.y == y) return
                if (!started) {
                    started = true
                    vm.beginDragSnapshot()
                }
                vm.movePart(id, x, y)
            }

            override fun end(position: Offset) {
                if (started) vm.endDrag()
            }

            override fun cancel() {
                if (started) vm.endDrag()
            }
        }
    }
}
