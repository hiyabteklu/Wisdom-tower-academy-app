# Logic Gates

> Circuits that take inputs of 0 or 1 and give an output according to a fixed rule. They are the building blocks of digital systems.

## What it is and how it is built

A gate is built from transistors used as switches. Most modern chips use [[CMOS]], pairs of NMOS and PMOS transistors. The 7400 and 4000 series put several gates in one package.

## The physics

A 0 or a 1 is really a voltage range. Input transistors switch according to that voltage, and they connect the output either to the supply or to ground.

Our model uses $0\,\text{V}$ for LOW, $5\,\text{V}$ for HIGH and $2.5\,\text{V}$ as the threshold.

## The equation

$$\begin{array}{c|c} \text{gate} & Y \\ \hline \text{NOT} & \overline{A} \\ \text{Buffer} & A \\ \text{AND} & AB \\ \text{OR} & A + B \\ \text{NAND} & \overline{AB} \\ \text{NOR} & \overline{A + B} \\ \text{XOR} & A \oplus B \\ \text{XNOR} & \overline{A \oplus B} \end{array}$$

Two inputs give these outputs:

$$\begin{array}{cc|cccccc} A & B & \text{AND} & \text{OR} & \text{NAND} & \text{NOR} & \text{XOR} & \text{XNOR} \\ \hline 0 & 0 & 0 & 0 & 1 & 1 & 0 & 1 \\ 0 & 1 & 0 & 1 & 1 & 0 & 1 & 0 \\ 1 & 0 & 0 & 1 & 1 & 0 & 1 & 0 \\ 1 & 1 & 1 & 1 & 0 & 0 & 0 & 1 \end{array}$$

[[De Morgan's laws]]:

$$\overline{AB} = \overline{A} + \overline{B} \qquad \overline{A + B} = \overline{A}\,\overline{B}$$

## Behaviour

**DC:** the output depends only on the present inputs.

**Switch-on transient:** our output changes one simulation step after the input. This is the propagation delay.

**AC:** a gate turns a varying input into a two-level output. A [[Schmitt trigger]] input uses two thresholds, $3.4\,\text{V}$ going up and $1.6\,\text{V}$ going down, so slow or noisy signals do not cause repeated switching.

## Real parts and our model

- Real logic families have different voltage levels and supply ranges.
- Real delay is a few to many nanoseconds, not one simulation step.
- A real unused input must be tied high or low.
- Our gates need no supply pins and have $50\,\Omega$ output resistance.

## Measure it here

1. Place two logic inputs, one AND gate and one logic probe.
2. Wire the inputs to A and B and the probe to Y. Add a ground.
3. Press Run and flip the inputs through 00, 01, 10 and 11.
4. The probe shows 1 only for 11.
5. Put CH1 on Y at $2\,\text{V/div}$. HIGH sits $2.5$ divisions above zero.
6. Swap in other gates and fill the table yourself.

## Worked examples

### 1. Basic

$A = 1$, $B = 0$: find NAND.

$$Y = \overline{1 \cdot 0} = 1$$

### 2. Exam style

Simplify $Y = AB + A\overline{B}$.

$$Y = A(B + \overline{B}) = A$$

### 3. Design

Make a NOT and an AND using only NAND gates. Joining both inputs of a NAND gives NOT. A NAND followed by that NOT gives AND.

## Mistakes to watch for

- **Floating input.** Do not rely on its value.
- **Two outputs joined together.** They fight and give a voltage that is neither level.
- **Confusing OR with XOR.** They differ when both inputs are 1.
- **Wrong De Morgan step.** Break the bar and change the operator.

## Check yourself

1. Which gates can build any logic function alone? **Answer:** NAND and NOR.
2. How many rows does a 4-input truth table have? **Answer:** $16$.
3. When is XOR high for two inputs? **Answer:** When they differ.
4. What is $\overline{\overline{A}}$? **Answer:** $A$.
5. Why use a Schmitt input? **Answer:** To get one clean switch from a slow or noisy signal.
