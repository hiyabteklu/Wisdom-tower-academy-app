package com.wisdomtower.academy.data.lab.sim

import com.wisdomtower.academy.data.lab.NetList
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.devices.buildAnalogExtraDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildIcDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildLogicDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildMeterDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildNonlinearDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildPassiveDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildSemiconductorDevice
import com.wisdomtower.academy.data.lab.sim.devices.buildSourceDevice

/**
 * Modified Nodal Analysis (MNA) transient circuit simulator.
 * Pure Kotlin (no `android.*`). Zero heap allocation inside [stepOnce] once sized.
 *
 * Solver settings follow docs/VIRTUAL_LAB_PLAN.md section 3:
 *  - GMIN = 1e-12 S from every node to ground to prevent floating-node singularity.
 *  - Newton-Raphson loop for nonlinear parts: max 100 iterations, tolerance 1e-6 V.
 *  - Default time step 5 us (configurable in [LabSettings.timeStepSec]).
 */
class Simulator(private val circuit: LabCircuit) {
    companion object {
        private const val GMIN = 1e-12
        private const val NR_MAX_ITER = 100
        private const val NR_TOL = 1e-6
    }

    val netList: NetList = NodeBuilder.build(circuit)
    private val devices = ArrayList<SimDevice>(circuit.parts.size)
    private val totalSize: Int
    private val hasNonlinear: Boolean
    private val solver = LinearSolver(32)
    private val mna: MnaSystem
    private var solution: DoubleArray
    private var guess: DoubleArray
    private var nextGuess: DoubleArray
    private var dt: Double = circuit.settings.timeStepSec.coerceIn(1e-9, 0.1)

    var timeSec: Double = 0.0
        private set
    var stepCount: Long = 0L
        private set
    var lastError: LabError? = null
        private set

    init {
        var nextBranch = netList.nodeCount + 1
        var anyNl = false
        for (part in circuit.parts) {
            val dev = createDevice(part) ?: continue
            if (dev.extraBranches > 0) {
                dev.assignBranches(nextBranch)
                nextBranch += dev.extraBranches
            }
            if (dev.isNonlinear) anyNl = true
            devices.add(dev)
        }
        totalSize = nextBranch - 1
        hasNonlinear = anyNl
        mna = MnaSystem(totalSize.coerceAtLeast(1), netList.nodeCount, circuit.settings.integration)
        solution = DoubleArray(totalSize.coerceAtLeast(1))
        guess = DoubleArray(totalSize.coerceAtLeast(1))
        nextGuess = DoubleArray(totalSize.coerceAtLeast(1))
        solver.ensureSize(totalSize.coerceAtLeast(1))

        lastError = validateCircuit()
    }

    private fun validateCircuit(): LabError? {
        if (circuit.parts.isEmpty()) return LabError.NoParts
        if (!netList.hasGround) return LabError.MissingGround
        // Detect direct short-circuit on an ideal voltage source (pos == neg).
        for (part in circuit.parts) {
            if (part.type == "dc_source" || part.type == "ac_source" ||
                part.type == "square_source" || part.type == "triangle_source" ||
                part.type == "sawtooth_source" || part.type == "pulse_source"
            ) {
                val np = netList.nodeOf(part.id, 0)
                val nn = netList.nodeOf(part.id, 1)
                if (np == nn && np >= 0) return LabError.ShortCircuitedSource
            }
        }
        return null
    }

    private fun createDevice(part: LabPart): SimDevice? {
        val nodeOf = { pin: Int -> netList.nodeOf(part.id, pin) }
        return buildPassiveDevice(part, nodeOf)
            ?: buildSourceDevice(part, nodeOf)
            ?: buildNonlinearDevice(part, nodeOf)
            ?: buildSemiconductorDevice(part, nodeOf)
            ?: buildLogicDevice(part, nodeOf)
            ?: buildAnalogExtraDevice(part, nodeOf)
            ?: buildIcDevice(part, nodeOf)
            ?: buildMeterDevice(part, nodeOf)
    }

