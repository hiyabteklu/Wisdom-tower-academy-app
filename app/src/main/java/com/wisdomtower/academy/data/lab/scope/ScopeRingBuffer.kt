package com.wisdomtower.academy.data.lab.scope

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin oscilloscope acquisition buffer & signal DSP engine (zero allocation per step).
 * Handles:
 *  - Dynamic solver dt = min(T/div / 200, shortestPeriod / 200), floor 1 ns.
 *  - Preallocated FloatArray ring buffers for CH1 & CH2.
 *  - Peak-detect column min/max decimation (never drops narrow spikes).
 *  - Exact linearly-interpolated trigger alignment (steady periodic waves).
 *  - Whole-period measurements (Vpp, Vmax, Vmin, Vavg, Vrms, freq, period, duty, rise, fall, phase).
 *  - Real-time Hann-windowed radix-2 FFT and sinc(x)/x reconstruction (<10 samples/period).
 */
class ScopeRingBuffer(val capacity: Int = ScopeConstants.DEFAULT_BUFFER_SIZE) {
    private val ch1 = FloatArray(capacity)
    private val ch2 = FloatArray(capacity)
    private var writeIdx = 0
    var totalWritten: Long = 0L
        private set
    var sampleDtSec: Double = 5e-6
        private set
    var refWave: FloatArray = FloatArray(0)

    private var avgScratch1 = FloatArray(0)
    private var avgScratch2 = FloatArray(0)

    val count: Int get() = min(totalWritten, capacity.toLong()).toInt()

    fun clear(newDtSec: Double = sampleDtSec) {
        writeIdx = 0
        totalWritten = 0L
        sampleDtSec = newDtSec.coerceIn(ScopeConstants.MIN_DT_SEC, ScopeConstants.MAX_DT_SEC)
    }

    /** Push one sample pair (zero heap allocation). Resets ring if dt changed materially. */
    fun push(v1: Double, v2: Double, dtSec: Double) {
        val safeDt = dtSec.coerceIn(ScopeConstants.MIN_DT_SEC, ScopeConstants.MAX_DT_SEC)
        if (totalWritten > 0L && abs(safeDt - sampleDtSec) > sampleDtSec * 0.05) {
            clear(safeDt)
        } else if (totalWritten == 0L) {
            sampleDtSec = safeDt
        }
        ch1[writeIdx] = if (v1.isFinite()) v1.toFloat() else 0f
        ch2[writeIdx] = if (v2.isFinite()) v2.toFloat() else 0f
        writeIdx++
        if (writeIdx >= capacity) writeIdx = 0
        totalWritten++
    }

    /** Read sample at chronological index 0..(count-1) where 0 is oldest. */
    fun ch1At(index: Int): Float = ch1[physicalIndex(index)]
    fun ch2At(index: Int): Float = ch2[physicalIndex(index)]

    private fun physicalIndex(chronIndex: Int): Int {
        val n = count
        val start = if (totalWritten < capacity.toLong()) 0 else writeIdx
        val p = start + chronIndex
        return if (p >= capacity) p - capacity else p
    }

    /** Store current visible CH1 trace as reference waveform. */
    fun storeRef(wave: FloatArray) {
        refWave = wave.copyOf()
    }

