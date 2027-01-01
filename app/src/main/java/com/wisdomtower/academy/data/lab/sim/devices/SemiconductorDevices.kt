package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tanh

/**
 * Active semiconductor devices: BJT (NPN/PNP/Darlington), MOSFET (N/P), Triode, Optocoupler,
 * Op-Amp (ideal and supply-railed), and 555 Timer IC.
 */

/**
 * Ebers-Moll BJT with forward Early effect (pin 0=Collector, 1=Base, 2=Emitter).
 * Transport current iT = Is * (exp(Vbe/Vt) - exp(Vbc/Vt)) * (1 + Vce/Va) for forward-active operation,
 * base currents Is/Bf*(exp(Vbe/Vt)-1) and Is/Br*(exp(Vbc/Vt)-1). Saturation emerges naturally because
 * the base-collector junction turns on, with no hand-made switch between regions.
 */
class BjtDevice(
    override val partId: String,
    private val nC: Int,
    private val nB: Int,
    private val nE: Int,
    private val isPnp: Boolean,
    private val beta: Double = 100.0,
    private val isSat: Double = 1e-14,
    private val vaEarly: Double = 100.0,
    private val betaReverse: Double = 2.0
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val vt = 0.02585
    private val pol = if (isPnp) -1.0 else 1.0
    private val vCrit = vt * ln(vt / (1.41421356 * isSat)).coerceAtLeast(0.4)
    private var lastIc = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vb = mna.nodeV(guess, nB)
        val vc = mna.nodeV(guess, nC)
        val ve = mna.nodeV(guess, nE)
        val vbe = pol * (vb - ve)
        val vbc = pol * (vb - vc)
        val vce = vbe - vbc

        val eBe = safeExp(vbe / vt)
        val eBc = safeExp(vbc / vt)

        // Base-emitter and base-collector diode currents (into the base, polarity-normalised).
        val iBe = (isSat / beta) * (eBe - 1.0)
        val gBe = ((isSat / beta) * eBe / vt).coerceIn(1e-12, 10.0)
        val iBc = (isSat / betaReverse) * (eBc - 1.0)
        val gBc = ((isSat / betaReverse) * eBc / vt).coerceIn(1e-12, 10.0)

        // Transport current with Early effect (clamped so it never goes negative-gain).
        val early = (1.0 + vce / vaEarly).coerceAtLeast(0.05)
        val diffE = eBe - eBc
        val iT = isSat * diffE * early
        val gmBe = (isSat * eBe / vt * early).coerceIn(0.0, 50.0)     // d iT / d vbe
        val gmBc = (isSat * eBc / vt * early).coerceIn(0.0, 50.0)     // d iT / d vbc (enters with minus)
        val gEarly = (isSat * diffE / vaEarly).coerceIn(-1.0, 1.0)    // d iT / d vce

        // Linearise iT(vbe, vbc) with vce = vbe - vbc:
        //   d iT / d vbe = gmBe + gEarly,  d iT / d vbc = -gmBc - gEarly
        val dVbe = gmBe + gEarly
        val dVbc = -gmBc - gEarly

        // Junction base currents.
        mna.stampNonlinearBranch(nB, nE, pol * iBe, gBe, pol * vbe)
        mna.stampNonlinearBranch(nB, nC, pol * iBc, gBc, pol * vbc)

        // Collector-to-emitter transport current iC (positive from C to E for NPN).
        val iCol = pol * iT
        // d iCol / d vb = dVbe + dVbc ; d/d ve = -dVbe ; d/d vc = -dVbc
        val dVb = dVbe + dVbc
        val dVc = -dVbc
        val dVe = -dVbe
        val iEq = iCol - dVb * vb - dVc * vc - dVe * ve
        mna.stampCurrent(nC, nE, iEq)
        if (nC > 0) {
            if (nB > 0) mna.addA(nC, nB, dVb)
            if (nC > 0) mna.addA(nC, nC, dVc)
            if (nE > 0) mna.addA(nC, nE, dVe)
        }
        if (nE > 0) {
            if (nB > 0) mna.addA(nE, nB, -dVb)
            if (nC > 0) mna.addA(nE, nC, -dVc)
            if (nE > 0) mna.addA(nE, nE, -dVe)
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

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vb = if (nB > 0) sol[nB - 1] else 0.0
        val vc = if (nC > 0) sol[nC - 1] else 0.0
        val ve = if (nE > 0) sol[nE - 1] else 0.0
        val vbe = pol * (vb - ve)
        val vbc = pol * (vb - vc)
        val vce = vbe - vbc
        val early = (1.0 + vce / vaEarly).coerceAtLeast(0.05)
        lastIc = pol * isSat * (safeExp(vbe / vt) - safeExp(vbc / vt)) * early
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastIc
    override fun reset() { lastIc = 0.0 }
}

/**
 * Shichman-Hodges Level-1 MOSFET with channel-length modulation and weak-inversion leakage
 * (pin 0=Drain, 1=Gate, 2=Source). The source-drain swap is handled so the device is symmetric.
 */
class MosfetDevice(
    override val partId: String,
    private val nD: Int,
    private val nG: Int,
    private val nS: Int,
    private val isPmos: Boolean,
    private val vth: Double = 1.5,
    private val kp: Double = 0.02,
    private val lambda: Double = 0.02
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val pol = if (isPmos) -1.0 else 1.0
    private var lastId = 0.0

    private fun ids(vgs: Double, vds: Double): Triple<Double, Double, Double> {
        // Returns (id, gm, gds) for vds >= 0.
        val vov = vgs - vth
        if (vov <= 0.0) {
            // Subthreshold: exponential leakage, about 100 mV per e-fold.
            val i0 = 1e-12
            val x = (vov / 0.07).coerceIn(-40.0, 0.0)
            val e = kotlin.math.exp(x)
            val sat = 1.0 - kotlin.math.exp((-vds / 0.026).coerceIn(-40.0, 0.0))
            return Triple(i0 * e * sat, i0 * e * sat / 0.07, i0 * e * kotlin.math.exp((-vds / 0.026).coerceIn(-40.0, 0.0)) / 0.026 + 1e-12)
        }
        return if (vds < vov) {
            val id = kp * (vov * vds - 0.5 * vds * vds) * (1.0 + lambda * vds)
            val gm = kp * vds * (1.0 + lambda * vds)
            val gds = (kp * (vov - vds) * (1.0 + lambda * vds) + kp * (vov * vds - 0.5 * vds * vds) * lambda).coerceAtLeast(1e-9)
            Triple(id, gm, gds)
        } else {
            val id = 0.5 * kp * vov * vov * (1.0 + lambda * vds)
            val gm = kp * vov * (1.0 + lambda * vds)
            val gds = (0.5 * kp * vov * vov * lambda).coerceAtLeast(1e-9)
            Triple(id, gm, gds)
        }
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vd = pol * mna.nodeV(guess, nD)
        val vg = pol * mna.nodeV(guess, nG)
        val vs = pol * mna.nodeV(guess, nS)
        // The terminal at lower potential is the source; swap if needed so vds >= 0.
        val swap = vd < vs
        val vsEff = if (swap) vd else vs
        val vdEff = if (swap) vs else vd
        val vgs = vg - vsEff
        val vds = vdEff - vsEff
        val (id, gm, gds) = ids(vgs, vds)

        val nDe = if (swap) nS else nD
        val nSe = if (swap) nD else nS
        // Linearised current from Deff to Seff: i = id + gm*(dvgs) + gds*(dvds), in polarity-normalised volts.
        val iEq = pol * (id - gm * vgs - gds * vds)
        mna.stampConductance(nDe, nSe, gds)
        mna.stampCurrent(nDe, nSe, iEq)
        if (nDe > 0) {
            if (nG > 0) mna.addA(nDe, nG, gm)
            if (nSe > 0) mna.addA(nDe, nSe, -gm)
        }
        if (nSe > 0) {
            if (nG > 0) mna.addA(nSe, nG, -gm)
            if (nSe > 0) mna.addA(nSe, nSe, gm)
        }
        lastId = pol * id * (if (swap) -1.0 else 1.0)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastId
    override fun reset() { lastId = 0.0 }
}

/**
 * Operational amplifier (ideal, flat gain): pin 0=In+, 1=In-, 2=Out. High open-loop gain 1e5.
 * The supply-railed part with finite bandwidth is [RealOpAmpDevice].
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
        val u = (gain * vDiff / half).coerceIn(-40.0, 40.0)
        val t = tanh(u)
        val vOutAt = mid + half * t
        val slope = gain * (1.0 - t * t)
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
 * Real internal 5k-5k-5k divider sets the comparator thresholds to 2/3 Vcc (threshold) and 1/3 Vcc (trigger).
 * The divider is always present, so the CTRL pin sits at 2/3 Vcc when left open and a bypass capacitor works.
 * Input bias currents are tiny, the output stage is a 50 ohm push-pull driver, and the discharge transistor
 * is an open-collector pull-down of about 10 ohms when the output is low.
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
        val vVccRaw = mna.nodeV(guess, nVcc)
        val vVcc = if (vVccRaw <= vGnd + 0.5) vGnd + 5.0 else vVccRaw

        // Internal 5k-5k-5k divider: always present, so CTRL defaults to 2/3 Vcc.
        mna.stampConductance(nVcc, nCtrl, 1.0 / 5000.0)
        mna.stampConductance(nCtrl, nGnd, 1.0 / 10000.0)

        // Supply current: quiescent draw of about 6 mA at 5 V, modelled as a resistive load on Vcc.
        mna.stampConductance(nVcc, nGnd, 1.0 / 1000.0)

        // Comparator inputs have very high impedance: a tiny leakage keeps pins from floating.
        mna.stampConductance(nTrig, nGnd, 1e-9)
        mna.stampConductance(nThresh, nGnd, 1e-9)

        // Output stage: 50 ohm push-pull driver.
        val targetV = if (outputHigh) (vVcc - 1.7).coerceAtLeast(vGnd) else vGnd + 0.1
        val rOut = 50.0
        mna.stampConductance(nOut, 0, 1.0 / rOut)
        mna.stampCurrent(0, nOut, targetV / rOut)

        // Discharge transistor: about 10 ohm to GND when output is low, open when high.
        val rDisch = if (outputHigh) 1e9 else 10.0
        mna.stampConductance(nDisch, nGnd, 1.0 / rDisch)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vGnd = if (nGnd > 0) sol[nGnd - 1] else 0.0
        val vVcc = if (nVcc > 0) sol[nVcc - 1] else vGnd + 5.0
        val vUpper = if (nCtrl > 0) sol[nCtrl - 1] else vGnd + (vVcc - vGnd) * (2.0 / 3.0)
        val vLower = vGnd + (vUpper - vGnd) * 0.5
        val vTrig = if (nTrig > 0) sol[nTrig - 1] else vGnd
        val vThresh = if (nThresh > 0) sol[nThresh - 1] else vGnd
        val vReset = if (nReset > 0) sol[nReset - 1] else vVcc

        when {
            vReset < vGnd + 0.7 -> outputHigh = false
            vTrig <= vLower -> outputHigh = true
            vThresh >= vUpper -> outputHigh = false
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

/**
 * Optocoupler: LED input (pins 0=Anode, 1=Cathode) drives a photo-transistor (pins 2=Collector, 3=Emitter).
 * The output is a current source of CTR * I_LED (CTR = 1.0) flowing collector to emitter. The source is
 * smoothly limited as Vce approaches zero (saturation knee of about 0.3 V) and shuts off for negative Vce,
 * so the transistor cannot pull the collector below the emitter and a pull-up load sees the right voltage.
 */
class OptocouplerDevice(
    override val partId: String,
    private val nLedA: Int,
    private val nLedK: Int,
    private val nCol: Int,
    private val nEm: Int
) : SimDevice {
    private val led = DiodeDevice("${partId}_led", nLedA, nLedK, isSat = 1e-20, emissionN = 1.6)
    override val isNonlinear: Boolean get() = true
    private val ctr = 1.0
    private val vKnee = 0.3
    private var ledCurrent = 0.0
    private var lastIout = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        led.stamp(mna, time, dt, guess)

        // Photo-current with a smooth saturation knee: iOut = Iph * tanh(Vce / vKnee) for Vce > 0.
        val vce = mna.nodeV(guess, nCol) - mna.nodeV(guess, nEm)
        val iPh = ledCurrent * ctr
        if (iPh > 1e-9) {
            val x = (vce / vKnee).coerceIn(-20.0, 20.0)
            val t = tanh(x)
            val iOut = iPh * t
            val gOut = (iPh * (1.0 - t * t) / vKnee).coerceAtLeast(1e-9)
            // Linearised branch: i(vce) = iOut + gOut * (vce' - vce)
            mna.stampNonlinearBranch(nCol, nEm, iOut, gOut, vce)
            lastIout = iOut
        } else {
            mna.stampConductance(nCol, nEm, 1e-12)
            lastIout = 0.0
        }
    }

    override fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) = led.limitStep(nextGuess, prevGuess)
    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean =
        led.checkConvergence(sol, prevGuess, tol)

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        led.commit(sol, time, dt)
        ledCurrent = led.current(sol, time, dt).coerceAtLeast(0.0)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastIout

    override fun reset() {
        led.reset()
        ledCurrent = 0.0
        lastIout = 0.0
    }

    override fun exportState(): DoubleArray = doubleArrayOf(ledCurrent)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) {
            ledCurrent = state[0].coerceAtLeast(0.0)
        }
    }
}

