package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

// Closed switch contact resistance about 10 milliohm, open about 1e12 ohm.
private const val R_ON = 1e-2
private const val R_OFF = 1e12
private const val G_ON = 1.0 / R_ON
private const val G_OFF = 1.0 / R_OFF

/** Safe exponential helper preventing overflow during Newton-Raphson iterations. */
internal fun safeExp(x: Double): Double = exp(x.coerceIn(-40.0, 38.0))

/** SPICE-style PN junction voltage limiter to keep Newton-Raphson convergent. */
internal fun limitPnVoltage(vNew: Double, vOld: Double, nVt: Double, vCrit: Double): Double {
    if (vNew > vCrit && abs(vNew - vOld) > 2.0 * nVt) {
        return if (vOld > 0.0) {
            val arg = 1.0 + (vNew - vOld) / nVt
            if (arg > 0.0) vOld + nVt * ln(arg) else vCrit
        } else {
            nVt * ln((vNew / nVt).coerceAtLeast(1e-6))
        }
    }
    return vNew.coerceIn(-100.0, vCrit + 4.0 * nVt)
}

/** SPST / push switch: 10 milliohm closed, 1e12 ohm open. */
class SwitchDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val closed: Boolean
) : SimDevice {
    private val g = if (closed) G_ON else G_OFF
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, g)
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return v * g
    }
}

/** SPDT switch: pin 0 = common, pin 1 = throw A, pin 2 = throw B. */
class SpdtSwitchDevice(
    override val partId: String,
    private val nCom: Int,
    private val nA: Int,
    private val nB: Int,
    private val posB: Boolean
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nCom, nA, if (posB) G_OFF else G_ON)
        mna.stampConductance(nCom, nB, if (posB) G_ON else G_OFF)
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val active = if (posB) nB else nA
        val v = (if (nCom > 0) sol[nCom - 1] else 0.0) - (if (active > 0) sol[active - 1] else 0.0)
        return v * G_ON
    }
}

/** DPDT switch: two ganged SPDT throws (0,1,2) and (3,4,5). */
class DpdtSwitchDevice(
    override val partId: String,
    private val nC1: Int, private val nA1: Int, private val nB1: Int,
    private val nC2: Int, private val nA2: Int, private val nB2: Int,
    private val posB: Boolean
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nC1, nA1, if (posB) G_OFF else G_ON)
        mna.stampConductance(nC1, nB1, if (posB) G_ON else G_OFF)
        mna.stampConductance(nC2, nA2, if (posB) G_OFF else G_ON)
        mna.stampConductance(nC2, nB2, if (posB) G_ON else G_OFF)
    }
}

/**
 * Shockley diode with optional reverse Zener breakdown and voltage limiting for Newton-Raphson.
 * Handles Silicon Diode, LED, Schottky, Zener, Photodiode, and Varactor.
 * A small bulk series resistance is folded into the conductance clamp, so a heavily forward-driven
 * diode shows the real slope of I versus V instead of an ideal exponential.
 */
