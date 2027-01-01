package com.wisdomtower.academy.ui.lab2

import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeChannelConfig
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.sim.Simulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Immutable UI-ready state emitted by [Lab2SimController] after background stepping. */
data class Lab2SimUiState(
    val snapshot: LabSnapshot = LabSnapshot(),
    val wireCurrents: Map<String, Double> = emptyMap(),
    val scopeState: Lab2ScopeState = Lab2ScopeState(),
    val simTimePerRealSec: Double = 5e-3,
    val running: Boolean = false,
    val simTimeSec: Double = 0.0,
    val renderTick: Long = 0L
)

/** Preset probe mapping (mirrors `ProbePreset` without importing Android/Compose). */
data class Lab2ProbePreset(
    val channel: Int,
    val partId: String,
    val pin: Int = 0,
    val voltDiv: Double = 2.0,
    val refPartId: String? = null,
    val refPin: Int = 0
)

/**
 * Pure Kotlin real-time simulation & oscilloscope core.
 * Zero `android.*` imports so every simulation invariant is unit-testable on the JVM.
 *
 * Key invariants:
 * - [simTimePerRealSec] (simulation speed) is STRICTLY INDEPENDENT of scope `time/div`.
 * - [chooseDtSec] inspects only circuit settings, source periods, and RC constants — NEVER `time/div`.
 * - Every single `stepSingle()` records `pinVoltage(part, pin) - pinVoltage(refPart, refPin)` into [scopeEngine].
 * - Disconnecting a probe stops recording its channel and clears its trace buffer.
 * - Pausing freezes `timeSec`; resuming continues from the exact same `timeSec`.
 *
 * Scope display rule: the scope is a peak-detect acquisition. Each bin of `time/div * 10 / 2000`
 * keeps its lowest and highest sample, so the buffer always holds several whole screens and the
 * trace fills the screen at any frequency. To fill it quickly, the sweep is sped up whenever more
 * than ten source cycles fit on the screen. The physics step [chooseDtSec] is never changed.
 */
