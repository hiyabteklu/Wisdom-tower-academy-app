# Wien Bridge Oscillator at 3 MHz

> An amplifier with a series RC arm and a parallel RC arm feeding back to its non-inverting input. It makes a clean sine wave with no input signal. In this circuit $R = 530\,\Omega$, $C = 100\,\text{pF}$, and the output settles near $3\,\text{MHz}$.

## What is in the circuit

A fast op-amp is wired as a non-inverting amplifier. Two resistors, $R_1$ from the inverting input to ground and $R_f$ from the output back to the inverting input, set the gain.

The output also drives the Wien network. A series arm, $R_s$ in line with $C_s$, runs from the output to the non-inverting input. A parallel arm, $R_p$ beside $C_p$, runs from the non-inverting input to ground. The four parts are equal: $R_s = R_p = R$ and $C_s = C_p = C$.

Two diodes across part of $R_f$ keep the amplitude under control.

## Why it oscillates

An oscillator needs no input. It passes a part of its own output back to its input, and the signal sustains itself. Two conditions must hold at one frequency. They are called the Barkhausen conditions:

$$|A\beta| = 1 \qquad \text{and} \qquad \angle A\beta = 0^\circ \text{ (or } 360^\circ)$$

$A$ is the amplifier gain and $\beta$ is the fraction the feedback network passes back.

==The Wien network turns the phase by exactly zero at one frequency, and passes exactly one third of the signal there. The amplifier must give a gain of three to make up for it.==

## What the Wien network does

The series arm has impedance

$$Z_s = R + \frac{1}{j\omega C}$$

The parallel arm has impedance

$$Z_p = \frac{R}{1 + j\omega RC}$$

The network is a voltage divider, so the fraction passed back is

$$\beta = \frac{Z_p}{Z_s + Z_p} = \frac{1}{3 + j\left(\omega RC - \dfrac{1}{\omega RC}\right)}$$

Look at the bracket. At low frequency the $1/\omega RC$ term is large and negative, so the phase leads. At high frequency the $\omega RC$ term is large and positive, so the phase lags. Between them there is one frequency where the two terms cancel.

## The frequency and the gain

The bracket is zero when $\omega RC = 1$:

$$f_o = \frac{1}{2\pi RC}$$

At that frequency $\beta = \dfrac{1}{3}$ with a phase of exactly $0^\circ$. The non-inverting amplifier does not turn the phase either, so the loop phase is $0^\circ$ and the first Barkhausen condition holds.

The second condition needs the amplifier gain to be the opposite of $\beta$:

$$A = 1 + \frac{R_f}{R_1} = 3 \qquad\Longrightarrow\qquad R_f = 2R_1$$

## The design numbers

Pick $C = 100\,\text{pF}$, a common value that is much larger than stray capacitance. Then

$$R = \frac{1}{2\pi f_o C} = \frac{1}{2\pi \times 3\times10^{6} \times 100\times10^{-12}} = 530.5\,\Omega$$

The nearest preferred value is $536\,\Omega$ (E96). This gives

$$f_o = \frac{1}{2\pi \times 536 \times 100\times10^{-12}} = 2.97\,\text{MHz}$$

The model uses $R = 530\,\Omega$, which lands at $3.00\,\text{MHz}$.

$$\begin{array}{l|l} \text{Part} & \text{Value} \\ \hline R_s, R_p & 530\,\Omega \\ C_s, C_p & 100\,\text{pF} \\ R_1 & 10\,\text{k}\Omega \\ R_f & 22\,\text{k}\Omega \text{ (with diode limiter)} \\ \text{Op-amp} & \text{GBW} \ge 100\,\text{MHz} \end{array}$$

The reactance of each capacitor at $3\,\text{MHz}$ is

$$X_C = \frac{1}{2\pi \times 3\times10^{6} \times 100\times10^{-12}} = 530.5\,\Omega$$

so at the oscillation frequency the resistance and the reactance are equal. That is what $\omega RC = 1$ means.

## Starting and staying

Noise is always present. If the loop gain is a little above one, noise at $f_o$ grows each time it goes around the loop, and the oscillation builds up from almost nothing.

The gain is set a little above three: $1 + 22/10 = 3.2$. That is about $7\%$ above the minimum. If it stayed there the output would grow until the op-amp hit its supply rails and the sine would be clipped.

