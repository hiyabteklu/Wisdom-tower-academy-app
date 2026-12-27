package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.sin

/** Linear resistor between nodes n1 and n2. */
class ResistorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val resistance: Double
) : SimDevice {
    private val r = resistance.coerceAtLeast(1e-6)
    private val g = 1.0 / r

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, g)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        return (v1 - v2) * g
    }

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        val dv = v1 - v2
        return dv * dv * g
    }
}

/** 3-terminal potentiometer: pin 0 = top, pin 1 = wiper, pin 2 = bottom. */
class PotentiometerDevice(
    override val partId: String,
    private val nTop: Int,
    private val nWiper: Int,
    private val nBot: Int,
    totalR: Double,
    wiperFrac: Double
) : SimDevice {
    private val rTot = totalR.coerceAtLeast(1.0)
    private val w = wiperFrac.coerceIn(0.01, 0.99)
    private val g1 = 1.0 / (rTot * w)
    private val g2 = 1.0 / (rTot * (1.0 - w))

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nTop, nWiper, g1)
        mna.stampConductance(nWiper, nBot, g2)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val vt = if (nTop > 0) sol[nTop - 1] else 0.0
        val vw = if (nWiper > 0) sol[nWiper - 1] else 0.0
        return (vt - vw) * g1
    }
}

/** Capacitor companion model supporting Backward Euler (default) and Trapezoidal integration. */
class CapacitorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    capacitance: Double
) : SimDevice {
    private val c = capacitance.coerceAtLeast(1e-15)
    private var prevV = 0.0
    private var prevI = 0.0
    private var lastGeq = 0.0
    private var lastIeq = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val safeDt = dt.coerceAtLeast(1e-12)
        if (mna.integration == IntegrationMethod.TRAPEZOIDAL) {
            lastGeq = (2.0 * c) / safeDt
            lastIeq = -(lastGeq * prevV + prevI)
        } else {
            lastGeq = c / safeDt
            lastIeq = -(lastGeq * prevV)
        }
        mna.stampConductance(n1, n2, lastGeq)
        // Equivalent current source points from n2 -> n1 in Norton form for I(n1->n2) = Geq*V + Ieq
        mna.stampCurrent(n1, n2, lastIeq)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        val v = v1 - v2
        val i = lastGeq * v + lastIeq
        prevV = v
        prevI = i
    }

    override fun reset() {
        prevV = 0.0
        prevI = 0.0
        lastGeq = 0.0
        lastIeq = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = prevI

    override fun exportState(): DoubleArray = doubleArrayOf(prevV, prevI)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            prevV = state[0]
            prevI = state[1]
        }
    }
}

/** Inductor companion model with exact branch current unknown for accuracy and stability. */
class InductorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    inductance: Double,
    seriesR: Double = 0.0
) : SimDevice {
    private val l = inductance.coerceAtLeast(1e-12)
    private val rSer = seriesR.coerceAtLeast(0.0)
    private var branch = -1
    private var prevV = 0.0
    private var prevI = 0.0

    override val extraBranches: Int get() = 1

    override fun assignBranches(firstBranch: Int) {
        branch = firstBranch
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val safeDt = dt.coerceAtLeast(1e-12)
        if (n1 > 0) {
            mna.addA(n1, branch, 1.0)
            mna.addA(branch, n1, 1.0)
        }
        if (n2 > 0) {
            mna.addA(n2, branch, -1.0)
            mna.addA(branch, n2, -1.0)
        }
        if (mna.integration == IntegrationMethod.TRAPEZOIDAL) {
            val req = (2.0 * l) / safeDt + rSer
            mna.addA(branch, branch, -req)
            mna.addB(branch, -((2.0 * l) / safeDt * prevI + prevV))
        } else {
            val req = l / safeDt + rSer
            mna.addA(branch, branch, -req)
            mna.addB(branch, -(l / safeDt * prevI))
        }
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        prevV = v1 - v2
        prevI = if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0
    }

    override fun reset() {
        prevV = 0.0
        prevI = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = prevI

    override fun exportState(): DoubleArray = doubleArrayOf(prevV, prevI)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            prevV = state[0]
            prevI = state[1]
        }
    }
}

/** Incandescent bulb: resistive load with thermal glow readout. */
class BulbDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val rCold: Double,
    private val ratedV: Double
) : SimDevice {
    private var rEff = rCold.coerceAtLeast(1.0)
    private var brightness = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, 1.0 / rEff)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        val frac = (abs(v) / ratedV.coerceAtLeast(0.5)).coerceIn(0.0, 2.0)
        brightness = (0.9 * brightness + 0.1 * frac.coerceIn(0.0, 1.0))
        // Filament resistance rises slightly as it heats up
        rEff = rCold.coerceAtLeast(1.0) * (1.0 + 0.8 * brightness)
    }

    override fun reset() {
        rEff = rCold.coerceAtLeast(1.0)
        brightness = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / rEff
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String =
        "${(brightness * 100.0).toInt()}%"

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v * v / rEff
    }

    override fun exportState(): DoubleArray = doubleArrayOf(rEff, brightness)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            rEff = state[0].coerceAtLeast(1.0)
            brightness = state[1].coerceIn(0.0, 1.0)
        }
    }
}

/** Electrical buzzer load with a visible ON/OFF readout above its drive threshold. */
class BuzzerDevice(
    override val partId: String,
    private val n0: Int,
    private val n1: Int,
    private val resistance: Double,
    private val threshold: Double
) : SimDevice {
    private val r = resistance.coerceIn(1.0, 1e6)

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n0, n1, 1.0 / r)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v0 = if (n0 > 0 && n0 <= sol.size) sol[n0 - 1] else 0.0
        val v1 = if (n1 > 0 && n1 <= sol.size) sol[n1 - 1] else 0.0
        return (v0 - v1) / r
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val v0 = if (n0 > 0 && n0 <= sol.size) sol[n0 - 1] else 0.0
        val v1 = if (n1 > 0 && n1 <= sol.size) sol[n1 - 1] else 0.0
        return if (kotlin.math.abs(v0 - v1) >= threshold) "ON" else "OFF"
    }
}

