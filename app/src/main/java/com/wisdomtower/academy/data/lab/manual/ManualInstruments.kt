package com.wisdomtower.academy.data.lab.manual

/**
 * Student-facing manuals for the virtual bench instruments.
 * Callout numbers follow the visible instrument layout.
 */
object ManualInstruments {
    val all: List<InstrumentManual> = listOf(
        InstrumentManual(
            id = "inst_scope",
            kind = InstrumentKind.OSCILLOSCOPE,
            title = "Digital Storage Oscilloscope",
            summary = "A four-input instrument that plots voltage against time. Use it to see the shape of a signal and to measure its amplitude, period and frequency.",
            setup = "The oscilloscope sits above the circuit. Tap a wire or a component pin to attach a probe to the channel you want. The colour of each input socket matches the colour of its trace. The probe needs a reference point, normally the circuit ground, otherwise the trace means little.",
            steps = listOf(
                "Attach a probe to the point you want to observe and select the same channel on the scope.",
                "Press the CH1 or CH2 key to make that channel active. The VOLTS/DIV and POSITION knobs act on the active channel.",
                "Turn VOLTS/DIV until the waveform fills most of the screen height. A smaller volts-per-division value makes the trace taller.",
                "Turn SEC/DIV until one or two full cycles fit on the screen.",
                "Use VERTICAL POSITION to move the trace up or down, and HORIZONTAL POSITION to look further back in time.",
                "Set the trigger source to the channel that carries the signal. Set TRIGGER LEVEL to a voltage the waveform crosses, then choose RISE or FALL.",
                "Use AUTO for a repeating signal and SINGLE to catch one event. RUN/STOP freezes the screen; the circuit keeps running.",
                "Read the measurement table under the trace: maximum, minimum, peak-to-peak, RMS, average and frequency."
            ),
            callouts = listOf(
                ManualCallout(1, 0.32f, 0.34f, "Waveform screen", "Voltage runs up the screen and time runs across. The centre line is zero volts when the trace is centred. Count the divisions between the points you want to measure."),
                ManualCallout(2, 0.82f, 0.22f, "Menu keys", "CURSORS shows two measurement lines. ACQUIRE changes the trigger mode. SAVE freezes the display. DEFAULT restores the normal scale and position. MEASURE shows or hides the measurement table. The coupling key changes the active channel's coupling. UTILITY opens the settings and HELP opens the guide."),
                ManualCallout(3, 0.72f, 0.39f, "Vertical POSITION", "Moves the active trace up or down. It changes where zero appears, not the volts-per-division scale."),
                ManualCallout(4, 0.82f, 0.39f, "Horizontal POSITION", "Slides the time window backwards without changing SEC/DIV."),
                ManualCallout(5, 0.92f, 0.39f, "Trigger LEVEL", "Sets the voltage at which the trace starts. Keep it between the minimum and maximum of the waveform so the chosen edge crosses it."),
                ManualCallout(6, 0.72f, 0.59f, "CH1 and CH2 keys", "Select the active trace. CH1 is orange and CH2 is blue."),
                ManualCallout(7, 0.72f, 0.79f, "Channel and trigger knobs", "The left knob sets CH1 volts per division and the middle knob sets CH2. The right knob steps the trigger source through CH1, CH2, CH3 and CH4."),
                ManualCallout(10, 0.92f, 0.61f, "SEC/DIV knob", "Sets the time shown by each horizontal division. It changes how much of the signal fits on the screen, not the signal itself."),
                ManualCallout(8, 0.82f, 0.91f, "Capture and edge keys", "SINGLE waits for one trigger and then holds the result. AUTO returns to continuous triggering and rescales the display. RUN/STOP freezes or resumes the trace. RISE/FALL picks the edge the trigger looks for."),
                ManualCallout(9, 0.36f, 0.91f, "CH1 to CH4 sockets", "The four coloured sockets are the probe inputs. The socket colour is the trace colour for that channel.")
            ),
            formulas = listOf(
                "\$\$V_{\\mathrm{pp}}=V_{\\max}-V_{\\min}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}\\quad(\\text{sine wave})\$\$",
                "\$\$T=(\\text{horizontal divisions})\\times(\\text{s/div})\$\$",
                "\$\$f=\\frac{1}{T}\$\$",
                "\$\$V_{\\mathrm{pp}}=(\\text{vertical divisions})\\times(\\text{V/div})\$\$"
            ),
            workedExample = "A sine trace spans 3 vertical divisions at 2 V/div. Its peak-to-peak voltage is 3 × 2 = 6 V, so the peak is 3 V and the RMS value is 3/√2 ≈ 2.12 V. If one cycle spans 4 divisions at 0.5 ms/div, the period is 2 ms and the frequency is 1/0.002 = 500 Hz.",
            mistakes = listOf(
                "Reading only half the height as peak-to-peak. Peak-to-peak runs from the top of a crest to the bottom of a trough.",
                "Moving the vertical position and thinking the amplitude changed. Position only moves the trace.",
                "Setting the trigger level outside the signal. Keep it between the minimum and the maximum.",
                "Using SINGLE and expecting the screen to keep updating. Use AUTO for a repeating signal.",
                "Thinking RUN/STOP stops the circuit. It only freezes the screen."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_sine_reading",
            kind = InstrumentKind.SINE_READING,
            title = "Measuring a Sine Wave",
            summary = "A bench procedure for reading peak voltage, peak-to-peak voltage, RMS voltage, period and frequency from the oscilloscope grid.",
            setup = "Set the function generator to a 2 V peak sine wave at 1 kHz and connect it across a 1 kΩ resistor with the ground symbol on the return node. Attach scope CH1 to the generator side of the resistor. Source amplitude in this lab means the peak value.",
            steps = listOf(
                "Build the circuit and check that the generator, resistor and ground form a complete loop.",
                "Attach CH1 to the node carrying the sine wave and select CH1 on the scope.",
                "Set 2 V/div and 500 µs/div, then centre the trace so the zero line is easy to find.",
                "Measure from the centre line up to a crest. One division at 2 V/div is 2 V, so the peak is 2 V.",
                "Measure from the crest down to the trough. That is two divisions, so Vpp = 2 × 2 = 4 V.",
                "Measure across one full cycle, crest to the next crest. Two divisions at 500 µs/div is a period of 1 ms.",
                "Work out the frequency as f = 1/T = 1/0.001 s = 1 kHz.",
                "Work out the RMS value as 2/√2 ≈ 1.414 V. With no DC offset the average over a full cycle is zero."
            ),
            callouts = listOf(
                ManualCallout(1, 0.25f, 0.22f, "Positive peak", "The crest is one division above the zero line, which is +2 V at 2 V/div."),
                ManualCallout(2, 0.25f, 0.56f, "Negative peak", "The trough is one division below zero, which is −2 V. Trough to crest is two divisions, or 4 V peak-to-peak."),
                ManualCallout(3, 0.45f, 0.40f, "One period", "Measure between matching points on neighbouring cycles, such as crest to crest. Two divisions × 500 µs/div = 1 ms.")
            ),
            formulas = listOf(
                "\$\$V_{\\mathrm{pp}}=2V_{\\mathrm{pk}}=4.00\\,\\mathrm{V}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}=1.414\\,\\mathrm{V}\$\$",
                "\$\$T=2(500\\,\\mu\\mathrm{s})=1.00\\,\\mathrm{ms}\$\$",
                "\$\$f=\\frac{1}{0.001\\,\\mathrm{s}}=1.00\\,\\mathrm{kHz}\$\$",
                "\$\$V_{\\mathrm{avg}}=0\\,\\mathrm{V}\\quad(\\text{complete cycle, zero offset})\$\$"
            ),
            workedExample = "A signal spans 3 divisions at 1 V/div, so Vpp = 3 V and Vpk = 1.5 V. Its RMS value is 1.5/√2 ≈ 1.06 V. If its period is 4 divisions at 250 µs/div, then T = 1 ms and f = 1 kHz.",
            mistakes = listOf(
                "Mixing up peak and peak-to-peak. For a centred sine wave, Vpp is twice Vpk.",
                "Putting Vpp into the RMS formula. Convert to Vpk first.",
                "Measuring from a crest to the next trough. That is half a period.",
                "Forgetting the scale. Divisions only mean volts or seconds after you multiply by V/div or s/div."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_fgen",
            kind = InstrumentKind.FUNCTION_GENERATOR,
            title = "Function Generator",
            summary = "A signal source that produces sine, square, triangle and sawtooth waves with adjustable frequency, amplitude, offset and duty ratio.",
            setup = "Connect OUTPUT 50Ω to the circuit input and the black lead to the circuit return. The lamp at the top right shows that the output is on. The strip under the panel shows the current frequency, period, amplitude and waveform.",
            steps = listOf(
                "Press a RANGE key (1, 10, 100, 1k, 10k, 100k or 1M) to jump to that frequency. The LOW–HIGH slider then tunes smoothly up to the next decade.",
                "Turn the large FREQUENCY knob for coarse changes. Each clockwise click raises the frequency by about ten percent.",
                "Turn the FINE knob or drag the LOW–HIGH slider for small changes.",
                "Press SINE, SQUARE, TRIANGLE or SAWTOOTH in the FUNCTION row. The lit key is the active waveform.",
                "Turn the AMPLITUDE knob to set the level. The strip shows ordinary waveforms as peak-to-peak, which is twice the peak value.",
                "Press −20 dB or −40 dB to reduce the output. These keys change the level, not the frequency.",
                "Use DC OFFSET to lift or lower the centre of the wave. For a square wave, use SYMMETRY to change the duty ratio.",
                "Press POWER to switch the output on or off, and check the lamp and the strip before you look for faults in the circuit."
            ),
            callouts = listOf(
                ManualCallout(1, 0.23f, 0.29f, "Frequency display", "Shows the set frequency. The label at the right switches between Hz and kHz, so read the unit with the number."),
                ManualCallout(2, 0.72f, 0.25f, "Range keys", "Set the frequency to 1 Hz, 10 Hz, 100 Hz, 1 kHz, 10 kHz, 100 kHz or 1 MHz. The slider then tunes inside that decade."),
                ManualCallout(3, 0.10f, 0.58f, "FREQUENCY knob", "Coarse tuning. One clockwise click multiplies the frequency by 1.1 and one anticlockwise click divides it by 1.1."),
                ManualCallout(4, 0.23f, 0.58f, "FINE knob", "Fine tuning. Each click changes the frequency by a factor of 1.01. Use it after choosing the range."),
                ManualCallout(5, 0.37f, 0.58f, "AMPLITUDE knob", "Each click multiplies or divides the amplitude by 1.15. It does not affect the frequency."),
                ManualCallout(6, 0.72f, 0.47f, "FUNCTION keys", "Pick SINE, SQUARE, TRIANGLE or SAWTOOTH. The lit key is the wave being sent out."),
                ManualCallout(7, 0.72f, 0.70f, "LOW–HIGH slider", "Slide towards LOW or HIGH to tune smoothly inside the chosen decade. The text above it shows the frequency."),
                ManualCallout(8, 0.10f, 0.82f, "POWER and attenuation", "POWER switches the output on or off. −20 dB and −40 dB lower the level. Press the same key again to go back to full level."),
                ManualCallout(9, 0.37f, 0.86f, "DC OFFSET and SYMMETRY", "DC OFFSET shifts the centre voltage of the wave. SYMMETRY sets the duty ratio and appears for square and pulse waves."),
                ManualCallout(10, 0.83f, 0.86f, "Output sockets", "OUTPUT 50Ω is the main signal output. TTL CMOS is a logic-level output. VCF IN is a control input, not an output."),
                ManualCallout(11, 0.50f, 0.96f, "Live output strip", "Shows frequency, period, amplitude and waveform. Amplitude is given as peak-to-peak, except for a pulse, where the high level is shown.")
            ),
            formulas = listOf(
                "\$\$T=\\frac{1}{f}\$\$",
                "\$\$\\omega=2\\pi f\$\$",
                "\$\$V_{\\mathrm{rms}}=\\frac{V_{\\mathrm{pk}}}{\\sqrt{2}}\\quad(\\text{sine wave})\$\$",
                "\$\$A_{\\mathrm{out}}=A_{\\mathrm{in}}10^{-D/20}\$\$"
            ),
            workedExample = "Set a 1 kHz sine wave at 4 Vpp. The period is 1/1000 = 1 ms, the peak is 2 V and the RMS value is 2/√2 ≈ 1.414 V. Pressing −20 dB cuts 4 Vpp to 4 × 0.1 = 0.4 Vpp. Check it on the strip and on the oscilloscope.",
            mistakes = listOf(
                "Reading 4 Vpp as 4 V peak. A centred sine wave of 4 Vpp has a 2 V peak.",
                "Changing the range and forgetting that the slider now covers the new decade.",
                "Using the TTL CMOS socket for an ordinary analogue signal. Use OUTPUT 50Ω.",
                "Looking for DC OFFSET in pulse mode, where the control is not shown.",
                "Leaving POWER off and blaming the circuit for a zero signal."
            ),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_dmm",
            kind = InstrumentKind.MULTIMETER,
            title = "Digital Multimeter",
            summary = "A digital meter for measuring voltage, current, resistance, frequency and diode drop.",
            setup = "Keep the black lead in COM. Put the red lead in VΩ Hz for voltage, resistance, frequency and diode tests, in mA for small currents, or in 20A for large currents. Choose the function on the dial before you touch the probes to the circuit.",
            steps = listOf(
                "For DC voltage, set the dial to DC V and touch the probes across the two points. Voltage is measured in parallel. The reading is the red point relative to the black point.",
                "For AC voltage, set the dial to AC V and connect in parallel in the same way.",
                "For current, switch the circuit off and open the branch. Move the red lead to the right current socket and put the meter in series, so the current flows through it. Switch the circuit on only when the leads are in place.",
                "For resistance, switch the circuit off and discharge any capacitors. Set the dial to Ω and measure across the part. Other paths in the circuit can change the reading.",
                "For a diode, set the dial to the diode symbol, with red on the anode and black on the cathode. A silicon diode usually reads about 0.6 to 0.7 V. Swap the leads and the reading should show OL.",
                "For frequency, set the dial to Hz and measure across the signal with the red lead in VΩ Hz. The NCV and TEMP positions are marked on the dial but are not available in this lab.",
                "SELECT switches to the alternate function on the dial. MAX/MIN steps through live, maximum and minimum. HOLD freezes the reading and a second press releases it.",
                "After a current measurement, move the red lead back to VΩ Hz. If FUSE appears, the current input is blown and must be repaired before you use it again."
            ),
            callouts = listOf(
                ManualCallout(1, 0.50f, 0.18f, "Display", "The large digits show the reading and the unit sits at the right. The top row shows AC or DC, HOLD, MAX or MIN. FUSE means the current fuse has blown."),
                ManualCallout(2, 0.50f, 0.43f, "SELECT, MAX/MIN and HOLD", "SELECT changes to the alternate function. MAX/MIN cycles live, maximum, minimum. HOLD freezes the reading until you press it again."),
                ManualCallout(3, 0.50f, 0.67f, "Function dial", "Positions: OFF, 600m (600 mV DC), DC V, NCV, 750~ and 600~ AC ranges, AC V, µA, 6mA, 60mA, 20A, TEMP, Hz, diode test, Ω and 60MΩ. Turn the dial before connecting the probes."),
                ManualCallout(4, 0.31f, 0.83f, "mA socket", "Red lead socket for the milliamp ranges. The meter must be in series."),
                ManualCallout(5, 0.68f, 0.83f, "VΩ Hz socket", "Red lead socket for voltage, resistance, frequency and diode tests. Resistance and diode tests need the circuit switched off."),
                ManualCallout(6, 0.31f, 0.92f, "20A socket", "Red lead socket for large currents, up to the 20A MAX printed on the face. The meter must be in series."),
                ManualCallout(7, 0.68f, 0.92f, "COM socket", "The black lead stays here for every measurement."),
                ManualCallout(8, 0.50f, 0.95f, "Fuse label", "Shows the current limits of the fuse. The fuse protects the meter when the current is too high.")
            ),
            formulas = listOf(
                "\$\$V_{AB}=V_A-V_B\$\$",
                "\$\$I=\\frac{Q}{t}\$\$",
                "\$\$R=\\frac{V}{I}\$\$",
                "\$\$V_{\\mathrm{rms}}=\\sqrt{\\frac{1}{T}\\int_0^T v^2(t)\\,dt}\$\$"
            ),
            workedExample = "A resistor has 5.00 V across it and carries 5.00 mA. Its resistance is R = V/I = 5.00/0.00500 = 1000 Ω = 1.00 kΩ. Measure the voltage with the meter in parallel, then the current with the meter in series and the red lead in the current socket.",
            mistakes = listOf(
                "Measuring current in parallel across a source. Current mode goes in series, and a parallel connection acts like a short circuit.",
                "Measuring voltage with the red lead still in mA or 20A. Move it back to VΩ Hz first.",
                "Measuring resistance in a powered circuit. Switch off and discharge first.",
                "Going over the current rating of the 20A socket.",
                "Treating a diode's forward voltage as a resistance. A diode is not linear."
            ),
            tryExampleId = "voltage_divider"
        ),
        InstrumentManual(
            id = "inst_wiring",
            kind = InstrumentKind.WIRING_GROUND,
            title = "Wiring, Junctions and Ground",
            summary = "How to draw clear connections, recognise junctions and choose a common zero-volt reference.",
            setup = "Start a wire from a component pin or an empty grid point. Plan the route so it stays easy to read and crosses as few wires as possible. Put a ground symbol on the node you want to call zero volts.",
            steps = listOf(
                "Tap a component pin or an empty grid point to start a wire. Tap again to add a corner and change direction.",
                "Carry on until the wire reaches its end pin, an existing wire or the last grid point, then press Done where it is shown.",
                "Use a junction where three or more branches meet. Two lines that merely cross are not connected, so look for the junction dot.",
                "If a route goes wrong, press Undo while drawing to remove the last point, and redraw it. Do not leave a stray branch.",
                "Place the ground symbol on the reference node and connect the source return to it.",
                "Before you run the circuit, trace every branch from the source through the load and back. A ground symbol sets the reference. It does not replace a missing return wire."
            ),
            callouts = listOf(
                ManualCallout(1, 0.28f, 0.45f, "Pin snap target", "The ring shows a pin that can start or end a wire. Connect to the pin itself, not beside it."),
                ManualCallout(2, 0.58f, 0.45f, "Junction", "A solid dot marks a connection point. Every branch that touches it is at the same voltage."),
                ManualCallout(3, 0.78f, 0.68f, "Wire crossing", "Crossing wires are not joined. Only a junction dot makes them one connection.")
            ),
            formulas = listOf(
                "\$\$\\sum I_{\\mathrm{in}}=\\sum I_{\\mathrm{out}}\\quad(\\text{KCL})\$\$",
                "\$\$V_{\\mathrm{GND}}=0\\,\\mathrm{V}\$\$",
                "\$\$V_{AB}=V_A-V_B\$\$"
            ),
            workedExample = "A 12 V source drives a 2 kΩ and a 4 kΩ resistor in series. The current is 12/(2 kΩ + 4 kΩ) = 2 mA and the drops are 4 V and 8 V. With ground at the source negative terminal, the middle node is at 8 V and the return node is at 0 V.",
            mistakes = listOf(
                "Treating every crossing as a junction. Look for the dot.",
                "Putting ground on a node that is not meant to be the reference.",
                "Using a ground symbol instead of a return wire to the source.",
                "Ending a wire beside a pin instead of on it."
            ),
            tryExampleId = "parallel_currents"
        )
    )
}
