#!/usr/bin/env python3
"""Rewrite instrument manuals so their numbered guides match the visible instrument faces."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/data/lab/manual/ManualInstruments.kt")
src = FILE.read_text(encoding="utf-8")

replacements = {
"inst_scope": r'''        InstrumentManual(
            id = "inst_scope",
            kind = InstrumentKind.OSCILLOSCOPE,
            title = "Oscilloscope",
            summary = "A bench instrument that displays how voltage changes with time and lets you measure waveform size, timing and frequency.",
            setup = "Connect a channel probe to the circuit point you want to observe and connect its reference lead to the circuit reference. Open the scope above the circuit. The coloured CH1–CH4 sockets are the probe inputs.",
            steps = listOf(
                "Connect the probe tip to the signal point and its reference clip to the circuit reference. Select the matching channel.",
                "Use the channel's VOLTS/DIV control to make the waveform large enough to read without clipping it.",
                "Use SEC/DIV to show a useful number of cycles. Read the horizontal scale before measuring a period.",
                "Move the vertical POSITION control to place the trace clearly. Use HORIZONTAL POSITION to inspect an earlier part of the trace.",
                "Choose the trigger source, set the trigger LEVEL, and select RISE or FALL so a repeating waveform stays steady.",
                "Use AUTO for a repeating signal, SINGLE to wait for one event, and RUN/STOP to freeze or resume the display.",
                "Read peak-to-peak voltage from the highest and lowest points, then calculate RMS or frequency when needed."
            ),
            callouts = listOf(
                ManualCallout(1, 0.32f, 0.42f, "Waveform display", "The gridded screen shows voltage vertically and time horizontally. The centre horizontal line is the zero reference; each square represents the selected scale."),
                ManualCallout(2, 0.82f, 0.20f, "Menu keys", "CURSORS enables measurement guides; ACQUIRE changes acquisition mode; SAVE freezes the displayed trace; DEFAULT restores the view; MEASURE shows or hides the readout; UTILITY and HELP open their respective controls."),
                ManualCallout(3, 0.72f, 0.45f, "Vertical position", "The upper-left knob moves the active trace up or down without changing its voltage scale."),
                ManualCallout(4, 0.82f, 0.45f, "Horizontal position", "The upper-middle knob moves the time window backwards or forwards through the captured signal."),
                ManualCallout(5, 0.92f, 0.45f, "Trigger level", "The upper-right knob sets the voltage at which the scope starts a sweep. Set it inside the waveform's range."),
                ManualCallout(6, 0.72f, 0.62f, "Channel and time controls", "CH1 and CH2 select the active trace. SEC/DIV changes the time represented by each horizontal grid division."),
                ManualCallout(7, 0.82f, 0.78f, "Voltage scale controls", "The lower CH1 and CH2 knobs change volts per division for their respective traces. The TRIG control selects which channel provides the trigger."),
                ManualCallout(8, 0.82f, 0.92f, "Acquisition controls", "SINGLE arms one capture; AUTO continuously finds a usable trigger; RUN/STOP freezes or resumes the display; RISE/FALL selects the trigger edge."),
                ManualCallout(9, 0.36f, 0.91f, "Channel input sockets", "CH1–CH4 are the colour-coded signal inputs. Connect a probe to the channel you intend to display; do not use a probe's ground clip on an unknown live point.")
            ),
            formulas = listOf(
                "\$\$V_{\\\\text{pp}} = V_{\\\\max} - V_{\\\\min}\$\$",
                "\$\$V_{\\\\text{rms}}(\\\\text{sine}) = \\\\frac{V_{\\\\text{pk}}}{\\\\sqrt{2}}\$\$",
                "\$\$f = \\\\frac{1}{T}\$\$",
                "\$\$V_{\\\\text{pp}} = (\\\\text{vertical divisions}) \\\\times (V/\\\\text{div})\$\$"
            ),
            workedExample = "A sine wave spans 3 vertical divisions at 2 V/div. Its peak-to-peak value is 3 × 2 = 6 V, so its peak value is 3 V and its RMS value is about 2.12 V. If one cycle spans 4 divisions at 0.5 ms/div, its period is 2 ms and its frequency is 500 Hz.",
            mistakes = listOf(
                "Measuring a clipped trace: increase the volts-per-division range until both peaks fit.",
                "Counting only one peak as peak-to-peak voltage: measure from the highest point to the lowest point.",
                "Using a trigger level outside the waveform range: place the level between the waveform's minimum and maximum.",
                "Connecting a grounded probe reference to an arbitrary circuit node: confirm the circuit reference before connecting it."
            ),
            tryExampleId = "rc_lowpass"
        ),
''',
"inst_fgen": r'''        InstrumentManual(
            id = "inst_fgen",
            kind = InstrumentKind.FUNCTION_GENERATOR,
            title = "Function Generator",
            summary = "A signal source for producing adjustable sine, square, triangle and sawtooth waveforms.",
            setup = "Connect the generator's OUTPUT socket to the circuit input and use the circuit reference as the return. Switch the output on, then choose a waveform and set its frequency and amplitude.",
            steps = listOf(
                "Press the required waveform key: SINE, SQUARE, TRIANGLE or SAWTOOTH.",
                "Choose a starting frequency range with the RANGE keys, then adjust the large FREQUENCY knob and the FINE knob.",
                "Use the frequency slider for fine adjustment within the selected range. Check the frequency display and the live output strip.",
                "Set the output amplitude with the AMPLITUDE knob. The displayed amplitude is peak-to-peak for ordinary waveforms.",
                "Use −20 dB or −40 dB when a much smaller output is needed. These attenuators reduce the output level.",
                "For waveforms that support it, adjust DC OFFSET to move the waveform above or below zero. For square or pulse signals, adjust SYMMETRY to change the high-time proportion.",
                "Press POWER ON/OFF to enable or disable the output. Connect the OUTPUT socket to the circuit input; the other labelled sockets are separate connections."
            ),
            callouts = listOf(
                ManualCallout(1, 0.23f, 0.25f, "Frequency display", "The large green display shows the selected output frequency. Read the unit beside it: Hz or kHz."),
                ManualCallout(2, 0.72f, 0.20f, "Frequency range keys", "The 1, 10, 100, 1k, 10k, 100k and 1M keys select the frequency decade. Choose the range first, then tune within it."),
                ManualCallout(3, 0.10f, 0.49f, "Frequency knob", "The left large knob changes frequency in larger steps within the selected range."),
                ManualCallout(4, 0.23f, 0.49f, "Fine frequency knob", "The middle knob makes smaller frequency changes for accurate adjustment."),
                ManualCallout(5, 0.37f, 0.49f, "Amplitude knob", "The right large knob increases or decreases the output level. Check the live output strip to confirm the value."),
                ManualCallout(6, 0.72f, 0.43f, "Waveform keys", "Select SINE, SQUARE, TRIANGLE or SAWTOOTH. The highlighted key is the active waveform."),
                ManualCallout(7, 0.72f, 0.56f, "Fine frequency slider", "Move the slider from LOW to HIGH to tune continuously inside the selected range."),
                ManualCallout(8, 0.12f, 0.72f, "Power and attenuators", "POWER ON/OFF enables the signal. −20 dB and −40 dB reduce its level; they do not change its frequency."),
                ManualCallout(9, 0.37f, 0.72f, "Offset and symmetry", "DC OFFSET shifts the signal's centre level. SYMMETRY changes the duty ratio of square or pulse waveforms."),
                ManualCallout(10, 0.80f, 0.72f, "Output sockets", "OUTPUT 50Ω is the main signal output. TTL CMOS is a logic-level output and VCF IN is a separate control input; use the socket suited to the connection."),
                ManualCallout(11, 0.52f, 0.91f, "Live output strip", "Confirms frequency, period, amplitude and waveform currently selected. Use it to check the signal before measuring the circuit.")
            ),
            formulas = listOf(
                "\$\$T = \\\\frac{1}{f}\$\$",
                "\$\$\\\\omega = 2\\\\pi f\$\$",
                "\$\$V_{\\\\text{rms}} = \\\\frac{V_{\\\\text{pk}}}{\\\\sqrt{2}} \\\\quad (\\\\text{sine wave})\$\$"
            ),
            workedExample = "Set a sine wave to 1 kHz and 4 V peak-to-peak. Its period is 1/1000 = 1 ms, its peak value is 2 V, and its RMS value is about 1.414 V. Connect OUTPUT 50Ω to the circuit input and confirm the waveform on the oscilloscope.",
            mistakes = listOf(
                "Changing the frequency knob without checking the selected range.",
                "Confusing peak-to-peak amplitude with peak amplitude: 4 Vpp is 2 V peak for a zero-offset sine wave.",
                "Leaving the output switched off while expecting a signal.",
                "Connecting the main signal to a socket intended for a different signal type."
            ),
            tryExampleId = "rc_lowpass"
        ),
''',
"inst_dmm": r'''        InstrumentManual(
            id = "inst_dmm",
            kind = InstrumentKind.MULTIMETER,
            title = "Digital Multimeter",
            summary = "A handheld true-RMS meter for checking voltage, current, resistance, frequency and semiconductor junctions.",
            setup = "Insert the black lead into COM. Insert the red lead into VΩ for voltage, resistance, frequency or diode checks; use the correctly rated current socket for current measurements. Select the function before touching the circuit.",
            steps = listOf(
                "For voltage, leave the circuit powered and connect the meter in parallel across the two points. Use VΩ for the red lead.",
                "For current, open the circuit and insert the meter in series. Move the red lead to the mA or 20A socket appropriate to the expected current before measuring.",
                "For resistance, diode or continuity checks, switch circuit power off and isolate the component where necessary. Never measure resistance on a powered circuit.",
                "Turn the dial to the required range. The display shows the measured value and unit; AC or DC appears when relevant.",
                "Press SELECT for the alternate function where available. Use MAX/MIN to cycle through maximum and minimum capture, and HOLD to freeze the displayed reading.",
                "For a diode, place the red lead on the anode and black on the cathode. A forward voltage appears; reversing the leads should show an open-circuit indication.",
                "After a current measurement, return the red lead to VΩ before measuring voltage. If the current fuse has opened, the display reports FUSE and the fuse must be replaced with the correct rating."
            ),
            callouts = listOf(
                ManualCallout(1, 0.50f, 0.19f, "LCD readout", "The large digits show the measurement. The upper indicators identify AC or DC, HOLD, MAX or MIN; the unit is shown at the right."),
                ManualCallout(2, 0.50f, 0.45f, "SELECT, MAX/MIN and HOLD", "SELECT switches the alternate function where available. MAX/MIN cycles through live, maximum and minimum readings. HOLD freezes the current reading."),
                ManualCallout(3, 0.50f, 0.68f, "Rotary function dial", "Turn the pointer to OFF, 600 mV DC, DC V, NCV, AC V, µA, mA, 20 A, temperature, Hz, diode test, Ω or 60 MΩ. Select the range that matches the quantity being measured."),
                ManualCallout(4, 0.31f, 0.76f, "mA input socket", "Use this red socket for measurements in the milliamp range. The meter must be connected in series with the circuit."),
                ManualCallout(5, 0.68f, 0.76f, "VΩ / Hz input socket", "Use this red socket for voltage, resistance, frequency and diode measurements. For voltage, connect the meter in parallel."),
                ManualCallout(6, 0.31f, 0.85f, "20 A input socket", "Use this red socket only for current within the socket's stated limit and for the permitted measurement duration. Connect in series."),
                ManualCallout(7, 0.68f, 0.85f, "COM socket", "The black lead stays in COM for normal measurements. It is the common reference for the selected function."),
                ManualCallout(8, 0.50f, 0.93f, "Fuse rating label", "The label states the current-input fuse limits. A blown fuse is indicated on the display; replace it only with the specified type and rating."),
                ManualCallout(9, 0.50f, 0.40f, "Transistor test area", "The hFE marking identifies the transistor gain test area and its emitter, base and collector positions. Match the transistor type and pin order before using it.")
            ),
            formulas = listOf(
                "\$\$V = V_A - V_B\$\$",
                "\$\$I = \\\\frac{Q}{t}\$\$",
                "\$\$R = \\\\frac{V}{I}\$\$",
                "\$\$V_{\\\\text{rms}} = \\\\frac{V_{\\\\text{pk}}}{\\\\sqrt{2}} \\\\quad (\\\\text{sine wave})\$\$"
            ),
            workedExample = "A resistor has 5.00 V across it and carries 5.00 mA. Its resistance is R = 5.00/0.00500 = 1000 Ω = 1.00 kΩ. Measure the voltage in parallel, then measure the current in series using the correct current socket.",
            mistakes = listOf(
                "Measuring current with the meter connected in parallel across a source. Current mode belongs in series.",
                "Leaving the red lead in a current socket and then measuring voltage. Return it to VΩ first.",
                "Measuring resistance while the circuit is powered. Switch power off and isolate the component.",
                "Using the 20 A socket for a small-current range or exceeding its rating.",
                "Treating a diode's forward voltage as an ordinary fixed resistance."
            ),
            tryExampleId = "voltage_divider"
        ),
'''
}

for ident, replacement in replacements.items():
    start_marker = f'        InstrumentManual(\n            id = "{ident}",'
    start = src.find(start_marker)
    if start < 0:
        print(f"ERROR: missing {ident}")
        sys.exit(1)
    end = src.find("        InstrumentManual(", start + len(start_marker))
    if end < 0:
        print(f"ERROR: missing next entry after {ident}")
        sys.exit(1)
    src = src[:start] + replacement + src[end:]

if "Trace Screen (10×8 grid)" in src or "Three-mode bench meter (V / A / Ω)" in src:
    print("ERROR: old instrument copy remains")
    sys.exit(1)

FILE.write_text(src, encoding="utf-8")
print("rewrote scope, generator and multimeter manuals")
