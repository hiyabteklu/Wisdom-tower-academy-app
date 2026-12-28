package com.wisdomtower.academy.data.lab.manual

/**
 * Student-facing manuals for the exact virtual bench instruments.
 * Callout numbers follow the visible instrument layout; they describe controls,
 * not hidden implementation details.
 */
object ManualInstruments {
    val all: List<InstrumentManual> = listOf(
        InstrumentManual(
            id = "inst_scope",
            kind = InstrumentKind.OSCILLOSCOPE,
            title = "Digital Storage Oscilloscope",
            summary = "A four-input instrument that plots electrical voltage against time so you can inspect waveform shape, amplitude, period, frequency and changes in a signal.",
            setup = "Open the oscilloscope above the circuit. Tap the wire or component pin you want to observe to attach a probe. Choose CH1, CH2, CH3 or CH4 as the input. The channel socket colours identify the matching traces. A signal needs a suitable circuit reference; an unconnected or floating point may not produce a meaningful trace.",
            steps = listOf(
                "Connect a channel probe to the signal point. Use the same channel number when selecting the trace on the instrument.",
                "Select CH1 or CH2 with its round channel key. CH1 and CH2 can be selected with these keys. The four input sockets are available, while the displayed channel controls adjust CH1 and CH2.",
                "Turn that channel's VOLTS/DIV knob until the waveform fits vertically. A smaller volts-per-division value makes the trace taller; a larger value makes it shorter.",
                "Turn SEC/DIV to set the time represented by one horizontal grid division. Choose a scale that shows one or several complete cycles.",
                "Use VERTICAL POSITION to move the trace up or down, and HORIZONTAL POSITION to move the time window backwards or forwards.",
                "Set the trigger source to the channel carrying the signal. Adjust TRIGGER LEVEL to a voltage crossed by the waveform, then choose RISE or FALL for the crossing direction.",
                "Use AUTO for a continuously displayed repeating signal. Use SINGLE to arm one capture. RUN/STOP freezes or resumes the display; freezing the scope does not stop the circuit.",
                "Read the measurement table below the trace. Compare the displayed maximum, minimum, peak-to-peak, RMS, average and frequency with measurements made from the grid."
            ),
            callouts = listOf(
                ManualCallout(1, 0.32f, 0.34f, "Waveform screen", "The gridded display occupies the left side. Voltage is read vertically and time horizontally. The centre horizontal reference is the zero level for a centred trace. Count divisions between the waveform points you want to measure."),
                ManualCallout(2, 0.82f, 0.22f, "Menu keys", "CURSORS shows measurement crosshairs. ACQUIRE cycles the acquisition/trigger mode. SAVE freezes the current display; it does not save an image file. Use RUN/STOP for the same display-freeze function. DEFAULT restores the normal scale and position. MEASURE shows or hides the measurement table. The channel-coupling key cycles the active channel's coupling. UTILITY opens instrument settings and HELP opens the on-screen guide."),
                ManualCallout(3, 0.72f, 0.39f, "Vertical POSITION", "The VERTICAL POSITION knob moves the active trace up or down. It changes where zero appears on the screen, not the volts-per-division scale."),
                ManualCallout(4, 0.82f, 0.39f, "Horizontal POSITION", "The HORIZONTAL POSITION knob pans the viewed time window backwards, without changing SEC/DIV. It does not change the time-per-division setting."),
                ManualCallout(5, 0.92f, 0.39f, "Trigger LEVEL", "The TRIGGER LEVEL knob sets the voltage threshold used to anchor the trace. Place the level between the waveform's minimum and maximum so the selected edge crosses it."),
                ManualCallout(6, 0.72f, 0.59f, "CH1 and CH2 selectors", "The two round channel keys select the active trace. CH1 is orange and CH2 is blue. The active channel is the one affected by vertical position and its VOLTS/DIV control."),
                ManualCallout(7, 0.72f, 0.79f, "CH1, CH2 and trigger-source knobs", "The left lower knob changes CH1 volts per division; the middle lower knob changes CH2 volts per division. The right lower knob cycles the trigger source between CH1, CH2, CH3 and CH4. The printed labels below identify each control."),
                ManualCallout(10, 0.92f, 0.61f, "SEC/DIV time-base knob", "The knob beneath the TRIGGER LEVEL control changes the time represented by each horizontal division. Turning it changes how much of the signal's history fits on the screen; it does not change the signal frequency."),
                ManualCallout(8, 0.82f, 0.91f, "Capture and edge keys", "SINGLE arms one triggered capture. AUTO returns to automatic triggering and automatically scales the display. RUN/STOP freezes or resumes the trace. RISE/FALL changes whether the trigger responds to a rising or falling edge."),
                ManualCallout(9, 0.36f, 0.91f, "CH1–CH4 input sockets", "The four colour-coded sockets at the lower edge are the probe inputs. Connect the probe to the channel you intend to display. The channel number and colour correspond to the trace. Do not connect a probe reference to an arbitrary live point.")
            ),
            formulas = listOf(
                "\$\$V_{\\mathrm{pp}}=V_{\\max}-V_{\\min}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}\\quad(\\text{sine wave})\$\$",
                "\$\$T=(\\text{horizontal divisions})\\times(\\text{s/div})\$\$",
                "\$\$f=\\frac{1}{T}\$\$",
                "\$\$V_{\\mathrm{pp}}=(\\text{vertical divisions})\\times(\\text{V/div})\$\$"
            ),
            workedExample = "A sine trace spans 3 vertical divisions at 2 V/div. Its peak-to-peak voltage is 3 × 2 = 6 V, so its peak voltage is 3 V and its RMS voltage is 3/√2 ≈ 2.12 V. If one cycle spans 4 horizontal divisions at 0.5 ms/div, the period is 2 ms and the frequency is 1/0.002 = 500 Hz.",
            mistakes = listOf(
                "Reading one side of the centre line as peak-to-peak voltage. Peak-to-peak is measured from the highest crest to the lowest trough.",
                "Changing vertical position and assuming the signal amplitude changed. Position only moves the trace.",
                "Choosing a trigger level outside the signal range. Put the threshold between the minimum and maximum.",
                "Using SINGLE and expecting repeated updates. SINGLE waits for one capture; use AUTO for a repeating display.",
                "Assuming RUN/STOP pauses the circuit. It freezes the display only."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_sine_reading",
            kind = InstrumentKind.SINE_READING,
            title = "Reading a Sine Wave",
            summary = "A guided measurement exercise that connects the oscilloscope grid to peak voltage, peak-to-peak voltage, RMS voltage, period and frequency.",
            setup = "Use a grounded AC source set to a 2 V peak sine wave at 1 kHz and observe the source-side node of a 1 kΩ resistor. In this lab, source amplitude is the peak value unless a control explicitly says otherwise.",
            steps = listOf(
                "Place the circuit reference at the intended return node and connect the source and resistor into a complete circuit.",
                "Attach CH1 to the node carrying the sine wave and select CH1 on the oscilloscope.",
                "Set the vertical scale to 2 V/div and the horizontal scale to 500 µs/div. Centre the trace so the zero reference is easy to identify.",
                "Measure vertically from the centre line to the positive crest. One division at 2 V/div represents 2 V peak.",
                "Measure from the positive crest to the negative trough. The full height is two divisions, so Vpp = 2 × 2 = 4 V.",
                "Measure horizontally between two successive positive crests. Two divisions at 500 µs/div give a period of 1 ms.",
                "Calculate frequency using f = 1/T. A period of 0.001 s gives 1000 Hz, or 1 kHz.",
                "Calculate RMS voltage for a sine wave: 2/√2 ≈ 1.414 V. The average over a complete cycle is zero when there is no DC offset."
            ),
            callouts = listOf(
                ManualCallout(1, 0.25f, 0.22f, "Positive peak", "The crest is 1 division above the zero line. At 2 V/div, the positive peak is +2 V."),
                ManualCallout(2, 0.25f, 0.56f, "Negative peak", "The trough is 1 division below zero, or −2 V. The distance from trough to crest is 2 divisions, equal to 4 V peak-to-peak."),
                ManualCallout(3, 0.45f, 0.40f, "One complete period", "Measure between equivalent points on adjacent cycles, such as crest to crest. Two divisions × 500 µs/div = 1 ms.")
            ),
            formulas = listOf(
                "\$\$V_{\\mathrm{pp}}=2V_{\\mathrm{pk}}=4.00\\,\\mathrm{V}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}=1.414\\,\\mathrm{V}\$\$",
                "\$\$T=2(500\\,\\mu\\mathrm{s})=1.00\\,\\mathrm{ms}\$\$",
                "\$\$f=\\frac{1}{0.001\\,\\mathrm{s}}=1.00\\,\\mathrm{kHz}\$\$",
                "\$\$V_{\\mathrm{avg}}=0\\,\\mathrm{V}\\quad(\\text{complete cycle, zero offset})\$\$"
            ),
            workedExample = "If the same signal spans 3 divisions at 1 V/div, Vpp = 3 V and Vpk = 1.5 V. Its sine-wave RMS value is 1.5/√2 ≈ 1.06 V. If the period is 4 divisions at 250 µs/div, T = 1 ms and f = 1 kHz.",
            mistakes = listOf(
                "Confusing peak voltage with peak-to-peak voltage. For a centred sine wave, Vpp is twice Vpk.",
                "Using Vpp in the RMS formula that expects Vpk. Convert Vpp to Vpk first.",
                "Measuring the width from a crest to the next trough. That is half a period, not a complete period.",
                "Forgetting the scale. A division count has no voltage or time meaning until it is multiplied by the displayed scale."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_fgen",
            kind = InstrumentKind.FUNCTION_GENERATOR,
            title = "Function Generator",
            summary = "A controllable signal source for producing periodic waveforms with adjustable frequency, amplitude, offset and duty ratio.",
            setup = "Connect OUTPUT 50Ω to the circuit input and use the circuit's intended return connection. The generator's output lamp indicates whether the output is enabled. The live strip below the panel reports the selected frequency, period, amplitude and waveform.",
            steps = listOf(
                "Choose the required frequency decade using one of the RANGE keys: 1, 10, 100, 1k, 10k, 100k or 1M. Each RANGE key sets the frequency to the labelled value. The LOW–HIGH slider then adjusts continuously from that value towards the top of the selected decade.",
                "Use the large FREQUENCY knob for coarse changes. Each clockwise step increases the value by about ten percent; an anticlockwise step decreases it by the reciprocal factor.",
                "Use the FINE knob for smaller changes, or move the LOW–HIGH slider for continuous adjustment inside the selected decade.",
                "Select SINE, SQUARE, TRIANGLE or SAWTOOTH in the FUNCTION row. The highlighted waveform key is the active shape.",
                "Adjust AMPLITUDE with the right large knob. The live strip displays ordinary waveform amplitude as peak-to-peak: the displayed value is twice the peak setting used by the source.",
                "Use −20 dB or −40 dB to reduce the output level. The attenuation keys reduce amplitude; they do not change frequency.",
                "For non-pulse waveforms, use DC OFFSET to move the waveform's centre above or below zero. For square or pulse waveforms, use SYMMETRY to change the duty ratio.",
                "Press POWER ON/OFF to enable or disable the signal. Confirm the output lamp and live strip before diagnosing the circuit."
            ),
            callouts = listOf(
                ManualCallout(1, 0.23f, 0.29f, "Frequency display", "The large digital window shows the selected frequency. The unit label at the right changes between Hz and kHz. Read the unit as part of the number."),
                ManualCallout(2, 0.72f, 0.25f, "Range keys", "The seven keys set the frequency to 1 Hz, 10 Hz, 100 Hz, 1 kHz, 10 kHz, 100 kHz or 1 MHz. The LOW–HIGH slider then tunes within the selected decade."),
                ManualCallout(3, 0.10f, 0.58f, "FREQUENCY knob", "The left large knob makes coarse frequency changes. A clockwise step multiplies frequency by 1.1; an anticlockwise step divides it by 1.1."),
                ManualCallout(4, 0.23f, 0.58f, "FINE knob", "The middle large knob makes smaller frequency changes, multiplying or dividing the frequency by 1.01 per step. Use it for accurate adjustment after choosing the range."),
                ManualCallout(5, 0.37f, 0.58f, "AMPLITUDE knob", "The right large knob multiplies or divides the source peak amplitude by 1.15 per step. It changes amplitude, not frequency."),
                ManualCallout(6, 0.72f, 0.47f, "FUNCTION keys", "Choose SINE, SQUARE, TRIANGLE or SAWTOOTH. The illuminated key shows the selected waveform. Each shape has a different harmonic content and response in a circuit."),
                ManualCallout(7, 0.72f, 0.70f, "LOW–HIGH fine slider", "Move the slider towards LOW or HIGH to tune smoothly within the selected frequency decade. The text above it displays the current frequency."),
                ManualCallout(8, 0.10f, 0.82f, "POWER and attenuation keys", "POWER ON/OFF enables or disables the output. The −20 dB and −40 dB keys reduce signal amplitude. Selecting the same attenuation again returns to the unattenuated level."),
                ManualCallout(9, 0.37f, 0.86f, "DC OFFSET and SYMMETRY", "DC OFFSET shifts the waveform's centre voltage. SYMMETRY changes the duty ratio of square or pulse signals; it appears when that waveform type is active."),
                ManualCallout(10, 0.83f, 0.86f, "Output and auxiliary sockets", "OUTPUT 50Ω is the main waveform output. TTL CMOS is a separate logic-level output. VCF IN is a control input; it is not another signal output. Use the socket that matches the intended signal."),
                ManualCallout(11, 0.50f, 0.96f, "Live output strip", "The four readouts show frequency, period, amplitude and signal type. For a normal waveform, amplitude is displayed as Vpp; for pulse, the level is shown as high voltage.")
            ),
            formulas = listOf(
                "\$\$T=\\frac{1}{f}\$\$",
                "\$\$\\omega=2\\pi f\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}\\quad(\\text{sine wave})\$\$",
                "\$\$A_{\\mathrm{out}}=A_{\\mathrm{in}}10^{-D/20}\$\$"
            ),
            workedExample = "Set a sine wave to 1 kHz and 4 Vpp. Its period is 1/1000 = 1 ms, its peak voltage is 2 V, and its RMS voltage is 2/√2 ≈ 1.414 V. A −20 dB attenuation reduces 4 Vpp to 4 × 0.1 = 0.4 Vpp. Confirm the result on the live strip and oscilloscope.",
            mistakes = listOf(
                "Reading 4 Vpp as 4 V peak. A centred sine wave with 4 Vpp has a 2 V peak.",
                "Changing the range and assuming the fine slider still represents the old decade. Check the selected range key.",
                "Using the TTL CMOS socket as the ordinary analogue output. Use OUTPUT 50Ω for the main waveform.",
                "Expecting DC OFFSET on pulse mode when that control is not displayed.",
                "Leaving POWER OFF and assuming a disconnected circuit is the cause of a zero signal."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_dmm",
            kind = InstrumentKind.MULTIMETER,
            title = "Digital Multimeter",
            summary = "A true-RMS digital meter for measuring voltage, current, resistance, frequency, diode behaviour and temperature.",
            setup = "Insert the black lead into COM. Move the red lead to VΩ Hz for voltage, resistance, frequency or diode tests; use mA for milliamp current or 20A for higher current within the marked limit. Select the function before making contact. The red lead socket must match the selected measurement.",
            steps = listOf(
                "For DC voltage, select DC V and connect the probes across the two points. Voltage is measured in parallel. The red probe goes to the point whose potential is being measured relative to the black probe.",
                "For AC voltage, select AC V. Use the same parallel connection and read the AC value shown on the display.",
                "For current, switch off the circuit before opening the branch. Move the red lead to the correct current socket, then insert the meter in series so the branch current passes through it. Restore power only after the connections are secure.",
                "For resistance, turn circuit power off and discharge capacitors. Select Ω and measure across the isolated component or circuit section. Parallel paths can make an in-circuit resistance reading misleading.",
                "For a diode test, select the diode symbol and connect red to the anode and black to the cathode. A forward-biased silicon junction commonly reads around 0.6–0.7 V, depending on current and device. Reverse the probes to check that the junction blocks.",
                "For frequency, select Hz and connect across the signal using the VΩ Hz input. The TEMP and NCV dial positions are present on the face, but this virtual meter currently shows N/A for those functions rather than a numeric temperature or non-contact voltage reading.",
                "Press SELECT to switch the alternate function where available. Press MAX/MIN to cycle through live, maximum and minimum capture. Press HOLD to freeze or release the displayed reading.",
                "After current measurement, return the red lead to VΩ Hz before measuring voltage or resistance. If FUSE appears, stop using the affected current input; the correct fuse must be fitted before that input is used again."
            ),
            callouts = listOf(
                ManualCallout(1, 0.50f, 0.18f, "LCD display", "The large digits show the reading. The top row identifies AC or DC, HOLD, MAX or MIN and any extra status. The unit appears at the right. FUSE indicates a blown current-input fuse."),
                ManualCallout(2, 0.50f, 0.43f, "SELECT, MAX/MIN and HOLD", "SELECT switches the alternate function for the chosen dial position. MAX/MIN cycles live → maximum → minimum → live. HOLD freezes the current displayed reading; press it again to resume."),
                ManualCallout(3, 0.50f, 0.67f, "Rotary function dial", "The printed positions are OFF; 600m (600 mV DC); DC V; NCV; 750~ and 600~ AC ranges; AC V; µA; 6mA; 60mA; 20A; TEMP; Hz; diode test; Ω; and 60MΩ. Turn the pointer to the function before connecting the probes."),
                ManualCallout(4, 0.31f, 0.83f, "mA input", "The upper-left red socket is for the milliamp ranges. The meter must be inserted in series. Select a range that is within the socket's stated current limit."),
                ManualCallout(5, 0.68f, 0.83f, "VΩ Hz input", "The upper-right red socket is used for voltage, resistance, frequency and diode tests. Voltage is measured in parallel; resistance and diode tests require the circuit to be de-energised."),
                ManualCallout(6, 0.31f, 0.92f, "20A input", "The lower-left red socket is the high-current input. The face labels this input 20A MAX. Use only within the instrument's specified range and duration, with the meter in series."),
                ManualCallout(7, 0.68f, 0.92f, "COM input", "The lower-right black socket is the common input. The black lead remains here for ordinary measurements."),
                ManualCallout(8, 0.50f, 0.95f, "Fuse rating label", "The printed warning identifies the current-input fuse limits. A fuse protects the meter when current exceeds the permitted range; never bypass it or fit a higher-rated substitute."),
                ManualCallout(9, 0.50f, 0.39f, "hFE transistor test area", "The blue strip is a printed hFE transistor-test guide showing E, B, C and NPN/PNP positions. It is a face label, not an active measurement socket in this virtual meter; use the transistor's component guide for its working terminals.")
            ),
            formulas = listOf(
                "\$\$V_{AB}=V_A-V_B\$\$",
                "\$\$I=\\frac{Q}{t}\$\$",
                "\$\$R=\\frac{V}{I}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\sqrt{\\frac{1}{T}\\int_0^T v^2(t)\\,dt}\$\$"
            ),
            workedExample = "A resistor has 5.00 V across it and carries 5.00 mA. Its resistance is R = V/I = 5.00/0.00500 = 1000 Ω = 1.00 kΩ. Measure the voltage with the meter in parallel, then measure the current with the meter in series and the red lead in the correct current socket.",
            mistakes = listOf(
                "Measuring current in parallel across a source. Current mode is connected in series; a parallel connection can create a short circuit.",
                "Leaving the red lead in mA or 20A and then measuring voltage. Return it to VΩ Hz first.",
                "Measuring resistance on a powered circuit. Switch off and discharge the circuit before using Ω or diode mode.",
                "Using the 20A input for a current above its rating or for longer than the permitted duration.",
                "Treating the diode forward voltage as a fixed resistance. A diode is nonlinear and its voltage depends on current and temperature."
            ),
            tryExampleId = "voltage_divider"
        ),
        InstrumentManual(
            id = "inst_wiring",
            kind = InstrumentKind.WIRING_GROUND,
            title = "Wiring, Junctions and Ground",
            summary = "A practical guide to drawing clear circuit connections, recognising junctions and choosing a common voltage reference.",
            setup = "Begin from a component pin or an available grid point. Plan the route so that wires remain readable and avoid unnecessary crossings. Place a ground symbol at the node intended to be the circuit's zero-volt reference.",
            steps = listOf(
                "Tap a component pin or an empty grid point to begin a wire. Move to the next point and tap to add a corner or change direction.",
                "Continue the route until the wire reaches its destination pin, an existing wire or the final grid point. Finish the route with the Done control where it is shown.",
                "Use a clear junction when three or more branches meet. A crossing without a junction is not an electrical connection; follow the visible junction marker rather than assuming that two crossing lines join.",
                "If a route is not correct, use Undo while the wire is being drawn to remove the most recent route point. Rebuild the path rather than leaving an unintended branch.",
                "Place a ground symbol on the node chosen as the circuit reference. Connect the source return and other reference nodes as required by the circuit.",
                "Before running the circuit, trace each branch from source through its load and back to the source. A ground symbol establishes a reference; it does not replace a missing return path."
            ),
            callouts = listOf(
                ManualCallout(1, 0.28f, 0.45f, "Pin snap target", "The highlighted ring marks a component pin that can be used as the start or end of a wire. Connect to the pin itself rather than stopping beside it."),
                ManualCallout(2, 0.58f, 0.45f, "Junction node", "A solid junction marker identifies an electrical meeting point. Every branch touching this node shares the same node voltage."),
                ManualCallout(3, 0.78f, 0.68f, "Wire crossing", "Crossing lines are not automatically joined. A visible junction marker is required when the crossing is intended to be an electrical connection.")
            ),
            formulas = listOf(
                "\$\$\\sum I_{\\mathrm{in}}=\\sum I_{\\mathrm{out}}\\quad(\\text{KCL})\$\$",
                "\$\$V_{\\mathrm{GND}}=0\\,\\mathrm{V}\$\$",
                "\$\$V_{AB}=V_A-V_B\$\$"
            ),
            workedExample = "A 12 V source drives two series resistors of 2 kΩ and 4 kΩ. The current is 12/(2 kΩ + 4 kΩ) = 2 mA. The drops are 4 V and 8 V. If ground is at the source negative terminal, the intermediate node is 8 V and the return node is 0 V.",
            mistakes = listOf(
                "Assuming every visual crossing is a junction. Check for the solid junction marker.",
                "Placing ground on a node that is not intended to be the circuit reference.",
                "Using a ground symbol as a substitute for a wire back to the source.",
                "Leaving a wire endpoint just beside a pin rather than snapped onto it."
            ),
            tryExampleId = "parallel_currents"
        )
    )
}
