# RC Phase-Shift Oscillator

> An inverting amplifier with a three-section RC ladder in its feedback path. It makes a sine wave with no input signal at all. In this circuit $R = 2.1\,\text{k}\Omega$, $C = 100\,\text{pF}$, and the output settles near $300\,\text{kHz}$.

## What is in the circuit

An op-amp is wired as an inverting amplifier. Its output feeds three identical RC sections in a row: $C_1$ then $R_1$ to ground, $C_2$ then $R_2$ to ground, and $C_3$ then $R_3$ into the inverting input. The third resistor is also the input resistor of the amplifier.

Two resistors, $R_A$ and $R_B$, set the feedback gain. Two diodes sit across $R_B$ and keep the amplitude under control.

## Why it oscillates

An oscillator needs no input. It feeds a part of its own output back to its input, and the signal sustains itself. Two conditions must hold at one frequency. They are called the Barkhausen conditions:

$$|A\beta| = 1 \qquad \text{and} \qquad \angle A\beta = 0^\circ \text{ (or } 360^\circ)$$

$A$ is the amplifier gain and $\beta$ is the fraction the feedback network passes back.

==Total phase shift around the loop must be 360 degrees, and the loop gain must be exactly one.==

## Where the phase comes from

The inverting amplifier turns the signal by $180^\circ$. The ladder must supply the other $180^\circ$.

One RC section can turn the phase by less than $90^\circ$, and it only reaches $90^\circ$ at infinite frequency. Two sections cannot reach $180^\circ$. Three sections can, and they reach it at one particular frequency. That frequency is the oscillation frequency.

## The frequency and the gain

With equal resistors and equal capacitors, the ladder gives $180^\circ$ when

$$f_o = \frac{1}{2\pi\sqrt{6}\,RC}$$

At that frequency the ladder passes only a small part of the signal:

$$\beta = -\frac{1}{29}$$

So the amplifier must have a gain of at least $29$, which means the feedback resistance must be at least $29R$:

$$\frac{R_F}{R} \ge 29$$

## Starting and staying

Noise is always present. If the loop gain is a little above one, noise at $f_o$ grows each time it goes around the loop, and the oscillation builds up from almost nothing.

If the gain stayed above one, the output would grow until the op-amp hit its supply rails and the sine would be clipped. The diodes prevent this:

1. At small amplitude the diodes are off, so $R_F = R_A + R_B$. This is above the threshold and the oscillation grows.
2. As the output grows the diodes begin to conduct. They short out part of $R_B$, and the effective $R_F$ falls toward $R_A$.
3. $R_A$ alone is below the threshold, so the gain drops under one.
4. The amplitude settles where the effective loop gain is exactly one.

This keeps the amplitude near $2\,\text{V}$ peak with very low distortion.

## The design numbers

For $C = 100\,\text{pF}$ and $f_o = 300\,\text{kHz}$ an ideal op-amp needs

$$R = \frac{1}{2\pi\sqrt{6}\,(300\times10^3)(100\times10^{-12})} = 2.166\,\text{k}\Omega$$

A real op-amp has finite gain at $300\,\text{kHz}$, which adds a small inductive term at the inverting input and lowers the frequency. So the chosen value is a little smaller, $R = 2.1\,\text{k}\Omega$.

| Part | Value |
|---|---|
| $R_1, R_2, R_3$ | $2.1\,\text{k}\Omega$ |
| $C_1, C_2, C_3$ | $100\,\text{pF}$ |
| $R_A$ | $51\,\text{k}\Omega$ |
| $R_B$ | $18\,\text{k}\Omega$ |
| $D_1, D_2$ | 1N4148, anti-parallel |
| Op-amp | AD8065 on $\pm5\,\text{V}$ |
| Load | $10\,\text{k}\Omega$ |

With the diodes off, $R_F = 51 + 18 = 69\,\text{k}\Omega$, about $12\%$ above the start-up threshold of $61.7\,\text{k}\Omega$.

## What to expect

- Output frequency: about $296.5\,\text{kHz}$, within $2\%$ of $300\,\text{kHz}$.
- Amplitude: about $1.9\,\text{V}$ peak.
- Distortion: under $1\%$ THD.
- Start-up: the sine grows from noise and reaches full size in under a millisecond.

## Mistakes to watch for

- Using only two RC sections. They cannot reach $180^\circ$.
- Setting the gain exactly at $29$. A real circuit then dies out. It needs a little extra.
- Leaving out the amplitude limiter. The output then clips at the rails and the sine is distorted.
- Forgetting that the real op-amp shifts the frequency. Choose $R$ a little below the ideal value.
