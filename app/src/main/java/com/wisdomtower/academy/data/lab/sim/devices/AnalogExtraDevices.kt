package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.abs

/**
 * Controlled sources (VCVS, VCCS, CCVS, CCCS), transformers, relay, and DC motor.
 */

/** Voltage-controlled voltage source: V(out+,out-) = gain * V(c+,c-). Pins: 0=out+, 1=out-, 2=c+, 3=c-. */
class VcvsDevice(
    override val partId: String,
    private val nOp: Int, private val nOn: Int,
    private val nCp: Int, private val nCn: Int,
    private val gain: Double
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { branch = firstBranch }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        if (nOp > 0) { mna.addA(nOp, branch, 1.0); mna.addA(branch, nOp, 1.0) }
        if (nOn > 0) { mna.addA(nOn, branch, -1.0); mna.addA(branch, nOn, -1.0) }
        if (nCp > 0) mna.addA(branch, nCp, -gain)
        if (nCn > 0) mna.addA(branch, nCn, gain)
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0
}

/** Voltage-controlled current source: I(out+->out-) = gm * V(c+,c-). Pins: 0=out+, 1=out-, 2=c+, 3=c-. */
class VccsDevice(
    override val partId: String,
    private val nOp: Int, private val nOn: Int,
    private val nCp: Int, private val nCn: Int,
    private val gm: Double
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        if (nOp > 0) {
            if (nCp > 0) mna.addA(nOp, nCp, gm)
            if (nCn > 0) mna.addA(nOp, nCn, -gm)
        }
        if (nOn > 0) {
            if (nCp > 0) mna.addA(nOn, nCp, -gm)
            if (nCn > 0) mna.addA(nOn, nCn, gm)
        }
    }
}

/** Current-controlled voltage source: V(out+,out-) = rTrans * I(c+->c-). */
class CcvsDevice(
    override val partId: String,
    private val nOp: Int, private val nOn: Int,
    private val nCp: Int, private val nCn: Int,
    private val rTrans: Double
) : SimDevice {
    private var bSense = -1
    private var bOut = -1
    override val extraBranches: Int get() = 2
    override fun assignBranches(firstBranch: Int) { bSense = firstBranch; bOut = firstBranch + 1 }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampVoltageSource(nCp, nCn, bSense, 0.0)
        if (nOp > 0) { mna.addA(nOp, bOut, 1.0); mna.addA(bOut, nOp, 1.0) }
        if (nOn > 0) { mna.addA(nOn, bOut, -1.0); mna.addA(bOut, nOn, -1.0) }
        mna.addA(bOut, bSense, -rTrans)
    }
}

/** Current-controlled current source: I(out+->out-) = gain * I(c+->c-). */
class CccsDevice(
    override val partId: String,
    private val nOp: Int, private val nOn: Int,
    private val nCp: Int, private val nCn: Int,
    private val gain: Double
) : SimDevice {
    private var bSense = -1
    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { bSense = firstBranch }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampVoltageSource(nCp, nCn, bSense, 0.0)
        if (nOp > 0) mna.addA(nOp, bSense, gain)
        if (nOn > 0) mna.addA(nOn, bSense, -gain)
    }
}

/**
 * Transformer with turns ratio N = Ns / Np (pins: 0=P+, 1=P-, 2=S+, 3=S-).
 *
 * Real behaviour modelled:
 *  - Finite magnetising inductance Lm across the primary, so DC is blocked and the primary draws
 *    magnetising current at no load.
 *  - Winding resistances Rp (primary, in series) and Rs (secondary, in series), so the secondary
 *    voltage sags under load and the primary sees copper loss.
 *
 * Unknown branches: bP = primary terminal current (into P+), bM = magnetising current, bS = secondary current.
 * The ideal-transformer constraint is applied to the internal winding voltages (after Rp and Rs).
 * To keep the matrix small, Rp and Rs are folded into the branch equations.
 *
 *   Primary loop:    V(P+,P-) = Rp * bP + Vp_int,  bP = bM + ip_ideal
 *   Ideal coupling:  Vs_int = N * Vp_int,          ip_ideal = -N * is   (is flows out of S+)
 *   Secondary loop:  Vs_int = V(S+,S-) + Rs * is
 */
