package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

object LabExperimentsOscillator {
    private const val BASE = "opamp_railed U1 2 0 0;rail VP 2 -5 0 v=12;rail VN 5 5 0 v=-12;" +
        "ground G -9 7 0;probe P1 10 -2 0;noise_source N -6 9 0 amp=0.001;"
    private const val POWER = "VP.0-U1.3 VN.0-U1.4 N.1-G.0 "
    private const val LC = POWER + "U1.2-RL.0 A.0-R1.0 R1.1-U1.1 U1.1-RF.0 RF.1-U1.2 U1.0-N.0 RL.1-P1.0 " +
        "A.1-G.0 RL.1-B.0 B.1-G.0 "

    /** parts: "type id x y rotation key=value;..."  wires: "part.pin-part.pin ..." */
    private fun build(name: String, dt: Double, parts: String, wires: String): LabCircuit {
        var c = LabCircuit(name = name, settings = LabSettings(timeStepSec = dt))
        parts.split(";").forEach { spec ->
            val t = spec.trim().split(" ")
            val params = t.drop(5).associate { it.substringBefore('=') to it.substringAfter('=').toDouble() }
            c = LabEditorOps.addPart(c, t[0], t[2].toInt(), t[3].toInt(), rotation = t[4].toInt(), id = t[1], params = params).first
        }
        fun pin(s: String) = PinRef(s.substringBefore('.'), s.substringAfter('.').toInt())
        wires.trim().split(" ").forEach {
            c = LabEditorOps.addWire(c, pin(it.substringBefore('-')), pin(it.substringAfter('-')))
        }
        return c
    }

    private fun osc(
        id: String, title: String, summary: String, theory: String, reading: String,
        question: String, answer: String, timeDiv: Double, circuit: () -> LabCircuit
    ) = LabExperiment(
        id = id,
        title = title,
        summary = summary,
        goal = "Observe: $reading.",
        steps = listOf("Tap Run and open the scope.", "Wait for the output to build up, then compare with: $reading."),
        theory = theory,
        instrumentReadings = reading,
        expected = reading,
        question = question,
        answer = answer,
        defaultTimeDivSec = timeDiv,
        defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0)),
        builder = circuit
    )

    private val fromManual = setOf("phase_shift", "phase_shift_300khz", "wien_bridge", "wien_bridge_3mhz")

    val all: List<LabExperiment> = manualLabExperiments.filter { it.id in fromManual } + listOf(
        osc(
            "relaxation_opamp", "33. Op-Amp Relaxation Oscillator", "R = 10 kΩ, C = 0.1 µF",
            "\$\$T = 2R_3C\\ln\\left(1+\\frac{2R_2}{R_1}\\right) \\approx 2.2\\,\\text{ms}\$\$",
            "Square wave of about 455 Hz", "What sets the switching points?", "The R1-R2 divider.", 1e-3
        ) {
            build(
                "Op-Amp Relaxation Oscillator", 5e-6,
                BASE + "resistor R3 2 -8 0 r=10000;capacitor C1 -5 3 90 c=1e-7;resistor R1 7 2 90 r=10000;resistor R2 7 7 90 r=10000",
                POWER + "U1.2-R3.1 R3.0-U1.1 U1.1-C1.0 C1.1-G.0 U1.2-R1.0 R1.1-U1.0 R1.1-R2.0 R2.1-N.0 U1.2-P1.0"
            )
        },
        osc(
            "colpitts_150khz", "34. Colpitts Oscillator", "L = 1 mH, C1 = 10 nF, C2 = 1.27 nF",
            "\$\$f_o = \\frac{1}{2\\pi\\sqrt{LC_T}} \\approx 150\\,\\text{kHz}\$\$",
            "Sine wave of about 150 kHz", "Which capacitance sets the frequency?", "C1 and C2 in series.", 5e-6
        ) {
            build(
                "Colpitts Oscillator", 2e-8,
                BASE + "resistor R1 -3 -8 0 r=1000;resistor RF 2 -8 0 r=12000;resistor RL 7 0 0 r=10000;" +
                    "capacitor A -5 4 90 c=1e-8;capacitor B 7 4 90 c=1.27e-9;inductor L 1 7 0 l=0.001",
                LC + "A.0-L.0 L.1-B.0"
            )
        },
        osc(
            "hartley_356khz", "35. Hartley Oscillator", "L1 = L2 = 100 µH, C = 1 nF",
            "\$\$f_o = \\frac{1}{2\\pi\\sqrt{C(L_1+L_2)}} \\approx 356\\,\\text{kHz}\$\$",
            "Sine wave of about 356 kHz", "Which inductance sets the frequency?", "L1 + L2.", 2e-6
        ) {
            build(
                "Hartley Oscillator", 1e-8,
                BASE + "resistor R1 -3 -8 0 r=10000;resistor RF 2 -8 0 r=22000;resistor RL 7 0 0 r=1000;" +
                    "inductor A -5 4 90 l=0.0001;inductor B 7 4 90 l=0.0001;capacitor C 1 7 0 c=1e-9",
                LC + "A.0-C.0 C.1-B.0"
            )
        }
    )
}
