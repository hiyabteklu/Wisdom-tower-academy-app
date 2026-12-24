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
        // 0 V sense branch
        mna.stampVoltageSource(nCp, nCn, bSense, 0.0)
        // Output voltage = rTrans * iSense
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

/** Ideal transformer with turns ratio N = Ns / Np (pins: 0=P+, 1=P-, 2=S+, 3=S-). */
class TransformerDevice(
    override val partId: String,
    private val nPp: Int, private val nPn: Int,
    private val nSp: Int, private val nSn: Int,
    private val ratio: Double
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1
    override fun assignBranches(firstBranch: Int) { branch = firstBranch }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        // V(S+ - S-) = ratio * V(P+ - P-), I_p = -ratio * I_s
        if (nSp > 0) { mna.addA(nSp, branch, 1.0); mna.addA(branch, nSp, 1.0) }
        if (nSn > 0) { mna.addA(nSn, branch, -1.0); mna.addA(branch, nSn, -1.0) }
        if (nPp > 0) { mna.addA(nPp, branch, -ratio); mna.addA(branch, nPp, -ratio) }
        if (nPn > 0) { mna.addA(nPn, branch, ratio); mna.addA(branch, nPn, ratio) }
    }
    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0
}

/** Center-tapped transformer (0=P+, 1=P-, 2=S+, 3=CT, 4=S-). */
class CenterTapTransformerDevice(
    override val partId: String,
    nPp: Int, nPn: Int, nSp: Int, nCt: Int, nSn: Int,
    ratio: Double
) : SimDevice {
    private val top = TransformerDevice("${partId}_t", nPp, nPn, nSp, nCt, ratio * 0.5)
    private val bot = TransformerDevice("${partId}_b", nPp, nPn, nCt, nSn, ratio * 0.5)
    override val extraBranches: Int get() = 2
    override fun assignBranches(firstBranch: Int) {
        top.assignBranches(firstBranch)
        bot.assignBranches(firstBranch + 1)
    }
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        top.stamp(mna, time, dt, guess)
        bot.stamp(mna, time, dt, guess)
    }
}

/** Electromagnetic relay (0=Coil+, 1=Coil-, 2=COM, 3=NC, 4=NO). */
class RelayDevice(
    override val partId: String,
    private val nC1: Int, private val nC2: Int,
    private val nCom: Int, private val nNc: Int, private val nNo: Int,
    private val rCoil: Double = 100.0,
    private val vPull: Double = 3.5
) : SimDevice {
    private var energized = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nC1, nC2, 1.0 / rCoil.coerceAtLeast(10.0))
        mna.stampConductance(nCom, nNc, if (energized) 1e-12 else 1e3)
        mna.stampConductance(nCom, nNo, if (energized) 1e3 else 1e-12)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = abs((if (nC1 > 0) sol[nC1 - 1] else 0.0) - (if (nC2 > 0) sol[nC2 - 1] else 0.0))
        energized = if (energized) v >= vPull * 0.6 else v >= vPull
    }
    override fun reset() { energized = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (energized) "ON" else "OFF"
}

/** Permanent-magnet DC motor (armature resistance + back-EMF omega * Ke). */
class DcMotorDevice(
    override val partId: String,
    private val nPos: Int, private val nNeg: Int,
    private val rArm: Double = 5.0,
    private val ke: Double = 0.05
) : SimDevice {
    private var omega = 0.0 // rad/s
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val g = 1.0 / rArm.coerceAtLeast(0.5)
        mna.stampConductance(nPos, nNeg, g)
        mna.stampCurrent(nPos, nNeg, omega * ke * g)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (nPos > 0) sol[nPos - 1] else 0.0) - (if (nNeg > 0) sol[nNeg - 1] else 0.0)
        val i = (v - omega * ke) / rArm.coerceAtLeast(0.5)
        val torque = ke * i
        val friction = 0.002 * omega
        omega = (omega + (torque - friction) * dt / 0.005).coerceIn(-5000.0, 5000.0)
    }
    override fun reset() { omega = 0.0 }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "${(omega * 9.549).toInt()} RPM"
}

internal fun buildAnalogExtraDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n = { i: Int -> nodeOf(i) }
    return when (part.type) {
        "vcvs" -> VcvsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gain", 2.0))
        "vccs" -> VccsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gm", 0.01))
        "ccvs" -> CcvsDevice(part.id, n(0), n(1), n(2), n(3), part.param("rm", 100.0))
        "cccs" -> CccsDevice(part.id, n(0), n(1), n(2), n(3), part.param("gain", 2.0))
        "transformer" -> TransformerDevice(part.id, n(0), n(1), n(2), n(3), part.param("ratio", 1.0))
        "transformer_ct" -> CenterTapTransformerDevice(part.id, n(0), n(1), n(2), n(3), n(4), part.param("ratio", 1.0))
        "relay" -> RelayDevice(part.id, n(0), n(1), n(2), n(3), n(4), part.param("r", 100.0), part.param("v", 3.5))
        "dc_motor" -> DcMotorDevice(part.id, n(0), n(1), part.param("r", 5.0), part.param("ke", 0.05))
        else -> null
    }
}