class TransformerDevice(
    override val partId: String,
    private val nPp: Int, private val nPn: Int,
    private val nSp: Int, private val nSn: Int,
    private val ratio: Double,
    lm: Double = 2.0,
    private val rPri: Double = 0.5,
    private val rSec: Double = 0.5
) : SimDevice {
    private val lMag = lm.coerceAtLeast(1e-6)
    private var bP = -1   // primary terminal current
    private var bS = -1   // secondary terminal current (flows S+ -> external load)
    override val extraBranches: Int get() = 2
    override fun assignBranches(firstBranch: Int) { bP = firstBranch; bS = firstBranch + 1 }

    private var prevIm = 0.0   // magnetising current
    private var prevVm = 0.0   // voltage across Lm

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val h = dt.coerceAtLeast(1e-12)
        val trap = mna.integration == IntegrationMethod.TRAPEZOIDAL
        val geqLm = (if (trap) h / (2.0 * lMag) else h / lMag) // dim: A per V of the inductor companion

        // Primary terminal current bP enters P+ and leaves P-.
        if (nPp > 0) { mna.addA(nPp, bP, 1.0) }
        if (nPn > 0) { mna.addA(nPn, bP, -1.0) }
        // Secondary terminal current bS leaves S+ through the winding toward the load: KCL at S+ sees +bS out of the part.
        if (nSp > 0) { mna.addA(nSp, bS, 1.0) }
        if (nSn > 0) { mna.addA(nSn, bS, -1.0) }

        // Row bP: terminal-primary equation. Vp_int = V(P+,P-) - Rp * bP.
        // Ideal power balance: Vp_int * (bP - im) + Vs_int * (-bS)... use the ampere-turn form directly:
        //   bP - im = -N * (-bS) is wrong sign-wise, so express ampere turns on terminal currents:
        //   Np * (bP - im) = Ns * (-bS') with bS' = current leaving S+ into the load, i.e. bP - im = -N * (-bS) * -1
        // Final relation used: (bP - im) = -ratio * bS  where im = magnetising current (from Lm companion).
        // im = prevIm + geqLm * (Vp_int - histTerm), expressed via Vp_int = V(P+,P-) - Rp*bP.
        val hist = if (trap) prevVm else 0.0
        // im = prevIm + geqLm * (Vp_int + hist)  (trap uses average of old and new voltage)
        // Row: bP - [prevIm + geqLm*(Vpp - Vpn - Rp*bP + hist)] + ratio*bS = 0
        mna.addA(bP, bP, 1.0 + geqLm * rPri)
        if (nPp > 0) mna.addA(bP, nPp, -geqLm)
        if (nPn > 0) mna.addA(bP, nPn, geqLm)
        mna.addA(bP, bS, ratio)
        mna.addB(bP, prevIm + geqLm * hist)

        // Row bS: secondary voltage. Vs_int = N * Vp_int ; V(S+,S-) = Vs_int - Rs * bS
        //   V(S+) - V(S-) - N*(V(P+) - V(P-) - Rp*bP) + Rs*bS = 0
        if (nSp > 0) mna.addA(bS, nSp, 1.0)
        if (nSn > 0) mna.addA(bS, nSn, -1.0)
        if (nPp > 0) mna.addA(bS, nPp, -ratio)
        if (nPn > 0) mna.addA(bS, nPn, ratio)
        mna.addA(bS, bP, ratio * rPri)
        mna.addA(bS, bS, rSec)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val h = dt.coerceAtLeast(1e-12)
        val trap = false
        val vpp = if (nPp > 0) sol[nPp - 1] else 0.0
        val vpn = if (nPn > 0) sol[nPn - 1] else 0.0
        val ip = if (bP > 0 && bP <= sol.size) sol[bP - 1] else 0.0
        val vInt = (vpp - vpn) - rPri * ip
        prevIm += (h / lMag) * vInt
        prevVm = vInt
        if (trap) prevIm += 0.0
    }

    override fun reset() { prevIm = 0.0; prevVm = 0.0 }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (bP > 0 && bP <= sol.size) sol[bP - 1] else 0.0

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val ip = current(sol, time, dt)
        val isec = if (bS > 0 && bS <= sol.size) sol[bS - 1] else 0.0
        return ip * ip * rPri + isec * isec * rSec
    }

    override fun exportState(): DoubleArray = doubleArrayOf(prevIm, prevVm)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            prevIm = state[0]; prevVm = state[1]
        }
    }
}

/** Center-tapped transformer (0=P+, 1=P-, 2=S+, 3=CT, 4=S-): two real half-secondaries sharing one core. */
class CenterTapTransformerDevice(
    override val partId: String,
    nPp: Int, nPn: Int, nSp: Int, nCt: Int, nSn: Int,
    ratio: Double
) : SimDevice {
    private val top = TransformerDevice("${partId}_t", nPp, nPn, nSp, nCt, ratio * 0.5)
    private val bot = TransformerDevice("${partId}_b", nPp, nPn, nCt, nSn, ratio * 0.5, lm = 4.0)
    override val extraBranches: Int get() = 4
    override fun assignBranches(firstBranch: Int) {
        top.assignBranches(firstBranch)
        bot.assignBranches(firstBranch + 2)
    }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        top.stamp(mna, time, dt, guess)
        bot.stamp(mna, time, dt, guess)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        top.commit(sol, time, dt)
        bot.commit(sol, time, dt)
    }
    override fun reset() { top.reset(); bot.reset() }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = top.current(sol, time, dt)
    override fun exportState(): DoubleArray? {
        val a = top.exportState() ?: return null
        val b = bot.exportState() ?: return null
        return a + b
    }
    override fun importState(state: DoubleArray) {
        if (state.size >= 4) {
            top.importState(state.copyOfRange(0, 2))
            bot.importState(state.copyOfRange(2, 4))
        }
    }
}