The diodes prevent this:

1. At small amplitude the diodes are off, so the full $R_f$ is in the circuit and the gain is $3.2$. The oscillation grows.
2. As the output grows the diodes begin to conduct and shunt part of $R_f$. The effective gain falls toward $3$.
3. The amplitude settles where the effective loop gain is exactly one.

Without a limiter, a circuit tuned to exactly $3.000$ would either die out or clip, because no real part value holds that precisely.

## How to kick-start it

A simulator has no real noise. Every node starts at exactly zero volts, and a balanced circuit at zero stays at zero. The scope then shows a flat line. The circuit needs one small push to start. The example has a push built in: a $1\,\text{V}$ DC source named KICK and a switch named SW1, which starts open.

**Where the switch goes**

$$\begin{array}{l|l} \text{Connection} & \text{Goes to} \\ \hline \text{KICK pin 0 (+)} & \text{SW1 pin 0 (labelled 1)} \\ \text{KICK pin 1 (−)} & \text{GND1} \\ \text{SW1 pin 1 (labelled 2)} & \text{U1 pin 0, the op-amp + input} \end{array}$$

The op-amp + input is the point where $R_s$ ends and $R_p$ and $C_p$ begin. If you build the circuit by hand, wire it exactly there.

**What to do**

1. Press Run. The scope shows a flat line at first. This is normal.
2. Tap SW1 to **close** it. A $1\,\text{V}$ step now enters the Wien network.
3. Wait about $1\,\mu\text{s}$ of simulated time.
4. Tap SW1 again to **open** it. Leave it open.
5. The ripple from the step grows every trip around the loop, and the diodes settle it near $1.2\,\text{V}$ peak.
6. If the line is still flat after the kick, close and open SW1 once more.

**Why it works.** The step is a sudden change, and a sudden change contains energy at every frequency, including $f_o$. The loop amplifies the part at $f_o$ and the other frequencies fade. The step is only a seed. Once SW1 is open the circuit keeps going by itself.

**Do not leave SW1 closed.** A steady $1\,\text{V}$ pushes the output to one side and no sine appears.

## Why 3 MHz is harder than 159 Hz

The same equations work at any frequency, but the op-amp now matters. Three things change.

**Bandwidth.** A gain of $3$ at $3\,\text{MHz}$ needs a gain-bandwidth product of at least

$$GBW \ge 3 \times 3\,\text{MHz} = 9\,\text{MHz}$$

and in practice ten times that, so the op-amp's own phase lag stays small. This is why the table asks for $100\,\text{MHz}$ or better.

**Slew rate.** A sine of peak $V_p$ at frequency $f$ has a maximum slope of

$$\frac{dv}{dt}\bigg|_{max} = 2\pi f V_p = 2\pi \times 3\times10^{6} \times 2 = 37.7\,\text{V/}\mu\text{s}$$

An op-amp with a slew rate below this will turn the sine into a triangle.

**Stray capacitance.** A few picofarads across $R_p$ is $3\%$ of $100\,\text{pF}$, and that shifts the frequency by about the same amount. The $100\,\text{pF}$ capacitors are chosen so that strays matter less. A $10\,\text{nF}$ pair would need $R = 5.3\,\Omega$, which is hard to drive.

## Behaviour away from $f_o$

$$\begin{array}{c|c|c} f & |\beta| & \varphi \\ \hline 0.5 f_o & 0.298 & +26.6^\circ \\ 0.9 f_o & 0.333 & +4.0^\circ \\ f_o & 0.3333 & 0^\circ \\ 1.1 f_o & 0.333 & -3.6^\circ \\ 2 f_o & 0.298 & -26.6^\circ \end{array}$$

The gain of the network barely changes near $f_o$. It is the phase that changes quickly, going from $+4^\circ$ to $-3.6^\circ$ across a $20\%$ span. The loop can only keep a steady phase of zero at one frequency, so that is where the oscillation sits.

## Real parts and our model

