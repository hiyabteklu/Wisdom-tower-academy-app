package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

/** Small builder so each lab manual circuit reads as parts + wires. */
private class ManualBench(name: String, dt: Double?) {
    var c = if (dt == null) LabCircuit(name = name) else LabCircuit(name = name, settings = LabSettings(timeStepSec = dt))

    fun part(type: String, id: String, x: Int, y: Int, rot: Int = 0, label: String = "", vararg params: Pair<String, Double>) {
        c = LabEditorOps.addPart(c, type, x, y, rotation = rot, id = id, label = label, params = mapOf(*params)).first
    }

    fun r(id: String, x: Int, y: Int, ohms: Double, rot: Int = 0) = part("resistor", id, x, y, rot, "", "r" to ohms)
    fun cap(id: String, x: Int, y: Int, f: Double, rot: Int = 0) = part("capacitor", id, x, y, rot, "", "c" to f)

    fun wire(a: String, ap: Int, b: String, bp: Int) {
        c = LabEditorOps.addWire(c, PinRef(a, ap), PinRef(b, bp))
    }

    /** Op-amp U1 with +/-15 V rails (pins: 0 +, 1 -, 2 OUT, 3 V+, 4 V-). */
    fun railedOpAmp() {
        part("opamp_railed", "U1", 2, 0)
        part("rail", "VP", 2, -5, 0, "+15V", "v" to 15.0)
        part("rail", "VN", 5, 5, 0, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3)
        wire("VN", 0, "U1", 4)
    }
}

private fun example(
    id: String,
    title: String,
    summary: String,
    goal: String,
    theory: String,
    expected: String,
    question: String,
    answer: String,
    timeDiv: Double = 5e-4,
    dt: Double? = 5e-6,
    probes: List<ProbePreset> = listOf(ProbePreset(0, "P1", 0, 5.0), ProbePreset(1, "V1", 0, 2.0)),
    steps: List<String>? = null,
    wiring: ManualBench.() -> Unit
) = LabExperiment(
    id = id,
    title = title,
    summary = summary,
    goal = goal,
    steps = steps ?: listOf("Tap Run and open the on-board scope.", "Compare the reading with: $expected."),
    theory = theory,
    instrumentReadings = expected,
    expected = expected,
    question = question,
    answer = answer,
    defaultTimeDivSec = timeDiv,
    defaultProbes = probes
) {
    ManualBench(title.substringAfter(". "), dt).apply {
        part("ground", "GND1", -9, 7)
        wiring()
    }.c
}

private val outOnly = listOf(ProbePreset(0, "P1", 0, 5.0))

private fun ManualBench.sine(id: String, x: Int, y: Int, amp: Double, f: Double) {
    part("ac_source", id, x, y, 0, "", "amp" to amp, "f" to f)
    wire(id, 1, "GND1", 0)
}

private fun ManualBench.dc(id: String, x: Int, y: Int, v: Double) {
    part("dc_source", id, x, y, 0, "", "v" to v)
    wire(id, 1, "GND1", 0)
}

private fun ManualBench.probe(node: String, pin: Int, x: Int = 8, y: Int = -2) {
    part("probe", "P1", x, y, 0, "Vout")
    wire(node, pin, "P1", 0)
}

/**
 * Kick-start for oscillators: a 1 V DC source KICK, then a SPST switch SW1 (open at start).
 * KICK + -> SW1 pin 1, SW1 pin 2 -> [node]. Close SW1 for a moment, then open it.
 * The step it injects is the disturbance the loop needs to start growing.
 */
private fun ManualBench.kickStart(nodeId: String, nodePin: Int, x: Int, y: Int) {
    part("dc_source", "KICK", x, y, 0, "KICK", "v" to 1.0)
    wire("KICK", 1, "GND1", 0)
    part("spst_switch", "SW1", x + 4, y, 0, "SW1", "closed" to 0.0)
    wire("KICK", 0, "SW1", 0)
    wire("SW1", 1, nodeId, nodePin)
}

