# Operational Amplifiers

> A very high gain amplifier of the difference between two inputs. Pins are non-inverting input (+), inverting input (-) and output. The railed version adds supply pins V+ and V-.

## What it is and how it is built

An op-amp is an integrated circuit with many transistors. It has a differential input stage, a high gain stage and an output stage that can drive a load.

## The physics

The input pair compares the two input voltages by steering a fixed current between two transistors. The later stages enlarge that small imbalance. The energy for the output comes from the **supply pins**, not from the input signal.

## The equation

$$v_o = A_{OL}(v_+ - v_-)$$

where the [[open loop gain]] $A_{OL}$ is $10^5$ in our model. Because $A_{OL}$ is so large, with [[negative feedback]] the two inputs settle almost equal:

$$v_+ \approx v_- \qquad i_+ = i_- = 0$$

For an inverting amplifier, the currents at the $-$ node give

$$\frac{v_{in}}{R_{in}} = -\frac{v_o}{R_f} \qquad \frac{v_o}{v_{in}} = -\frac{R_f}{R_{in}}$$

For a non-inverting amplifier, the $-$ input sees a divider of $v_o$:

$$v_{in} = v_o\frac{R_g}{R_g + R_f} \qquad \frac{v_o}{v_{in}} = 1 + \frac{R_f}{R_g}$$

All voltages are in volts and resistors in ohms.

## Behaviour

**DC:** with feedback the gain is set by resistors. Without feedback the output goes to one extreme, which makes a comparator.

**Switch-on transient:** our model responds instantly.

**AC:** our gain is the same at every frequency.

**Ideal and railed:** the ideal part has **no voltage limit** at all. The railed part cannot go beyond the voltages on V+ and V-.

## Real parts and our model

- Real gain falls as frequency rises, set by the [[gain bandwidth product]].
- Real outputs change no faster than the [[slew rate]].
- Real parts have offset voltage, small input currents and limited output current.
- Many real outputs stop a volt or more short of the supplies. Our railed part reaches them.
- Ours has no offset, no bandwidth limit and no slew limit.

## Measure it here

1. Ground the $+$ input.
2. Connect $1\,\text{k}\Omega$ from a sine source to the $-$ input and $10\,\text{k}\Omega$ from output to $-$.
3. Set the source to $0.2\,\text{V}$ at $1\,\text{kHz}$.
4. CH1 on the output, CH2 on the input, $1\,\text{V/div}$ and $200\,\mu\text{s/div}$.
5. CH1 peaks at $2\,\text{V}$ and is upside down compared with CH2.

## Worked examples

### 1. Basic

$R_{in} = 1\,\text{k}\Omega$, $R_f = 10\,\text{k}\Omega$, $v_{in} = 0.5\,\text{V}$.

$$v_o = -5\,\text{V}$$

### 2. Exam style

Non-inverting with $R_g = 1\,\text{k}\Omega$, $R_f = 10\,\text{k}\Omega$, $v_{in} = 0.3\,\text{V}$.

$$v_o = 11 \times 0.3 = 3.3\,\text{V}$$

### 3. Design

Make a gain of $-4.7$ with $10\,\text{k}\Omega$ input resistance.

$$R_{in} = 10\,\text{k}\Omega \qquad R_f = 47\,\text{k}\Omega$$

## Mistakes to watch for

- **Feedback to the + input by accident.** The circuit latches or behaves wildly.
- **No feedback.** The output is not a scaled copy of the input.
- **Believing the ideal part's huge output.** A real one clips at its supplies.
- **Unpowered railed part.** Connect V+ and V-.
- **Current rules at the output.** The output does supply current. Only the inputs draw none.

## Check yourself

1. What is the gain of a voltage follower? **Answer:** $1$.
2. What current enters an ideal input? **Answer:** Zero.
3. What is the voltage at the inverting node in the first circuit? **Answer:** About $0\,\text{V}$, a virtual ground.
4. Gain $-10$ with $\pm 12\,\text{V}$ rails and $2\,\text{V}$ in: what does the railed part give? **Answer:** It clips at $-12\,\text{V}$.
5. What supplies the output power? **Answer:** The supply pins.
