package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Transistors, Analog/Op-Amps/555, Transformers, Dependent Sources, and Special/Sensors. */
object ManualActiveAndAnalog {
    val entries: List<ManualEntry> = listOf(
        ManualEntry(
            partType = "npn",
            title = "NPN BJT",
            family = "Transistors",
            definition = "Current-controlled bipolar junction transistor where a small base-emitter current controls a much larger collector current.",
            pinsSummary = "Pin 0 (C, collector), Pin 1 (B, base), Pin 2 (E, emitter).",
            principle = "Forward-biasing B-E (~0.7 V) injects electrons into the thin base, swept to the collector with gain β.",
            behavior = "Cutoff (off), active (linear amplification: I_c ≈ β I_b), or saturated (V_ce ≈ 0.1–0.2 V switch ON).",
            formulas = listOf("I_c ≈ β × I_b (active)", "I_e = I_c + I_b", "V_be,on ≈ 0.7 V", "I_b = (V_in - 0.7) / R_b"),
            workedExample = "5 V supply, 1 kΩ collector load, 10 kΩ base resistor: I_b ≈ 0.43 mA, drives transistor hard into saturation so V_c ≈ 0.05–0.2 V.",
            mistakes = listOf("Forgetting a base resistor (destroys B-E junction).", "Swapping collector and emitter."),
            tryExampleId = "transistor_switch"
        ),
        ManualEntry(
            partType = "pnp",
            title = "PNP BJT",
            family = "Transistors",
            definition = "Complementary bipolar transistor that conducts when the base is pulled ~0.7 V below the emitter.",
            pinsSummary = "Pin 0 (C, collector), Pin 1 (B, base), Pin 2 (E, emitter).",
            principle = "Mirror image of NPN using hole transport; ideal for high-side switching.",
            behavior = "Turns ON when V_eb ≥ 0.7 V.",
            formulas = listOf("I_c ≈ β × I_b", "V_eb,on ≈ 0.7 V"),
            workedExample = "Emitter tied to +5 V, base pulled toward 0 V through 10 kΩ switches a load on the collector.",
            mistakes = listOf("Biasing the base higher than the emitter expecting conduction.")
        ),
        ManualEntry(
            partType = "darlington_npn",
            title = "Darlington NPN",
            family = "Transistors",
            definition = "Paired NPN transistors that provide very high current gain for switching larger loads.",
            pinsSummary = "Pin 0 (C), Pin 1 (B), Pin 2 (E).",
            principle = "The emitter of the first transistor drives the base of the second.",
            behavior = "Tiny microamp base current switches heavy loads; V_be ≈ 1.4 V.",
            formulas = listOf("β_total ≈ β₁ × β₂", "V_be ≈ 1.2–1.4 V"),
            workedExample = "With β = 1000, just 50 µA of base current can control up to 50 mA of collector current.",
            mistakes = listOf("Forgetting the double ~1.4 V base-emitter turn-on drop.")
        ),
        ManualEntry(
            partType = "darlington_pnp",
            title = "Darlington PNP",
            family = "Transistors",
            definition = "Complementary high-gain PNP pair for high-side load switching and power stages.",
            pinsSummary = "Pin 0 (C), Pin 1 (B), Pin 2 (E).",
            principle = "Cascaded PNP transistors multiply current gain.",
            behavior = "Conducts when base is pulled ~1.4 V below emitter.",
            formulas = listOf("β_total ≈ β₁ × β₂"),
            workedExample = "High-side driver sourcing heavy current to lamps or solenoids from a logic signal.",
            mistakes = listOf("Ignoring the higher saturation voltage compared to a single BJT.")
        ),
        ManualEntry(
            partType = "nmos",
            title = "NMOS FET",
            family = "Transistors",
            definition = "Voltage-controlled N-channel MOSFET. Virtually zero DC gate current.",
            pinsSummary = "Pin 0 (D, drain), Pin 1 (G, gate), Pin 2 (S, source).",
            principle = "A positive V_gs above threshold V_th creates a conductive channel between drain and source.",
            behavior = "Cutoff (V_gs ≤ V_th), triode/ohmic (low V_ds), or saturation (constant current controlled by V_gs).",
            formulas = listOf("I_d = ½ k_p (V_gs - V_th)² (saturation)", "I_g ≈ 0 A"),
            workedExample = "With V_th = 1.5 V, k_p = 0.02 A/V², and V_gs = 3.5 V: saturation I_d = 40 mA.",
            mistakes = listOf("Leaving the gate floating (picks up stray charge).", "Driving gate below V_th."),
            tryExampleId = "transistor_switch"
        ),
        ManualEntry(
            partType = "pmos",
            title = "PMOS FET",
            family = "Transistors",
            definition = "Voltage-controlled P-channel MOSFET conducting when gate is pulled below source by > V_th.",
            pinsSummary = "Pin 0 (D), Pin 1 (G), Pin 2 (S).",
            principle = "Negative V_gs forms a hole channel between source and drain.",
            behavior = "Commonly used as a high-side power switch with source tied to +V.",
            formulas = listOf("Conducts when V_sg > V_th"),
            workedExample = "Source at 5 V, gate at 0 V turns the PMOS firmly ON.",
            mistakes = listOf("Reversing source and drain relative to the positive supply.")
        ),
        ManualEntry(
            partType = "optocoupler",
            title = "Optocoupler",
            family = "Transistors",
            definition = "Internal LED optically driving a phototransistor across an electrical isolation barrier.",
            pinsSummary = "Input LED: A(0), K(1). Output transistor: C(2), E(3).",
            principle = "Light crosses an insulating gap so high-voltage noise cannot reach control logic.",
            behavior = "LED forward current above ~1 mA pulls the output phototransistor into conduction.",
            formulas = listOf("CTR = I_c / I_led × 100%"),
            workedExample = "5 V through 330 Ω drives ~10 mA into the LED, switching the isolated output LOW.",
            mistakes = listOf("Omitting the input LED series resistor.", "Tying input and output grounds together when isolation is needed.")
        ),
        ManualEntry(
            partType = "triode",
            title = "Vacuum Triode",
            family = "Transistors",
            definition = "Classic three-element tube (Plate, Grid, Cathode) amplifying small grid voltages.",
            pinsSummary = "Pin 0 (P, plate), Pin 1 (G, grid), Pin 2 (K, cathode).",
            principle = "Negative grid voltage repels electrons traveling from cathode to positive plate.",
            behavior = "Linearized plate current I_p = (V_pk + µ V_gk) / r_p when positive.",
            formulas = listOf("I_p = (V_pk + µ × V_gk) / r_p", "Gain = µ × R_L / (r_p + R_L)"),
            workedExample = "With µ = 20, r_p = 5 kΩ, a 1 V grid swing shifts effective plate drive by 20 V.",
            mistakes = listOf("Driving the grid far positive relative to the cathode.")
        ),
        ManualEntry(
            partType = "opamp",
            title = "Op-Amp (Ideal)",
            family = "Analog",
            definition = "High-gain differential voltage amplifier (open-loop gain 100,000) without supply clipping.",
            pinsSummary = "Pin 0 (+ non-inverting), Pin 1 (− inverting), Pin 2 (OUT).",
            principle = "With negative feedback, the op-amp drives OUT so that V(+) ≈ V(−) (virtual short).",
            behavior = "External resistors cleanly set exact gain for inverting, non-inverting, summing, and filter circuits.",
            formulas = listOf("Inverting: A_v = -R_f / R_in", "Non-inverting: A_v = 1 + R_f / R_g", "V_out = A_OL × (V_+ - V_-)"),
            workedExample = "Inverting: R_in = 1 kΩ, R_f = 10 kΩ → gain −10. Non-inverting: R_g = 1 kΩ, R_f = 10 kΩ → gain +11.",
            mistakes = listOf("Connecting positive feedback by mistake (latches).", "Forgetting a DC path from input to ground."),
            tryExampleId = "opamp_inverting"
        ),
        ManualEntry(
            partType = "opamp_railed",
            title = "Op-Amp (Railed)",
            family = "Analog",
            definition = "Operational amplifier clamped cleanly between its positive (V+) and negative (V−) supply rails.",
            pinsSummary = "In+(0), In−(1), OUT(2), V+(3), V−(4).",
            principle = "Behaves like an ideal op-amp linearly, then clips flat when output tries to exceed V+ or V−.",
            behavior = "Demonstrates realistic saturation clipping and comparator operation.",
            formulas = listOf("V_out = clamp(A_OL × (V_+ - V_-), V_-, V_+)"),
            workedExample = "With ±5 V rails and gain −10, a 1 V peak input clips cleanly at ±5 V.",
            mistakes = listOf("Leaving V+ and V− pins unconnected."),
            tryExampleId = "opamp_noninverting"
        ),
        ManualEntry(
            partType = "timer_555",
            title = "555 Timer IC",
            family = "Analog",
            definition = "Versatile analog/digital timing chip combining two comparators (⅓ & ⅔ VCC), an SR flip-flop, and discharge transistor.",
            pinsSummary = "Left: GND(0), TRIG(1), OUT(2), RST(3). Right: CTRL(4), THR(5), DIS(6), VCC(7).",
            principle = "In astable mode, C charges through R_a + R_b to ⅔ VCC, flips LOW, and discharges through R_b to ⅓ VCC.",
            behavior = "Produces continuous square waves without external clocks.",
            formulas = listOf("f ≈ 1.44 / ((R_a + 2 R_b) × C)", "t_H = 0.693 (R_a + R_b) C", "t_L = 0.693 R_b C", "Duty = (R_a + R_b)/(R_a + 2 R_b)"),
            workedExample = "R_a = 1 kΩ, R_b = 10 kΩ, C = 10 µF: f = 1.44 / (21,000 × 1e-5) ≈ 6.86 Hz (≈ 6.9 Hz).",
            mistakes = listOf("Forgetting to tie RST to VCC.", "Connecting TRIG and THR separately in astable mode."),
            tryExampleId = "timer_555_astable"
        ),
        ManualEntry(
            partType = "vcvs",
            title = "VCVS (E)",
            family = "Analog",
            definition = "Voltage-Controlled Voltage Source outputting V_out = Gain × (V_C+ − V_C−).",
            pinsSummary = "Output: O+(0), O−(1). Control sense: C+(2), C−(3).",
            principle = "Models ideal voltage amplifiers and buffers with infinite input impedance.",
            behavior = "Follows control difference instantaneously.",
            formulas = listOf("V_out = A × (V_C+ - V_C-)"),
            workedExample = "Gain = 2 with 3 V across C+ and C− outputs 6.0 V.",
            mistakes = listOf("Shorting output pins directly together.")
        ),
        ManualEntry(
            partType = "vccs",
            title = "VCCS (G)",
            family = "Analog",
            definition = "Voltage-Controlled Current Source delivering I_out = g_m × (V_C+ − V_C−).",
            pinsSummary = "Output: O+(0), O−(1). Control: C+(2), C−(3).",
            principle = "Models transconductance amplifiers and small-signal FET/BJT stages.",
            behavior = "Output current depends only on control voltage, scaled by g_m (siemens).",
            formulas = listOf("I_out = g_m × (V_C+ - V_C-)"),
            workedExample = "g_m = 0.01 S with 2 V input drives 20 mA through the output load.",
            mistakes = listOf("Leaving the output path open-circuited.")
        ),
        ManualEntry(
            partType = "ccvs",
            title = "CCVS (H)",
            family = "Analog",
            definition = "Current-Controlled Voltage Source with transresistance R_m (Ω).",
            pinsSummary = "Output: O+(0), O−(1). Current sense: C+(2), C−(3).",
            principle = "Senses current flowing through the control branch and outputs V = R_m × I_sense.",
            behavior = "Models current-sense amplifiers and ideal transimpedance stages.",
            formulas = listOf("V_out = R_m × I_control"),
            workedExample = "R_m = 100 Ω with 15 mA sense current outputs 1.50 V.",
            mistakes = listOf("Leaving the control sense branch open.")
        ),
        ManualEntry(
            partType = "cccs",
            title = "CCCS (F)",
            family = "Analog",
            definition = "Current-Controlled Current Source scaling a sensed branch current by gain F.",
            pinsSummary = "Output: O+(0), O−(1). Current sense: C+(2), C−(3).",
            principle = "Models ideal current mirrors and linear BJT current gain.",
            behavior = "Produces I_out = Gain × I_sense.",
            formulas = listOf("I_out = Gain × I_control"),
            workedExample = "Gain = 2 with 5 mA flowing through C+→C− forces 10 mA in the output loop.",
            mistakes = listOf("Reversing the sense polarity causing negative sign confusion.")
        ),
        ManualEntry(
            partType = "transformer",
            title = "Transformer",
            family = "Analog",
            definition = "Two magnetically coupled windings stepping AC voltage by turns ratio n = N_s / N_p.",
            pinsSummary = "Primary: P+(0), P−(1). Secondary: S+(2), S−(3).",
            principle = "Alternating magnetic flux links primary and secondary coils with galvanic isolation.",
            behavior = "Steps voltage up (n > 1) or down (n < 1); ideal current scales inversely (1/n).",
            formulas = listOf("V_s / V_p = N_s / N_p = n", "I_p / I_s = n"),
            workedExample = "With n = 0.5 and 10 V peak primary, secondary produces 5 V peak.",
            mistakes = listOf("Expecting a transformer to step steady DC voltage."),
            tryExampleId = "bridge_rectifier"
        ),
        ManualEntry(
            partType = "transformer_ct",
            title = "Center-Tap Transformer",
            family = "Analog",
            definition = "Transformer with a midpoint tap CT dividing the secondary into two equal opposite-phase halves.",
            pinsSummary = "Primary: P+(0), P−(1). Secondary: S+(2), CT(3), S−(4).",
            principle = "Generates balanced ±V_s/2 swings relative to center tap when CT is grounded.",
            behavior = "Ideal for dual-rail power supplies and two-diode full-wave rectifiers.",
            formulas = listOf("V(S+ - CT) = V(CT - S-) = ½ × n × V_p"),
            workedExample = "With CT grounded and n = 1, 10 V primary creates +10 V / −10 V split rails.",
            mistakes = listOf("Shorting CT to S+ or S−.")
        ),
        ManualEntry(
            partType = "dc_motor",
            title = "DC Motor",
            family = "Special",
            definition = "Electromechanical motor modeled with armature resistance R and back-EMF constant K_e.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Voltage drives current through the armature creating torque; spinning speed generates opposing back-EMF.",
            behavior = "Draws highest current at startup (stall) and settles lower at steady speed.",
            formulas = listOf("V = I × R + K_e × ω", "I_stall = V / R"),
            workedExample = "At 5 V with R = 5 Ω, startup surge is 1 A and drops as speed rises.",
            mistakes = listOf("Driving a motor directly from an unbuffered logic gate pin.")
        ),
        ManualEntry(
            partType = "spark_gap",
            title = "Spark Gap",
            family = "Special",
            definition = "Air-gap overvoltage arrester that arcs into low resistance once voltage exceeds V_break.",
            pinsSummary = "Pin 0 (1), Pin 1 (2).",
            principle = "High voltage ionizes air between electrodes, rapidly collapsing impedance.",
            behavior = "Open circuit below breakdown; clamps sharply during surges.",
            formulas = listOf("Arcs when |V| ≥ V_break"),
            workedExample = "A 100 V gap blocks normal low-voltage signals and conducts on high-voltage spikes.",
            mistakes = listOf("Setting breakdown voltage lower than normal supply rails.")
        )
    ) + listOf(
        "sensor_pressure" to "Pressure Sensor",
        "sensor_gyro" to "Gyroscope Sensor",
        "sensor_light" to "Light Sensor",
        "sensor_magnetic" to "Magnetic Field Sensor",
        "sensor_proximity" to "Proximity Sensor",
        "sensor_temperature" to "Temperature Sensor",
        "sensor_humidity" to "Humidity Sensor"
    ).map { (type, title) ->
        ManualEntry(
            partType = type,
            title = title,
            family = "Sensors",
            definition = "Analog transducer module outputting a DC voltage (0–5 V) representing the measured physical quantity.",
            pinsSummary = "Pin 0 (OUT): analog output voltage. Pin 1 (GND): reference return.",
            principle = "Adjust the Output parameter slider in the inspector to emulate changing physical conditions.",
            behavior = "Directly feeds op-amp comparators, ADCs, and voltage dividers with low output impedance.",
            formulas = listOf("V_out = configured value (0 V to 5 V)"),
            workedExample = "Connect OUT to an op-amp or ADC_4 input and sweep Output from 0 V to 5 V to verify thresholds.",
            mistakes = listOf("Forgetting to connect the GND pin of the sensor to circuit ground."),
            tryExampleId = "opamp_noninverting"
        )
    }
}
