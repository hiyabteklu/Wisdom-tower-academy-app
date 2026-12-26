package com.wisdomtower.academy.data.lab.scope

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure Kotlin real-time sweep oscilloscope recorder (Virtual Lab V3 Section 6).
 *
 * Replaces the old sliding history window with a true left-to-right beam sweep:
 *  - 600 columns across 10 horizontal divisions (`screenSec = 10 * timeDivSec`).
 *  - Each column stores min and max voltage envelopes so narrow spikes are never dropped.
 *  - Columns strictly right of the active beam belong only to the previous sweep (never new data).
 *  - Triggering uses linear interpolation on the selected channel & edge between sweeps.
 *  - After Reset -> Run, the very first sweep starts immediately at t = 0 so transients show cleanly.
 *  - Measurements are computed strictly from the last COMPLETED sweep (dashes until one completes).
 *  - Zero Android dependencies so it runs directly on the JVM.
 */
enum class SweepState {
    SWEEPING,
    WAITING_TRIGGER,
    DELAYING,
    STOPPED
}

class SweepChannelData(val columns: Int = SweepRecorder.COLUMNS) {
    val curMin = FloatArray(columns)
    val curMax = FloatArray(columns)
    val curHas = BooleanArray(columns)

    val prevMin = FloatArray(columns)
    val prevMax = FloatArray(columns)
    val prevHas = BooleanArray(columns)

    var lastMeasurements: ScopeMeasurements? = null
        internal set

    fun clearAll() {
        curHas.fill(false)
        prevHas.fill(false)
        curMin.fill(0f)
        curMax.fill(0f)
        prevMin.fill(0f)
        prevMax.fill(0f)
        lastMeasurements = null
    }

    internal fun clearCurrent() {
        curHas.fill(false)
        curMin.fill(0f)
        curMax.fill(0f)
    }

    internal fun promoteCurrentToPrevious() {
        System.arraycopy(curMin, 0, prevMin, 0, columns)
        System.arraycopy(curMax, 0, prevMax, 0, columns)
        System.arraycopy(curHas, 0, prevHas, 0, columns)
        clearCurrent()
    }

    internal fun recordAtCol(col: Int, value: Float) {
        if (col < 0 || col >= columns || !value.isFinite()) return
        if (!curHas[col]) {
            curHas[col] = true
            curMin[col] = value
            curMax[col] = value
        } else {
            if (value < curMin[col]) curMin[col] = value
            if (value > curMax[col]) curMax[col] = value
        }
    }
}

class SweepRecorder(val channelCount: Int = 4) {
    companion object {
        const val COLUMNS = 600
        const val DIVS_X = 10
        const val MIN_SWEEP_WALL_SEC = 1.5

        /**
         * Recommended simulation step size:
         * `dt = min(screenSec / 2000, shortestSourcePeriod / 100)`.
         */
        fun recommendedDtSec(timeDivSec: Double, shortestSourcePeriodSec: Double?): Double {
            val screenSec = (timeDivSec * DIVS_X).coerceAtLeast(1e-7)
            val fromScope = screenSec / 2000.0
            val fromSource = if (shortestSourcePeriodSec != null && shortestSourcePeriodSec > 0.0) {
                shortestSourcePeriodSec / 100.0
            } else {
                fromScope
            }
            return min(fromScope, fromSource).coerceIn(1e-9, 0.01)
        }

        /**
         * Wall-clock paced simulation advance per animation frame:
         * `screenSec * frameSeconds / max(screenSec, 1.5)`.
         */
        fun frameAdvanceSec(frameSeconds: Double, screenSec: Double): Double {
            val s = screenSec.coerceAtLeast(1e-7)
            val f = frameSeconds.coerceAtLeast(0.0)
            return s * f / max(s, MIN_SWEEP_WALL_SEC)
        }

        /** Slowdown factor relative to real time (1.0 when screenSec >= 1.5 s). */
        fun slowdownFactor(screenSec: Double): Double {
            val s = screenSec.coerceAtLeast(1e-7)
            return max(1.0, MIN_SWEEP_WALL_SEC / s)
        }

        /** Human label like "slowed 150x", or null when running in real time. */
        fun slowdownLabel(screenSec: Double): String? {
            val factor = slowdownFactor(screenSec)
            if (factor <= 1.05) return null
            val rounded = when {
                factor >= 10.0 -> kotlin.math.round(factor).toInt().toString()
                else -> String.format(java.util.Locale.US, "%.1f", factor).removeSuffix(".0")
            }
            return "slowed ${rounded}x"
        }
    }