class DiodeDevice(
    override val partId: String,
    private val nAnode: Int,
    private val nCathode: Int,
    private val isSat: Double = 1e-12,
    private val emissionN: Double = 1.0,
    private val zenerV: Double = 0.0,
    private val photoCurrent: Double = 0.0,
    private val rSeries: Double = 0.0
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val vt = 0.02585
    private val nVt = emissionN * vt
    private val vCrit = nVt * ln(nVt / (1.41421356 * isSat)).coerceAtLeast(0.4)
    private var lastI = 0.0
    // Breakdown knee chosen so the reverse current is 5 mA at exactly zenerV.
    private val vBreak = if (zenerV > 0.0) zenerV - vt * 1.4 * ln(0.005 / isSat) else 0.0
    // Forward clamp must sit above the knee, or high-n LEDs never conduct.
    private val vMax = maxOf(2.5, vCrit + 4.0 * nVt)
    private val gMax = if (rSeries > 0.0) 1.0 / rSeries else 1e3

    private fun eval(vd: Double): Pair<Double, Double> {
        val vClamped = vd.coerceIn(-120.0, vMax)
        val eFwd = exp((vClamped / nVt).coerceIn(-40.0, 80.0))
        var id = isSat * (eFwd - 1.0) - photoCurrent
        var gd = (isSat * eFwd / nVt).coerceAtLeast(1e-12)
        if (zenerV > 0.0 && vClamped < -vBreak + 0.5) {
            val eRev = safeExp((-vClamped - vBreak) / (vt * 1.4))
            id -= isSat * (eRev - 1.0)
            gd += isSat * eRev / (vt * 1.4)
        }
        if (rSeries > 0.0) {
            // Series resistance: the junction sees less voltage, so I is limited to about (V - Vj) / Rs.
            // Use the equivalent conductance of the junction in series with Rs.
            val gEff = gd / (1.0 + gd * rSeries)
            val iEff = id / (1.0 + gd * rSeries)
            return Pair(iEff, gEff)
        }
        if (gd > gMax) gd = gMax
        return Pair(id, gd)
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vd = mna.nodeV(guess, nAnode) - mna.nodeV(guess, nCathode)
        val (id, gd) = eval(vd)
        mna.stampNonlinearBranch(nAnode, nCathode, id, gd, vd)
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) {
        val vOld = (if (nAnode > 0) prevGuess[nAnode - 1] else 0.0) - (if (nCathode > 0) prevGuess[nCathode - 1] else 0.0)
        val vNew = (if (nAnode > 0) nextGuess[nAnode - 1] else 0.0) - (if (nCathode > 0) nextGuess[nCathode - 1] else 0.0)
        // Reverse breakdown needs its own limiter (mirrored about -zenerV) or Newton-Raphson oscillates.
        val lim = if (zenerV > 0.0 && vNew < minOf(0.0, -vBreak + 0.5)) {
            val nVz = vt * 1.4
            val vZenerCrit = nVz * ln(nVz / (1.41421356 * isSat))
            -(limitPnVoltage(-vNew - vBreak, -vOld - vBreak, nVz, vZenerCrit) + vBreak)
        } else {
            limitPnVoltage(vNew, vOld, nVt, vCrit)
        }
        if (lim != vNew) {
            val delta = lim - vNew
            // Diode with one side grounded: the free node takes the whole correction.
            val share = if (nAnode <= 0 || nCathode <= 0) 1.0 else 0.5
            if (nAnode > 0) nextGuess[nAnode - 1] += delta * share
            if (nCathode > 0) nextGuess[nCathode - 1] -= delta * share
        }
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean {
        val vNew = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
        val vOld = (if (nAnode > 0) prevGuess[nAnode - 1] else 0.0) - (if (nCathode > 0) prevGuess[nCathode - 1] else 0.0)
        return abs(vNew - vOld) <= tol
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vd = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
        lastI = eval(vd).first
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val vd = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
        return (vd * lastI).coerceAtLeast(0.0)
    }

    override fun reset() { lastI = 0.0 }
}

/**
 * Varactor: a reverse-biased junction whose capacitance falls with reverse voltage,
 * C(V) = Cj0 / (1 + Vr / Vj)^m with m = 0.5 for an abrupt junction. Electrically it is the normal diode
 * in parallel with that capacitance, which is modelled with a charge-based companion so that the
 * capacitance actually changes during the run.
 */
class VaractorDevice(
    override val partId: String,
    private val nAnode: Int,
    private val nCathode: Int,
    private val cj0: Double = 100e-12,
    private val vj: Double = 0.7,
    private val m: Double = 0.5
) : SimDevice {
    private val diode = DiodeDevice("${partId}_d", nAnode, nCathode, isSat = 1e-12, emissionN = 1.0)
    override val isNonlinear: Boolean get() = true
    private var prevV = 0.0
    private var lastCj = cj0

    private fun cOf(v: Double): Double {
        val vr = (-v).coerceAtLeast(0.0)
        return cj0 / (1.0 + vr / vj).let { Math.pow(it, m) }
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        diode.stamp(mna, time, dt, guess)
        val v = mna.nodeV(guess, nAnode) - mna.nodeV(guess, nCathode)
        val c = cOf(v)
        val geq = c / dt.coerceAtLeast(1e-12)
        mna.stampConductance(nAnode, nCathode, geq)
        mna.stampCurrent(nAnode, nCathode, -geq * prevV)
        lastCj = c
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) = diode.limitStep(nextGuess, prevGuess)
    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean =
        diode.checkConvergence(sol, prevGuess, tol)

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        diode.commit(sol, time, dt)
        prevV = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = diode.current(sol, time, dt)
    override fun reset() { diode.reset(); prevV = 0.0; lastCj = cj0 }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = formatEngineering(lastCj, "F")
    override fun exportState(): DoubleArray = doubleArrayOf(prevV)
    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) prevV = state[0]
    }
}

