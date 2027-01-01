package com.wisdomtower.academy.data.lab.scope

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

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
        times[idx] = timeSec
        values[idx] = value.toFloat()
        if (count == capacity) head = (head + 1) % capacity else count++
    }

    fun latestTime(): Double = if (count == 0) 0.0 else times[(head + count - 1) % capacity]
    fun oldestTime(): Double = if (count == 0) 0.0 else times[head]
    fun timeAt(logicalIndex: Int): Double = times[(head + logicalIndex) % capacity]
    fun valueAt(logicalIndex: Int): Double = values[(head + logicalIndex) % capacity].toDouble()

    private fun crossing(i: Int, level: Double, edge: TriggerEdge): Double? {
        val v0 = valueAt(i - 1)
        val v1 = valueAt(i)
        val hit = if (edge == TriggerEdge.RISING) v0 < level && v1 >= level else v0 > level && v1 <= level
        if (!hit) return null
        val dv = v1 - v0
        val frac = if (abs(dv) > 1e-12) ((level - v0) / dv).coerceIn(0.0, 1.0) else 0.0
        return timeAt(i - 1) + frac * (timeAt(i) - timeAt(i - 1))
    }

    fun findTriggerTime(level: Double, edge: TriggerEdge, maxTime: Double): Double? {
        for (i in count - 1 downTo 1) {
            if (timeAt(i) > maxTime) continue
            return crossing(i, level, edge) ?: continue
        }
        return null
    }

    /** First trigger crossing at or after [minTime]. */
    fun firstTriggerAfter(level: Double, edge: TriggerEdge, minTime: Double): Double? {
        for (i in 1 until count) {
            if (timeAt(i) < minTime) continue
            return crossing(i, level, edge) ?: continue
        }
        return null
    }

    /** Min/max of the samples that fall in each column of the window. */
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
        val inv = columns.toDouble() / windowSec
        for (i in 0 until count) {
            val x = (timeAt(i) - startTime) * inv
            if (x < 0.0 || x >= columns.toDouble()) continue
            val col = floor(x).toInt()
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
        var armed = false
        var firstCross = Double.NaN
        var lastCross = Double.NaN
        var crosses = 0
        var highTime = 0.0
        var prevT = timeAt(firstIdx)
        var prevV = valueAt(firstIdx)
        for (i in firstIdx + 1..lastIdx) {
            val ti = timeAt(i)
            val v1 = valueAt(i)
            if (prevV >= mid && v1 >= mid) highTime += ti - prevT
            else if (prevV >= mid || v1 >= mid) highTime += 0.5 * (ti - prevT)
            if (!armed) {
                if (prevV <= mid - hyst) armed = true
            } else if (prevV < mid && v1 >= mid) {
                val dv = v1 - prevV
                val frac = if (abs(dv) > 1e-12) ((mid - prevV) / dv).coerceIn(0.0, 1.0) else 0.0
                val tc = prevT + frac * (ti - prevT)
                if (firstCross.isNaN()) firstCross = tc else lastCross = tc
                crosses++
                armed = false
            }
            prevT = ti
            prevV = v1
        }
        val whole = crosses >= 2 && lastCross > firstCross
        val freq = if (whole) (crosses - 1).toDouble() / (lastCross - firstCross) else Double.NaN
        val period = if (freq.isFinite() && freq > 0.0) 1.0 / freq else Double.NaN
        val span = (timeAt(lastIdx) - timeAt(firstIdx)).coerceAtLeast(0.0)
        val duty = if (span > 0.0 && (vMax - vMin) > 1e-3 && freq.isFinite()) {
            (highTime / span * 100.0).coerceIn(0.0, 100.0)
        } else Double.NaN
        var rSum = 0.0
        var rN = 0
        if (whole) {
            for (i in firstIdx..lastIdx) {
                if (timeAt(i) in firstCross..lastCross) {
                    val v = valueAt(i)
                    rSum += v * v
                    rN++
                }
            }
        }
        val rms = if (rN >= 4) sqrt(rSum / rN) else sqrt(sumSq / n)
        return ScopeMeasurements(rms, vMax - vMin, vMin, vMax, avg, freq, period, duty, n)
    }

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