    val channels = Array(channelCount) { SweepChannelData(COLUMNS) }

    var state: SweepState = SweepState.SWEEPING
        private set

    var timeDivSec: Double = 5e-4
        private set

    val screenSec: Double
        get() = timeDivSec * DIVS_X

    var hDelayDiv: Float = 0f
        private set

    val hDelaySec: Double
        get() = hDelayDiv.coerceIn(0f, DIVS_X.toFloat()).toDouble() * timeDivSec

    var triggerChannel: Int = 0
    var triggerLevelV: Double = 0.0
    var triggerEdge: TriggerEdge = TriggerEdge.RISING
    var triggerMode: TriggerMode = TriggerMode.AUTO

    var sweepStartSec: Double = 0.0
        private set

    var latestTimeSec: Double = 0.0
        private set

    var beamFrac: Float = 0f
        private set

    /** Highest column index written in the current sweep (-1 if none yet). */
    var beamColumn: Int = -1
        private set

    var completedSweepCount: Int = 0
        private set

    var singleArmed: Boolean = false
        private set

    /** True immediately after Reset so the first sweep begins at t = 0 without waiting for a trigger. */
    private var immediateFirstSweep: Boolean = true
    private var waitStartSec: Double = 0.0
    private var hasPrevTrigSample: Boolean = false
    private var prevTrigTime: Double = 0.0
    private var prevTrigVal: Double = 0.0
    private var triggerFoundAtSec: Double = 0.0

    /** Measurements of the last completed sweep for channel [ch] (null until a full sweep completes). */
    fun measurements(ch: Int): ScopeMeasurements? =
        channels[ch.coerceIn(0, channelCount - 1)].lastMeasurements

    fun hasPreviousSweep(): Boolean = completedSweepCount > 0

    /** Changes horizontal scale, clearing current & previous traces and restarting cleanly. */
    fun setTimeDiv(newTimeDivSec: Double) {
        val clamped = newTimeDivSec.coerceIn(1e-7, 1.0)
        if (abs(clamped - timeDivSec) < 1e-12) return
        timeDivSec = clamped
        reset(startImmediately = true)
    }

    /** Horizontal delay after trigger, clamped to 0..10 divisions. */
    fun setHorizontalDelayDiv(delayDiv: Float) {
        hDelayDiv = delayDiv.coerceIn(0f, DIVS_X.toFloat())
    }

    fun configureTrigger(
        channel: Int,
        levelV: Double,
        edge: TriggerEdge,
        mode: TriggerMode
    ) {
        triggerChannel = channel.coerceIn(0, channelCount - 1)
        triggerLevelV = levelV
        triggerEdge = edge
        triggerMode = mode
        if (mode != TriggerMode.SINGLE) singleArmed = false
    }

    /** Arms a single sweep capture. Clears the screen and waits for the next trigger crossing. */
    fun armSingle() {
        clearTraces()
        triggerMode = TriggerMode.SINGLE
        singleArmed = true
        immediateFirstSweep = false
        state = SweepState.WAITING_TRIGGER
        waitStartSec = latestTimeSec
        beamFrac = 0f
        beamColumn = -1
        hasPrevTrigSample = false
    }