/** Three independently driven LED junctions with one shared cathode. */
class RgbLedDevice(
    override val partId: String,
    nCommonCathode: Int,
    nRed: Int,
    nGreen: Int,
    nBlue: Int
) : SimDevice {
    private val red = DiodeDevice(partId + "_R", nRed, nCommonCathode, isSat = 2e-18, emissionN = 2.0)
    private val green = DiodeDevice(partId + "_G", nGreen, nCommonCathode, isSat = 1e-18, emissionN = 2.0)
    private val blue = DiodeDevice(partId + "_B", nBlue, nCommonCathode, isSat = 5e-19, emissionN = 2.0)
    override val isNonlinear: Boolean get() = true

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        red.stamp(mna, time, dt, guess)
        green.stamp(mna, time, dt, guess)
        blue.stamp(mna, time, dt, guess)
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) {
        red.limitStep(nextGuess, prevGuess)
        green.limitStep(nextGuess, prevGuess)
        blue.limitStep(nextGuess, prevGuess)
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean =
        red.checkConvergence(sol, prevGuess, tol) &&
            green.checkConvergence(sol, prevGuess, tol) &&
            blue.checkConvergence(sol, prevGuess, tol)

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        red.commit(sol, time, dt)
        green.commit(sol, time, dt)
        blue.commit(sol, time, dt)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        red.current(sol, time, dt) + green.current(sol, time, dt) + blue.current(sol, time, dt)

    override fun reset() {
        red.reset()
        green.reset()
        blue.reset()
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String =
        "R " + formatEngineering(red.current(sol, time, dt), "A") +
            "  G " + formatEngineering(green.current(sol, time, dt), "A") +
            "  B " + formatEngineering(blue.current(sol, time, dt), "A")
}

/** 4-diode full-wave bridge rectifier (pins: 0=AC1, 1=DC+, 2=AC2, 3=DC-). */
class DiodeBridgeDevice(
    override val partId: String,
    nAc1: Int, nPos: Int, nAc2: Int, nNeg: Int
) : SimDevice {
    private val d1 = DiodeDevice("${partId}_d1", nAc1, nPos, isSat = 1e-14, rSeries = 0.05)
    private val d2 = DiodeDevice("${partId}_d2", nAc2, nPos, isSat = 1e-14, rSeries = 0.05)
    private val d3 = DiodeDevice("${partId}_d3", nNeg, nAc1, isSat = 1e-14, rSeries = 0.05)
    private val d4 = DiodeDevice("${partId}_d4", nNeg, nAc2, isSat = 1e-14, rSeries = 0.05)
    override val isNonlinear: Boolean get() = true

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        d1.stamp(mna, time, dt, guess)
        d2.stamp(mna, time, dt, guess)
        d3.stamp(mna, time, dt, guess)
        d4.stamp(mna, time, dt, guess)
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) {
        d1.limitStep(nextGuess, prevGuess)
        d2.limitStep(nextGuess, prevGuess)
        d3.limitStep(nextGuess, prevGuess)
        d4.limitStep(nextGuess, prevGuess)
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean =
        d1.checkConvergence(sol, prevGuess, tol) &&
            d2.checkConvergence(sol, prevGuess, tol) &&
            d3.checkConvergence(sol, prevGuess, tol) &&
            d4.checkConvergence(sol, prevGuess, tol)

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        d1.commit(sol, time, dt); d2.commit(sol, time, dt)
        d3.commit(sol, time, dt); d4.commit(sol, time, dt)
    }

    override fun reset() { d1.reset(); d2.reset(); d3.reset(); d4.reset() }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        abs(d1.current(sol, time, dt)) + abs(d2.current(sol, time, dt))
}

/**
 * Tunnel diode (Esaki): tunnelling current peaking at Vp then falling to a valley (negative differential
 * resistance), plus the normal diode injection current at higher voltage.
 *   I = Ip * (V / Vp) * exp(1 - V/Vp)  +  Is * (exp(V / Vt) - 1)
 * Typical germanium-style values: Ip = 5 mA, Vp = 80 mV, valley near 0.3 V.
 */
class TunnelDiodeDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val vp = 0.08
    private val ip = 0.005
    private val isDiode = 1e-9
    private val vt = 0.02585 * 1.5
    private var lastI = 0.0

    private fun iOf(v: Double): Double {
        val vc = v.coerceIn(-1.0, 0.8)
        val tunnel = ip * (vc / vp) * exp(1.0 - vc / vp)
        val diode = isDiode * (safeExp(vc / vt) - 1.0)
        return tunnel + diode
    }

    private fun gOf(v: Double): Double {
        val vc = v.coerceIn(-1.0, 0.8)
        val tunnel = (ip / vp) * (1.0 - vc / vp) * exp(1.0 - vc / vp)
        val diode = isDiode * safeExp(vc / vt) / vt
        // Negative differential resistance region has negative slope. A small positive floor would erase
        // it, so return the true slope but keep the magnitude finite so the matrix stays solvable.
        return (tunnel + diode).coerceIn(-0.2, 2.0)
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val v = mna.nodeV(guess, n1) - mna.nodeV(guess, n2)
        val g = gOf(v)
        // Add a small parallel conductance so the net slope stays positive enough for Newton convergence
        // in the NDR region, without erasing it: it is below the largest negative slope.
        mna.stampNonlinearBranch(n1, n2, iOf(v), g + 1e-6, v)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        lastI = iOf(v)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun reset() { lastI = 0.0 }
}

/**
 * SCR (thyristor), pins: 0=Anode, 1=Cathode, 2=Gate.
 *  - Gate-cathode behaves as a junction: a gate current above the trigger current (about 200 uA) latches it on.
 *  - Once on it conducts with about 0.9 V forward drop plus 50 milliohm.
 *  - It stays on until the anode current falls below the holding current (about 5 mA), not just at zero volts.
 *  - Reverse-biased or off it blocks (1e9 ohm).
 */
class ScrDevice(
    override val partId: String,
    private val nA: Int,
    private val nK: Int,
    private val nG: Int,
    private val iTrigger: Double = 200e-6,
    private val iHold: Double = 5e-3
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var latched = false
    private var lastIa = 0.0
    private val gate = DiodeDevice("${partId}_g", nG, nK, isSat = 1e-13, emissionN = 1.0, rSeries = 50.0)
    private val vOn = 0.9
    private val rOn = 0.05

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        gate.stamp(mna, time, dt, guess)
        if (latched) {
            // Conducting: a fixed drop Vf in series with rOn, expressed as Norton source.
            val g = 1.0 / rOn
            mna.stampConductance(nA, nK, g)
            mna.stampCurrent(nK, nA, vOn * g)
        } else {
            mna.stampConductance(nA, nK, 1e-9)
        }
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) = gate.limitStep(nextGuess, prevGuess)
    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean =
        gate.checkConvergence(sol, prevGuess, tol)

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        gate.commit(sol, time, dt)
        val va = if (nA > 0) sol[nA - 1] else 0.0
        val vk = if (nK > 0) sol[nK - 1] else 0.0
        val ig = gate.current(sol, time, dt)
        if (latched) {
            lastIa = (va - vk - vOn) / rOn
            if (lastIa < iHold) latched = false
        } else {
            lastIa = (va - vk) * 1e-9
            if (va > vk + 0.7 && ig >= iTrigger) latched = true
        }
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastIa
    override fun reset() { gate.reset(); latched = false; lastIa = 0.0 }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (latched) "ON" else "OFF"
    override fun exportState(): DoubleArray = doubleArrayOf(if (latched) 1.0 else 0.0)
    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) latched = state[0] >= 0.5
    }
}

/**
 * Bidirectional DIAC / Spark gap breakdown switch. Blocks below the breakover voltage, then snaps to a
 * low on-resistance and stays on until the current falls below a holding level (about 1 mA for a DIAC,
 * 10 mA for a gas spark gap, which is the behaviour that extinguishes an arc).
 */
class BreakdownDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val vBreak: Double,
    private val rOn: Double
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var conducting = false
    private var lastI = 0.0
    private val iHold = if (vBreak > 60.0) 10e-3 else 1e-3

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, 1.0 / (if (conducting) rOn else 1e10))
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        lastI = if (conducting) v / rOn else v * 1e-10
        conducting = if (conducting) abs(lastI) > iHold else abs(v) >= vBreak
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun reset() { conducting = false; lastI = 0.0 }
    override fun exportState(): DoubleArray = doubleArrayOf(if (conducting) 1.0 else 0.0)
    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) conducting = state[0] >= 0.5
    }
}

