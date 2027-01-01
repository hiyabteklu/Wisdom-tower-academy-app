package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.PI
import kotlin.math.tanh

/**
 * Railed op-amp with finite bandwidth, as in a real device or SPICE macro-model.
 *
 * Structure (pins: 0 = In+, 1 = In-, 2 = Out, 3 = V+, 4 = V-):
 *   - Input resistance rIn between In+ and In-.
 *   - Gain stage: a controlled current gm * (V+ - V-) into an internal node X loaded by R1 || C1.
 *     DC gain a0 = gm * R1, pole at fp = 1 / (2 pi R1 C1), so GBW = a0 * fp.
 *   - The internal node X is clamped smoothly toward the supply rails with tanh, then
 *     buffered to Out through rOut.
 *
 * Unknowns: branch b0 for the internal node X (drawn as a voltage source equal to the
 * clamped value of the RC node voltage), tracked through a capacitor companion model.
 *
 * Why this matters: a phase-shift oscillator runs where the RC ladder gives 180 degrees.
 * The op-amp pole adds extra phase lag that shifts the frequency a little, and the shift
 * grows gently with loop gain. With an ideal flat-gain op-amp the lag is missing, so the
 * frequency runs away when the feedback resistor rises.
 */
class RealOpAmpDevice(
    override val partId: String,
    private val nPlus: Int,
    private val nMinus: Int,
    private val nOut: Int,
    private val nVdd: Int,
    private val nVss: Int,
    private val railMax: Double = 5.0,
    private val railMin: Double = -5.0,
    gbwHz: Double = 100e6,
    private val dcGain: Double = 1e5,
    private val rIn: Double = 1e9,
    private val rOut: Double = 50.0
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1
    override val isNonlinear: Boolean get() = true

    // Internal RC stage: R1 fixed at 1 kOhm, gm and C1 derived from dcGain and GBW.
    private val r1 = 1_000.0
    private val gm = dcGain / r1
    private val c1 = 1.0 / (2.0 * PI * r1 * (gbwHz / dcGain))

    private var prevVx = 0.0
    private var prevIc = 0.0
    private var lastGeq = 0.0
    private var lastIeq = 0.0

    override fun assignBranches(firstBranch: Int) { branch = firstBranch }

    /**
     * Internal node voltage vx is not a circuit node, so it is solved as branch unknown b:
     * branch row:  vx(b) - (RC-stage response to gm * vDiff) = 0
     * The RC stage uses a companion model:
     *   geq = 1/R1 + C1/dt (backward Euler) or 1/R1 + 2 C1/dt (trapezoidal)
     *   geq * vx = gm * vDiff + ieqHist
     * Output: a source of voltage clamp(vx) behind rOut drives the Out node.
     */
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val safeDt = dt.coerceAtLeast(1e-12)
        val trap = mna.integration == IntegrationMethod.TRAPEZOIDAL
        val cEq = if (trap) 2.0 * c1 / safeDt else c1 / safeDt
        lastGeq = 1.0 / r1 + cEq
        lastIeq = if (trap) cEq * prevVx + prevIc else cEq * prevVx

        // Input resistance between In+ and In-.
        mna.stampConductance(nPlus, nMinus, 1.0 / rIn)

        val vp = mna.nodeV(guess, nPlus)
        val vn = mna.nodeV(guess, nMinus)
        val vDiff = vp - vn

        // Unclamped internal voltage from the RC stage, linearised about present guess:
        // vxRaw = (gm * vDiff + lastIeq) / lastGeq
        val vHi = if (nVdd > 0) mna.nodeV(guess, nVdd) else railMax
        val vLo = if (nVss > 0) mna.nodeV(guess, nVss) else railMin
        val mid = 0.5 * (vHi + vLo)
        val half = (0.5 * (vHi - vLo)).coerceAtLeast(1e-3)

        val vxRaw = (gm * vDiff + lastIeq) / lastGeq
        val u = ((vxRaw - mid) / half).coerceIn(-40.0, 40.0)
        val t = tanh(u)
        val vxClamped = mid + half * t
        val slopeClamp = (1.0 - t * t)          // d vxClamped / d vxRaw
        val dRaw = gm / lastGeq                   // d vxRaw / d vDiff
        val slope = slopeClamp * dRaw             // d vxClamped / d vDiff

        // Branch row: vOutSource - slope * (vp - vn) = vxClamped - slope * vDiff
        // vOutSource is the ideal source behind rOut, so branch current flows into Out:
        //   V(out) + rOut * I(branch) - vOutSource = 0
        if (nOut > 0) {
            mna.addA(nOut, branch, 1.0)
            mna.addA(branch, nOut, 1.0)
        }
        mna.addA(branch, branch, rOut)
        if (nPlus > 0) mna.addA(branch, nPlus, -slope)
        if (nMinus > 0) mna.addA(branch, nMinus, slope)
        mna.addB(branch, vxClamped - slope * vDiff)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vp = if (nPlus > 0) sol[nPlus - 1] else 0.0
        val vn = if (nMinus > 0) sol[nMinus - 1] else 0.0
        val vDiff = vp - vn
        val safeDt = dt.coerceAtLeast(1e-12)
        // Use the unclamped RC state so the pole keeps its true dynamics.
        val vxNew = (gm * vDiff + lastIeq) / lastGeq
        val limited = vxNew.coerceIn(railMin * 4.0, railMax * 4.0)
        val cEq = c1 / safeDt
        prevIc = cEq * (limited - prevVx)
        prevVx = limited
    }

    override fun reset() {
        prevVx = 0.0
        prevIc = 0.0
        lastGeq = 0.0
        lastIeq = 0.0
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0

    override fun exportState(): DoubleArray = doubleArrayOf(prevVx, prevIc)

    override fun importState(state: DoubleArray) {
        if (state.size >= 2 && state[0].isFinite() && state[1].isFinite()) {
            prevVx = state[0]
            prevIc = state[1]
        }
    }
}