    /** Forces a sweep to begin immediately at the next sample. */
    fun forceTrigger() {
        immediateFirstSweep = true
        if (state != SweepState.SWEEPING) {
            startSweepAt(latestTimeSec, seedTrigPoint = false)
        }
    }

    /** Clears all traces and resets beam state. When [startImmediately] is true, starts at t = 0. */
    fun reset(startImmediately: Boolean = true) {
        clearTraces()
        immediateFirstSweep = startImmediately
        sweepStartSec = 0.0
        latestTimeSec = 0.0
        waitStartSec = 0.0
        beamFrac = 0f
        beamColumn = -1
        hasPrevTrigSample = false
        singleArmed = triggerMode == TriggerMode.SINGLE
        state = if (startImmediately) SweepState.SWEEPING else SweepState.WAITING_TRIGGER
    }

    fun clearTraces() {
        for (c in 0 until channelCount) channels[c].clearAll()
        completedSweepCount = 0
        beamFrac = 0f
        beamColumn = -1
    }

    /**
     * Feeds one simulation sample frame containing voltages for all channels at simulation time [timeSec].
     * Never skips samples; if the beam reaches the right edge, finalizes the sweep and arms trigger.
     */
    fun pushSample(timeSec: Double, voltages: DoubleArray) {
        if (!timeSec.isFinite()) return
        latestTimeSec = timeSec
        val trigIdx = triggerChannel.coerceIn(0, channelCount - 1)
        val trigVal = if (trigIdx < voltages.size) voltages[trigIdx] else 0.0

        when (state) {
            SweepState.STOPPED -> {
                updateTrigHistory(timeSec, trigVal)
                return
            }

            SweepState.WAITING_TRIGGER -> {
                val crossedAt = detectTriggerCrossing(timeSec, trigVal)
                if (crossedAt != null) {
                    triggerFoundAtSec = crossedAt
                    val targetStart = crossedAt + hDelaySec
                    if (hDelaySec <= 1e-12 || timeSec >= targetStart) {
                        startSweepAt(targetStart, seedTrigPoint = hDelaySec <= 1e-12)
                        recordSampleIntoSweep(timeSec, voltages)
                    } else {
                        state = SweepState.DELAYING
                        sweepStartSec = targetStart
                    }
                } else if (triggerMode == TriggerMode.AUTO && (timeSec - waitStartSec) >= screenSec) {
                    startSweepAt(timeSec, seedTrigPoint = false)
                    recordSampleIntoSweep(timeSec, voltages)
                }
                updateTrigHistory(timeSec, trigVal)
                return
            }

            SweepState.DELAYING -> {
                if (timeSec >= sweepStartSec) {
                    startSweepAt(sweepStartSec, seedTrigPoint = false)
                    recordSampleIntoSweep(timeSec, voltages)
                }
                updateTrigHistory(timeSec, trigVal)
                return
            }

            SweepState.SWEEPING -> {
                if (immediateFirstSweep && completedSweepCount == 0 && beamColumn < 0) {
                    sweepStartSec = timeSec
                    immediateFirstSweep = false
                }
                val elapsed = timeSec - sweepStartSec
                if (elapsed >= screenSec * (1.0 - 1e-9)) {
                    finishSweep(timeSec)
                    // Check immediately if this very boundary step also crosses trigger
                    if (state == SweepState.WAITING_TRIGGER) {
                        val crossedAt = detectTriggerCrossing(timeSec, trigVal)
                        if (crossedAt != null && hDelaySec <= 1e-12) {
                            startSweepAt(crossedAt, seedTrigPoint = true)
                            recordSampleIntoSweep(timeSec, voltages)
                        }
                    }
                } else if (elapsed >= 0.0) {
                    recordSampleIntoSweep(timeSec, voltages)
                }
                updateTrigHistory(timeSec, trigVal)
            }
        }
    }

