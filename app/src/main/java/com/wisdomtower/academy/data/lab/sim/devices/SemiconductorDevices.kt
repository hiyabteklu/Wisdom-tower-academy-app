package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.tanh

/**
 * Active semiconductor devices: BJT (NPN/PNP/Darlington), MOSFET (N/P), Triode, Optocoupler,
 * Op-Amp (ideal and supply-railed), and 555 Timer IC.
 */

/** Simplified Ebers-Moll BJT (pin 0=Collector, pin 1=Base, pin 2=Emitter). */
class BjtDevice(
    override val partId: String,
    private val nC: Int,
    private val nB: Int,
    private val nE: Int,
    private val isPnp: Boolean,
    private val beta: Double = 100.0,
    private val isSat: Double = 1e-13
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val vt = 0.02585
    private val pol = if (isPnp) -1.0 else 1.0
    private val vCrit = vt * ln(vt / (1.41421356 * isSat)).coerceAtLeast(0.4)

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vbe = pol * (mna.nodeV(guess, nB) - mna.nodeV(guess, nE))
        val vbc = pol * (mna.nodeV(guess, nB) - mna.nodeV(guess, nC))
        val eBe = safeExp(vbe / vt)
        val eBc = safeExp(vbc / vt)
        val iBe = (isSat / beta) * (eBe - 1.0)
        val gBe = ((isSat / beta) * eBe / vt).coerceIn(1e-12, 10.0)
        val iBc = (isSat / beta) * (eBc - 1.0)
        val gBc = ((isSat / beta) * eBc / vt).coerceIn(1e-12, 10.0)

        // Collector current transport: iCol = pol * isSat * (eBe - eBc) flowing C -> E
        val iCol = pol * isSat * (eBe - eBc)
        val gm = (isSat * eBe / vt).coerceIn(0.0, 50.0)
        val go = (isSat * eBc / vt).coerceIn(1e-12, 50.0)

        mna.stampNonlinearBranch(nB, nE, pol * iBe, gBe, pol * vbe)
        mna.stampNonlinearBranch(nB, nC, pol * iBc, gBc, pol * vbc)
        // Exact linearization of iCol(V_B, V_C, V_E):
        // d(iCol)/dV_B = gm - go, d(iCol)/dV_C = +go, d(iCol)/dV_E = -gm
        val vb = mna.nodeV(guess, nB)
        val vc = mna.nodeV(guess, nC)
        val ve = mna.nodeV(guess, nE)
        val iEq = iCol - (gm - go) * vb - go * vc + gm * ve
        mna.stampCurrent(nC, nE, iEq)
        if (nC > 0) {
            if (nB > 0) mna.addA(nC, nB, gm - go)
            if (nC > 0) mna.addA(nC, nC, go)
            if (nE > 0) mna.addA(nC, nE, -gm)
        }
        if (nE > 0) {
            if (nB > 0) mna.addA(nE, nB, -(gm - go))
            if (nC > 0) mna.addA(nE, nC, -go)
            if (nE > 0) mna.addA(nE, nE, gm)
        }
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) {
        val vbO = if (nB > 0) prevGuess[nB - 1] else 0.0
        val veO = if (nE > 0) prevGuess[nE - 1] else 0.0
        val vbN = if (nB > 0) nextGuess[nB - 1] else 0.0
        val veN = if (nE > 0) nextGuess[nE - 1] else 0.0
        val vOld = pol * (vbO - veO)
        val vNew = pol * (vbN - veN)
        val lim = limitPnVoltage(vNew, vOld, vt, vCrit)
        if (lim != vNew && nB > 0) {
            nextGuess[nB - 1] += pol * (lim - vNew) * 0.5
        }
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean {
        val vbO = if (nB > 0) prevGuess[nB - 1] else 0.0
        val veO = if (nE > 0) prevGuess[nE - 1] else 0.0
        val vbN = if (nB > 0) sol[nB - 1] else 0.0
        val veN = if (nE > 0) sol[nE - 1] else 0.0
        return abs((vbN - veN) - (vbO - veO)) <= tol * 10.0
    }
}

