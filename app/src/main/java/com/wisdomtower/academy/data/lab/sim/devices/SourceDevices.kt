package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Independent voltage sources (DC, AC Sine, Square, Triangle, Sawtooth, Pulse, Rail, AM, FM, Wobbulator, Noise, Antenna)
 * and independent current sources (DC Current, Solar Cell).
 */
class VoltageSourceDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int,
    private val valueAt: (Double) -> Double
) : SimDevice {
    private var branch = -1
    override val extraBranches: Int get() = 1

    override fun assignBranches(firstBranch: Int) {
        branch = firstBranch
    }

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampVoltageSource(nPos, nNeg, branch, valueAt(time))
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double =
        if (branch > 0 && branch <= sol.size) sol[branch - 1] else 0.0

    override fun powerWatts(sol: DoubleArray, time: Double, dt: Double): Double {
        // Negative when the source is delivering power (passive sign convention).
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        return (vp - vn) * current(sol, time, dt)
    }
}

/** Thevenin battery model: ideal EMF in series with a configurable internal resistance. */
class BatteryDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int,
    private val emf: Double,
    private val internalResistance: Double
) : SimDevice {
    private val resistance = internalResistance.coerceIn(1e-3, 1e6)

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val conductance = 1.0 / resistance
        mna.stampConductance(nPos, nNeg, conductance)
        mna.stampCurrent(nNeg, nPos, emf * conductance)
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double {
        val vp = if (nPos > 0 && nPos <= sol.size) sol[nPos - 1] else 0.0
        val vn = if (nNeg > 0 && nNeg <= sol.size) sol[nNeg - 1] else 0.0
        return (emf - (vp - vn)) / resistance
    }
}

class CurrentSourceDevice(
    override val partId: String,
    private val nFrom: Int,
    private val nTo: Int,
    private val valueAt: (Double) -> Double
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampCurrent(nFrom, nTo, valueAt(time))
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = valueAt(time)
}

/**
 * Solar cell: single-diode model. Photocurrent Iph (proportional to light) in parallel with a diode and a
 * shunt resistance, in series with a small series resistance. Open-circuit voltage falls as light falls, as in
 * a real cell. Output current flows out of the positive terminal.
 */
class SolarCellDevice(
    override val partId: String,
    private val nPos: Int,
    private val nNeg: Int,
    private val iPhoto: Double,
    private val vOpenRated: Double,
    iShortRated: Double
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    private val vt = 0.02585
    private val n = 1.5
    // Saturation current set so the rated cell reaches vOpenRated at rated short-circuit current.
    private val isSat = (iShortRated / kotlin.math.exp((vOpenRated / (n * vt)).coerceIn(1.0, 40.0))).coerceAtLeast(1e-16)
    private val rShunt = 1_000.0
    private var lastI = 0.0

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampCurrent(nNeg, nPos, iPhoto)
        val vd = (mna.nodeV(guess, nPos) - mna.nodeV(guess, nNeg)).coerceIn(-5.0, vOpenRated + 0.5)
        val ev = kotlin.math.exp((vd / (n * vt)).coerceIn(-40.0, 38.0))
        val id = isSat * (ev - 1.0)
        val gd = (isSat * ev / (n * vt)).coerceAtLeast(1e-12)
        mna.stampNonlinearBranch(nPos, nNeg, id, gd, vd)
        mna.stampConductance(nPos, nNeg, 1.0 / rShunt)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val v = (if (nPos > 0) sol[nPos - 1] else 0.0) - (if (nNeg > 0) sol[nNeg - 1] else 0.0)
        val vd = v.coerceIn(-5.0, vOpenRated + 0.5)
        val id = isSat * (kotlin.math.exp((vd / (n * vt)).coerceIn(-40.0, 38.0)) - 1.0)
        lastI = iPhoto - id - v / rShunt
    }

    override fun current(sol: DoubleArray, time: Double, dt: Double): Double = lastI
    override fun reset() { lastI = 0.0 }
}

/** Deterministic PRNG for repeatable offline noise source without allocating Random. */
private fun hashNoise(t: Double, seed: Int): Double {
    val x = sin(t * 123456.7 + seed * 78.233) * 43758.5453
    return (x - floor(x)) * 2.0 - 1.0
}

