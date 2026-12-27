# Signal Sources

> Sources whose voltage changes with time: sine, square, triangle, sawtooth and pulse. They are used to test how a circuit responds to signals.

## What it is and how it is built

Each source has two pins, $+$ and $-$. On a real bench this is a [[function generator]]. Modern ones compute the waveform as numbers, turn the numbers into a voltage with a digital-to-analog converter, then filter and amplify it.

The main settings are:

- **Amplitude** $A$: the peak voltage above the centre.
- **Frequency** $f$: cycles per second, in hertz.
- **Offset** $V_o$: the centre voltage.
- **Duty** $D$: the fraction of each period spent high (square and pulse).
- **Phase** $\phi$: the starting angle (sine).

## The physics

A changing source voltage changes the electric field in the wires and parts, so the charges speed up, slow down or reverse. When current reverses, the source is using alternating current (AC). Capacitors and inductors respond to how fast the change happens, so their behaviour depends on frequency.

## The equations

The period in seconds is

$$T = \frac{1}{f}$$

The sine is

$$v(t) = V_o + A\sin(2\pi f t + \phi)$$

with $v$, $V_o$ and $A$ in volts and $t$ in seconds.

The square wave is $V_o + A$ for the first $DT$ of each period and $V_o - A$ for the rest. The pulse source instead switches between two levels you set, $V_{high}$ and $V_{low}$.

The triangle starts at $V_o - A$, rises to $V_o + A$ in half a period and falls back. The sawtooth starts at $V_o - A$, rises for the whole period, then jumps back.

The [[RMS]] value is the DC voltage that would give a resistor the same average power. With no offset:

$$\begin{array}{c|c} \text{wave} & V_{rms} \\ \hline \text{sine} & A/\sqrt{2} \\ \text{square, } D = 0.5 & A \\ \text{triangle or sawtooth} & A/\sqrt{3} \end{array}$$

The pulse average is

$$V_{avg} = D\,V_{high} + (1 - D)\,V_{low}$$

## Behaviour

**DC:** the offset is the DC part. A square wave with unequal duty also has its own average.

**Switch-on transient:** the waveform starts at $t = 0$. Circuits with capacitors or inductors may take several time constants to settle.

**AC and frequency:** a sine holds one frequency. The other shapes contain many. A square wave is made of a fundamental plus odd harmonics, so a filter changes its shape, not only its size.

## Real parts and our model

- Real generators usually have $50\,\Omega$ output resistance. Ours have none.
- Real square edges take time to rise. Ours change between one time step and the next.
- Real generators have limits on voltage, current and frequency.
- At very high frequencies the simulator needs very small time steps and runs more slowly.

## Measure it here

1. Connect an AC source of $5\,\text{V}$ amplitude and $1\,\text{kHz}$ to a $1\,\text{k}\Omega$ resistor, with the $-$ pin grounded.
2. Put CH1 on the $+$ node.
3. Set $2\,\text{V/div}$ and $200\,\mu\text{s/div}$. The screen is $2\,\text{ms}$ wide, so two periods show.
4. The peaks are $2.5$ divisions above and below centre. One period is $5$ divisions.
5. Set the offset to $2\,\text{V}$. The whole wave moves up one division.
6. Swap in a square source. It jumps between $+5\,\text{V}$ and $-5\,\text{V}$.

## Worked examples

### 1. Basic

Find the period at $2.5\,\text{kHz}$.

$$T = \frac{1}{2500} = 400\,\mu\text{s}$$

### 2. Exam style

A $10\,\text{V}$ peak sine drives $50\,\Omega$. Find the average power.

$$V_{rms} = 7.07\,\text{V} \qquad P = \frac{7.07^2}{50} = 1.0\,\text{W}$$

### 3. Design

You need a signal that is $0\,\text{V}$ and $5\,\text{V}$, high for $20\,\mu\text{s}$ in every $100\,\mu\text{s}$.

$$f = 10\,\text{kHz} \qquad D = 0.2 \qquad V_{avg} = 1\,\text{V}$$

Use the pulse source with these values.

## Mistakes to watch for

- **Confusing peak with peak-to-peak.** An amplitude of $5\,\text{V}$ spans $10\,\text{V}$.
- **Forgetting the offset.** The trace sits off centre.
- **Using $A/\sqrt{2}$ for every shape.** It is right for a sine only.
- **Time/div far from the period.** You see a solid band or a short piece of one cycle.
- **Trigger level outside the signal.** In Normal mode the trace never updates.

## Check yourself

1. What is the RMS of a $12\,\text{V}$ peak sine? **Answer:** $8.49\,\text{V}$.
2. What is $\omega$ at $50\,\text{Hz}$? **Answer:** $314\,\text{rad/s}$.
3. What is the RMS of a $3\,\text{V}$ square wave with $50\%$ duty and no offset? **Answer:** $3\,\text{V}$.
4. A pulse goes $0$ to $10\,\text{V}$ with $D = 0.3$. What is its average? **Answer:** $3\,\text{V}$.
5. Which shape contains only one frequency? **Answer:** The sine.
