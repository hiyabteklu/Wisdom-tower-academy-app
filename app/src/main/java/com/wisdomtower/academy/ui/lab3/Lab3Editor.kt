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

/**
 * Turns taps and drags into selection, wiring, moving and probing.
 * A wire in progress lives only here; the circuit changes when it reaches a pin or wire.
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
        private set

    var meterDrag by mutableStateOf<Lab3MeterDrag?>(null)
        private set

    fun cancel() {
        wireStart = null
        bends = emptyList()
    }

    /** The X button: drops the preview and the selection. */
    fun cancelAll() {
        cancel()
        vm.clearSelection()
    }

    fun undo() {
        cancel()
        vm.undo()
    }

    fun isJoint(ref: PinRef?): Boolean =
        ref != null && vm.circuit.value.parts.any { it.id == ref.partId && it.type == NodeBuilder.JUNCTION_TYPE }

    fun delete() {
        val pin = vm.selectedPin.value
        if (pin != null && isJoint(pin)) vm.selectPart(pin.partId)
        cancel()
        vm.deleteSelected()
        vm.clearSelection()
    }

    fun tap(hit: Lab3Hit) {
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
            is Lab3Hit.Part -> vm.selectPart(hit.id)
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

    /** A probe tip wins over the part under it; anything else pans (null). */
    fun dragStart(start: Offset, hitAt: (Offset) -> Lab3Hit): Lab3Drag? {
        val scope = controller.core.scopeState
        val circuit = vm.circuit.value
        for (red in listOf(true, false)) {
            val tip = lab3MeterTip(circuit, viewport, bench, red)
            // a hanging probe can be picked up anywhere along its handle
            val grip = tip - Offset(0f, viewport.cellPx * bench.meterZoom * METER_WIDTH_DP * 90f / 885f / BENCH_CELL_DP)
            if (minOf((tip - start).getDistance(), (grip - start).getDistance()) <= 26f * density) {
                return meterDragger(red, hitAt)
            }
        }
        val source = lab3Source(circuit)
        if (source != null) {
            val home = lab3ProbePin(circuit, source.id)?.let { lab3PinOffset(circuit, viewport, it) }
            val tip = if (bench.genDetached || home == null) lab3GenRest(viewport, bench) else home
            if ((tip - start).getDistance() <= 26f * density) return genDragger(home)
        }
        if (scope.visible) {
            for (ch in 0..1) {
                if (!scope.channels[ch].isConnected &&
                    (lab3ScopeRest(viewport, bench, ch) - start).getDistance() <= 26f * density
                ) return tipDragger(ch, hitAt)
            }
            val probe = scope.channels.firstOrNull { ch ->
                val id = ch.partId
                if (!ch.isConnected || id == null) return@firstOrNull false
                val pos = lab3PinOffset(circuit, viewport, PinRef(id, ch.pin))
                pos != null && (pos - start).getDistance() <= 26f * density
            }
            if (probe != null) return tipDragger(probe.index, hitAt)
        }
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

    private fun meterDragger(red: Boolean, hitAt: (Offset) -> Lab3Hit) = object : Lab3Drag {
        override fun move(position: Offset, delta: Offset) {
            meterDrag = Lab3MeterDrag(red, position)
        }

        override fun cancel() {
            meterDrag = null
        }

        override fun end(position: Offset) {
            meterDrag = null
            val circuit = vm.circuit.value
            val target = when (val hit = hitAt(position)) {
                is Lab3Hit.Pin -> hit.ref
                is Lab3Hit.Wire -> circuit.wires.firstOrNull { it.id == hit.id }?.from
                is Lab3Hit.Part -> lab3ProbePin(circuit, hit.id)
                is Lab3Hit.Empty -> null
            }
            if (red) bench.meterRed = target else bench.meterBlack = target
        }
    }

    private fun genDragger(home: Offset?) = object : Lab3Drag {
        override fun move(position: Offset, delta: Offset) {
            tipDrag = Lab3TipDrag(-1, position)
        }

        override fun cancel() {
            tipDrag = null
        }

        override fun end(position: Offset) {
            tipDrag = null
            bench.genDetached = home == null || (home - position).getDistance() > 40f * density
        }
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