private fun ManualBench.activeFilter(lowPass: Boolean) {
    part("opamp", "U1", 2, 0)
    sine("V1", -9, 0, 1.0, 1591.5)
    if (lowPass) {
        r("R", -4, -1, 1000.0)
        cap("C", -2, 3, 100e-9, 90)
        wire("V1", 0, "R", 0); wire("R", 1, "U1", 0); wire("U1", 0, "C", 0); wire("C", 1, "GND1", 0)
    } else {
        cap("C", -4, -1, 100e-9)
        r("R", -2, 3, 1000.0, 90)
        wire("V1", 0, "C", 0); wire("C", 1, "U1", 0); wire("U1", 0, "R", 0); wire("R", 1, "GND1", 0)
    }
    r("Ri", -2, -5, 1000.0)
    r("Rf", 2, -5, 10_000.0)
    wire("Ri", 0, "GND1", 0); wire("Ri", 1, "U1", 1); wire("U1", 1, "Rf", 0); wire("Rf", 1, "U1", 2)
    probe("U1", 2)
}

private fun ManualBench.regulator(type: String, vin: Double, vararg params: Pair<String, Double>) {
    dc("V1", -9, 0, vin)
    part(type, "U1", -2, -2, 0, "", *params)
    cap("C1", -5, 2, 10e-9, 90)
    cap("C2", 2, 2, 10e-9, 90)
    r("Rs", 6, -1, 100.0, 90)
    part("ammeter", "AM1", 9, 1)
    part("potentiometer", "RL", 6, 4, 0, "", "r" to 1000.0, "pos" to 0.5)
    wire("V1", 0, "U1", 0); wire("U1", 0, "C1", 0); wire("C1", 1, "GND1", 0); wire("U1", 1, "GND1", 0)
    wire("U1", 2, "C2", 0); wire("C2", 1, "GND1", 0)
    wire("U1", 2, "Rs", 0); wire("Rs", 1, "AM1", 0); wire("AM1", 1, "RL", 0)
    wire("RL", 1, "GND1", 0); wire("RL", 2, "GND1", 0)
    probe("U1", 2)
}

