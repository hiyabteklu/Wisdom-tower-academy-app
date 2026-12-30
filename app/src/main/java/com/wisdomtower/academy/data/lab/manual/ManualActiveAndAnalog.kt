package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Transistors, Analog/Op-Amps/555, Transformers, Dependent Sources, and Special/Sensors. */
object ManualActiveAndAnalog {
    val entries: List<ManualEntry> = listOf(
        ManualEntry(
            partType = "npn",
            title = "NPN BJT",
            family = "Transistors",
            definition = "A bipolar junction transistor in which a small base current controls a much larger collector current.",
            pinsSummary = "Pin 0 (C, collector), Pin 1 (B, base), Pin 2 (E, emitter).",
            principle = "Forward-biasing the base-emitter junction (about 0.7 V) injects electrons into the thin base. Most of them are swept on to the collector, giving current gain β.",
            behavior = "It has three regions: cutoff (off), active (amplifying, I_c ≈ β I_b) and saturation (fully on, V_ce about 0.1 to 0.2 V).",
            formulas = listOf("I_c ≈ β × I_b (active)", "I_e = I_c + I_b", "V_be,on ≈ 0.7 V", "I_b = (V_in - 0.7) / R_b"),
            workedExample = "A 5 V supply, a 1 kΩ collector load and a 10 kΩ base resistor give I_b ≈ 0.43 mA. That is enough to saturate the transistor, so V_c falls to about 0.05 to 0.2 V.",
            mistakes = listOf("Leaving out the base resistor. The base-emitter junction can burn out.", "Swapping the collector and emitter."),
            tryExampleId = "transistor_switch"
        ),
        ManualEntry(
            partType = "pnp",
            title = "PNP BJT",
            family = "Transistors",
            definition = "The complement of the NPN. It conducts when the base is pulled about 0.7 V below the emitter.",
            pinsSummary = "Pin 0 (C, collector), Pin 1 (B, base), Pin 2 (E, emitter).",
            principle = "It works like an NPN with all voltages and currents reversed, and carries current mainly as holes. It suits switching on the positive side of a load.",
            behavior = "Turns on when V_eb reaches about 0.7 V.",
            formulas = listOf("I_c ≈ β × I_b", "V_eb,on ≈ 0.7 V"),
            workedExample = "With the emitter at +5 V, pulling the base towards 0 V through 10 kΩ switches on a load connected to the collector.",
            mistakes = listOf("Raising the base above the emitter and expecting it to conduct.")
        ),
        ManualEntry(
            partType = "darlington_npn",
            title = "Darlington NPN",
            family = "Transistors",
            definition = "Two NPN transistors in one package, giving very high current gain for driving larger loads.",
            pinsSummary = "Pin 0 (C), Pin 1 (B), Pin 2 (E).",
            principle = "The emitter of the first transistor feeds the base of the second, so the two gains multiply.",
            behavior = "A base current of a few microamps can switch a heavy load. V_be is about 1.4 V.",
            formulas = listOf("β_total ≈ β₁ × β₂", "V_be ≈ 1.2 to 1.4 V"),
            workedExample = "With β = 1000, 50 µA of base current can control up to 50 mA of collector current.",
            mistakes = listOf("Forgetting that two base-emitter drops, about 1.4 V, are needed to turn it on.")
        ),
        ManualEntry(
            partType = "darlington_pnp",
            title = "Darlington PNP",
            family = "Transistors",
            definition = "A PNP pair with very high current gain, used to switch loads on the positive side.",
            pinsSummary = "Pin 0 (C), Pin 1 (B), Pin 2 (E).",
            principle = "Two PNP transistors are cascaded so their current gains multiply.",
            behavior = "Conducts when the base is about 1.4 V below the emitter.",
            formulas = listOf("β_total ≈ β₁ × β₂"),
            workedExample = "A logic signal can switch a lamp or solenoid from the positive supply through this part.",
            mistakes = listOf("Ignoring its higher saturation voltage compared with a single transistor.")
        ),
        ManualEntry(
            partType = "nmos",
            title = "NMOS FET",
            family = "Transistors",
            definition = "An N-channel MOSFET controlled by voltage. It draws almost no DC gate current.",
            pinsSummary = "Pin 0 (D, drain), Pin 1 (G, gate), Pin 2 (S, source).",
            principle = "When V_gs rises above the threshold V_th, a conducting channel forms between drain and source.",
            behavior = "Cutoff when V_gs ≤ V_th. Ohmic (like a resistor) at low V_ds. Saturation, where the current is set by V_gs.",
            formulas = listOf("I_d = ½ k_p (V_gs - V_th)² (saturation)", "I_g ≈ 0 A"),
            workedExample = "With V_th = 1.5 V, k_p = 0.02 A/V² and V_gs = 3.5 V, the saturation current is I_d = 40 mA.",
            mistakes = listOf("Leaving the gate unconnected. It picks up stray charge and the state is undefined.", "Driving the gate below V_th and expecting the FET to turn on."),
            tryExampleId = "transistor_switch"
        ),
        ManualEntry(
            partType = "pmos",
            title = "PMOS FET",
            family = "Transistors",
            definition = "A P-channel MOSFET. It conducts when the gate is pulled below the source by more than V_th.",
            pinsSummary = "Pin 0 (D), Pin 1 (G), Pin 2 (S).",
            principle = "A negative V_gs forms a channel of holes between source and drain.",
            behavior = "Often used as a switch on the positive side, with the source tied to +V.",
            formulas = listOf("Conducts when V_sg > V_th"),
            workedExample = "With the source at 5 V and the gate at 0 V, the PMOS is fully on.",
            mistakes = listOf("Swapping source and drain, so the source is not on the positive side.")
        ),
        ManualEntry(
            partType = "optocoupler",
            title = "Optocoupler",
            family = "Transistors",
            definition = "An LED and a phototransistor in one package. Light carries the signal across an electrical isolation gap.",
            pinsSummary = "Input LED: A(0), K(1). Output transistor: C(2), E(3).",
            principle = "Light crosses an insulating gap, so high-voltage noise on the output side cannot reach the control side.",
            behavior = "An LED current above about 1 mA turns the output phototransistor on.",
            formulas = listOf("CTR = I_c / I_led × 100%"),
            workedExample = "5 V through 330 Ω drives about 10 mA into the LED, which pulls the isolated output LOW.",
            mistakes = listOf("Leaving out the series resistor for the input LED.", "Joining the input and output grounds, which removes the isolation.")
        ),
        ManualEntry(
            partType = "triode",
            title = "Vacuum Triode",
            family = "Transistors",
            definition = "A three-element vacuum tube (plate, grid, cathode). A small grid voltage controls a larger plate current.",
            pinsSummary = "Pin 0 (P, plate), Pin 1 (G, grid), Pin 2 (K, cathode).",
            principle = "A negative grid voltage repels electrons on their way from the cathode to the positive plate.",
            behavior = "The plate current follows I_p = (V_pk + µ V_gk) / r_p while that value is positive.",
            formulas = listOf("I_p = (V_pk + µ × V_gk) / r_p", "Gain = µ × R_L / (r_p + R_L)"),
            workedExample = "With µ = 20, a 1 V change at the grid has the same effect on the plate current as a 20 V change at the plate.",
            mistakes = listOf("Driving the grid well above the cathode voltage.")
        ),
        ManualEntry(
            partType = "opamp",
            title = "Op-Amp (Ideal)",
            family = "Analog",
            definition = "A differential amplifier with very high open-loop gain (100,000). The output does not clip at the supply.",
            pinsSummary = "Pin 0 (+ non-inverting), Pin 1 (− inverting), Pin 2 (OUT).",
            principle = "With negative feedback the output moves until V(+) ≈ V(−). This is called the virtual short.",
            behavior = "External resistors set the gain for inverting, non-inverting, summing and filter circuits.",
            formulas = listOf("Inverting: A_v = -R_f / R_in", "Non-inverting: A_v = 1 + R_f / R_g", "V_out = A_OL × (V_+ - V_-)"),
            workedExample = "Inverting: R_in = 1 kΩ and R_f = 10 kΩ give a gain of −10. Non-inverting: R_g = 1 kΩ and R_f = 10 kΩ give a gain of +11.",
            mistakes = listOf("Feeding back to the + input by mistake. The output then latches at one extreme.", "Leaving an input with no DC path to ground."),
            tryExampleId = "opamp_inverting"
        ),
        ManualEntry(
            partType = "opamp_railed",
            title = "Op-Amp (Railed)",
            family = "Analog",
            definition = "An op-amp whose output is limited by its positive (V+) and negative (V−) supply rails.",
            pinsSummary = "In+(0), In−(1), OUT(2), V+(3), V−(4).",
            principle = "It behaves like the ideal op-amp until the output reaches V+ or V−, where it flattens out.",
            behavior = "Shows clipping at the rails. With no feedback it works as a comparator.",
            formulas = listOf("V_out = clamp(A_OL × (V_+ - V_-), V_-, V_+)"),
            workedExample = "With ±5 V rails and a gain of −10, a 1 V peak input is clipped at ±5 V.",
            mistakes = listOf("Leaving the V+ and V− pins unconnected."),
            tryExampleId = "opamp_noninverting"
        ),
        ManualEntry(
            partType = "timer_555",
            title = "555 Timer IC",
            family = "Analog",
            definition = "A timer chip with two comparators (at 1/3 and 2/3 of VCC), an SR flip-flop and a discharge transistor.",
            pinsSummary = "Left: GND(0), TRIG(1), OUT(2), RST(3). Right: CTRL(4), THR(5), DIS(6), VCC(7).",
            principle = "In astable mode the capacitor charges through R_a + R_b up to 2/3 VCC. The output then goes LOW and the capacitor discharges through R_b down to 1/3 VCC. Then the cycle repeats.",
            behavior = "Produces a continuous square wave with no external clock.",
            formulas = listOf("f ≈ 1.44 / ((R_a + 2 R_b) × C)", "t_H = 0.693 (R_a + R_b) C", "t_L = 0.693 R_b C", "Duty = (R_a + R_b)/(R_a + 2 R_b)"),
            workedExample = "R_a = 1 kΩ, R_b = 10 kΩ and C = 10 µF give f = 1.44 / (21,000 × 10⁻⁵) ≈ 6.9 Hz.",
            mistakes = listOf("Forgetting to tie RST to VCC.", "Wiring TRIG and THR to different points in astable mode. They are joined together."),
            tryExampleId = "timer_555_astable"
        ),
        ManualEntry(
            partType = "vcvs",
            title = "VCVS (E)",
            family = "Analog",
            definition = "A voltage-controlled voltage source: V_out = Gain × (V_C+ − V_C−).",
            pinsSummary = "Output: O+(0), O−(1). Control sense: C+(2), C−(3).",
            principle = "Models an ideal voltage amplifier or buffer with infinite input impedance.",
            behavior = "The output follows the control voltage with no delay.",
            formulas = listOf("V_out = A × (V_C+ - V_C-)"),
            workedExample = "A gain of 2 with 3 V across C+ and C− gives 6.0 V at the output.",
            mistakes = listOf("Shorting the two output pins together.")
        ),
        ManualEntry(
            partType = "vccs",
            title = "VCCS (G)",
            family = "Analog",
            definition = "A voltage-controlled current source: I_out = g_m × (V_C+ − V_C−).",
            pinsSummary = "Output: O+(0), O−(1). Control: C+(2), C−(3).",
            principle = "Models a transconductance amplifier, such as a small-signal FET or BJT stage.",
            behavior = "The output current depends only on the control voltage and g_m (in siemens).",
            formulas = listOf("I_out = g_m × (V_C+ - V_C-)"),
            workedExample = "g_m = 0.01 S with 2 V at the control input drives 20 mA through the load.",
            mistakes = listOf("Leaving the output path open. A current source needs a closed loop.")
        ),
        ManualEntry(
            partType = "ccvs",
            title = "CCVS (H)",
            family = "Analog",
            definition = "A current-controlled voltage source with transresistance R_m (in ohms).",
            pinsSummary = "Output: O+(0), O−(1). Current sense: C+(2), C−(3).",
            principle = "Senses the current in the control branch and outputs V = R_m × I_sense.",
            behavior = "Models a current-sense amplifier or an ideal transimpedance stage.",
            formulas = listOf("V_out = R_m × I_control"),
            workedExample = "R_m = 100 Ω with 15 mA in the sense branch gives 1.50 V.",
            mistakes = listOf("Leaving the sense branch open.")
        ),
        ManualEntry(
            partType = "cccs",
            title = "CCCS (F)",
            family = "Analog",
            definition = "A current-controlled current source that multiplies the sensed branch current by the gain F.",
            pinsSummary = "Output: O+(0), O−(1). Current sense: C+(2), C−(3).",
            principle = "Models an ideal current mirror or the current gain of a BJT.",
            behavior = "Gives I_out = Gain × I_sense.",
            formulas = listOf("I_out = Gain × I_control"),
            workedExample = "A gain of 2 with 5 mA flowing from C+ to C− forces 10 mA in the output loop.",
            mistakes = listOf("Reversing the sense connections, which flips the sign of the output current.")
        ),
        ManualEntry(
            partType = "transformer",
            title = "Transformer",
            family = "Analog",
            definition = "Two magnetically coupled windings that change an AC voltage by the turns ratio n = N_s / N_p.",
            pinsSummary = "Primary: P+(0), P−(1). Secondary: S+(2), S−(3).",
            principle = "The changing magnetic flux links the two coils and keeps them electrically isolated.",
            behavior = "Steps the voltage up when n > 1 and down when n < 1. An ideal transformer scales the current by 1/n.",
            formulas = listOf("V_s / V_p = N_s / N_p = n", "I_p / I_s = n"),
            workedExample = "With n = 0.5 and a 10 V peak primary, the secondary gives 5 V peak.",
            mistakes = listOf("Expecting a transformer to change a steady DC voltage. It only works on changing signals."),
            tryExampleId = "bridge_rectifier"
        ),
        ManualEntry(
            partType = "transformer_ct",
            title = "Center-Tap Transformer",
            family = "Analog",
            definition = "A transformer whose secondary has a middle tap (CT), splitting it into two equal halves in opposite phase.",
            pinsSummary = "Primary: P+(0), P−(1). Secondary: S+(2), CT(3), S−(4).",
            principle = "With CT grounded, the two ends swing +V_s/2 and −V_s/2 around it.",
            behavior = "Used for dual-rail supplies and two-diode full-wave rectifiers.",
            formulas = listOf("V(S+ - CT) = V(CT - S-) = ½ × n × V_p"),
            workedExample = "With CT grounded, n = 1 and 10 V on the primary, the secondary gives +10 V and −10 V rails.",
            mistakes = listOf("Shorting CT to S+ or S−.")
        ),
        ManualEntry(
            partType = "dc_motor",
            title = "DC Motor",
            family = "Special",
            definition = "A motor modelled by its armature resistance R and a back-EMF constant K_e.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "The voltage drives current through the armature and makes torque. As the motor speeds up, it generates a back-EMF that opposes the supply.",
            behavior = "The current is highest at start-up (stalled) and settles lower once the motor is at speed.",
            formulas = listOf("V = I × R + K_e × ω", "I_stall = V / R"),
            workedExample = "At 5 V with R = 5 Ω, the start-up current is 1 A and falls as the speed rises.",
            mistakes = listOf("Driving a motor straight from a logic gate output. Use a transistor driver.")
        ),
        ManualEntry(
            partType = "spark_gap",
            title = "Spark Gap",
            family = "Special",
            definition = "An air gap that protects against overvoltage. It arcs and becomes a low resistance once the voltage passes V_break.",
            pinsSummary = "Pin 0 (1), Pin 1 (2).",
            principle = "A high voltage ionises the air between the electrodes and the resistance collapses.",
            behavior = "An open circuit below breakdown. During a surge it conducts and limits the voltage.",
            formulas = listOf("Arcs when |V| ≥ V_break"),
            workedExample = "A 100 V gap ignores normal low-voltage signals and conducts on high-voltage spikes.",
            mistakes = listOf("Setting the breakdown voltage below the normal supply voltage.")
        )
    ) + listOf(
        Triple("sensor_pressure", "Pressure Sensor", "pressure"),
        Triple("sensor_gyro", "Gyroscope Sensor", "rotation rate"),
        Triple("sensor_light", "Light Sensor", "light level"),
        Triple("sensor_magnetic", "Magnetic Field Sensor", "magnetic field strength"),
        Triple("sensor_proximity", "Proximity Sensor", "distance to a nearby object"),
        Triple("sensor_temperature", "Temperature Sensor", "temperature"),
        Triple("sensor_humidity", "Humidity Sensor", "humidity")
    ).map { (type, title, quantity) ->
        ManualEntry(
            partType = type,
            title = title,
            family = "Sensors",
            definition = "A sensor that gives a DC voltage from 0 to 5 V in proportion to the $quantity it measures.",
            pinsSummary = "Pin 0 (OUT): output voltage. Pin 1 (GND): return to circuit ground.",
            principle = "A real sensor turns $quantity into a voltage. Here you set that voltage yourself with the Output value in the inspector, to stand in for a changing $quantity.",
            behavior = "The output has a low impedance, so it can drive a comparator, an ADC or a voltage divider directly.",
            formulas = listOf("V_out = the Output value you set (0 V to 5 V)"),
            workedExample = "Connect OUT to an op-amp or to the 4-bit ADC input. Sweep the Output value from 0 V to 5 V and watch where the circuit switches.",
            mistakes = listOf("Forgetting to connect the GND pin to circuit ground."),
            tryExampleId = "opamp_noninverting"
        )
    }
}
