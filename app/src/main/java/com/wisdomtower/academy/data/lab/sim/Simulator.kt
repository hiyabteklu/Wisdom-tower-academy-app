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
    private val partById = circuit.parts.associateBy { it.id }
    private val burned = HashSet<String>()
    private val partOverheat = HashMap<String, Double>()
    private val totalSize: Int
    private val hasNonlinear: Boolean
    private val solver = LinearSolver(32)
    private val mna: MnaSystem
    private var solution: DoubleArray
    private var guess: DoubleArray
    private var nextGuess: DoubleArray
    private var dt: Double = circuit.settings.timeStepSec.coerceIn(1e-9, 0.1)

    val currentTimeStepSec: Double get() = dt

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

    /** Adjust simulation step size smoothly without discarding reactive state. */
    fun setTimeStep(newDtSec: Double) {
        if (newDtSec.isFinite()) {
            dt = newDtSec.coerceIn(1e-9, 0.05)
        }
    }

    /** Shortest periodic waveform period in seconds across all sources, or null if purely DC. */
    fun shortestSourcePeriodSec(): Double? {
        var minPeriod = Double.POSITIVE_INFINITY
        for (part in circuit.parts) {
            val f = when (part.type) {
                "ac_source", "square_source", "triangle_source", "sawtooth_source",
                "pulse_source", "audio_input", "microphone", "antenna" -> part.param("f", 0.0)
                "am_source", "fm_source" -> part.param("fc", 0.0)
                "wobbulator" -> maxOf(part.param("fStart", 0.0), part.param("fStop", 0.0))
                else -> 0.0
            }
            if (f > 0.0 && f.isFinite()) {
                val p = 1.0 / f
                if (p < minPeriod) minPeriod = p
            }
        }
        return if (minPeriod.isFinite()) minPeriod else null
    }

    /** Carry reactive state (capacitor charge, inductor flux, 555 latch, clock, burned parts) from [prev]. */
    fun carryStateFrom(prev: Simulator) {
        timeSec = prev.timeSec
        stepCount = prev.stepCount
        burned.addAll(prev.burned.filter { it in partById })
        val prevById = HashMap<String, SimDevice>(prev.devices.size)
        for (i in 0 until prev.devices.size) {
            val d = prev.devices[i]
            prevById[d.partId] = d
        }
        for (i in 0 until devices.size) {
            val cur = devices[i]
            val old = prevById[cur.partId] ?: continue
            if (old::class == cur::class) {
                val exported = old.exportState()
                if (exported != null) cur.importState(exported)
            }
        }
        // Seed NR initial guess from previous node voltages where part pin nodes still align
        for (part in circuit.parts) {
            val def = com.wisdomtower.academy.data.lab.PartCatalog.get(part.type) ?: continue
            for (pin in def.pins) {
                val newN = netList.nodeOf(part.id, pin.index)
                val oldN = prev.netList.nodeOf(part.id, pin.index)
                if (newN in 1..netList.nodeCount && oldN in 1..prev.netList.nodeCount) {
                    val v = prev.solution[oldN - 1]
                    if (v.isFinite()) {
                        solution[newN - 1] = v
                        guess[newN - 1] = v
                    }
                }
            }
        }
    }

    private fun validateCircuit(): LabError? {
        if (circuit.parts.isEmpty()) return LabError.NoParts
        if (!netList.hasGround) return LabError.MissingGround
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

    private fun stampDeviceOrOpen(d: SimDevice, tNext: Double, guessArr: DoubleArray) {
        if (d.partId in burned) {
            val n0 = netList.nodeOf(d.partId, 0)
            val n1 = netList.nodeOf(d.partId, 1)
            mna.stampConductance(n0, n1, 1e-12)
        } else {
            d.stamp(mna, tNext, dt, guessArr)
        }
    }

    /** Reset simulation time, burned parts, and all reactive/digital internal states. */
    fun reset() {
        timeSec = 0.0
        stepCount = 0L
        burned.clear()
        partOverheat.clear()
        java.util.Arrays.fill(solution, 0.0)
        java.util.Arrays.fill(guess, 0.0)
        java.util.Arrays.fill(nextGuess, 0.0)
        for (i in 0 until devices.size) devices[i].reset()
        lastError = validateCircuit()
    }

    /** Advance simulation by [steps] time steps of [dt]. Stops immediately on error. */
    fun step(steps: Int = 1): Boolean {
        if (lastError != null) return false
        for (s in 0 until steps) {
            if (!stepOnce()) return false
        }
        return true
    }

    /** Advance exactly one step; returns false on solver error. */
    fun stepSingle(): Boolean {
        if (lastError != null) return false
        return stepOnce()
    }

    /** Advance up to [steps] time steps, invoking [onStep] after every committed step (zero extra allocations). */
    fun stepWithCallback(steps: Int, onStep: (Simulator) -> Unit): Boolean {
        if (lastError != null) return false
        for (s in 0 until steps) {
            if (!stepOnce()) return false
            onStep(this)
        }
        return true
    }

    /** Advances exactly one time step [dt] with zero heap allocation. */
    private fun stepOnce(): Boolean {
        if (totalSize == 0) return true
        val nNodes = netList.nodeCount
        val method = circuit.settings.integration
        val tNext = timeSec + dt

        if (!hasNonlinear) {
            mna.reset(totalSize, nNodes, method)
            for (i in 1..nNodes) mna.addA(i, i, GMIN)
            for (i in 0 until devices.size) stampDeviceOrOpen(devices[i], tNext, guess)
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
                for (i in 0 until devices.size) stampDeviceOrOpen(devices[i], tNext, guess)
                if (!solver.solve(totalSize, mna.matrix, mna.rhs, nextGuess)) {
                    lastError = LabError.Unsolvable
                    return false
                }
                for (i in 0 until devices.size) {
                    if (devices[i].partId !in burned) devices[i].limitStep(nextGuess, guess)
                }

                var ok = true
                for (i in 0 until devices.size) {
                    if (devices[i].partId !in burned && !devices[i].checkConvergence(nextGuess, guess, NR_TOL)) {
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
                for (k in 0 until totalSize) {
                    if (!guess[k].isFinite()) {
                        lastError = LabError.Unsolvable
                        return false
                    }
                }
            }
            System.arraycopy(guess, 0, solution, 0, totalSize)
        }

        for (k in 0 until totalSize) {
            if (!solution[k].isFinite()) {
                lastError = LabError.Unsolvable
                return false
            }
        }

        for (i in 0 until devices.size) {
            val d = devices[i]
            if (d.partId in burned) continue
            d.commit(solution, tNext, dt)
            checkRatingAndBurn(d, tNext)
        }
        timeSec = tNext
        stepCount++
        return true
    }

    private fun checkRatingAndBurn(d: SimDevice, tNext: Double) {
        val part = partById[d.partId] ?: return
        val v0 = pinVoltage(part.id, 0)
        val v1 = pinVoltage(part.id, 1)
        val dv = kotlin.math.abs(v0 - v1)
        val magI = kotlin.math.abs(d.current(solution, tNext, dt))
        val pw = d.powerWatts(solution, tNext, dt)

        val stressed = when (part.type) {
            "led" -> magI > 0.04 || (v1 - v0) > 6.0
            "resistor" -> pw > part.param("pMax", 0.5)
            "capacitor", "electrolytic_cap" -> {
                val polarized = part.type == "electrolytic_cap" || part.param("polarized", 0.0) >= 0.5
                val vMax = part.param("vMax", 25.0)
                (polarized && (v0 - v1) < -0.5) || (polarized && dv > vMax)
            }
            "diode", "schottky" -> magI > 1.0
            "zener" -> (magI * dv) > 0.5
            "bulb" -> dv > part.param("v", 5.0) * 1.45
            else -> false
        }
        if (stressed) {
            val acc = (partOverheat[part.id] ?: 0.0) + dt
            partOverheat[part.id] = acc
            // Trip fast on severe overload (e.g. direct short across LED) or after sustained heat
            val tripSec = if ((part.type == "led" && magI > 0.08) || (part.type == "resistor" && pw > 2.0)) 0.0005 else 0.003
            if (acc >= tripSec) {
                burned.add(part.id)
            }
        } else {
            val prev = partOverheat[part.id] ?: return
            val cooled = prev - dt * 0.5
            if (cooled <= 0.0) partOverheat.remove(part.id) else partOverheat[part.id] = cooled
        }
    }

    fun nodeVoltage(node: Int): Double = when {
        node <= 0 -> 0.0
        node > totalSize -> 0.0
        else -> solution[node - 1]
    }

    fun pinVoltage(partId: String, pin: Int): Double = nodeVoltage(netList.nodeOf(partId, pin))

    fun partCurrent(partId: String): Double {
        if (partId in burned) return 0.0
        for (i in 0 until devices.size) {
            val d = devices[i]
            if (d.partId == partId) return d.current(solution, timeSec, dt)
        }
        return 0.0
    }

    fun partReadout(partId: String): String? {
        if (partId in burned) return "BLOWN"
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
        val powers = HashMap<String, Double>(devices.size)
        val overloaded = HashSet<String>()
        val burnedCopy = HashSet<String>(burned)

        for (i in 0 until devices.size) {
            val d = devices[i]
            if (d.partId in burned) {
                currents[d.partId] = 0.0
                readouts[d.partId] = "BLOWN"
                overloaded.add(d.partId)
                continue
            }
            val c = d.current(solution, timeSec, dt)
            if (c.isFinite()) currents[d.partId] = c
            val pw = d.powerWatts(solution, timeSec, dt)
            if (pw.isFinite() && pw > 0.0) powers[d.partId] = pw
            d.readout(solution, timeSec, dt)?.let { readouts[d.partId] = it }

            val part = partById[d.partId] ?: continue
            val magI = kotlin.math.abs(c)
            val v0 = pinVoltage(part.id, 0)
            val v1 = pinVoltage(part.id, 1)
            val dv = kotlin.math.abs(v0 - v1)
            val isOverloaded = when (part.type) {
                "resistor" -> pw > 0.5
                "led" -> magI > 0.04 || (v1 - v0) > 6.0
                "diode", "schottky" -> magI > 1.0
                "zener" -> (magI * dv) > 0.5
                "bulb" -> dv > part.param("v", 5.0) * 1.45
                "fuse" -> readouts[part.id] == "BLOWN"
                else -> false
            }
            if (isOverloaded) overloaded.add(part.id)
            if (part.type == "fuse" && readouts[part.id] == "BLOWN") burnedCopy.add(part.id)
        }
        return LabSnapshot(
            timeSec = timeSec,
            running = running,
            nodeVoltages = nodeV,
            wireVoltages = wireV,
            partCurrents = currents,
            partReadouts = readouts,
            partPowers = powers,
            overloadedParts = overloaded,
            burnedParts = burnedCopy,
            error = lastError,
            stepCount = stepCount
        )
    }
}
