# Converters, Multiplier, Timer Pulse and Analog Switches

> ICs that work between analog and digital signals.

## What they are

- **ADC4 and DAC4:** 4-bit converters. D0 is the lowest bit.
- **AD633:** analog multiplier.
- **Monostable:** one pulse per trigger.
- **4016:** one analog switch.
- **4051, 4052, 4053:** analog multiplexers.

## The equations

$$code = \text{round}\left(\frac{V_{in}}{V_{ref}} \times 15\right) \qquad V_{DAC} = \frac{code}{15}V_{ref}$$

$$W = \frac{(X_1 - X_2)(Y_1 - Y_2)}{10} + Z$$

## Behaviour

- The monostable starts on a rising edge, lasts its Pulse Width, and ignores new triggers until it ends.
- A closed analog switch is $150\,\Omega$.
- On the multiplexers, A is the lowest select bit. **EN high turns everything off.**
- Each of the three 4053 switches has its own select: A, B and C.

## Real parts and our model

Real converters take time and have errors. Our switches have no voltage limits.

## Measure it here

1. Give the ADC4 $V_{ref} = 5\,\text{V}$ and $V_{in} = 2\,\text{V}$.
2. The outputs read $0110$.

## Worked examples

### 1. Basic

DAC code $10$ with $5\,\text{V}$ gives $3.33\,\text{V}$.

### 2. Exam style

AD633 with $X = 5\,\text{V}$, $Y = 4\,\text{V}$, $Z = 0$: $W = 2\,\text{V}$.

### 3. Design

$5\,\text{V}$ through a closed switch into $1\,\text{k}\Omega$ gives $4.35\,\text{V}$, so use a high-resistance load.

## Mistakes to watch for

- **Leaving VREF open.**
- **Leaving EN high.**

## Check yourself

1. Levels in a 4-bit ADC? **Answer:** $16$.
2. Is the monostable retriggerable? **Answer:** No.
3. On resistance of a 4016? **Answer:** $150\,\Omega$.
