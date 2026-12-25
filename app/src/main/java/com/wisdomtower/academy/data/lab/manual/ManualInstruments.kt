package com.wisdomtower.academy.data.lab.manual

/**
 * Offline instrument & measurement manuals with numbered callouts mapped to our real drawn controls.
 * Includes the complete model example: "Reading a Sine Wave on Our Scope".
 */
object ManualInstruments {
    val all: List<InstrumentManual> = listOf(
        InstrumentManual(
            id = "inst_scope",
            kind = InstrumentKind.OSCILLOSCOPE,
            title = "Oscilloscope (On-Board)",
            summary = "Four-channel voltage-versus-time instrument mounted directly above the circuit on your workspace board.",
            setup = "Scroll up above the circuit or tap the Scope button. Color-coded probe leads connect CH1–CH4 directly to circuit pins.",
            steps = listOf(
                "Choose a channel (CH1–CH4) and assign its probe to a part pin.",
                "Set V/div so the wave occupies roughly half the vertical grid.",
                "Set T/div so 2 to 4 complete cycles appear horizontally.",
                "Adjust Trigger Level and Edge (Rising/Falling) to lock the wave still.",
                "Press Run/Stop or Single to freeze a transient event.",
                "Read RMS, P-P, Min, Max, Avg, and Frequency directly from the readout strip."
            ),
            callouts = listOf(
                ManualCallout(1, 0.25f, 0.35f, "Trace Screen (10×8 grid)", "Shows peak-detected min/max envelopes for all enabled channels so thin spikes are never missed."),
                ManualCallout(2, 0.72f, 0.22f, "V/div & Offset Knobs", "Tap to step or drag vertically to scale each channel's vertical divisions and zero position."),
                ManualCallout(3, 0.72f, 0.50f, "T/div Knob", "Sets horizontal seconds per square. Dynamically adapts simulation step size for crisp HF waves."),
                ManualCallout(4, 0.72f, 0.76f, "Trigger & Mode Controls", "Level, Rising/Falling edge, Auto/Normal/Single mode, plus Run/Stop and Single arm."),
                ManualCallout(5, 0.25f, 0.85f, "Measurement Readout Strip", "Live whole-cycle RMS, Peak-to-Peak, Min, Max, Average, and Frequency for the active channel.")
            ),
            formulas = listOf(
                "\$\$V_{\\text{pp}} = V_{\\max} - V_{\\min}\$\$",
                "\$\$V_{\\text{rms}}(\\text{sine}) = \\frac{V_{\\text{pk}}}{\\sqrt{2}} \\approx 0.707\\,V_{\\text{pk}}\$\$",
                "\$\$f = \\frac{1}{T}\$\$",
                "\$\$\\Delta t = (\\text{divisions}) \\times (T/\\text{div})\$\$"
            ),
            workedExample = "On a 2 V peak, 1 kHz sine wave: set 2 V/div and 500 µs/div. Height spans 2 squares = 4 V_pp. One cycle spans 2 squares = 1 ms = 1 kHz. Readout confirms RMS = 1.41 V, Avg = 0 V.",
            mistakes = listOf("Leaving ground disconnected (flat 0 V line).", "Setting T/div far too wide so cycles blur into a solid band.", "Using Auto mode when trying to capture a one-shot transient (use Single)."),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_sine_reading",
            kind = InstrumentKind.SINE_READING,
            title = "Reading a Sine Wave",
            summary = "Step-by-step measurement walkthrough matching our exact oscilloscope screen and formulas.",
            setup = "Circuit: AC source 2 V peak, 1 kHz, 1 kΩ resistor to ground. Note: AC Amplitude in this lab means PEAK voltage (V_pk).",
            steps = listOf(
                "Wire a ground symbol to the bottom of the AC source and resistor.",
                "Select CH1 on the on-board scope and attach its probe to the resistor pin on the source side.",
                "Set V/div to 2 V and T/div to 500 µs. Press Run.",
                "Height check: top crest to bottom trough spans 2 squares × 2 V/div = 4 V peak-to-peak. Peak = 2 V.",
                "Width check: one full cycle spans 2 squares × 500 µs/div = 1 ms. Frequency = 1 / 1 ms = 1 kHz.",
                "Compare with readout row: RMS = 2 / 1.414 = 1.41 V, Average = 0.00 V."
            ),
            callouts = listOf(
                ManualCallout(1, 0.25f, 0.22f, "Positive Peak (+2 V)", "1 square above the center 0 V line at 2 V/div."),
                ManualCallout(2, 0.25f, 0.56f, "Negative Peak (−2 V)", "1 square below center → total height is 4 V peak-to-peak."),
                ManualCallout(3, 0.45f, 0.40f, "One Full Period (1 ms)", "2 horizontal squares × 500 µs/div = 1 ms → f = 1 kHz.")
            ),
            formulas = listOf(
                "\$\$V_{\\text{pp}} = 2\\,V_{\\text{pk}} = 4.00\\,\\text{V}\$\$",
                "\$\$V_{\\text{rms}} = \\frac{V_{\\text{pk}}}{\\sqrt{2}} = 1.41\\,\\text{V}\$\$",
                "\$\$f = \\frac{1}{0.001\\,\\text{s}} = 1.00\\,\\text{kHz}\$\$",
                "\$\$V_{\\text{avg}} = 0.00\\,\\text{V}\$\$"
            ),
            workedExample = "If flat at 0 V: check that ground and resistor pins are connected. If clipped off top/bottom: raise V/div. If squeezed tight: lower T/div.",
            mistakes = listOf("Reading peak-to-peak (4 V) as peak (2 V).", "Mistaking RMS (1.41 V) for amplitude (2 V)."),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_fgen",
            kind = InstrumentKind.FUNCTION_GENERATOR,
            title = "Function Generator (On-Board)",
            summary = "Bench signal generator mounted beside the scope to adjust waveform, frequency, amplitude, and output ON/OFF live.",
            setup = "Jump to Scope/Instruments view above the circuit. Controls link directly to the active AC, square, triangle, sawtooth, or pulse source in your circuit.",
            steps = listOf(
                "Tap the Wave selector to pick Sine, Square, Triangle, or Sawtooth.",
                "Turn or tap Frequency to sweep from 1 Hz up into MHz.",
                "Set Amplitude (peak volts) and observe the live scope trace respond immediately.",
                "Use the Output ON/OFF toggle to test step recovery cleanly."
            ),
            callouts = listOf(
                ManualCallout(1, 0.30f, 0.28f, "Frequency Display", "Shows active output frequency in Hz/kHz/MHz."),
                ManualCallout(2, 0.72f, 0.35f, "Waveform Toggle", "Switches source type between Sine, Square, Triangle, and Sawtooth."),
                ManualCallout(3, 0.32f, 0.72f, "Amplitude & Freq Knobs", "Tap to step or drag to adjust smoothly without stopping simulation."),
                ManualCallout(4, 0.76f, 0.76f, "Output ON/OFF", "Disconnects or enables the generator drive cleanly.")
            ),
            formulas = listOf(
                "\$\$T = \\frac{1}{f}\$\$",
                "\$\$\\omega = 2\\pi f\\;(\\text{rad/s})\$\$"
            ),
            workedExample = "On the RC low-pass circuit (1 kΩ, 100 nF), sweeping from 100 Hz to 1.59 kHz drops output amplitude to 70.7% (−3 dB).",
            mistakes = listOf("Leaving Output OFF while wondering why the circuit reads zero."),
            tryExampleId = "rc_lowpass"
        ),
        InstrumentManual(
            id = "inst_dmm",
            kind = InstrumentKind.MULTIMETER,
            title = "Digital Multimeter (On-Board)",
            summary = "Three-mode bench meter (V / A / Ω) wired on the workspace above the circuit.",
            setup = "Tap V, A, or Ω on the rotary dial. The live display tracks the selected part's voltage drop, branch current, or implied resistance.",
            steps = listOf(
                "Select a component or node on the circuit board.",
                "Turn the dial to V (voltage across), A (current through), or Ω (resistance V/I).",
                "Read the crisp numeric display with automatic SI prefixes."
            ),
            callouts = listOf(
                ManualCallout(1, 0.50f, 0.26f, "Digital Readout", "Auto-ranged SI display (mV, V, µA, mA, Ω, kΩ)."),
                ManualCallout(2, 0.50f, 0.66f, "Mode Dial (V / A / Ω)", "Tap any mode button to switch measurement function.")
            ),
            formulas = listOf(
                "\$\$V = V_{(+)} - V_{(-)}\$\$",
                "\$\$I = \\frac{V_{(+)} - V_{(-)}}{R}\$\$",
                "\$\$R = \\left|\\frac{V}{I}\\right|\$\$"
            ),
            workedExample = "On the 10 V voltage divider, selecting the lower 1 kΩ resistor reads V = 5.00 V, I = 5.00 mA, R = 1.00 kΩ.",
            mistakes = listOf("Reading Ω on a nonlinear diode or active source expecting a fixed resistance."),
            tryExampleId = "voltage_divider"
        ),
        InstrumentManual(
            id = "inst_wiring",
            kind = InstrumentKind.WIRING_GROUND,
            title = "Wiring Through Dots & Ground",
            summary = "How to wire cleanly on the dot grid, place junctions, undo one point, and understand crossing rules.",
            setup = "Start wiring by tapping any component pin OR any empty grid dot.",
            steps = listOf(
                "Tap a pin (or empty dot) to begin a wire. A live preview follows your next target.",
                "Tap empty dots to route clean corners. Junction dots show a solid circle ONLY where 3+ wires meet.",
                "Finish by tapping another pin, an existing wire (splits cleanly), the last dot again, or pressing Done.",
                "Tap Undo while wiring to remove just the last point.",
                "Crossing wires NEVER connect electrically unless a junction dot is placed at the intersection — crossings draw a hop arc."
            ),
            callouts = listOf(
                ManualCallout(1, 0.28f, 0.45f, "Pin Snap Ring", "Generous touch target highlights pins during wiring."),
                ManualCallout(2, 0.58f, 0.45f, "Junction Node", "Solid dot renders only where 3 or more wires join."),
                ManualCallout(3, 0.78f, 0.68f, "Hop Arc Crossing", "Two wires passing without a junction hop cleanly without shorting.")
            ),
            formulas = listOf(
                "\$\$\\sum I_{\\text{node}} = 0\\;(\\text{KCL})\$\$",
                "\$\$V_{\\text{GND}} = 0\\,\\text{V}\$\$"
            ),
            workedExample = "Always place at least one Ground symbol on your negative return before running the simulator.",
            mistakes = listOf("Assuming crossing wires join automatically without placing a junction dot."),
            tryExampleId = "parallel_currents"
        )
    )
}
