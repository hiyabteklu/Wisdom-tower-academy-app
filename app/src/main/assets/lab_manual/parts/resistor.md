# Resistors

> A two-terminal part that opposes electric current and turns electrical energy into heat. Symbol $R$, unit ohm ($\Omega$). It has no polarity, so it works either way round. This chapter also covers the potentiometer and the NTC thermistor.

## What it is and how it is built

A resistor is a controlled amount of poor conductor between two metal leads.

- **Carbon film:** a thin carbon layer on a ceramic rod, with a spiral groove cut to set the value. Cheap, usually $\pm5\%$.
- **Metal film:** a thin metal alloy layer built the same way. Usually $\pm1\%$, with less noise and less drift.
- **Wirewound:** resistance wire such as nichrome wound on ceramic. Handles high power, but the winding adds inductance.
- **Surface mount:** a printed resistive paste on a small ceramic chip with soldered ends.

On a four-band part, the first two bands are digits, the third is the multiplier and the fourth is the tolerance. Brown, black, red, gold reads $10 \times 10^2 = 1\,\text{k}\Omega \pm 5\%$.

## The physics

A metal or carbon film holds charges that are free to move. With no voltage they move randomly and there is no net flow. A voltage creates an electric field $E$, which pushes each charge $q$ of mass $m$ with force $qE$.

The charge does not speed up for ever. It keeps colliding with the vibrating atoms and impurities of the material. Each collision removes the velocity it gained. The energy goes into the atoms as heat.

==A resistor does not use up current. The same current leaves as enters. What drops along it is the energy each charge carries, measured in volts.==

## The equation

Let $\tau_c$ be the average time between collisions, in seconds. Between collisions the acceleration is $a = qE/m$, so the average [[drift velocity]] is

$$v_d = \frac{qE\tau_c}{m}$$

With $n$ free charges per cubic metre, the current density in $\text{A/m}^2$ is

$$J = n q v_d = \frac{n q^2 \tau_c}{m} E = \frac{E}{\rho}$$

Here $\rho$ is the [[resistivity]] in $\Omega\,\text{m}$. Take a uniform piece of length $L$ (m) and cross-section $A$ ($\text{m}^2$). The current is $I = JA$ and the voltage is $V = EL$. Therefore

$$V = \frac{\rho L}{A} I = IR \qquad R = \frac{\rho L}{A}$$

