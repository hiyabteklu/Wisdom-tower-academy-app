package com.wisdomtower.academy.ui.lab3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** Turns taps and drags into selection and probe actions. */
class Lab3Editor(
    private val vm: LabViewModel,
    private val controller: Lab2SimController,
    private val viewport: BoardViewport,
    private val density: Float
) {
    var wireStart by mutableStateOf<PinRef?>(null)
        private set
    var bends by mutableStateOf<List<Pair<Int, Int>>>(emptyList())
        private set
    var tipDrag by mutableStateOf<Lab3TipDrag?>(null)
        private set

    fun cancel() {
        wireStart = null
        bends = emptyList()
    }

    fun undo() {
        cancel()
        vm.undo()
    }

    fun tap(hit: Lab3Hit) {
        when (hit) {
            is Lab3Hit.Pin -> {
                vm.clearSelection()
                vm.tapPin(hit.ref)
            }
            is Lab3Hit.Part -> vm.selectPart(hit.id)
            is Lab3Hit.Wire -> vm.selectWire(hit.id)
            is Lab3Hit.Empty -> vm.clearSelection()
        }
    }

    /** The pin the Scope button would probe, if anything is selected. */
    fun selectionPin(): PinRef? {
        vm.selectedPin.value?.let { return it }
        val circuit = vm.circuit.value
        vm.selectedWireId.value?.let { id -> return circuit.wires.firstOrNull { it.id == id }?.from }
        return vm.selectedPartId.value?.let { lab3ProbePin(circuit, it) }
    }

    fun probeSelection() {
        selectionPin()?.let { lab3Probe(controller, it) }
    }

    fun dragStart(start: Offset, hitAt: (Offset) -> Lab3Hit): Lab3Drag? {
        val scope = controller.core.scopeState
        if (!scope.visible) return null
        val circuit = vm.circuit.value
        val channel = scope.channels.firstOrNull { ch ->
            val id = ch.partId
            if (!ch.isConnected || id == null) return@firstOrNull false
            val pos = lab3PinOffset(circuit, viewport, PinRef(id, ch.pin))
            pos != null && (pos - start).getDistance() <= 26f * density
        }?.index ?: return null
        return tipDragger(channel, hitAt)
    }

    private fun tipDragger(channel: Int, hitAt: (Offset) -> Lab3Hit) = object : Lab3Drag {
        override fun move(position: Offset, delta: Offset) {
            tipDrag = Lab3TipDrag(channel, position)
        }

        override fun cancel() {
            tipDrag = null
        }

        override fun end(position: Offset) {
            tipDrag = null
            val circuit = vm.circuit.value
            val target = when (val hit = hitAt(position)) {
                is Lab3Hit.Pin -> hit.ref
                is Lab3Hit.Wire -> circuit.wires.firstOrNull { it.id == hit.id }?.from
                is Lab3Hit.Part -> lab3ProbePin(circuit, hit.id)
                is Lab3Hit.Empty -> null
            }
            controller.mutateScope {
                if (target == null) disconnectProbeTip(channel) else attachProbeTip(channel, target)
            }
        }
    }
}
