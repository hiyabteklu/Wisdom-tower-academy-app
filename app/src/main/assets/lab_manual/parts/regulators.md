# Voltage Regulators and TL431

> Parts that keep a voltage steady.

## What they are

- **7805, 7812, 78xx:** pins IN, GND, OUT.
- **AMS1117:** a low-dropout version.
- **TL431:** pins K, A, REF, with a $2.495\,\text{V}$ reference.

## The equations

$$V_{out} = V_{set} \quad \text{when} \quad V_{in} > V_{set} + V_{drop}$$

Our dropout is $2\,\text{V}$ for the 78 family and $1.1\,\text{V}$ for the AMS1117. Below that, $V_{out} = V_{in} - V_{drop}$, never under zero. The output has $0.2\,\Omega$ of resistance.

## Real parts and our model

- Our regulator's input current does **not** rise with the load. Real linear regulators draw at least the load current, so do not use this model for input current or heat.
- Our TL431 is only a **switch**: K to A is $0.5\,\Omega$ when REF is at or above $2.495\,\text{V}$, otherwise open. Use it as a comparator, not in a feedback regulator.

## Measure it here

1. Feed a 7805 from $9\,\text{V}$, ground GND, and load OUT with $100\,\Omega$.
2. OUT reads $4.99\,\text{V}$.
3. Lower the input to $6\,\text{V}$. OUT falls to about $3.99\,\text{V}$.

## Worked examples

### 1. Basic

7805 on $9\,\text{V}$: load current $4.99/100 = 49.9\,\text{mA}$.

### 2. Exam style

Real heat at $12\,\text{V}$ in, $5\,\text{V}$ out, $0.5\,\text{A}$: $P = 7 \times 0.5 = 3.5\,\text{W}$.

### 3. Design

$3.3\,\text{V}$ from $5\,\text{V}$: a 78 type needs $5.3\,\text{V}$, so choose the AMS1117.

## Mistakes to watch for

- **Too little input voltage.**
- **GND pin left open.**

## Check yourself

1. Output of a 7812? **Answer:** $12\,\text{V}$.
2. Minimum input for a 7805? **Answer:** Just over $7\,\text{V}$.
3. TL431 reference? **Answer:** $2.495\,\text{V}$.
