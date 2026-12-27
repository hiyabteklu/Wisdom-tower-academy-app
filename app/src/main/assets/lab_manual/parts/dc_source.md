# DC Sources

> A source supplies energy to a circuit. This chapter covers the DC voltage source, the power rail and the DC current source.

## What it is and how it is built

- **DC voltage source:** two pins, $+$ and $-$. It holds a fixed voltage between them. Real examples are batteries and bench power supplies.
- **Power rail:** one pin. It holds that pin at a fixed voltage measured from ground. It saves drawing a long supply wire.
- **DC current source:** two pins. It drives a fixed current, whatever voltage that takes.

A battery is built from two different electrode materials in an electrolyte. A bench supply takes mains power, rectifies and filters it, then uses a regulator to hold the output steady.

## The physics

Charge does not flow round a loop by itself, because resistance keeps removing its energy. A source puts energy back. In a battery a chemical reaction moves charge against the electric field, from one terminal to the other.

The energy given to each coulomb is the source voltage, or [[emf]], in volts (joules per coulomb).

## The equation

An ideal voltage source obeys

$$v_+ - v_- = V_s$$

for any current. An ideal current source obeys

$$i = I_s$$

for any voltage. The power delivered, in watts, is $P = V I$.

A real battery has [[internal resistance]] $r$ in ohms. With load current $I$,

$$V_{terminal} = V_s - I r \qquad I = \frac{V_s}{R_L + r}$$

where $R_L$ is the load resistance.

## Behaviour

**DC:** the value stays constant.

**Switch-on transient:** the source is at full value from $t = 0$. Any slow rise you see comes from capacitors or inductors in the circuit.

**AC and frequency:** a DC source has no frequency. To an AC signal, an ideal voltage source looks like a short circuit and an ideal current source looks like an open circuit. This rule is used in small-signal analysis.

## Current source direction

In this simulator the current flows from the $+$ pin to the $-$ pin **inside** the source, so conventional current leaves the $-$ pin into your circuit. This is the SPICE convention, and it may be the opposite of what the labels suggest to you. Check the sign with a meter.

## Real parts and our model

- Real supplies have internal resistance and a maximum current.
- Battery voltage falls as the battery discharges.
- Real supplies have some noise and ripple.
- Our DC source and rail are ideal: any current, no ripple. The separate **Device Battery** part includes internal resistance.

## Measure it here

1. Place a DC source set to $9\,\text{V}$, a $1\,\text{k}\Omega$ resistor and a ground on the $-$ pin.
2. Put CH1 on the $+$ node and set $2\,\text{V/div}$. The flat trace sits $4.5$ divisions above zero.
3. An ammeter in series reads about $9\,\text{mA}$.
4. For the current source, set $10\,\text{mA}$, ground the $+$ pin and connect $1\,\text{k}\Omega$ from the $-$ pin to ground.
5. The $-$ node reads about $+10\,\text{V}$.

## Worked examples

### 1. Basic

A $12\,\text{V}$ source feeds $240\,\Omega$.

$$I = 50\,\text{mA} \qquad P = 0.6\,\text{W}$$

### 2. Exam style

A battery with $V_s = 9\,\text{V}$ and $r = 1\,\Omega$ feeds $8\,\Omega$.

$$I = \frac{9}{9} = 1\,\text{A} \qquad V_{terminal} = 8\,\text{V}$$

### 3. Design

A current source must push $5\,\text{mA}$ through a load of up to $2\,\text{k}\Omega$. What voltage must the real circuit be able to reach?

$$V = 0.005 \times 2000 = 10\,\text{V}$$

A practical design needs a supply above $10\,\text{V}$ to leave some margin.

## Mistakes to watch for

- **Shorting a voltage source.** The simulator reports that the source is short-circuited.
- **Two different voltage sources in parallel.** They demand two voltages at one point, so the circuit cannot be solved.
- **Leaving a current source open.** The current has nowhere to go and the readings are meaningless.
- **No ground.** The simulator asks you to add one.
- **Reversed source.** The readings come out negative.

## Check yourself

1. What is the internal resistance of an ideal voltage source? **Answer:** Zero.
2. What is it for an ideal current source? **Answer:** Infinite.
3. Two $1.5\,\text{V}$ cells are in series, aiding. What is the total? **Answer:** $3\,\text{V}$.
4. A battery reads $6\,\text{V}$ open and $5.5\,\text{V}$ at $0.5\,\text{A}$. What is $r$? **Answer:** $1\,\Omega$.
5. $2\,\text{mA}$ flows from a current source into $4.7\,\text{k}\Omega$. What is the voltage? **Answer:** $9.4\,\text{V}$.