class Lab2SimCore(
    initialCircuit: LabCircuit = LabCircuit(),
    capacityPerChannel: Int = 16384
) {
    private val lock = Any()

    val scopeEngine = LabScopeEngine(capacityPerChannel = capacityPerChannel)

    private var circuit: LabCircuit = initialCircuit
    private var simulator: Simulator = Simulator(initialCircuit)
    private var simDebtSec: Double = 0.0

    var scopeState: Lab2ScopeState = Lab2ScopeState()
        private set

    var simTimePerRealSec: Double = 5e-3
        private set

    var running: Boolean = false
        private set

    private var lastSnapshot: LabSnapshot = simulator.snapshot(running = false)
    private var lastWireCurrents: Map<String, Double> = emptyMap()

    init {
        val dt = chooseDtSec(initialCircuit, simulator)
        simulator.setTimeStep(dt)
        simTimePerRealSec = autoPickSpeed(initialCircuit, simulator)
        lastSnapshot = simulator.snapshot(running = false)
        lastWireCurrents = Lab2WireCurrents.compute(initialCircuit, lastSnapshot.partCurrents)
    }

    fun pinVoltage(partId: String, pin: Int): Double = synchronized(lock) { simulator.pinVoltage(partId, pin) }

    val currentCircuit: LabCircuit get() = synchronized(lock) { circuit }
    val currentTimeSec: Double get() = synchronized(lock) { simulator.timeSec }
    val currentStepCount: Long get() = synchronized(lock) { simulator.stepCount }
    val currentDtSec: Double get() = synchronized(lock) { simulator.currentTimeStepSec }
    val currentSnapshot: LabSnapshot get() = synchronized(lock) { lastSnapshot }
    val currentWireCurrents: Map<String, Double> get() = synchronized(lock) { lastWireCurrents }

    /**
     * Picks a physically accurate integration step strictly from the circuit itself:
     * - User/experiment `settings.timeStepSec` is respected as an upper bound when reasonable.
     * - Periodic sources get at least 200 samples per shortest cycle.
     * - Purely DC / transient RC circuits get a fine step from `settings.timeStepSec` or R*C/200.
     * NEVER reads `scopeState.timeDivSec`.
     */
    fun chooseDtSec(targetCircuit: LabCircuit, sim: Simulator): Double {
        val configured = targetCircuit.settings.timeStepSec.takeIf { it.isFinite() && it > 0.0 } ?: 5e-6
        val shortestPeriod = sim.shortestSourcePeriodSec()
        val fromSource = if (shortestPeriod != null && shortestPeriod > 0.0) {
            shortestPeriod / 200.0
        } else {
            Double.POSITIVE_INFINITY
        }
        val fromRc = estimateMinTimeConstantSec(targetCircuit)?.let { it / 250.0 } ?: Double.POSITIVE_INFINITY
        val candidate = minOf(configured, fromSource, fromRc)
        return candidate.coerceIn(1e-9, 0.01)
    }

    /**
     * Chooses a human-watchable simulated speed (sim seconds per real second) from the circuit
     * so AC traces visibly sweep and RC charging visibly climbs point by point.
     * STRICTLY INDEPENDENT of scope `time/div`.
     */
    fun autoPickSpeed(targetCircuit: LabCircuit, sim: Simulator): Double {
        val shortestPeriod = sim.shortestSourcePeriodSec()
        if (shortestPeriod != null && shortestPeriod > 0.0) {
            // Sweep ~1.5 source cycles per real second so the user watches sine waves build smoothly.
            val target = shortestPeriod * 1.5
            return nearestPreset(target)
        }
        val tau = estimateMinTimeConstantSec(targetCircuit)
        if (tau != null && tau > 0.0) {
            // Charge across 1 RC time constant in ~0.8 real seconds (~4s for full 5*tau).
            return nearestPreset(tau / 0.8)
        }
        return 1e-2
    }

    private fun nearestPreset(target: Double): Double {
        var best = Lab2SpeedPresets.all[0]
        var bestRatio = Double.POSITIVE_INFINITY
        val safeTarget = target.coerceAtLeast(1e-9)
        for (p in Lab2SpeedPresets.all) {
            val ratio = maxOf(p / safeTarget, safeTarget / p)
            if (ratio < bestRatio) {
                bestRatio = ratio
                best = p
            }
        }
        return best
    }

    private fun estimateMinTimeConstantSec(targetCircuit: LabCircuit): Double? {
        var maxR = 0.0
        var minR = Double.POSITIVE_INFINITY
        var minC = Double.POSITIVE_INFINITY
        var minL = Double.POSITIVE_INFINITY
        for (p in targetCircuit.parts) {
            when (p.type) {
                "resistor" -> {
                    val r = p.param("r", 0.0)
                    if (r > 0.0 && r.isFinite()) {
                        if (r > maxR) maxR = r
                        if (r < minR) minR = r
                    }
                }
                "capacitor" -> {
                    val c = p.param("c", 0.0)
                    if (c > 0.0 && c.isFinite() && c < minC) minC = c
                }
                "inductor" -> {
                    val l = p.param("l", 0.0)
                    if (l > 0.0 && l.isFinite() && l < minL) minL = l
                }
            }
        }
        val rc = if (minR.isFinite() && minC.isFinite()) {
            // Use geometric mean of minR/maxR? Wait: single resistor or divider uses minR nicely for safety.
            val rRef = if (maxR > 0.0 && minR < maxR * 0.25) minR else maxOf(minR, maxR)
            rRef * minC
        } else Double.POSITIVE_INFINITY
        val rl = if (minL.isFinite() && minR.isFinite()) minL / minR else Double.POSITIVE_INFINITY
        val best = minOf(rc, rl)
        return if (best.isFinite() && best > 1e-12) best else null
    }

    /**
     * A circuit with no periodic source but with an amplifier and a capacitor or inductor may
     * oscillate on its own. Its RC-based speed is so slow that start-up takes tens of real
     * seconds, so keep a minimum speed for it. Independent of scope time/div.
     */
    private fun oscillatorFloorSpeed(target: LabCircuit, period: Double?): Double {
        if (period != null) return 0.0
        val amplifiers = listOf("opamp", "npn", "pnp", "nmos", "pmos", "jfet", "mosfet", "bjt")
        val hasAmplifier = target.parts.any { part -> amplifiers.any { part.type.contains(it) } }
        val hasReactive = target.parts.any { it.type == "capacitor" || it.type == "inductor" }
        if (!hasAmplifier || !hasReactive) return 0.0
        val tau = estimateMinTimeConstantSec(target) ?: return 0.0
        return when {
            tau < 1e-5 -> 2e-4
            tau < 1e-2 -> tau * 20.0
            else -> 0.0
        }
    }

    fun setSimSpeed(simSecondsPerRealSec: Double) = synchronized(lock) {
        if (simSecondsPerRealSec.isFinite() && simSecondsPerRealSec > 0.0) {
            simTimePerRealSec = simSecondsPerRealSec.coerceIn(1e-6, 10.0)
        }
    }

    fun stepSimSpeed(delta: Int) = synchronized(lock) {
        simTimePerRealSec = Lab2SpeedPresets.step(simTimePerRealSec, delta)
    }

    /** Rebuilds the MNA simulator when the circuit changes, optionally preserving reactive state. */
    fun syncCircuit(
        nextCircuit: LabCircuit,
        carryState: Boolean = true,
        resetScope: Boolean = false,
        autoSpeed: Boolean = false
    ) = synchronized(lock) {
        val prev = simulator
        circuit = nextCircuit
        val nextSim = Simulator(nextCircuit)
        if (carryState) {
            nextSim.carryStateFrom(prev)
        }
        nextSim.setTimeStep(chooseDtSec(nextCircuit, nextSim))
        simulator = nextSim
        if (autoSpeed) {
            simTimePerRealSec = autoPickSpeed(nextCircuit, nextSim)
        }
        // Detach any probe pointing at a removed part.
        val validIds = nextCircuit.parts.mapTo(HashSet()) { it.id }
        val cleanedChannels = scopeState.channels.map { ch ->
            val partOk = ch.partId == null || ch.partId in validIds
            val refOk = ch.refPartId == null || ch.refPartId in validIds
            if (partOk && refOk) ch else ch.copy(
                partId = if (partOk) ch.partId else null,
                refPartId = if (refOk) ch.refPartId else null
            )
        }
        if (cleanedChannels != scopeState.channels) {
            cleanedChannels.forEachIndexed { idx, ch ->
                if (!ch.isConnected) scopeEngine.clearChannel(idx)
            }
            scopeState = scopeState.copy(channels = cleanedChannels)
        }
        if (resetScope) {
            scopeEngine.clearAll()
            simDebtSec = 0.0
        }
        lastSnapshot = nextSim.snapshot(running = running)
        lastWireCurrents = Lab2WireCurrents.compute(circuit, lastSnapshot.partCurrents)
    }

    /** Loads a circuit + optional probe presets + time/div without coupling simulation speed to time/div. */
    fun loadCircuit(
        nextCircuit: LabCircuit,
        defaultTimeDivSec: Double? = null,
        presets: List<Lab2ProbePreset> = emptyList()
    ) = synchronized(lock) {
        running = false
        simDebtSec = 0.0
        circuit = nextCircuit
        val nextSim = Simulator(nextCircuit)
        nextSim.setTimeStep(chooseDtSec(nextCircuit, nextSim))
        simulator = nextSim
        simTimePerRealSec = autoPickSpeed(nextCircuit, nextSim)
        scopeEngine.clearAll()

        val gndId = nextCircuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        val channels = MutableList(4) { idx -> Lab2ProbeChannel(index = idx, enabled = false, refPartId = gndId) }
        if (presets.isNotEmpty()) {
            for (preset in presets) {
                val idx = preset.channel.coerceIn(0, 3)
                val partExists = nextCircuit.parts.any { it.id == preset.partId }
                if (!partExists) continue
                val refId = preset.refPartId?.takeIf { id -> nextCircuit.parts.any { it.id == id } } ?: gndId
                channels[idx] = Lab2ProbeChannel(
                    index = idx,
                    enabled = true,
                    partId = preset.partId,
                    pin = preset.pin,
                    refPartId = refId,
                    refPin = preset.refPin,
                    voltDiv = preset.voltDiv
                )
            }
        } else {
            val defaultTarget = nextCircuit.parts.firstOrNull { it.type == "probe" || it.type == "voltmeter" }
                ?: nextCircuit.parts.firstOrNull { it.type != "ground" && it.type != "junction" }
            if (defaultTarget != null) {
                channels[0] = Lab2ProbeChannel(
                    index = 0,
                    enabled = true,
                    partId = defaultTarget.id,
                    pin = 0,
                    refPartId = gndId,
                    refPin = 0,
                    voltDiv = 2.0
                )
            }
        }
        val firstActive = channels.indexOfFirst { it.enabled }.coerceAtLeast(0)
        scopeState = scopeState.copy(
            timeDivSec = defaultTimeDivSec?.takeIf { it.isFinite() && it > 0.0 } ?: scopeState.timeDivSec,
            activeChannel = firstActive,
            triggerChannel = firstActive,
            running = true,
            singleArmed = false,
            singleTriggered = false,
            channels = channels
        )
        lastSnapshot = nextSim.snapshot(running = false)
        lastWireCurrents = Lab2WireCurrents.compute(circuit, lastSnapshot.partCurrents)
    }

    fun start() = synchronized(lock) {
        if (simulator.lastError != null) return@synchronized
        running = true
        lastSnapshot = simulator.snapshot(running = true)
    }

    fun pause() = synchronized(lock) {
        running = false
        simDebtSec = 0.0
        lastSnapshot = simulator.snapshot(running = false)
    }

    fun toggleRun() = synchronized(lock) {
        if (running) {
            running = false
            simDebtSec = 0.0
        } else if (simulator.lastError == null) {
            running = true
        }
        lastSnapshot = simulator.snapshot(running = running)
    }

    fun reset() = synchronized(lock) {
        running = false
        simDebtSec = 0.0
        scopeEngine.clearAll()
        simulator.reset()
        simulator.setTimeStep(chooseDtSec(circuit, simulator))
        scopeState = scopeState.copy(running = true, singleArmed = false, singleTriggered = false)
        lastSnapshot = simulator.snapshot(running = false)
        lastWireCurrents = Lab2WireCurrents.compute(circuit, lastSnapshot.partCurrents)
    }

    /**
     * Advances simulation strictly by [realDtSec] * sweep speed.
     * Records every single step into [scopeEngine] for every connected channel.
     * Enforces [maxSteps] and [wallBudgetNs] so a heavy circuit can never stall the UI.
     *
     * Sweep speed is [simTimePerRealSec], except when more than ten source cycles fit on the
     * screen: then it is at least half a screen per real second, so a fast signal fills the
     * screen in a couple of seconds instead of creeping in from the right edge.
     */
    fun advanceByRealSeconds(
        realDtSec: Double,
        maxSteps: Int = 2500,
        wallBudgetNs: Long = 10_000_000L
    ): Boolean = synchronized(lock) {
        if (!running || simulator.lastError != null) return@synchronized false
        val dt = simulator.currentTimeStepSec
        if (dt <= 0.0 || !dt.isFinite()) return@synchronized false

        val windowSec = scopeState.timeDivSec * 10.0
        scopeEngine.binSec = windowSec / LabScopeEngine.BINS_PER_WINDOW
        val period = simulator.shortestSourcePeriodSec()
        val floorSpeed = if (period != null && period > 0.0 && windowSec / period > 10.0) windowSec * 0.5 else 0.0
        val speed = maxOf(simTimePerRealSec, floorSpeed, oscillatorFloorSpeed(circuit, period))

        val clampedReal = realDtSec.coerceIn(0.0, 0.05)
        simDebtSec = (simDebtSec + clampedReal * speed).coerceAtMost(dt * maxSteps * 2.0)

        val stepsWanted = (simDebtSec / dt).toInt().coerceIn(0, maxSteps)
        if (stepsWanted <= 0) return@synchronized false

        val deadlineNs = System.nanoTime() + wallBudgetNs
        val scopeCfg = toEngineConfig(scopeState)
        val recordScope = scopeState.running &&
            !(scopeState.triggerMode == TriggerMode.SINGLE && scopeState.singleTriggered)

        var done = 0
        val channels = scopeState.channels
        val startLatest = scopeEngine.latestTime()

        while (done < stepsWanted) {
            if (!simulator.stepSingle()) {
                running = false
                break
            }
            simDebtSec -= dt
            done++

            if (recordScope) {
                val t = simulator.timeSec
                for (i in 0..3) {
                    val ch = channels[i]
                    if (!ch.enabled || ch.partId == null) continue
                    val vp = simulator.pinVoltage(ch.partId, ch.pin)
                    val vn = if (ch.refPartId != null) simulator.pinVoltage(ch.refPartId, ch.refPin) else 0.0
                    scopeEngine.record(i, t, vp - vn)
                }
            }
            if ((done and 63) == 0 && System.nanoTime() >= deadlineNs) {
                break
            }
        }

        if (simDebtSec < 0.0) simDebtSec = 0.0
        if (recordScope && scopeState.triggerMode == TriggerMode.SINGLE && scopeState.singleArmed) {
            val trigCh = scopeState.triggerChannel.coerceIn(0, 3)
            val trig = scopeEngine.buffers[trigCh]
                .firstTriggerAfter(scopeState.triggerLevelV, scopeState.triggerEdge, startLatest)
            if (trig != null && scopeEngine.latestTime() >= trig + scopeState.windowSec * 0.9) {
                scopeState = scopeState.copy(singleArmed = false, singleTriggered = true, running = false)
            }
        }

        // Advance beam-sweep window cursor cleanly.
        if (recordScope) scopeEngine.computeWindowStart(scopeCfg)

        lastSnapshot = simulator.snapshot(running = running)
        lastWireCurrents = Lab2WireCurrents.compute(circuit, lastSnapshot.partCurrents)
        return@synchronized done > 0
    }

    /** Direct synchronous step helper for unit tests (independent of frame clocks). */
    fun stepForSimulatedDuration(simSeconds: Double, maxSteps: Int = 200_000): Int = synchronized(lock) {
        val dt = simulator.currentTimeStepSec
        if (dt <= 0.0 || simulator.lastError != null) return@synchronized 0
        val count = ((simSeconds / dt) + 0.5).toInt().coerceIn(0, maxSteps)
        val channels = scopeState.channels
        var done = 0
        while (done < count) {
            if (!simulator.stepSingle()) break
            done++
            val t = simulator.timeSec
            for (i in 0..3) {
                val ch = channels[i]
                if (!ch.enabled || ch.partId == null) continue
                val vp = simulator.pinVoltage(ch.partId, ch.pin)
                val vn = if (ch.refPartId != null) simulator.pinVoltage(ch.refPartId, ch.refPin) else 0.0
                scopeEngine.record(i, t, vp - vn)
            }
        }
        lastSnapshot = simulator.snapshot(running = running)
        lastWireCurrents = Lab2WireCurrents.compute(circuit, lastSnapshot.partCurrents)
        return@synchronized done
    }

    // ---------- Scope Probe & Instrument Controls ----------

    fun setScopeVisible(visible: Boolean) = synchronized(lock) {
        scopeState = scopeState.copy(visible = visible)
    }

    fun toggleScopeVisible() = synchronized(lock) {
        scopeState = scopeState.copy(visible = !scopeState.visible)
    }

    fun toggleScopeTall() = synchronized(lock) {
        scopeState = scopeState.copy(tall = !scopeState.tall)
    }

    fun selectChannel(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        if (!list[idx].enabled) {
            val gndId = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
            list[idx] = list[idx].copy(enabled = true, refPartId = list[idx].refPartId ?: gndId)
        }
        scopeState = scopeState.copy(activeChannel = idx, channels = list)
    }

    /** Connects channel [ch] probe tip (+) to [target], keeping existing ground clip or defaulting to GND. */
    fun attachProbeTip(ch: Int, target: PinRef) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val gndId = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        val list = scopeState.channels.toMutableList()
        val prev = list[idx]
        list[idx] = prev.copy(
            enabled = true,
            partId = target.partId,
            pin = target.pin,
            refPartId = prev.refPartId ?: gndId
        )
        scopeEngine.clearChannel(idx)
        scopeState = scopeState.copy(
            visible = true,
            activeChannel = idx,
            channels = list
        )
    }

    /** Connects channel [ch] ground reference clip (−) to [target]. */
    fun attachGroundClip(ch: Int, target: PinRef) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(refPartId = target.partId, refPin = target.pin)
        scopeEngine.clearChannel(idx)
        scopeState = scopeState.copy(visible = true, activeChannel = idx, channels = list)
    }

    /** Unplugs channel [ch] probe tip (+): clears its buffer and stops recording immediately. */
    fun disconnectProbeTip(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(partId = null, pin = 0)
        scopeEngine.clearChannel(idx)
        scopeState = scopeState.copy(channels = list)
    }

    /** Unplugs channel [ch] ground clip (−), referencing chassis ground (0 V). */
    fun disconnectGroundClip(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(refPartId = null, refPin = 0)
        scopeEngine.clearChannel(idx)
        scopeState = scopeState.copy(channels = list)
    }

    fun toggleChannelEnabled(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        val nextEnabled = !list[idx].enabled
        list[idx] = list[idx].copy(enabled = nextEnabled)
        if (!nextEnabled) scopeEngine.clearChannel(idx)
        scopeState = scopeState.copy(channels = list)
    }

    /** Picks the best channel for tapping "Scope" on a part or wire and moves its coax tip there. */
    fun probeTargetWithSmartChannel(target: PinRef) = synchronized(lock) {
        val active = scopeState.activeChannel.coerceIn(0, 3)
        val alreadyHere = scopeState.channels.indexOfFirst {
            it.enabled && it.partId == target.partId && it.pin == target.pin
        }
        val destCh = when {
            alreadyHere >= 0 -> alreadyHere
            scopeState.channels[active].partId == null -> active
            else -> active
        }
        val gndId = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        val list = scopeState.channels.toMutableList()
        val prev = list[destCh]
        list[destCh] = prev.copy(
            enabled = true,
            partId = target.partId,
            pin = target.pin,
            refPartId = prev.refPartId ?: gndId
        )
        scopeEngine.clearChannel(destCh)
        scopeState = scopeState.copy(visible = true, activeChannel = destCh, channels = list)
    }

    /** Adds the first disabled/unconnected channel (up to CH4) and selects it. */
    fun addChannel(): Int = synchronized(lock) {
        val idx = scopeState.channels.indexOfFirst { !it.enabled }.takeIf { it >= 0 }
            ?: scopeState.activeChannel
        val gndId = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }?.id
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(enabled = true, refPartId = list[idx].refPartId ?: gndId)
        scopeState = scopeState.copy(visible = true, activeChannel = idx, channels = list)
        idx
    }

    /** Changes scope time/div ONLY — never alters simulation speed or `dt`. */
    fun stepTimeDiv(delta: Int) = synchronized(lock) {
        val next = LabScopeEngine.stepValue(LabScopeEngine.TIME_DIV_STEPS, scopeState.timeDivSec, delta)
        scopeState = scopeState.copy(timeDivSec = next)
    }

    fun stepVoltDiv(ch: Int, delta: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        val nextV = LabScopeEngine.stepValue(LabScopeEngine.VOLT_DIV_STEPS, list[idx].voltDiv, delta)
        list[idx] = list[idx].copy(voltDiv = nextV)
        scopeState = scopeState.copy(channels = list)
    }

    fun stepOffset(ch: Int, deltaDiv: Float) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(offsetDiv = (list[idx].offsetDiv + deltaDiv).coerceIn(-3.5f, 3.5f))
        scopeState = scopeState.copy(channels = list)
    }

    fun cycleCoupling(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        val next = when (list[idx].coupling) {
            ScopeCoupling.DC -> ScopeCoupling.AC
            ScopeCoupling.AC -> ScopeCoupling.GND
            ScopeCoupling.GND -> ScopeCoupling.DC
        }
        list[idx] = list[idx].copy(coupling = next)
        scopeState = scopeState.copy(channels = list)
    }

    fun toggleAtten(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(probeAtten = if (list[idx].probeAtten == 1) 10 else 1)
        scopeState = scopeState.copy(channels = list)
    }

    fun toggleInvert(ch: Int) = synchronized(lock) {
        val idx = ch.coerceIn(0, 3)
        val list = scopeState.channels.toMutableList()
        list[idx] = list[idx].copy(inverted = !list[idx].inverted)
        scopeState = scopeState.copy(channels = list)
    }

    fun toggleMath() = synchronized(lock) {
        scopeState = scopeState.copy(mathEnabled = !scopeState.mathEnabled)
    }

    fun toggleScopeRunStop() = synchronized(lock) {
        val next = !scopeState.running
        scopeState = scopeState.copy(running = next, singleTriggered = false)
    }

    fun armSingleTrigger() = synchronized(lock) {
        scopeState = scopeState.copy(
            triggerMode = TriggerMode.SINGLE,
            singleArmed = true,
            singleTriggered = false,
            running = true
        )
    }

    fun cycleTriggerMode() = synchronized(lock) {
        val next = when (scopeState.triggerMode) {
            TriggerMode.AUTO -> TriggerMode.NORMAL
            TriggerMode.NORMAL -> TriggerMode.SINGLE
            TriggerMode.SINGLE -> TriggerMode.AUTO
        }
        scopeState = scopeState.copy(
            triggerMode = next,
            singleArmed = next == TriggerMode.SINGLE,
            singleTriggered = false,
            running = true
        )
    }

    fun toggleTriggerEdge() = synchronized(lock) {
        val next = if (scopeState.triggerEdge == TriggerEdge.RISING) TriggerEdge.FALLING else TriggerEdge.RISING
        scopeState = scopeState.copy(triggerEdge = next)
    }

    fun stepTriggerLevel(deltaV: Double) = synchronized(lock) {
        scopeState = scopeState.copy(triggerLevelV = (scopeState.triggerLevelV + deltaV).coerceIn(-50.0, 50.0))
    }

    fun cycleTriggerChannel() = synchronized(lock) {
        val enabled = scopeState.channels.filter { it.enabled }.map { it.index }
        val next = if (enabled.isEmpty()) 0 else {
            val pos = enabled.indexOf(scopeState.triggerChannel)
            enabled[(pos + 1) % enabled.size]
        }
        scopeState = scopeState.copy(triggerChannel = next)
    }

    fun toggleCrosshair() = synchronized(lock) {
        scopeState = scopeState.copy(showCrosshair = !scopeState.showCrosshair)
    }

    fun setCrosshair(which: Int, frac: Float) = synchronized(lock) {
        val clamped = frac.coerceIn(0f, 1f)
        scopeState = if (which == 0) {
            scopeState.copy(crosshairA = clamped)
        } else {
            scopeState.copy(crosshairB = clamped)
        }
    }

    fun autoScale() = synchronized(lock) {
        val cfg = toEngineConfig(scopeState)
        val start = scopeEngine.computeWindowStart(cfg)
            ?: (scopeEngine.latestTime() - cfg.windowSec).coerceAtLeast(0.0)
        val list = scopeState.channels.toMutableList()
        for (i in 0..3) {
            val ch = list[i]
            if (!ch.isConnected) continue
            val m = scopeEngine.measureChannel(i, start, cfg.windowSec, ch.coupling, ch.inverted)
            if (m.sampleCount >= 2 && m.vpp > 1e-4) {
                list[i] = ch.copy(voltDiv = LabScopeEngine.autoScaleVoltDiv(m.vpp), offsetDiv = 0f)
            }
        }
        scopeState = scopeState.copy(channels = list)
    }

    fun toEngineConfig(state: Lab2ScopeState = scopeState): ScopeConfig = ScopeConfig(
        timeDivSec = state.timeDivSec,
        triggerChannel = state.triggerChannel,
        triggerLevelV = state.triggerLevelV,
        triggerEdge = state.triggerEdge,
        triggerMode = state.triggerMode,
        running = state.running,
        singleArmed = state.singleArmed,
        singleTriggered = state.singleTriggered,
        showCursors = state.showCrosshair,
        mathEnabled = state.mathEnabled,
        cursorA = state.crosshairA,
        cursorB = state.crosshairB,
        activeChannel = state.activeChannel,
        channels = state.channels.map { ch ->
            ScopeChannelConfig(
                partId = ch.partId,
                pin = ch.pin,
                refPartId = ch.refPartId,
                refPin = ch.refPin,
                enabled = ch.enabled,
                voltDiv = ch.voltDiv,
                offsetDiv = ch.offsetDiv,
                coupling = ch.coupling,
                probeAtten = ch.probeAtten,
                inverted = ch.inverted
            )
        }
    )

    fun uiState(renderTick: Long): Lab2SimUiState = synchronized(lock) {
        Lab2SimUiState(
            snapshot = lastSnapshot,
            wireCurrents = lastWireCurrents,
            scopeState = scopeState,
            simTimePerRealSec = simTimePerRealSec,
            running = running,
            simTimeSec = simulator.timeSec,
            renderTick = renderTick
        )
    }
}