/**
 * Vacuum triode with the Child-Langmuir 3/2 power law: Ip = K * (Vgk + Vpk / mu)^1.5 for positive argument,
 * zero otherwise. Smooth for Newton-Raphson. Pins: 0=Plate, 1=Grid, 2=Cathode.
 */
class TriodeDevice(
    override val partId: String,
    private val nP: Int,
    private val nG: Int,
    private val nK: Int,
    private val mu: Double = 20.0,
    private val rp: Double = 5000.0
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    // Choose perveance so that the small-signal plate resistance at about Vpk = 250 V, Vgk = -2 V matches rp.
    private val kPerv: Double = run {
        val vArg = 250.0 / mu - 2.0
        // dIp/dVpk = 1.5 * K * vArg^0.5 / mu = 1 / rp  =>  K = mu / (1.5 * rp * sqrt(vArg))
        mu / (1.5 * rp * kotlin.math.sqrt(vArg.coerceAtLeast(1.0)))
    }
    private var lastIp = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vpk = mna.nodeV(guess, nP) - mna.nodeV(guess, nK)
        val vgk = mna.nodeV(guess, nG) - mna.nodeV(guess, nK)
        val arg = vgk + vpk / mu
        if (arg > 1e-6 && vpk > 0.0) {
            val ip = kPerv * arg.pow(1.5)
            val dArg = 1.5 * kPerv * arg.pow(0.5)
            val gm = dArg
            val gp = (dArg / mu).coerceAtLeast(1e-9)
            val iEq = ip - gm * vgk - gp * vpk
            mna.stampConductance(nP, nK, gp)
            mna.stampCurrent(nP, nK, iEq)
            if (nP > 0) { if (nG > 0) mna.addA(nP, nG, gm); if (nK > 0) mna.addA(nP, nK, -gm) }
            if (nK > 0) { if (nG > 0) mna.addA(nK, nG, -gm); if (nK > 0) mna.addA(nK, nK, gm) }
            lastIp = ip
        } else {
            mna.stampConductance(nP, nK, 1e-10)
            lastIp = 0.0
        }
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastIp
    override fun reset() { lastIp = 0.0 }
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
        "triode" -> TriodeDevice(part.id, n0, n1, n2, part.param("vth", 20.0).let { part.param("mu", it) }, part.param("rp", 5000.0))
        else -> null
    }
}
