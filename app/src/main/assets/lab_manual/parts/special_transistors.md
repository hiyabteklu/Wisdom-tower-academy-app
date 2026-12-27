# Special Transistors

> Darlington pair, optocoupler and vacuum triode.

## What they are and how they are built

- **Darlington:** two transistors in one package, the first driving the base of the second.
- **Optocoupler:** an LED and a light-sensitive transistor sealed together. Pins A, K, C, E.
- **Triode:** a heated cathode, a wire grid and a plate in a vacuum. Pins P, G, K.

## The physics

In a Darlington the gains multiply. In an optocoupler only light crosses the gap, so the two sides are electrically isolated. In a triode, electrons boil off the hot cathode and the grid voltage controls how many reach the plate.

## The equations

$$\beta \approx \beta_1 \beta_2 \qquad \text{CTR} = \frac{I_C}{I_F}$$

where $I_F$ is the LED current. Our triode uses, when positive,

$$I_P = \frac{V_{PK} + \mu V_{GK}}{r_p}$$

with currents in amperes, voltages in volts, $r_p$ in ohms, and $\mu$ and $\beta$ without units.

## Behaviour

- **Darlington:** default gain $1000$. In our model it is one transistor with high gain, so $V_{BE}$ is about $0.6\,\text{V}$.
- **Optocoupler:** above about $1\,\text{mA}$ of LED current the output becomes a low resistance, about $20\,\Omega$ at $10\,\text{mA}$.
- **Triode:** default $\mu = 20$, $r_p = 5\,\text{k}\Omega$.

All three respond instantly here.

## Real parts and our model

A real Darlington needs about $1.3\,\text{V}$ base to emitter and saturates near $1\,\text{V}$. Real optocouplers are limited by CTR and speed. Real triodes need a heater.

## Measure it here

1. Drive the optocoupler LED from $5\,\text{V}$ through $330\,\Omega$.
2. On the output, connect $5\,\text{V}$ through $1\,\text{k}\Omega$ to C and ground E.
3. C falls near $0\,\text{V}$. Open the input and it returns to $5\,\text{V}$.

## Worked examples

### 1. Basic

Two gains of $50$ give about $2500$.

### 2. Exam style

$V_{PK} = 100\,\text{V}$, $V_{GK} = -2\,\text{V}$:

$$I_P = \frac{100 - 40}{5000} = 12\,\text{mA}$$

### 3. Design

For $10\,\text{mA}$ LED current from $5\,\text{V}$ with a $1.7\,\text{V}$ LED, use $330\,\Omega$.

## Mistakes to watch for

- **No LED resistor** on the optocoupler input.
- **Joining both grounds** when isolation is the point of the real circuit.
- **Positive triode plate at the cathode side.** It will not work as intended.

## Check yourself

1. What crosses an optocoupler's gap? **Answer:** Light.
2. Why use a Darlington? **Answer:** Very high current gain.
3. What makes a triode grid stop current? **Answer:** A negative enough voltage.
4. What is CTR for $5\,\text{mA}$ out and $10\,\text{mA}$ in? **Answer:** $50\%$.
5. Which triode pin emits electrons? **Answer:** K.