/**
 * Background-threaded controller driven strictly by a single Compose `withFrameNanos` clock.
 * Keeps all MNA stepping & ring-buffer updates off the main thread so the board stays silky smooth.
 */
class Lab2SimController(initialCircuit: LabCircuit) {
    val core = Lab2SimCore(initialCircuit)

    private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val frameSignal = Channel<Unit>(Channel.CONFLATED)
    private val dtLock = Any()
    private var pendingRealDtSec = 0.0
    private var lastFrameNanos = 0L
    private var renderTick = 0L
    private var disposed = false

    private val _state = MutableStateFlow(core.uiState(0L))
    val state: StateFlow<Lab2SimUiState> = _state.asStateFlow()

    private val workerJob: Job = workerScope.launch {
        for (unit in frameSignal) {
            val dt = synchronized(dtLock) {
                val v = pendingRealDtSec
                pendingRealDtSec = 0.0
                v
            }
            if (dt > 0.0 && core.running) {
                val stepped = core.advanceByRealSeconds(
                    realDtSec = dt,
                    maxSteps = 20000,
                    wallBudgetNs = 11_000_000L
                )
                if (stepped || !core.running) {
                    emitState()
                }
            }
        }
    }

    /** Called by the single `withFrameNanos` loop in `Lab2Screen`. Zero work runs on the UI thread. */
    fun onFrameNanos(frameNanos: Long) {
        if (disposed) return
        val prev = lastFrameNanos
        lastFrameNanos = frameNanos
        if (prev <= 0L || !core.running) return
        val dtSec = ((frameNanos - prev) / 1_000_000_000.0).coerceIn(0.0, 0.05)
        if (dtSec <= 0.0) return
        synchronized(dtLock) {
            pendingRealDtSec = (pendingRealDtSec + dtSec).coerceAtMost(0.05)
        }
        frameSignal.trySend(Unit)
    }