- A $5\%$ capacitor and a $1\%$ resistor can move $f_o$ by about $\pm5\%$. For a $3\,\text{MHz}$ source, use $C0G/NP0$ capacitors with $1\%$ tolerance.
- The op-amp has a finite output resistance and input capacitance. Both add to the Wien network and lower the frequency slightly.
- Our model uses an ideal diode drop of about $0.6\,\text{V}$ for the limiter, so the amplitude is set near $1.2\,\text{V}$ peak. Real parts vary with temperature.
- The simulator ignores board layout. On a real board, track length at $3\,\text{MHz}$ is still much shorter than a wavelength, but strays of a few picofarads are normal.

## Measure it here

1. Open the example. CH1 is on the output.
2. Set CH1 to $1\,\text{V/div}$ and time to $500\,\text{ns/div}$, then press Run. The screen is $5\,\mu\text{s}$ wide.
3. Kick-start it: close SW1, wait about $1\,\mu\text{s}$, open SW1 (see the section above).
4. The period is $T = 1/3\,\text{MHz} = 333\,\text{ns}$, so about $15$ periods fit across the screen.
5. The first sweeps show the amplitude still growing from the kick.
6. Once settled, the peak is near $1.2\,\text{V}$ and the period reads $333\,\text{ns}$ on the cursor.
7. Try changing $R_f$ to $18\,\text{k}\Omega$. The gain falls below $3$ and the oscillation dies away to nothing.
8. Try changing $R_f$ to $47\,\text{k}\Omega$. The limiter has to work harder, and the sine shows visible flattening.

## Worked examples

### 1. Frequency from the parts

$R = 1\,\text{k}\Omega$ and $C = 47\,\text{pF}$. Find $f_o$.

$$f_o = \frac{1}{2\pi \times 1000 \times 47\times10^{-12}} = 3.39\,\text{MHz}$$

### 2. Exam style

A Wien bridge oscillator has $R = 330\,\Omega$ and $C = 150\,\text{pF}$. The amplifier has $R_1 = 4.7\,\text{k}\Omega$. Find the frequency and the least value of $R_f$.

$$f_o = \frac{1}{2\pi \times 330 \times 150\times10^{-12}} = 3.22\,\text{MHz}$$

$$R_f = 2R_1 = 2 \times 4.7 = 9.4\,\text{k}\Omega$$

In practice use a value a little higher, for example $10\,\text{k}\Omega$, so that the oscillation starts.

### 3. Design

You need $3\,\text{MHz}$ and have $56\,\text{pF}$ capacitors.

$$R = \frac{1}{2\pi \times 3\times10^{6} \times 56\times10^{-12}} = 947\,\Omega$$

The nearest preferred value is $953\,\Omega$, which gives $f_o = 2.98\,\text{MHz}$. Smaller capacitors need larger resistors and are more affected by strays.

## Mistakes to watch for

- Forgetting to kick-start it. The scope shows a flat line and the circuit looks dead.
- Leaving SW1 closed. The output sits at a DC level and no sine appears.
- Setting the gain to exactly $3$. A real circuit then dies out, and the screen shows a sine shrinking to a flat line. It needs a little extra.
- Using an op-amp that is too slow. The sine looks like a triangle and the frequency reads lower than designed.
- Leaving out the amplitude limiter. The output clips at the rails and the screen shows a flat-topped wave.
- Using unequal $R$ or $C$ in the two arms. The formula changes and the gain needed is no longer $3$.
- Mixing up $f$ and $\omega$. The frequency comes out $2\pi$ times wrong.

## Questions

**1. Why is the gain needed exactly three?**
The Wien network passes one third of the signal at $f_o$. The loop gain is $A \times \tfrac{1}{3}$, and it must equal one.

**2. What phase shift does the Wien network give at $f_o$?**
Zero. The leading and lagging terms cancel exactly.

**3. What happens if $R_s$ is doubled and the others stay the same?**
The frequency moves and the network passes less than one third, so the needed gain goes above three.

**4. Why do we use $100\,\text{pF}$ and not $100\,\text{nF}$ here?**
For $3\,\text{MHz}$ with $100\,\text{nF}$, $R$ would be $0.53\,\Omega$. No op-amp can drive that.

**5. How would you halve the frequency?**
Double both $R$ values, or both $C$ values.

**6. Why does the scope show a flat line before the kick?**
The simulator starts every node at zero, and a balanced loop at zero has nothing to amplify. The step from SW1 supplies the first disturbance.
