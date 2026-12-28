# Logic Gates and Standard Gate ICs

> Voltage-domain switches implementing Boolean algebra in hardware. Covers single-function gates (NOT, Buffer, AND, OR, NAND, NOR, XOR, XNOR), 4-input gates, Schmitt-trigger inputs, and the 74xx/40xx gate families.

## Translating voltage bands into ones and zeros

A digital gate is an analog transistor circuit operated strictly at its extremes so small voltage variations cannot accumulate into data errors. In **CMOS** (Complementary MOS), every stage pairs pull-up **PMOS** transistors connected to $V_{DD}$ against pull-down **NMOS** transistors connected to `GND`. In steady state one network conducts while the other sits open, so static quiescent current is tiny—power flows mainly during transitions when gate and wiring capacitances charge and discharge ($P_{\text{dyn}} = C V_{DD}^2 f$).

Noise immunity comes from the **noise margin**: an output promises voltages tight against the rails ($V_{OH}$ near $V_{DD}$, $V_{OL}$ near $0\,\text{V}$), while an input accepts a wider band ($V_{IH}$ and $V_{IL}$). Anything in the forbidden middle zone between $V_{IL}$ and $V_{IH}$ gives an undefined transition region where both PMOS and NMOS stacks can conduct simultaneously, spiking supply current.

## Real logic families vs. the lab's unified 5 V model

On real benches, family prefixes tell you supply range and electrical rules:

- **74LS (Low-power Schottky TTL):** bipolar NPN/PNP internals, strict $5.0\,\text{V} \pm 5\%$ supply, $V_{IL} \le 0.8\,\text{V}$, $V_{IH} \ge 2.0\,\text{V}$. An unconnected TTL input tends to drift HIGH, though tying it explicitly is safer.
- **74HC / 74HCT (High-speed CMOS):** $2$–$6\,\text{V}$ supply (74HCT is $5\,\text{V}$ with TTL-compatible input thresholds). Extremely high input impedance ($>10^{12}\,\Omega$); **never leave a CMOS input floating**, because static charge biases it into the linear region and burns excessive current or triggers oscillation.
- **CD4000 series (4001, 4011, 4071, 4081, 4093…):** older metal-gate CMOS running comfortably from $3\,\text{V}$ to $15\,\text{V}$—slower than 74HC (tens to hundreds of nanoseconds delay) but ideal for battery and $9$–$12\,\text{V}$ circuits.

Every digital gate in this simulator (`LogicGateDevice`) uses a single unified standard: **`0 V` LOW**, **`5 V` HIGH**, **`2.5 V` switching threshold**, **`50 Ω` output resistance**, **no power-supply pins needed**, and a **one-simulation-step propagation delay** (new output values take effect after `commit` on the next step).

One critical discrepancy deserves flagging explicitly: **the open-collector parts `ic_7401` (NAND) and `ic_7409` (AND) are modeled here as ordinary push-pull `50 Ω` `LogicGateDevice` outputs, *not* true open-collector transistors.** On a real PCB, open-collector outputs can only pull LOW and rely on an external pull-up resistor to go HIGH (allowing wired-AND connections or level shifting to higher voltages). Do not wire two simulated `ic_7401` outputs together expecting wired-AND—they will fight directly as push-pull drivers!

## Boolean functions, truth tables, and De Morgan equivalence

$$\begin{array}{c|c|c} \text{Gate} & \text{Algebraic form} & \text{Words} \\ \hline \text{NOT} & \overline{A} & \text{Inverts the input} \\ \text{Buffer} & A & \text{Copies level with fresh drive} \\ \text{AND} & AB & \text{High only if all inputs are 1} \\ \text{OR} & A + B & \text{High if any input is 1} \\ \text{NAND} & \overline{AB} & \text{Low only if all inputs are 1} \\ \text{NOR} & \overline{A + B} & \text{Low if any input is 1} \\ \text{XOR} & A \oplus B & \text{High when inputs differ (odd parity)} \\ \text{XNOR} & \overline{A \oplus B} & \text{High when inputs match (even parity)} \end{array}$$

For two inputs across all four combinations:

$$\begin{array}{cc|cccccc} A & B & \text{AND} & \text{OR} & \text{NAND} & \text{NOR} & \text{XOR} & \text{XNOR} \\ \hline 0 & 0 & 0 & 0 & 1 & 1 & 0 & 1 \\ 0 & 1 & 0 & 1 & 1 & 0 & 1 & 0 \\ 1 & 0 & 0 & 1 & 1 & 0 & 1 & 0 \\ 1 & 1 & 1 & 1 & 0 & 0 & 0 & 1 \end{array}$$