    /**
     * Build a complete UI [ScopeFrame] with trigger interpolation, peak-detect columns,
     * whole-period measurements, phase shift, and optional Math/FFT.
     */
    fun buildFrame(
        settings: ScopeSettings,
        pixelColumns: Int,
        slowMo: Boolean,
        shortestSourcePeriodSec: Double
    ): ScopeFrame {
        val n = count
        val cols = pixelColumns.coerceIn(16, 1024)
        if (n < 2) {
            return ScopeFrame(
                sampleDtSec = sampleDtSec,
                slowMo = slowMo,
                statusText = if (settings.running) "WAIT" else "STOP"
            )
        }

        val dt = sampleDtSec
        val windowSec = settings.timePerDivSec * ScopeConstants.GRID_COLS
        val windowSamples = (windowSec / dt).coerceAtLeast(2.0)
        val horizShiftSamples = (settings.horizOffsetDiv * settings.timePerDivSec) / dt

        // Copy chronological slice (last min(n, capacity)) into linear arrays for DSP.
        val raw1 = FloatArray(n)
        val raw2 = FloatArray(n)
        val ac1Offset: Double
        val ac2Offset: Double
        var s1 = 0.0
        var s2 = 0.0
        for (i in 0 until n) {
            val v1 = ch1At(i)
            val v2 = ch2At(i)
            raw1[i] = v1
            raw2[i] = v2
            s1 += v1
            s2 += v2
        }
        ac1Offset = s1 / n
        ac2Offset = s2 / n

        applyChannelConditioning(raw1, settings.ch1, ac1Offset)
        applyChannelConditioning(raw2, settings.ch2, ac2Offset)

        val trigSrc = if (settings.trigger.sourceChannel == 2) raw2 else raw1
        val trigLevel = settings.trigger.levelVolts.toFloat()
        val trigRising = settings.trigger.edge == TriggerEdge.RISING

        val trigIdx = findTriggerIndex(
            data = trigSrc,
            level = trigLevel,
            rising = trigRising,
            windowSamples = windowSamples,
            horizShiftSamples = horizShiftSamples
        )
        val triggered = trigIdx != null
        val startPos: Double = when {
            triggered -> trigIdx!! - windowSamples * 0.5 + horizShiftSamples
            else -> (n - windowSamples) + horizShiftSamples
        }

        val m1 = measureChannel(raw1, dt)
        val m2 = measureChannel(raw2, dt)
        val phaseDeg = if (m1.freqHz.isFinite() && m1.freqHz > 0.0) {
            measurePhaseDeg(raw1, raw2, dt, m1.freqHz)
        } else Double.NaN

        val shortestP = min(
            shortestSourcePeriodSec,
            if (m1.periodSec.isFinite() && m1.periodSec > 0.0) m1.periodSec else Double.POSITIVE_INFINITY
        )
        val samplesPerPeriod = if (shortestP.isFinite()) shortestP / dt else Double.POSITIVE_INFINITY
        val useSinc = samplesPerPeriod < 10.0

        val c1Min = FloatArray(cols)
        val c1Max = FloatArray(cols)
        val c2Min = FloatArray(cols)
        val c2Max = FloatArray(cols)
        extractColumns(raw1, startPos, windowSamples, cols, useSinc, c1Min, c1Max)
        extractColumns(raw2, startPos, windowSamples, cols, useSinc, c2Min, c2Max)

        // Optional simple exponential average smoothing when ACQUIRE = AVERAGE
        if (settings.acquireMode == AcquireMode.AVERAGE) {
            val alpha = 1f / settings.avgCount.coerceIn(2, 32).toFloat()
            if (avgScratch1.size != cols) {
                avgScratch1 = c1Min.copyOf()
                avgScratch2 = c2Min.copyOf()
            } else {
                for (i in 0 until cols) {
                    val v1 = (c1Min[i] + c1Max[i]) * 0.5f
                    val v2 = (c2Min[i] + c2Max[i]) * 0.5f
                    avgScratch1[i] = avgScratch1[i] + alpha * (v1 - avgScratch1[i])
                    avgScratch2[i] = avgScratch2[i] + alpha * (v2 - avgScratch2[i])
                    c1Min[i] = avgScratch1[i]; c1Max[i] = avgScratch1[i]
                    c2Min[i] = avgScratch2[i]; c2Max[i] = avgScratch2[i]
                }
            }
        }

        // Math channel
        val mathMin = FloatArray(cols)
        val mathMax = FloatArray(cols)
        var fftDb = FloatArray(0)
        when (settings.mathOp) {
            MathOp.ADD -> for (i in 0 until cols) {
                mathMin[i] = c1Min[i] + c2Min[i]
                mathMax[i] = c1Max[i] + c2Max[i]
            }
            MathOp.SUB -> for (i in 0 until cols) {
                mathMin[i] = c1Min[i] - c2Max[i]
                mathMax[i] = c1Max[i] - c2Min[i]
            }
            MathOp.MUL -> for (i in 0 until cols) {
                val a = (c1Min[i] + c1Max[i]) * 0.5f
                val b = (c2Min[i] + c2Max[i]) * 0.5f
                mathMin[i] = a * b
                mathMax[i] = a * b
            }
            MathOp.FFT -> fftDb = computeFftHann(raw1, maxSize = 512)
            MathOp.OFF -> {}
        }

        val status = when {
            !settings.running -> "STOP"
            settings.trigger.mode == TriggerMode.SINGLE && triggered -> "TRIG'D"
            triggered -> "TRIG'D"
            settings.trigger.mode == TriggerMode.AUTO -> "AUTO"
            else -> "WAIT"
        }

        return ScopeFrame(
            sampleDtSec = dt,
            ch1Min = c1Min,
            ch1Max = c1Max,
            ch2Min = c2Min,
            ch2Max = c2Max,
            ch1Raw = raw1,
            ch2Raw = raw2,
            mathMin = mathMin,
            mathMax = mathMax,
            fftDb = fftDb,
            refWave = refWave,
            ch1Meas = m1,
            ch2Meas = m2,
            phaseDeg = phaseDeg,
            triggered = triggered,
            slowMo = slowMo,
            samplesPerPeriod = samplesPerPeriod,
            triggerSampleOffset = trigIdx ?: (n - 1.0),
            statusText = status
        )
    }