/** Thermal fuse: trips permanently to open circuit (1e12 ohm) if I > rating for > 2 ms. */
class FuseDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val maxCurrent: Double
) : SimDevice {
    private var blown = false
    private var overheatSec = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val r = if (blown) 1e12 else 0.05
        mna.stampConductance(n1, n2, 1.0 / r)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (blown) return
        val i = abs(current(sol, time, dt))
        if (i > maxCurrent) {
            overheatSec += dt
            if (overheatSec >= 0.002) blown = true
        } else {
            overheatSec = (overheatSec - dt * 0.5).coerceAtLeast(0.0)
        }
    }

    override fun reset() {
        blown = false
        overheatSec = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / (if (blown) 1e12 else 0.05)
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (blown) "BLOWN" else "OK"

    override fun exportState(): DoubleArray = doubleArrayOf(if (blown) 1.0 else 0.0, overheatSec)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[1].isFinite()) {
            blown = state[0] >= 0.5
            overheatSec = state[1].coerceAtLeast(0.0)
        }
    }
}

/** Variable resistive sensors (Thermistor NTC, Photoresistor LDR). */
class SensorResistorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    resistance: Double
) : SimDevice {
    private val g = 1.0 / resistance.coerceAtLeast(1.0)
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, g)
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v * g
    }
}

/** Metal-oxide varistor: high resistance below clampV, steep conduction above clampV. */
class VaristorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val clampV: Double
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val v = mna.nodeV(guess, n1) - mna.nodeV(guess, n2)
        if (abs(v) > clampV) {
            mna.stampConductance(n1, n2, 0.1)
            mna.stampCurrent(n2, n1, (if (v > 0) clampV else -clampV) * 0.1)
        } else {
            mna.stampConductance(n1, n2, 1e-7)
        }
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return if (abs(v) > clampV) (v - (if (v > 0) clampV else -clampV)) * 0.1 else v * 1e-7
    }
}

/** Idealized HP-style memristor whose state resistance drifts with charge integral. */
class MemristorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val rOn: Double,
    private val rOff: Double
) : SimDevice {
    private var x = 0.5 // 0 = rOff, 1 = rOn
    private fun rNow(): Double = rOff * (1.0 - x) + rOn * x

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, 1.0 / rNow().coerceAtLeast(1.0))
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val i = current(sol, time, dt)
        x = (x + i * dt * 25.0).coerceIn(0.0, 1.0)
    }

    override fun reset() {
        x = 0.5
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / rNow().coerceAtLeast(1.0)
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = formatEngineering(rNow(), "\u03A9")

    override fun exportState(): DoubleArray = doubleArrayOf(x)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) {
            x = state[0].coerceIn(0.0, 1.0)
        }
    }
}

/** Quartz crystal modeled as a high-Q series RLC equivalent (simplified motional resonance). */
class CrystalDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    freqHz: Double
) : SimDevice {
    private val f = freqHz.coerceAtLeast(100.0)
    private var phase = 0.0
    private val rEff = 40.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        // Conductance peaks gently at resonance frequency representation
        val qFactor = 0.6 + 0.4 * abs(sin(phase))
        mna.stampConductance(n1, n2, qFactor / rEff)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        phase += 2.0 * kotlin.math.PI * f * dt
    }

    override fun reset() {
        phase = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / rEff
    }

    override fun exportState(): DoubleArray = doubleArrayOf(phase)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) {
            phase = state[0]
        }
    }
}

/** Factory helper reading LabPart params safely for passive devices. */
internal fun buildPassiveDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n0 = nodeOf(0)
    val n1 = nodeOf(1)
    return when (part.type) {
        "resistor" -> ResistorDevice(part.id, n0, n1, part.param("r", 1000.0))
        "potentiometer" -> PotentiometerDevice(part.id, n0, n1, nodeOf(2), part.param("r", 10_000.0), part.param("pos", 0.5))
        "capacitor" -> CapacitorDevice(part.id, n0, n1, part.param("c", 1e-6))
        "inductor" -> InductorDevice(part.id, n0, n1, part.param("l", 1e-3), part.param("rs", 0.0))
        "bulb" -> BulbDevice(part.id, n0, n1, part.param("r", 20.0), part.param("v", 5.0))
        "buzzer" -> BuzzerDevice(part.id, n0, n1, part.param("r", 32.0), part.param("v", 2.0))
        "fuse" -> FuseDevice(part.id, n0, n1, part.param("i", 1.0))
        "thermistor" -> {
            val t = part.param("temp", 25.0)
            val r0 = part.param("r", 10_000.0)
            val rNow = r0 * kotlin.math.exp(-0.035 * (t - 25.0))
            SensorResistorDevice(part.id, n0, n1, rNow)
        }
        "photoresistor" -> {
            val light = part.param("light", 0.5).coerceIn(0.01, 1.0)
            val rNow = part.param("rDark", 100_000.0) * (1.0 - 0.98 * light) + 200.0
            SensorResistorDevice(part.id, n0, n1, rNow)
        }
        "varistor" -> VaristorDevice(part.id, n0, n1, part.param("v", 12.0))
        "memristor" -> MemristorDevice(part.id, n0, n1, part.param("rOn", 100.0), part.param("rOff", 10_000.0))
        "crystal" -> CrystalDevice(part.id, n0, n1, part.param("f", 1_000_000.0))
        else -> null
    }
}