    private fun startSweepAt(startSec: Double, seedTrigPoint: Boolean) {
        sweepStartSec = startSec
        state = SweepState.SWEEPING
        beamFrac = 0f
        beamColumn = -1
        for (c in 0 until channelCount) {
            channels[c].clearCurrent()
        }
        if (seedTrigPoint) {
            val trigIdx = triggerChannel.coerceIn(0, channelCount - 1)
            channels[trigIdx].recordAtCol(0, triggerLevelV.toFloat())
            beamColumn = 0
        }
    }

    private fun recordSampleIntoSweep(timeSec: Double, voltages: DoubleArray) {
        val frac = ((timeSec - sweepStartSec) / screenSec).coerceIn(0.0, 1.0)
        val col = floor(frac * COLUMNS + 1e-6).toInt().coerceIn(0, COLUMNS - 1)
        for (c in 0 until min(channelCount, voltages.size)) {
            val v = voltages[c]
            if (v.isFinite()) channels[c].recordAtCol(col, v.toFloat())
        }
        if (col > beamColumn) beamColumn = col
        beamFrac = frac.toFloat()
    }

    private fun finishSweep(timeSec: Double) {
        // Compute measurements strictly from the completed sweep before promoting it to previous
        for (c in 0 until channelCount) {
            val ch = channels[c]
            ch.lastMeasurements = measureFromColumns(ch.curMin, ch.curMax, ch.curHas, screenSec)
            ch.promoteCurrentToPrevious()
        }
        completedSweepCount++
        beamFrac = 0f
        beamColumn = -1
        waitStartSec = timeSec
        if (triggerMode == TriggerMode.SINGLE) {
            singleArmed = false
            state = SweepState.STOPPED
        } else {
            state = SweepState.WAITING_TRIGGER
        }
    }

    private fun detectTriggerCrossing(timeSec: Double, value: Double): Double? {
        if (!hasPrevTrigSample || !value.isFinite() || !prevTrigVal.isFinite()) return null
        val hit = if (triggerEdge == TriggerEdge.RISING) {
            prevTrigVal < triggerLevelV && value >= triggerLevelV
        } else {
            prevTrigVal > triggerLevelV && value <= triggerLevelV
        }
        if (!hit) return null
        val dv = value - prevTrigVal
        val frac = if (abs(dv) > 1e-12) ((triggerLevelV - prevTrigVal) / dv).coerceIn(0.0, 1.0) else 0.0
        return prevTrigTime + frac * (timeSec - prevTrigTime)
    }

    private fun updateTrigHistory(timeSec: Double, value: Double) {
        if (value.isFinite()) {
            prevTrigTime = timeSec
            prevTrigVal = value
            hasPrevTrigSample = true
        }
    }

