package com.wisdomtower.academy.ui.lab

/**
 * Swaps the DC source for a live signal in examples where the circuit laws allow it,
 * so students can see the circuit working on the scope.
 * Resistive and op-amp examples use a 1 kHz sine whose peak equals the old DC value.
 * Step-response examples use a 0-to-V square wave so the transient repeats.
 * Bias and supply examples (Zener, LED, BJT, MOSFET, 555, logic) stay on DC.
 */
object LabExperimentsAc {

    fun apply(e: LabExperiment): LabExperiment = when (e.id) {
        "voltage_divider" -> sine(e).copy(
            summary = "10 V peak, 1 kHz sine with two 1 kΩ resistors in series",
            goal = "See two equal resistors split an AC signal in half.",
            steps = listOf(
                "Tap Run and compare CH1 (Vmid) with CH2 (Vin).",
                "Both sines are in phase, and Vmid has half the peak of Vin."
            ),
            theory = "\$\$v_{out} = v_{in}\\frac{R_2}{R_1 + R_2} = \\frac{v_{in}}{2}, \\qquad V_{pk} = 5\\,\\text{V}, \\quad I_{pk} = 5\\,\\text{mA}\$\$",
            instrumentReadings = "CH2: 10 V pk. CH1: 5 V pk (10 Vpp, 3.54 V RMS), in phase.",
            expected = "Vmid = 5 V peak",
            answer = "Vmid rises to 10 × 2 / 3 = 6.67 V peak."
        )
        "parallel_currents" -> sine(e).copy(
            summary = "12 V peak sine across 1 kΩ parallel 2 kΩ",
            theory = "\$\$I_{1,pk} = 12\\,\\text{mA}, \\quad I_{2,pk} = 6\\,\\text{mA}, \\quad I_{pk} = 18\\,\\text{mA}, \\quad R_{eq} = 666.7\\,\\Omega\$\$",
            instrumentReadings = "Peak currents: AM1 18 mA, R1 12 mA, R2 6 mA, all in phase.",
            expected = "12 mA + 6 mA = 18 mA peak"
        )
        "thevenin" -> sine(e).copy(
            summary = "12 V peak sine, 4 kΩ series, 12 kΩ to ground, 6 kΩ load",
            theory = "\$\$V_{th} = 9\\,\\text{V pk}, \\quad R_{th} = 3\\,\\text{k}\\Omega, \\quad V_{load} = 9 \\times \\frac{6}{3 + 6} = 6\\,\\text{V pk}\$\$",
            instrumentReadings = "CH2 (Vin): 12 V pk. CH1 (Vload): 6 V pk. Open-circuit: 9 V pk.",
            expected = "Vth = 9 V pk, Rth = 3 kΩ, Vload = 6 V pk"
        )
        "rc_charging" -> square(e, 1.0, 2e-4).copy(
            summary = "0–5 V square wave, 1 kΩ, 100 µF",
            steps = listOf(
                "Tap Run and watch Vc charge and discharge on every cycle.",
                "Read CH1 0.1 s after a rising edge: it is 63.2% of 5 V (3.16 V)."
            ),
            instrumentReadings = "CH2: 0–5 V square wave. CH1: repeating exponential charge and discharge.",
            defaultTimeDivSec = 1e-1
        )
        "rl_rise" -> square(e, 100.0, 2e-5).copy(
            summary = "0–10 V square wave, 100 Ω, 100 mH",
            steps = listOf(
                "Tap Run and watch the current rise and fall on every cycle.",
                "1 ms after a rising edge the current is 63.2 mA; it settles near 100 mA."
            ),
            instrumentReadings = "AM1 swings between about 0 and 100 mA. CH1 (L1 voltage) spikes at each edge and decays."
        )
        "rlc_step" -> square(e, 50.0, 1e-5).copy(
            summary = "0–5 V square wave, 20 Ω, 10 mH, 10 µF",
            steps = listOf("Tap Run and view Vc ringing after each edge.", "Raise R1 to 100 Ω and see the ringing disappear.")
        )
        "opamp_inverting" -> sine(e).copy(
            summary = "Rin = 1 kΩ, Rf = 10 kΩ, Vin = 0.5 V peak sine",
            steps = listOf(
                "Tap Run and compare CH1 (Vout) with CH2 (Vin).",
                "Vout is 10 times larger and upside down (180° phase shift)."
            ),
            theory = "\$\$v_{out} = -\\frac{R_f}{R_{in}}\\,v_{in} = -10\\,v_{in}, \\qquad V_{out,pk} = 5\\,\\text{V}\$\$",
            instrumentReadings = "CH2: 0.5 V pk. CH1: 5 V pk, inverted.",
            expected = "Gain −10 (5 V peak, inverted)"
        )
        "opamp_noninverting" -> sine(e).copy(
            summary = "Rg = 1 kΩ, Rf = 10 kΩ, Vin = 0.5 V peak sine",
            steps = listOf("Tap Run and compare CH1 (Vout) with CH2 (Vin).", "Vout is 11 times larger and in phase."),
            theory = "\$\$v_{out} = \\left(1 + \\frac{R_f}{R_g}\\right)v_{in} = 11\\,v_{in}, \\qquad V_{out,pk} = 5.5\\,\\text{V}\$\$",
            instrumentReadings = "CH2: 0.5 V pk. CH1: 5.5 V pk, in phase.",
            expected = "Gain +11 (5.5 V peak)"
        )
        "series_parallel" -> sine(e).copy(
            summary = "12 V peak sine, 1 kΩ in series with 2 kΩ ∥ 2 kΩ",
            theory = "\$\$R_{eq} = 2\\,\\text{k}\\Omega, \\quad I_{pk} = 6\\,\\text{mA}, \\quad V_{a,pk} = 6\\,\\text{V}\$\$",
            instrumentReadings = "Va: 6 V pk. AM1: 6 mA pk.",
            expected = "Va = 6 V pk, I = 6 mA pk"
        )
        "wheatstone" -> sine(e).copy(
            summary = "10 V peak sine bridge: 1 kΩ / 2 kΩ and 1 kΩ / 1 kΩ",
            steps = listOf("Tap Run and view the bridge voltage on CH1.", "Change R4 to 2 kΩ and watch the trace go flat."),
            theory = "\$\$V_{ab,pk} = 10\\left(\\frac{2}{3} - \\frac{1}{2}\\right) = 1.67\\,\\text{V}, \\qquad \\text{balance: } \\frac{R_1}{R_2} = \\frac{R_3}{R_4}\$\$",
            instrumentReadings = "CH1: 1.67 V pk. After balancing: flat at 0 V.",
            expected = "1.67 V pk, zero when R4 = 2 kΩ",
            defaultProbes = listOf(
                ProbePreset(0, "VM1", 0, 1.0, refPartId = "VM1", refPin = 1),
                ProbePreset(1, "V1", 0, 5.0)
            )
        )
        "max_power" -> sine(e).copy(
            summary = "10 V peak sine, 1 kΩ source resistance, 1 kΩ load",
            theory = "\$\$P_{max} = \\frac{V_{pk}^2}{8R_s} = \\frac{100}{8000} = 12.5\\,\\text{mW (average)}\$\$",
            instrumentReadings = "VL: 5 V pk. AM1: 5 mA pk.",
            expected = "12.5 mW average at RL = 1 kΩ"
        )
        "difference_amp" -> sine(e).copy(
            summary = "Gain of 2 on a 3 V minus 1 V peak sine",
            steps = listOf("Tap Run and read Vout on CH1.", "Add 1 V to both amplitudes and see Vout stay the same."),
            theory = "\$\$v_{out} = \\frac{R_f}{R_1}(v_2 - v_1) = 2(3 - 1) = 4\\,\\text{V pk}\$\$",
            instrumentReadings = "CH1: 4 V pk sine. CH2 (V2): 3 V pk.",
            expected = "4 V peak",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V2", 0, 2.0))
        )
        else -> e
    }

