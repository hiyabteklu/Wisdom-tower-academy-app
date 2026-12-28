# Inputs, Indicators, Loads, and Fuses

> The interface and protective hardware that connects a circuit to human operators and real power limits: `logic_in`, `logic_out`, incandescent `bulb`, `buzzer`, `fuse`, and segment/bar LED displays (`seven_seg`, `fourteen_seg`, `led_bar`).

## Energy conversion and over-current protection

Every component in this group translates electrical energy into either human-readable information (light, sound, logic state) or deliberate self-destruction to keep wiring safe:

- **Incandescent bulb (`bulb`):** heats a thin coiled tungsten filament inside an evacuated or inert-gas glass envelope until it radiates visible black-body light. Tungsten has a strong positive temperature coefficient of resistance ($\alpha \approx 0.0045\,/\text{K}$): real cold filaments measure roughly **one-tenth** their hot operating resistance, drawing a brief high inrush current at turn-on before self-heating raises resistance and caps steady current.
- **Buzzer (`buzzer`):** converts electrical voltage into audible vibration using either an electromagnetic coil pulling a metal diaphragm or a piezoelectric ceramic disc that flexes under an electric field. *Active* buzzers contain a built-in oscillator (apply DC and they buzz at one tone); *passive* buzzers need an external AC/square-wave drive.
- **Fuse (`fuse`):** intentionally inserts the weakest thermal link in a branch—a thin calibrated alloy wire or foil strip—so sustained over-current melts the element open ($I^2 t$ energy heating) before insulation ignites or PCB traces vaporize.
- **Logic input (`logic_in`) and probe (`logic_out`):** a manually toggled $0\,\text{V}$/$5\,\text{V}$ source ($50\,\Omega$ output impedance) and a single-pin visual detector switching HIGH at $\ge 2.5\,\text{V}$.
- **Multi-LED displays (`seven_seg`, `fourteen_seg`, `led_bar`):** pack 7, 14, or 8 individual LEDs into a single housing so digits, alphanumeric characters, or bar graphs read cleanly at a glance. Real seven-segment modules come in **common-cathode** (tie common pin to `GND`, drive segments HIGH) or **common-anode** (tie common pin to `VCC`, pull segments LOW) styles, and **every real segment requires its own series current-limiting resistor**—sharing one resistor across the common pin causes digit `1` (2 segments) to blaze far brighter than digit `8` (7 segments).

## Real-world ratings vs. `PassiveDevices.kt` and `LogicDevices.kt`

Here is what the simulator models for each device, including key simplifications:

- **`BulbDevice`:** starts at default $R_{\text{cold}} = 20\,\Omega$, rated $V_{\text{rated}} = 5\,\text{V}$, and scales resistance smoothly with normalized brightness $b \in [0, 1]$:

$$R_{\text{eff}} = R_{\text{cold}}\,(1 + 0.8\,b)$$

Brightness lags slightly each step (`0.9/0.1` thermal smoothing). While real filaments jump roughly $10\times$ from cold to hot, the simulated bulb climbs only **$1.8\times$** (from $20\,\Omega$ to $36\,\Omega$ at full brightness). Over-voltage burns it out permanently (`BLOWN`) in `Simulator.kt` if voltage across it exceeds **$1.45 \times V_{\text{rated}}$** ($7.25\,\text{V}$ on a $5\,\text{V}$ bulb) for **$3\,\text{ms}$**.
- **`BuzzerDevice`:** modeled as a pure resistor $R$ (default **$32\,\Omega$**). Displays `ON` whenever $|V| \ge$ `threshold` (default **$2.0\,\text{V}$**), regardless of polarity or waveform frequency.
- **`FuseDevice`:** presents **$0.05\,\Omega$** while intact. If $|I|$ stays above its rated current for **$2\,\text{ms}$** accumulated time (cooling at half rate, $0.5\,\Delta t$, when current falls back below rating), it blows permanently to **$1\,\text{T}\Omega$** (`BLOWN`) until you reset the simulation. Real glass cartridge fuses follow an inverse-time $I^2 t$ curve—carrying $110\%$ rated current for hours, blowing at $200\%$ in seconds, and clearing dead shorts in milliseconds—and come in **fast-blow (`F`)** vs. **slow-blow / time-delay (`T`)** ratings to survive motor/capacitor inrush.
- **Displays (`SevenSegDisplayDevice`, `FourteenSegDisplayDevice`, `LedBarDevice`):** referenced internally to ground with built-in pulldowns (**$1\,\text{M}\Omega$** per segment on 7-seg and 14-seg, **$100\,\text{k}\Omega$** per bar LED on the 8-LED bar). Unwired segments stay cleanly dark, and no external series resistors are required inside the simulator.