/**
 * Electromagnetic relay (0=Coil+, 1=Coil-, 2=COM, 3=NC, 4=NO).
 * The coil is a real R-L branch, so its current rises with time constant L/R instead of jumping.
 * Contacts have hysteresis (pull-in vs drop-out) and a closed-contact resistance of 0.1 ohm.
 */
class RelayDevice(
    override val partId: String,
    private val nC1: Int, private val nC2: Int,
    private val nCom: Int, private val nNc: Int, private val nNo: Int,
    private val rCoil: Double = 100.0,
    private val vPull: Double = 3.5,
    lCoil: Double = 0.05
) : SimDevice {
    private val coil = InductorDevice("${partId}_coil", nC1, nC2, lCoil, rCoil.coerceAtLeast(10.0))
    private var energized = false
    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { coil.assignBranches(firstBranch) }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        coil.stamp(mna, time, dt, guess)
        mna.stampConductance(nCom, nNc, if (energized) 1e-12 else 10.0)
        mna.stampConductance(nCom, nNo, if (energized) 10.0 else 1e-12)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        coil.commit(sol, time, dt)
        val iCoil = abs(coil.current(sol, time, dt))
        val iPull = vPull / rCoil.coerceAtLeast(10.0)
        energized = if (energized) iCoil >= iPull * 0.5 else iCoil >= iPull
    }
    override fun reset() { coil.reset(); energized = false }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = coil.current(sol, time, dt)
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (energized) "ON" else "OFF"
    override fun exportState(): DoubleArray? {
        val s = coil.exportState() ?: return null
        return doubleArrayOf(s[0], s[1], if (energized) 1.0 else 0.0)
    }
    override fun importState(state: DoubleArray) {
        if (state.size >= 3) {
            coil.importState(doubleArrayOf(state[0], state[1]))
            energized = state[2] >= 0.5
        }
    }
}

/**
 * Permanent-magnet DC motor. Electrical side: armature resistance Ra in series with armature
 * inductance La and the back-EMF Ke * omega. Mechanical side: J domega/dt = Kt * i - B * omega,
 * with Kt = Ke in SI units. A motor that is stalled draws V / Ra, and a free-running motor
 * settles where back-EMF nearly equals the supply.
 */
class DcMotorDevice(
    override val partId: String,
    private val nPos: Int, private val nNeg: Int,
    private val rArm: Double = 5.0,
    private val ke: Double = 0.05
) : SimDevice {
    private val ra = rArm.coerceAtLeast(0.1)
    private val la = 2e-3
    private val inertia = 2e-5       // kg m^2
    private val viscous = 1e-5       // N m s
    private val coil = InductorDevice("${partId}_arm", nPos, nNeg, la, ra)
    private var omega = 0.0          // rad/s
    private var lastI = 0.0

    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { coil.assignBranches(firstBranch) }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        coil.stamp(mna, time, dt, guess)
        // Back-EMF opposes the applied voltage: an EMF of Ke*omega in series with the armature.
        // In the branch row it appears as an extra RHS term Ke*omega (voltage the winding must overcome).
        val emf = ke * omega
        coil.let { mna.addB(coilBranch(), -emf) }
    }

    private var branchIdx = -1
    private fun coilBranch(): Int = branchIdx

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        coil.commit(sol, time, dt)
        lastI = coil.current(sol, time, dt)
        val torque = ke * lastI
        omega += (torque - viscous * omega) * dt / inertia
        omega = omega.coerceIn(-5000.0, 5000.0)
    }

    override fun reset() { coil.reset(); omega = 0.0; lastI = 0.0 }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "${(omega * 9.549).toInt()} RPM"
    override fun exportState(): DoubleArray? {
        val s = coil.exportState() ?: return null
        return doubleArrayOf(s[0], s[1], omega)
    }
    override fun importState(state: DoubleArray) {
        if (state.size >= 3 && state[2].isFinite()) {
            coil.importState(doubleArrayOf(state[0], state[1]))
            omega = state[2]
        }
    }

    init { /* branchIdx is set when branches are assigned */ }
    fun bindBranch(first: Int) { branchIdx = first }
}

internal fun buildAnalogExtraDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n = { i: Int -> nodeOf(i) }
    return when (part.type) {
        "vcvs" -> VcvsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gain", 2.0))
        "vccs" -> VccsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gm", 0.01))
        "ccvs" -> CcvsDevice(part.id, n(0), n(1), n(2), n(3), part.param("rm", 100.0))
        "cccs" -> CccsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gain", 2.0))
        "transformer" -> TransformerDevice(part.id, n(0), n(1), n(2), n(3), part.param("ratio", 1.0), part.param("lm", 2.0), part.param("rp", 0.5), part.param("rs", 0.5))
        "transformer_ct" -> CenterTapTransformerDevice(part.id, n(0), n(1), n(2), n(3), n(4), part.param("ratio", 1.0))
        "relay" -> RelayDevice(part.id, n(0), n(1), n(2), n(3), n(4), part.param("r", 100.0), part.param("v", 3.5))
        "dc_motor" -> DcMotorDevice(part.id, n(0), n(1), part.param("r", 5.0), part.param("ke", 0.05))
        else -> null
    }
}
