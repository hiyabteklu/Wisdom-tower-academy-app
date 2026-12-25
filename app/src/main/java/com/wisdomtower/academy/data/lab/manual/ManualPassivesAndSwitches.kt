package com.wisdomtower.academy.data.lab.manual

/** Offline manuals: Passive extras, Switches, and Diodes families. */
object ManualPassivesAndSwitches {
    private fun diodeCurve() = ManualCurve(
        "Voltage (V)", "Current (mA)",
        (0..20).map { i ->
            val x = i / 20f
            val y = if (x < 0.55f) 0.01f else ((kotlin.math.exp(((x - 0.55f) * 8f).toDouble()) - 1.0) / 36.0).toFloat().coerceIn(0f, 1f)
            ManualGraphPoint(x, y)
        }
    )

    val entries: List<ManualEntry> = listOf(
        ManualEntry(
            partType = "potentiometer",
            title = "Potentiometer",
            family = "Passive",
            definition = "Three-terminal variable resistor divider with a movable wiper dividing total R into R1 and R2.",
            pinsSummary = "Pin 0 (T, top), Pin 1 (W, wiper), Pin 2 (B, bottom).",
            principle = "Sliding the wiper splits total resistance into pos×R and (1−pos)×R.",
            behavior = "Acts as an adjustable voltage divider when T and B are tied across a supply.",
            formulas = listOf("V_wiper = V_T × (1 - pos) (when B = GND)", "R_TW = pos × R", "R_WB = (1 - pos) × R"),
            workedExample = "10 kΩ pot across 10 V at pos = 0.5 yields 5.0 V at the wiper.",
            mistakes = listOf("Drawing heavy current from the wiper (loads down the divider ratio)."),
            tryExampleId = "voltage_divider"
        ),
        ManualEntry(
            partType = "bulb",
            title = "Incandescent Bulb",
            family = "Passive",
            definition = "Resistive filament lamp whose brightness and resistance increase with applied voltage.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): non-polarized.",
            principle = "Current heats a tungsten filament until it glows. Resistance rises up to ~1.8× cold resistance.",
            behavior = "Shows live glow percentage on the board; warns if driven well above rated voltage.",
            formulas = listOf("P = V² / R_eff", "Brightness ∝ |V| / V_rated"),
            workedExample = "A 5 V, 20 Ω bulb glows at 100% on 5 V, warming up to reduce surge current.",
            mistakes = listOf("Over-volting past rated V (triggers overload warning)."),
            tryExampleId = "parallel_currents"
        ),
        ManualEntry(
            partType = "buzzer",
            title = "Buzzer",
            family = "Passive",
            definition = "Resistive acoustic indicator that reads ON once voltage across it exceeds its drive threshold.",
            pinsSummary = "Pin 0 (+), Pin 1 (−).",
            principle = "Electromagnetic/piezo coil draws current and sounds above threshold voltage.",
            behavior = "Displays ON/OFF badge live on the schematic.",
            formulas = listOf("I = V / R_coil"),
            workedExample = "A 32 Ω, 2 V buzzer connected to 5 V draws ~156 mA and reads ON.",
            mistakes = listOf("Driving a low-resistance buzzer straight from a weak logic pin without a transistor.")
        ),
        ManualEntry(
            partType = "fuse",
            title = "Fuse",
            family = "Passive",
            definition = "Sacrificial protection link that opens permanently if current stays above rating for > 2 ms.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): placed in series with the supply.",
            principle = "Resistive heating melts the internal wire element during an overcurrent fault.",
            behavior = "0.05 Ω while OK; jumps to 1 TΩ (open) when BLOWN.",
            formulas = listOf("Trips when |I| > I_rating for t ≥ 2 ms"),
            workedExample = "A 1 A fuse carrying 2 A trips to BLOWN after 2 ms, halting fault current.",
            mistakes = listOf("Resetting without fixing the underlying short circuit first.")
        ),
        ManualEntry(
            partType = "thermistor",
            title = "Thermistor (NTC)",
            family = "Passive",
            definition = "Negative Temperature Coefficient resistor whose resistance falls exponentially as temperature rises.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): non-polarized.",
            principle = "Heat excites more charge carriers inside the ceramic semiconductor, lowering resistance.",
            behavior = "At 25 °C it equals R@25C; warmer lowers R, colder raises R.",
            formulas = listOf("R(T) ≈ R₀ × e^(-0.035 × (T - 25))"),
            workedExample = "A 10 kΩ NTC drops to about 4.2 kΩ at 50 °C.",
            mistakes = listOf("Assuming resistance changes linearly with temperature.")
        ),
        ManualEntry(
            partType = "photoresistor",
            title = "Photoresistor (LDR)",
            family = "Passive",
            definition = "Light-Dependent Resistor whose resistance drops sharply as light intensity rises.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): non-polarized.",
            principle = "Incoming photons free electrons in the semiconductor strip, increasing conductivity.",
            behavior = "High resistance (~100 kΩ) in the dark; drops to ~2 kΩ in bright light.",
            formulas = listOf("R ≈ R_dark × (1 - 0.98 × light) + 200 Ω"),
            workedExample = "In a divider with 10 kΩ, shining light swings the midpoint voltage dramatically.",
            mistakes = listOf("Expecting instant microsecond response (real LDRs take milliseconds).")
        ),
        ManualEntry(
            partType = "varistor",
            title = "Varistor (MOV)",
            family = "Passive",
            definition = "Symmetric voltage-dependent surge protector that clamps high transients.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): connected across the protected line.",
            principle = "Grain boundaries inside zinc oxide conduct sharply above the clamp voltage.",
            behavior = "Acts open (10 MΩ) below clamp V and low impedance (10 Ω) above it.",
            formulas = listOf("R ≈ 10 MΩ (|V| ≤ V_clamp)", "R ≈ 10 Ω (|V| > V_clamp)"),
            workedExample = "A 12 V varistor sits quiet at 9 V and shunts spikes above 12 V.",
            mistakes = listOf("Placing in series instead of parallel across the supply.")
        ),
        ManualEntry(
            partType = "memristor",
            title = "Memristor",
            family = "Passive",
            definition = "Two-terminal nonlinear resistor whose resistance remembers the charge that passed through it.",
            pinsSummary = "Pin 0 (1), Pin 1 (2).",
            principle = "Internal state drifts between R_on and R_off in proportion to integrated current.",
            behavior = "Exhibits pinched hysteresis under AC drive and retains resistance readout on the board.",
            formulas = listOf("R(x) = R_off(1 - x) + R_on·x"),
            workedExample = "Starts halfway between 100 Ω and 10 kΩ (~5.05 kΩ) and shifts with current direction.",
            mistakes = listOf("Expecting resistance to stay constant over time under DC bias.")
        ),
        ManualEntry(
            partType = "crystal",
            title = "Quartz Crystal",
            family = "Passive",
            definition = "Piezoelectric resonator used to set ultra-stable oscillator frequencies.",
            pinsSummary = "Pin 0 (1), Pin 1 (2).",
            principle = "Mechanical vibration couples to electrical resonance with a very high quality factor Q.",
            behavior = "Modeled as a narrow-impedance resonant element tuned to f.",
            formulas = listOf("f_0 = 1 / (2π √(L_m C_m))"),
            workedExample = "A 1 MHz crystal anchors microcontroller and clock oscillator frequencies.",
            mistakes = listOf("Omitting load capacitors on a physical Pierce oscillator.")
        ),
        ManualEntry(
            partType = "push_switch",
            title = "Push Button",
            family = "Switches",
            definition = "Momentary SPST button toggled between open and pressed states.",
            pinsSummary = "Pin 0 (1), Pin 1 (2). Tap to toggle state.",
            principle = "Normally open contact that closes when pressed.",
            behavior = "Allows trigger pulses or manual resets in digital and analog circuits.",
            formulas = listOf("R_closed ≈ 0.01 Ω", "R_open ≈ 1 GΩ"),
            workedExample = "Wiring a button to pull a flip-flop reset pin low resets a counter immediately.",
            mistakes = listOf("Forgetting a pull-up or pull-down resistor on a logic input.")
        ),
        ManualEntry(
            partType = "spdt_switch",
            title = "SPDT Switch",
            family = "Switches",
            definition = "Single-Pole Double-Throw switch routing common pin C to either throw A or throw B.",
            pinsSummary = "Pin 0 (C, common), Pin 1 (A), Pin 2 (B).",
            principle = "Toggle directs one signal between two alternate paths.",
            behavior = "Never connects A and B together; smoothly switches path on tap.",
            formulas = listOf("pos = 0: C ↔ A", "pos = 1: C ↔ B"),
            workedExample = "Selecting between +5 V (charge) and GND (discharge) on an RC capacitor lab.",
            mistakes = listOf("Leaving the unused throw floating when the load needs a defined state."),
            tryExampleId = "rc_charging"
        ),
        ManualEntry(
            partType = "dpdt_switch",
            title = "DPDT Switch",
            family = "Switches",
            definition = "Double-Pole Double-Throw switch: two linked SPDT switches moved simultaneously.",
            pinsSummary = "Pole 1: C1(0), A1(1), B1(2). Pole 2: C2(3), A2(4), B2(5).",
            principle = "Reverses polarity on motors or switches stereo audio pairs together.",
            behavior = "Both poles always share the same position.",
            formulas = listOf("pos = 0: C1↔A1, C2↔A2", "pos = 1: C1↔B1, C2↔B2"),
            workedExample = "Cross-wiring A1↔B2 and B1↔A2 creates a motor direction-reversing switch.",
            mistakes = listOf("Mixing up pole 1 and pole 2 pins causing accidental short circuits.")
        ),
        ManualEntry(
            partType = "relay",
            title = "Electromechanical Relay",
            family = "Switches",
            definition = "Isolated switch whose SPDT contacts flip when coil voltage reaches pull-in threshold.",
            pinsSummary = "Coil: C+(0), C−(1). Contacts: COM(2), NC(3), NO(4).",
            principle = "Current through the coil creates a magnetic field that pulls the armature from NC to NO.",
            behavior = "Completely galvanically isolates low-voltage control from high-current load.",
            formulas = listOf("I_coil = V_coil / R_coil", "Pulls in when |V_coil| ≥ V_pull"),
            workedExample = "A 5 V drive on a 100 Ω, 3.5 V pull-in relay draws 50 mA and switches COM from NC to NO.",
            mistakes = listOf("Omitting a flyback diode across a real inductive relay coil.")
        ),
        ManualEntry(
            partType = "rgb_led",
            title = "RGB LED",
            family = "Diodes",
            definition = "Common-cathode package combining Red, Green, and Blue LEDs to mix colors.",
            pinsSummary = "Pin 0 (K, common cathode), Pin 1 (R), Pin 2 (G), Pin 3 (B).",
            principle = "Each color channel is an independent LED sharing one cathode return.",
            behavior = "Varying current in R, G, B mixes arbitrary light colors.",
            formulas = listOf("R_ch = (V_s - V_f,ch) / I_ch"),
            workedExample = "With separate 330 Ω resistors on R, G, B at 5 V, each channel lights safely.",
            mistakes = listOf("Sharing a single series resistor across all three colors (brightness shifts unevenly)."),
            tryExampleId = "led_resistor"
        ),
        ManualEntry(
            partType = "schottky",
            title = "Schottky Diode",
            family = "Diodes",
            definition = "Metal-semiconductor diode with low forward drop (~0.2–0.3 V) and fast switching.",
            pinsSummary = "Pin 0 (A, anode), Pin 1 (K, cathode).",
            principle = "Uses a metal-silicon barrier instead of a P-N junction, reducing stored charge.",
            behavior = "Turns on earlier than silicon diodes with less wasted heat.",
            formulas = listOf("V_f ≈ 0.25–0.35 V"),
            workedExample = "At 5 V with 1 kΩ, I ≈ (5 − 0.3)/1000 ≈ 4.7 mA.",
            mistakes = listOf("Using Schottky diodes where very low reverse leakage is required."),
            tryExampleId = "half_wave",
            curve = diodeCurve()
        ),
        ManualEntry(
            partType = "zener",
            title = "Zener Diode",
            family = "Diodes",
            definition = "Voltage-regulating diode designed to operate stably in reverse breakdown at V_z.",
            pinsSummary = "Pin 0 (A, anode), Pin 1 (K, cathode — connect K to + for regulation).",
            principle = "Heavily doped junction enters controlled reverse breakdown cleanly at V_z.",
            behavior = "Forward biased: ~0.7 V drop. Reverse biased: clamps near V_z.",
            formulas = listOf("I_total = (V_s - V_z) / R_s", "I_load = V_z / R_load", "I_z = I_total - I_load"),
            workedExample = "12 V, 470 Ω, 5.1 V Zener, 1 kΩ load: I_total = 14.7 mA, I_load = 5.1 mA, I_z = 9.6 mA.",
            mistakes = listOf("Mounting the Zener forward-biased (regulates at 0.7 V instead of V_z).", "Exceeding power rating."),
            tryExampleId = "zener_regulator",
            curve = diodeCurve()
        ),
        ManualEntry(
            partType = "varactor",
            title = "Varactor Diode",
            family = "Diodes",
            definition = "Voltage-controlled variable capacitor diode operated in reverse bias.",
            pinsSummary = "Pin 0 (A), Pin 1 (K).",
            principle = "Reverse voltage widens the depletion region, reducing junction capacitance.",
            behavior = "Used for electronic tuning of radio oscillators and filters.",
            formulas = listOf("C(V_r) ≈ C_0 / √(1 + V_r / V_j)"),
            workedExample = "Increasing reverse bias from 1 V to 9 V lowers capacitance to tune upward in frequency.",
            mistakes = listOf("Allowing the diode to become forward-biased during tuning.")
        ),
        ManualEntry(
            partType = "photodiode",
            title = "Photodiode",
            family = "Diodes",
            definition = "Light-sensing diode generating reverse photocurrent proportional to illumination.",
            pinsSummary = "Pin 0 (A), Pin 1 (K).",
            principle = "Absorbed photons create electron-hole pairs swept apart by the depletion field.",
            behavior = "Higher light parameter increases reverse current cleanly for fast optical sensing.",
            formulas = listOf("I_total = I_diode - I_photo"),
            workedExample = "Into a transimpedance op-amp, photocurrent converts directly into a linear voltage.",
            mistakes = listOf("Expecting large current without amplification.")
        ),
        ManualEntry(
            partType = "diode_bridge",
            title = "Bridge Rectifier",
            family = "Diodes",
            definition = "Four diodes arranged in a diamond to convert AC into full-wave pulsating DC.",
            pinsSummary = "AC1(0), +(1), AC2(2), −(3).",
            principle = "Two diodes conduct on each half-cycle, routing current through the load in the same direction.",
            behavior = "Output peak equals V_pk − 2 × V_f (≈ V_pk − 1.4 V for silicon).",
            formulas = listOf("V_out,pk ≈ V_in,pk - 1.4 V", "f_ripple = 2 × f_in"),
            workedExample = "With a 10 V peak sine input, the rectified peak across the load is about 8.6 V.",
            mistakes = listOf("Grounding both AC2 and DC− simultaneously (shorts a bridge diode!)."),
            tryExampleId = "bridge_rectifier"
        ),
        ManualEntry(
            partType = "tunnel_diode",
            title = "Tunnel Diode",
            family = "Diodes",
            definition = "Heavily doped diode exhibiting negative differential resistance at low forward voltage.",
            pinsSummary = "Pin 0 (A), Pin 1 (K).",
            principle = "Quantum tunneling produces a current peak followed by a valley as voltage climbs.",
            behavior = "Useful for high-frequency oscillators and fast switching demonstrations.",
            formulas = listOf("dI/dV < 0 inside negative-resistance region"),
            workedExample = "Biasing in the negative-slope region sustains oscillation across an LC tank.",
            mistakes = listOf("Assuming current rises monotonically at every voltage.")
        ),
        ManualEntry(
            partType = "scr",
            title = "SCR (Thyristor)",
            family = "Diodes",
            definition = "Latching controlled rectifier triggered into conduction by a gate pulse.",
            pinsSummary = "Pin 0 (A), Pin 1 (K), Pin 2 (G, gate).",
            principle = "Once gated ON while forward biased, it stays latched until anode current drops near zero.",
            behavior = "Common in DC crowbars, soft-starters, and AC power control.",
            formulas = listOf("Conducts A→K after gate pulse until I < I_hold"),
            workedExample = "A brief gate pulse switches a DC lamp on permanently until power is removed.",
            mistakes = listOf("Trying to turn off an SCR simply by pulling the gate low.")
        ),
        ManualEntry(
            partType = "diac",
            title = "DIAC",
            family = "Diodes",
            definition = "Bidirectional trigger diode that breaks over symmetrically at ±V_break.",
            pinsSummary = "Pin 0 (1), Pin 1 (2): non-polarized.",
            principle = "Blocks current in both polarities until voltage crosses breakover voltage (default 30 V).",
            behavior = "Often paired with a TRIAC for clean AC phase-angle triggering.",
            formulas = listOf("Conducts when |V| ≥ V_break"),
            workedExample = "Stays high-impedance up to 30 V, then fires a crisp pulse into a TRIAC gate.",
            mistakes = listOf("Using a DIAC expecting rectification (it conducts symmetrically).")
        ),
        ManualEntry(
            partType = "triac",
            title = "TRIAC",
            family = "Diodes",
            definition = "Bidirectional AC latching switch controllable in both positive and negative half-cycles.",
            pinsSummary = "Pin 0 (MT1), Pin 1 (MT2), Pin 2 (G, gate).",
            principle = "Equivalent to two anti-parallel SCRs sharing a single gate terminal.",
            behavior = "Ideal for AC dimmers, heaters, and motor speed control.",
            formulas = listOf("Conducts both directions when triggered; turns off at AC zero-crossing"),
            workedExample = "A gate trigger pulse enables full-cycle AC power flow to a resistive load.",
            mistakes = listOf("Using a TRIAC expecting clean DC turn-off without commutating current.")
        )
    )
}
