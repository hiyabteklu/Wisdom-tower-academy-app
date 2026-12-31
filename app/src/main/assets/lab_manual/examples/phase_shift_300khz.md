# RC Phase-Shift Oscillator at 300 kHz

> An inverting op-amp with a three-section RC ladder in its feedback. It makes a clean sine wave with no input signal. Here $R = 2.10\,\text{k}\Omega$, $C = 100\,\text{pF}$, and the output settles near $300\,\text{kHz}$ at about $1.9\,\text{V}$ peak.

## What is in the circuit

A fast op-amp, powered from $\pm5\,\text{V}$, is wired as an inverting amplifier. The input resistor is $R_3$. The feedback resistance is $R_A$ in series with $R_B$, and two anti-parallel diodes sit across $R_B$.

The output drives a ladder. Three capacitors $C_1$, $C_2$, $C_3$ run in series from the output. $R_1$ goes from the first node to ground and $R_2$ from the second node to ground. The third resistor of the ladder is $R_3$, which also feeds the inverting input.

All three ladder resistors are equal and all three capacitors are equal.

## Why it oscillates

The loop must satisfy the Barkhausen conditions at one frequency:

$$|A\beta| = 1 \qquad \text{and} \qquad \angle A\beta = 0^\circ \text{ (or } 360^\circ)$$

The inverting amplifier gives $180^\circ$. ==The ladder must supply the other $180^\circ$, and each RC section can give at most $90^\circ$, so three sections are needed.==

## The ladder

Let $x = sRC$. Node analysis of the three sections gives

$$\beta = \frac{V_3}{V_o} = \frac{x^3}{x^3 + 6x^2 + 5x + 1}$$

Put $x = ja$ with $a = \omega RC$. The denominator becomes

$$(1 - 6a^2) + j(5a - a^3)$$

The phase is right when the real part is zero:

$$1 - 6a^2 = 0 \quad\Longrightarrow\quad a = \frac{1}{\sqrt{6}}$$

At that point $\beta = -\dfrac{1}{29}$, so

$$f_o = \frac{1}{2\pi\sqrt{6}\,RC}, \qquad \frac{R_F}{R} \ge 29$$

## The design numbers

Pick $C = 100\,\text{pF}$. For $300\,\text{kHz}$:

$$R = \frac{1}{2\pi\sqrt{6}\,(300\times10^{3})(100\times10^{-12})} = 2.166\,\text{k}\Omega$$

$$R_F = 29R = 62.8\,\text{k}\Omega$$

The real op-amp has finite gain, so the inverting input is not a perfect virtual ground. It adds an inductive term of about $185\,\Omega$ at $300\,\text{kHz}$ in series with $R_3$, and that lowers the frequency. So $R$ is chosen a little below the ideal: $R = 2.10\,\text{k}\Omega$.

$$\begin{array}{l|l} \text{Part} & \text{Value} \\ \hline R_1, R_2, R_3 & 2.2\,\text{k}\Omega \text{ (model), } 2.10\,\text{k}\Omega \text{ (design)} \\ C_1, C_2, C_3 & 100\,\text{pF C0G} \\ R_A & 54\,\text{k}\Omega \text{ (model), } 51.1\,\text{k}\Omega \text{ (design)} \\ R_B & 18\,\text{k}\Omega \\ D_1, D_2 & \text{1N4148} \\ R_6 & 10\,\text{k}\Omega \text{ load} \\ \text{Op-amp} & \text{fast, } f_T \approx 100\,\text{MHz} \end{array}$$

## Starting and staying

With the diodes off, $R_F = R_A + R_B$. In the design this is $51.1 + 18 = 69.1\,\text{k}\Omega$, about $12\%$ above the $61.7\,\text{k}\Omega$ needed, so the oscillation grows from noise.

As the output grows, the diodes conduct and shunt $R_B$. The effective $R_F$ falls toward $R_A$, which is below the threshold. The amplitude settles where the loop gain is exactly one, well short of the rails.

Without a limiter, any $R_F$ above about $62\,\text{k}\Omega$ clips at the rails, and any value below it dies out.

## How to kick-start it

A simulator has no real noise. Everything starts at exactly zero volts, and a perfectly balanced circuit at zero stays at zero. The scope then shows a flat line. The circuit needs one small push to start. The example has a push built in: a $1\,\text{V}$ DC source named KICK and a switch named SW1, which starts open.

**Where the switch goes**

$$\begin{array}{l|l} \text{Connection} & \text{Goes to} \\ \hline \text{KICK pin 0 (+)} & \text{SW1 pin 0 (labelled 1)} \\ \text{KICK pin 1 (−)} & \text{GND1} \\ \text{SW1 pin 1 (labelled 2)} & C_1 \text{ pin 1, the first ladder node} \end{array}$$

The first ladder node is the point where $C_1$, $C_2$ and $R_1$ meet. If you build the circuit by hand, wire it exactly there.

**What to do**

