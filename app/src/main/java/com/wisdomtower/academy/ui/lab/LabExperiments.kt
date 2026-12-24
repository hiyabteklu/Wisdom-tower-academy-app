package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

data class LabExperiment(
    val id: String,
    val title: String,
    val summary: String,
    val expected: String,
    val build: () -> LabCircuit
)

/**
 * Ready-made starter experiments matching docs/VIRTUAL_LAB_CONTENT.md (Experiments 1-11).
 * Every pin index matches [com.wisdomtower.academy.data.lab.PartCatalog] and device builders.
 */
object LabExperiments {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    val all: List<LabExperiment> = listOf(
        LabExperiment("exp1", "1. Ohm & Series Resistors", "9 V source with 100 \u03A9 + 200 \u03A9 in series", "Expected: 30 mA") {
            var c = LabCircuit(name = "Ohm & Series")
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 9.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -2, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "resistor", 4, -4, id = "R1", params = mapOf("r" to 100.0)).first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "R2", params = mapOf("r" to 200.0)).first
            c = LabEditorOps.addPart(c, "ground", -6, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp2", "2. Voltage Divider", "10 V source with two 1 k\u03A9 resistors", "Expected: 5.0 V at midpoint") {
            var c = LabCircuit(name = "Voltage Divider")
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 10.0)).first
            c = LabEditorOps.addPart(c, "resistor", 0, -3, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 0, 3, rotation = 90, id = "R2", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 4, 0, id = "P1", label = "Vmid").first
            c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp3", "3. Parallel Resistors", "12 V across 1 k\u03A9 || 2 k\u03A9", "Expected: 18 mA total") {
            var c = LabCircuit(name = "Parallel Resistors")
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 12.0)).first
            c = LabEditorOps.addPart(c, "ammeter", -2, -4, id = "AM1").first
            c = LabEditorOps.addPart(c, "resistor", 2, 0, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "R2", params = mapOf("r" to 2000.0)).first
            c = LabEditorOps.addPart(c, "ground", -6, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("AM1", 1), p("R2", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp4", "4. RC Charging", "5 V, 1 k\u03A9, 100 \u00B5F step response", "Expected: 3.16 V at 0.1 s") {
            var c = LabCircuit(name = "RC Charging", settings = LabSettings(timeStepSec = 2e-4))
            c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 5.0)).first
            c = LabEditorOps.addPart(c, "resistor", -1, -4, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "capacitor", 4, 0, rotation = 90, id = "C1", params = mapOf("c" to 100e-6)).first
            c = LabEditorOps.addPart(c, "probe", 7, -3, id = "P1", label = "Vc").first
            c = LabEditorOps.addPart(c, "ground", -6, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp5", "5. RC High-Pass Filter", "400 nF series + 100 \u03A9 to GND", "Cutoff 3.98 kHz (gain 0.707)") {
            var c = LabCircuit(name = "RC High-Pass", settings = LabSettings(timeStepSec = 2e-6))
            c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 3979.0)).first
            c = LabEditorOps.addPart(c, "capacitor", -1, -3, id = "C1", params = mapOf("c" to 400e-9)).first
            c = LabEditorOps.addPart(c, "resistor", 4, 0, rotation = 90, id = "R1", params = mapOf("r" to 100.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -6, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp6", "6. LC Resonance", "10 mH, 1 \u00B5F, 50 \u03A9 series RLC", "Expected: 1.59 kHz") {
            var c = LabCircuit(name = "LC Resonance", settings = LabSettings(timeStepSec = 5e-6))
            c = LabEditorOps.addPart(c, "ac_source", -7, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 1591.5)).first
            c = LabEditorOps.addPart(c, "resistor", -3, -4, id = "R1", params = mapOf("r" to 50.0)).first
            c = LabEditorOps.addPart(c, "inductor", 2, -4, id = "L1", params = mapOf("l" to 10e-3)).first
            c = LabEditorOps.addPart(c, "capacitor", 6, 0, rotation = 90, id = "C1", params = mapOf("c" to 1e-6)).first
            c = LabEditorOps.addPart(c, "probe", 8, -3, id = "P1", label = "Vc").first
            c = LabEditorOps.addPart(c, "ground", -7, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("L1", 0))
            c = LabEditorOps.addWire(c, p("L1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp7", "7. Half-Wave Rectifier", "5 V sine, diode, 1 k\u03A9 load", "Peak output about 4.3 V") {
            var c = LabCircuit(name = "Half-Wave Rectifier", settings = LabSettings(timeStepSec = 2e-5))
            c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 50.0)).first
            c = LabEditorOps.addPart(c, "diode", -1, -3, id = "D1").first
            c = LabEditorOps.addPart(c, "resistor", 4, 0, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, -2, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -6, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("D1", 0))
            c = LabEditorOps.addWire(c, p("D1", 1), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 0), p("P1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp8", "8. Inverting Op-Amp", "Rin 1 k\u03A9, Rf 10 k\u03A9, Vin 0.5 V", "Expected: gain -10 (-5 V)") {
            var c = LabCircuit(name = "Inverting Op-Amp")
            c = LabEditorOps.addPart(c, "dc_source", -9, 1, id = "V1", params = mapOf("v" to 0.5)).first
            c = LabEditorOps.addPart(c, "resistor", -4, 1, id = "Rin", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "opamp", 2, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", 2, -5, id = "Rf", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, 0, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -9, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("Rin", 0))
            c = LabEditorOps.addWire(c, p("Rin", 1), p("U1", 1))
            c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
            c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))
            c = LabEditorOps.addWire(c, p("U1", 2), p("P1", 0))
            c = LabEditorOps.addWire(c, p("U1", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c
        },
        LabExperiment("exp9", "9. Non-Inverting Op-Amp", "Rg 1 k\u03A9, Rf 10 k\u03A9, Vin 0.5 V", "Expected: gain 11 (+5.5 V)") {
            var c = LabCircuit(name = "Non-Inverting Op-Amp")
            c = LabEditorOps.addPart(c, "dc_source", -8, -1, id = "V1", params = mapOf("v" to 0.5)).first
            c = LabEditorOps.addPart(c, "opamp", 2, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", -3, 3, id = "Rg", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 2, 5, id = "Rf", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "probe", 7, 0, id = "P1", label = "Vout").first
            c = LabEditorOps.addPart(c, "ground", -8, 5, id = "GND1").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("U1", 0))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("Rg", 0), p("GND1", 0))
            c = LabEditorOps.addWire(c, p("Rg", 1), p("U1", 1))
            c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
            c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))
            c = LabEditorOps.addWire(c, p("U1", 2), p("P1", 0))
            c
        },
        LabExperiment("exp10", "10. 555 Timer Astable", "R1 1 k\u03A9, R2 10 k\u03A9, C 10 \u00B5F", "Expected: about 6.9 Hz") {
            var c = LabCircuit(name = "555 Astable", settings = LabSettings(timeStepSec = 2e-4))
            c = LabEditorOps.addPart(c, "dc_source", -9, 0, id = "VCC", params = mapOf("v" to 9.0)).first
            c = LabEditorOps.addPart(c, "timer_555", 0, 0, id = "U1").first
            c = LabEditorOps.addPart(c, "resistor", 6, -5, rotation = 90, id = "R1", params = mapOf("r" to 1000.0)).first
            c = LabEditorOps.addPart(c, "resistor", 6, 0, rotation = 90, id = "R2", params = mapOf("r" to 10_000.0)).first
            c = LabEditorOps.addPart(c, "capacitor", 6, 5, rotation = 90, id = "C1", params = mapOf("c" to 10e-6)).first
            c = LabEditorOps.addPart(c, "probe", -6, 1, id = "P1", label = "OUT").first
            c = LabEditorOps.addPart(c, "ground", -9, 6, id = "GND1").first
            // 555 pins: 0=GND, 1=TRIG, 2=OUT, 3=RST, 4=CTRL, 5=THR, 6=DIS, 7=VCC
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
        LabExperiment("exp11", "11. Full Adder (Logic)", "A, B, Cin inputs to Full Adder", "S = A\u2295B\u2295Cin, Cout = majority") {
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
        }
    )
}
