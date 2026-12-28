# The 555 Timer IC

> An eight-pin mixed-signal timing circuit built from a three-resistor divider, two comparators, an SR flip-flop, a push-pull output driver, and an open-collector discharge switch. Generates precision delays, one-shot pulses, and free-running square waves.

## Five internal blocks cooperating on one clock-free die

Despite producing crisp digital pulses, a 555 timer contains no crystal and no internal oscillator. It measures time indirectly by charging and discharging an external RC network between two supply-proportional trip points. Inside the classic **DIP-8** or **SOIC-8** package sit five blocks:

1. **Resistive voltage divider:** three matched resistors (each $5\,\text{k}\Omega$ in the original bipolar NE555—the origin of the "555" name) strung from `VCC` to `GND`. They establish fixed internal references at $\tfrac{1}{3}V_{CC}$ and $\tfrac{2}{3}V_{CC}$.
2. **Lower comparator (Trigger):** compares `TRIG` against $\tfrac{1}{3}V_{CC}$; whenever `TRIG` drops at or below $\tfrac{1}{3}V_{CC}$, it sets the internal flip-flop.
3. **Upper comparator (Threshold):** compares `THR` against $\tfrac{2}{3}V_{CC}$; whenever `THR` climbs at or above $\tfrac{2}{3}V_{CC}$, it resets the flip-flop.
4. **SR flip-flop and push-pull output (`OUT`):** stores the active state and buffers it to drive external loads (up to roughly $200\,\text{mA}$ on a bipolar NE555). An active-low **`RST`** override resets the flip-flop immediately when pulled below about $0.7\,\text{V}$—so tie `RST` directly to `VCC` whenever reset is unused.
5. **Discharge transistor (`DIS`):** an NPN open-collector switch controlled in sync with the flip-flop. When `OUT` is LOW, `DIS` pulls firmly to `GND` to drain the timing capacitor; when `OUT` is HIGH, `DIS` floats open-circuit.

Because both trip points scale identically with $V_{CC}$, the exponential charging ratio $\Delta V / V_{CC}$ cancels out completely—making the timing frequency remarkably insensitive to slow supply voltage drift. Pin **`CTRL`** exposes the upper $\tfrac{2}{3}V_{CC}$ divider node: usually bypassed to `GND` with a $10\,\text{nF}$ capacitor for noise immunity, it can also accept an external voltage to modulate pulse width or frequency.

## Pinout and bipolar vs. CMOS families