/** 4-channel scope that scrolls with time, so the newest sample is always on screen. */
class LabScopeEngine(capacityPerChannel: Int = 8192) {
    val buffers = Array(4) { ChannelRingBuffer(capacityPerChannel) }
    private val lock = Any()

    /**
     * Peak-detect bin width in seconds. While it is above zero, every bin of this width is stored
     * as its lowest and highest sample, so the buffer always covers several whole screens however
     * fast the simulation steps. Zero stores every sample as it arrives.
     */
    @Volatile
    var binSec: Double = 0.0

    private class Bin {
        var active = false
        var start = 0.0
        var minV = 0.0
        var minT = 0.0
        var maxV = 0.0
        var maxT = 0.0
    }

    private val bins = Array(4) { Bin() }

    /** Full-resolution recent samples, kept only while peak-detect is on, so readouts stay exact. */
    private val raw = Array(4) { ChannelRingBuffer(8192) }
    private val rawStep = DoubleArray(4)
    private val rawLastT = DoubleArray(4)

    companion object {
        /** Where the newest sample sits across the screen. */
        const val LEAD_FRACTION = 0.97

        /** Peak-detect bins per screen window. Two stored samples each, so about four screens fit. */
        const val BINS_PER_WINDOW = 2000

        val VOLT_DIV_STEPS = doubleArrayOf(0.05, 0.1, 0.2, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0)
        val TIME_DIV_STEPS = doubleArrayOf(
            1e-6, 2e-6, 5e-6, 1e-5, 2e-5, 5e-5,
            1e-4, 2e-4, 5e-4, 1e-3, 2e-3, 5e-3,
            1e-2, 2e-2, 5e-2, 0.1, 0.2, 0.5
        )

        fun recommendedDtSec(timeDivSec: Double, shortestSourcePeriodSec: Double?): Double {
            val fromScope = timeDivSec / 200.0
            val fromSource = if (shortestSourcePeriodSec != null && shortestSourcePeriodSec > 0.0) {
                shortestSourcePeriodSec / 200.0
            } else fromScope
            // Keep one whole screen inside the ring buffer so a fast source never shrinks the
            // history to a sliver. Per-column min/max still draws every cycle.
            val keepWindow = timeDivSec / 700.0
            return maxOf(minOf(fromScope, fromSource), keepWindow).coerceIn(1e-9, 0.01)
        }

        fun stepValue(steps: DoubleArray, current: Double, delta: Int): Double {
            var best = 0
            for (i in steps.indices) if (abs(steps[i] - current) < abs(steps[best] - current)) best = i
            return steps[(best + delta).coerceIn(0, steps.lastIndex)]
        }

        fun autoScaleVoltDiv(vpp: Double): Double {
            val target = (vpp / 4.5).coerceAtLeast(0.05)
            return VOLT_DIV_STEPS.firstOrNull { it >= target } ?: VOLT_DIV_STEPS.last()
        }
    }

    fun clearAll() = synchronized(lock) {
        for (i in 0..3) {
            buffers[i].clear()
            raw[i].clear()
            bins[i].active = false
            rawStep[i] = 0.0
            rawLastT[i] = 0.0
        }
    }

    fun clearChannel(channel: Int) = synchronized(lock) {
        val idx = channel.coerceIn(0, 3)
        buffers[idx].clear()
        raw[idx].clear()
        bins[idx].active = false
        rawStep[idx] = 0.0
        rawLastT[idx] = 0.0
    }

    fun record(channel: Int, timeSec: Double, voltage: Double) {
        synchronized(lock) {
            val idx = channel.coerceIn(0, 3)
            val buf = buffers[idx]
            val width = binSec
            if (width <= 0.0 || !timeSec.isFinite() || !voltage.isFinite()) {
                buf.push(timeSec, voltage)
                return@synchronized
            }
            raw[idx].push(timeSec, voltage)
            if (rawLastT[idx] > 0.0 && timeSec > rawLastT[idx]) rawStep[idx] = timeSec - rawLastT[idx]
            rawLastT[idx] = timeSec
            val b = bins[idx]
            if (b.active && timeSec - b.start >= width) {
                flushBin(buf, b)
                b.active = false
            }
            if (!b.active) {
                b.active = true
                b.start = timeSec
                b.minV = voltage
                b.minT = timeSec
                b.maxV = voltage
                b.maxT = timeSec
            } else {
                if (voltage < b.minV) { b.minV = voltage; b.minT = timeSec }
                if (voltage > b.maxV) { b.maxV = voltage; b.maxT = timeSec }
            }
        }
    }

