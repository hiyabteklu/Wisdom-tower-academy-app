package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Digital logic gates, sequential blocks, displays, 7400/4000 ICs, and mixed-signal ICs. */
object ManualDigitalAndIcs {
    private fun gateManual(
        type: String,
        title: String,
        family: String,
        def: String,
        expr: String,
        truth: String,
        tryId: String? = "full_adder"
    ) = ManualEntry(
        partType = type,
        title = title,
        family = family,
        definition = def,
        pinsSummary = "Inputs on the left (A, B, ...), output Y on the right. Logic HIGH = 5 V, LOW = 0 V.",
        principle = "Compares each input against digital threshold (~2.5 V) and drives Y cleanly to 5 V or 0 V.",
        behavior = truth,
        formulas = listOf(expr),
        workedExample = "Tie Logic Input switches to inputs and a Logic Probe to Y; flip inputs to verify every row of the truth table.",
        mistakes = listOf("Leaving digital inputs unconnected.", "Connecting two gate outputs directly together."),
        tryExampleId = tryId
    )

    val entries: List<ManualEntry> = listOf(
        ManualEntry("logic_in", "Logic Input", "Digital", "Interactive toggle switch driving a clean 0 V (LOW) or 5 V (HIGH) digital signal.", "Pin 0 (OUT): tap directly on the board to toggle 0/1.", "Stiff push-pull source that overrides weak pulls cleanly.", "Outputs 0 V when 0, 5 V when 1.", listOf("LOW = 0 V", "HIGH = 5 V"), "Connect two Logic Inputs to an AND gate to test all 4 input combinations.", listOf("Forgetting a ground reference."), "full_adder"),
        ManualEntry("logic_out", "Logic Probe", "Digital", "Single-pin digital indicator showing 0 or 1 live based on threshold voltage.", "Pin 0 (IN): attach to any logic node.", "High-impedance detector comparing V_in against 2.5 V.", "Displays crisp 1 / 0 state directly on the canvas.", listOf("State = 1 if V ≥ 2.5 V else 0"), "Attaching probes to Sum and Cout of a Full Adder shows live binary arithmetic.", listOf("Using on small analog signals below 2.5 V."), "full_adder"),

        gateManual("gate_not", "NOT Gate (Inverter)", "Gates", "Outputs the logical opposite of its single input.", "Y = ¬A", "A=0 → Y=1; A=1 → Y=0."),
        gateManual("gate_buf", "Buffer", "Gates", "Strengthens a logic signal without inverting it.", "Y = A", "A=0 → Y=0; A=1 → Y=1."),
        gateManual("schmitt_not", "Schmitt Inverter", "Gates", "Inverter with input hysteresis to clean up noisy or slow edges.", "Y = ¬A (with hysteresis)", "Switches HIGH→LOW and LOW→HIGH at distinct thresholds."),
        gateManual("schmitt_nand", "Schmitt NAND", "Gates", "2-input NAND gate with hysteresis thresholds for noise immunity.", "Y = ¬(A · B)", "Goes LOW only when both inputs exceed upper threshold."),
        gateManual("gate_and2", "AND Gate (2-in)", "Gates", "Outputs 1 only when BOTH inputs are 1.", "Y = A · B", "00→0, 01→0, 10→0, 11→1."),
        gateManual("gate_or2", "OR Gate (2-in)", "Gates", "Outputs 1 when AT LEAST ONE input is 1.", "Y = A + B", "00→0, 01→1, 10→1, 11→1."),
        gateManual("gate_nand2", "NAND Gate (2-in)", "Gates", "Universal gate: outputs 0 only when both inputs are 1.", "Y = ¬(A · B)", "00→1, 01→1, 10→1, 11→0."),
        gateManual("gate_nor2", "NOR Gate (2-in)", "Gates", "Universal gate: outputs 1 only when both inputs are 0.", "Y = ¬(A + B)", "00→1, 01→0, 10→0, 11→0."),
        gateManual("gate_xor2", "XOR Gate (2-in)", "Gates", "Outputs 1 when inputs DIFFER (binary sum without carry).", "Y = A ⊕ B", "00→0, 01→1, 10→1, 11→0."),
        gateManual("gate_xnor2", "XNOR Gate (2-in)", "Gates", "Equivalence gate: outputs 1 when inputs MATCH.", "Y = ¬(A ⊕ B)", "00→1, 01→0, 10→0, 11→1."),
        gateManual("gate_and4", "AND Gate (4-in)", "Gates", "Outputs 1 only when all four inputs A–D are 1.", "Y = A · B · C · D", "Any 0 forces output LOW."),
        gateManual("gate_or4", "OR Gate (4-in)", "Gates", "Outputs 1 if any of the four inputs A–D is 1.", "Y = A + B + C + D", "All 0 gives output LOW."),
        gateManual("gate_nand4", "NAND Gate (4-in)", "Gates", "Outputs 0 only when all four inputs A–D are 1.", "Y = ¬(A · B · C · D)", "Any 0 forces output HIGH."),
        gateManual("gate_nor4", "NOR Gate (4-in)", "Gates", "Outputs 1 only when all four inputs A–D are 0.", "Y = ¬(A + B + C + D)", "Any 1 forces output LOW."),

        gateManual("ff_d", "D Flip-Flop", "Digital", "Edge-triggered 1-bit memory latching D onto Q on the rising clock edge.", "Q(next) = D on ↑CLK", "Stores data cleanly between clock edges; Q' is complement of Q.", "counter_7seg"),
        gateManual("ff_jk", "JK Flip-Flop", "Digital", "Universal clocked flip-flop supporting hold (00), reset (01), set (10), and toggle (11).", "Q_next = J·Q' + K'·Q", "Toggles cleanly when J=K=1 on each rising edge.", "counter_7seg"),
        gateManual("ff_t", "T Flip-Flop", "Digital", "Toggle flip-flop dividing clock frequency by 2 whenever T = 1.", "Q_next = T ⊕ Q", "Hold when T=0; invert Q on ↑CLK when T=1.", "counter_7seg"),
        gateManual("latch_sr", "SR Latch", "Digital", "Level-sensitive 1-bit set/reset memory element.", "S=1 sets Q=1; R=1 resets Q=0", "Holds previous bit when S=R=0.", "full_adder"),
        gateManual("counter_4", "4-Bit Binary Counter", "Digital", "Synchronous binary counter incrementing Q3..Q0 from 0 to 15 on each rising CLK edge.", "Count = (Count + 1) mod 16", "RST=1 clears output back to 0000 immediately.", "counter_7seg"),
        gateManual("sipo_4", "SIPO 4-Bit Shift Register", "Digital", "Serial-In Parallel-Out register shifting DATA through Q0→Q1→Q2→Q3 on each rising clock.", "Q[k+1] = Q[k], Q[0] = DATA", "Turns a single serial wire into 4 parallel bits.", "counter_7seg"),
        gateManual("piso_4", "PISO 4-Bit Shift Register", "Digital", "Parallel-In Serial-Out register loading D0..D3 when LD=1 and shifting bits out on CLK.", "OUT shifts D3..D0", "Converts parallel bus bits into a serial stream.", "counter_7seg"),
        gateManual("mux_2", "2:1 Multiplexer", "Digital", "Digital selector routing D0 (when SEL=0) or D1 (when SEL=1) to output Y.", "Y = (¬SEL · D0) + (SEL · D1)", "Acts like a digitally controlled SPDT switch.", "full_adder"),
        gateManual("demux_2", "1:2 Demultiplexer", "Digital", "Routes input IN to Y0 (SEL=0) or Y1 (SEL=1).", "Y0 = ¬SEL · IN; Y1 = SEL · IN", "Unselected output stays LOW.", "full_adder"),
        gateManual("full_adder", "Full Adder", "Digital", "Adds three 1-bit inputs (A, B, Cin) producing Sum and Carry-out (Cout).", "Sum = A ⊕ B ⊕ Cin; Cout = AB + Cin(A⊕B)", "Core building block of binary ALUs (0..3 output range).", "full_adder"),
        gateManual("bcd_7seg", "BCD to 7-Seg Decoder", "Digital", "Converts 4-bit binary code D0..D3 (0–9) into segment lines a–g for a 7-segment display.", "Decodes 0000–1001 to digits 0–9", "Connect directly to a 7-Segment Display.", "counter_7seg"),
        gateManual("seven_seg", "7-Segment Display", "Digital", "Numeric LED display lighting segments a–g when driven HIGH.", "7 segments (a–g) form digits 0–9", "Lights immediately from decoder or logic outputs.", "counter_7seg"),
        gateManual("fourteen_seg", "14-Segment Display", "Digital", "Alphanumeric display supporting letters, symbols, and digits.", "14 segment pins (A–M)", "Each segment illuminates independently when HIGH.", "counter_7seg"),
        gateManual("led_bar", "LED Bar Graph (8)", "Digital", "Row of 8 independent LED indicators for binary counters and level meters.", "Pins L0–L7 illuminate when driven HIGH", "Visualizes 8-bit states at a glance.", "counter_7seg"),

        // Mixed-signal & Linear/Logic ICs
        gateManual("adc_4", "4-Bit ADC", "ICs", "Analog-to-Digital Converter quantizing VIN relative to VREF into binary D0..D3.", "Code = floor(15 × VIN / VREF)", "Converts analog sensors into digital bytes.", "voltage_divider"),
        gateManual("dac_4", "4-Bit DAC", "ICs", "Digital-to-Analog Converter turning D0..D3 into stepped analog voltage.", "VOUT = VREF × (code / 16)", "Produces 16 discrete voltage steps from 0 to 15/16 VREF.", "voltage_divider"),
        gateManual("reg_7805", "7805 (+5 V Regulator)", "ICs", "Fixed linear voltage regulator outputting a steady +5.0 V from a higher input.", "V_out ≈ 5.0 V (when V_in ≥ 7 V)", "Pins: IN(0), GND(1), OUT(2).", "voltage_divider"),
        gateManual("reg_7812", "7812 (+12 V Regulator)", "ICs", "Fixed linear voltage regulator outputting a steady +12.0 V.", "V_out ≈ 12.0 V (when V_in ≥ 14 V)", "Pins: IN(0), GND(1), OUT(2).", "voltage_divider"),
        gateManual("reg_78xx", "78xx Adjustable Reg", "ICs", "Linear positive regulator configured via its output voltage parameter.", "V_out = V_set (with dropout)", "Pins: IN(0), GND(1), OUT(2).", "voltage_divider"),
        gateManual("reg_ams1117", "AMS1117 LDO", "ICs", "Low-dropout linear regulator (default +3.3 V) needing less headroom than 78xx parts.", "V_out = V_set (low dropout)", "Common power rail IC for 3.3 V logic boards.", "voltage_divider"),
        gateManual("tl431", "TL431 Voltage Ref", "ICs", "Programmable precision shunt reference holding REF at 2.5 V.", "V_ka = 2.5 × (1 + R1/R2)", "Pins: K(0), A(1), REF(2).", "zener_regulator"),
        gateManual("ad633", "AD633 Multiplier", "ICs", "Four-quadrant analog multiplier computing W = (X1−X2)(Y1−Y2)/10 + Z.", "W = (ΔX × ΔY) / 10 + Z", "Creates AM modulation, squaring, and frequency doubling.", "opamp_inverting"),
        gateManual("monostable", "Monostable One-Shot", "ICs", "Outputs one fixed-width pulse of length pw whenever TRG fires rising edge.", "t_pulse = pw (s)", "Pins: TRG(0), Q(1), Q'(2).", "timer_555_astable"),
        gateManual("ic_4017", "CD4017 Decade Counter", "4000", "Johnson 10-output sequencer stepping Q0→Q9 one HIGH pin at a time per clock pulse.", "Only one Q output HIGH at any count", "Classic LED chaser & sequencer IC.", "counter_7seg"),
        gateManual("ic_7485", "7485 Magnitude Comparator", "7400", "Compares two 4-bit numbers A3..A0 and B3..B0 asserting GT, EQ, or LT.", "GT/EQ/LT mutually exclusive", "Builds threshold alarms and sorting logic.", "full_adder"),
        gateManual("ic_4016", "CD4016 Analog Switch", "4000", "Bidirectional CMOS transmission gate closing A↔B when CTL is HIGH.", "R_on ≈ low (CTL=1), open (CTL=0)", "Routes analog waveforms digitally.", "opamp_inverting"),
        gateManual("ic_4051", "CD4051 8:1 Analog MUX", "4000", "Selects one of 8 analog channels X0–X7 onto COM using A, B, C address bits.", "COM ↔ X[CBA] when EN=0", "Expands ADC channels cleanly.", "voltage_divider"),
        gateManual("ic_4052", "CD4052 Dual 4:1 MUX", "4000", "Simultaneous dual 4-channel analog switch bank controlled by A, B and active-low EN.", "COM X ↔ X[BA], COM Y ↔ Y[BA]", "Ideal for stereo/differential routing.", "voltage_divider"),
        gateManual("ic_4053", "CD4053 Triple SPDT MUX", "4000", "Three independent 2:1 analog switches controlled by A, B, C and EN.", "Independent A/B/C control", "Versatile analog signal router.", "voltage_divider"),
        gateManual("ic_7493", "7493 4-Bit Ripple Counter", "7400", "Classic TTL 4-bit binary counter advancing Q0..Q3 on clock edges.", "Counts 0–15; RST clears to 0", "Pair with BCD decoder and 7-segment display.", "counter_7seg"),
        gateManual("ic_4511", "CD4511 BCD-to-7-Seg", "4000", "CMOS BCD-to-7-segment decoder/driver for digits 0–9.", "Decodes D0..D3 to a–g", "Connect directly to 7-segment display.", "counter_7seg"),

        // 7400 TTL family
        gateManual("ic_7401", "7401 NAND (OC)", "7400", "7400-series 2-input open-collector NAND gate.", "Y = ¬(A · B)", "00→1, 01→1, 10→1, 11→0."),
        gateManual("ic_7402", "7402 NOR", "7400", "7400-series 2-input NOR gate.", "Y = ¬(A + B)", "00→1, 01→0, 10→0, 11→0."),
        gateManual("ic_7404", "7404 Hex Inverter", "7400", "7400-series single-input logic inverter.", "Y = ¬A", "0→1, 1→0."),
        gateManual("ic_7408", "7408 AND", "7400", "7400-series 2-input AND gate.", "Y = A · B", "11→1, else 0."),
        gateManual("ic_7409", "7409 AND (OC)", "7400", "7400-series 2-input open-collector AND gate.", "Y = A · B", "11→1, else 0."),
        gateManual("ic_7410", "7410 3-in NAND", "7400", "7400-series 3-input NAND gate.", "Y = ¬(A · B · C)", "111→0, else 1."),
        gateManual("ic_7411", "7411 3-in AND", "7400", "7400-series 3-input AND gate.", "Y = A · B · C", "111→1, else 0."),
        gateManual("ic_7414", "7414 Schmitt NOT", "7400", "7400-series Schmitt-trigger inverter for noise-free edges.", "Y = ¬A", "Hysteretic switching thresholds."),
        gateManual("ic_7420", "7420 4-in NAND", "7400", "7400-series 4-input NAND gate.", "Y = ¬(A·B·C·D)", "1111→0, else 1."),
        gateManual("ic_7421", "7421 4-in AND", "7400", "7400-series 4-input AND gate.", "Y = A·B·C·D", "1111→1, else 0."),
        gateManual("ic_7424", "7424 Schmitt NAND", "7400", "7400-series 2-input Schmitt-trigger NAND gate.", "Y = ¬(A · B)", "Hysteretic 2-input NAND."),
        gateManual("ic_7427", "7427 3-in NOR", "7400", "7400-series 3-input NOR gate.", "Y = ¬(A + B + C)", "000→1, else 0."),
        gateManual("ic_7432", "7432 OR", "7400", "7400-series 2-input OR gate.", "Y = A + B", "00→0, else 1."),
        gateManual("ic_7440", "7440 NAND Buffer", "7400", "7400-series 2-input buffered NAND gate.", "Y = ¬(A · B)", "11→0, else 1."),
        gateManual("ic_7486", "7486 XOR", "7400", "7400-series 2-input Exclusive-OR gate.", "Y = A ⊕ B", "01→1, 10→1, else 0."),

        // 4000 CMOS family
        gateManual("ic_4001", "CD4001 NOR", "4000", "4000-series CMOS 2-input NOR gate.", "Y = ¬(A + B)", "00→1, else 0."),
        gateManual("ic_4002", "CD4002 4-in NOR", "4000", "4000-series CMOS 4-input NOR gate.", "Y = ¬(A+B+C+D)", "0000→1, else 0."),
        gateManual("ic_4011", "CD4011 NAND", "4000", "4000-series CMOS 2-input NAND gate.", "Y = ¬(A · B)", "11→0, else 1."),
        gateManual("ic_4012", "CD4012 4-in NAND", "4000", "4000-series CMOS 4-input NAND gate.", "Y = ¬(A·B·C·D)", "1111→0, else 1."),
        gateManual("ic_4013", "CD4013 D Flip-Flop", "4000", "4000-series CMOS rising-edge D flip-flop.", "Q_next = D on ↑CLK", "Stores D on rising edge.", "counter_7seg"),
        gateManual("ic_4025", "CD4025 3-in NOR", "4000", "4000-series CMOS 3-input NOR gate.", "Y = ¬(A+B+C)", "000→1, else 0."),
        gateManual("ic_4030", "CD4030 XOR", "4000", "4000-series CMOS 2-input XOR gate.", "Y = A ⊕ B", "Outputs 1 when inputs differ."),
        gateManual("ic_4043", "CD4043 SR Latch", "4000", "4000-series CMOS active-high SR latch.", "S sets Q=1; R clears Q=0", "Holds last state when S=R=0."),
        gateManual("ic_4071", "CD4071 OR", "4000", "4000-series CMOS 2-input OR gate.", "Y = A + B", "00→0, else 1."),
        gateManual("ic_4072", "CD4072 4-in OR", "4000", "4000-series CMOS 4-input OR gate.", "Y = A+B+C+D", "0000→0, else 1."),
        gateManual("ic_4081", "CD4081 AND", "4000", "4000-series CMOS 2-input AND gate.", "Y = A · B", "11→1, else 0."),
        gateManual("ic_4093", "CD4093 Schmitt NAND", "4000", "4000-series CMOS 2-input Schmitt-trigger NAND gate.", "Y = ¬(A · B)", "Noise-immune NAND gate.")
    )
}
