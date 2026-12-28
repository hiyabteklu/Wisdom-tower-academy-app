package com.wisdomtower.academy.data.lab.sim

import com.wisdomtower.academy.data.lab.model.IntegrationMethod

/** Plain-language simulation errors shown in the lab UI. */
sealed class LabError(val message: String) {
    object MissingGround : LabError("Add a ground")
    object ShortCircuitedSource : LabError("Voltage source is short-circuited")
    object Unsolvable : LabError("This circuit cannot be solved")
    object NoParts : LabError("Add parts to begin simulating")
}

/**
 * Reusable Modified Nodal Analysis matrix & RHS vector (node 0 = ground, omitted from matrix).
 * Indices 0..(size-1) map directly to unknown number 1..size:
 *  - Unknowns 1..nodeCount: node voltages
 *  - Unknowns (nodeCount+1)..size: branch currents allocated for voltage sources, inductors, op-amps, etc.
 */
class MnaSystem(var size: Int, var nodeCount: Int, var integration: IntegrationMethod = IntegrationMethod.BACKWARD_EULER) {
    var matrix = DoubleArray(size * size)
    var rhs = DoubleArray(size)

    fun reset(newSize: Int, newNodeCount: Int, method: IntegrationMethod) {
        size = newSize
        nodeCount = newNodeCount
        integration = method
        val needed = newSize * newSize
        if (matrix.size < needed) matrix = DoubleArray(needed)
        if (rhs.size < newSize) rhs = DoubleArray(newSize)
        java.util.Arrays.fill(matrix, 0, needed, 0.0)
        java.util.Arrays.fill(rhs, 0, newSize, 0.0)
    }

    /** Add [value] at 1-based unknown index (row, col). Ignores ground (<= 0). */
    fun addA(row: Int, col: Int, value: Double) {
        if (row <= 0 || col <= 0 || row > size || col > size) return
        matrix[(row - 1) * size + (col - 1)] += value
    }

    /** Add [value] to RHS at 1-based unknown index. Ignores ground (<= 0). */
    fun addB(row: Int, value: Double) {
        if (row <= 0 || row > size) return
        rhs[row - 1] += value
    }

    /** Stamp a conductance [g] (1/R) between nodes [n1] and [n2]. */
    fun stampConductance(n1: Int, n2: Int, g: Double) {
        if (n1 == n2 || g == 0.0) return
        if (n1 > 0) addA(n1, n1, g)
        if (n2 > 0) addA(n2, n2, g)
        if (n1 > 0 && n2 > 0) {
            addA(n1, n2, -g)
            addA(n2, n1, -g)
        }
    }

    /** Stamp an independent current source of [current] flowing FROM [nFrom] TO [nTo]. */
    fun stampCurrent(nFrom: Int, nTo: Int, current: Double) {
        if (nFrom > 0) addB(nFrom, -current)
        if (nTo > 0) addB(nTo, current)
    }

    /**
     * Stamp an independent voltage source of value [voltage] = V([nPos]) - V([nNeg]),
     * using extra branch current unknown [branch].
     */
    fun stampVoltageSource(nPos: Int, nNeg: Int, branch: Int, voltage: Double) {
        if (nPos > 0) {
            addA(nPos, branch, 1.0)
            addA(branch, nPos, 1.0)
        }
        if (nNeg > 0) {
            addA(nNeg, branch, -1.0)
            addA(branch, nNeg, -1.0)
        }
        addB(branch, voltage)
    }

    /**
     * Stamp a diode / PN junction linearized at [vd] with current [id] and derivative conductance [gd].
     * Uses equivalent Norton model: conductance gd in parallel with current source (id - gd * vd) flowing nP -> nN.
     */
    fun stampNonlinearBranch(nP: Int, nN: Int, id: Double, gd: Double, vd: Double) {
        stampConductance(nP, nN, gd)
        val ieq = id - gd * vd
        stampCurrent(nP, nN, ieq)
    }

    /** Helper to read voltage at 1-based node (0 = ground = 0.0 V). */
    fun nodeV(sol: DoubleArray, node: Int): Double = if (node <= 0 || node > size) 0.0 else sol[node - 1]
}

/**
 * Interface implemented by every simulated component family.
 * [extraBranches] declares how many extra current unknowns this device needs in the MNA matrix.
 */
interface SimDevice {
    val partId: String
    val extraBranches: Int get() = 0
    val isNonlinear: Boolean get() = false

    /** Called once after extra branch unknowns are assigned. */
    fun assignBranches(firstBranch: Int) {}

    /** Stamps this device's linear (or NR-linearized) contribution into [mna]. */
    fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray)

    /** Optional Newton-Raphson convergence check; return false if junction voltage changed > tol. */
    fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean = true

    /** Optional Newton-Raphson step limiting: adjust [nextGuess] in-place before next NR iteration. */
    fun limitStep(nextGuess: DoubleArray, prevGuess: DoubleArray) {}

    /** Called once per converged time step to commit reactive/digital state. */
    fun commit(sol: DoubleArray, time: Double, dt: Double) {}

    /** Resets internal state (charges, flux, flip-flops, timers) back to t = 0. */
    fun reset() {}

    /** Estimated branch current (amps) for dot animation and meters. */
    fun current(sol: DoubleArray, time: Double, dt: Double): Double = 0.0

    /** Optional readout string for meters/probes/displays (e.g. "5.00 V", "30.0 mA", "1"). */
    fun readout(sol: DoubleArray, time: Double, dt: Double): String? = null

    /** Instantaneous power dissipation (W) for overload warnings; negative for active sources. */
    fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double = 0.0

    /** Export reactive/internal state so edits can carry charge, flux, and timer state across rebuilds. */
    fun exportState(): DoubleArray? = null

    /** Restore reactive/internal state exported by the same device type. */
    fun importState(state: DoubleArray) {}
}

/** Snapshot published from the background simulation thread to the Compose UI (~30 fps). */
data class LabSnapshot(
    val timeSec: Double = 0.0,
    val running: Boolean = false,
    val nodeVoltages: Map<Int, Double> = emptyMap(),
    val wireVoltages: Map<String, Double> = emptyMap(),
    val partCurrents: Map<String, Double> = emptyMap(),
    val partReadouts: Map<String, String> = emptyMap(),
    val partPowers: Map<String, Double> = emptyMap(),
    val overloadedParts: Set<String> = emptySet(),
    val burnedParts: Set<String> = emptySet(),
    val logicOutputs: Map<String, Int> = emptyMap(),
    val error: LabError? = null,
    val stepCount: Long = 0L
)
