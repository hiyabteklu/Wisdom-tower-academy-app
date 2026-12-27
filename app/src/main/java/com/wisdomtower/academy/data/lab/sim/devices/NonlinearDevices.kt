package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

private const val R_ON = 1e-3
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

/** Ideal SPST / push switch: 1e-3 ohm closed, 1e12 ohm open. */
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
 */
class DiodeDevice(
    override val partId: String,
    private val nAnode: Int,
    private val nCathode: Int,
    private val isSat: Double = 1e-12,
    private val emissionN: Double = 1.0,
    private val zenerV: Double = 0.0,
    private val photoCurrent: Double = 0.0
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
        // Soft series resistance clamp at high forward current keeps matrix well-conditioned.
        if (gd > 1e3) gd = 1e3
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

    override fun reset() { lastI = 0.0 }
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
    private val d1 = DiodeDevice("${partId}_d1", nAc1, nPos)
    private val d2 = DiodeDevice("${partId}_d2", nAc2, nPos)
    private val d3 = DiodeDevice("${partId}_d3", nNeg, nAc1)
    private val d4 = DiodeDevice("${partId}_d4", nNeg, nAc2)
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

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        abs(d1.current(sol, time, dt)) + abs(d2.current(sol, time, dt))
}

/** Tunnel diode exhibiting negative differential resistance region. */
class TunnelDiodeDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val v = (mna.nodeV(guess, n1) - mna.nodeV(guess, n2)).coerceIn(-1.5, 1.5)
        val vp = 0.08
        val ip = 0.005
        val id = ip * (v / vp) * exp(1.0 - v / vp) + 1e-6 * (safeExp(v / 0.05) - 1.0)
        val gd = ((ip / vp) * (1.0 - v / vp) * exp(1.0 - v / vp) + 2e-5 * safeExp(v / 0.05)).coerceIn(1e-6, 1.0)
        mna.stampNonlinearBranch(n1, n2, id, gd, v)
    }
}

/** Behavioral SCR (pin 0=Anode, pin 1=Cathode, pin 2=Gate). */
class ScrDevice(
    override val partId: String,
    private val nA: Int,
    private val nK: Int,
    private val nG: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var latched = false

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nG, nK, 1.0 / 500.0)
        val r = if (latched) 0.5 else 1e9
        mna.stampConductance(nA, nK, 1.0 / r)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val va = if (nA > 0) sol[nA - 1] else 0.0
        val vk = if (nK > 0) sol[nK - 1] else 0.0
        val vg = if (nG > 0) sol[nG - 1] else 0.0
        if (!latched && va > vk + 0.7 && vg > vk + 0.65) latched = true
        else if (latched && va <= vk + 0.0025) latched = false
    }

    override fun reset() { latched = false }
}

/** Bidirectional DIAC / Spark gap breakdown switch. */
class BreakdownDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val vBreak: Double,
    private val rOn: Double
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var conducting = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(n1, n2, 1.0 / (if (conducting) rOn else 1e10))
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = abs((if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0))
        conducting = if (conducting) v / rOn > 0.001 else v >= vBreak
    }
    override fun reset() { conducting = false }
}

/** Behavioral TRIAC (pin 0=MT1, pin 1=MT2, pin 2=Gate). */
class TriacDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val nG: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private var conducting = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nG, n1, 1.0 / 500.0)
        mna.stampConductance(n1, n2, 1.0 / (if (conducting) 0.5 else 1e9))
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        val vg = if (nG > 0) sol[nG - 1] else 0.0
        val vMain = abs(v2 - v1)
        if (!conducting && abs(vg - v1) > 0.65 && vMain > 0.7) conducting = true
        else if (conducting && vMain < 0.05) conducting = false
    }
    override fun reset() { conducting = false }
}

internal fun buildNonlinearDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n0 = nodeOf(0); val n1 = nodeOf(1); val n2 = nodeOf(2)
    return when (part.type) {
        "spst_switch", "push_switch" -> SwitchDevice(part.id, n0, n1, part.param("closed", 0.0) >= 0.5)
        "spdt_switch" -> SpdtSwitchDevice(part.id, n0, n1, n2, part.param("pos", 0.0) >= 0.5)
        "dpdt_switch" -> DpdtSwitchDevice(part.id, n0, n1, n2, nodeOf(3), nodeOf(4), nodeOf(5), part.param("pos", 0.0) >= 0.5)
        "diode" -> DiodeDevice(part.id, n0, n1, isSat = 1e-14, emissionN = 1.0)
        "led" -> DiodeDevice(part.id, n0, n1, isSat = 1e-22, emissionN = part.param("n", 1.8))
        "rgb_led" -> RgbLedDevice(part.id, n0, n1, n2, nodeOf(3))
        "schottky" -> DiodeDevice(part.id, n0, n1, isSat = 1e-7, emissionN = 1.05)
        "zener" -> DiodeDevice(part.id, n0, n1, isSat = 1e-12, emissionN = 1.0, zenerV = part.param("vz", 5.1))
        "varactor" -> DiodeDevice(part.id, n0, n1, isSat = 1e-12, emissionN = 1.0)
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
