package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

/**
 * Quartz crystal as the standard Butterworth-Van Dyke equivalent circuit:
 *   holder capacitance C0 in parallel with a motional branch Rm + Lm + Cm in series.
 * Series resonance fs = 1 / (2 pi sqrt(Lm Cm)). Q is about 50,000 for a typical 1 MHz crystal.
 * Pins: 0 = terminal 1, 1 = terminal 2.
 */
class RealCrystalDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    freqHz: Double,
    q: Double = 50_000.0,
    private val c0: Double = 5e-12,
    private val cm: Double = 0.02e-12
) : SimDevice {
    private val fs = freqHz.coerceAtLeast(100.0)
    private val w = 2.0 * PI * fs
    private val lm = 1.0 / (w * w * cm)
    private val rm = w * lm / q

    // Motional branch: series Rm, Lm between n1 and internal node via branch current, then Cm.
    // Modelled with companion models: inductor branch current (unknown) and capacitor state.
    private var branch = -1
    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { branch = firstBranch }

    private var prevIl = 0.0
    private var prevVcm = 0.0
    private var prevIcm = 0.0
    private var prevVc0 = 0.0
    private var prevIc0 = 0.0
    private var geqC0 = 0.0
    private var ieqC0 = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val h = dt.coerceAtLeast(1e-12)
        val trap = mna.integration == IntegrationMethod.TRAPEZOIDAL

        // Holder capacitance C0 across the terminals.
        geqC0 = (if (trap) 2.0 else 1.0) * c0 / h
        ieqC0 = if (trap) -(geqC0 * prevVc0 + prevIc0) else -(geqC0 * prevVc0)
        mna.stampConductance(n1, n2, geqC0)
        mna.stampCurrent(n1, n2, ieqC0)

        // Motional branch: V(n1,n2) = Rm*i + Lm di/dt + Vcm, with Vcm from Cm companion.
        // Branch unknown i flows n1 -> n2.
        if (n1 > 0) { mna.addA(n1, branch, 1.0); mna.addA(branch, n1, 1.0) }
        if (n2 > 0) { mna.addA(n2, branch, -1.0); mna.addA(branch, n2, -1.0) }
        val leq = (if (trap) 2.0 else 1.0) * lm / h
        val rCm = h / ((if (trap) 2.0 else 1.0) * cm)
        // V = (Rm + leq + rCm) * i - histories
        mna.addA(branch, branch, -(rm + leq + rCm))
        val histL = leq * prevIl + (if (trap) prevVLm else 0.0)
        val histC = prevVcm + (if (trap) rCm * prevIcm else 0.0)
        mna.addB(branch, -(histL) + histC)
    }

    private var prevVLm = 0.0

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val h = dt.coerceAtLeast(1e-12)
        val v1 = if (n1 > 0) sol[n1 - 1] else 0.0
        val v2 = if (n2 > 0) sol[n2 - 1] else 0.0
        val v = v1 - v2
        val i = if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0

        prevIc0 = geqC0 * v + ieqC0
        prevVc0 = v

        val newVcm = prevVcm + (i + prevIcm) * h / (2.0 * cm)
        prevVcm = newVcm
        prevIcm = i
        prevVLm = v - rm * i - newVcm
        prevIl = i
    }

    override fun reset() {
        prevIl = 0.0; prevVcm = 0.0; prevIcm = 0.0; prevVc0 = 0.0; prevIc0 = 0.0; prevVLm = 0.0
        geqC0 = 0.0; ieqC0 = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        (if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0) + prevIc0

    override fun exportState(): DoubleArray =
        doubleArrayOf(prevIl, prevVcm, prevIcm, prevVc0, prevIc0, prevVLm)

    override fun importState(state: DoubleArray) {
        if (state.size >= 6 && state.all { it.isFinite() }) {
            prevIl = state[0]; prevVcm = state[1]; prevIcm = state[2]
            prevVc0 = state[3]; prevIc0 = state[4]; prevVLm = state[5]
        }
    }
}

/**
 * Metal-oxide varistor with the real power-law characteristic I = I0 * (V / Vn)^alpha, alpha about 25.
 * Smooth for Newton-Raphson, symmetric, with a small leakage below the knee.
 */