internal fun buildSourceDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n0 = nodeOf(0)
    val n1 = nodeOf(1)
    return when (part.type) {
        "dc_source" -> {
            val v = part.param("v", 9.0)
            VoltageSourceDevice(part.id, n0, n1) { v }
        }
        "device_battery" -> BatteryDevice(
            part.id, n0, n1,
            part.param("v", 3.7),
            part.param("rInternal", 0.15)
        )
        "rail" -> {
            val v = part.param("v", 5.0)
            VoltageSourceDevice(part.id, n0, 0) { v }
        }
        "current_source" -> {
            val i = part.param("i", 0.01)
            CurrentSourceDevice(part.id, n0, n1) { i }
        }
        "ac_source" -> {
            val amp = part.param("amp", 5.0)
            val freq = part.param("f", 1000.0)
            val off = part.param("offset", 0.0)
            val phase = part.param("phase", 0.0) * (PI / 180.0)
            VoltageSourceDevice(part.id, n0, n1) { t -> off + amp * sin(2.0 * PI * freq * t + phase) }
        }
        "audio_input", "microphone" -> {
            val amp = part.param("amp", 0.2)
            val freq = part.param("f", 1000.0).coerceAtLeast(0.1)
            val off = part.param("offset", 0.0)
            VoltageSourceDevice(part.id, n0, n1) { t -> off + amp * sin(2.0 * PI * freq * t) }
        }
        "sensor_pressure", "sensor_gyro", "sensor_light", "sensor_magnetic",
        "sensor_proximity", "sensor_temperature", "sensor_humidity" -> {
            val value = part.param("value", 2.5).coerceIn(0.0, 5.0)
            VoltageSourceDevice(part.id, n0, n1) { value }
        }
        "square_source" -> {
            val amp = part.param("amp", 5.0)
            val freq = part.param("f", 1000.0).coerceAtLeast(1e-3)
            val off = part.param("offset", 0.0)
            val duty = part.param("duty", 0.5).coerceIn(0.01, 0.99)
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val frac = (t * freq) % 1.0
                val norm = if (frac < 0.0) frac + 1.0 else frac
                if (norm < duty) off + amp else off - amp
            }
        }
        "triangle_source" -> {
            val amp = part.param("amp", 5.0)
            val freq = part.param("f", 1000.0).coerceAtLeast(1e-3)
            val off = part.param("offset", 0.0)
            // Starts at 0 V and rises, like a bench function generator: 0 -> +A -> 0 -> -A -> 0.
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val frac = (t * freq) % 1.0
                val norm = if (frac < 0.0) frac + 1.0 else frac
                val tri = when {
                    norm < 0.25 -> 4.0 * norm
                    norm < 0.75 -> 2.0 - 4.0 * norm
                    else -> 4.0 * norm - 4.0
                }
                off + amp * tri
            }
        }
        "sawtooth_source" -> {
            val amp = part.param("amp", 5.0)
            val freq = part.param("f", 1000.0).coerceAtLeast(1e-3)
            val off = part.param("offset", 0.0)
            // Rising ramp from -A to +A, then an instant reset; the zero crossing is at the half period.
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val frac = (t * freq) % 1.0
                val norm = if (frac < 0.0) frac + 1.0 else frac
                off + amp * (2.0 * norm - 1.0)
            }
        }
        "pulse_source" -> {
            val vLow = part.param("vLow", 0.0)
            val vHigh = part.param("vHigh", 5.0)
            val freq = part.param("f", 1000.0).coerceAtLeast(1e-3)
            val duty = part.param("duty", 0.25).coerceIn(0.01, 0.99)
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val frac = (t * freq) % 1.0
                val norm = if (frac < 0.0) frac + 1.0 else frac
                if (norm < duty) vHigh else vLow
            }
        }
        "noise_source" -> {
            val amp = part.param("amp", 1.0)
            val seed = part.id.hashCode()
            VoltageSourceDevice(part.id, n0, n1) { t -> amp * hashNoise(t, seed) }
        }
        "am_source" -> {
            val amp = part.param("amp", 5.0)
            val fc = part.param("fc", 5000.0)
            val fm = part.param("fm", 500.0)
            val mod = part.param("mod", 0.5).coerceIn(0.0, 1.0)
            VoltageSourceDevice(part.id, n0, n1) { t ->
                amp * (1.0 + mod * sin(2.0 * PI * fm * t)) * sin(2.0 * PI * fc * t)
            }
        }
        "fm_source" -> {
            val amp = part.param("amp", 5.0)
            val fc = part.param("fc", 5000.0)
            val fm = part.param("fm", 500.0)
            val dev = part.param("dev", 1500.0)
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val beta = dev / fm.coerceAtLeast(1.0)
                amp * sin(2.0 * PI * fc * t + beta * sin(2.0 * PI * fm * t))
            }
        }
        "wobbulator" -> {
            val amp = part.param("amp", 5.0)
            val fStart = part.param("fStart", 100.0)
            val fStop = part.param("fStop", 5000.0)
            val sweepSec = part.param("sweep", 0.05).coerceAtLeast(1e-3)
            // Linear chirp within each sweep, with the phase carried across sweeps so the output has no
            // discontinuity at the restart: phase at the end of one sweep is added to the next.
            val k = (fStop - fStart) / sweepSec
            val phasePerSweep = 2.0 * PI * (fStart * sweepSec + 0.5 * k * sweepSec * sweepSec)
            VoltageSourceDevice(part.id, n0, n1) { t ->
                val sweeps = floor(t / sweepSec)
                val tm = t - sweeps * sweepSec
                val phase = 2.0 * PI * (fStart * tm + 0.5 * k * tm * tm) + sweeps * phasePerSweep
                amp * sin(phase)
            }
        }
        "solar_cell" -> {
            val light = part.param("light", 1.0).coerceIn(0.0, 1.0)
            val iShort = part.param("i", 0.05)
            SolarCellDevice(part.id, n0, n1, iShort * light, part.param("v", 0.6), iShort)
        }
        "antenna" -> {
            val amp = part.param("amp", 0.5)
            val freq = part.param("f", 10_000.0)
            VoltageSourceDevice(part.id, n0, 0) { t -> amp * sin(2.0 * PI * freq * t) }
        }
        else -> null
    }
}
