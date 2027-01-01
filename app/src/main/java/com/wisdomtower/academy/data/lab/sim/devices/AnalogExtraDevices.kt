package com.wisdomtower.academy.data.lab.sim.devices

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
 * Real behaviour: finite magnetising inductance Lm across the internal primary (so DC is blocked and the
 * primary draws magnetising current at no load), plus primary and secondary winding resistance (so the
 * secondary sags under load).
 *
 * Unknowns: bP = current into P+ (out of P-), bS = current out of S+ (into the load, back into S-).
 * Sign convention: positive bS means the secondary is delivering power.
 *
 *   Internal primary voltage:   Vp = V(P+) - V(P-) - Rp * bP
 *   Magnetising current:        im = im_prev + (dt / Lm) * Vp        (backward Euler)
 *   Ampere turns:               bP = im + N * bS
 *   Ideal voltage coupling:     V(S+) - V(S-) = N * Vp - Rs * bS
 *
 * Substituting im into the ampere-turn row gives a single linear row per unknown.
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
    private var bP = -1
    private var bS = -1
    override val extraBranches: Int get() = 2
    override fun assignBranches(firstBranch: Int) { bP = firstBranch; bS = firstBranch + 1 }

    private var prevIm = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val k = dt.coerceAtLeast(1e-12) / lMag

        // KCL: bP flows into P+ and out of P-. bS flows out of S+ into the load and back into S-.
        // Node equations sum currents leaving the node through devices, so the part draws +bP at P+, -bP at P-,
        // and supplies bS at S+ (draws -bS) and takes bS at S- (draws +bS).
        if (nPp > 0) mna.addA(nPp, bP, 1.0)
        if (nPn > 0) mna.addA(nPn, bP, -1.0)
        if (nSp > 0) mna.addA(nSp, bS, -1.0)
        if (nSn > 0) mna.addA(nSn, bS, 1.0)

        // Row bP:  bP - N*bS - k*(Vpp - Vpn - Rp*bP) = prevIm
        mna.addA(bP, bP, 1.0 + k * rPri)
        mna.addA(bP, bS, -ratio)
        if (nPp > 0) mna.addA(bP, nPp, -k)
        if (nPn > 0) mna.addA(bP, nPn, k)
        mna.addB(bP, prevIm)

        // Row bS:  V(S+) - V(S-) - N*(Vpp - Vpn - Rp*bP) + Rs*bS = 0
        if (nSp > 0) mna.addA(bS, nSp, 1.0)
        if (nSn > 0) mna.addA(bS, nSn, -1.0)
        if (nPp > 0) mna.addA(bS, nPp, -ratio)
        if (nPn > 0) mna.addA(bS, nPn, ratio)
        mna.addA(bS, bP, ratio * rPri)
        mna.addA(bS, bS, rSec)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vpp = if (nPp > 0) sol[nPp - 1] else 0.0
        val vpn = if (nPn > 0) sol[nPn - 1] else 0.0
        val ip = if (bP > 0 && bP <= sol.size) sol[bP - 1] else 0.0
        val vInt = (vpp - vpn) - rPri * ip
        prevIm += (dt.coerceAtLeast(1e-12) / lMag) * vInt
    }

    override fun reset() { prevIm = 0.0 }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (bP > 0 && bP <= sol.size) sol[bP - 1] else 0.0

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        val ip = current(sol, time, dt)
        val isec = if (bS > 0 && bS <= sol.size) sol[bS - 1] else 0.0
        return ip * ip * rPri + isec * isec * rSec
    }

    override fun exportState(): DoubleArray = doubleArrayOf(prevIm)

    override fun importState(state: DoubleArray) {
        if (state.isNotEmpty() && state[0].isFinite()) prevIm = state[0]
    }
}

/** Center-tapped transformer (0=P+, 1=P-, 2=S+, 3=CT, 4=S-): two half-secondaries on one core. */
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
    override fun exportState(): DoubleArray {
        return (top.exportState() ?: DoubleArray(1)) + (bot.exportState() ?: DoubleArray(1))
    }
    override fun importState(state: DoubleArray) {
        if (state.size >= 2) {
            top.importState(doubleArrayOf(state[0]))
            bot.importState(doubleArrayOf(state[1]))
        }
    }
}

/**
 * Electromagnetic relay (0=Coil+, 1=Coil-, 2=COM, 3=NC, 4=NO).
 * The coil is a real R-L branch, so its current rises with time constant L/R instead of jumping.
 * Contacts have hysteresis (pull-in vs drop-out).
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
    override fun exportState(): DoubleArray {
        val s = coil.exportState() ?: doubleArrayOf(0.0, 0.0)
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
 * inductance La, with back-EMF Ke * omega opposing the supply. Mechanical side:
 * J d(omega)/dt = Kt * i - B * omega, with Kt = Ke in SI units. A stalled motor draws V / Ra, and a
 * free-running motor settles where the back-EMF nearly equals the supply.
 *
 * The armature branch equation is  V(n+) - V(n-) = Ra*i + La*di/dt + Ke*omega, so the back-EMF
 * is moved to the right-hand side of the inductor branch row as a known voltage each step.
 */
class DcMotorDevice(
    override val partId: String,
    private val nPos: Int, private val nNeg: Int,
    rArm: Double = 5.0,
    private val ke: Double = 0.05
) : SimDevice {
    private val ra = rArm.coerceAtLeast(0.1)
    private val la = 2e-3
    private val inertia = 2e-5
    private val viscous = 1e-5
    private val coil = InductorDevice("${partId}_arm", nPos, nNeg, la, ra)
    private var branch = -1
    private var omega = 0.0
    private var lastI = 0.0

    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) {
        branch = firstBranch
        coil.assignBranches(firstBranch)
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        coil.stamp(mna, time, dt, guess)
        // Inductor branch row reads: V(n+) - V(n-) - Req*i = rhs. The back-EMF is part of the drop, so
        // V(n+) - V(n-) - Req*i = rhs + Ke*omega.
        mna.addB(branch, ke * omega)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        coil.commit(sol, time, dt)
        lastI = coil.current(sol, time, dt)
        val torque = ke * lastI
        omega += (torque - viscous * omega) * dt / inertia
        omega = omega.coerceIn(-5000.0, 5000.0)
    }

    override fun reset() { coil.reset(); omega = 0.0; lastI = 0.0 }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double = lastI * lastI * ra
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "${(omega * 9.549).toInt()} RPM"
    override fun exportState(): DoubleArray {
        val s = coil.exportState() ?: doubleArrayOf(0.0, 0.0)
        return doubleArrayOf(s[0], s[1], omega)
    }
    override fun importState(state: DoubleArray) {
        if (state.size >= 3 && state[2].isFinite()) {
            coil.importState(doubleArrayOf(state[0], state[1]))
            omega = state[2]
        }
    }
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
