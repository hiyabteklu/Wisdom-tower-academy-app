package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Digital logic gates, sequential blocks, displays, 7400/4000 ICs, and mixed-signal ICs. */
object ManualDigitalAndIcs {
    /**
     * Builds one entry. Gates get gate wording; every other part (counters, displays,
     * converters, regulators) gets neutral wording so it is not described as a gate.
     */
    private fun gateManual(
        type: String,
        title: String,
        family: String,
        def: String,
        expr: String,
        truth: String,
        tryId: String? = "full_adder"
    ): ManualEntry {
        val isGate = family == "Gates" || (expr.startsWith("Y =") && !type.startsWith("mux"))
        return ManualEntry(
            partType = type,
            title = title,
            family = family,
            definition = def,
            pinsSummary = if (isGate) {
                "Inputs on the left (A, B, ...), output Y on the right. Logic HIGH is 5 V and LOW is 0 V."
            } else {
                "Pin names are printed on the symbol. Logic HIGH is 5 V and LOW is 0 V."
            },
            principle = if (isGate) {
                "Each input is read as HIGH above about 2.5 V and LOW below it. The output Y is then driven firmly to 5 V or 0 V."
            } else {
                "Digital inputs are read as HIGH above about 2.5 V and LOW below it. The part then acts on them as described under Behaviour."
            },
            behavior = truth,
            formulas = listOf(expr),
            workedExample = if (isGate) {
                "Connect Logic Input switches to the inputs and a Logic Probe to Y. Flip the switches through every combination and check each row of the truth table."
            } else {
                "Drive the inputs with Logic Input switches, watch the outputs with Logic Probes or the oscilloscope, and compare what you see with the Behaviour above."
            },
            mistakes = if (isGate) {
                listOf("Leaving an input unconnected.", "Joining two gate outputs directly together.")
            } else {
                listOf("Leaving an input unconnected.", "Forgetting the supply and ground connections the part needs.")
            },
            tryExampleId = tryId
        )
    }