    /** Reset simulation time and all reactive/digital internal states. */
    fun reset() {
        timeSec = 0.0
        stepCount = 0L
        java.util.Arrays.fill(solution, 0.0)
        java.util.Arrays.fill(guess, 0.0)
        java.util.Arrays.fill(nextGuess, 0.0)
        for (i in 0 until devices.size) devices[i].reset()
        lastError = validateCircuit()
    }

    /** Update integration time step dynamically (1 ns to 0.1 s). */
    fun setTimeStep(newDt: Double) {
        if (newDt.isFinite()) dt = newDt.coerceIn(1e-9, 0.1)
    }

    fun currentTimeStep(): Double = dt

    /** Shortest active AC/periodic source period in seconds, or Double.POSITIVE_INFINITY if DC only. */
    fun shortestSourcePeriodSec(): Double {
        var best = Double.POSITIVE_INFINITY
        for (i in 0 until circuit.parts.size) {
            val part = circuit.parts[i]
            val f = when (part.type) {
                "ac_source", "square_source", "triangle_source", "sawtooth_source", "pulse_source", "antenna" ->
                    part.param("f", 1000.0)
                "am_source", "fm_source" ->
                    part.param("fc", 5000.0)
                "wobbulator" ->
                    part.param("fStop", 5000.0)
                else -> 0.0
            }
            if (f > 0.0 && f.isFinite()) {
                val period = 1.0 / f
                if (period < best) best = period
            }
        }
        return best
    }

    /** Carry time, step count, and reactive/digital device state from [previous] by matching part id. */
    fun carryStateFrom(previous: Simulator) {
        timeSec = previous.timeSec
        stepCount = previous.stepCount
        val saved = previous.exportDeviceStates()
        importDeviceStates(saved)
        // Warm-start solution vector for matching pinned nets so NR converges immediately.
        val n = minOf(solution.size, previous.solution.size)
        for (i in 0 until n) solution[i] = previous.solution[i]
    }

    fun exportDeviceStates(): Map<String, DoubleArray> {
        val out = HashMap<String, DoubleArray>(devices.size)
        for (i in 0 until devices.size) {
            val d = devices[i]
            d.exportState()?.let { out[d.partId] = it }
        }
        return out
    }

    fun importDeviceStates(states: Map<String, DoubleArray>) {
        if (states.isEmpty()) return
        for (i in 0 until devices.size) {
            val d = devices[i]
            states[d.partId]?.let { d.importState(it) }
        }
    }

    /** Advance simulation by [steps] time steps of [dt]. Stops immediately on error. */
    fun step(steps: Int = 1): Boolean {
        if (lastError != null) return false
        for (s in 0 until steps) {
            if (!stepOnce()) return false
        }
        return true
    }

    /** Advance simulation while calling [onStep] after every single solver step (zero-alloc). */
    inline fun stepWithCallback(steps: Int, onStep: (Simulator) -> Unit): Boolean {
        if (lastError != null) return false
        var s = 0
        while (s < steps) {
            if (!stepSingle()) return false
            onStep(this)
            s++
        }
        return true
    }

    /** Public hook used by inline [stepWithCallback]. */
    fun stepSingle(): Boolean = stepOnce()