Four-input variants (`gate_and4`, `gate_or4`, `gate_nand4`, `gate_nor4`, plus 3-/4-input 74xx/40xx equivalents) extend the exact same rule across all inputs: AND outputs 1 only for all-1s; OR outputs 0 only for all-0s. **NAND and NOR are functionally universal**: tying a NAND's inputs together builds NOT, and combining NANDs reproduces AND, OR, XOR, and flip-flops. [[De Morgan's laws]] make conversions mechanical—break the inversion bar and swap AND with OR:

$$\overline{AB} = \overline{A} + \overline{B} \qquad \overline{A + B} = \overline{A}\,\overline{B}$$

## Schmitt-trigger hysteresis (`schmitt_not`, `schmitt_nand`, `ic_7414`, `ic_7424`, `ic_4093`)

A slow ramp from a capacitor or a noisy mechanical switch hovering near $2.5\,\text{V}$ crosses an ordinary single-threshold gate multiple times, creating rapid unwanted output bursts called chatter. A [[Schmitt trigger]] separates the rising and falling trip points using internal positive feedback. In `SchmittDevice`, the input must rise to **$\ge 3.4\,\text{V}$** before switching to the active-high input state, and then must fall all the way down to **$\le 1.6\,\text{V}$** before switching back—a **$1.8\,\text{V}$ hysteresis dead band**. Once the threshold snaps, small noise ripples smaller than $1.8\,\text{V}$ are ignored completely. Pairing a `schmitt_not` with an RC feedback loop ($R$ from output to input, $C$ from input to ground) creates a reliable single-gate relaxation oscillator.

## Real-world wiring hazards and failure checks

Joining two active push-pull outputs together creates **bus contention**: if one drives HIGH and the other drives LOW, both output transistors short `VCC` directly to `GND`, heating the chip and producing an invalid voltage near mid-rail. Always use proper multiplexing, tri-state buffers, or genuine open-collector/open-drain outputs with pull-ups. In CMOS layouts, always place a $100\,\text{nF}$ ceramic decoupling capacitor directly between each IC's `VCC` and `GND` pins to supply brief switching current spikes. When troubleshooting a stuck gate on hardware, verify supply voltage at the package pins first, check that no input floats near mid-rail, and compare input vs. output states directly against the truth table using a logic probe or oscilloscope.

## Testing drive strength and truth tables in this lab

1. Place two `logic_in` toggles, a `gate_and2`, and a `logic_out` probe, plus a `ground`.
2. Step the inputs through `00`, `01`, `10`, and `11` while watching the probe light up only on `11`.
3. Put CH1 on output `Y` at $2\,\text{V/div}$: HIGH measures $5.0\,\text{V}$ unloaded (2.5 divisions).
4. Swap in `schmitt_not`, drive its input with a $2.5\,\text{V}$ amplitude, $2.5\,\text{V}$ offset sine wave at $100\,\text{Hz}$, and overlay CH1 (input) and CH2 (output). Notice that the output drops LOW only when the rising sine reaches $3.4\,\text{V}$ and rises HIGH only when the falling sine crosses $1.6\,\text{V}$.

## Worked calculations

### Loading a simulated gate output

Because every `LogicGateDevice` has an internal $50\,\Omega$ output resistance, driving a red LED ($V_F \approx 1.8\,\text{V}$) through a $330\,\Omega$ series resistor produces:

$$I = \frac{5.0 - 1.8}{330 + 50} = 8.42\,\text{mA}$$

and the gate pin itself sags slightly from $5.0\,\text{V}$ to $5.0 - (0.00842)(50) = 4.58\,\text{V}$—still comfortably above the $2.5\,\text{V}$ logic threshold for any downstream gate. By contrast, loading the output heavily with $200\,\Omega$ to ground drops `Y` to $5 \times 200 / (200 + 50) = 4.00\,\text{V}$.

### Algebraic simplification

Reduce $Y = AB + A\overline{B} + \overline{A}B$:

$$Y = A(B + \overline{B}) + \overline{A}B = A + \overline{A}B = A + B$$

The redundant product term $A\overline{B}$ disappears because factoring out $A$ cancels $B$ cleanly.

### Universal NAND realization

To build `OR` from 2-input NAND gates alone, apply De Morgan's law: $A + B = \overline{\overline{A}\,\overline{B}}$. Invert $A$ with one NAND (inputs tied together), invert $B$ with a second NAND, and feed both results into a third NAND—three gates total.
