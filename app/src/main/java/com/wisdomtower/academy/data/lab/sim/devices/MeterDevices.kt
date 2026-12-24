package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice

/**
 * Virtual measurement instruments and annotation nodes.
 * Voltmeter & Probe are very high impedance (10 Mohm / 0 S) so they do not disturb real circuits.
 * Ammeter is a low-resistance shunt (1e-3 ohm) measuring series current cleanly.
 */

class VoltmeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nPos, nNeg, 1e-8)
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        return formatEngineering(vp - vn, "V")
    }
}

class AmmeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1

    override fun assignBranches(firstBranch: Int) { branch = firstBranch }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        // Ideal 0 V voltage source measures exact current through this branch.
        mna.stampVoltageSource(nPos, nNeg, branch, 0.0)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String =
        formatEngineering(current(sol, time, dt), "A")
}

/** Ohmmeter injects a tiny 1 mA test current and displays R = V / I. */
class OhmmeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    private val iTest = 1e-3
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampCurrent(nNeg, nPos, iTest)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = iTest

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        val r = (vp - vn) / iTest
        return if (r < 0.0 || r > 1e8 || !r.isFinite()) "OL" else formatEngineering(r, "\u03A9")
    }
}

class ProbeDevice(
    override val partId: String,
    private val n: Int
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {}

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val v = if (n > 0 && n <= sol.size) sol[n - 1] else 0.0
        return formatEngineering(v, "V")
    }
}

class NoOpDevice(
    override val partId: String,
    private val labelText: String = ""
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {}
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String? =
        labelText.ifEmpty { null }
}

internal fun buildMeterDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? = when (part.type) {
    "voltmeter" -> VoltmeterDevice(part.id, nodeOf(0), nodeOf(1))
    "ammeter" -> AmmeterDevice(part.id, nodeOf(0), nodeOf(1))
    "ohmmeter" -> OhmmeterDevice(part.id, nodeOf(0), nodeOf(1))
    "probe" -> ProbeDevice(part.id, nodeOf(0))
    "text_label" -> NoOpDevice(part.id, part.label)
    "ground", "junction" -> NoOpDevice(part.id)
    else -> null
}
