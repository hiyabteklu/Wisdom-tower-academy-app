package com.wisdomtower.academy.data.lab.scope

/**
 * Pure Kotlin models and constants for the WT-1202 virtual bench oscilloscope.
 * Contains no `android.*` or `org.json` dependencies so it can be unit-tested on the JVM.
 */

object ScopeConstants {
    const val GRID_COLS = 12
    const val GRID_ROWS = 8
    const val MIN_DT_SEC = 1e-9
    const val MAX_DT_SEC = 0.05
    const val DEFAULT_BUFFER_SIZE = 16384

    /** 1-2-5 sequence from 1 us/div to 1 s/div. */
    val TIME_DIV_STEPS = doubleArrayOf(
        1e-6, 2e-6, 5e-6,
        1e-5, 2e-5, 5e-5,
        1e-4, 2e-4, 5e-4,
        1e-3, 2e-3, 5e-3,
        1e-2, 2e-2, 5e-2,
        1e-1, 2e-1, 5e-1,
        1.0
    )

    /** 1-2-5 sequence from 10 mV/div to 50 V/div. */
    val VOLT_DIV_STEPS = doubleArrayOf(
        0.01, 0.02, 0.05,
        0.1, 0.2, 0.5,
        1.0, 2.0, 5.0,
        10.0, 20.0, 50.0
    )

    fun nearestTimeDiv(raw: Double): Double = nearestStep(raw, TIME_DIV_STEPS)
    fun nearestVoltDiv(raw: Double): Double = nearestStep(raw, VOLT_DIV_STEPS)

    fun stepTimeDiv(current: Double, delta: Int): Double = stepInArray(current, TIME_DIV_STEPS, delta)
    fun stepVoltDiv(current: Double, delta: Int): Double = stepInArray(current, VOLT_DIV_STEPS, delta)

    private fun nearestStep(raw: Double, steps: DoubleArray): Double {
        for (s in steps) if (s >= raw * 0.98) return s
        return steps.last()
    }

    private fun stepInArray(current: Double, steps: DoubleArray, delta: Int): Double {
        var bestIdx = 0
        var bestDist = kotlin.math.abs(steps[0] - current)
        for (i in 1 until steps.size) {
            val d = kotlin.math.abs(steps[i] - current)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return steps[(bestIdx + delta).coerceIn(0, steps.lastIndex)]
    }
}

enum class ScopeCoupling(val label: String) { DC("DC"), AC("AC"), GND("GND") }
enum class TriggerMode(val label: String) { AUTO("AUTO"), NORMAL("NORM"), SINGLE("SINGLE") }
enum class TriggerEdge(val label: String) { RISING("RISE"), FALLING("FALL") }
enum class AcquireMode(val label: String) { NORMAL("NORM"), PEAK("PEAK"), AVERAGE("AVG") }
enum class MathOp(val label: String) { OFF("OFF"), ADD("A+B"), SUB("A-B"), MUL("AxB"), FFT("FFT") }
enum class ProbeAttenuation(val factor: Double, val label: String) {
    X1(1.0, "1X"),
    X10(10.0, "10X"),
    X100(100.0, "100X"),
    X1000(1000.0, "1000X")
}
enum class DisplayStyle(val label: String) { VECTORS("VECT"), DOTS("DOTS") }
enum class ScopePanelTab(val label: String) { VERTICAL("VERT"), HORIZONTAL("HORI"), TRIGGER("TRIG"), MENU("MENU") }
enum class ScopeSoftMenu { NONE, CH1, CH2, MATH, HORI, TRIG, ACQUIRE, DISPLAY, CURSORS, MEASURE, SAVE, UTILITY, HELP }

data class ScopeProbeRef(
    val partId: String,
    val pin: Int = 0,
    val refPartId: String? = null,
    val refPin: Int = 0
)

data class ScopeChannelConfig(
    val enabled: Boolean = true,
    val probe: ScopeProbeRef? = null,
    val voltsPerDiv: Double = 2.0,
    val offsetDiv: Float = 0f,
    val coupling: ScopeCoupling = ScopeCoupling.DC,
    val bwLimit20Mhz: Boolean = false,
    val inverted: Boolean = false,
    val fineScale: Boolean = false,
    val attenuation: ProbeAttenuation = ProbeAttenuation.X1
)

data class ScopeTriggerConfig(
    val sourceChannel: Int = 1, // 1 or 2
    val edge: TriggerEdge = TriggerEdge.RISING,
    val levelVolts: Double = 0.0,
    val mode: TriggerMode = TriggerMode.AUTO,
    val holdoffSec: Double = 0.0
)

data class ScopeCursorConfig(
    val enabled: Boolean = false,
    val timeMode: Boolean = true,
    val t1Frac: Float = 0.25f, // 0..1 across screen
    val t2Frac: Float = 0.75f,
    val v1Frac: Float = 0.30f, // 0..1 top to bottom
    val v2Frac: Float = 0.70f
)

data class ScopeSettings(
    val ch1: ScopeChannelConfig = ScopeChannelConfig(enabled = true, voltsPerDiv = 2.0, offsetDiv = 1.0f),
    val ch2: ScopeChannelConfig = ScopeChannelConfig(enabled = true, voltsPerDiv = 2.0, offsetDiv = -1.0f),
    val trigger: ScopeTriggerConfig = ScopeTriggerConfig(),
    val timePerDivSec: Double = 5e-4,
    val horizOffsetDiv: Float = 0f,
    val acquireMode: AcquireMode = AcquireMode.NORMAL,
    val avgCount: Int = 4,
    val mathOp: MathOp = MathOp.OFF,
    val refVisible: Boolean = false,
    val displayStyle: DisplayStyle = DisplayStyle.VECTORS,
    val persistence: Boolean = false,
    val xyMode: Boolean = false,
    val brightness: Float = 0.9f,
    val cursors: ScopeCursorConfig = ScopeCursorConfig(),
    val menuOpen: Boolean = true,
    val activeMenu: ScopeSoftMenu = ScopeSoftMenu.CH1,
    val running: Boolean = true
)

data class ChannelMeasurements(
    val vpp: Double = Double.NaN,
    val vMax: Double = Double.NaN,
    val vMin: Double = Double.NaN,
    val vAvg: Double = Double.NaN,
    val vRms: Double = Double.NaN,
    val freqHz: Double = Double.NaN,
    val periodSec: Double = Double.NaN,
    val dutyPct: Double = Double.NaN,
    val riseSec: Double = Double.NaN,
    val fallSec: Double = Double.NaN
)

data class ScopeFrame(
    val sampleDtSec: Double = 5e-6,
    val ch1Min: FloatArray = FloatArray(0),
    val ch1Max: FloatArray = FloatArray(0),
    val ch2Min: FloatArray = FloatArray(0),
    val ch2Max: FloatArray = FloatArray(0),
    val ch1Raw: FloatArray = FloatArray(0),
    val ch2Raw: FloatArray = FloatArray(0),
    val mathMin: FloatArray = FloatArray(0),
    val mathMax: FloatArray = FloatArray(0),
    val fftDb: FloatArray = FloatArray(0),
    val refWave: FloatArray = FloatArray(0),
    val ch1Meas: ChannelMeasurements = ChannelMeasurements(),
    val ch2Meas: ChannelMeasurements = ChannelMeasurements(),
    val phaseDeg: Double = Double.NaN,
    val triggered: Boolean = false,
    val slowMo: Boolean = false,
    val samplesPerPeriod: Double = Double.POSITIVE_INFINITY,
    val triggerSampleOffset: Double = 0.0,
    val statusText: String = "AUTO"
)