## Safety, wiring mistakes, and failure checks

**Never place a fuse in parallel** across a power rail—it acts as a $0.05\,\Omega$ dead short and blows immediately. Always place a fuse **in series** on the ungrounded (positive or live) feed, close to the energy source, so it protects the entire downstream wire run. Never drive a $32\,\Omega$ buzzer or $20\,\Omega$ filament bulb directly from a raw microcontroller pin or $50\,\Omega$ logic gate: use an NPN transistor or logic-level MOSFET as a low-side driver (plus a flyback diode across magnetic coil buzzers).

On physical hardware, verify a suspect fuse out of circuit with a continuity beeper or ohmmeter ($<1\,\Omega$ good, `OL` blown)—visual inspection alone misses hairline breaks near the end caps.

## Testing bulb warm-up and fuse protection in the lab

1. Connect a $5\,\text{V}$ DC source directly across a default `bulb` ($20\,\Omega$ cold, $5\,\text{V}$ rated). At steady state, brightness hits $100\%$, resistance settles at $36\,\Omega$, and current reads $139\,\text{mA}$.
2. Insert a `fuse` rated at $0.1\,\text{A}$ in series and reset the simulation. Within $2\,\text{ms}$ the fuse latches open (`BLOWN`) and cuts current to near zero.
3. Raise the fuse rating to $0.25\,\text{A}$ or $1.0\,\text{A}$ and press Reset. The fuse stays closed and the bulb remains lit.
4. Wire seven `logic_in` toggles to pins `a..g` of a `seven_seg` display. Setting `a`, `b`, and `c` HIGH displays `7`; setting `b` and `c` alone displays `1`.

## Worked calculations

### Steady-state bulb power and filament resistance

At $5.0\,\text{V}$ and full brightness ($b = 1$):

$$R_{\text{eff}} = 20\,(1 + 0.8 \times 1) = 36.0\,\Omega \qquad I = \frac{5.0}{36.0} = 138.9\,\text{mA} \qquad P = I^2 R = 0.694\,\text{W}$$

### Buzzer current draw

A default $32\,\Omega$ buzzer driven from a $3.0\,\text{V}$ rail (above its $2.0\,\text{V}$ turn-on threshold):

$$I = \frac{3.0}{32} = 93.75\,\text{mA} \qquad P = \frac{3.0^2}{32} = 0.281\,\text{W}$$

### Sizing a DC load fuse

Protect a $12\,\text{V}$, $24\,\text{W}$ resistive heater or lamp array:

$$I_{\text{nom}} = \frac{P}{V} = \frac{24}{12} = 2.00\,\text{A}$$

Allowing typical $125\%$–$150\%$ continuous derating (so warm ambient temperatures and startup surges never nuisance-trip it), choose a **$3.0\,\text{A}$** fuse—and verify the supply wire gauge can safely carry more than $3\,\text{A}$ continuously. Across the simulator's $0.05\,\Omega$ fuse resistance at $2.0\,\text{A}$, voltage drop is $0.10\,\text{V}$ and dissipation is $0.20\,\text{W}$.
