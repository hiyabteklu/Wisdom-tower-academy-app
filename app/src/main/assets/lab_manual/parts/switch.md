# Switches and Relays

> A switch opens or closes a current path. A relay is a switch operated by an electromagnet.

## What it is and how it is built

A switch has metal contacts and a mechanism that moves them.

- **SPST** (single pole, single throw): two pins, open or closed.
- **SPDT** (single pole, double throw): a common pin C that connects to A or to B.
- **Relay:** a coil on an iron core pulls a metal arm. Pins are C+ and C- for the coil, and COM, NC (normally closed) and NO (normally open) for the contacts.

## The physics

Open contacts have an air gap. Air has almost no free charges, so practically no current flows and the full voltage appears across the gap.

Closed contacts touch, so charges pass from metal to metal with very little energy lost.

In a relay, coil current makes a magnetic field. The field pulls the arm, which moves the contact. The coil circuit and the contact circuit are electrically separate.

## The equation

An ideal switch is

$$\text{closed: } v = 0 \qquad \text{open: } i = 0$$

Our model uses a very small and a very large resistance:

$$R_{closed} = 1\,\text{m}\Omega \qquad R_{open} = 10^{12}\,\Omega$$

A relay coil with resistance $R_c$ in ohms draws

$$I_c = \frac{V_c}{R_c}$$

## Behaviour

**DC:** closed passes current, open blocks it.

**Switch-on transient:** flipping a switch is what starts the RC and RL transients you study.

**AC and frequency:** our switch behaves the same at every frequency.

**Relay:** it turns on when the coil voltage reaches the pull-in value, $3.5\,\text{V}$ by default. It turns off only below $60\%$ of that, $2.1\,\text{V}$. This gap is called [[hysteresis]] and it stops chattering. The coil may be driven with either polarity.

## Real parts and our model

- Real contacts **bounce** for a few milliseconds, making several pulses from one press.
- They have current and voltage ratings, and arcing wears them.
- A real relay takes several milliseconds to move.
- A real relay coil is an inductor and needs a [[flyback diode]] when driven by a transistor.
- Our switch does not bounce. Our relay coil is a plain resistor.

## Measure it here

1. Place a $5\,\text{V}$ source, an SPST switch, a $1\,\text{k}\Omega$ resistor to ground and a ground.
2. Put CH1 between the switch and resistor. Set $2\,\text{V/div}$.
3. With the switch open, CH1 reads $0\,\text{V}$.
4. Close it. CH1 reads $5\,\text{V}$, or $2.5$ divisions, and the current is $5\,\text{mA}$.
5. Add a $100\,\mu\text{F}$ capacitor across the resistor and open and close the switch. Watch how the voltage falls when it opens.

## Worked examples

### 1. Basic

What is the voltage across an open switch in series with a resistor on $12\,\text{V}$?

$$i = 0 \quad \Rightarrow \quad v_R = 0 \quad \Rightarrow \quad v_{switch} = 12\,\text{V}$$

### 2. Exam style

A $100\,\Omega$ relay coil is fed from $5\,\text{V}$. Find current and power.

$$I = 50\,\text{mA} \qquad P = 0.25\,\text{W}$$

### 3. Design

A $5\,\text{V}$ supply must run a relay with $100\,\Omega$ coil and $3.5\,\text{V}$ pull-in through a series resistor $R$. Find the largest $R$ that still operates it.

$$5 \times \frac{100}{100 + R} \ge 3.5 \quad \Rightarrow \quad R \le 42.9\,\Omega$$

## Mistakes to watch for

- **A switch straight across a source.** Closing it shorts the source.
- **A switch in parallel with the load when you wanted series.** The load gets shorted instead of controlled.
- **Mixing up NC and NO.** The output works backwards.
- **Expecting an open switch to read zero volts.** It usually has the whole supply across it.

## Check yourself

1. What is the current through an open switch? **Answer:** Zero, for practical purposes.
2. Which relay contact conducts with no coil power? **Answer:** NC.
3. How many positions can an SPDT common connect to? **Answer:** Two.
4. The coil is at $3\,\text{V}$ and the relay is already on. Does it stay on? **Answer:** Yes, $3\,\text{V}$ is above $2.1\,\text{V}$.
5. Why are two switches in series an AND function? **Answer:** Both must be closed for current to flow.