/**
 * TRIAC (pins: 0=MT1, 1=MT2, 2=Gate). Triggers in either polarity when gate current (into or out of the gate)
 * exceeds about 5 mA while the main terminals have a usable voltage across them, conducts with about 1 V drop,
 * and turns off when the main current falls below the holding current (about 10 mA).
 */
class TriacDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val nG: Int,
    private val iTrigger: Double = 5e-3,
    private val iHold: Double = 10e-3
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var conducting = false
    private var lastI = 0.0
    private val rGate = 200.0
    private val vOn = 1.0
    private val rOn = 0.1

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nG, n1, 1.0 / rGate)
        if (conducting) {
            val vm = mna.nodeV(guess, n2) - mna.nodeV(guess, n1)
            val sgn = if (vm >= 0.0) 1.0 else -1.0
            val g = 1.0 / rOn
            mna.stampConductance(n2, n1, g)
            mna.stampCurrent(n1, n2, sgn * vOn * g)
        } else {
            mna.stampConductance(n1, n2, 1e-9)
        }
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        val vg = if (nG > 0) sol[nG - 1] else 0.0
        val vm = v2 - v1
        val igate = abs(vg - v1) / rGate
        if (conducting) {
            val sgn = if (vm >= 0.0) 1.0 else -1.0
            lastI = (vm - sgn * vOn) / rOn
            if (abs(lastI) < iHold) conducting = false
        } else {
            lastI = vm * 1e-9
            if (igate >= iTrigger && abs(vm) > 1.5) conducting = true
        }
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun reset() { conducting = false; lastI = 0.0 }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (conducting) "ON" else "OFF"
    override fun exportState(): DoubleArray = doubleArrayOf(if (conducting) 1.0 else 0.0)
    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) conducting = state[0] >= 0.5
    }
}

internal fun buildNonlinearDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n0 = nodeOf(0); val n1 = nodeOf(1); val n2 = nodeOf(2)
    return when (part.type) {
        "spst_switch", "push_switch" -> SwitchDevice(part.id, n0, n1, part.param("closed", 0.0) >= 0.5)
        "spdt_switch" -> SpdtSwitchDevice(part.id, n0, n1, n2, part.param("pos", 0.0) >= 0.5)
        "dpdt_switch" -> DpdtSwitchDevice(part.id, n0, n1, n2, nodeOf(3), nodeOf(4), nodeOf(5), part.param("pos", 0.0) >= 0.5)
        // 1N4148-class silicon diode: Is 2.5 nA, n 1.75 is closer to the real datasheet, but the lab teaches the
        // classic 0.7 V drop, so keep Is = 1e-14 with a 0.5 ohm bulk resistance.
        "diode" -> DiodeDevice(part.id, n0, n1, isSat = 1e-14, emissionN = 1.0, rSeries = 0.5)
        "led" -> DiodeDevice(part.id, n0, n1, isSat = 1e-22, emissionN = part.param("n", 1.8), rSeries = 5.0)
        "rgb_led" -> RgbLedDevice(part.id, n0, n1, n2, nodeOf(3))
        "schottky" -> DiodeDevice(part.id, n0, n1, isSat = 1e-7, emissionN = 1.05, rSeries = 0.2)
        "zener" -> DiodeDevice(part.id, n0, n1, isSat = 1e-12, emissionN = 1.0, zenerV = part.param("vz", 5.1))
        "varactor" -> VaractorDevice(part.id, n0, n1, part.param("c", 100e-12))
        "photodiode" -> DiodeDevice(part.id, n0, n1, isSat = 1e-12, photoCurrent = part.param("light", 0.5) * 0.002)
        "diode_bridge" -> DiodeBridgeDevice(part.id, n0, n1, n2, nodeOf(3))
        "tunnel_diode" -> TunnelDiodeDevice(part.id, n0, n1)
        "scr" -> ScrDevice(part.id, n0, n1, n2)
        "diac" -> BreakdownDevice(part.id, n0, n1, part.param("v", 30.0), 10.0)
        "spark_gap" -> BreakdownDevice(part.id, n0, n1, part.param("v", 100.0), 2.0)
        "triac" -> TriacDevice(part.id, n0, n1, n2)
        else -> null
    }
}