internal val manualLabExperiments: List<LabExperiment> = listOf(
    example(
        "inverting_adder", "19. Inverting Adder", "R1 = R2 = Rf = 1 kΩ, IC 741",
        "Add two sine signals with inversion.",
        "\$\$V_o = -(V_1 + V_2)\$\$",
        "1.5 V peak (3 Vpp), inverted", "Why is the output inverted?", "Both inputs drive the inverting terminal."
    ) {
        part("opamp", "U1", 2, 0); sine("V1", -9, -2, 1.0, 1000.0); sine("V2", -6, 3, 0.5, 1000.0)
        r("R1", -4, -2, 1000.0); r("R2", -3, 2, 1000.0); r("Rf", 2, -5, 1000.0)
        wire("V1", 0, "R1", 0); wire("V2", 0, "R2", 0); wire("R1", 1, "U1", 1); wire("R2", 1, "U1", 1)
        wire("U1", 1, "Rf", 0); wire("Rf", 1, "U1", 2); wire("U1", 0, "GND1", 0); probe("U1", 2)
    },
    example(
        "noninverting_adder", "20. Non-Inverting Adder", "Four 1 kΩ resistors, IC 741",
        "Add two sine signals without inversion.",
        "\$\$V_+ = \\frac{V_1+V_2}{2}, \\quad V_o = \\left(1+\\frac{R_f}{R}\\right)V_+ = V_1+V_2\$\$",
        "1.5 V peak (3 Vpp), in phase", "What is the amplifier gain here?", "2, which cancels the averaging."
    ) {
        part("opamp", "U1", 2, 0); sine("V1", -9, -2, 1.0, 1000.0); sine("V2", -6, 3, 0.5, 1000.0)
        r("R1", -4, -2, 1000.0); r("R2", -3, 2, 1000.0); r("Rg", -2, -5, 1000.0); r("Rf", 2, -5, 1000.0)
        wire("V1", 0, "R1", 0); wire("V2", 0, "R2", 0); wire("R1", 1, "U1", 0); wire("R2", 1, "U1", 0)
        wire("Rg", 0, "GND1", 0); wire("Rg", 1, "U1", 1); wire("U1", 1, "Rf", 0); wire("Rf", 1, "U1", 2)
        probe("U1", 2)
    },
    example(
        "subtractor", "21. Op-Amp Subtractor", "V1 = 2 V, V2 = 5 V, all 1 kΩ",
        "Take the difference of two DC voltages.",
        "With V1 on the inverting side: \$\$V_o = V_2 - V_1\$\$",
        "3.00 V DC", "What if V1 and V2 are swapped?", "The output becomes -3 V."
    ) {
        part("opamp", "U1", 2, 0); dc("V1", -9, -2, 2.0); dc("V2", -6, 3, 5.0)
        r("R1", -4, -2, 1000.0); r("R2", -3, 2, 1000.0); r("R3", -1, 5, 1000.0, 90); r("Rf", 2, -5, 1000.0)
        wire("V1", 0, "R1", 0); wire("R1", 1, "U1", 1); wire("V2", 0, "R2", 0); wire("R2", 1, "U1", 0)
        wire("U1", 0, "R3", 0); wire("R3", 1, "GND1", 0); wire("U1", 1, "Rf", 0); wire("Rf", 1, "U1", 2)
        probe("U1", 2)
    },
    example(
        "differentiator", "22. Differentiator", "C = 0.1 µF, Rf = 1 kΩ, 500 Hz square",
        "See spikes at each edge of a square wave.",
        "\$\$V_o = -R_f C \\frac{dV_i}{dt}\$\$ A 1 kΩ series resistor models the generator resistance.",
        "Short spikes, about 2 V, alternating sign", "Why spikes?", "The input only changes at the edges.",
        dt = 2e-6
    ) {
        railedOpAmp()
        part("square_source", "V1", -9, 0, 0, "", "amp" to 1.0, "f" to 500.0); wire("V1", 1, "GND1", 0)
        r("Rs", -6, 1, 1000.0); cap("C", -2, 1, 100e-9); r("Rf", 2, -8, 1000.0)
        wire("V1", 0, "Rs", 0); wire("Rs", 1, "C", 0); wire("C", 1, "U1", 1); wire("U1", 1, "Rf", 0)
        wire("Rf", 1, "U1", 2); wire("U1", 0, "GND1", 0); probe("U1", 2)
    },
    example(
        "integrator", "23. Integrator", "Ri = 1 kΩ, C = 0.1 µF, 500 Hz square",
        "Turn a square wave into a triangle wave.",
        "\$\$V_o = -\\frac{1}{R_i C}\\int V_i\\,dt\$\$",
        "Triangle wave, about 10 Vpp", "Why a ramp?", "A constant input charges C with constant current."
    ) {
        part("opamp", "U1", 2, 0)
        part("square_source", "V1", -9, 0, 0, "", "amp" to 1.0, "f" to 500.0); wire("V1", 1, "GND1", 0)
        r("Ri", -4, 1, 1000.0); cap("C", 2, -5, 100e-9)
        wire("V1", 0, "Ri", 0); wire("Ri", 1, "U1", 1); wire("U1", 1, "C", 0); wire("C", 1, "U1", 2)
        wire("U1", 0, "GND1", 0); probe("U1", 2)
    },
    example(
        "active_lowpass", "24. Active Low-Pass Filter", "R = 1 kΩ, C = 0.1 µF, gain 11",
        "Find the upper cut-off frequency.",
        "\$\$f_H = \\frac{1}{2\\pi RC} = 1.59\\,\\text{kHz}, \\quad A = 1+\\frac{10}{1} = 11\$\$",
        "About 7.8 V peak at 1.59 kHz (11 V in the passband)", "Passband gain in dB?", "20 log 11 = 20.8 dB."
    ) { activeFilter(lowPass = true) },
    example(
        "active_highpass", "25. Active High-Pass Filter", "C = 0.1 µF, R = 1 kΩ, gain 11",
        "Find the lower cut-off frequency.",
        "\$\$f_L = \\frac{1}{2\\pi RC} = 1.59\\,\\text{kHz}, \\quad A = 11\$\$",
        "About 7.8 V peak at 1.59 kHz", "What happens to DC?", "The series capacitor blocks it."
    ) { activeFilter(lowPass = false) },
    example(
        "phase_shift", "26. Phase Shift Oscillator", "R = 10 kΩ, C = 0.1 µF, three sections",
        "Generate a sine wave of about 65 Hz.",
        "\$\$f_0 = \\frac{1}{2\\pi RC\\sqrt{6}} \\approx 65\\,\\text{Hz}, \\quad |A_v| \\ge 29\$\$",
        "Oscillation near 65 Hz", "Why is a gain of 29 needed?", "The RC network passes only 1/29 of the signal.",
        timeDiv = 5e-3, dt = 2e-5, probes = outOnly
    ) {
        part("opamp_railed", "U1", 21, 0)
        part("rail", "VP", 21, -4, 0, "+15V", "v" to 15.0)
        part("rail", "VN", 21, 4, 180, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        cap("C1", -14, 1, 100e-9); cap("C2", -4, 1, 100e-9); cap("C3", 6, 1, 100e-9)
        r("Ra", -9, 3, 10_000.0, 90); r("Rb", 1, 3, 10_000.0, 90); r("Rc", 11, 3, 10_000.0, 90)
        r("R1", 16, 1, 100_000.0); r("R2", 24, -7, 3_300_000.0)
        part("ground", "GND2", 1, 7); part("ground", "GND3", 11, 7); part("ground", "GND4", 16, -10, 180)
        part("noise_source", "VNS", 16, -5, 180, "start-up", "amp" to 0.001)
        part("junction", "JO", 28, 0); part("junction", "JL1", 28, 12)
        part("junction", "JL2", -19, 12); part("junction", "JL3", -19, 1)
        part("probe", "P1", 28, -3, 0, "Vout")
        wire("C1", 1, "Ra", 0); wire("Ra", 0, "C2", 0)
        wire("C2", 1, "Rb", 0); wire("Rb", 0, "C3", 0)
        wire("C3", 1, "Rc", 0); wire("Rc", 0, "R1", 0); wire("R1", 1, "U1", 1)
        wire("Ra", 1, "GND1", 0); wire("Rb", 1, "GND2", 0); wire("Rc", 1, "GND3", 0)
        wire("R1", 1, "R2", 0); wire("R2", 1, "JO", 0); wire("U1", 2, "JO", 0)
        wire("VNS", 0, "U1", 0); wire("VNS", 1, "GND4", 0); wire("P1", 0, "JO", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "C1", 0)
        probe("U1", 2)
    },
    example(
        "wien_bridge", "27. Wien Bridge Oscillator", "R = 10 kΩ, C = 0.1 µF",
        "Generate a sine wave of about 159 Hz.",
        "\$\$f_0 = \\frac{1}{2\\pi RC} = 159\\,\\text{Hz}, \\quad A_v = 1+\\frac{R_f}{R_1} \\ge 3\$\$",
        "Oscillation near 159 Hz", "Minimum gain?", "3.",
        timeDiv = 2e-3, dt = 2e-5, probes = outOnly
    ) {
        part("opamp_railed", "U1", -5, 0)
        part("rail", "VP", -5, -4, 0, "+15V", "v" to 15.0)
        part("rail", "VN", -5, 4, 180, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        r("Rs", -20, -1, 10_000.0); cap("Cs", -13, -1, 100e-9)
        r("Rp", -11, -5, 10_000.0, 90); cap("Cp", -8, -5, 100e-9, 90)
        r("R1", -9, 3, 10_000.0, 90); r("Rf", -1, 6, 22_000.0)
        part("junction", "JO", 1, 0); part("probe", "P1", 3, -3, 0, "Vout")
        wire("U1", 1, "Rf", 0); wire("Rf", 1, "JO", 0)
        part("noise_source", "VNS", -10, -10, 180, "start-up", "amp" to 0.001)
        part("ground", "GND2", -10, -15, 180)
        part("junction", "JL1", 1, 12); part("junction", "JL2", -25, 12)
        part("junction", "JL3", -25, -1)
        wire("U1", 2, "JO", 0); wire("P1", 0, "JO", 0)
        wire("U1", 1, "R1", 0); wire("R1", 1, "GND1", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "Rs", 0)
        wire("Rs", 1, "Cs", 0); wire("Cs", 1, "U1", 0)
        wire("Rp", 1, "Cs", 1); wire("Cp", 1, "U1", 0)
        wire("Rp", 0, "Cp", 0); wire("Rp", 0, "VNS", 0); wire("VNS", 1, "GND2", 0)
        probe("U1", 2)
    },
    example(
        "wien_bridge_3mhz", "27b. Wien Bridge Oscillator (3 MHz)", "R = 530 Ω, C = 100 pF, diode limiter, kick-start switch",
        "Generate a sine wave of about 3 MHz.",
        "\$\$f_0 = \\frac{1}{2\\pi RC} = \\frac{1}{2\\pi \\times 530 \\times 100\\times10^{-12}} = 3.00\\,\\text{MHz}, \\quad A_v = 1+\\frac{R_f}{R_1} \\ge 3\$\$",
        "Oscillation near 3 MHz, period 333 ns", "Why must the gain be at least 3?", "The Wien network passes only 1/3 of the signal at f0.",
        timeDiv = 5e-7, dt = 3e-9, probes = outOnly,
        steps = listOf(
            "Tap Run and open the on-board scope on the output.",
            "KICK-START: tap switch SW1 to close it. SW1 pin 1 is wired to the + pin of the 1 V source KICK, and SW1 pin 2 is wired to the op-amp + input (U1 pin 0), the Wien network node.",
            "Wait about 1 microsecond, then tap SW1 again to open it. The step you injected is the disturbance the loop needs.",
            "The sine grows from that disturbance and the diodes settle it near 1.2 V peak. If the scope is flat, repeat the kick.",
            "Compare the reading with: Oscillation near 3 MHz, period 333 ns."
        )
    ) {
        part("opamp_railed", "U1", -5, 0)
        part("rail", "VP", -5, -4, 0, "+15V", "v" to 15.0)
        part("rail", "VN", -5, 4, 180, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        r("Rs", -20, -1, 530.0); cap("Cs", -13, -1, 100e-12)
        r("Rp", -11, -5, 530.0, 90); cap("Cp", -8, -5, 100e-12, 90)
        r("R1", -9, 3, 10_000.0, 90)
        r("Ra", -1, 6, 15_000.0); r("Rb", 5, 6, 7_000.0)
        part("diode", "D1", 5, 9, 0); part("diode", "D2", 5, 12, 180)
        part("junction", "JO", 7, 0); part("probe", "P1", 9, -3, 0, "Vout")
        wire("U1", 1, "Ra", 0); wire("Ra", 1, "Rb", 0); wire("Rb", 1, "JO", 0)
        wire("D1", 0, "Rb", 0); wire("D1", 1, "Rb", 1)
        wire("D2", 0, "D1", 1); wire("D2", 1, "D1", 0)
        part("dc_source", "KICK", -19, -8, 0, "KICK", "v" to 1.0)
        part("ground", "GND3", -19, -4)
        part("spst_switch", "SW1", -16, -4, 90, "SW1", "closed" to 0.0)
        wire("KICK", 1, "GND3", 0); wire("KICK", 0, "SW1", 0); wire("SW1", 1, "Rp", 1)
        part("noise_source", "VNS", -10, -10, 180, "start-up", "amp" to 0.001)
        part("ground", "GND2", -10, -15, 180)
        part("junction", "JL1", 7, 16); part("junction", "JL2", -25, 16)
        part("junction", "JL3", -25, -1)
        wire("U1", 2, "JO", 0); wire("P1", 0, "JO", 0)
        wire("U1", 1, "R1", 0); wire("R1", 1, "GND1", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "Rs", 0)
        wire("Rs", 1, "Cs", 0); wire("Cs", 1, "U1", 0)
        wire("Rp", 1, "Cs", 1); wire("Cp", 1, "U1", 0)
        wire("Rp", 0, "Cp", 0); wire("Rp", 0, "VNS", 0); wire("VNS", 1, "GND2", 0)
        probe("U1", 2)
    },
    example(
        "phase_shift_300khz", "26b. Phase Shift Oscillator (300 kHz)", "R = 2.2 kΩ, C = 100 pF, diode limiter, ±5 V, kick-start switch",
        "Generate a sine wave of about 300 kHz.",
        "\$\$f_0 = \\frac{1}{2\\pi RC\\sqrt{6}} = \\frac{1}{2\\pi\\sqrt{6}\\times 2200 \\times 100\\times10^{-12}} \\approx 295\\,\\text{kHz}, \\quad R_F \\ge 29R\$\$",
        "Oscillation near 300 kHz, period about 3.4 µs, about 1.9 V peak", "Why is a gain of 29 needed?", "The three-section RC ladder passes only 1/29 of the signal at f0.",
        timeDiv = 2e-6, dt = 5e-9, probes = outOnly,
        steps = listOf(
            "Tap Run and open the on-board scope on the output.",
            "KICK-START: tap switch SW1 to close it. SW1 pin 1 is wired to the + pin of the 1 V source KICK, and SW1 pin 2 is wired to the first ladder node, where C1, C2 and R1 meet.",
            "Wait about 2 microseconds, then tap SW1 again to open it. The step you injected is the disturbance the loop needs.",
            "The sine grows from that disturbance over about 0.6 ms of simulated time, and the diodes settle it near 1.9 V peak. If the scope is flat, repeat the kick.",
            "Compare the reading with: Oscillation near 300 kHz, period about 3.4 µs."
        )
    ) {
        part("opamp_railed", "U1", 17, 0)
        part("rail", "VP", 17, -4, 0, "+5V", "v" to 5.0)
        part("rail", "VN", 17, 4, 180, "-5V", "v" to -5.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        cap("C1", -14, 1, 100e-12); cap("C2", -4, 1, 100e-12); cap("C3", 6, 1, 100e-12)
        r("R1", -9, 3, 2_200.0, 90); r("R2", 1, 3, 2_200.0, 90); r("R3", 12, 1, 2_200.0)
        r("RB", 18, -7, 18_000.0); r("RA", 24, -7, 54_000.0)
        part("diode", "D1", 18, -10, 0); part("diode", "D2", 18, -13, 180)
        r("R6", 30, 0, 10_000.0)
        part("ground", "GND2", 1, 7); part("ground", "GND3", -13, -4)
        part("ground", "GND4", 12, -4, 180); part("ground", "GND5", 32, 3)
        part("junction", "JO", 26, 0); part("junction", "JL1", 26, 12)
        part("junction", "JL2", -19, 12); part("junction", "JL3", -19, 1)
        part("probe", "P1", 28, -3, 0, "Vout")
        part("dc_source", "KICK", -13, -8, 0, "KICK", "v" to 1.0)
        part("spst_switch", "SW1", -9, -3, 90, "SW1", "closed" to 0.0)
        wire("C1", 1, "R1", 0); wire("R1", 0, "C2", 0)
        wire("C2", 1, "R2", 0); wire("R2", 0, "C3", 0)
        wire("C3", 1, "R3", 0); wire("R3", 1, "U1", 1)
        wire("R1", 1, "GND1", 0); wire("R2", 1, "GND2", 0)
        wire("U1", 0, "GND4", 0)
        wire("R3", 1, "RB", 0); wire("RB", 1, "RA", 0)
        wire("D1", 0, "RB", 0); wire("D1", 1, "RB", 1)
        wire("D2", 0, "D1", 1); wire("D2", 1, "D1", 0)
        wire("U1", 2, "JO", 0); wire("RA", 1, "JO", 0)
        wire("JO", 0, "R6", 0); wire("R6", 1, "GND5", 0); wire("P1", 0, "R6", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "C1", 0)
        wire("KICK", 1, "GND3", 0); wire("KICK", 0, "SW1", 0); wire("SW1", 1, "R1", 0)
    },
    example(
        "astable_555_manual", "28. 555 Astable (Lab Manual)", "RA = RB = 10 kΩ, C = 0.1 µF",
        "Measure on time, off time and duty cycle.",
        "\$\$T_{on}=0.69(R_A+R_B)C=1.38\\,\\text{ms}, \\quad T_{off}=0.69R_BC=0.69\\,\\text{ms}\$\$",
        "About 483 Hz, 67% duty", "Why is duty above 50%?", "C charges through RA + RB but discharges through RB.",
        probes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "C1", 0, 2.0))
    ) {
        dc("V1", -9, 0, 5.0); part("timer_555", "U1", 0, 0)
        r("RA", 6, -5, 10_000.0, 90); r("RB", 6, 0, 10_000.0, 90); cap("C1", 6, 5, 100e-9, 90)
        wire("U1", 0, "GND1", 0); wire("V1", 0, "U1", 7); wire("V1", 0, "U1", 3); wire("V1", 0, "RA", 0)
        wire("RA", 1, "U1", 6); wire("RA", 1, "RB", 0); wire("RB", 1, "U1", 5); wire("RB", 1, "U1", 1)
        wire("RB", 1, "C1", 0); wire("C1", 1, "GND1", 0); probe("U1", 2, -7, 1)
    },
    example(
        "schmitt_741", "29. Schmitt Trigger (741)", "100 kΩ and 220 Ω positive feedback",
        "Square a sine wave using hysteresis.",
        "\$\$V_{UTP,LTP} = \\pm\\frac{220}{100220}V_{sat} \\approx \\pm 31\\,\\text{mV}\$\$",
        "Inverted square wave at 1 kHz", "What is the hysteresis width?", "About 62 mV for a 14 V saturation.",
        dt = 2e-6
    ) {
        railedOpAmp(); sine("V1", -9, 0, 2.5, 1000.0)
        r("Rc", -4, 1, 220.0); r("R1", 6, 2, 100_000.0, 90); r("R2", 6, 7, 220.0, 90)
        wire("V1", 0, "Rc", 0); wire("Rc", 1, "U1", 1); wire("U1", 2, "R1", 0); wire("R1", 1, "U1", 0)
        wire("R1", 1, "R2", 0); wire("R2", 1, "GND1", 0); probe("U1", 2)
    },
    example(
        "schmitt_555", "30. Schmitt Trigger (555)", "Two 100 kΩ bias resistors, 0.1 µF",
        "See the 1/3 and 2/3 VCC trigger points.",
        "\$\$V_{UTP}=\\tfrac{2}{3}V_{CC}, \\quad V_{LTP}=\\tfrac{1}{3}V_{CC}\$\$",
        "Inverted square wave at 1 kHz", "Hysteresis at 5 V?", "1.67 V."
    ) {
        sine("V1", -9, 2, 2.5, 1000.0); dc("V2", -9, -5, 5.0); part("timer_555", "U1", 2, 0)
        cap("Ci", -6, 2, 100e-9); r("R1", -4, -2, 100_000.0, 90); r("R2", -4, 5, 100_000.0, 90)
        cap("Cc", 8, 4, 100e-9, 90)
        wire("V2", 0, "U1", 7); wire("V2", 0, "U1", 3); wire("V2", 0, "R1", 0); wire("U1", 0, "GND1", 0)
        wire("V1", 0, "Ci", 0); wire("Ci", 1, "R1", 1); wire("R1", 1, "R2", 0); wire("R2", 1, "GND1", 0)
        wire("R1", 1, "U1", 5); wire("R1", 1, "U1", 1); wire("U1", 4, "Cc", 0); wire("Cc", 1, "GND1", 0)
        probe("U1", 2, -7, -3)
    },
    example(
        "regulator_7805", "31. 7805 Voltage Regulator", "12 V in, 100 Ω + 1 kΩ pot load",
        "Hold 5 V while the load changes.",
        "\$\$V_o = 5\\,\\text{V}, \\quad I_L = \\frac{5}{100 + R_L}\$\$",
        "5.00 V, about 8 mA at mid wiper", "What does line regulation mean?", "Output change for a change in input.",
        dt = null, probes = outOnly
    ) { regulator("reg_7805", 12.0) },
    example(
        "regulator_7809", "32. 7809 Voltage Regulator", "15 V in, 100 Ω + 1 kΩ pot load",
        "Hold 9 V while the load changes.",
        "\$\$V_o = 9\\,\\text{V}, \\quad I_L = \\frac{9}{100 + R_L}\$\$",
        "9.00 V, about 15 mA at mid wiper", "What does load regulation mean?", "Output change for a change in load current.",
        dt = null, probes = outOnly
    ) { regulator("reg_78xx", 15.0, "v" to 9.0) }
)