1. Press Run. The scope shows a flat line at first. This is normal.
2. Tap SW1 to **close** it. A $1\,\text{V}$ step now enters the first ladder node.
3. Wait about $2\,\mu\text{s}$ of simulated time. That is less than one period.
4. Tap SW1 again to **open** it. Leave it open.
5. The ripple from the step starts to grow every trip around the loop. After a few hundred microseconds of simulated time the output reaches a steady sine.
6. If the line is still flat after the kick, close and open SW1 once more.

**Why it works.** The step is a sudden change, and a sudden change contains energy at every frequency, including $f_o$. The loop amplifies the part at $f_o$, since the gain there is above $29$, and the other frequencies fade away. The step is only a seed. Once SW1 is open the circuit keeps going by itself.

**Do not leave SW1 closed.** A steady $1\,\text{V}$ pushes the output to one side and no sine appears.

## Why 300 kHz needs care

**Bandwidth.** A gain of about $29$ at $300\,\text{kHz}$ needs a gain-bandwidth product of at least $8.7\,\text{MHz}$. In practice use $10$ times that, so the op-amp's own phase lag stays small.

**Slew rate.** A sine of $1.9\,\text{V}$ peak at $300\,\text{kHz}$ has a maximum slope of

$$2\pi f V_p = 2\pi \times 300\times10^{3} \times 1.9 = 3.6\,\text{V/}\mu\text{s}$$

Any fast op-amp passes this easily.

**Strays.** A few picofarads at the inverting input and across the diodes shift the frequency by a few percent. That is why the final $R$ comes from the full loop equations and not from the ideal formula.

## Measure it here

1. Open the example. CH1 is on the output.
2. Set CH1 to $1\,\text{V/div}$ and time to $2\,\mu\text{s/div}$, then press Run.
3. Kick-start it: close SW1, wait about $2\,\mu\text{s}$, open SW1 (see the section above).
4. The period is $T = 1/300\,\text{kHz} = 3.33\,\mu\text{s}$, so about $6$ periods fit across the screen.
5. The amplitude grows from the kick. It takes about $0.6\,\text{ms}$ of simulated time to reach $90\%$ of final.
6. Once settled, the peak is near $1.9\,\text{V}$ and the period reads about $3.4\,\mu\text{s}$.
7. Remove $D_1$ and $D_2$. The output grows until it clips flat.
8. Reduce $R_A$ to $30\,\text{k}\Omega$. The gain falls below the threshold and the oscillation dies away.

## Worked examples

### 1. Frequency from the parts

$R = 2.2\,\text{k}\Omega$ and $C = 100\,\text{pF}$. Find $f_o$.

$$f_o = \frac{1}{2\pi\sqrt{6}\times 2200 \times 100\times10^{-12}} = 295\,\text{kHz}$$

### 2. Exam style

A phase-shift oscillator has $R = 10\,\text{k}\Omega$ and $C = 0.1\,\mu\text{F}$. Find the frequency and the least feedback resistance.

$$f_o = \frac{1}{2\pi\sqrt{6}\times 10^{4} \times 10^{-7}} = 65\,\text{Hz}$$

$$R_F = 29 R = 290\,\text{k}\Omega$$

### 3. Design

You need $300\,\text{kHz}$ with $C = 100\,\text{pF}$.

$$R = \frac{1}{2\pi\sqrt{6}\,f\,C} = 2.17\,\text{k}\Omega, \qquad R_F \ge 62.8\,\text{k}\Omega$$

Then lower $R$ to about $2.1\,\text{k}\Omega$ to allow for the op-amp, and set $R_F$ about $12\%$ above the threshold.

## Mistakes to watch for

- Forgetting to kick-start it. The scope shows a flat line and the circuit looks dead.
- Leaving SW1 closed. The output sits at a DC level and no sine appears.
- Using unequal $R$ or $C$ in the ladder. The formulas no longer hold.
- Forgetting that $R_3$ is the third ladder resistor. The ladder is loaded by the op-amp input.
- Setting $R_F$ to exactly $29R$. A real circuit then dies out, so it needs extra gain.
- Leaving out the limiter. The output clips at the rails.
- Using the ideal formula at $300\,\text{kHz}$ and ignoring the op-amp. The frequency comes out several percent high.

## Questions

**1. Why are three RC sections needed?**
Each section gives less than $90^\circ$. Three are needed to reach $180^\circ$ at a finite frequency.

**2. Why is a gain of 29 needed?**
The ladder passes only $1/29$ of the signal at $f_o$. The loop gain must be one.

**3. What do the diodes do?**
They shunt $R_B$ at large amplitude, which lowers the gain and fixes the amplitude.

**4. How would you halve the frequency?**
Double all three $R$ values, or all three $C$ values.

**5. Why is $R$ chosen below the ideal value?**
The real op-amp adds an inductive term at the inverting input, which lowers the frequency.

**6. Why does the scope show a flat line before the kick?**
The simulator starts every node at zero, and a balanced loop at zero has nothing to amplify. The step from SW1 supplies the first disturbance.