/** Shichman-Hodges Level-1 MOSFET (pin 0=Drain, pin 1=Gate, pin 2=Source). */
class MosfetDevice(
    override val partId: String,
    private val nD: Int,
    private val nG: Int,
    private val nS: Int,
    private val isPmos: Boolean,
    private val vth: Double = 1.5,
    private val kp: Double = 0.02
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val pol = if (isPmos) -1.0 else 1.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vgs = pol * (mna.nodeV(guess, nG) - mna.nodeV(guess, nS))
        val vds = pol * (mna.nodeV(guess, nD) - mna.nodeV(guess, nS))
        var ids = 0.0
        var gm = 0.0
        var gds = 1e-9

        if (vgs > vth && vds >= 0.0) {
            val vov = vgs - vth
            if (vds < vov) {
                ids = kp * (vov * vds - 0.5 * vds * vds)
                gm = kp * vds
                gds = (kp * (vov - vds)).coerceAtLeast(1e-6)
            } else {
                ids = 0.5 * kp * vov * vov * (1.0 + 0.01 * vds)
                gm = kp * vov * (1.0 + 0.01 * vds)
                gds = (0.005 * kp * vov * vov).coerceAtLeast(1e-6)
            }
        }
        val iEq = pol * (ids - gm * vgs - gds * vds)
        mna.stampConductance(nD, nS, gds)
        mna.stampCurrent(nD, nS, iEq)
        if (nD > 0) {
            if (nG > 0) mna.addA(nD, nG, gm)
            if (nS > 0) mna.addA(nD, nS, -gm)
        }
        if (nS > 0) {
            if (nG > 0) mna.addA(nS, nG, -gm)
            if (nS > 0) mna.addA(nS, nS, gm)
        }
    }
}

/**
 * Operational amplifier (pin 0=In+, pin 1=In-, pin 2=Out, optional pin 3=V+, pin 4=V-).
 * High open-loop gain (1e5) with optional supply rail clamping.
 *
 * The rail clamp is smooth (tanh), not a hard switch. A hard in-range/out-of-range flip makes
 * the Newton solver chatter on a growing oscillation, so the output collapsed to one side and
 * ran linearly. With a smooth clamp the output rolls into the rail and stays a clean waveform.
 */
class OpAmpDevice(
    override val partId: String,
    private val nPlus: Int,
    private val nMinus: Int,
    private val nOut: Int,
    private val nVdd: Int = -1,
    private val nVss: Int = -1,
    private val railMax: Double = 15.0,
    private val railMin: Double = -15.0,
    private val hasRails: Boolean = false
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1
    override val isNonlinear: Boolean get() = hasRails

    override fun assignBranches(firstBranch: Int) { branch = firstBranch }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val gain = 1e5
        val vp = mna.nodeV(guess, nPlus)
        val vn = mna.nodeV(guess, nMinus)
        val vDiff = vp - vn

        if (nOut > 0) mna.addA(nOut, branch, 1.0)
        if (!hasRails) {
            if (nOut > 0) mna.addA(branch, nOut, 1.0)
            if (nPlus > 0) mna.addA(branch, nPlus, -gain)
            if (nMinus > 0) mna.addA(branch, nMinus, gain)
            mna.addB(branch, 0.0)
            return
        }

        val vHi = if (nVdd > 0) mna.nodeV(guess, nVdd) else railMax
        val vLo = if (nVss > 0) mna.nodeV(guess, nVss) else railMin
        val mid = 0.5 * (vHi + vLo)
        val half = (0.5 * (vHi - vLo)).coerceAtLeast(1e-3)

        // vOut = mid + half * tanh(gain * vDiff / half), linearised about the present guess.
        val u = (gain * vDiff / half).coerceIn(-40.0, 40.0)
        val t = tanh(u)
        val vOutAt = mid + half * t
        val slope = gain * (1.0 - t * t)
        // Branch row: vOut - slope * (vp - vn) = vOutAt - slope * vDiff
        if (nOut > 0) mna.addA(branch, nOut, 1.0)
        if (nPlus > 0) mna.addA(branch, nPlus, -slope)
        if (nMinus > 0) mna.addA(branch, nMinus, slope)
        mna.addB(branch, vOutAt - slope * vDiff)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0
}

/**
 * Behavioral 555 Timer IC (pins: 0=GND, 1=TRIG, 2=OUT, 3=RESET, 4=CTRL, 5=THRESH, 6=DISCH, 7=VCC).
 * Implements internal 1/3 & 2/3 VCC comparators, SR flip-flop, push-pull OUT (50 ohm), and open-collector DISCH.
 */
