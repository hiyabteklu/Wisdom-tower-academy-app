# DC Motor, Memristor, Crystal and Junction

> The remaining special parts.

## What they are

- **DC motor:** turns current into rotation.
- **Memristor:** a resistor that remembers the charge that passed through it.
- **Crystal:** a quartz resonator.
- **Junction:** a dot that joins wires.

## The equations

Motor, with back-EMF $E = K_e\omega$:

$$I = \frac{V - K_e\omega}{R}$$

Memristor, with state $x$ from $0$ to $1$:

$$R = R_{off}(1 - x) + R_{on}x$$

## Behaviour

- **Motor:** draws the most current at start. As it speeds up the current falls.
- **Memristor:** starts halfway. Current from pin 1 to pin 2 lowers its resistance. It changes slowly.

## Real parts and our model

- The motor has fixed inertia and friction and no inductance.
- The crystal model is **not** a resonator here. It behaves like a small resistor of about $40$ to $67\,\Omega$, so do not use it to study oscillators.

## Measure it here

1. Connect $12\,\text{V}$ through an ammeter to the motor.
2. It starts at $2.4\,\text{A}$ and settles near $1.92\,\text{A}$ at about $458$ RPM. This takes several seconds of simulated time, so use a larger time step.

## Worked examples

### 1. Basic

Start current: $12/5 = 2.4\,\text{A}$.

### 2. Exam style

At $\omega = 48\,\text{rad/s}$ and $K_e = 0.05$: $I = (12 - 2.4)/5 = 1.92\,\text{A}$.

### 3. Design

A memristor with $R_{on} = 100\,\Omega$ and $R_{off} = 10\,\text{k}\Omega$ starts at $5.05\,\text{k}\Omega$.

## Mistakes to watch for

- **A supply rated only for running current** cannot start a motor.
- **Crossing wires without a junction** does not connect them.

## Check yourself

1. Why does motor current fall? **Answer:** Back-EMF grows.
2. What does a memristor remember? **Answer:** Charge passed.
3. What does a junction do? **Answer:** Connects wires.