On standard 8-pin chips (and in this lab's `Timer555Device`), the eight pins are `GND` (0), `TRIG` (1), `OUT` (2), `RST` (3), `CTRL` (4), `THR` (5), `DIS` (6), and `VCC` (7). Two broad silicon families dominate real designs:

- **Bipolar (NE555, LM555, SA555):** operates from $4.5\,\text{V}$ to $15$–$18\,\text{V}$ with strong $200\,\text{mA}$ output drive, but draws several milliamperes quiescent current, produces brief high-current shoot-through spikes on `VCC` during output transitions (demanding a nearby $100\,\text{nF}$–$10\,\mu\text{F}$ decoupling capacitor), and swings `OUT` HIGH about $1.3$–$1.7\,\text{V}$ below $V_{CC}$.
- **CMOS (TLC555, LMC555, ICM7555):** runs down to $1.5$–$2\,\text{V}$ with microampere standby current, swings rail-to-rail when lightly loaded, exhibits tiny input bias currents (allowing megohm timing resistors), and runs past $1$–$2\,\text{MHz}$, though with smaller output current capability.

## Astable and monostable timing equations

### Free-running astable oscillator

Wire $R_1$ from `VCC` to `DIS`, $R_2$ from `DIS` to the joined `THR`+`TRIG` node, and capacitor $C$ from that node to `GND`. At steady state, $C$ charges upward through $R_1 + R_2$ from $\tfrac{1}{3}V_{CC}$ to $\tfrac{2}{3}V_{CC}$, then discharges downward through $R_2$ alone (via `DIS`) back to $\tfrac{1}{3}V_{CC}$:

$$t_H = \ln(2)\,(R_1 + R_2)C \qquad t_L = \ln(2)\,R_2 C$$

$$f = \frac{1}{t_H + t_L} = \frac{1}{\ln(2)\,(R_1 + 2R_2)C} \approx \frac{1.44}{(R_1 + 2R_2)C}$$

Duty cycle is always greater than $50\%$ in the standard two-resistor astable circuit:

$$D = \frac{R_1 + R_2}{R_1 + 2R_2}$$

Note the **first-cycle transient**: at power-up $C$ starts completely discharged at $0\,\text{V}$ rather than $\tfrac{1}{3}V_{CC}$, so the very first HIGH pulse lasts $t_{H1} = (R_1 + R_2)C\ln 3 \approx 1.1(R_1 + R_2)C$—about $58.5\%$ longer than every subsequent HIGH pulse. To obtain a duty cycle near or below $50\%$, place a signal diode in parallel with $R_2$ (anode at `DIS`, cathode at `THR`) to bypass $R_2$ during charging, or choose $R_2 \gg R_1$.

### One-shot monostable pulse generator

Wire $R$ from `VCC` to joined `THR`+`DIS`, and $C$ from there to `GND`. Normally `DIS` holds $C$ at $0\,\text{V}$. A brief negative pulse taking `TRIG` below $\tfrac{1}{3}V_{CC}$ sets `OUT` HIGH and releases `DIS`; $C$ then charges from $0\,\text{V}$ to $\tfrac{2}{3}V_{CC}$:

$$t = R C \ln 3 \approx 1.1 R C$$

When `THR` reaches $\tfrac{2}{3}V_{CC}$, `OUT` returns LOW and `DIS` dumps $C$ rapidly back to ground. Note that the trigger pulse must return above $\tfrac{1}{3}V_{CC}$ before $t$ expires, otherwise `OUT` stays latched HIGH until `TRIG` releases.

## Practical pitfalls and failure modes

Leaving $R_1$ out (shorting `DIS` directly to `VCC`) destroys the internal discharge transistor the instant it turns on. Electrolytic timing capacitors above $100\,\mu\text{F}$ suffer leakage current that can prevent $V_C$ from ever reaching $\tfrac{2}{3}V_{CC}$ when paired with large resistors—stalling oscillation permanently. Connecting a piezo buzzer or relay directly to `OUT` without a flyback diode sends inductive kickback into the bipolar output stage. Finally, omitting power-supply decoupling on a bipolar NE555 allows switching current spikes to dip `VCC` and false-trigger neighboring CMOS logic.

## Differences between real chips and `Timer555Device`

The simulator's `Timer555Device` models the exact flip-flop logic and thresholds ($\tfrac{1}{3}V_{CC}$, $\tfrac{2}{3}V_{CC}$, and `RST < GND + 0.7 V`), with these specific simplifications:

- **Conditional divider stamping:** the internal $5\,\text{k}\Omega$ (`VCC`–`CTRL`) and $10\,\text{k}\Omega$ (`CTRL`–`GND`) resistors are added to the circuit matrix **only when `CTRL` is wired**. When `CTRL` is left unconnected, the thresholds are computed mathematically with zero quiescent divider current.
- **Output stage:** `OUT` connects through $50\,\Omega$ straight to exact `VCC` or `GND`, without the bipolar NE555's $1.3$–$1.7\,\text{V}$ high-side dropout.
- **Discharge path:** `DIS` switches between $10\,\Omega$ to `GND` (ON) and $1\,\text{G}\Omega$ (OFF).
- **Idealized speed and limits:** there is no propagation delay, no supply shoot-through spike, no comparator input bias current, and no maximum frequency or over-voltage damage.

## Bench procedure in this lab

1. Connect `VCC` to $+5\,\text{V}$, ground `GND`, and tie `RST` directly to `+5\,\text{V}`.
2. Wire $R_1 = 1\,\text{k}\Omega$ from `VCC` to `DIS`, $R_2 = 10\,\text{k}\Omega$ from `DIS` to `THR`, and join `THR` to `TRIG`.
3. Add $C = 10\,\mu\text{F}$ from `THR`/`TRIG` to `GND`.
4. Place CH1 on `OUT` and CH2 on the capacitor at $2\,\text{V/div}$, $50\,\text{ms/div}$. After a longer initial rise from $0\,\text{V}$, CH2 sweeps cleanly between $1.67\,\text{V}$ and $3.33\,\text{V}$ while CH1 outputs a square wave near $6.87\,\text{Hz}$.

## Worked calculations

### One-shot delay

Monostable with $R = 100\,\text{k}\Omega$ and $C = 10\,\mu\text{F}$:

$$t = 10^5 \times 10^{-5} \times \ln 3 = 1.099\,\text{s} \approx 1.1\,\text{s}$$

### Astable verification (the lab circuit above)

For $R_1 = 1\,\text{k}\Omega$, $R_2 = 10\,\text{k}\Omega$, and $C = 10\,\mu\text{F}$:

$$t_H = 0.69315 \times 11\,\text{k}\Omega \times 10\,\mu\text{F} = 76.25\,\text{ms} \qquad t_L = 0.69315 \times 10\,\text{k}\Omega \times 10\,\mu\text{F} = 69.31\,\text{ms}$$

$$f = \frac{1}{0.07625 + 0.06931} = 6.87\,\text{Hz} \qquad D = \frac{11}{21} = 52.4\%$$

Meanwhile, the initial power-up HIGH pulse from $0\,\text{V}$ takes $t_{H1} = 11\,\text{k}\Omega \times 10\,\mu\text{F} \times \ln 3 = 120.8\,\text{ms}$.

### Designing a $1\,\text{kHz}$ oscillator

Choose $C = 100\,\text{nF}$ and keep $R_1 = 1\,\text{k}\Omega$ so duty cycle stays close to $50\%$:

$$R_1 + 2R_2 = \frac{1}{\ln(2) \times 1000 \times 10^{-7}} = 14.43\,\text{k}\Omega \implies R_2 = 6.71\,\text{k}\Omega$$

Using the standard E12 value $R_2 = 6.8\,\text{k}\Omega$ yields $f = 1/(\ln(2) \times 14.6\,\text{k}\Omega \times 100\,\text{nF}) = 988.2\,\text{Hz}$ and $D = 7.8/14.6 = 53.4\%$.
