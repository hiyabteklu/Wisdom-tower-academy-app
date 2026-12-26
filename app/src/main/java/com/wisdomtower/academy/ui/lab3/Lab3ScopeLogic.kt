package com.wisdomtower.academy.ui.lab3

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab2.Lab2ProbePreset
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.abs
import kotlin.math.max

fun lab3Presets(exp: LabExperiment): List<Lab2ProbePreset> = exp.defaultProbes.map {
    Lab2ProbePreset(it.channel, it.partId, it.pin, it.voltDiv, it.refPartId, it.refPin)
}

/** Time/div that shows about three cycles of the fastest source, or null for DC circuits. */
private fun lab3TimeDiv(circuit: LabCircuit): Double? {
    val period = Simulator(circuit).shortestSourcePeriodSec() ?: return null
    val steps = LabScopeEngine.TIME_DIV_STEPS
    return steps.firstOrNull { it >= period * 0.3 } ?: steps.last()
}

/** Loads a circuit, using the matching example's probes when there is one. */
fun lab3Load(controller: Lab2SimController, circuit: LabCircuit) {
    val exp = LabExperiments.all.firstOrNull { it.build().name == circuit.name }
    if (exp != null) {
        controller.loadCircuit(circuit, exp.defaultTimeDivSec, lab3Presets(exp))
    } else {
        controller.loadCircuit(circuit, lab3TimeDiv(circuit), emptyList())
    }
}

/** The pin a part is probed on: an output-like pin, else the first. */
fun lab3ProbePin(circuit: LabCircuit, partId: String): PinRef? {
    val part = circuit.parts.firstOrNull { it.id == partId } ?: return null
    val def = PartCatalog.get(part.type) ?: return null
    val pin = def.pins.firstOrNull { it.name.uppercase() in setOf("OUT", "VOUT", "VO", "Q", "+", "P") }
        ?: def.pins.firstOrNull() ?: return null
    return PinRef(part.id, pin.index)
}

/** Probes [ref] on the channel already there, else a free channel, else the active one. */
fun lab3Probe(controller: Lab2SimController, ref: PinRef) {
    controller.mutateScope {
        val channels = scopeState.channels
        val here = channels.indexOfFirst { it.isConnected && it.partId == ref.partId && it.pin == ref.pin }
        if (here >= 0) {
            selectChannel(here)
            setScopeVisible(true)
        } else {
            val free = channels.indexOfFirst { !it.isConnected }
            attachProbeTip(if (free >= 0) free else scopeState.activeChannel, ref)
        }
    }
}

private fun voltStepIndex(value: Double): Int {
    val steps = LabScopeEngine.VOLT_DIV_STEPS
    var best = 0
    for (i in steps.indices) if (abs(steps[i] - value) < abs(steps[best] - value)) best = i
    return best
}

/**
 * One shared volts/div for all connected channels, so their sizes compare honestly.
 * With [force] false it only acts when a trace would leave the screen.
 * Returns false while there is not yet enough signal.
 */
fun lab3AutoScale(controller: Lab2SimController, force: Boolean): Boolean {
    val core = controller.core
    val state = core.scopeState
    val connected = state.channels.filter { it.isConnected }
    if (connected.isEmpty()) return false
    val window = state.windowSec
    var peak = 0.0
    for (ch in connected) {
        val buf = core.scopeEngine.buffers[ch.index]
        if (buf.size < 2 || buf.latestTime() - buf.oldestTime() < window * 0.33) return false
        val start = max(0.0, buf.latestTime() - window)
        val m = core.scopeEngine.measureChannel(ch.index, start, window, ch.coupling, ch.inverted)
        peak = max(peak, max(abs(m.vMin), abs(m.vMax)))
    }
    if (!force && peak <= 4.0 * connected.minOf { it.voltDiv }) return true
    val steps = LabScopeEngine.VOLT_DIV_STEPS
    val target = voltStepIndex(steps.firstOrNull { it >= peak / 3.5 } ?: steps.last())
    if (connected.any { voltStepIndex(it.voltDiv) != target }) {
        controller.mutateScope {
            connected.forEach { stepVoltDiv(it.index, target - voltStepIndex(it.voltDiv)) }
        }
    }
    return true
}
