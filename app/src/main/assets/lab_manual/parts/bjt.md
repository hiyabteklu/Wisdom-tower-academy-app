# Bipolar Junction Transistors

> A three-terminal semiconductor in which a small base current controls a larger collector current. Pins are collector (C), base (B) and emitter (E).

## What it is and how it is built

A BJT is three layers of doped silicon. **NPN** is N, P, N. **PNP** is P, N, P. The base is very thin and lightly doped. The emitter is heavily doped, and the collector is large so that it can shed heat.

## The physics

In an NPN, forward biasing the base-emitter junction lets the emitter send many electrons into the base. The base is so thin that most of them cross it before meeting a hole. The field at the reverse-biased collector junction then sweeps them into the collector.

Only a few recombine in the base, and the base current replaces those losses. A PNP works the same way with holes and reversed polarities.

## The equation

In the active region

$$I_C = I_S e^{V_{BE}/V_T} \qquad I_B = \frac{I_C}{\beta} \qquad I_E = I_C + I_B$$

Currents are in amperes, $V_{BE}$ in volts, $V_T \approx 25.85\,\text{mV}$, and $\beta$ is the current gain with no unit. Our model uses $I_S = 10^{-13}\,\text{A}$ and $\beta = 100$ by default, so $V_{BE}$ is about $0.61\,\text{V}$ at $2\,\text{mA}$.

The small-signal transconductance, in siemens, is

$$g_m = \frac{I_C}{V_T}$$

## Behaviour

**DC** has three main regions:

- **Cutoff:** $V_{BE}$ too low, almost no current.
- **Active:** $I_C = \beta I_B$. Used for amplifiers.
- **Saturation:** the outside circuit limits $I_C$ to less than $\beta I_B$, and $V_{CE}$ is very small. Used as a closed switch.

**Switch-on transient:** our model has no internal delay.

**AC:** a small signal on the base appears larger at the collector. A common-emitter stage inverts it.

## Real parts and our model

- Real $\beta$ varies widely between parts and with temperature.
- Real saturation $V_{CE}$ is often $0.1$ to $0.3\,\text{V}$. Ours can be much lower.
- Real transistors have capacitances, the Early effect and ratings for current, voltage and power.
- Our model has none of these.

## Measure it here

1. Place a $10\,\text{V}$ source, $470\,\text{k}\Omega$ from it to B and $2.2\,\text{k}\Omega$ from it to C.
2. Ground E and the source.
3. Put CH1 on the collector at $2\,\text{V/div}$.
4. It reads about $5.6\,\text{V}$, so $I_C \approx 2\,\text{mA}$.
5. Change the base resistor to $47\,\text{k}\Omega$. The collector falls almost to $0\,\text{V}$: saturation.

## Worked examples

### 1. Basic

$I_B = 20\,\mu\text{A}$, $\beta = 100$.

$$I_C = 2\,\text{mA} \qquad I_E = 2.02\,\text{mA}$$

### 2. Exam style

$V_{CC} = 10\,\text{V}$, $R_B = 470\,\text{k}\Omega$, $R_C = 2.2\,\text{k}\Omega$, $V_{BE} = 0.61\,\text{V}$.

$$I_B = \frac{10 - 0.61}{470\,\text{k}} = 20\,\mu\text{A} \qquad V_C = 10 - 2\,\text{mA} \times 2.2\,\text{k} = 5.6\,\text{V}$$

### 3. Design

Switch a $20\,\text{mA}$ load from a $5\,\text{V}$ logic signal. Force a gain of $10$, so $I_B = 2\,\text{mA}$.

$$R_B = \frac{5 - 0.7}{0.002} = 2.15\,\text{k}\Omega$$

Use $2.2\,\text{k}\Omega$.

## Mistakes to watch for

- **No base resistor.** The base current becomes huge.
- **Collector and emitter swapped.** A real part has very poor gain that way.
- **Using $I_C = \beta I_B$ in saturation.** It is not valid there.
- **PNP wired like NPN.** The PNP emitter goes to the positive side.

## Check yourself

1. Which current is largest? **Answer:** The emitter current.
2. What does cutoff look like? **Answer:** No collector current, so $V_C = V_{CC}$.
3. What is $g_m$ at $2\,\text{mA}$? **Answer:** About $77\,\text{mS}$.
4. Which region is used for amplifying? **Answer:** Active.
5. Does a common-emitter amplifier invert? **Answer:** Yes.
