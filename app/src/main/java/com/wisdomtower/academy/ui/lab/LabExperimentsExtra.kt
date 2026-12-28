package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef

private class Bench(name: String, dt: Double?) {
    var c = if (dt == null) LabCircuit(name = name) else LabCircuit(name = name, settings = LabSettings(timeStepSec = dt))

    fun add(type: String, id: String, x: Int, y: Int, vararg params: Pair<String, Double>, rot: Int = 0, label: String = "") {
        c = LabEditorOps.addPart(c, type, x, y, rotation = rot, id = id, label = label, params = mapOf(*params)).first
    }

    fun wire(from: PinRef, vararg to: PinRef) {
        for (t in to) c = LabEditorOps.addWire(c, from, t)
    }
}

private fun bench(name: String, dt: Double? = null, block: Bench.() -> Unit): LabCircuit =
    Bench(name, dt).apply(block).c

private fun String.at(pin: Int) = PinRef(this, pin)

/** Worked examples 19 onwards. */
object LabExperimentsExtra {
    val all: List<LabExperiment> = listOf(
        LabExperiment(
            id = "series_parallel",
            title = "19. Series-Parallel Network",
            summary = "12 V, 1 kΩ in series with 2 kΩ ∥ 2 kΩ",
            goal = "Reduce a mixed network step by step and confirm the node voltage.",
            steps = listOf("Tap Run and read probe Va.", "Read AM1 and compare with V / R_eq."),
            theory = "\$\$R_{eq} = 1 + (2 \\parallel 2) = 2\\,\\text{k}\\Omega, \\quad I = 6\\,\\text{mA}, \\quad V_a = 6\\,\\text{V}\$\$",
            instrumentReadings = "Va: 6.00 V. AM1: 6.00 mA.",
            expected = "Va = 6 V, I = 6 mA",
            question = "How much current flows in each 2 kΩ branch?",
            answer = "3 mA each, because equal resistors split the current equally.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("Series-Parallel") {
                add("dc_source", "V1", -8, 0, "v" to 12.0)
                add("ammeter", "AM1", -5, -4)
                add("resistor", "R1", -1, -4, "r" to 1000.0)
                add("resistor", "R2", 3, 0, "r" to 2000.0, rot = 90)
                add("resistor", "R3", 7, 0, "r" to 2000.0, rot = 90)
                add("probe", "P1", 3, -5, label = "Va")
                add("ground", "GND1", -8, 6)
                wire("V1".at(0), "AM1".at(0))
                wire("AM1".at(1), "R1".at(0))
                wire("R1".at(1), "R2".at(0), "R3".at(0), "P1".at(0))
                wire("V1".at(1), "R2".at(1), "R3".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "wheatstone",
            title = "20. Wheatstone Bridge",
            summary = "10 V bridge: 1 kΩ / 2 kΩ and 1 kΩ / 1 kΩ",
            goal = "Measure the bridge voltage and find the balance condition.",
            steps = listOf("Tap Run and read voltmeter VM1.", "Change R4 to 2 kΩ and watch VM1 fall to 0 V."),
            theory = "\$\$V_{ab} = 10\\left(\\frac{2}{3} - \\frac{1}{2}\\right) = 1.67\\,\\text{V}, \\qquad \\text{balance: } \\frac{R_1}{R_2} = \\frac{R_3}{R_4}\$\$",
            instrumentReadings = "VM1: 1.67 V. After balancing: 0 V.",
            expected = "1.67 V, zero when R4 = 2 kΩ",
            question = "Does the supply voltage change the balance point?",
            answer = "No. Balance depends only on the resistor ratios."
        ) {
            bench("Wheatstone Bridge") {
                add("dc_source", "V1", -8, 0, "v" to 10.0)
                add("resistor", "R1", -2, -3, "r" to 1000.0, rot = 90)
                add("resistor", "R2", -2, 3, "r" to 2000.0, rot = 90)
                add("resistor", "R3", 6, -3, "r" to 1000.0, rot = 90)
                add("resistor", "R4", 6, 3, "r" to 1000.0, rot = 90)
                add("voltmeter", "VM1", 2, 0)
                add("ground", "GND1", -8, 6)
                wire("V1".at(0), "R1".at(0), "R3".at(0))
                wire("R1".at(1), "R2".at(0), "VM1".at(0))
                wire("R3".at(1), "R4".at(0), "VM1".at(1))
                wire("V1".at(1), "R2".at(1), "R4".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "max_power",
            title = "21. Maximum Power Transfer",
            summary = "10 V, 1 kΩ source resistance, 1 kΩ load",
            goal = "Show that the load takes the most power when R_L equals R_s.",
            steps = listOf("Tap Run and read probe VL and ammeter AM1.", "Try RL = 500 Ω and 2 kΩ, then compare V × I."),
            theory = "\$\$P_{max} = \\frac{V_s^2}{4R_s} = \\frac{100}{4000} = 25\\,\\text{mW}\$\$",
            instrumentReadings = "VL: 5.00 V. AM1: 5.00 mA.",
            expected = "25 mW at RL = 1 kΩ",
            question = "What is the efficiency at maximum power transfer?",
            answer = "50%, because Rs and RL dissipate equal power.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("Max Power Transfer") {
                add("dc_source", "V1", -7, 0, "v" to 10.0)
                add("resistor", "Rs", -3, -4, "r" to 1000.0)
                add("ammeter", "AM1", 1, -4)
                add("resistor", "RL", 5, 0, "r" to 1000.0, rot = 90)
                add("probe", "P1", 8, -3, label = "VL")
                add("ground", "GND1", -7, 6)
                wire("V1".at(0), "Rs".at(0))
                wire("Rs".at(1), "AM1".at(0))
                wire("AM1".at(1), "RL".at(0), "P1".at(0))
                wire("V1".at(1), "RL".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "rlc_step",
            title = "22. Underdamped RLC Step",
            summary = "5 V, 20 Ω, 10 mH, 10 µF step response",
            goal = "Observe overshoot and ringing in a second-order circuit.",
            steps = listOf("Tap Run and view Vc on the scope.", "Raise R1 to 100 Ω and see the ringing disappear."),
            theory = "\$\$\\alpha = \\frac{R}{2L} = 1000, \\quad \\omega_0 = \\frac{1}{\\sqrt{LC}} = 3162, \\quad \\omega_d = 3000\\,\\text{rad/s}\$\$",
            instrumentReadings = "CH1: peak near 6.76 V at about 1.05 ms, settling at 5 V.",
            expected = "35% overshoot",
            question = "What resistance gives critical damping?",
            answer = "R = 2√(L/C) = 63.2 Ω.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("RLC Step", 1e-5) {
                add("dc_source", "V1", -8, 0, "v" to 5.0)
                add("resistor", "R1", -4, -4, "r" to 20.0)
                add("inductor", "L1", 1, -4, "l" to 10e-3)
                add("capacitor", "C1", 6, 0, "c" to 10e-6, rot = 90)
                add("probe", "P1", 8, -3, label = "Vc")
                add("ground", "GND1", -8, 6)
                wire("V1".at(0), "R1".at(0))
                wire("R1".at(1), "L1".at(0))
                wire("L1".at(1), "C1".at(0), "P1".at(0))
                wire("V1".at(1), "C1".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "rc_discharge",
            title = "23. RC Charge and Discharge",
            summary = "5 V, SPDT switch, 100 µF, 10 kΩ",
            goal = "Watch the source-free response of a charged capacitor.",
            steps = listOf("Tap Run and wait for Vc to reach 5 V.", "Flip SW1 and watch Vc decay through R2."),
            theory = "\$\$v_C(t) = 5e^{-t/\\tau}, \\qquad \\tau = R_2C = 1\\,\\text{s}\$\$",
            instrumentReadings = "CH1: 5 V, then 1.84 V one second after switching.",
            expected = "36.8% left after 1 s",
            question = "How long until the capacitor is practically discharged?",
            answer = "About 5τ = 5 s.",
            defaultTimeDivSec = 5e-1,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("RC Discharge", 1e-3) {
                add("dc_source", "V1", -9, 0, "v" to 5.0)
                add("resistor", "R1", -5, -4, "r" to 100.0)
                add("spdt_switch", "SW1", 0, 0, "pos" to 0.0)
                add("capacitor", "C1", -4, 3, "c" to 100e-6, rot = 90)
                add("resistor", "R2", 6, 2, "r" to 10_000.0, rot = 90)
                add("probe", "P1", -4, -1, label = "Vc")
                add("ground", "GND1", -9, 6)
                wire("V1".at(0), "R1".at(0))
                wire("R1".at(1), "SW1".at(1))
                wire("SW1".at(0), "C1".at(0), "P1".at(0))
                wire("SW1".at(2), "R2".at(0))
                wire("V1".at(1), "C1".at(1), "R2".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "diode_clipper",
            title = "24. Biased Diode Clipper",
            summary = "10 V peak sine clipped at about 3.7 V",
            goal = "Limit the positive peak with a diode and a DC bias.",
            steps = listOf("Tap Run and compare Vout with Vin.", "Change the bias V2 and watch the clip level move."),
            theory = "\$\$V_{clip} \\approx V_{bias} + V_D = 3 + 0.7 = 3.7\\,\\text{V}\$\$",
            instrumentReadings = "CH1: positive peaks flat near 3.7 V, negative peaks near -10 V.",
            expected = "Clip at 3.7 V",
            question = "How do you clip the negative half instead?",
            answer = "Reverse both the diode and the bias source.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0), ProbePreset(1, "V1", 0, 5.0))
        ) {
            bench("Diode Clipper", 5e-6) {
                add("ac_source", "V1", -8, 0, "amp" to 10.0, "f" to 1000.0)
                add("resistor", "R1", -3, -4, "r" to 1000.0)
                add("diode", "D1", 2, -1, rot = 90)
                add("dc_source", "V2", 2, 3, "v" to 3.0)
                add("probe", "P1", 7, -4, label = "Vout")
                add("ground", "GND1", -8, 6)
                wire("V1".at(0), "R1".at(0))
                wire("R1".at(1), "D1".at(0), "P1".at(0))
                wire("D1".at(1), "V2".at(0))
                wire("V1".at(1), "V2".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "diode_clamper",
            title = "25. Positive Clamper",
            summary = "5 V peak sine shifted up with C and a diode",
            goal = "Add a DC level to a signal without changing its shape.",
            steps = listOf("Tap Run and compare Vout with Vin.", "Confirm the swing stays about 10 Vpp."),
            theory = "\$\$v_{out} = v_{in} + (V_m - V_D) \\approx v_{in} + 4.3\\,\\text{V}\$\$",
            instrumentReadings = "CH1: swings from about -0.7 V to 9.3 V.",
            expected = "Shift of about 4.3 V",
            question = "Why must the RC time constant be much longer than the period?",
            answer = "So the capacitor holds its charge between peaks.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 5.0), ProbePreset(1, "V1", 0, 5.0))
        ) {
            bench("Diode Clamper", 5e-6) {
                add("ac_source", "V1", -8, 0, "amp" to 5.0, "f" to 1000.0)
                add("capacitor", "C1", -3, -4, "c" to 10e-6)
                add("diode", "D1", 2, 0, rot = 270)
                add("resistor", "RL", 6, 0, "r" to 100_000.0, rot = 90)
                add("probe", "P1", 8, -4, label = "Vout")
                add("ground", "GND1", -8, 6)
                wire("V1".at(0), "C1".at(0))
                wire("C1".at(1), "D1".at(1), "RL".at(0), "P1".at(0))
                wire("V1".at(1), "D1".at(0), "RL".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "filtered_rectifier",
            title = "26. Filtered Bridge Supply",
            summary = "10 V peak AC, bridge, 100 µF, 1 kΩ",
            goal = "Smooth full-wave DC with a capacitor and measure ripple.",
            steps = listOf("Tap Run and view the output ripple.", "Change C1 to 470 µF and compare."),
            theory = "\$\$V_r \\approx \\frac{I_L}{2fC} = \\frac{8.6\\,\\text{mA}}{2 \\times 50 \\times 100\\,\\mu\\text{F}} = 0.86\\,\\text{V}\$\$",
            instrumentReadings = "CH1: DC near 8 V with under 1 V of ripple.",
            expected = "Ripple a little below 0.86 V",
            question = "What does a larger load current do to the ripple?",
            answer = "It increases the ripple in proportion.",
            defaultTimeDivSec = 5e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0, refPartId = "BR1", refPin = 3))
        ) {
            bench("Filtered Supply", 2e-5) {
                add("ac_source", "V1", -7, 0, "amp" to 10.0, "f" to 50.0)
                add("diode_bridge", "BR1", 0, 0)
                add("capacitor", "C1", 5, 0, "c" to 100e-6, rot = 90)
                add("resistor", "RL", 9, 0, "r" to 1000.0, rot = 90)
                add("probe", "P1", 9, -4, label = "Vdc")
                add("ground", "GND1", 0, 6)
                wire("V1".at(0), "BR1".at(0))
                wire("V1".at(1), "BR1".at(2))
                wire("BR1".at(1), "C1".at(0), "RL".at(0), "P1".at(0))
                wire("BR1".at(3), "C1".at(1), "RL".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "bjt_divider_bias",
            title = "27. BJT Voltage-Divider Bias",
            summary = "12 V, 47 kΩ / 10 kΩ, Rc 4.7 kΩ, Re 1 kΩ",
            goal = "Find the Q-point of a stable biased NPN stage.",
            steps = listOf("Tap Run and read probe Vc.", "Change beta to 200 and see that Vc barely moves."),
            theory = "\$\$V_{th} = 2.1\\,\\text{V}, \\quad I_C \\approx 1.3\\,\\text{mA}, \\quad V_C = 12 - I_C R_C \\approx 6\\,\\text{V}\$\$",
            instrumentReadings = "Vc: about 6 V. Emitter: about 1.3 V.",
            expected = "Active region, Vc about 6 V",
            question = "Why does Re improve stability?",
            answer = "More current raises the emitter voltage, which reduces V_BE.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("Divider Bias") {
                add("dc_source", "V1", -9, 0, "v" to 12.0)
                add("resistor", "R1", -2, -4, "r" to 47_000.0, rot = 90)
                add("resistor", "R2", -2, 4, "r" to 10_000.0, rot = 90)
                add("npn", "Q1", 3, 0, "beta" to 100.0)
                add("resistor", "Rc", 5, -5, "r" to 4700.0, rot = 90)
                add("resistor", "Re", 5, 5, "r" to 1000.0, rot = 90)
                add("probe", "P1", 9, -2, label = "Vc")
                add("ground", "GND1", -9, 7)
                wire("V1".at(0), "R1".at(0), "Rc".at(0))
                wire("R1".at(1), "R2".at(0), "Q1".at(1))
                wire("Rc".at(1), "Q1".at(0), "P1".at(0))
                wire("Q1".at(2), "Re".at(0))
                wire("V1".at(1), "R2".at(1), "Re".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "nmos_switch",
            title = "28. NMOS Switch / Inverter",
            summary = "5 V, 1 kΩ drain resistor, pulsed gate",
            goal = "Use a MOSFET as a voltage-controlled switch.",
            steps = listOf("Tap Run and compare the drain voltage with the gate pulse."),
            theory = "\$\$V_{GS} < V_{th}: V_{out} = 5\\,\\text{V}, \\qquad V_{GS} = 5\\,\\text{V}: V_{out} \\approx 0\\,\\text{V}\$\$",
            instrumentReadings = "CH1: inverted copy of the gate pulse on CH2.",
            expected = "Output inverts the input",
            question = "Why does the gate draw almost no current?",
            answer = "It is insulated from the channel by an oxide layer.",
            defaultTimeDivSec = 2e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0), ProbePreset(1, "VG", 0, 2.0))
        ) {
            bench("NMOS Switch", 2e-5) {
                add("dc_source", "V1", 8, 0, "v" to 5.0)
                add("pulse_source", "VG", -7, 1, "vLow" to 0.0, "vHigh" to 5.0, "f" to 200.0, "duty" to 0.5)
                add("nmos", "M1", 0, 1)
                add("resistor", "Rd", 2, -4, "r" to 1000.0, rot = 90)
                add("probe", "P1", 5, -2, label = "Vout")
                add("ground", "GND1", -7, 6)
                wire("VG".at(0), "M1".at(1))
                wire("V1".at(0), "Rd".at(0))
                wire("Rd".at(1), "M1".at(0), "P1".at(0))
                wire("VG".at(1), "M1".at(2), "V1".at(1), "GND1".at(0))
            }
        },
        LabExperiment(
            id = "difference_amp",
            title = "29. Difference Amplifier",
            summary = "Gain of 2 on 3 V minus 1 V",
            goal = "Amplify the difference between two inputs and reject what is common.",
            steps = listOf("Tap Run and read probe Vout.", "Add 1 V to both sources and see Vout stay the same."),
            theory = "\$\$V_{out} = \\frac{R_f}{R_1}(V_2 - V_1) = 2(3 - 1) = 4\\,\\text{V}\$\$",
            instrumentReadings = "Vout: 4.00 V.",
            expected = "4 V",
            question = "What limits common-mode rejection in a real circuit?",
            answer = "Resistor mismatch and the op-amp's finite CMRR.",
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 2.0))
        ) {
            bench("Difference Amplifier") {
                add("dc_source", "V1", -11, 2, "v" to 1.0)
                add("dc_source", "V2", -7, -3, "v" to 3.0)
                add("resistor", "R2", -3, -3, "r" to 10_000.0)
                add("resistor", "R1", -3, 2, "r" to 10_000.0)
                add("opamp", "U1", 3, 0)
                add("resistor", "R3", 0, -6, "r" to 20_000.0)
                add("resistor", "Rf", 3, 4, "r" to 20_000.0)
                add("probe", "P1", 8, 0, label = "Vout")
                add("ground", "GND1", -11, 7)
                wire("V2".at(0), "R2".at(0))
                wire("R2".at(1), "U1".at(0), "R3".at(0))
                wire("V1".at(0), "R1".at(0))
                wire("R1".at(1), "U1".at(1), "Rf".at(0))
                wire("U1".at(2), "Rf".at(1), "P1".at(0))
                wire("GND1".at(0), "V1".at(1), "V2".at(1), "R3".at(1))
            }
        },
        LabExperiment(
            id = "opamp_integrator",
            title = "30. Op-Amp Integrator",
            summary = "±1 V, 500 Hz square wave to triangle wave",
            goal = "Shape a square wave into a triangle wave.",
            steps = listOf("Tap Run and compare Vout with the input square wave."),
            theory = "\$\$V_{out} = -\\frac{1}{RC}\\int V_{in}\\,dt, \\qquad \\Delta V = \\frac{1 \\times 1\\,\\text{ms}}{10\\,\\text{k}\\Omega \\times 100\\,\\text{nF}} = 1\\,\\text{V}\$\$",
            instrumentReadings = "CH1: triangle wave of about 1 Vpp.",
            expected = "Triangle, 1 Vpp",
            question = "Why is a large resistor placed across the capacitor?",
            answer = "It limits DC gain so the output does not drift into saturation.",
            defaultTimeDivSec = 1e-3,
            defaultProbes = listOf(ProbePreset(0, "P1", 0, 1.0), ProbePreset(1, "V1", 0, 1.0))
        ) {
            bench("Integrator", 5e-6) {
                add("pulse_source", "V1", -9, 1, "vLow" to -1.0, "vHigh" to 1.0, "f" to 500.0, "duty" to 0.5)
                add("resistor", "R1", -4, 1, "r" to 10_000.0)
                add("opamp", "U1", 2, 0)
                add("capacitor", "C1", 2, -4, "c" to 100e-9)
                add("resistor", "Rf", 2, -7, "r" to 1_000_000.0)
                add("probe", "P1", 7, 0, label = "Vout")
                add("ground", "GND1", -9, 6)
                wire("V1".at(0), "R1".at(0))
                wire("R1".at(1), "U1".at(1), "C1".at(0), "Rf".at(0))
                wire("U1".at(2), "C1".at(1), "Rf".at(1), "P1".at(0))
                wire("GND1".at(0), "U1".at(0), "V1".at(1))
            }
        }
    )
}
