package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs

/**
 * Virtual measurement instruments and annotation nodes.
 * Voltmeter input resistance is 10 Mohm, like a handheld DMM, so it loads a high-impedance node a little
 * (as a real meter does). The probe is a true zero-load voltage readout.
 * Ammeter is a 0.01 ohm series shunt, so it has a tiny burden voltage like a real meter.
 */

class VoltmeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nPos, nNeg, 1e-7) // 10 Mohm input resistance
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        return (vp - vn) * 1e-7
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
    private val rShunt = 0.01
    override val extraBranches: Int get() = 1

    override fun assignBranches(firstBranch: Int) { branch = firstBranch }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        // Shunt resistor as a branch: V(pos) - V(neg) = rShunt * I. The branch current is the reading.
        if (nPos > 0) { mna.addA(nPos, branch, 1.0); mna.addA(branch, nPos, 1.0) }
        if (nNeg > 0) { mna.addA(nNeg, branch, -1.0); mna.addA(branch, nNeg, -1.0) }
        mna.addA(branch, branch, -rShunt)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val i = current(sol, time, dt)
        return i * i * rShunt
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String =
        formatEngineering(current(sol, time, dt), "A")
}

/**
 * Ohmmeter: injects a small 100 microamp test current and shows R = V / I, like a real meter on its range.
 * A reading above 100 Mohm is shown as OL (over-limit). When the circuit under test has its own sources
 * the voltage is meaningless, so a negative or huge voltage is shown as OL. That mirrors a real DMM,
 * which is meant to be used on an unpowered circuit.
 */
class OhmmeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    private val iTest = 100e-6
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampCurrent(nNeg, nPos, iTest)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = iTest

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        val r = (vp - vn) / iTest
        return if (!r.isFinite() || r < -0.001 || r > 1e8) "OL" else formatEngineering(r.coerceAtLeast(0.0), "\u03A9")
    }
}

/**
 * Frequency counter: counts rising crossings of the midpoint of the signal, with 5% hysteresis so noise
 * does not cause false counts. It averages the last 16 periods, and shows "--" if no edge has been seen
 * for more than 50 periods (signal stopped).
 */
class FrequencyMeterDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int
) : SimDevice {
    private var armed = false
    private var low = Double.POSITIVE_INFINITY
    private var high = Double.NEGATIVE_INFINITY
    private var lastCrossing = Double.NaN
    private var periodSum = 0.0
    private var periodCount = 0
    private var lastPeriod = 0.0
    private var lastTime = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nPos, nNeg, 1e-9)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        val value = vp - vn
        lastTime = time
        if (!value.isFinite()) return
        low = minOf(low, value)
        high = maxOf(high, value)
        val span = high - low
        if (span < 1e-6) return
        val mid = (low + high) * 0.5
        val hyst = span * 0.05
        // Schmitt-style: arm below mid - hyst, fire when passing mid + hyst.
        if (value < mid - hyst) armed = true
        if (armed && value > mid + hyst) {
            armed = false
            if (lastCrossing.isFinite()) {
                val period = time - lastCrossing
                if (period > 0.0 && period.isFinite()) {
                    periodSum += period
                    periodCount++
                    lastPeriod = period
                    if (periodCount > 16) {
                        periodSum *= 0.5
                        periodCount = 8
                    }
                }
            }
            lastCrossing = time
        }
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        if (periodCount == 0 || periodSum <= 0.0) return "--"
        if (lastCrossing.isFinite() && lastPeriod > 0.0 && (time - lastCrossing) > 50.0 * lastPeriod) return "--"
        return formatEngineering(periodCount / periodSum, "Hz")
    }

    override fun reset() {
        armed = false
        low = Double.POSITIVE_INFINITY
        high = Double.NEGATIVE_INFINITY
        lastCrossing = Double.NaN
        periodSum = 0.0
        periodCount = 0
        lastPeriod = 0.0
        lastTime = 0.0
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
    "frequency_meter" -> FrequencyMeterDevice(part.id, nodeOf(0), nodeOf(1))
    "probe" -> ProbeDevice(part.id, nodeOf(0))
    "text_label" -> NoOpDevice(part.id, part.label)
    "ground", "junction" -> NoOpDevice(part.id)
    else -> null
}