    private fun emitState() {
        renderTick += 1L
        _state.value = core.uiState(renderTick)
    }

    fun syncCircuit(circuit: LabCircuit, carryState: Boolean = true, resetScope: Boolean = false) {
        core.syncCircuit(circuit, carryState = carryState, resetScope = resetScope)
        emitState()
    }

    fun loadCircuit(circuit: LabCircuit, defaultTimeDivSec: Double? = null, presets: List<Lab2ProbePreset> = emptyList()) {
        lastFrameNanos = 0L
        synchronized(dtLock) { pendingRealDtSec = 0.0 }
        core.loadCircuit(circuit, defaultTimeDivSec, presets)
        emitState()
    }

    fun toggleRun() {
        lastFrameNanos = 0L
        synchronized(dtLock) { pendingRealDtSec = 0.0 }
        core.toggleRun()
        emitState()
    }

    fun start() {
        lastFrameNanos = 0L
        synchronized(dtLock) { pendingRealDtSec = 0.0 }
        core.start()
        emitState()
    }

    fun pause() {
        synchronized(dtLock) { pendingRealDtSec = 0.0 }
        core.pause()
        emitState()
    }

    fun reset() {
        lastFrameNanos = 0L
        synchronized(dtLock) { pendingRealDtSec = 0.0 }
        core.reset()
        emitState()
    }

    fun stepSimSpeed(delta: Int) {
        core.stepSimSpeed(delta)
        emitState()
    }

    fun setSimSpeed(simSecondsPerRealSec: Double) {
        core.setSimSpeed(simSecondsPerRealSec)
        emitState()
    }

    fun mutateScope(block: Lab2SimCore.() -> Unit) {
        core.block()
        emitState()
    }

    fun dispose() {
        disposed = true
        core.pause()
        frameSignal.close()
        workerJob.cancel()
        workerScope.cancel()
    }
}
