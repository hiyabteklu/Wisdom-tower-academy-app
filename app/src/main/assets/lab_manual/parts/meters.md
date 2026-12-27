# Meters and Probes

> Parts that measure without being part of the design: voltmeter, ammeter, ohmmeter, frequency meter and probe.

## What they are and how they are built

A real digital meter turns the quantity into a voltage and feeds an analog-to-digital converter. Current is measured across a small [[shunt]] resistor. Resistance is measured by sending a known current and reading the voltage.

## The physics

Measuring takes a little energy from the circuit. A good meter takes so little that the circuit behaves as before. So a voltmeter needs a very high resistance and an ammeter a very low one.

## The equations

The voltmeter reads the difference between its pins, in volts:

$$V = v_+ - v_-$$

The ohmmeter sends $I_t = 1\,\text{mA}$ and reads

$$R = \frac{V}{I_t}$$

The frequency meter times rising crossings of the middle level and reports

$$f = \frac{1}{T}$$

## Behaviour

- **Voltmeter:** connect in parallel. It has $100\,\text{M}\Omega$ here.
- **Ammeter:** connect in series. It drops no voltage here. A positive reading means current goes in at $+$ and out at $-$.
- **Ohmmeter:** use on an unpowered part. Above $100\,\text{M}\Omega$ or with a negative result it shows OL.
- **Frequency meter:** connect across the signal. It shows dashes until it has seen a full period.
- **Probe:** one pin. It reads that node against ground.

On AC, the voltmeter, ammeter and probe show the value at that instant, **not the RMS value**. Use the scope for AC.

## Real meters and our model

- A typical real multimeter has about $10\,\text{M}\Omega$ input resistance.
- A real ammeter drops some voltage and has a fuse.
- Real meters have limited accuracy and update a few times per second.

## Measure it here

1. Build a $10\,\text{V}$ source with two $1\,\text{k}\Omega$ resistors in series and a ground.
2. A voltmeter across the lower resistor reads $5\,\text{V}$.
3. An ammeter in series reads $5\,\text{mA}$.
4. Disconnect one resistor completely and put the ohmmeter across it. It reads $1\,\text{k}\Omega$.
5. Put the frequency meter across a $1\,\text{kHz}$ source. It reads $1\,\text{kHz}$.

## Worked examples

### 1. Basic

An ohmmeter measures $2.2\,\text{V}$ at $1\,\text{mA}$, so $R = 2.2\,\text{k}\Omega$.

### 2. Exam style

A $10\,\text{M}\Omega$ voltmeter measures the lower of two $10\,\text{M}\Omega$ resistors on $10\,\text{V}$. The lower pair becomes $5\,\text{M}\Omega$:

$$V = 10 \times \frac{5}{15} = 3.33\,\text{V}$$

The true value without the meter is $5\,\text{V}$.

### 3. Design

A shunt must give $50\,\text{mV}$ at $2\,\text{A}$.

$$R = \frac{0.05}{2} = 25\,\text{m}\Omega \qquad P = 0.1\,\text{W}$$

## Mistakes to watch for

- **Ammeter in parallel.** It short-circuits the part.
- **Voltmeter in series.** Almost no current flows.
- **Ohmmeter on a powered circuit.** The reading is wrong.
- **Reading an AC value as RMS.** The number keeps changing.

## Check yourself

1. What is the ideal voltmeter resistance? **Answer:** Infinite.
2. What is the ideal ammeter resistance? **Answer:** Zero.
3. An ammeter shows $-3\,\text{mA}$. Why? **Answer:** Current enters the $-$ pin.
4. What is the frequency for a period of $4\,\text{ms}$? **Answer:** $250\,\text{Hz}$.
5. Why can a meter change a circuit? **Answer:** It draws current or drops voltage.