    /** Advances exactly one time step [dt] with zero heap allocation. */
    private fun stepOnce(): Boolean {
        if (totalSize == 0) return true
        val nNodes = netList.nodeCount
        val method = circuit.settings.integration
        val tNext = timeSec + dt

        if (!hasNonlinear) {
            mna.reset(totalSize, nNodes, method)
            for (i in 1..nNodes) mna.addA(i, i, GMIN)
            for (i in 0 until devices.size) devices[i].stamp(mna, tNext, dt, guess)
            if (!solver.solve(totalSize, mna.matrix, mna.rhs, solution)) {
                lastError = LabError.Unsolvable
                return false
            }
        } else {
            System.arraycopy(solution, 0, guess, 0, totalSize)
            var converged = false
            for (iter in 0 until NR_MAX_ITER) {
                mna.reset(totalSize, nNodes, method)
                for (i in 1..nNodes) mna.addA(i, i, GMIN)
                for (i in 0 until devices.size) devices[i].stamp(mna, tNext, dt, guess)
                if (!solver.solve(totalSize, mna.matrix, mna.rhs, nextGuess)) {
                    lastError = LabError.Unsolvable
                    return false
                }
                for (i in 0 until devices.size) devices[i].limitStep(nextGuess, guess)

                var ok = true
                for (i in 0 until devices.size) {
                    if (!devices[i].checkConvergence(nextGuess, guess, NR_TOL)) {
                        ok = false
                        break
                    }
                }
                if (ok && iter > 0) {
                    var maxDiff = 0.0
                    for (k in 0 until nNodes) {
                        val d = kotlin.math.abs(nextGuess[k] - guess[k])
                        if (d > maxDiff) maxDiff = d
                    }
                    if (maxDiff > NR_TOL) ok = false
                }
                System.arraycopy(nextGuess, 0, guess, 0, totalSize)
                if (ok) {
                    converged = true
                    break
                }
            }
            if (!converged) {
                // Accept damped last guess only if finite, else report error.
                for (k in 0 until totalSize) {
                    if (!guess[k].isFinite()) {
                        lastError = LabError.Unsolvable
                        return false
                    }
                }
            }
            System.arraycopy(guess, 0, solution, 0, totalSize)
        }

        // Guard against any NaN/Inf escaping to UI.
        for (k in 0 until totalSize) {
            if (!solution[k].isFinite()) {
                lastError = LabError.Unsolvable
                return false
            }
        }

        for (i in 0 until devices.size) devices[i].commit(solution, tNext, dt)
        timeSec = tNext
        stepCount++
        return true
    }

    fun nodeVoltage(node: Int): Double = when {
        node <= 0 -> 0.0
        node > totalSize -> 0.0
        else -> solution[node - 1]
    }

    fun pinVoltage(partId: String, pin: Int): Double = nodeVoltage(netList.nodeOf(partId, pin))

    fun netOfPin(partId: String, pin: Int): Int = netList.nodeOf(partId, pin)

    fun wireNet(wireId: String): Int = netList.wireNodes[wireId] ?: -1

    fun partCurrent(partId: String): Double {
        for (i in 0 until devices.size) {
            val d = devices[i]
            if (d.partId == partId) return d.current(solution, timeSec, dt)
        }
        return 0.0
    }

    fun partReadout(partId: String): String? {
        for (i in 0 until devices.size) {
            val d = devices[i]
            if (d.partId == partId) return d.readout(solution, timeSec, dt)
        }
        return null
    }

    /** Creates an immutable snapshot for the Compose UI (~30 fps). */
    fun snapshot(running: Boolean): LabSnapshot {
        val nodeV = HashMap<Int, Double>(netList.nodeCount + 1)
        nodeV[0] = 0.0
        for (n in 1..netList.nodeCount) nodeV[n] = nodeVoltage(n)

        val wireV = HashMap<String, Double>(netList.wireNodes.size)
        for ((wId, n) in netList.wireNodes) wireV[wId] = nodeVoltage(n)

        val currents = HashMap<String, Double>(devices.size)
        val readouts = HashMap<String, String>()
        for (i in 0 until devices.size) {
            val d = devices[i]
            val c = d.current(solution, timeSec, dt)
            if (c.isFinite()) currents[d.partId] = c
            d.readout(solution, timeSec, dt)?.let { readouts[d.partId] = it }
        }
        return LabSnapshot(
            timeSec = timeSec,
            running = running,
            nodeVoltages = nodeV,
            wireVoltages = wireV,
            partCurrents = currents,
            partReadouts = readouts,
            error = lastError,
            stepCount = stepCount
        )
    }
}
