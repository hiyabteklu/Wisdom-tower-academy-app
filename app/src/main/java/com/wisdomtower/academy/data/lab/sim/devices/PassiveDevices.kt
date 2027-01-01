package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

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
    private val w = wiperFrac.coerceIn(0.001, 0.999)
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
    capacitance: Double,
    private val esr: Double = 0.0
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

/**
 * Incandescent bulb. Tungsten resistance rises roughly linearly with filament temperature, so a
 * cold filament draws a large inrush current (about 10x the hot current) that falls as it heats.
 * R(T) = R_cold * (1 + alpha * (T - 293)), with alpha about 4.5e-3 per kelvin and a hot
 * temperature near 2800 K at rated voltage. The thermal state follows P_in = P_loss with a
 * time constant of a few tens of milliseconds, so the inrush is visible on a scope.
 */
class BulbDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val rCold: Double,
    private val ratedV: Double
) : SimDevice {
    private val r0 = rCold.coerceAtLeast(0.1)
    private val vRated = ratedV.coerceAtLeast(0.5)
    private val tAmb = 293.0
    private val alpha = 4.5e-3
    private val tMax = 2800.0
    // Steady-state hot resistance at rated voltage.
    private val rHotRated = r0 * (1.0 + alpha * (tMax - tAmb))
    private val pRated = vRated * vRated / rHotRated
    // Radiated power ~ k * (T^4 - Tamb^4); choose k so rated power balances at tMax.
    private val kRad = pRated / (tMax.pow(4) - tAmb.pow(4))
    private val heatCapacity = 2e-3 // J/K, gives a time constant of tens of milliseconds
    private var temp = tAmb
    private var rEff = r0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, 1.0 / rEff)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        val pIn = v * v / rEff
        val pOut = kRad * (temp.pow(4) - tAmb.pow(4))
        temp = (temp + (pIn - pOut) * dt / heatCapacity).coerceIn(tAmb, 3600.0)
        rEff = r0 * (1.0 + alpha * (temp - tAmb))
    }

    override fun reset() {
        temp = tAmb
        rEff = r0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / rEff
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val frac = ((temp - tAmb) / (tMax - tAmb)).coerceIn(0.0, 1.0)
        return "${(frac * 100.0).toInt()}%"
    }

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v * v / rEff
    }

    override fun exportState(): DoubleArray = doubleArrayOf(temp, rEff)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            temp = state[0].coerceIn(tAmb, 3600.0)
            rEff = state[1].coerceAtLeast(0.1)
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

/**
 * Thermal fuse with an I^2 t characteristic. Heat accumulates as I^2 * dt and the element melts when
 * the accumulated energy passes the fuse's I^2 t rating. A fuse carrying its rated current
 * indefinitely never opens, a 2x overload opens in a fraction of a second, and a short circuit
 * opens almost instantly. Once blown it is a permanent open circuit.
 */
class FuseDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val maxCurrent: Double
) : SimDevice {
    private val iRated = maxCurrent.coerceAtLeast(1e-3)
    // Melting energy: a 2x overload melts in about 0.1 s.
    private val i2tMelt = (2.0 * iRated).pow(2) * 0.1 - iRated * iRated * 0.1
    private var blown = false
    private var heat = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val r = if (blown) 1e12 else 0.02
        mna.stampConductance(n1, n2, 1.0 / r)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (blown) return
        val i = abs(current(sol, time, dt))
        // Energy above the rated-current dissipation accumulates; below it, the element cools.
        heat = (heat + (i * i - iRated * iRated) * dt).coerceAtLeast(0.0)
        if (heat >= i2tMelt) blown = true
    }

    override fun reset() {
        blown = false
        heat = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v / (if (blown) 1e12 else 0.02)
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (blown) "BLOWN" else "OK"

    override fun exportState(): DoubleArray = doubleArrayOf(if (blown) 1.0 else 0.0, heat)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[1].isFinite()) {
            blown = state[0] >= 0.5
            heat = state[1].coerceAtLeast(0.0)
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
    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v * v * g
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
            // NTC beta model: R(T) = R25 * exp(B * (1/T - 1/T25)), B = 3950 K typical.
            val tK = part.param("temp", 25.0) + 273.15
            val r25 = part.param("r", 10_000.0)
            val beta = part.param("beta", 3950.0)
            val rNow = r25 * exp(beta * (1.0 / tK - 1.0 / 298.15))
            SensorResistorDevice(part.id, n0, n1, rNow)
        }
        "photoresistor" -> {
            // LDR power law: R = R10 * (10 lux / E)^gamma, gamma about 0.7. light is 0..1 of 1000 lux.
            val lux = (part.param("light", 0.5).coerceIn(0.0, 1.0) * 1000.0).coerceAtLeast(0.1)
            val rDark = part.param("rDark", 100_000.0)
            val r10 = part.param("r10", 10_000.0)
            val rNow = (r10 * (10.0 / lux).pow(0.7)).coerceIn(150.0, rDark)
            SensorResistorDevice(part.id, n0, n1, rNow)
        }
        "varistor" -> RealVaristorDevice(part.id, n0, n1, part.param("v", 12.0))
        "memristor" -> MemristorDevice(part.id, n0, n1, part.param("rOn", 100.0), part.param("rOff", 10_000.0))
        "crystal" -> RealCrystalDevice(part.id, n0, n1, part.param("f", 1_000_000.0))
        else -> null
    }
}