    private fun flushBin(buf: ChannelRingBuffer, b: Bin) {
        if (b.minT == b.maxT) {
            buf.push(b.minT, b.minV)
        } else if (b.minT < b.maxT) {
            buf.push(b.minT, b.minV)
            buf.push(b.maxT, b.maxV)
        } else {
            buf.push(b.maxT, b.maxV)
            buf.push(b.minT, b.minV)
        }
    }

    fun latestTime(): Double = synchronized(lock) { latestNoLock() }

    private fun latestNoLock(): Double = maxOf(
        buffers[0].latestTime(), buffers[1].latestTime(),
        buffers[2].latestTime(), buffers[3].latestTime()
    )

    /**
     * Left edge of the visible window. It follows the newest sample, which stays just inside
     * the right edge; before the first screen is full the trace grows from the left.
     */
    fun computeWindowStart(config: ScopeConfig): Double? = synchronized(lock) {
        val latest = latestNoLock()
        if (latest <= 0.0) null else maxOf(0.0, latest - config.windowSec * LEAD_FRACTION)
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
        val bias = if (coupling == ScopeCoupling.AC) {
            buf.meanInWindow(startTime, windowSec).toFloat()
        } else 0f
        if (bias != 0f || inverted) {
            for (c in 0 until columns) {
                if (!outHas[c]) continue
                val a = outMin[c] - bias
                val b = outMax[c] - bias
                outMin[c] = if (inverted) -b else a
                outMax[c] = if (inverted) -a else b
            }
        }
    }

    /**
     * Measures the samples inside the given window. When the display is peak-detected and the
     * simulation step is much finer than a bin, the readout comes from the full-resolution
     * samples instead, so frequency, period, duty, RMS and Vpp stay exact at any time/div.
     */
    fun measureChannel(
        channel: Int,
        startTime: Double,
        windowSec: Double,
        coupling: ScopeCoupling = ScopeCoupling.DC,
        inverted: Boolean = false
    ): ScopeMeasurements = synchronized(lock) {
        val idx = channel.coerceIn(0, 3)
        val buf = buffers[idx]
        if (coupling == ScopeCoupling.GND) return@synchronized ScopeMeasurements(sampleCount = buf.size)
        val fine = raw[idx]
        val useRaw = binSec > 0.0 && fine.size >= 16 && rawStep[idx] > 0.0 && rawStep[idx] < binSec / 4.0
        val m = if (useRaw) {
            val from = maxOf(startTime, fine.oldestTime())
            val to = min(startTime + windowSec, fine.latestTime())
            if (to > from) fine.measure(from, to - from)
            else fine.measure(fine.oldestTime(), fine.latestTime() - fine.oldestTime())
        } else {
            buf.measure(startTime, windowSec)
        }
        if (m.sampleCount < 2) return@synchronized m
        if (coupling == ScopeCoupling.AC) {
            val lo = m.vMin - m.vAvg
            val hi = m.vMax - m.vAvg
            return@synchronized m.copy(
                rms = sqrt((m.rms * m.rms - m.vAvg * m.vAvg).coerceAtLeast(0.0)),
                vMin = if (inverted) -hi else lo,
                vMax = if (inverted) -lo else hi,
                vAvg = 0.0
            )
        }
        if (inverted) m.copy(vMin = -m.vMax, vMax = -m.vMin, vAvg = -m.vAvg) else m
    }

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
        val target = startTime + frac.coerceIn(0f, 1f) * windowSec
        var best = 0
        for (i in 1 until buf.size) {
            if (abs(buf.timeAt(i) - target) < abs(buf.timeAt(best) - target)) best = i
        }
        val bias = if (coupling == ScopeCoupling.AC) buf.meanInWindow(startTime, windowSec) else 0.0
        val v = buf.valueAt(best) - bias
        if (inverted) -v else v
    }
}
