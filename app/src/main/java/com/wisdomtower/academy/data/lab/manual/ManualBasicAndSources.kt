package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Basic, Sources, and Meters families. */
object ManualBasicAndSources {
    private fun linCurve(xLabel: String, yLabel: String) = ManualCurve(
        xLabel, yLabel,
        listOf(ManualGraphPoint(0f, 0f), ManualGraphPoint(0.25f, 0.25f), ManualGraphPoint(0.5f, 0.5f), ManualGraphPoint(0.75f, 0.75f), ManualGraphPoint(1f, 1f))
    )

    private fun sineCurve() = ManualCurve(
        "Time", "Voltage",
        (0..24).map { i ->
            val t = i / 24f
            ManualGraphPoint(t, 0.5f + 0.45f * kotlin.math.sin(t * 2.0 * kotlin.math.PI).toFloat())
        }
    )

    private fun squareCurve() = ManualCurve(
        "Time", "Voltage",
        listOf(
            ManualGraphPoint(0f, 0.1f), ManualGraphPoint(0.02f, 0.9f), ManualGraphPoint(0.48f, 0.9f),
            ManualGraphPoint(0.5f, 0.1f), ManualGraphPoint(0.98f, 0.1f), ManualGraphPoint(1f, 0.9f)
        )
    )