That is [[Ohm's law]], with $V$ in volts, $I$ in amperes and $R$ in ohms.

The power turned into heat, in watts, is

$$P = VI = I^2 R = \frac{V^2}{R}$$

Resistors in series carry the same current, and resistors in parallel share the same voltage:

$$R_{series} = R_1 + R_2 \qquad \frac{1}{R_{parallel}} = \frac{1}{R_1} + \frac{1}{R_2}$$

## Behaviour

**DC:** the current is $V/R$ and stays constant.

**Switch-on transient:** none for an ideal resistor. The current jumps to its final value at once, because a resistor stores no energy.

**AC and frequency:** current and voltage stay in phase, and $R$ is the same at every frequency. For a sine of peak $V_{pk}$, the average power is

$$P = \frac{V_{rms}^2}{R} \qquad V_{rms} = \frac{V_{pk}}{\sqrt{2}}$$

## Potentiometer

A potentiometer is a resistive track with a sliding contact. It has three pins: **T** (top), **W** (wiper) and **B** (bottom). In this simulator the wiper setting $p$ runs from $0.01$ to $0.99$ and is measured from the top:

$$R_{TW} = pR \qquad R_{WB} = (1-p)R$$

With the source on T and ground on B, and nothing drawing current from W,

$$v_W = V(1 - p)$$

So turning $p$ up moves the wiper toward ground and lowers the output. With $V = 10\,\text{V}$ and $p = 0.2$, the wiper reads $8\,\text{V}$.

## NTC thermistor

NTC means negative temperature coefficient: resistance falls as it gets hotter, because more charges become free to move. Our model uses

$$R(T) = R_{25}\, e^{-0.035 (T - 25)}$$

where $T$ is in $^\circ\text{C}$ and $R_{25}$ is the resistance at $25^\circ\text{C}$. For $R_{25} = 10\,\text{k}\Omega$:

$$\begin{array}{c|c} T & R \\ \hline 0^\circ\text{C} & 24.0\,\text{k}\Omega \\ 25^\circ\text{C} & 10.0\,\text{k}\Omega \\ 50^\circ\text{C} & 4.17\,\text{k}\Omega \end{array}$$

You set the temperature yourself. The part does not heat itself in the model.

## Real parts and our model

- Real resistors have a **tolerance**. A $1\,\text{k}\Omega \pm5\%$ part can be anywhere from $950$ to $1050\,\Omega$.
- Real resistance changes with temperature, roughly $R = R_0(1 + \alpha\,\Delta T)$, where $\alpha$ is the temperature coefficient per kelvin.
- Every real part has a **power rating**, such as $0.25\,\text{W}$. Above it the part overheats and can burn.
- Real parts have a little inductance and capacitance, which matter at high frequency, and they add electrical noise.
- Our resistor is ideal: exact value, no heating, no rating, no parasitics. ==A circuit that runs here can still burn a real resistor, so always check the power yourself.==

## Measure it here

1. Place a DC source set to $10\,\text{V}$, two $1\,\text{k}\Omega$ resistors in series and a ground.
2. Connect CH1 to the point between the resistors and press Run.
3. Set CH1 to $2\,\text{V/div}$. The trace is a flat line $2.5$ divisions above zero, which is $5\,\text{V}$.
4. Put an ammeter in series. It reads about $5\,\text{mA}$.
5. Add a third $1\,\text{k}\Omega$ from the middle point to ground. CH1 falls to about $3.33\,\text{V}$.
6. Remove the third resistor and replace the DC source with a sine of $5\,\text{V}$ peak at $1\,\text{kHz}$. Use $1\,\text{V/div}$ and $200\,\mu\text{s/div}$. CH1 is a sine of $2.5\,\text{V}$ peak, in step with the source.

## Worked examples

### 1. Basic

Find the current and power for $470\,\Omega$ across $12\,\text{V}$.

$$I = \frac{12}{470} = 25.5\,\text{mA} \qquad P = \frac{12^2}{470} = 0.306\,\text{W}$$

A $0.25\,\text{W}$ part is too small. Use at least $0.5\,\text{W}$.

### 2. Exam style

A $12\,\text{V}$ source feeds $100\,\Omega$ in series with $200\,\Omega$ and $300\,\Omega$ in parallel. Find every current.

$$R_p = \frac{200 \times 300}{500} = 120\,\Omega \qquad I = \frac{12}{100 + 120} = 54.5\,\text{mA}$$

$$V_p = 54.5\,\text{mA} \times 120 = 6.55\,\text{V}$$

$$I_{200} = \frac{6.55}{200} = 32.7\,\text{mA} \qquad I_{300} = \frac{6.55}{300} = 21.8\,\text{mA}$$

The two branch currents add to the source current.

### 3. Design

Limit an LED to $10\,\text{mA}$ from $9\,\text{V}$, assuming the LED drops $2\,\text{V}$.

$$R = \frac{9 - 2}{0.010} = 700\,\Omega$$

The common value $680\,\Omega$ gives $10.3\,\text{mA}$ and dissipates $72\,\text{mW}$.

## Mistakes to watch for

- **Connecting a resistor straight across a source to "protect" it.** It adds a parallel path and limits nothing. A limiting resistor goes in series.
- **Ignoring the load on a divider.** The scope shows less than you calculated, such as $3.33\,\text{V}$ where you expected $5\,\text{V}$.
- **Mixing $\Omega$ and $\text{k}\Omega$.** The current comes out 1000 times wrong.
- **No ground.** Node voltages have no reference, so the readings are not meaningful.
- **Ammeter in parallel.** It acts almost like a wire and short-circuits the part.

## Check yourself

1. What happens to the current if $R$ doubles at the same voltage? **Answer:** It halves.
2. What is the parallel value of two $1\,\text{k}\Omega$ resistors? **Answer:** $500\,\Omega$.
3. A wire is stretched to twice its length with the same volume. What is its new resistance? **Answer:** $L$ doubles and $A$ halves, so $R$ becomes four times larger.
4. How much average power does $100\,\Omega$ take from a $10\,\text{V}$ peak sine? **Answer:** $V_{rms} = 7.07\,\text{V}$, so $P = 0.5\,\text{W}$.
5. A potentiometer has $p = 0.75$ and $8\,\text{V}$ on T. What is on an unloaded wiper? **Answer:** $8 \times 0.25 = 2\,\text{V}$.
