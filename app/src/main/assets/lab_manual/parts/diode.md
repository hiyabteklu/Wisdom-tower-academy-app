# Diodes

> A two-terminal semiconductor that conducts easily in one direction. The pins are anode (A) and cathode (K). This chapter covers the silicon diode, Schottky diode and bridge rectifier.

## What it is and how it is built

A diode is a piece of silicon with two differently treated regions.

- **P-type:** doped so that positive holes carry most current.
- **N-type:** doped so that electrons carry most current.

The meeting surface is the [[PN junction]]. A band printed on the body marks the cathode. A **Schottky** diode uses a metal-to-semiconductor junction. A **bridge rectifier** is four diodes in one package.

## The physics

At the junction, electrons and holes spread across and cancel each other. This leaves a thin region with no free carriers, the [[depletion region]]. The fixed charges left behind make a field that stops further spreading.

**Forward bias** (anode more positive) weakens that field, and carriers pour across. **Reverse bias** widens the region, and only a tiny leakage current flows.

## The equation

The [[Shockley equation]] is

$$i = I_S\left(e^{v / (n V_T)} - 1\right)$$

where $i$ is the current in amperes, $I_S$ the saturation current, $v$ the anode-to-cathode voltage, $n$ the emission coefficient, and $V_T = kT/q \approx 25.85\,\text{mV}$ at room temperature.

Our silicon diode uses $I_S = 10^{-14}\,\text{A}$ and $n = 1$. Solving for voltage,

$$v \approx n V_T \ln\frac{i}{I_S}$$

which gives about $0.66\,\text{V}$ at $1\,\text{mA}$ and $0.71\,\text{V}$ at $10\,\text{mA}$. The Schottky model gives about $0.31\,\text{V}$ at $10\,\text{mA}$.

## Behaviour

**DC:** forward, the voltage stays near the values above while the outside resistance sets the current. Reverse, it blocks.

**Switch-on transient:** our model responds instantly.

**AC:** the diode passes one half of the wave. This is [[rectification]]. A half-wave circuit uses one diode. A bridge uses both halves, with two diodes conducting at a time, so it loses two drops.

## Real parts and our model

- Real diodes have a maximum forward current and a maximum reverse voltage.
- Forward voltage falls by about $2\,\text{mV}$ per degree of warming.
- They have junction capacitance and need time to turn off.
- Our diode and Schottky have no reverse breakdown, no ratings and no capacitance.

## Measure it here

1. Use a sine source of $5\,\text{V}$ and $1\,\text{kHz}$, a diode pointing away from it, $1\,\text{k}\Omega$ to ground and a ground.
2. Put CH1 on the output and CH2 on the input.
3. Set $2\,\text{V/div}$ and $200\,\mu\text{s/div}$.
4. CH1 follows only the positive halves and peaks near $4.3\,\text{V}$.
5. Turn the diode round. Only the negative halves remain.
6. Add $10\,\mu\text{F}$ across the resistor to smooth the output.

## Worked examples

### 1. Basic

$5\,\text{V}$ DC feeds a diode and $1\,\text{k}\Omega$. Take $v_D = 0.69\,\text{V}$.

$$I = \frac{5 - 0.69}{1000} = 4.31\,\text{mA}$$

### 2. Exam style

A bridge is fed by a $10\,\text{V}$ peak sine. Estimate the output peak with $0.7\,\text{V}$ per diode.

$$V_{pk} = 10 - 2 \times 0.7 = 8.6\,\text{V}$$

### 3. Design

A half-wave supply runs at $1\,\text{kHz}$ with a $10\,\text{mA}$ load. Choose $C$ for at most $0.5\,\text{V}$ ripple.

$$C \approx \frac{I}{f\,\Delta V} = \frac{0.010}{1000 \times 0.5} = 20\,\mu\text{F}$$

## Mistakes to watch for

- **No series resistance.** The current becomes huge.
- **Diode reversed.** The output is zero or the wrong half.
- **Treating the drop as exactly $0.7\,\text{V}$.** It changes with current.
- **Grounding one side of both the source and output of a bridge.** A diode gets shorted. Ground the DC minus pin only.

## Check yourself

1. Which pin is positive for forward bias? **Answer:** The anode.
2. How many bridge diodes conduct at once? **Answer:** Two.
3. What is the output frequency of a full-wave rectifier fed at $50\,\text{Hz}$? **Answer:** $100\,\text{Hz}$.
4. Why choose a Schottky? **Answer:** Lower forward drop.
5. What flows in ideal reverse bias? **Answer:** Only about $I_S$.