    /**
     * Computes Vpp, Vmin, Vmax, Vavg, RMS, and frequency directly from the 600 completed columns.
     * Linearly interpolates rising mid-point crossings for crisp frequency accuracy (< 1% on sine).
     */
    private fun measureFromColumns(
        mins: FloatArray,
        maxs: FloatArray,
        has: BooleanArray,
        screenSec: Double
    ): ScopeMeasurements? {
        var count = 0
        var vMin = Double.POSITIVE_INFINITY
        var vMax = Double.NEGATIVE_INFINITY
        var sum = 0.0
        var sumSq = 0.0

        for (i in 0 until COLUMNS) {
            if (!has[i]) continue
            val lo = mins[i].toDouble()
            val hi = maxs[i].toDouble()
            val mid = 0.5 * (lo + hi)
            if (lo < vMin) vMin = lo
            if (hi > vMax) vMax = hi
            sum += mid
            sumSq += 0.5 * (lo * lo + hi * hi)
            count++
        }
        if (count < 2 || !vMin.isFinite() || !vMax.isFinite()) return null

        val vpp = vMax - vMin
        val vAvg = sum / count
        val midLevel = 0.5 * (vMin + vMax)
        val hyst = (vpp * 0.08).coerceAtLeast(1e-4)

        var armed = false
        var firstCross = Double.NaN
        var lastCross = Double.NaN
        var crosses = 0
        var prevIdx = -1
        var prevVal = 0.0

        for (i in 0 until COLUMNS) {
            if (!has[i]) continue
            val v = 0.5 * (mins[i].toDouble() + maxs[i].toDouble())
            if (prevIdx >= 0) {
                if (!armed) {
                    if (prevVal <= midLevel - hyst) armed = true
                } else if (prevVal < midLevel && v >= midLevel) {
                    val dv = v - prevVal
                    val f = if (abs(dv) > 1e-12) ((midLevel - prevVal) / dv).coerceIn(0.0, 1.0) else 0.0
                    val tc = (prevIdx + f * (i - prevIdx)) * (screenSec / COLUMNS)
                    if (firstCross.isNaN()) firstCross = tc else lastCross = tc
                    crosses++
                    armed = false
                }
            }
            prevIdx = i
            prevVal = v
        }

        val freqHz = if (crosses >= 2 && lastCross > firstCross) {
            (crosses - 1).toDouble() / (lastCross - firstCross)
        } else {
            Double.NaN
        }

        // Compute RMS over whole cycles when available for accurate AC sine readings
        val rms = if (crosses >= 2 && lastCross > firstCross) {
            var cSumSq = 0.0
            var cN = 0
            val colSec = screenSec / COLUMNS
            for (i in 0 until COLUMNS) {
                if (!has[i]) continue
                val t = i * colSec
                if (t in firstCross..lastCross) {
                    val mid = 0.5 * (mins[i].toDouble() + maxs[i].toDouble())
                    cSumSq += mid * mid
                    cN++
                }
            }
            if (cN >= 4) sqrt(cSumSq / cN) else sqrt(sumSq / count)
        } else {
            sqrt(sumSq / count)
        }

        return ScopeMeasurements(
            rms = rms,
            vpp = vpp,
            vMin = vMin,
            vMax = vMax,
            vAvg = vAvg,
            freqHz = freqHz,
            sampleCount = count
        )
    }

    /** Copies the visible sweep snapshot for safe drawing on the UI thread. */
    fun snapshotChannel(
        ch: Int,
        outCurMin: FloatArray,
        outCurMax: FloatArray,
        outCurHas: BooleanArray,
        outPrevMin: FloatArray,
        outPrevMax: FloatArray,
        outPrevHas: BooleanArray
    ): SweepSnapshotMeta {
        val data = channels[ch.coerceIn(0, channelCount - 1)]
        val n = min(COLUMNS, outCurMin.size)
        val activeBeam = beamColumn
        for (i in 0 until n) {
            // Columns right of the active beam are NEVER drawn from the new sweep
            val allowNew = i <= activeBeam && data.curHas[i]
            outCurHas[i] = allowNew
            if (allowNew) {
                outCurMin[i] = data.curMin[i]
                outCurMax[i] = data.curMax[i]
            }
            val allowPrev = hasPreviousSweep() && i > activeBeam && data.prevHas[i]
            outPrevHas[i] = allowPrev
            if (allowPrev) {
                outPrevMin[i] = data.prevMin[i]
                outPrevMax[i] = data.prevMax[i]
            }
        }
        return SweepSnapshotMeta(
            beamColumn = activeBeam,
            beamFrac = beamFrac,
            state = state,
            hasCompleteSweep = hasPreviousSweep(),
            measurements = data.lastMeasurements,
            slowdownLabel = slowdownLabel(screenSec)
        )
    }
}

data class SweepSnapshotMeta(
    val beamColumn: Int,
    val beamFrac: Float,
    val state: SweepState,
    val hasCompleteSweep: Boolean,
    val measurements: ScopeMeasurements?,
    val slowdownLabel: String?
)
