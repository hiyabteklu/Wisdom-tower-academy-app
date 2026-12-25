package com.wisdomtower.academy.data.lab.scope

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * Pure Kotlin 4-channel oscilloscope engine backed by preallocated FloatArray/DoubleArray ring buffers.
 * Zero heap allocation during sampling or peak-detect column extraction.
 * No `android.*` imports so it runs directly in JVM unit tests.
 */
enum class TriggerEdge { RISING, FALLING }
enum class TriggerMode { AUTO, NORMAL, SINGLE }
enum class ScopeCoupling { DC, AC, GND }

data class ScopeMeasurements(
    val rms: Double = 0.0,
    val vpp: Double = 0.0,
    val vMin: Double = 0.0,
    val vMax: Double = 0.0,
    val vAvg: Double = 0.0,
    val freqHz: Double = Double.NaN,
    val periodSec: Double = Double.NaN,
    val dutyPct: Double = Double.NaN,
    val sampleCount: Int = 0
)

data class ScopeChannelConfig(
    val partId: String? = null,
    val pin: Int = 0,
    val refPartId: String? = null,
    val refPin: Int = 0,
    val enabled: Boolean = true,
    val voltDiv: Double = 2.0,
    val offsetDiv: Float = 0f,
    val coupling: ScopeCoupling = ScopeCoupling.DC,
    val probeAtten: Int = 1,
    val inverted: Boolean = false
)

data class ScopeConfig(
    val timeDivSec: Double = 5e-4,
    val hOffsetDiv: Float = 0f,
    val triggerChannel: Int = 0,
    val triggerLevelV: Double = 0.0,
    val triggerEdge: TriggerEdge = TriggerEdge.RISING,
    val triggerMode: TriggerMode = TriggerMode.AUTO,
    val running: Boolean = true,
    val singleArmed: Boolean = false,
    val singleTriggered: Boolean = false,
    val showCursors: Boolean = false,
    val showMenu: Boolean = true,
    val showMeasure: Boolean = true,
    val mathEnabled: Boolean = false,
    val cursorA: Float = 0.25f,
    val cursorB: Float = 0.75f,
    val activeChannel: Int = 0,
    val channels: List<ScopeChannelConfig> = listOf(
        ScopeChannelConfig(enabled = true, voltDiv = 2.0),
        ScopeChannelConfig(enabled = true, voltDiv = 2.0),
        ScopeChannelConfig(enabled = false, voltDiv = 2.0),
        ScopeChannelConfig(enabled = false, voltDiv = 2.0)
    )
) {
    val windowSec: Double get() = timeDivSec * DIVS_X
}

const val SCOPE_DIVS_X = 10
const val SCOPE_DIVS_Y = 8
private const val DIVS_X = SCOPE_DIVS_X

class ChannelRingBuffer(val capacity: Int = 8192) {
    private val times = DoubleArray(capacity)
    private val values = FloatArray(capacity)
    private var head = 0
    private var count = 0

    val size: Int get() = count

    fun clear() {
        head = 0
        count = 0
    }

    fun push(timeSec: Double, value: Double) {
        if (!timeSec.isFinite() || !value.isFinite()) return
        val idx = (head + count) % capacity
        if (count == capacity) {
            head = (head + 1) % capacity
            times[idx] = timeSec
            values[idx] = value.toFloat()
        } else {
            times[idx] = timeSec
            values[idx] = value.toFloat()
            count++
        }
    }

    fun latestTime(): Double = if (count == 0) 0.0 else times[(head + count - 1) % capacity]
    fun oldestTime(): Double = if (count == 0) 0.0 else times[head]
    fun timeAt(logicalIndex: Int): Double = times[(head + logicalIndex) % capacity]
    fun valueAt(logicalIndex: Int): Double = values[(head + logicalIndex) % capacity].toDouble()

    /**
     * Find the most recent trigger crossing of [level] on [edge] strictly before [maxTime].
     * Uses linear interpolation for crisp, jitter-free waveform lock.
     */
    fun findTriggerTime(level: Double, edge: TriggerEdge, maxTime: Double): Double? {
        if (count < 2) return null
        for (i in count - 1 downTo 1) {
            val t1 = timeAt(i)
            if (t1 > maxTime) continue
            val t0 = timeAt(i - 1)
            val v0 = valueAt(i - 1)
            val v1 = valueAt(i)
            val hit = if (edge == TriggerEdge.RISING) {
                v0 < level && v1 >= level
            } else {
                v0 > level && v1 <= level
            }
            if (hit) {
                val dv = v1 - v0
                val frac = if (abs(dv) > 1e-12) ((level - v0) / dv).coerceIn(0.0, 1.0) else 0.0
                return t0 + frac * (t1 - t0)
            }
        }
        return null
    }