class Timer555Device(
    override val partId: String,
    private val nGnd: Int,
    private val nTrig: Int,
    private val nOut: Int,
    private val nReset: Int,
    private val nCtrl: Int,
    private val nThresh: Int,
    private val nDisch: Int,
    private val nVcc: Int
) : SimDevice {
    private var outputHigh = false

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vGnd = mna.nodeV(guess, nGnd)
        val vVcc = mna.nodeV(guess, nVcc).let { if (it <= vGnd + 0.5) vGnd + 5.0 else it }

        // Internal 5k-5k-5k divider when CTRL is wired
        if (nCtrl > 0) {
            mna.stampConductance(nVcc, nCtrl, 1.0 / 5000.0)
            mna.stampConductance(nCtrl, nGnd, 1.0 / 10000.0)
        }
        // Output stage: 50 ohm push-pull driver
        val targetV = if (outputHigh) vVcc else vGnd
        val rOut = 50.0
        mna.stampConductance(nOut, 0, 1.0 / rOut)
        mna.stampCurrent(0, nOut, targetV / rOut)

        // Discharge transistor: low resistance to GND when output is LOW
        val rDisch = if (outputHigh) 1e9 else 10.0
        mna.stampConductance(nDisch, nGnd, 1.0 / rDisch)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vGnd = if (nGnd > 0) sol[nGnd - 1] else 0.0
        val vVcc = if (nVcc > 0) sol[nVcc - 1] else vGnd + 5.0
        val vSpan = (vVcc - vGnd).coerceAtLeast(1.0)
        val vUpper = if (nCtrl > 0) sol[nCtrl - 1] else vGnd + vSpan * (2.0 / 3.0)
        val vLower = vGnd + (vUpper - vGnd) * 0.5
        val vTrig = if (nTrig > 0) sol[nTrig - 1] else vGnd
        val vThresh = if (nThresh > 0) sol[nThresh - 1] else vGnd
        val vReset = if (nReset > 0) sol[nReset - 1] else vVcc

        when {
            vReset < vGnd + 0.7 -> outputHigh = false
            vThresh >= vUpper -> outputHigh = false
            vTrig <= vLower -> outputHigh = true
        }
    }

    override fun reset() {
        outputHigh = false
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (outputHigh) "HIGH" else "LOW"

    override fun exportState(): DoubleArray = doubleArrayOf(if (outputHigh) 1.0 else 0.0)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) {
            outputHigh = state[0] >= 0.5
        }
    }
}

/** Simple optocoupler: LED input (0,1) drives photo-transistor conductance (2,3). */
class OptocouplerDevice(
    override val partId: String,
    private val nLedA: Int,
    private val nLedK: Int,
    private val nCol: Int,
    private val nEm: Int
) : SimDevice {
    private val led = DiodeDevice("${partId}_led", nLedA, nLedK, isSat = 1e-20, emissionN = 1.6)
    override val isNonlinear: Boolean get() = true
    private var ledCurrent = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        led.stamp(mna, time, dt, guess)
        val onR = if (ledCurrent > 0.001) (10.0 / (ledCurrent * 100.0)).coerceIn(20.0, 5000.0) else 1e9
        mna.stampConductance(nCol, nEm, 1.0 / onR)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        led.commit(sol, time, dt)
        ledCurrent = led.current(sol, time, dt).coerceAtLeast(0.0)
    }

    override fun reset() {
        led.reset()
        ledCurrent = 0.0
    }

    override fun exportState(): DoubleArray = doubleArrayOf(ledCurrent)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) {
            ledCurrent = state[0].coerceAtLeast(0.0)
        }
    }
}

/** Simple vacuum triode model (pin 0=Plate, pin 1=Grid, pin 2=Cathode). */
class TriodeDevice(
    override val partId: String,
    private val nP: Int,
    private val nG: Int,
    private val nK: Int,
    private val mu: Double = 20.0,
    private val rp: Double = 5000.0
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vpk = mna.nodeV(guess, nP) - mna.nodeV(guess, nK)
        val vgk = mna.nodeV(guess, nG) - mna.nodeV(guess, nK)
        val vEff = vpk + mu * vgk
        if (vEff > 0.0) {
            val g = 1.0 / rp
            mna.stampConductance(nP, nK, g)
            mna.stampCurrent(nP, nK, (mu * vgk) * g)
        } else {
            mna.stampConductance(nP, nK, 1e-10)
        }
    }
}

internal fun buildSemiconductorDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n0 = nodeOf(0); val n1 = nodeOf(1); val n2 = nodeOf(2)
    return when (part.type) {
        "npn" -> BjtDevice(part.id, n0, n1, n2, isPnp = false, beta = part.param("beta", 100.0))
        "pnp" -> BjtDevice(part.id, n0, n1, n2, isPnp = true, beta = part.param("beta", 100.0))
        "darlington_npn" -> BjtDevice(part.id, n0, n1, n2, isPnp = false, beta = part.param("beta", 1000.0))
        "darlington_pnp" -> BjtDevice(part.id, n0, n1, n2, isPnp = true, beta = part.param("beta", 1000.0))
        "nmos" -> MosfetDevice(part.id, n0, n1, n2, isPmos = false, vth = part.param("vth", 1.5), kp = part.param("kp", 0.02))
        "pmos" -> MosfetDevice(part.id, n0, n1, n2, isPmos = true, vth = part.param("vth", 1.5), kp = part.param("kp", 0.02))
        "opamp" -> OpAmpDevice(part.id, n0, n1, n2, hasRails = false)
        "opamp_railed" -> RealOpAmpDevice(part.id, n0, n1, n2, nodeOf(3), nodeOf(4), gbwHz = part.param("gbw", 100e6))
        "timer_555" -> Timer555Device(part.id, n0, n1, n2, nodeOf(3), nodeOf(4), nodeOf(5), nodeOf(6), nodeOf(7))
        "optocoupler" -> OptocouplerDevice(part.id, n0, n1, n2, nodeOf(3))
        "triode" -> TriodeDevice(part.id, n0, n1, n2, part.param("mu", 20.0), part.param("rp", 5000.0))
        else -> null
    }
}