    /** 1 kHz sine, peak equal to the old DC value, with the input shown on CH2. */
    private fun sine(e: LabExperiment): LabExperiment {
        val build = e.build
        val probes = if (e.defaultProbes.any { it.partId == "V1" }) {
            e.defaultProbes
        } else {
            e.defaultProbes + ProbePreset(e.defaultProbes.size, "V1", 0, 5.0)
        }
        return e.copy(defaultTimeDivSec = 2e-4, defaultProbes = probes, build = {
            val c = build()
            c.copy(
                parts = c.parts.map {
                    if (it.type == "dc_source") {
                        it.copy(type = "ac_source", params = mapOf("amp" to it.param("v", 5.0), "f" to 1000.0))
                    } else it
                },
                settings = c.settings.copy(timeStepSec = 5e-6)
            )
        })
    }

    /** 0-to-V square wave so a step response repeats on screen. */
    private fun square(e: LabExperiment, freq: Double, dt: Double): LabExperiment {
        val build = e.build
        return e.copy(build = {
            val c = build()
            c.copy(
                parts = c.parts.map {
                    if (it.type == "dc_source") {
                        it.copy(
                            type = "pulse_source",
                            params = mapOf("vLow" to 0.0, "vHigh" to it.param("v", 5.0), "f" to freq, "duty" to 0.5)
                        )
                    } else it
                },
                settings = c.settings.copy(timeStepSec = dt)
            )
        })
    }
}