    /**
     * Extract min/max peak envelopes into preallocated [outMin] and [outMax] of length [columns].
     * Returns true for each column that received at least one sample via [outHas].
     */
    fun extractColumns(
        startTime: Double,
        windowSec: Double,
        columns: Int,
        outMin: FloatArray,
        outMax: FloatArray,
        outHas: BooleanArray
    ) {
        for (c in 0 until columns) {
            outHas[c] = false
            outMin[c] = 0f
            outMax[c] = 0f
        }
        if (count == 0 || columns <= 0 || windowSec <= 0.0) return
        val invWindow = columns.toDouble() / windowSec
        for (i in 0 until count) {
            val t = timeAt(i)
            val x = (t - startTime) * invWindow
            if (x < 0.0 || x >= columns.toDouble()) continue
            val col = floor(x).toInt().coerceIn(0, columns - 1)
            val v = values[(head + i) % capacity]
            if (!outHas[col]) {
                outHas[col] = true
                outMin[col] = v
                outMax[col] = v
            } else {
                if (v < outMin[col]) outMin[col] = v
                if (v > outMax[col]) outMax[col] = v
            }
        }
    }

    /** Measure RMS, P-P, Min, Max, Avg, and Frequency over [startTime, startTime + windowSec]. */
    fun measure(startTime: Double, windowSec: Double): ScopeMeasurements {
        if (count < 2 || windowSec <= 0.0) return ScopeMeasurements()
        val endTime = startTime + windowSec
        var sum = 0.0
        var sumSq = 0.0
        var vMin = Double.POSITIVE_INFINITY
        var vMax = Double.NEGATIVE_INFINITY
        var n = 0
        var firstIdx = -1
        var lastIdx = -1

        for (i in 0 until count) {
            val t = timeAt(i)
            if (t < startTime || t > endTime) continue
            val v = valueAt(i)
            if (firstIdx < 0) firstIdx = i
            lastIdx = i
            sum += v
            sumSq += v * v
            if (v < vMin) vMin = v
            if (v > vMax) vMax = v
            n++
        }
        if (n < 2) return ScopeMeasurements(sampleCount = n)

        val avg = sum / n
        val mid = 0.5 * (vMin + vMax)
        val hyst = ((vMax - vMin) * 0.08).coerceAtLeast(1e-4)

        // Whole-period frequency & duty cycle from rising/falling crossings through mid-point
        var armed = false
        var firstCross = Double.NaN
        var lastCross = Double.NaN
        var crosses = 0
        var highTime = 0.0
        var prevT = timeAt(firstIdx)
        var prevV = valueAt(firstIdx)
        for (i in firstIdx + 1..lastIdx) {
            val ti = timeAt(i)
            val v0 = prevV
            val v1 = valueAt(i)
            if (v0 >= mid && v1 >= mid) {
                highTime += (ti - prevT)
            } else if (v0 >= mid || v1 >= mid) {
                highTime += 0.5 * (ti - prevT)
            }
            if (!armed) {
                if (v0 <= mid - hyst) armed = true
            } else if (v0 < mid && v1 >= mid) {
                val dv = v1 - v0
                val frac = if (abs(dv) > 1e-12) ((mid - v0) / dv).coerceIn(0.0, 1.0) else 0.0
                val tc = prevT + frac * (ti - prevT)
                if (firstCross.isNaN()) firstCross = tc else lastCross = tc
                crosses++
                armed = false
            }
            prevT = ti
            prevV = v1
        }
        val freq = if (crosses >= 2 && lastCross > firstCross) {
            (crosses - 1).toDouble() / (lastCross - firstCross)
        } else {
            Double.NaN
        }
        val period = if (freq.isFinite() && freq > 0.0) 1.0 / freq else Double.NaN
        val spanT = (timeAt(lastIdx) - timeAt(firstIdx)).coerceAtLeast(0.0)
        val duty = if (spanT > 0.0 && (vMax - vMin) > 1e-3 && freq.isFinite()) {
            (highTime / spanT * 100.0).coerceIn(0.0, 100.0)
        } else {
            Double.NaN
        }

        // Compute RMS over whole cycles when possible for rock-solid AC readings
        var rmsSumSq = 0.0
        var rmsN = 0
        if (crosses >= 2 && lastCross > firstCross) {
            for (i in firstIdx..lastIdx) {
                val t = timeAt(i)
                if (t in firstCross..lastCross) {
                    val v = valueAt(i)
                    rmsSumSq += v * v
                    rmsN++
                }
            }
        }
        val rms = if (rmsN >= 4) sqrt(rmsSumSq / rmsN) else sqrt(sumSq / n)

        return ScopeMeasurements(
            rms = rms,
            vpp = vMax - vMin,
            vMin = vMin,
            vMax = vMax,
            vAvg = avg,
            freqHz = freq,
            periodSec = period,
            dutyPct = duty,
            sampleCount = n
        )
    }