    private fun applyChannelConditioning(buf: FloatArray, cfg: ScopeChannelConfig, dcMean: Double) {
        val inv = if (cfg.inverted) -1f else 1f
        when (cfg.coupling) {
            ScopeCoupling.GND -> buf.fill(0f)
            ScopeCoupling.AC -> {
                val mean = dcMean.toFloat()
                for (i in buf.indices) buf[i] = (buf[i] - mean) * inv
            }
            ScopeCoupling.DC -> {
                if (cfg.inverted) for (i in buf.indices) buf[i] = -buf[i]
            }
        }
        if (cfg.bwLimit20Mhz && buf.size > 4) {
            // Gentle 1-pole IIR low-pass smoothing representing 20 MHz band limiting.
            var prev = buf[0]
            for (i in 1 until buf.size) {
                prev += 0.35f * (buf[i] - prev)
                buf[i] = prev
            }
        }
    }

    companion object {
        /** Optimal solver time step per B1: min(T/div / 200, shortestPeriod / 200), floor 1 ns. */
        fun computeDt(timeDivSec: Double, shortestSourcePeriodSec: Double): Double {
            val fromScope = timeDivSec / 200.0
            val fromSrc = if (shortestSourcePeriodSec.isFinite() && shortestSourcePeriodSec > 0.0) {
                shortestSourcePeriodSec / 200.0
            } else {
                Double.POSITIVE_INFINITY
            }
            return min(fromScope, fromSrc).coerceIn(ScopeConstants.MIN_DT_SEC, ScopeConstants.MAX_DT_SEC)
        }

        /** Find latest linearly-interpolated trigger crossing allowing a full screen window. */
        fun findTriggerIndex(
            data: FloatArray,
            level: Float,
            rising: Boolean,
            windowSamples: Double,
            horizShiftSamples: Double = 0.0
        ): Double? {
            val n = data.size
            if (n < 4) return null
            val maxIdx = (n - 1 - windowSamples * 0.5 - horizShiftSamples).toInt().coerceAtMost(n - 2)
            val minIdx = (windowSamples * 0.5 - horizShiftSamples).toInt().coerceAtLeast(1)
            if (maxIdx < minIdx) {
                // Fallback: search anywhere inside buffer so newly started traces still lock
                for (i in n - 2 downTo 0) {
                    val a = data[i]; val b = data[i + 1]
                    if (isCrossing(a, b, level, rising)) {
                        return i + fraction(a, b, level)
                    }
                }
                return null
            }
            for (i in maxIdx downTo minIdx) {
                val a = data[i]; val b = data[i + 1]
                if (isCrossing(a, b, level, rising)) {
                    return i + fraction(a, b, level)
                }
            }
            return null
        }

        private fun isCrossing(a: Float, b: Float, level: Float, rising: Boolean): Boolean =
            if (rising) a < level && b >= level else a > level && b <= level

        private fun fraction(a: Float, b: Float, level: Float): Double {
            val denom = (b - a).toDouble()
            return if (abs(denom) < 1e-12) 0.5 else ((level - a) / denom).coerceIn(0.0, 1.0)
        }

        /** Extract min/max per pixel column (peak detect when decimated; linear or sinc when zoomed in). */
        fun extractColumns(
            data: FloatArray,
            startSample: Double,
            windowSamples: Double,
            cols: Int,
            useSinc: Boolean,
            outMin: FloatArray,
            outMax: FloatArray
        ) {
            val n = data.size
            val samplesPerCol = windowSamples / cols.toDouble()
            for (c in 0 until cols) {
                if (samplesPerCol > 1.25) {
                    val s0 = floor(startSample + c * samplesPerCol).toInt()
                    val s1 = floor(startSample + (c + 1) * samplesPerCol).toInt()
                    val i0 = s0.coerceIn(0, n - 1)
                    val i1 = max(i0, s1.coerceIn(0, n - 1))
                    if (s1 < 0 || s0 >= n) {
                        outMin[c] = Float.NaN
                        outMax[c] = Float.NaN
                    } else {
                        var mn = data[i0]
                        var mx = data[i0]
                        for (k in i0 + 1..i1) {
                            val v = data[k]
                            if (v < mn) mn = v
                            if (v > mx) mx = v
                        }
                        outMin[c] = mn
                        outMax[c] = mx
                    }
                } else {
                    val idxF = startSample + (c + 0.5) * samplesPerCol
                    if (idxF < 0.0 || idxF > n - 1.0) {
                        outMin[c] = Float.NaN
                        outMax[c] = Float.NaN
                    } else {
                        val v = if (useSinc) sincInterpolate(data, idxF) else linearInterpolate(data, idxF)
                        outMin[c] = v
                        outMax[c] = v
                    }
                }
            }
        }

        private fun linearInterpolate(data: FloatArray, idxF: Double): Float {
            val i = idxF.toInt().coerceIn(0, data.lastIndex)
            val frac = (idxF - i).toFloat()
            val j = min(i + 1, data.lastIndex)
            return data[i] + frac * (data[j] - data[i])
        }

        /** Windowed sinc(x)/x reconstruction (used only when < 10 samples per period). */
        fun sincInterpolate(data: FloatArray, idxF: Double, radius: Int = 4): Float {
            val center = idxF.toInt()
            var sum = 0.0
            var wSum = 0.0
            for (k in (center - radius)..(center + radius)) {
                if (k < 0 || k >= data.size) continue
                val x = idxF - k
                val sinc = if (abs(x) < 1e-6) 1.0 else sin(PI * x) / (PI * x)
                val win = 0.5 * (1.0 + cos(PI * x / (radius + 1.0)))
                val w = sinc * win
                sum += data[k] * w
                wSum += w
            }
            return if (abs(wSum) > 1e-9) (sum / wSum).toFloat() else linearInterpolate(data, idxF)
        }

        /** Measure channel over whole periods when periodic, else over available samples. */
        fun measureChannel(data: FloatArray, dt: Double): ChannelMeasurements {
            val n = data.size
            if (n < 2) return ChannelMeasurements()

            var gMin = Double.POSITIVE_INFINITY
            var gMax = Double.NEGATIVE_INFINITY
            for (i in 0 until n) {
                val v = data[i].toDouble()
                if (v < gMin) gMin = v
                if (v > gMax) gMax = v
            }
            val mid = ((gMax + gMin) * 0.5).toFloat()
            val hysteresis = ((gMax - gMin) * 0.05).toFloat()

            // Find rising crossings across mid-level for whole-period calculation
            val rises = ArrayList<Double>(16)
            var wasLow = data[0] < mid - hysteresis
            for (i in 0 until n - 1) {
                val a = data[i]; val b = data[i + 1]
                if (a < mid - hysteresis) wasLow = true
                if (wasLow && a < mid && b >= mid) {
                    rises.add(i + fraction(a, b, mid))
                    wasLow = false
                }
            }

            val iStart: Int
            val iEnd: Int
            val freqHz: Double
            val periodSec: Double
            if (rises.size >= 2) {
                val first = rises.first()
                val last = rises.last()
                periodSec = ((last - first) / (rises.size - 1)) * dt
                freqHz = if (periodSec > 0.0) 1.0 / periodSec else Double.NaN
                iStart = floor(first).toInt().coerceIn(0, n - 2)
                iEnd = floor(last).toInt().coerceIn(iStart + 1, n - 1)
            } else {
                periodSec = Double.NaN
                freqHz = Double.NaN
                iStart = 0
                iEnd = n - 1
            }

            var sum = 0.0
            var sumSq = 0.0
            var vMin = Double.POSITIVE_INFINITY
            var vMax = Double.NEGATIVE_INFINITY
            var hiCount = 0
            val count = iEnd - iStart + 1
            for (i in iStart..iEnd) {
                val v = data[i].toDouble()
                sum += v
                sumSq += v * v
                if (v < vMin) vMin = v
                if (v > vMax) vMax = v
                if (v >= mid) hiCount++
            }
            val vAvg = sum / count
            val vRms = sqrt(sumSq / count)
            val vpp = vMax - vMin
            val dutyPct = if (periodSec.isFinite()) (hiCount.toDouble() / count) * 100.0 else Double.NaN

            // 10%-90% rise and fall times on first complete transition
            val v10 = (vMin + 0.1 * vpp).toFloat()
            val v90 = (vMin + 0.9 * vpp).toFloat()
            var riseStart = -1.0; var riseSec = Double.NaN
            var fallStart = -1.0; var fallSec = Double.NaN
            if (vpp > 1e-4) {
                for (i in iStart until iEnd) {
                    val a = data[i]; val b = data[i + 1]
                    if (riseSec.isNaN()) {
                        if (a < v10 && b >= v10) riseStart = i + fraction(a, b, v10)
                        else if (riseStart >= 0.0 && a < v90 && b >= v90) {
                            riseSec = (i + fraction(a, b, v90) - riseStart) * dt
                        }
                    }
                    if (fallSec.isNaN()) {
                        if (a > v90 && b <= v90) fallStart = i + fraction(a, b, v90)
                        else if (fallStart >= 0.0 && a > v10 && b <= v10) {
                            fallSec = (i + fraction(a, b, v10) - fallStart) * dt
                        }
                    }
                    if (!riseSec.isNaN() && !fallSec.isNaN()) break
                }
            }

            return ChannelMeasurements(
                vpp = vpp,
                vMax = vMax,
                vMin = vMin,
                vAvg = vAvg,
                vRms = vRms,
                freqHz = freqHz,
                periodSec = periodSec,
                dutyPct = dutyPct,
                riseSec = riseSec,
                fallSec = fallSec
            )
        }

        /** Phase difference of CH2 relative to CH1 in degrees (-180..+180; negative = CH2 lags CH1). */
        fun measurePhaseDeg(ch1: FloatArray, ch2: FloatArray, dt: Double, freqHz: Double): Double {
            val n = min(ch1.size, ch2.size)
            if (n < 8 || freqHz <= 0.0 || !freqHz.isFinite()) return Double.NaN
            val m1 = ch1.average().toFloat()
            val m2 = ch2.average().toFloat()
            val t1 = findTriggerIndex(ch1, m1, rising = true, windowSamples = n * 0.5) ?: return Double.NaN
            val t2 = findTriggerIndex(ch2, m2, rising = true, windowSamples = n * 0.5) ?: return Double.NaN
            val periodSamples = 1.0 / (freqHz * dt)
            // Negative means CH2 crosses AFTER CH1 (lag)
            var delta = -((t2 - t1) / periodSamples) * 360.0
            while (delta > 180.0) delta -= 360.0
            while (delta < -180.0) delta += 360.0
            return delta
        }

        /** Auto-scale T/div, V/div, and trigger level so 2-4 periods fit across 12 div and 4-6 div tall. */
        fun autoScale(ch1: ChannelMeasurements, ch2: ChannelMeasurements, currentTimeDiv: Double): Triple<Double, Double, Double> {
            val vpp1 = if (ch1.vpp.isFinite() && ch1.vpp > 1e-4) ch1.vpp else 4.0
            val vDiv1 = ScopeConstants.nearestVoltDiv(vpp1 / 5.0)
            val freq = when {
                ch1.freqHz.isFinite() && ch1.freqHz > 0.0 -> ch1.freqHz
                ch2.freqHz.isFinite() && ch2.freqHz > 0.0 -> ch2.freqHz
                else -> Double.NaN
            }
            val tDiv = if (freq.isFinite()) {
                val targetWindow = 3.0 / freq // 3 periods across 12 divisions
                ScopeConstants.nearestTimeDiv(targetWindow / ScopeConstants.GRID_COLS)
            } else {
                currentTimeDiv
            }
            val trigLevel = if (ch1.vAvg.isFinite()) ch1.vAvg else 0.0
            return Triple(tDiv, vDiv1, trigLevel)
        }

        /** Hann-windowed radix-2 Cooley-Tukey FFT returning magnitude spectrum in dB (0..size/2). */
        fun computeFftHann(data: FloatArray, maxSize: Int = 512): FloatArray {
            var m = 1
            while (m * 2 <= data.size && m * 2 <= maxSize) m *= 2
            if (m < 16) return FloatArray(0)
            val re = DoubleArray(m)
            val im = DoubleArray(m)
            val off = data.size - m
            for (i in 0 until m) {
                val win = 0.5 * (1.0 - cos(2.0 * PI * i / (m - 1)))
                re[i] = data[off + i] * win
            }
            // Bit-reversal permutation
            var j = 0
            for (i in 1 until m) {
                var bit = m shr 1
                while ((j and bit) != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                if (i < j) {
                    val tr = re[i]; re[i] = re[j]; re[j] = tr
                }
            }
            // Iterative butterflies
            var len = 2
            while (len <= m) {
                val ang = -2.0 * PI / len
                val wLenR = cos(ang)
                val wLenI = sin(ang)
                var i = 0
                while (i < m) {
                    var wr = 1.0
                    var wi = 0.0
                    val half = len shr 1
                    for (k in 0 until half) {
                        val uR = re[i + k]; val uI = im[i + k]
                        val vR = re[i + k + half] * wr - im[i + k + half] * wi
                        val vI = re[i + k + half] * wi + im[i + k + half] * wr
                        re[i + k] = uR + vR; im[i + k] = uI + vI
                        re[i + k + half] = uR - vR; im[i + k + half] = uI - vI
                        val nwr = wr * wLenR - wi * wLenI
                        wi = wr * wLenI + wi * wLenR
                        wr = nwr
                    }
                    i += len
                }
                len = len shl 1
            }
            val bins = m / 2
            val out = FloatArray(bins)
            for (k in 0 until bins) {
                val mag = sqrt(re[k] * re[k] + im[k] * im[k]) / (m * 0.25)
                out[k] = (20.0 * log10(max(mag, 1e-5))).toFloat()
            }
            return out
        }
    }
}
