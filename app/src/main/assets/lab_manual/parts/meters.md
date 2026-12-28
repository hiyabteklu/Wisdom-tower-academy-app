# Meters and Node Probes

> Non-intrusive virtual test instruments wired directly onto the schematic canvas: `voltmeter`, `ammeter`, `ohmmeter`, `frequency_meter` (`freq_meter`), and single-pin `probe`.

## Measuring a circuit without rewriting it

Every measurement exchanges a tiny amount of energy with the circuit under test. The art of meter design lies in making that disturbance negligible compared with the impedances already present on the board.

- A **voltmeter** measures potential difference between two nodes in **parallel**. To avoid siphoning current around the branch being observed, its input resistance must be far higher than the circuit's Thévenin resistance.
- An **ammeter** measures current flowing through one branch in **series**. Real handheld DMMs place a precision low-value **[[shunt]] resistor** between their current jacks (typically milliohms on the amp range, ohms on the milliamp range) and measure the small millivolt drop across it; an ideal ammeter drops zero volts.
- An **ohmmeter** injects a small, accurately regulated test current into an **unpowered** component and computes resistance directly from the resulting voltage using Ohm's law ($R = V/I_t$).
- A **frequency meter** watches periodic zero- or midpoint-crossings over time without loading the waveform, computing $f = 1/T$.
- A **node probe** records a single node's potential relative to circuit ground ($0\,\text{V}$).

## Exact electrical models inside `MeterDevices.kt`

Knowing the exact impedance each lab meter stamps into the nodal matrix explains every subtle reading you see:

- **`VoltmeterDevice`:** stamps a fixed **$100\,\text{M}\Omega$** (`1e-8 S`) resistance between its `+` and `-` pins—ten times stiffer than a standard $10\,\text{M}\Omega$ handheld DMM. *(Note: older internal code comments mention $10\,\text{M}\Omega$, but the active conductance stamped in the solver is `1e-8 S`, i.e., $100\,\text{M}\Omega$.)* Displays $V_+ - V_-$.
- **`AmmeterDevice`:** implemented as an **ideal `0 V` voltage source** (`0 Ω` shunt impedance, zero burden voltage). Positive current flows into `+` and out of `-`; reversing the leads flips only the sign. *(Older code comments mention $1\,\text{m}\Omega$, while the solver enforces an exact $0\,\text{V}$ branch.)*
- **`OhmmeterDevice`:** injects a fixed **$1\,\text{mA}$** (`1e-3 A`) test current from its `-` terminal internally toward its `+` terminal (flowing *out* of `+` through the external resistor and back into `-`). Displays $(V_+ - V_-)/0.001\,\Omega$. If the computed resistance is negative (for instance, on a powered circuit) or exceeds $100\,\text{M}\Omega$ (an open circuit), the readout shows **`OL`** (over-limit).
- **`FrequencyMeterDevice`:** stamps a **$1\,\text{G}\Omega$** (`1e-9 S`) input resistance, tracks running minimum/maximum levels to compute the midpoint $(V_{\text{low}} + V_{\text{high}})/2$, detects positive-going crossings, and averages up to **16 consecutive periods** for a steady readout. Until it captures at least one full period, it displays dashes.
- **`ProbeDevice`:** completely empty matrix stamp—**strictly infinite impedance**, zero loading even on $100\,\text{G}\Omega$ nodes.

Crucial reminder for AC signals: **the voltmeter, ammeter, and probe display instantaneous DC/transient values, *not* true-RMS.** Put them on a $1\,\text{kHz}$ sine wave and the digits jump around depending on simulation step phase. Switch to the **oscilloscope** for AC amplitudes, phase, and RMS calculations.

## Real DMM safety, burden voltage, and common mistakes

On a real bench, plugging an **ammeter in parallel** across a voltage supply creates a dead short straight through the shunt—blowing the meter's internal HRC fuse (or tripping a supply, or causing an arc flash on mains circuits). Conversely, wiring a **voltmeter in series** injects tens of megohms into the loop and starves the load of current.

Never connect an **ohmmeter across a live circuit**: external currents add to or fight the test current, producing bogus negative or wildly inflated readings and risking damage to older analog meters. Finally, watch **burden voltage** on real ammeters measuring low-voltage battery rails: a handheld meter's `mA` range can easily insert $1$–$10\,\Omega$ in series, dropping tenths of a volt at tens of milliamperes and browning out a sensitive microcontroller.

## Hands-on check inside the lab

1. Wire a $10\,\text{V}$ DC source across two $1\,\text{k}\Omega$ resistors in series with a ground at the negative end.
2. Place a `voltmeter` across the lower resistor (reads $5.00\,\text{V}$) and insert an `ammeter` in series with the upper resistor (reads $5.00\,\text{mA}$).
3. Disconnect one $1\,\text{k}\Omega$ resistor completely from the circuit and connect an `ohmmeter` across its two ends; $1\,\text{mA}$ develops $1.00\,\text{V}$, so it reads $1.00\,\text{k}\Omega$.
4. Wire a `frequency_meter` across a $1\,\text{kHz}$ sine or square source; after one full millisecond cycle completes, it locks onto $1.00\,\text{kHz}$.

## Worked calculations

### Voltmeter loading error: $10\,\text{M}\Omega$ vs. $100\,\text{M}\Omega$

Measure the midpoint of two $10\,\text{M}\Omega$ resistors connected across a $10\,\text{V}$ supply (true unloaded midpoint: $5.00\,\text{V}$).

With a standard real **$10\,\text{M}\Omega$** handheld DMM, the meter parallels the lower resistor to form $10\,\text{M}\Omega \parallel 10\,\text{M}\Omega = 5.00\,\text{M}\Omega$:

$$V_{\text{DMM}} = 10 \times \frac{5.00}{10.0 + 5.00} = 3.33\,\text{V}$$

That is a severe **$-33.3\%$ loading error**! With this lab's **`100 MΩ`** `VoltmeterDevice`, the parallel pair drops only to $(10 \times 100)/(10 + 100) = 9.091\,\text{M}\Omega$:

$$V_{\text{lab}} = 10 \times \frac{9.091}{10.0 + 9.091} = 4.76\,\text{V}$$

Much better ($-4.76\%$ error), yet still noticeably below $5.00\,\text{V}$—showing why high-impedance dividers require FET-input buffers or the simulator's infinite-impedance `probe`.

### Designing a real ammeter shunt

Pick a shunt resistor that produces a $50\,\text{mV}$ full-scale drop at $2.0\,\text{A}$:

$$R_{\text{shunt}} = \frac{0.050\,\text{V}}{2.0\,\text{A}} = 25\,\text{m}\Omega \qquad P = I^2 R = (2.0)^2(0.025) = 0.10\,\text{W}$$

Choose at least a $0.25\,\text{W}$ or $0.5\,\text{W}$ precision four-terminal (Kelvin) shunt resistor to keep self-heating drift small.

### Period-to-frequency conversion

If `FrequencyMeterDevice` times an average period of $T = 4.0\,\text{ms}$ across rising crossings:

$$f = \frac{1}{0.004\,\text{s}} = 250\,\text{Hz}$$