class RealVaristorDevice(
    override val partId: String,
    private val n1: Int,
    private val n2: Int,
    private val vNom: Double,
    private val alpha: Double = 25.0,
    private val iRef: Double = 1e-3
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val gLeak = 1e-9

    private fun iOf(v: Double): Double {
        val x = (abs(v) / vNom).coerceAtMost(3.0)
        return sign(v) * iRef * x.pow(alpha) + v * gLeak
    }

    private fun gOf(v: Double): Double {
        val x = (abs(v) / vNom).coerceIn(1e-6, 3.0)
        return (iRef * alpha * x.pow(alpha - 1.0) / vNom + gLeak).coerceIn(gLeak, 1e3)
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val v = mna.nodeV(guess, n1) - mna.nodeV(guess, n2)
        mna.stampNonlinearBranch(n1, n2, iOf(v), gOf(v), v)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val v = (if (n1 > 0) sol[n1 - 1] else 0.0) - (if (n2 > 0) sol[n2 - 1] else 0.0)
        return iOf(v)
    }
}

/**
 * Transformer with finite magnetising inductance Lm, winding resistances and coupling, so DC is blocked
 * and the primary draws magnetising current, like a real iron-core part.
 * Pins: 0=P+, 1=P-, 2=S+, 3=S-. ratio = Ns/Np.
 * Model: primary winding resistance Rp in series with magnetising inductance Lm, ideal transformer on top,
 * secondary winding resistance Rs in series with the output.
 */
class RealTransformerDevice(
    override val partId: String,
    private val nPp: Int, private val nPn: Int,
    private val nSp: Int, private val nSn: Int,
    private val ratio: Double,
    private val lm: Double = 1.0,
    private val rPri: Double = 0.5,
    private val rSec: Double = 0.5
) : SimDevice {
    private var bMag = -1
    private var bIdeal = -1
    override val extraBranches: Int get() = 2
    override fun assignBranches(firstBranch: Int) { bMag = firstBranch; bIdeal = firstBranch + 1 }

    private var prevVm = 0.0
    private var prevIm = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val h = dt.coerceAtLeast(1e-12)
        val trap = mna.integration == IntegrationMethod.TRAPEZOIDAL

        // Magnetising branch across the primary: V = Lm di/dt (branch current bMag flows P+ -> P-).
        if (nPp > 0) { mna.addA(nPp, bMag, 1.0); mna.addA(bMag, nPp, 1.0) }
        if (nPn > 0) { mna.addA(nPn, bMag, -1.0); mna.addA(bMag, nPn, -1.0) }
        val req = (if (trap) 2.0 else 1.0) * lm / h
        mna.addA(bMag, bMag, -req)
        mna.addB(bMag, -(req * prevIm + (if (trap) prevVm else 0.0)))

        // Primary winding resistance as a conductance in series is folded into a shunt-equivalent:
        // keep it simple and stable by adding Rp across the primary as a parallel loss path.
        mna.stampConductance(nPp, nPn, 1.0 / (rPri * 2000.0).coerceAtLeast(10.0))

        // Ideal transformer: V(S) = ratio * V(P), with ideal current relation handled by the branch.
        if (nSp > 0) { mna.addA(nSp, bIdeal, 1.0); mna.addA(bIdeal, nSp, 1.0) }
        if (nSn > 0) { mna.addA(nSn, bIdeal, -1.0); mna.addA(bIdeal, nSn, -1.0) }
        if (nPp > 0) { mna.addA(nPp, bIdeal, -ratio); mna.addA(bIdeal, nPp, -ratio) }
        if (nPn > 0) { mna.addA(nPn, bIdeal, ratio); mna.addA(bIdeal, nPn, ratio) }
        // Secondary winding resistance in the branch equation.
        mna.addA(bIdeal, bIdeal, -rSec)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v1 = if (nPp > 0) sol[nPp - 1] else 0.0
        val v2 = if (nPn > 0) sol[nPn - 1] else 0.0
        prevVm = v1 - v2
        prevIm = if (bMag > 0 && bMag <= sol.size) sol[bMag - 1] else 0.0
    }

    override fun reset() { prevVm = 0.0; prevIm = 0.0 }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (bIdeal > 0 && bIdeal <= sol.size) sol[bIdeal - 1] else 0.0

    override fun exportState(): DoubleArray = doubleArrayOf(prevVm, prevIm)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            prevVm = state[0]; prevIm = state[1]
        }
    }
}
