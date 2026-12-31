package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

object LabExperimentsOscillator {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    val all = listOf(
        LabExperiment(
            id = "phase_shift_300khz",
            title = "31. 300 kHz Phase-Shift Oscillator",
            summary = "Three 2.2 kΩ / 100 pF sections with an op-amp limiter",
            goal = "Start and observe a roughly 300 kHz RC phase-shift oscillator.",
            steps = listOf(
                "Tap Run with SW1 open. The scope is flat because the simulator has no noise.",
                "Tap SW1 once to close it, wait about 2 µs of simulated time, then tap once to open it.",
                "Leave SW1 open and watch CH1 grow into a sine wave; CH2 shows the first ladder node."
            ),
            theory = "\$\$f_o = \\frac{1}{2\\pi\\sqrt{6}RC} \\approx 295\\,\\text{kHz}, \\qquad A_v = \\frac{R_A + R_B}{R_3} \\approx 32.7\$\$",
            instrumentReadings = "CH1 (output): about 300 kHz, limited near 1.9 V peak. CH2: the first RC ladder node.",
            expected = "A growing output sine near 300 kHz after the kick; SW1 ends open.",
            question = "Why must SW1 be opened again after the initial kick?",
            answer = "Leaving the 1 V source connected adds DC to the oscillator and prevents a clean sine wave.",
            defaultTimeDivSec = 2e-6,
            defaultProbes = listOf(
                ProbePreset(0, "P1", 0, 1.0),
                ProbePreset(1, "C1", 1, 2.0)
            )
        ) {
            var c = LabCircuit(
                name = "300 kHz RC Phase-Shift Oscillator",
                settings = LabSettings(timeStepSec = 1e-8)
            )
            c = LabEditorOps.addPart(c, "opamp_railed", 4, 0, id = "OP1").first
            c = LabEditorOps.addPart(c, "capacitor", 8, 7, rotation = 90, id = "C1", params = mapOf("c" to 100e-12)).first
            c = LabEditorOps.addPart(c, "capacitor", 2, 7, rotation = 90, id = "C2", params = mapOf("c" to 100e-12)).first
            c = LabEditorOps.addPart(c, "capacitor", -4, 7, rotation = 90, id = "C3", params = mapOf("c" to 100e-12)).first
            c = LabEditorOps.addPart(c, "resistor", 4, 12, rotation = 90, id = "R1", params = mapOf("r" to 2200.0)).first
            c = LabEditorOps.addPart(c, "resistor", -2, 12, rotation = 90, id = "R2", params = mapOf("r" to 2200.0)).first
            c = LabEditorOps.addPart(c, "resistor", -6, 4, id = "R3", params = mapOf("r" to 2200.0)).first
            c = LabEditorOps.addPart(c, "resistor", 8, -7, id = "RB", params = mapOf("r" to 18_000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 14, -7, id = "RA", params = mapOf("r" to 54_000.0)).first
            c = LabEditorOps.addPart(c, "diode", 8, -11, id = "D1").first
            c = LabEditorOps.addPart(c, "diode", 8, -14, rotation = 180, id = "D2").first
            c = LabEditorOps.addPart(c, "resistor", 11, 4, rotation = 90, id = "R6", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "dc_source", -12, 13, id = "KICK", params = mapOf("v" to 1.0)).first
            c = LabEditorOps.addPart(c, "spst_switch", -7, 13, id = "SW1", params = mapOf("closed" to 0.0)).first
            c = LabEditorOps.addPart(c, "dc_source", 10, -13, id = "V1", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "dc_source", 16, -13, id = "V3", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "probe", 11, 0, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -2, 18, id = "GND1").first

            c = LabEditorOps.addWire(c, p("OP1", 2), p("P1", 0))
            c = LabEditorOps.addWire(c, p("OP1", 2), p("C1", 0))
            c = LabEditorOps.addWire(c, p("OP1", 2), p("RA", 1))
            c = LabEditorOps.addWire(c, p("OP1", 2), p("R6", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("C2", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("SW1", 1))
            c = LabEditorOps.addWire(c, p("C2", 1), p("C3", 0))
            c = LabEditorOps.addWire(c, p("C2", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("C3", 1), p("R3", 0))
            c = LabEditorOps.addWire(c, p("R3", 1), p("OP1", 1))
            c = LabEditorOps.addWire(c, p("OP1", 1), p("RB", 0))
            c = LabEditorOps.addWire(c, p("RB", 1), p("RA", 0))
            c = LabEditorOps.addWire(c, p("RB", 0), p("D1", 0))
            c = LabEditorOps.addWire(c, p("RB", 1), p("D1", 1))
            c = LabEditorOps.addWire(c, p("RB", 0), p("D2", 1))
            c = LabEditorOps.addWire(c, p("RB", 1), p("D2", 0))
            c = LabEditorOps.addWire(c, p("OP1", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("KICK", 0), p("SW1", 0))
            c = LabEditorOps.addWire(c, p("KICK", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V1", 0), p("OP1", 3))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V3", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V3", 1), p("OP1", 4))
            c = LabEditorOps.addWire(c, p("R6", 1), p("GND1", 0))
            c
        }
    )
}
