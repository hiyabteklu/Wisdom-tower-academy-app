# MOSFETs

> A transistor in which the gate voltage controls the current between drain and source. Pins are drain (D), gate (G) and source (S).

## What it is and how it is built

A MOSFET has a metal or polysilicon gate on a very thin oxide layer over silicon. The source and drain are two doped regions on either side. An **NMOS** conducts with electrons and a **PMOS** with holes.

## The physics

The gate, oxide and silicon form a capacitor. For an NMOS, a positive gate voltage attracts electrons to the silicon surface. Above the [[threshold voltage]] they form a conducting [[channel]] from source to drain.

The oxide is an insulator, so no steady current flows into the gate.

## The equation

Define $V_{ov} = V_{GS} - V_{th}$. With $V_{ov} \le 0$ the device is off.

Triode region, $V_{DS} < V_{ov}$:

$$I_D = k\left(V_{ov}V_{DS} - \tfrac{1}{2}V_{DS}^2\right)$$

Saturation region, $V_{DS} \ge V_{ov}$:

$$I_D = \tfrac{1}{2} k V_{ov}^2 (1 + \lambda V_{DS})$$

$I_D$ is in amperes and $k$ in $\text{A/V}^2$. Our defaults are $k = 0.02$, $V_{th} = 1.5\,\text{V}$ and $\lambda = 0.01\,\text{V}^{-1}$ in saturation. For a PMOS, reverse the sign of every voltage and current.

## Behaviour

**DC:** off, a voltage-controlled resistance, or a nearly constant current, according to the region.

**Switch-on transient:** our model has no gate charge, so it switches at once.

**AC:** in saturation a small gate signal gives a current change $g_m v_{gs}$, with $g_m = k V_{ov}$. A common-source stage inverts.

## Real parts and our model

- A real gate has capacitance that must be charged, which limits speed.
- The gate oxide is easily damaged by static electricity.
- Real power MOSFETs have a [[body diode]] between source and drain. Ours does not, and it does not conduct in reverse.
- Real parts have on-resistance, current and power ratings.

## Measure it here

1. Place a $10\,\text{V}$ source and $470\,\Omega$ from it to D. Ground S.
2. Drive G with a second DC source set to $2.5\,\text{V}$.
3. Put CH1 on the drain at $2\,\text{V/div}$.
4. It reads about $5.1\,\text{V}$, with $I_D \approx 10.5\,\text{mA}$.
5. Lower the gate to $1\,\text{V}$. The drain rises to $10\,\text{V}$.

## Worked examples

### 1. Basic

$V_{GS} = 2.5\,\text{V}$, ignoring $\lambda$.

$$I_D = \tfrac{1}{2} \times 0.02 \times 1^2 = 10\,\text{mA}$$

### 2. Exam style

With $R_D = 470\,\Omega$, $10\,\text{V}$ and $\lambda = 0.01$:

$$V_D = 10 - 4.7(1 + 0.01V_D) \quad \Rightarrow \quad V_D = 5.06\,\text{V}$$

Since $5.06 > 1$, saturation is confirmed.

### 3. Design

Use it as a switch with a $1\,\text{k}\Omega$ load, $10\,\text{V}$ supply and $5\,\text{V}$ on the gate. Solving the triode equation with the load gives

$$V_{DS} \approx 0.14\,\text{V} \qquad I_D \approx 9.9\,\text{mA}$$

## Mistakes to watch for

- **Gate left unconnected.** Its voltage is undefined.
- **Gate only just above threshold.** The switch stays partly on.
- **Using the saturation formula in triode.** The current comes out wrong.
- **PMOS source on the low side.** It will not turn on as expected.

## Check yourself

1. What is the gate current at DC? **Answer:** Zero.
2. When is an NMOS off? **Answer:** When $V_{GS} \le V_{th}$.
3. What is $g_m$ at $V_{ov} = 1\,\text{V}$? **Answer:** $20\,\text{mS}$.
4. Which region is a closed switch? **Answer:** Triode.
5. What turns a PMOS on? **Answer:** A gate far enough below its source.