    /** Mean value over [startTime, startTime + windowSec] for true AC-coupling DC removal. */
    fun meanInWindow(startTime: Double, windowSec: Double): Double {
        if (count == 0 || windowSec <= 0.0) return 0.0
        val endTime = startTime + windowSec
        var sum = 0.0
        var n = 0
        for (i in 0 until count) {
            val t = timeAt(i)
            if (t < startTime || t > endTime) continue
            sum += valueAt(i)
            n++
        }
        return if (n > 0) sum / n else 0.0
    }
}

/**
 * Multi-channel oscilloscope engine holding 4 ring buffers and computing clean trigger-locked windows.
 */
class LabScopeEngine(capacityPerChannel: Int = 8192) {
    val buffers = Array(4) { ChannelRingBuffer(capacityPerChannel) }
    private var lock = Any()

    companion object {
        val VOLT_DIV_STEPS = doubleArrayOf(0.05, 0.1, 0.2, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0)
        val TIME_DIV_STEPS = doubleArrayOf(
            1e-6, 2e-6, 5e-6, 1e-5, 2e-5, 5e-5,
            1e-4, 2e-4, 5e-4, 1e-3, 2e-3, 5e-3,
            1e-2, 2e-2, 5e-2, 0.1, 0.2, 0.5
        )

        /** Dynamic step size matching time/div and fastest active source period (floor 1 ns). */
        fun recommendedDtSec(timeDivSec: Double, shortestSourcePeriodSec: Double?): Double {
            val fromScope = timeDivSec / 200.0
            val fromSource = if (shortestSourcePeriodSec != null && shortestSourcePeriodSec > 0.0) {
                shortestSourcePeriodSec / 200.0
            } else {
                fromScope
            }
            return minOf(fromScope, fromSource).coerceIn(1e-9, 0.01)
        }

        fun stepValue(steps: DoubleArray, current: Double, delta: Int): Double {
            var best = 0
            var bestDist = Double.POSITIVE_INFINITY
            for (i in steps.indices) {
                val d = abs(steps[i] - current)
                if (d < bestDist) {
                    bestDist = d
                    best = i
                }
            }
            return steps[(best + delta).coerceIn(0, steps.lastIndex)]
        }

        fun autoScaleVoltDiv(vpp: Double): Double {
            val target = (vpp / 4.5).coerceAtLeast(0.05)
            return VOLT_DIV_STEPS.firstOrNull { it >= target } ?: VOLT_DIV_STEPS.last()
        }
    }

    fun clearAll() = synchronized(lock) {
        for (i in 0..3) buffers[i].clear()
    }

    fun clearChannel(channel: Int) = synchronized(lock) {
        buffers[channel.coerceIn(0, 3)].clear()
    }

    fun record(channel: Int, timeSec: Double, voltage: Double) = synchronized(lock) {
        buffers[channel.coerceIn(0, 3)].push(timeSec, voltage)
    }

    fun latestTime(): Double = synchronized(lock) {
        var t = 0.0
        for (i in 0..3) {
            val lt = buffers[i].latestTime()
            if (lt > t) t = lt
        }
        t
    }

    /** Compute display window start time according to trigger settings & H-POS knob. Always prefers a FULL 10-div window. */
    fun computeWindowStart(config: ScopeConfig): Double? = synchronized(lock) {
        val window = config.windowSec
        val hShiftSec = (config.hOffsetDiv.toDouble() * config.timeDivSec)
        val latest = latestTimeNoLock()
        if (latest <= 0.0) return@synchronized null

        val trigCh = config.triggerChannel.coerceIn(0, 3)
        val buf = buffers[trigCh]
        // Search ending 0.8 windows before latest so trigger sits at 20% from left and fills the full right 80%!
        val fullWindowEnd = latest - window * 0.8
        val trigTime = if (buf.size >= 2) {
            val preferred = if (fullWindowEnd > buf.oldestTime()) {
                buf.findTriggerTime(config.triggerLevelV, config.triggerEdge, fullWindowEnd)
            } else null
            preferred ?: buf.findTriggerTime(config.triggerLevelV, config.triggerEdge, latest)
        } else null

        val base = when (config.triggerMode) {
            TriggerMode.AUTO -> {
                if (trigTime != null && (latest - trigTime) >= window * 0.65) {
                    (trigTime - window * 0.2).coerceAtLeast(buf.oldestTime())
                } else {
                    (latest - window).coerceAtLeast(0.0)
                }
            }
            TriggerMode.NORMAL, TriggerMode.SINGLE -> {
                if (trigTime != null) {
                    (trigTime - window * 0.2).coerceAtLeast(buf.oldestTime())
                } else null
            }
        }
        base?.let { (it - hShiftSec).coerceAtLeast(0.0) }
    }

