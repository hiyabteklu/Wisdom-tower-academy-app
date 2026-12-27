# 555 Timer

> An eight-pin timing chip used to make delays, pulses and square waves.

## What it is and how it is built

Inside are a three-resistor voltage divider, two comparators, a flip-flop, an output driver and a discharge transistor.

The pins are GND, TRIG, OUT, RST, CTRL, THR, DIS and VCC.

## The physics

The chip does not measure time directly. It watches the voltage on a capacitor that charges through a resistor. The charge takes time to arrive, and the comparators act when the voltage crosses fixed fractions of the supply.

- TRIG at or below $\tfrac{1}{3}V_{CC}$ sets the output high.
- THR at or above $\tfrac{2}{3}V_{CC}$ sets it low.
- While the output is low, DIS connects to ground.
- RST pulled low forces the output low. **Tie RST to VCC** when not using it.

## The equation

A capacitor charging toward $V_{CC}$ from $\tfrac{1}{3}V_{CC}$ to $\tfrac{2}{3}V_{CC}$ takes $RC\ln 2$. In astable mode, with $R_1$ from VCC to DIS, $R_2$ from DIS to THR and TRIG, and $C$ to ground:

$$t_H = \ln 2\,(R_1 + R_2)C \qquad t_L = \ln 2\,R_2 C$$

$$f = \frac{1}{t_H + t_L} \approx \frac{1.44}{(R_1 + 2R_2)C}$$

In monostable mode, charging from zero to $\tfrac{2}{3}V_{CC}$ gives a pulse of

$$t = RC\ln 3 \approx 1.1RC$$

Times are in seconds, $R$ in ohms, $C$ in farads.

## Behaviour

**DC:** the output is either high or low.

**Switch-on transient:** in astable mode the capacitor starts empty, so the first high time is longer than the rest.

**AC and frequency:** it generates its own signal. CTRL changes the upper threshold and so the timing.

## Real parts and our model

- A real bipolar 555 output high is noticeably below VCC. Ours reaches VCC when unloaded.
- Our output has $50\,\Omega$ resistance and the discharge path $10\,\Omega$.
- Real chips have a highest usable frequency, supply limits and supply spikes that need a decoupling capacitor.

## Measure it here

1. Power VCC with $5\,\text{V}$, ground GND, and tie RST to VCC.
2. Connect $1\,\text{k}\Omega$ from VCC to DIS and $10\,\text{k}\Omega$ from DIS to THR.
3. Join THR to TRIG and put $10\,\mu\text{F}$ from there to ground.
4. CH1 on OUT, CH2 on the capacitor, $2\,\text{V/div}$ and $50\,\text{ms/div}$.
5. CH2 swings between about $1.67$ and $3.33\,\text{V}$. CH1 is a square wave near $6.9\,\text{Hz}$.

## Worked examples

### 1. Basic

Monostable with $100\,\text{k}\Omega$ and $10\,\mu\text{F}$.

$$t = 1.1 \times 10^5 \times 10^{-5} = 1.1\,\text{s}$$

### 2. Exam style

$R_1 = 1\,\text{k}\Omega$, $R_2 = 10\,\text{k}\Omega$, $C = 10\,\mu\text{F}$.

$$t_H = 76.2\,\text{ms} \qquad t_L = 69.3\,\text{ms} \qquad f = 6.87\,\text{Hz}$$

### 3. Design

About $1\,\text{kHz}$ with $C = 100\,\text{nF}$ and $R_1 = 1\,\text{k}\Omega$.

$$R_1 + 2R_2 = \frac{1.44}{1000 \times 10^{-7}} = 14.4\,\text{k}\Omega \qquad R_2 = 6.7\,\text{k}\Omega$$

Use $6.8\,\text{k}\Omega$ for about $987\,\text{Hz}$.

## Mistakes to watch for

- **RST left open.** The output may stay low.
- **THR and TRIG not joined in astable mode.** It does not oscillate.
- **No $R_1$.** DIS shorts the supply when it turns on.
- **Expecting exactly 50% duty.** This basic circuit is high for more than half.

## Check yourself

1. What are the two threshold levels on $9\,\text{V}$? **Answer:** $3\,\text{V}$ and $6\,\text{V}$.
2. What happens if $C$ doubles? **Answer:** The frequency halves.
3. Which pin discharges the capacitor? **Answer:** DIS.
4. Does the supply voltage change the ideal frequency? **Answer:** No.
5. What is the duty cycle in example 2? **Answer:** About $52\%$.
