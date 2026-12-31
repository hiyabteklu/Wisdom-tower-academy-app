package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

data class ProbePreset(
    val channel: Int,
    val partId: String,
    val pin: Int = 0,
    val voltDiv: Double = 2.0,
    val refPartId: String? = "GND1",
    val refPin: Int = 0
)

data class LabExperiment(
    val id: String,
    val title: String,
    val summary: String,
    val goal: String,
    val steps: List<String>,
    val theory: String,
    val instrumentReadings: String,
    val expected: String,
    val question: String,
    val answer: String,
    val defaultTimeDivSec: Double = 5e-4,
    val defaultProbes: List<ProbePreset> = emptyList(),
    val build: () -> LabCircuit
)

/**
 * All 18+ worked examples required by `docs/VIRTUAL_LAB_MASTER.md` §6.
 * Every example loads ready-wired and tidy with CH1–CH4 scope probe presets,
 * theory with checked numbers, expected instrument readings, and a self-check Q&A.
 */
object LabExperiments {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    val all: List<LabExperiment> = listOf(
        LabExperiment(
            id = "voltage_divider",
            title = "1. Voltage Divider",
            summary = "10 V source with two 1 kΩ resistors in series",
            goal = "Measure how two equal resistors split a DC supply in half.",
            steps = listOf(
                "Tap Run and check the probe Vmid on the circuit.",
                "Scroll up to the on-board scope to confirm CH1 stays flat at 5.0 V.",
                "Switch the multimeter to A to verify series current is 5.0 mA."
            ),
            theory = "\$\$V_{\\text{out}} = V_{\\text{in}} \\frac{R_2}{R_1 + R_2} = 10 \\times \\frac{1000}{2000} = 5.0\\,\\text{V}, \\qquad I = \\frac{10}{2000} = 5.0\\,\\text{mA}\$\$",
            instrumentReadings = "CH1: 5.00 V DC (Avg 5.00 V, P-P 0 V). Current: 5.00 mA.",
            expected = "Vmid = 5.00 V, I = 5.00 mA",
            question = "What happens to Vmid if R2 is doubled to 2 kΩ?",
            answer = "Vmid rises to 10 × 2 / 3 = 6.67 V.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V1", 0, 5.0))
        ) {
            var c = LabCircuit(name = "Voltage Divider")
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 10.0)).first
            c = LabEditorOps.addPart(c, "resistor", 0, -3, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 0, 3, rotation = 90, id = "R2", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 5, 0, id = "P1", label = "Vmid").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "parallel_currents",
            title = "2. Parallel Currents",
            summary = "12 V across 1 kΩ parallel 2 kΩ",
            goal = "Verify Kirchhoff's Current Law: branch currents add to the total source current.",
            steps = listOf(
                "Tap Run and read the total ammeter AM1.",
                "Select R1 and R2 to inspect each branch current in the multimeter.",
                "Confirm I_R1 + I_R2 = I_total."
            ),
            theory = "\$\$I_1 = \\frac{12}{1000} = 12\\,\\text{mA}, \\quad I_2 = \\frac{12}{2000} = 6\\,\\text{mA}, \\quad I_{\\text{total}} = 18\\,\\text{mA}, \\quad R_{\\text{eq}} = 666.7\\,\\Omega\$\$",
            instrumentReadings = "AM1: 18.0 mA. Branch R1: 12.0 mA. Branch R2: 6.00 mA.",
            expected = "12 mA + 6 mA = 18 mA total",
            question = "Why is the equivalent resistance smaller than 1 kΩ?",
            answer = "Adding a second path lets more current flow at the same voltage, reducing overall opposition.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "R1", 0, 5.0))
        ) {
            var c = LabCircuit(name = "Parallel Currents")
            c = LabEditorOps.addPart(c, "dc_source", -7, 0, id = "V1", params = mapOf("v" to 12.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -2, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "resistor", 3, 0, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 7, 0, rotation = 90, id = "R2", params = mapOf("r" to 2000.0)).first
            c = LabEditorOps.addPart(c, "ground", -7, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "thevenin",
            title = "3. Thevenin Equivalent",
            summary = "12 V, 4 kΩ series, 12 kΩ to ground, 6 kΩ load",
            goal = "Measure a loaded network and match it to its Thevenin source (V_th = 9 V, R_th = 3 kΩ).",
            steps = listOf(
                "Tap Run and read the probe Vload across RL (6 kΩ).",
                "Delete the wire to RL temporarily to observe open-circuit V_th = 9.0 V.",
                "Verify loaded voltage matches 9 V × 6 kΩ / (3 kΩ + 6 kΩ) = 6.0 V."
            ),
            theory = "\$\$V_{\\text{th}} = 12 \\times \\frac{12}{4 + 12} = 9.0\\,\\text{V}, \\quad R_{\\text{th}} = 4\\,\\text{k}\\Omega \\parallel 12\\,\\text{k}\\Omega = 3.0\\,\\text{k}\\Omega, \\quad V_{\\text{load}} = 9 \\times \\frac{6}{3 + 6} = 6.0\\,\\text{V}\$\$",
            instrumentReadings = "Vload: 6.00 V. Load current: 1.00 mA. Open-circuit V_th: 9.00 V.",
            expected = "Vth = 9 V, Rth = 3 kΩ, Vload = 6.00 V",
            question = "What load resistance extracts maximum power from this network?",
            answer = "RL = R_th = 3 kΩ (maximum power transfer theorem).",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0))
        ) {
            var c = LabCircuit(name = "Thevenin Equivalent")
            c = LabEditorOps.addPart(c, "dc_source", -8, 0, id = "V1", params = mapOf("v" to 12.0)).first
            c = LabEditorOps.addPart(c, "resistor", -3, -4, id = "R1", params = mapOf("r" to 4000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 2, 0, rotation = 90, id = "R2", params = mapOf("r" to 12_000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 7, 0, rotation = 90, id = "RL", params = mapOf("r" to 6000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -4, id = "P1", label = "Vload").first
            c = LabEditorOps.addPart(c, "ground", -8, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("RL", 0))
            c = LabEditorOps.addWire(c, p("RL", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("RL", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "rc_charging",
            title = "4. RC Charging",
            summary = "5 V, 1 kΩ, 100 µF step response",
            goal = "Observe the exponential charging curve and confirm τ = R × C = 0.1 s.",
            steps = listOf(
                "Tap Run and scroll up to the on-board scope.",
                "Use cursors or read CH1 at t = 0.1 s to see Vc reach 63.2% of 5 V (3.16 V).",
                "Wait to 0.5 s (5τ) to see Vc settle near 4.97 V."
            ),
            theory = "\$\$\\tau = RC = 1000 \\times 100\\times 10^{-6} = 0.1\\,\\text{s}, \\quad v_C(t) = 5\\left(1 - e^{-t/0.1}\\right)\$\$ At \$t = 0.1\\,\\text{s}\$, \$v_C = 3.16\\,\\text{V}\$. Start current is \$5\\,\\text{mA}\$.",
            instrumentReadings = "CH1: ramps exponentially from 0 V toward 5.00 V; passes 3.16 V at 100 ms.",
            expected = "3.16 V at 0.1 s (τ = 0.1 s)",
            question = "What is the capacitor voltage after 2 time constants (0.2 s)?",
            answer = "5 × (1 − e^(−2)) ≈ 5 × 0.865 = 4.32 V.",
            defaultTimeDivSec = 5e-2,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "RC Charging", settings = LabSettings(timeStepSec = 2e-4))
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "resistor", -1, -4, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "capacitor", 4, 0, rotation = 90, id = "C1", params = mapOf("c" to 100e-6)).first
            c = LabEditorOps.addPart(c, "probe", 7, -3, id = "P1", label = "Vc").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "rl_rise",
            title = "5. RL Current Rise",
            summary = "10 V, 100 Ω, 100 mH step response",
            goal = "Measure inductive current rising gradually with time constant τ = L / R = 1 ms.",
            steps = listOf(
                "Tap Run and observe ammeter AM1 and voltage across R1 (CH1).",
                "Since V_R1 = I × 100 Ω, 6.32 V across R1 corresponds to 63.2 mA at t = 1 ms.",
                "At steady state (t ≥ 5 ms), I = 100 mA and V_R1 = 10.0 V."
            ),
            theory = "\$\$\\tau = \\frac{L}{R} = \\frac{0.1}{100} = 1\\,\\text{ms}, \\quad i(t) = 0.1\\left(1 - e^{-t/0.001}\\right)\$\$ At \$1\\,\\text{ms}\$, \$i = 63.2\\,\\text{mA}\$. Final current is \$100\\,\\text{mA}\$.",
            instrumentReadings = "AM1 climbs from 0 toward 100 mA. CH1 (L1 voltage) decays from 10 V to 0 V.",
            expected = "63.2 mA at 1 ms, final 100 mA",
            question = "What is the voltage across the inductor just at t = 0+?",
            answer = "The entire supply voltage (10 V), because inductor current starts at 0 A.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(
                ProbePreset(0, "L1", 0, 5.0, refPartId = "L1", refPin = 1),
                ProbePreset(1, "V1", 0, 5.0, refPartId = "V1", refPin = 1)
            )
        ) {
            var c = LabCircuit(name = "RL Rise", settings = LabSettings(timeStepSec = 2e-5))
            c = LabEditorOps.addPart(c, "dc_source", -7, 0, id = "V1", params = mapOf("v" to 10.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -3, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "inductor", 2, -4, id = "L1", params = mapOf("l" to 100e-3)).first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "R1", params = mapOf("r" to 100.0)).first
            c = LabEditorOps.addPart(c, "ground", -7, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("L1", 0))
            c = LabEditorOps.addWire(c, p("L1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "rc_lowpass",
            title = "6. RC Low-Pass Filter",
            summary = "1 kΩ series + 100 nF to ground",
            goal = "Confirm −3 dB cutoff frequency f_c = 1 / (2πRC) = 1.59 kHz.",
            steps = listOf(
                "Tap Run and scroll up to compare CH1 (Vout) against CH2 (Vin).",
                "At f = 1.59 kHz, Vout peak equals 0.707 × Vin peak (1.41 V for 2 V input).",
                "Lower frequency on the Function Generator to see gain approach 1.0."
            ),
            theory = "\$\$f_c = \\frac{1}{2\\pi \\times 1000 \\times 100\\times 10^{-9}} = 1591.5\\,\\text{Hz}\$\$ At \$f_c\$, \$|H| = \\frac{1}{\\sqrt{2}} = 0.707\$ and phase shift is \$-45^\\circ\$.",
            instrumentReadings = "CH2 (Vin): 2.00 V pk (4.00 Vpp, 1.41 V RMS). CH1 (Vout): 1.41 V pk at 1.59 kHz.",
            expected = "Cutoff 1.59 kHz (gain 0.707)",
            question = "If you double the capacitor to 200 nF, what is the new cutoff frequency?",
            answer = "It halves to about 796 Hz.",
            defaultTimeDivSec = 5e-4,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "RC Low-Pass", settings = LabSettings(timeStepSec = 5e-6))
            c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 2.0, "f" to 1591.5)).first
            c = LabEditorOps.addPart(c, "resistor", -1, -3, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "capacitor", 4, 0, rotation = 90, id = "C1", params = mapOf("c" to 100e-9)).first
            c = LabEditorOps.addPart(c, "probe", 7, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "rc_highpass",
            title = "7. RC High-Pass Filter",
            summary = "400 nF series + 100 Ω to ground",
            goal = "Measure the −3 dB cutoff at 3.98 kHz where high frequencies pass and DC is blocked.",
            steps = listOf(
                "Tap Run and compare CH1 (Vout) with CH2 (Vin).",
                "At 3.98 kHz, Vout peak drops to 0.707 × 5 V ≈ 3.54 V.",
                "Phase of Vout leads Vin by +45°."
            ),
            theory = "\$\$f_c = \\frac{1}{2\\pi \\times 100 \\times 400\\times 10^{-9}} = 3978.9\\,\\text{Hz} = 3.98\\,\\text{kHz}\$\$",
            instrumentReadings = "CH2 (Vin): 5.00 V pk. CH1 (Vout): 3.54 V pk at 3.98 kHz.",
            expected = "Cutoff 3.98 kHz (gain 0.707)",
            question = "What happens to a pure DC input through this filter?",
            answer = "It is completely blocked (0 V steady output across R1).",
            defaultTimeDivSec = 2e-4,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "RC High-Pass", settings = LabSettings(timeStepSec = 2e-6))
            c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 3978.9)).first
            c = LabEditorOps.addPart(c, "capacitor", -1, -3, id = "C1", params = mapOf("c" to 400e-9)).first
            c = LabEditorOps.addPart(c, "resistor", 4, 0, rotation = 90, id = "R1", params = mapOf("r" to 100.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "series_rlc",
            title = "8. Series RLC Resonance",
            summary = "10 Ω, 10 mH, 1 µF tuned circuit",
            goal = "Verify resonance at 1.59 kHz and Q-factor magnification of capacitor voltage.",
            steps = listOf(
                "Tap Run and watch CH1 (Vc) ring up well above CH2 (Vin = 1 V pk).",
                "At resonance, X_L = X_C = 100 Ω, so Q = 100 / 10 = 10."
            ),
            theory = "\$\$f_0 = \\frac{1}{2\\pi\\sqrt{LC}} = \\frac{1}{2\\pi\\sqrt{10\\times 10^{-3} \\times 10^{-6}}} = 1591.5\\,\\text{Hz}, \\qquad Q = \\frac{1}{R}\\sqrt{\\frac{L}{C}} = 10\$\$",
            instrumentReadings = "At 1.59 kHz with 1 V pk input: Vc approaches 10 V pk (Q × Vin) after settling.",
            expected = "f_0 = 1.59 kHz, Q = 10",
            question = "At resonance, what is the total impedance of an ideal series RLC?",
            answer = "Just the resistance R = 10 Ω, because inductive and capacitive reactances cancel.",
            defaultTimeDivSec = 5e-4,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0), ProbePreset(1, "V1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Series RLC", settings = LabSettings(timeStepSec = 5e-6))
            c = LabEditorOps.addPart(c, "ac_source", -8, 0, id = "V1", params = mapOf("amp" to 1.0, "f" to 1591.5)).first
            c = LabEditorOps.addPart(c, "resistor", -4, -4, id = "R1", params = mapOf("r" to 10.0)).first
            c = LabEditorOps.addPart(c, "inductor", 1, -4, id = "L1", params = mapOf("l" to 10e-3)).first
            c = LabEditorOps.addPart(c, "capacitor", 6, 0, rotation = 90, id = "C1", params = mapOf("c" to 1e-6)).first
            c = LabEditorOps.addPart(c, "probe", 8, -3, id = "P1", label = "Vc").first
            c = LabEditorOps.addPart(c, "ground", -8, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("L1", 0))
            c = LabEditorOps.addWire(c, p("L1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "half_wave",
            title = "9. Half-Wave Rectifier",
            summary = "5 V peak sine, silicon diode, 1 kΩ load",
            goal = "See how a single diode passes only positive half-cycles minus ~0.7 V.",
            steps = listOf(
                "Tap Run and view CH1 (Vout) overlaid on CH2 (Vin).",
                "Verify negative half-cycles are clipped flat at 0 V and peaks sit near 4.3 V."
            ),
            theory = "\$\$V_{\\text{out,pk}} \\approx V_{\\text{in,pk}} - V_d = 5.0 - 0.7 = 4.3\\,\\text{V}\$\$ Negative half-cycles reverse-bias \$D_1\$ so \$I \\approx 0\$.",
            instrumentReadings = "CH2 (Vin): ±5.0 V. CH1 (Vout): 0 V to ~4.3 V pulsating DC.",
            expected = "Peak output about 4.3 V",
            question = "Why is the output peak lower than 5.0 V?",
            answer = "The forward-biased silicon diode drops roughly 0.65–0.7 V.",
            defaultTimeDivSec = 5e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "V1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Half-Wave Rectifier", settings = LabSettings(timeStepSec = 2e-5))
            c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 50.0)).first
            c = LabEditorOps.addPart(c, "diode", -1, -3, id = "D1").first
            c = LabEditorOps.addPart(c, "resistor", 4, 0, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("D1", 0))
            c = LabEditorOps.addWire(c, p("D1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "bridge_rectifier",
            title = "10. Bridge Rectifier",
            summary = "10 V peak AC through 4-diode bridge",
            goal = "Convert both half-cycles of AC into full-wave pulsating DC.",
            steps = listOf(
                "Tap Run and inspect CH1 across load R1.",
                "Count two output humps for every one AC cycle (ripple frequency = 2 × f_in).",
                "Notice output peak ≈ 10 − 1.4 = 8.6 V."
            ),
            theory = "Two diodes conduct on each half-cycle so \$\$V_{\\text{out,pk}} \\approx V_{\\text{in,pk}} - 2 \\times 0.7\\,\\text{V} = 8.6\\,\\text{V}\$\$",
            instrumentReadings = "CH1: 0 V to ~8.6 V positive humps at 100 Hz (double the 50 Hz input).",
            expected = "Peak about 8.6 V",
            question = "Why must we NOT connect ground to both AC− and DC− simultaneously?",
            answer = "Doing so shorts out one diode of the bridge during the negative half-cycle.",
            defaultTimeDivSec = 5e-3,
            defaultProbes = listOf(
                ProbePreset(0, "P1", 0, 5.0, refPartId = "BR1", refPin = 3),
                ProbePreset(1, "V1", 0, 5.0, refPartId = "V1", refPin = 1)
            )
        ) {
            var c = LabCircuit(name = "Bridge Rectifier", settings = LabSettings(timeStepSec = 2e-5))
            c = LabEditorOps.addPart(c, "ac_source", -7, 0, id = "V1", params = mapOf("amp" to 10.0, "f" to 50.0)).first
            c = LabEditorOps.addPart(c, "diode_bridge", 0, 0, id = "BR1").first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "RL", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 6, -4, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", 0, 6, id = "GND1").first
            // diode_bridge: 0=AC1, 1=+, 2=AC2, 3=-
            c = LabEditorOps.addWire(c, p("V1", 0), p("BR1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("BR1", 2))
            c = LabEditorOps.addWire(c, p("BR1", 1), p("RL", 0))
            c = LabEditorOps.addWire(c, p("RL", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("RL", 1), p("BR1", 3))
            c = LabEditorOps.addWire(c, p("BR1", 3), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "zener_regulator",
            title = "11. Zener Regulator",
            summary = "12 V, 470 Ω, 5.1 V Zener, 1 kΩ load",
            goal = "Regulate a load at 5.1 V using reverse breakdown of a Zener diode.",
            steps = listOf(
                "Tap Run and confirm Vout holds near 5.1 V.",
                "Read AM1 to verify total current ≈ 14.7 mA.",
                "Select RL to check load current ≈ 5.1 mA (leaving ~9.6 mA in the Zener)."
            ),
            theory = "\$\$I_{\\text{total}} = \\frac{12 - 5.1}{470} = 14.68\\,\\text{mA}, \\quad I_{\\text{load}} = \\frac{5.1}{1000} = 5.1\\,\\text{mA}, \\quad I_Z = 9.58\\,\\text{mA}\$\$",
            instrumentReadings = "AM1: ~14.7 mA. Vout probe: ~5.1 V. Load current: ~5.1 mA.",
            expected = "14.7 mA total, 5.1 mA load",
            question = "Why is the Zener's cathode connected to +5.1 V instead of ground?",
            answer = "A Zener regulates in reverse breakdown; forward-biasing it would clamp at ~0.7 V.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Zener Regulator")
            c = LabEditorOps.addPart(c, "dc_source", -8, 0, id = "V1", params = mapOf("v" to 12.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -5, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "resistor", -1, -4, id = "Rs", params = mapOf("r" to 470.0)).first
            // Zener rotated 270 deg puts pin 1 (cathode) at top (0,-2) and pin 0 (anode) at bottom (0,2)
            c = LabEditorOps.addPart(c, "zener", 3, 0, rotation = 270, id = "Z1", params = mapOf("vz" to 5.1)).first
            c = LabEditorOps.addPart(c, "resistor", 7, 0, rotation = 90, id = "RL", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -4, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -8, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("Rs", 0))
            c = LabEditorOps.addWire(c, p("Rs", 1), p("Z1", 1))
            c = LabEditorOps.addWire(c, p("Rs", 1), p("RL", 0))
            c = LabEditorOps.addWire(c, p("RL", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("Z1", 0), p("V1", 1))
            c = LabEditorOps.addWire(c, p("RL", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "led_resistor",
            title = "12. LED Current Limiting",
            summary = "5 V source, 330 Ω resistor, ~2 V LED",
            goal = "Calculate and measure safe forward LED current with a series resistor.",
            steps = listOf(
                "Tap Run and observe the LED glow brightly without an overload warning.",
                "Read AM1 to confirm current is around 9 mA.",
                "Try lowering R1 to 47 Ω to trigger the LED overload warning!"
            ),
            theory = "\$\$I_{\\text{LED}} = \\frac{V_s - V_f}{R} = \\frac{5.0 - 2.0}{330} \\approx 9.1\\,\\text{mA}\$\$",
            instrumentReadings = "AM1: ~9.1 mA. LED glows cleanly on the board.",
            expected = "About 9.1 mA",
            question = "What resistor value limits a 2 V LED to 10 mA on a 9 V battery?",
            answer = "(9 − 2) / 0.01 = 700 Ω (nearest standard: 680 Ω or 750 Ω).",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(
                ProbePreset(0, "D1", 0, 2.0, refPartId = "D1", refPin = 1),
                ProbePreset(1, "R1", 0, 2.0, refPartId = "R1", refPin = 1)
            )
        ) {
            var c = LabCircuit(name = "LED Resistor")
            c = LabEditorOps.addPart(c, "dc_source", -7, 0, id = "V1", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -3, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "resistor", 2, -4, id = "R1", params = mapOf("r" to 330.0)).first
            c = LabEditorOps.addPart(c, "led", 6, 0, rotation = 90, id = "D1").first
            c = LabEditorOps.addPart(c, "ground", -7, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("D1", 0))
            c = LabEditorOps.addWire(c, p("D1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "transistor_switch",
            title = "13. NPN Transistor Switch",
            summary = "5 V supply, 10 kΩ base, 1 kΩ collector",
            goal = "Drive an NPN BJT into saturation so its collector output pulls near 0 V.",
            steps = listOf(
                "Tap Run and confirm Vout (collector) is near 0.1 V (ON / saturated).",
                "Tap switch SW1 to open the base drive and watch Vout jump to 5.0 V (OFF)."
            ),
            theory = "With SW1 closed: \$\$I_B \\approx \\frac{5 - 0.7}{10\\,\\text{k}\\Omega} = 0.43\\,\\text{mA}\$\$ With \$\\beta = 100\$, \$\\beta I_B = 43\\,\\text{mA} > I_{C,\\text{sat}} = 5\\,\\text{mA}\$, so \$Q_1\$ saturates (\$V_{CE} \\approx 0.05\\text{–}0.2\\,\\text{V}\$).",
            instrumentReadings = "Closed: Vout ≈ 0.05–0.2 V. Open: Vout = 5.00 V.",
            expected = "Saturated, output near 0 V",
            question = "Why is a 10 kΩ base resistor needed instead of connecting the base directly to +5 V?",
            answer = "Without it, the forward-biased base-emitter junction would draw destructive current.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Transistor Switch")
            c = LabEditorOps.addPart(c, "dc_source", -9, 0, id = "V1", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "spst_switch", -5, 0, id = "SW1", params = mapOf("closed" to 1.0)).first
            c = LabEditorOps.addPart(c, "resistor", -1, 0, id = "Rb", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "npn", 4, 0, id = "Q1", params = mapOf("beta" to 100.0)).first
            c = LabEditorOps.addPart(c, "resistor", 6, -4, rotation = 90, id = "Rc", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 9, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -9, 6, id = "GND1").first
            // NPN: 0=C (2,-2), 1=B (-2,0), 2=E (2,2)
            c = LabEditorOps.addWire(c, p("V1", 0), p("SW1", 0))
            c = LabEditorOps.addWire(c, p("SW1", 1), p("Rb", 0))
            c = LabEditorOps.addWire(c, p("Rb", 1), p("Q1", 1))
            c = LabEditorOps.addWire(c, p("V1", 0), p("Rc", 0))
            c = LabEditorOps.addWire(c, p("Rc", 1), p("Q1", 0))
            c = LabEditorOps.addWire(c, p("Q1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("Q1", 2), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "opamp_inverting",
            title = "14. Inverting Op-Amp",
            summary = "Rin = 1 kΩ, Rf = 10 kΩ, Vin = 0.5 V",
            goal = "Measure exact closed-loop inverting gain A_v = −Rf / Rin = −10.",
            steps = listOf(
                "Tap Run and read probe Vout.",
                "Verify Vout = −10 × 0.5 V = −5.00 V.",
                "Notice the inverting input (−) sits at virtual ground (0 V)."
            ),
            theory = "\$\$V_{\\text{out}} = -\\frac{R_f}{R_{\\text{in}}}\\,V_{\\text{in}} = -\\frac{10\\,\\text{k}\\Omega}{1\\,\\text{k}\\Omega} \\times 0.5\\,\\text{V} = -5.00\\,\\text{V}\$\$",
            instrumentReadings = "Vout: −5.00 V. Inverting node: 0.00 V (virtual ground).",
            expected = "Gain −10 (−5.00 V output)",
            question = "Why does the inverting input stay near 0 V?",
            answer = "Negative feedback forces the difference between (+) and (−) toward zero; (+) is grounded.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Inverting Op-Amp")
            c = LabEditorOps.addPart(c, "dc_source", -9, 1, id = "V1", params = mapOf("v" to 0.5)).first
            c = LabEditorOps.addPart(c, "resistor", -4, 1, id = "Rin", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "opamp", 2, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", 2, -5, id = "Rf", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, 0, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -9, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("Rin", 0))
            c = LabEditorOps.addWire(c, p("Rin", 1), p("U1", 1))
            c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
            c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))
            c = LabEditorOps.addWire(c, p("U1", 2), p("P1", 0))
            c = LabEditorOps.addWire(c, p("U1", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment(
            id = "opamp_noninverting",
            title = "15. Non-Inverting Op-Amp",
            summary = "Rg = 1 kΩ, Rf = 10 kΩ, Vin = 0.5 V",
            goal = "Measure closed-loop non-inverting gain A_v = 1 + Rf / Rg = +11.",
            steps = listOf(
                "Tap Run and read probe Vout.",
                "Verify Vout = +11 × 0.5 V = +5.50 V."
            ),
            theory = "\$\$V_{\\text{out}} = \\left(1 + \\frac{R_f}{R_g}\\right)V_{\\text{in}} = \\left(1 + \\frac{10\\,\\text{k}\\Omega}{1\\,\\text{k}\\Omega}\\right) \\times 0.5\\,\\text{V} = +5.50\\,\\text{V}\$\$",
            instrumentReadings = "Vout: +5.50 V. Both inputs sit at +0.50 V.",
            expected = "Gain +11 (+5.50 V output)",
            question = "What happens if Rf is replaced by a wire (0 Ω)?",
            answer = "Gain becomes 1 + 0 = 1: an ideal voltage follower (buffer).",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            var c = LabCircuit(name = "Non-Inverting Op-Amp")
            c = LabEditorOps.addPart(c, "dc_source", -8, -1, id = "V1", params = mapOf("v" to 0.5)).first
            c = LabEditorOps.addPart(c, "opamp", 2, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", -3, 3, id = "Rg", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 2, 5, id = "Rf", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, 0, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -8, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("U1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("Rg", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("Rg", 1), p("U1", 1))
            c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
            c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))
            c = LabEditorOps.addWire(c, p("U1", 2), p("P1", 0))
            c
        },
        LabExperiment(
            id = "timer_555_astable",
            title = "16. 555 Timer Astable",
            summary = "Ra = 1 kΩ, Rb = 10 kΩ, C = 10 µF",
            goal = "Generate a continuous square wave near 6.9 Hz without an external clock.",
            steps = listOf(
                "Tap Run and scroll up to the on-board scope.",
                "CH1 shows the square wave OUT; CH2 shows capacitor C1 charging between 3 V and 6 V (⅓ to ⅔ of 9 V).",
                "Read Frequency on CH1 (~6.9 Hz)."
            ),
            theory = "\$\$f = \\frac{1.44}{(R_a + 2R_b)C} = \\frac{1.44}{(1000 + 2\\times 10000)\\times 10\\times 10^{-6}} \\approx 6.86\\,\\text{Hz}\$\$ Duty cycle is \$\\frac{11}{21} \\approx 52.4\\%\$.",
            instrumentReadings = "CH1: 0–9 V square wave at ~6.9 Hz. CH2: exponential triangle 3 V ↔ 6 V.",
            expected = "About 6.9 Hz",
            question = "Why can't a classic 555 astable reach an exact 50% duty cycle without a diode?",
            answer = "C charges through Ra + Rb, but discharges through Rb only, so t_H > t_L.",
            defaultTimeDivSec = 1e-1,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0), ProbePreset(1, "C1", 0, 5.0))
        ) {
            var c = LabCircuit(name = "555 Astable", settings = LabSettings(timeStepSec = 2e-4))
            c = LabEditorOps.addPart(c, "dc_source", -9, 0, id = "VCC", params = mapOf("v" to 9.0)).first
            c = LabEditorOps.addPart(c, "timer_555", 0, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", 6, -5, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "R2", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "capacitor", 6, 5, rotation = 90, id = "C1", params = mapOf("c" to 10e-6)).first
            c = LabEditorOps.addPart(c, "probe", -6, 1, id = "P1", label = "OUT").first
            c = LabEditorOps.addPart(c, "ground", -9, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("U1", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("VCC", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("VCC", 0), p("U1", 7))
            c = LabEditorOps.addWire(c, p("VCC", 0), p("U1", 3))
            c = LabEditorOps.addWire(c, p("VCC", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("U1", 6))
            c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("U1", 5))
            c = LabEditorOps.addWire(c, p("R2", 1), p("U1", 1))
            c = LabEditorOps.addWire(c, p("R2", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("U1", 2), p("P1", 0))
            c
        },
        LabExperiment(
            id = "full_adder",
            title = "17. Full Adder (Truth Table)",
            summary = "Add three binary bits (A, B, Cin) → Sum & Cout",
            goal = "Verify all 8 input combinations of a 1-bit binary Full Adder.",
            steps = listOf(
                "Tap Run and toggle inputs A, B, and Cin directly on the board.",
                "Verify Sum = 1 for odd number of HIGH inputs; Cout = 1 when ≥ 2 inputs are HIGH."
            ),
            theory = "\$\$\\text{Sum} = A \\oplus B \\oplus C_{\\text{in}}, \\qquad C_{\\text{out}} = (A \\cdot B) + C_{\\text{in}}(A \\oplus B)\$\$",
            instrumentReadings = "Logic probes SUM and COUT display crisp 0 / 1 states live.",
            expected = "Complete 8-row truth table",
            question = "With A=1, B=1, Cin=1, what are Sum and Cout?",
            answer = "Sum = 1 and Cout = 1 (binary 11 = decimal 3).",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(
                ProbePreset(0, "SUM", 0, 2.0, refPartId = "GND1", refPin = 0),
                ProbePreset(1, "COUT", 0, 2.0, refPartId = "GND1", refPin = 0)
            )
        ) {
            var c = LabCircuit(name = "Full Adder")
            c = LabEditorOps.addPart(c, "logic_in", -7, -2, id = "A", label = "A", params = mapOf("state" to 1.0)).first
            c = LabEditorOps.addPart(c, "logic_in", -7, 0, id = "B", label = "B", params = mapOf("state" to 1.0)).first
            c = LabEditorOps.addPart(c, "logic_in", -7, 2, id = "CIN", label = "Cin", params = mapOf("state" to 0.0)).first
            c = LabEditorOps.addPart(c, "full_adder", 0, 0, id = "FA1").first
            c = LabEditorOps.addPart(c, "logic_out", 7, -1, id = "SUM", label = "Sum").first
            c = LabEditorOps.addPart(c, "logic_out", 7, 1, id = "COUT", label = "Cout").first
            c = LabEditorOps.addPart(c, "ground", 0, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("A", 0), p("FA1", 0))
            c = LabEditorOps.addWire(c, p("B", 0), p("FA1", 1))
            c = LabEditorOps.addWire(c, p("CIN", 0), p("FA1", 2))
            c = LabEditorOps.addWire(c, p("FA1", 3), p("SUM", 0))
            c = LabEditorOps.addWire(c, p("FA1", 4), p("COUT", 0))
            c
        },
        LabExperiment(
            id = "counter_7seg",
            title = "18. Counter & 7-Segment",
            summary = "Pulse clock → 4-bit counter → BCD decoder → display",
            goal = "Drive a 7-segment display counting cleanly from 0 through 9 on rising clock edges.",
            steps = listOf(
                "Tap Run and watch the 7-segment display step through digits 0, 1, 2, ... 9.",
                "Toggle RST (logic input) HIGH to reset back to 0 immediately."
            ),
            theory = "Each rising edge of CLK increments the 4-bit binary counter (Q3..Q0). The BCD-to-7-seg decoder drives segments a–g for digits 0–9.",
            instrumentReadings = "CH1 shows the clock pulse train; the 7-segment display lights matching digits.",
            expected = "Counts 0 to 9 cleanly",
            question = "How many flip-flops are inside a 4-bit binary counter?",
            answer = "Four flip-flops (2⁴ = 16 states, 0000 to 1111).",
            defaultTimeDivSec = 2e-2,
            defaultProbes = listOf(
                ProbePreset(0, "CLK", 0, 2.0, refPartId = "GND1", refPin = 0),
                ProbePreset(1, "U1", 2, 2.0, refPartId = "GND1", refPin = 0)
            )
        ) {
            var c = LabCircuit(name = "Counter & 7-Segment", settings = LabSettings(timeStepSec = 2e-4))
            c = LabEditorOps.addPart(c, "pulse_source", -11, -1, id = "CLK", params = mapOf("vLow" to 0.0, "vHigh" to 5.0, "f" to 20.0, "duty" to 0.5)).first
            c = LabEditorOps.addPart(c, "logic_in", -11, 3, id = "RST", label = "RST", params = mapOf("state" to 0.0)).first
            c = LabEditorOps.addPart(c, "counter_4", -5, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "bcd_7seg", 3, 0, id = "U2").first
            c = LabEditorOps.addPart(c, "seven_seg", 11, 0, id = "DS1").first
            c = LabEditorOps.addPart(c, "ground", -11, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("CLK", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("CLK", 0), p("U1", 0))
            c = LabEditorOps.addWire(c, p("RST", 0), p("U1", 1))
            // counter_4: Q0..Q3 are pins 2..5 -> bcd_7seg D0..D3 pins 0..3
            for (i in 0..3) c = LabEditorOps.addWire(c, p("U1", 2 + i), p("U2", i))
            // bcd_7seg: a..g are pins 4..10 -> seven_seg pins 0..6
            for (i in 0..6) c = LabEditorOps.addWire(c, p("U2", 4 + i), p("DS1", i))
            c
        }
    ).plus(LabExperimentsExtra.all).plus(LabExperimentsOscillator.all).map(LabExperimentsAc::apply)

    fun byId(id: String): LabExperiment? = all.firstOrNull { it.id == id }
}
