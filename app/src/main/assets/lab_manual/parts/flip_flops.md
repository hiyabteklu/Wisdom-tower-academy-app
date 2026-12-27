# Flip-Flops, Counters and Registers

> Digital circuits with memory. Their output depends on the past as well as on the present inputs.

## What it is and how it is built

A flip-flop stores one bit. It is built from gates whose outputs feed back to their inputs. Several flip-flops make a register or a counter.

## The physics

Feedback gives the circuit two stable states. Each output holds the other side in place, so the bit stays as long as power is applied.

## The equation

$Q$ is the stored bit and $Q^+$ is its next value. The D, JK and T types change on the **rising edge** of the clock.

$$\text{D:}\; Q^+ = D \qquad \text{T:}\; Q^+ = T \oplus Q \qquad \text{JK:}\; Q^+ = J\overline{Q} + \overline{K}Q$$

The SR latch has no clock: S alone sets, R alone resets, and in our model both low or both high hold the old value.

An $N$ bit binary counter has $2^N$ states. Dividing a clock of frequency $f$, output $Q_k$ has

$$f_k = \frac{f}{2^{k+1}}$$

## Behaviour

**DC:** with no clock edges the stored value does not change.

**Switch-on transient:** on reset, stored bits start at 0.

**AC and frequency:** edges drive the circuit. A T flip-flop with $T = 1$ halves the clock frequency.

The **4-bit counter** counts from 0 to 15, and RST high clears it. The **SIPO** register takes bits one at a time and shows them together. The **PISO** register loads four bits together while LD is high and sends them out one at a time.

## Real parts and our model

- Real flip-flops need the data to be stable shortly before and after the edge ([[setup time]] and [[hold time]]).
- Breaking this can cause [[metastability]].
- A real SR latch with both inputs active has a forbidden state.
- Mechanical switch bounce can clock a real circuit several times.
- Our model has none of these effects.

## Measure it here

1. Place a square source with amplitude $2.5\,\text{V}$, offset $2.5\,\text{V}$ and $1\,\text{kHz}$, so it swings from $0$ to $5\,\text{V}$.
2. Ground its $-$ pin and connect $+$ to the counter CLK. Connect RST to a logic input set to 0.
3. Put CH1 on CLK and CH2 on Q0.
4. Set $2\,\text{V/div}$ and $500\,\mu\text{s/div}$.
5. Q0 runs at $500\,\text{Hz}$, half the clock.
6. Move CH2 to Q1 and see $250\,\text{Hz}$.

## Worked examples

### 1. Basic

A D flip-flop has $D = 1$ at a rising edge. Then $Q = 1$ and it stays there until a later edge.

### 2. Exam style

A 4-bit counter at 0 receives $19$ pulses.

$$19 \bmod 16 = 3 = 0011_2$$

### 3. Design

Get $125\,\text{Hz}$ from $1\,\text{kHz}$.

$$\frac{1000}{125} = 8 = 2^3$$

Use output Q2.

## Mistakes to watch for

- **Expecting a change when the clock falls.** These act on the rising edge.
- **RST left high or unconnected.** Tie it to a definite 0.
- **Reading Q3 as the lowest bit.** Q0 is the lowest.
- **A sine or $\pm 5\,\text{V}$ clock.** Use a $0$ to $5\,\text{V}$ signal.

## Check yourself

1. What does a JK do with $J = K = 1$? **Answer:** It toggles at each rising edge.
2. How many flip-flops count to 16 states? **Answer:** Four.
3. What is $Q'$? **Answer:** The opposite of $Q$.
4. How do you make a T type from a JK? **Answer:** Join J and K.
5. After data 1, 0, 1, 1 is clocked into the SIPO, what is Q0? **Answer:** The last bit, 1.