    val entries: List<ManualEntry> = listOf(
        ManualEntry(
            partType = "ground",
            title = "Ground",
            family = "Basic",
            definition = "Reference node defined as 0 V. Every node voltage in the circuit is measured relative to ground. One pin (GND).",
            pinsSummary = "Pin 0 (GND): tie to the negative return of your power supply.",
            principle = "A circuit needs one chosen reference potential so node voltages can be stated consistently. All ground symbols in one schematic represent the same electrical node.",
            behavior = "Holds 0 V at all times regardless of current returning through it.",
            formulas = listOf("V(GND) = 0 V", "V_node = V(node) - V(GND)"),
            workedExample = "In a 10 V divider with two 1 kΩ resistors, tying the bottom to ground sets the source bottom to 0 V, top to 10 V, and midpoint to 5 V.",
            mistakes = listOf("Leaving the circuit without a ground reference, so node voltages have no defined zero point.", "Connecting ground directly to the positive rail (short circuit)."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "junction",
            title = "Junction",
            family = "Basic",
            definition = "A connection dot that joins wires electrically. Crossing wires never connect unless a junction is placed there.",
            pinsSummary = "Pin 0 (J): one shared node connecting any attached wires.",
            principle = "Forces the union-find net builder to merge every wire connected to it into the same node voltage.",
            behavior = "Zero resistance. Displays a solid dot only when 3 or more wires meet; 2-wire bends stay clean.",
            formulas = listOf("Σ I_in = Σ I_out (Kirchhoff's Current Law)"),
            workedExample = "Three wires meeting at a node carrying 12 mA in and 6 mA + 6 mA out satisfy KCL.",
            mistakes = listOf("Assuming visually crossing wires are connected without a junction."),
            tryExampleId = "parallel_currents"
        ),
        ManualEntry(
            partType = "resistor",
            title = "Resistor",
            family = "Basic",
            definition = "A two-pin passive component that opposes electric current. Unit: ohm (Ω). Non-polarized.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): interchangeable terminals.",
            principle = "Moving charges collide with atoms in the resistive material and release energy as heat.",
            behavior = "Current rises strictly linearly with voltage (V = I × R) instantaneously for both DC and AC.",
            formulas = listOf("V = I × R (V, A, Ω)", "P = V × I = I² × R = V² / R (W)", "R_series = R1 + R2", "1/R_parallel = 1/R1 + 1/R2"),
            workedExample = "9 V across 100 Ω and 200 Ω in series: R_total = 300 Ω, I = 30 mA. Drops are 3 V and 6 V. Power is 0.09 W and 0.18 W.",
            mistakes = listOf("Ignoring the power rating (overloaded > 0.5 W warning).", "Connecting an ammeter across a resistor instead of in series."),
            tryExampleId = "voltage_divider",
            curve = linCurve("Voltage (V)", "Current (I)")
        ),
        ManualEntry(
            partType = "capacitor",
            title = "Capacitor",
            family = "Basic",
            definition = "Two conductors separated by an insulator that stores energy in an electric field. Unit: farad (F).",
            pinsSummary = "Pin 0 (1), Pin 1 (2): plates. Observe polarity on electrolytic types in real hardware.",
            principle = "Charge accumulates on the plates according to Q = C × V, creating an electric field holding energy E = ½ C V².",
            behavior = "Voltage cannot jump instantaneously (i = C dV/dt). Discharged it behaves like a short; fully charged on DC it acts like an open circuit.",
            formulas = listOf("Q = C × V (C, F, V)", "i(t) = C × dV/dt (A)", "τ = R × C (s)", "V_c(t) = V_s × (1 - e^(-t/τ))", "X_c = 1 / (2πfC) (Ω)"),
            workedExample = "5 V through 1 kΩ into 100 µF: τ = 0.1 s, start current = 5 mA, V_c(0.1 s) = 3.16 V, V_c(0.5 s) ≈ 4.97 V.",
            mistakes = listOf("Reversing a polarized electrolytic capacitor on a real board.", "Assuming voltage jumps instantly when power switches on."),
            tryExampleId = "rc_charging",
            curve = ManualCurve(
                "Time (t / τ)", "Voltage (V / Vs)",
                (0..20).map { i ->
                    val x = i / 20f
                    ManualGraphPoint(x, (1.0 - kotlin.math.exp(-x * 5.0)).toFloat())
                }
            )
        ),
        ManualEntry(
            partType = "inductor",
            title = "Inductor",
            family = "Basic",
            definition = "A coil of wire that stores energy in a magnetic field and opposes changes in current. Unit: henry (H).",
            pinsSummary = "Pin 0 (1), Pin 1 (2): coil ends. Optional internal series resistance Rs (Ω).",
            principle = "Changing current creates a changing magnetic flux, inducing a voltage v = L dI/dt that opposes the change (Lenz's law).",
            behavior = "Current cannot jump instantaneously. Initially acts like an open circuit; at DC steady state it acts like a wire (or Rs).",
            formulas = listOf("v(t) = L × dI/dt (V)", "τ = L / R (s)", "I(t) = (V/R) × (1 - e^(-t/τ))", "E = ½ L I² (J)", "X_L = 2πfL (Ω)"),
            workedExample = "10 V across 100 Ω in series with 100 mH: τ = 1 ms. At t = 1 ms, I = 63.2 mA. Final steady current = 100 mA.",
            mistakes = listOf("Opening a live inductive circuit without a flyback diode (high voltage spike).", "Forgetting real coil winding resistance."),
            tryExampleId = "rl_rise",
            curve = ManualCurve(
                "Time (t / τ)", "Current (I / Ifinal)",
                (0..20).map { i ->
                    val x = i / 20f
                    ManualGraphPoint(x, (1.0 - kotlin.math.exp(-x * 5.0)).toFloat())
                }
            )
        ),
        ManualEntry(
            partType = "dc_source",
            title = "DC Voltage Source",
            family = "Basic",
            definition = "Ideal constant voltage supply holding V(+) − V(−) fixed regardless of load current. Unit: volt (V).",
            pinsSummary = "Pin 0 (+): positive terminal. Pin 1 (−): negative return.",
            principle = "Maintains fixed electrical potential difference using an MNA branch-current constraint.",
            behavior = "Supplies whatever current the attached circuit demands. Shorting + directly to − is invalid.",
            formulas = listOf("V(+) - V(-) = V_set", "P_delivered = V_set × I_out"),
            workedExample = "A 12 V DC source across a 1 kΩ resistor delivers 12 mA and 0.144 W.",
            mistakes = listOf("Directly wiring + to − without a load.", "Connecting two different ideal DC voltage sources in parallel."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "device_battery",
            title = "Device Battery",
            family = "Sources",
            definition = "Realistic battery modeled as an ideal EMF in series with an internal resistance r_int.",
            pinsSummary = "Pin 0 (+): positive cell terminal. Pin 1 (−): negative cell terminal.",
            principle = "Real electrochemical cells lose voltage under load due to internal impedance: V_terminal = EMF − I × r_int.",
            behavior = "Drops slightly when heavy loads draw current; maximum power transfer occurs when R_load = r_int.",
            formulas = listOf("V_out = EMF - I × r_int", "I_sc = EMF / r_int"),
            workedExample = "A 3.7 V cell with r_int = 0.15 Ω delivering 2 A drops to 3.40 V at its terminals.",
            mistakes = listOf("Treating real batteries as zero-impedance ideal sources under heavy loads."),
            tryExampleId = "thevenin"
        ),
        ManualEntry(
            partType = "rail",
            title = "Power Rail",
            family = "Basic",
            definition = "Single-pin constant voltage node referenced to ground (e.g. +5 V or +3.3 V).",
            pinsSummary = "Pin 0 (V): output rail node.",
            principle = "Convenient shorthand for an ideal DC voltage source whose negative side is tied to ground.",
            behavior = "Keeps the connected net at the configured voltage relative to ground.",
            formulas = listOf("V(rail) = V_set (relative to GND)"),
            workedExample = "A +5 V rail feeding a 330 Ω resistor and 2 V LED drives (5 − 2)/330 ≈ 9.1 mA.",
            mistakes = listOf("Placing a rail without a ground symbol in the circuit."),
            tryExampleId = "led_resistor"
        ),
        ManualEntry(
            partType = "spst_switch",
            title = "SPST Switch",
            family = "Basic",
            definition = "Single-Pole Single-Throw switch that opens or closes one conductive path.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): switched terminals. Tap to toggle while simulating.",
            principle = "Low resistance when closed (≈0.01 Ω), very high resistance when open (≈1 GΩ).",
            behavior = "Controls current flow immediately when toggled.",
            formulas = listOf("R_closed ≈ 0.01 Ω", "R_open ≈ 1 GΩ"),
            workedExample = "Switching a 5 V rail into a 1 kΩ load alternates load current between 0 mA and 5 mA.",
            mistakes = listOf("Expecting an open switch to drop voltage across a grounded load."),
            tryExampleId = "rc_charging"
        ),
        ManualEntry(
            partType = "led",
            title = "LED",
            family = "Basic",
            definition = "Light-Emitting Diode that conducts one way and emits light proportional to forward current.",
            pinsSummary = "Pin 0 (A, anode): positive side. Pin 1 (K, cathode): negative bar side.",
            principle = "Electroluminescent P-N junction. Recombining electrons and holes release photons above threshold (~1.8–2.2 V).",
            behavior = "Almost zero current below turn-on; current rises exponentially once forward biased. Always use a series resistor.",
            formulas = listOf("R = (V_s - V_f) / I_led", "P_led = V_f × I_led"),
            workedExample = "With V_s = 5 V, V_f ≈ 2.0 V, R = 330 Ω: I = (5 − 2)/330 ≈ 9.1 mA.",
            mistakes = listOf("Connecting an LED directly to a voltage source without a current-limiting resistor.", "Wiring anode and cathode backwards."),
            tryExampleId = "led_resistor"
        ),
        ManualEntry(
            partType = "diode",
            title = "Diode",
            family = "Basic",
            definition = "A two-pin semiconductor (anode, cathode) conducting mainly from anode to cathode.",
            pinsSummary = "Pin 0 (A, anode): triangle base. Pin 1 (K, cathode): vertical bar.",
            principle = "A P-N junction. Forward bias shrinks the depletion region; reverse bias widens it.",
            behavior = "Almost no current below ~0.6 V, then rises steeply following the Shockley equation. Silicon drop ≈ 0.7 V.",
            formulas = listOf("I = I_s × (e^(V/(n V_T)) - 1)", "V_T ≈ 25.85 mV at 300 K", "I ≈ (V_s - 0.7) / R"),
            workedExample = "5 V source, 1 kΩ resistor, silicon diode in series: I ≈ (5 − 0.7)/1000 = 4.3 mA.",
            mistakes = listOf("Omitting a series current-limiting resistor.", "Reversing the cathode band direction."),
            tryExampleId = "half_wave",
            curve = ManualCurve(
                "Voltage Vd (V)", "Current Id (mA)",
                (0..20).map { i ->
                    val x = i / 20f
                    val y = if (x < 0.55f) 0.02f else ((kotlin.math.exp(((x - 0.55f) * 8f).toDouble()) - 1.0) / 36.0).toFloat().coerceIn(0f, 1f)
                    ManualGraphPoint(x, y)
                }
            )
        ),
        ManualEntry(
            partType = "probe",
            title = "Probe",
            family = "Basic",
            definition = "Single-pin voltage test point displaying live voltage relative to ground without loading the circuit.",
            pinsSummary = "Pin 0 (P): attach to any net or pin.",
            principle = "Ideal infinite-impedance measurement tap.",
            behavior = "Shows exact node voltage right on the board and acts as a tidy scope test point.",
            formulas = listOf("V_probe = V(node) - V(GND)"),
            workedExample = "Placing a probe at the midpoint of a 10 V equal divider reads 5.00 V.",
            mistakes = listOf("Leaving the probe floating unconnected."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "voltmeter",
            title = "Voltmeter",
            family = "Meters",
            definition = "Two-pin meter measuring the voltage difference V(+) − V(−) across a component or branch.",
            pinsSummary = "Pin 0 (+), Pin 1 (−): connect in PARALLEL across the part being measured.",
            principle = "Very high input resistance (10 MΩ) so negligible current bypasses the measured circuit.",
            behavior = "Displays signed voltage directly on the schematic symbol.",
            formulas = listOf("V = V(+) - V(-)"),
            workedExample = "Across the lower 1 kΩ resistor of a 10 V divider, the voltmeter reads 5.00 V.",
            mistakes = listOf("Connecting a voltmeter in series with a load (blocks nearly all current)."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "ammeter",
            title = "Ammeter",
            family = "Meters",
            definition = "Two-pin meter measuring electric current flowing from (+) to (−).",
            pinsSummary = "Pin 0 (+), Pin 1 (−): break the wire and insert in SERIES.",
            principle = "Very low shunt resistance (≈0.01 Ω) so voltage drop across the meter is tiny.",
            behavior = "Displays signed current in engineering units (mA, A).",
            formulas = listOf("I = (V(+) - V(-)) / R_shunt"),
            workedExample = "In series with 12 V and two parallel resistors (1 kΩ, 2 kΩ), total ammeter reads 18.0 mA.",
            mistakes = listOf("Connecting an ammeter directly across a voltage source (causes a short circuit!)."),
            tryExampleId = "parallel_currents"
        ),
        ManualEntry(
            partType = "ohmmeter",
            title = "Ohmmeter",
            family = "Meters",
            definition = "Two-pin meter estimating resistance between its leads using a small test current.",
            pinsSummary = "Pin 0 (+), Pin 1 (−): connect across an unpowered part.",
            principle = "Measures V / I across the connected resistance path.",
            behavior = "Reads resistance in Ω, kΩ, or MΩ when no external source drives the node.",
            formulas = listOf("R = V_test / I_test"),
            workedExample = "Across an isolated 1 kΩ resistor, it reads 1.00 kΩ.",
            mistakes = listOf("Measuring resistance in a powered circuit or without isolating parallel branches."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "frequency_meter",
            title = "Frequency Meter",
            family = "Meters",
            definition = "Counts waveform zero-crossings to display signal frequency in Hz, kHz, or MHz.",
            pinsSummary = "Pin 0 (+): signal input. Pin 1 (−): reference (ground).",
            principle = "Measures elapsed time between rising midpoint crossings: f = 1 / T.",
            behavior = "Updates smoothly after at least two complete cycles.",
            formulas = listOf("f = 1 / T (Hz)"),
            workedExample = "On a 1 kHz sine wave (period 1 ms), the frequency meter reads 1.00 kHz.",
            mistakes = listOf("Measuring a pure DC signal (shows 0 Hz or --)."),
            tryExampleId = "timer_555_astable"
        ),
        ManualEntry(
            partType = "text_label",
            title = "Text Label",
            family = "Meters",
            definition = "Non-electrical annotation placed on the board to document notes, nodes, or design formulas.",
            pinsSummary = "No electrical pins.",
            principle = "Purely visual documentation; ignored by the MNA solver.",
            behavior = "Always editable from the selection inspector bar.",
            formulas = listOf("None"),
            workedExample = "Labeling 'V_out = 5.0 V' next to a test point clarifies the schematic.",
            mistakes = listOf("None — labels cannot affect simulation.")
        ),
        ManualEntry(
            partType = "current_source",
            title = "DC Current Source",
            family = "Sources",
            definition = "Ideal independent source forcing a constant current I regardless of voltage across it.",
            pinsSummary = "Pin 0 (+): current leaves/enters per arrow polarity. Pin 1 (−): return.",
            principle = "Stamps a fixed current contribution into the MNA right-hand-side vector.",
            behavior = "Develops whatever voltage is needed (V = I × R) across its attached load.",
            formulas = listOf("I = I_set (constant)", "V = I_set × R_load"),
            workedExample = "A 10 mA current source driving a 1 kΩ resistor develops exactly 10.0 V.",
            mistakes = listOf("Leaving a current source open-circuited (drives voltage to extreme values)."),
            tryExampleId = "parallel_currents"
        ),
        ManualEntry(
            partType = "ac_source",
            title = "AC Sine Source",
            family = "Sources",
            definition = "Sinusoidal voltage source defined by peak amplitude (V_pk), frequency (Hz), DC offset, and phase.",
            pinsSummary = "Pin 0 (+), Pin 1 (−). Note: Amplitude is PEAK voltage (V_pk), so V_rms = V_pk / √2.",
            principle = "Outputs v(t) = offset + amp × sin(2πft + phase).",
            behavior = "Produces smooth harmonic oscillation ideal for filter, RLC, and rectifier labs.",
            formulas = listOf("v(t) = V_off + V_pk sin(2πft + φ)", "V_pp = 2 × V_pk", "V_rms = V_pk / √2 ≈ 0.707 V_pk", "T = 1 / f"),
            workedExample = "V_pk = 2 V at 1 kHz: V_pp = 4 V, T = 1 ms, V_rms = 1.41 V, V_avg = 0 V.",
            mistakes = listOf("Confusing peak amplitude with RMS voltage.", "Choosing a time step too large for high frequencies."),
            tryExampleId = "rc_lowpass",
            curve = sineCurve()
        ),
        ManualEntry(
            partType = "audio_input",
            title = "Audio Signal",
            family = "Sources",
            definition = "Low-voltage sine-wave source for testing audio-frequency circuits.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Same sine model as AC source, pre-set to typical audio test amplitude.",
            behavior = "Safe test input for op-amp amplifiers and active filters.",
            formulas = listOf("v(t) = V_off + V_pk sin(2πft)"),
            workedExample = "Feeding 0.2 V peak into a gain −10 inverting op-amp outputs 2.0 V peak inverted.",
            mistakes = listOf("Overdriving supply-railed amplifiers past their supply rails."),
            tryExampleId = "opamp_inverting",
            curve = sineCurve()
        ),
        ManualEntry(
            partType = "microphone",
            title = "Microphone Input",
            family = "Sources",
            definition = "Small-signal source representing a microphone output at audio frequencies.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Represents the amplified/electret output voltage of a microphone capsule.",
            behavior = "Continuous sine test wave ideal for preamplifier simulation.",
            formulas = listOf("v(t) = V_off + V_pk sin(2π × 440 t)"),
            workedExample = "Into a non-inverting op-amp of gain 11, 0.2 V peak becomes 2.2 V peak.",
            mistakes = listOf("Forgetting DC blocking when biasing single-supply amps."),
            tryExampleId = "opamp_noninverting",
            curve = sineCurve()
        ),
        ManualEntry(
            partType = "square_source",
            title = "Square Wave",
            family = "Sources",
            definition = "Periodic two-level voltage source switching cleanly between +amp and −amp (plus DC offset) at chosen duty cycle.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Transitions sharply every period T = 1/f according to duty fraction (0.01–0.99).",
            behavior = "Rich in odd harmonics (at 50% duty); ideal for digital clocks and transient RC/RL step tests.",
            formulas = listOf("T = 1 / f", "t_high = duty × T"),
            workedExample = "A 1 kHz, 50% duty square wave is high for 0.5 ms and low for 0.5 ms.",
            mistakes = listOf("Setting time/div too wide so edges blend together."),
            tryExampleId = "rc_charging",
            curve = squareCurve()
        ),
        ManualEntry(
            partType = "triangle_source",
            title = "Triangle Wave",
            family = "Sources",
            definition = "Linearly ramping periodic wave alternating between peak and trough symmetrically.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Constant positive slope for half a cycle, constant negative slope for the next half.",
            behavior = "Produces a square wave when differentiated and parabolas when integrated.",
            formulas = listOf("Slew = 4 × V_pk × f (V/s)"),
            workedExample = "5 V peak at 1 kHz has a slew rate of 20,000 V/s (20 mV/µs).",
            mistakes = listOf("Assuming RMS equals V_pk / √2 (triangle RMS is V_pk / √3)."),
            curve = ManualCurve("Time", "Voltage", listOf(ManualGraphPoint(0f, 0.1f), ManualGraphPoint(0.25f, 0.9f), ManualGraphPoint(0.75f, 0.1f), ManualGraphPoint(1f, 0.9f)))
        ),
        ManualEntry(
            partType = "sawtooth_source",
            title = "Sawtooth Wave",
            family = "Sources",
            definition = "Linear ramp up followed by a sharp flyback reset every period.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Used in sweep generators, PWM modulators, and classic synth oscillators.",
            behavior = "Contains both even and odd harmonics decaying as 1/n.",
            formulas = listOf("Slew = 2 × V_pk × f (V/s)", "V_rms = V_pk / √3"),
            workedExample = "5 V peak at 1 kHz ramps at 10,000 V/s across 1 ms.",
            mistakes = listOf("Under-sampling the sharp reset edge on the oscilloscope."),
            curve = ManualCurve("Time", "Voltage", listOf(ManualGraphPoint(0f, 0.1f), ManualGraphPoint(0.48f, 0.9f), ManualGraphPoint(0.5f, 0.1f), ManualGraphPoint(0.98f, 0.9f), ManualGraphPoint(1f, 0.1f)))
        ),
        ManualEntry(
            partType = "pulse_source",
            title = "Pulse Source",
            family = "Sources",
            definition = "Digital-friendly wave swinging between explicit vLow and vHigh levels with adjustable duty cycle.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Holds vHigh for duty × T and vLow for the remainder of the period.",
            behavior = "Ideal for clocks (0 V to 5 V) driving flip-flops, counters, and step responses.",
            formulas = listOf("V_avg = vLow + duty × (vHigh - vLow)"),
            workedExample = "0 V to 5 V at 25% duty gives an average voltage of 1.25 V.",
            mistakes = listOf("Driving logic gates above 5 V without checking thresholds."),
            tryExampleId = "counter_7seg",
            curve = squareCurve()
        ),
        ManualEntry(
            partType = "noise_source",
            title = "Noise Source",
            family = "Sources",
            definition = "Deterministic broadband pseudo-random voltage source for testing filters and SNR.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Injects rapid random amplitude fluctuations bounded by amp.",
            behavior = "Reveals filter attenuation visually on the scope.",
            formulas = listOf("V_peak ≤ amp"),
            workedExample = "Passing 1 V noise through an RC low-pass attenuates high-frequency spikes.",
            mistakes = listOf("Expecting stable triggering on a pure noise signal.")
        ),
        ManualEntry(
            partType = "am_source",
            title = "AM Source",
            family = "Sources",
            definition = "Amplitude-Modulated carrier wave whose envelope varies at modulation frequency fm.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "v(t) = A × (1 + m sin(2πf_m t)) × sin(2πf_c t).",
            behavior = "Envelope expands and shrinks smoothly with modulation index m (0 to 1).",
            formulas = listOf("m = (A_max - A_min) / (A_max + A_min)", "BW = 2 × f_m"),
            workedExample = "5 V carrier at 5 kHz modulated 50% at 500 Hz swings peak envelope between 2.5 V and 7.5 V.",
            mistakes = listOf("Over-modulating (m > 1) causes envelope inversion distortion.")
        ),
        ManualEntry(
            partType = "fm_source",
            title = "FM Source",
            family = "Sources",
            definition = "Frequency-Modulated carrier whose instantaneous frequency shifts up and down with modulation signal.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Constant envelope amplitude; information is carried in frequency deviation Δf.",
            behavior = "Trace cycles compress and stretch horizontally across the scope screen.",
            formulas = listOf("β = Δf / f_m (modulation index)", "BW ≈ 2 × (Δf + f_m)"),
            workedExample = "5 kHz carrier, 500 Hz mod, 1.5 kHz deviation gives β = 3 and sweeps 3.5–6.5 kHz.",
            mistakes = listOf("Setting time/div too short to see multiple modulation envelope cycles.")
        ),
        ManualEntry(
            partType = "wobbulator",
            title = "Sweep Generator",
            family = "Sources",
            definition = "Chirp source sweeping frequency linearly from fStart to fStop over sweep duration T.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Used to visualize frequency response (low-pass, high-pass, RLC resonance) in a single scope capture.",
            behavior = "Amplitude stays constant while frequency climbs continuously.",
            formulas = listOf("df/dt = (fStop - fStart) / T_sweep"),
            workedExample = "Sweeping 100 Hz to 5 kHz over 50 ms reveals an RLC resonance peak at 1.59 kHz.",
            mistakes = listOf("Setting sweep time shorter than filter settling time."),
            tryExampleId = "series_rlc"
        ),
        ManualEntry(
            partType = "solar_cell",
            title = "Solar Cell",
            family = "Sources",
            definition = "Photovoltaic current-limited DC source whose output scales with light level (0–1).",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Photons generate electron-hole pairs creating photocurrent I_ph clamped near open-circuit voltage V_oc.",
            behavior = "At light = 1 it outputs full rated current; at light = 0 current drops to zero.",
            formulas = listOf("P = V × I", "I_out ≈ I_sc × light (below V_oc)"),
            workedExample = "With light = 1.0, I_sc = 50 mA, V_oc = 0.6 V, peak power is roughly 25–30 mW.",
            mistakes = listOf("Expecting higher voltage than V_oc by adding more light alone.")
        ),
        ManualEntry(
            partType = "antenna",
            title = "Antenna",
            family = "Sources",
            definition = "Single-pin RF signal pickup referenced to ground.",
            pinsSummary = "Pin 0 (SIG): connect to tuned LC tank or RF input stage.",
            principle = "Models induced voltage from an incident electromagnetic wave.",
            behavior = "Delivers a small high-frequency sine wave relative to ground.",
            formulas = listOf("v(t) = V_sig × sin(2πft)"),
            workedExample = "0.5 V at 10 kHz injects a clean RF test tone into a resonant circuit.",
            mistakes = listOf("Omitting a ground return path for the receiver stage.")
        )
    )
}