    val entries: List<ManualEntry> = listOf(
        ManualEntry("logic_in", "Logic Input", "Digital", "A toggle switch that gives a firm 0 V (LOW) or 5 V (HIGH) logic signal.", "Pin 0 (OUT): tap the part on the board to toggle it between 0 and 1.", "Drives its output firmly to 0 V or 5 V, so no pull-up or pull-down resistor is needed.", "Outputs 0 V when set to 0 and 5 V when set to 1.", listOf("LOW = 0 V", "HIGH = 5 V"), "Connect two Logic Inputs to an AND gate and test all four input combinations.", listOf("Forgetting the ground reference."), "full_adder"),
        ManualEntry("logic_out", "Logic Probe", "Digital", "A one-pin indicator that shows 0 or 1 according to the voltage on its pin.", "Pin 0 (IN): attach it to any logic node.", "Reads the pin without loading it and compares the voltage with 2.5 V.", "Shows 1 when the voltage is 2.5 V or more, and 0 otherwise.", listOf("State = 1 if V ≥ 2.5 V, else 0"), "Connect probes to Sum and Cout of a Full Adder to watch binary addition happen.", listOf("Using it on small analog signals below 2.5 V."), "full_adder"),

        gateManual("gate_not", "NOT Gate (Inverter)", "Gates", "Outputs the opposite of its single input.", "Y = ¬A", "A=0 gives Y=1; A=1 gives Y=0."),
        gateManual("gate_buf", "Buffer", "Gates", "Passes a logic signal through without inverting it, and strengthens it.", "Y = A", "A=0 gives Y=0; A=1 gives Y=1."),
        gateManual("schmitt_not", "Schmitt Inverter", "Gates", "An inverter with hysteresis, used to clean up noisy or slow edges.", "Y = ¬A (with hysteresis)", "Switches from HIGH to LOW and from LOW to HIGH at two different input thresholds."),
        gateManual("schmitt_nand", "Schmitt NAND", "Gates", "A 2-input NAND gate with hysteresis for noise immunity.", "Y = ¬(A · B)", "Goes LOW only when both inputs rise above the upper threshold."),
        gateManual("gate_and2", "AND Gate (2-in)", "Gates", "Outputs 1 only when both inputs are 1.", "Y = A · B", "00 gives 0, 01 gives 0, 10 gives 0, 11 gives 1."),
        gateManual("gate_or2", "OR Gate (2-in)", "Gates", "Outputs 1 when at least one input is 1.", "Y = A + B", "00 gives 0, 01 gives 1, 10 gives 1, 11 gives 1."),
        gateManual("gate_nand2", "NAND Gate (2-in)", "Gates", "A universal gate that outputs 0 only when both inputs are 1.", "Y = ¬(A · B)", "00 gives 1, 01 gives 1, 10 gives 1, 11 gives 0."),
        gateManual("gate_nor2", "NOR Gate (2-in)", "Gates", "A universal gate that outputs 1 only when both inputs are 0.", "Y = ¬(A + B)", "00 gives 1, 01 gives 0, 10 gives 0, 11 gives 0."),
        gateManual("gate_xor2", "XOR Gate (2-in)", "Gates", "Outputs 1 when the inputs differ. It is a binary sum without the carry.", "Y = A ⊕ B", "00 gives 0, 01 gives 1, 10 gives 1, 11 gives 0."),
        gateManual("gate_xnor2", "XNOR Gate (2-in)", "Gates", "Outputs 1 when the inputs match.", "Y = ¬(A ⊕ B)", "00 gives 1, 01 gives 0, 10 gives 0, 11 gives 1."),
        gateManual("gate_and4", "AND Gate (4-in)", "Gates", "Outputs 1 only when all four inputs A to D are 1.", "Y = A · B · C · D", "Any input at 0 forces the output LOW."),
        gateManual("gate_or4", "OR Gate (4-in)", "Gates", "Outputs 1 if any of the four inputs A to D is 1.", "Y = A + B + C + D", "The output is LOW only when all inputs are 0."),
        gateManual("gate_nand4", "NAND Gate (4-in)", "Gates", "Outputs 0 only when all four inputs A to D are 1.", "Y = ¬(A · B · C · D)", "Any input at 0 forces the output HIGH."),
        gateManual("gate_nor4", "NOR Gate (4-in)", "Gates", "Outputs 1 only when all four inputs A to D are 0.", "Y = ¬(A + B + C + D)", "Any input at 1 forces the output LOW."),

        gateManual("ff_d", "D Flip-Flop", "Digital", "A 1-bit memory that copies D to Q on the rising clock edge.", "Q(next) = D on ↑CLK", "Q holds its value between clock edges. Q' is the complement of Q.", "counter_7seg"),
        gateManual("ff_jk", "JK Flip-Flop", "Digital", "A clocked flip-flop that holds (J=K=0), resets (J=0, K=1), sets (J=1, K=0) or toggles (J=K=1).", "Q_next = J·Q' + K'·Q", "With J=K=1 the output toggles on every rising clock edge.", "counter_7seg"),
        gateManual("ff_t", "T Flip-Flop", "Digital", "A toggle flip-flop that divides the clock frequency by 2 while T=1.", "Q_next = T ⊕ Q", "Holds when T=0. Inverts Q on each rising clock edge when T=1.", "counter_7seg"),
        gateManual("latch_sr", "SR Latch", "Digital", "A 1-bit memory with a set input and a reset input.", "S=1 sets Q=1; R=1 resets Q=0", "Holds its previous value when S=R=0.", "full_adder"),
        gateManual("counter_4", "4-Bit Binary Counter", "Digital", "A synchronous binary counter. Q3 to Q0 count up from 0 to 15 on each rising CLK edge.", "Count = (Count + 1) mod 16", "RST=1 clears the output to 0000 straight away.", "counter_7seg"),
        gateManual("sipo_4", "SIPO 4-Bit Shift Register", "Digital", "A serial-in, parallel-out register. On each rising clock the DATA bit moves along Q0, Q1, Q2, Q3.", "Q[k+1] = Q[k], Q[0] = DATA", "Turns one serial wire into four parallel bits.", "counter_7seg"),
        gateManual("piso_4", "PISO 4-Bit Shift Register", "Digital", "A parallel-in, serial-out register. It loads D0 to D3 when LD=1 and shifts the bits out on each clock.", "OUT shifts D3..D0", "Turns four parallel bits into a serial stream.", "counter_7seg"),
        gateManual("mux_2", "2:1 Multiplexer", "Digital", "A selector that sends D0 (when SEL=0) or D1 (when SEL=1) to the output Y.", "Y = (¬SEL · D0) + (SEL · D1)", "Works like a switch controlled by a logic signal.", "full_adder"),
        gateManual("demux_2", "1:2 Demultiplexer", "Digital", "Sends the input IN to Y0 (when SEL=0) or to Y1 (when SEL=1).", "Y0 = ¬SEL · IN; Y1 = SEL · IN", "The output that is not selected stays LOW.", "full_adder"),
        gateManual("full_adder", "Full Adder", "Digital", "Adds three 1-bit inputs (A, B, Cin) and gives a Sum bit and a Carry-out (Cout).", "Sum = A ⊕ B ⊕ Cin; Cout = AB + Cin(A⊕B)", "The result of adding three bits is 0 to 3, written as Cout followed by Sum. It is the building block of binary adders.", "full_adder"),
        gateManual("bcd_7seg", "BCD to 7-Segment Decoder", "Digital", "Converts a 4-bit binary code D0 to D3 (0 to 9) into the segment lines a to g.", "Decodes 0000 to 1001 into the digits 0 to 9", "Connect its outputs to a 7-Segment Display.", "counter_7seg"),
        gateManual("seven_seg", "7-Segment Display", "Digital", "A numeric LED display. Each segment a to g lights when its pin is driven HIGH.", "7 segments (a to g) make the digits 0 to 9", "Lights straight from a decoder or from logic outputs.", "counter_7seg"),
        gateManual("fourteen_seg", "14-Segment Display", "Digital", "A display for letters, symbols and digits.", "14 segment pins (A to M)", "Each segment lights on its own when its pin is HIGH.", "counter_7seg"),
        gateManual("led_bar", "LED Bar Graph (8)", "Digital", "A row of 8 separate LEDs, handy for binary counters and level meters.", "Pins L0 to L7 light when driven HIGH", "Shows an 8-bit value at a glance.", "counter_7seg"),

        // Mixed-signal and linear ICs
        gateManual("adc_4", "4-Bit ADC", "ICs", "An analog-to-digital converter. It turns the input voltage VIN, measured against VREF, into a 4-bit code D0 to D3.", "Code = floor(15 × VIN / VREF)", "Turns a sensor voltage into a binary number.", "voltage_divider"),
        gateManual("dac_4", "4-Bit DAC", "ICs", "A digital-to-analog converter. It turns the 4-bit code D0 to D3 into a stepped voltage.", "VOUT = VREF × (code / 16)", "Gives 16 voltage steps from 0 up to 15/16 of VREF.", "voltage_divider"),
        gateManual("reg_7805", "7805 (+5 V Regulator)", "ICs", "A fixed linear regulator that gives a steady +5 V from a higher input voltage.", "V_out ≈ 5.0 V (when V_in ≥ 7 V)", "Pins: IN (0), GND (1), OUT (2).", "voltage_divider"),
        gateManual("reg_7812", "7812 (+12 V Regulator)", "ICs", "A fixed linear regulator that gives a steady +12 V.", "V_out ≈ 12.0 V (when V_in ≥ 14 V)", "Pins: IN (0), GND (1), OUT (2).", "voltage_divider"),
        gateManual("reg_78xx", "78xx Adjustable Reg", "ICs", "A positive linear regulator whose output voltage is set in the part's value.", "V_out = V_set (with dropout)", "Pins: IN (0), GND (1), OUT (2).", "voltage_divider"),
        gateManual("reg_ams1117", "AMS1117 LDO", "ICs", "A low-dropout linear regulator, +3.3 V by default. It needs less input headroom than a 78xx part.", "V_out = V_set (low dropout)", "A common supply IC for 3.3 V logic boards.", "voltage_divider"),
        gateManual("tl431", "TL431 Voltage Reference", "ICs", "A programmable precision shunt reference. It holds its REF pin at 2.5 V.", "V_ka = 2.5 × (1 + R1/R2)", "Pins: K (0), A (1), REF (2).", "zener_regulator"),
        gateManual("ad633", "AD633 Multiplier", "ICs", "A four-quadrant analog multiplier that computes W = (X1 − X2)(Y1 − Y2)/10 + Z.", "W = (ΔX × ΔY) / 10 + Z", "Used for AM modulation, squaring and frequency doubling.", "opamp_inverting"),
        gateManual("monostable", "Monostable One-Shot", "ICs", "Gives one pulse of fixed width pw each time TRG sees a rising edge.", "t_pulse = pw (s)", "Pins: TRG (0), Q (1), Q' (2).", "timer_555_astable"),
        gateManual("ic_4017", "CD4017 Decade Counter", "4000", "A counter with 10 outputs. Each clock pulse moves the single HIGH output from Q0 along to Q9.", "Only one Q output is HIGH at any count", "The classic LED chaser and sequencer chip.", "counter_7seg"),
        gateManual("ic_7485", "7485 Magnitude Comparator", "7400", "Compares two 4-bit numbers A3..A0 and B3..B0 and sets one of GT, EQ or LT.", "GT, EQ and LT are mutually exclusive", "Used for threshold alarms and sorting logic.", "full_adder"),
        gateManual("ic_4016", "CD4016 Analog Switch", "4000", "A two-way CMOS switch. It connects A and B when CTL is HIGH.", "Low R_on when CTL=1, open when CTL=0", "Passes analog signals under logic control.", "opamp_inverting"),
        gateManual("ic_4051", "CD4051 8:1 Analog MUX", "4000", "Connects one of 8 analog channels X0 to X7 to COM, chosen by the address bits A, B and C.", "COM connects to X[CBA] when EN=0", "Lets one ADC input read several signals.", "voltage_divider"),
        gateManual("ic_4052", "CD4052 Dual 4:1 MUX", "4000", "Two 4-channel analog switches controlled together by A, B and an active-low EN.", "COM X connects to X[BA], COM Y connects to Y[BA]", "Suited to stereo or differential signals.", "voltage_divider"),
        gateManual("ic_4053", "CD4053 Triple SPDT MUX", "4000", "Three separate 2:1 analog switches controlled by A, B and C, with an enable input EN.", "A, B and C each control their own switch", "A flexible analog signal router.", "voltage_divider"),
        gateManual("ic_7493", "7493 4-Bit Ripple Counter", "7400", "A TTL 4-bit binary counter. Q0 to Q3 count up on clock edges.", "Counts 0 to 15; RST clears it to 0", "Pair it with a BCD decoder and a 7-segment display.", "counter_7seg"),
        gateManual("ic_4511", "CD4511 BCD-to-7-Segment", "4000", "A CMOS decoder and driver that turns a BCD code into 7-segment signals for the digits 0 to 9.", "Decodes D0..D3 into a to g", "Connect it straight to a 7-segment display.", "counter_7seg"),

        // 7400 TTL family
        gateManual("ic_7401", "7401 NAND (open collector)", "7400", "A 2-input open-collector NAND gate from the 7400 series.", "Y = ¬(A · B)", "00 gives 1, 01 gives 1, 10 gives 1, 11 gives 0."),
        gateManual("ic_7402", "7402 NOR", "7400", "A 2-input NOR gate from the 7400 series.", "Y = ¬(A + B)", "00 gives 1, 01 gives 0, 10 gives 0, 11 gives 0."),
        gateManual("ic_7404", "7404 Hex Inverter", "7400", "An inverter from the 7400 series.", "Y = ¬A", "0 gives 1 and 1 gives 0."),
        gateManual("ic_7408", "7408 AND", "7400", "A 2-input AND gate from the 7400 series.", "Y = A · B", "11 gives 1, everything else gives 0."),
        gateManual("ic_7409", "7409 AND (open collector)", "7400", "A 2-input open-collector AND gate from the 7400 series.", "Y = A · B", "11 gives 1, everything else gives 0."),
        gateManual("ic_7410", "7410 3-in NAND", "7400", "A 3-input NAND gate from the 7400 series.", "Y = ¬(A · B · C)", "111 gives 0, everything else gives 1."),
        gateManual("ic_7411", "7411 3-in AND", "7400", "A 3-input AND gate from the 7400 series.", "Y = A · B · C", "111 gives 1, everything else gives 0."),
        gateManual("ic_7414", "7414 Schmitt NOT", "7400", "A Schmitt-trigger inverter from the 7400 series, for clean edges from noisy signals.", "Y = ¬A", "Switches at two different input thresholds."),
        gateManual("ic_7420", "7420 4-in NAND", "7400", "A 4-input NAND gate from the 7400 series.", "Y = ¬(A·B·C·D)", "1111 gives 0, everything else gives 1."),
        gateManual("ic_7421", "7421 4-in AND", "7400", "A 4-input AND gate from the 7400 series.", "Y = A·B·C·D", "1111 gives 1, everything else gives 0."),
        gateManual("ic_7424", "7424 Schmitt NAND", "7400", "A 2-input Schmitt-trigger NAND gate from the 7400 series.", "Y = ¬(A · B)", "A NAND gate with hysteresis."),
        gateManual("ic_7427", "7427 3-in NOR", "7400", "A 3-input NOR gate from the 7400 series.", "Y = ¬(A + B + C)", "000 gives 1, everything else gives 0."),
        gateManual("ic_7432", "7432 OR", "7400", "A 2-input OR gate from the 7400 series.", "Y = A + B", "00 gives 0, everything else gives 1."),
        gateManual("ic_7440", "7440 NAND Buffer", "7400", "A 2-input NAND gate with a strong output, from the 7400 series.", "Y = ¬(A · B)", "11 gives 0, everything else gives 1."),
        gateManual("ic_7486", "7486 XOR", "7400", "A 2-input exclusive-OR gate from the 7400 series.", "Y = A ⊕ B", "01 and 10 give 1, everything else gives 0."),

        // 4000 CMOS family
        gateManual("ic_4001", "CD4001 NOR", "4000", "A 2-input CMOS NOR gate from the 4000 series.", "Y = ¬(A + B)", "00 gives 1, everything else gives 0."),
        gateManual("ic_4002", "CD4002 4-in NOR", "4000", "A 4-input CMOS NOR gate from the 4000 series.", "Y = ¬(A+B+C+D)", "0000 gives 1, everything else gives 0."),
        gateManual("ic_4011", "CD4011 NAND", "4000", "A 2-input CMOS NAND gate from the 4000 series.", "Y = ¬(A · B)", "11 gives 0, everything else gives 1."),
        gateManual("ic_4012", "CD4012 4-in NAND", "4000", "A 4-input CMOS NAND gate from the 4000 series.", "Y = ¬(A·B·C·D)", "1111 gives 0, everything else gives 1."),
        gateManual("ic_4013", "CD4013 D Flip-Flop", "4000", "A CMOS D flip-flop that copies D to Q on the rising clock edge.", "Q_next = D on ↑CLK", "Stores D on each rising edge.", "counter_7seg"),
        gateManual("ic_4025", "CD4025 3-in NOR", "4000", "A 3-input CMOS NOR gate from the 4000 series.", "Y = ¬(A+B+C)", "000 gives 1, everything else gives 0."),
        gateManual("ic_4030", "CD4030 XOR", "4000", "A 2-input CMOS XOR gate from the 4000 series.", "Y = A ⊕ B", "Outputs 1 when the inputs differ."),
        gateManual("ic_4043", "CD4043 SR Latch", "4000", "A CMOS SR latch with active-high inputs.", "S sets Q=1; R clears Q=0", "Holds its last state when S=R=0."),
        gateManual("ic_4071", "CD4071 OR", "4000", "A 2-input CMOS OR gate from the 4000 series.", "Y = A + B", "00 gives 0, everything else gives 1."),
        gateManual("ic_4072", "CD4072 4-in OR", "4000", "A 4-input CMOS OR gate from the 4000 series.", "Y = A+B+C+D", "0000 gives 0, everything else gives 1."),
        gateManual("ic_4081", "CD4081 AND", "4000", "A 2-input CMOS AND gate from the 4000 series.", "Y = A · B", "11 gives 1, everything else gives 0."),
        gateManual("ic_4093", "CD4093 Schmitt NAND", "4000", "A 2-input CMOS Schmitt-trigger NAND gate from the 4000 series.", "Y = ¬(A · B)", "A NAND gate that ignores noise on its inputs.")
    )
}