    private fun latestTimeNoLock(): Double {
        var t = 0.0
        for (i in 0..3) {
            val lt = buffers[i].latestTime()
            if (lt > t) t = lt
        }
        return t
    }

    fun extractChannelColumns(
        channel: Int,
        startTime: Double,
        windowSec: Double,
        columns: Int,
        outMin: FloatArray,
        outMax: FloatArray,
        outHas: BooleanArray,
        coupling: ScopeCoupling = ScopeCoupling.DC,
        inverted: Boolean = false
    ) = synchronized(lock) {
        val buf = buffers[channel.coerceIn(0, 3)]
        if (coupling == ScopeCoupling.GND) {
            for (c in 0 until columns) {
                outHas[c] = true
                outMin[c] = 0f
                outMax[c] = 0f
            }
            return@synchronized
        }
        buf.extractColumns(startTime, windowSec, columns, outMin, outMax, outHas)
        val dcBias = if (coupling == ScopeCoupling.AC) buf.meanInWindow(startTime, windowSec).toFloat() else 0f
        if (dcBias != 0f || inverted) {
            for (c in 0 until columns) {
                if (!outHas[c]) continue
                val a = outMin[c] - dcBias
                val b = outMax[c] - dcBias
                if (inverted) {
                    outMin[c] = -b
                    outMax[c] = -a
                } else {
                    outMin[c] = a
                    outMax[c] = b
                }
            }
        }
    }

    fun measureChannel(
        channel: Int,
        startTime: Double,
        windowSec: Double,
        coupling: ScopeCoupling = ScopeCoupling.DC,
        inverted: Boolean = false
    ): ScopeMeasurements = synchronized(lock) {
        if (coupling == ScopeCoupling.GND) {
            return@synchronized ScopeMeasurements(sampleCount = buffers[channel.coerceIn(0, 3)].size)
        }
        val m = buffers[channel.coerceIn(0, 3)].measure(startTime, windowSec)
        if (m.sampleCount < 2) return@synchronized m
        if (coupling == ScopeCoupling.AC) {
            val newMin = m.vMin - m.vAvg
            val newMax = m.vMax - m.vAvg
            val acRmsSq = (m.rms * m.rms - m.vAvg * m.vAvg).coerceAtLeast(0.0)
            return@synchronized m.copy(
                rms = sqrt(acRmsSq),
                vMin = if (inverted) -newMax else newMin,
                vMax = if (inverted) -newMin else newMax,
                vAvg = 0.0
            )
        }
        if (inverted) {
            return@synchronized m.copy(vMin = -m.vMax, vMax = -m.vMin, vAvg = -m.vAvg)
        }
        m
    }

    /** Sample voltage at normalized horizontal fraction [frac] in [0..1]. */
    fun valueAtFraction(
        channel: Int,
        startTime: Double,
        windowSec: Double,
        frac: Float,
        coupling: ScopeCoupling = ScopeCoupling.DC,
        inverted: Boolean = false
    ): Double? = synchronized(lock) {
        if (coupling == ScopeCoupling.GND) return@synchronized 0.0
        val buf = buffers[channel.coerceIn(0, 3)]
        if (buf.size == 0) return@synchronized null
        val targetT = startTime + frac.coerceIn(0f, 1f) * windowSec
        var bestIdx = -1
        var bestDist = Double.POSITIVE_INFINITY
        for (i in 0 until buf.size) {
            val d = abs(buf.timeAt(i) - targetT)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        if (bestIdx >= 0) {
            val bias = if (coupling == ScopeCoupling.AC) buf.meanInWindow(startTime, windowSec) else 0.0
            val v = buf.valueAt(bestIdx) - bias
            if (inverted) -v else v
        } else null
    }
}
