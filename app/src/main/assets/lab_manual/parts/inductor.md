# Inductors

> A coil that stores energy in a magnetic field. Symbol $L$, unit henry (H). It passes steady current easily and opposes changes in current. This chapter also covers the transformer.

## What it is and how it is built

An inductor is insulated wire wound into a coil. The winding may have:

- **Air core:** low inductance, used at high frequency.
- **Ferrite core:** higher inductance, used in power converters and filters.
- **Laminated iron core:** large inductance at mains frequency. Thin sheets reduce wasted eddy currents.

For a long coil of $N$ turns, cross-section $A$ ($\text{m}^2$) and magnetic path length $l$ (m),

$$L = \frac{\mu N^2 A}{l}$$

where $\mu$ is the permeability of the core in H/m. Doubling the turns gives four times the inductance, if the rest stays the same.

## The physics

Current in the wire creates a magnetic field around it. In a coil the fields of all the turns add up. Energy is stored in that field.

If the current changes, the field changes. A changing field through the coil produces a voltage (Faraday's law). Its direction opposes the change (Lenz's law).

==The current through an inductor cannot jump. Trying to stop it suddenly produces a very large voltage.==

## The equation

The total flux linkage $\lambda$, in webers, is proportional to current:

$$\lambda = L i \qquad v = \frac{d\lambda}{dt} = L \frac{di}{dt}$$

with $v$ in volts, $i$ in amperes and $t$ in seconds. The input power is $vi = L i\,di/dt$. Adding the energy from zero current up to $I$ gives, in joules,

$$W = \int_0^I L i\,di = \tfrac{1}{2} L I^2$$

With no magnetic coupling between them:

$$L_{series} = L_1 + L_2 \qquad \frac{1}{L_{parallel}} = \frac{1}{L_1} + \frac{1}{L_2}$$

## Behaviour

### DC

Steady current means $di/dt = 0$, so there is no voltage across an ideal inductor. It acts as a wire.

### Switch-on transient

Apply $V$ through a resistor $R$. Then $V = iR + L\,di/dt$, so

$$i(t) = \frac{V}{R}\left(1 - e^{-t/\tau}\right) \qquad v_L(t) = V e^{-t/\tau} \qquad \tau = \frac{L}{R}$$

At the first instant the current is zero and the whole voltage is across the coil. After about $5\tau$ the current is nearly $V/R$.

### AC and frequency

The [[reactance]] in ohms is

$$X_L = 2\pi f L$$

It rises with frequency. The current **lags** the voltage by $90^\circ$. An ideal inductor takes no average power.

## Transformer

A transformer is two coils on a shared core. Changing flux from the primary induces a voltage in the secondary. With turns ratio $n = N_s/N_p$, an ideal transformer gives

$$v_s = n v_p \qquad i_p = n i_s$$

The pins are P+, P-, S+ and S-. Give both sides a path to ground so the node voltages are defined. With $n = 0.5$ and a $10\,\text{V}$ peak sine on the primary, the secondary gives $5\,\text{V}$ peak.

A real transformer does not pass DC. ==Our ideal model does, so do not learn DC behaviour from it.==

## Real parts and our model

- Winding wire has resistance. The inductor's **Series R** setting models it and is zero by default.
- Real cores saturate: past a certain current the inductance drops sharply.
- Real coils have core losses, capacitance between turns and a current rating.
- Our inductor has no saturation and no rating. Our transformer has no leakage, losses or core limit.

## Measure it here

1. Place a $5\,\text{V}$ DC source, a $100\,\Omega$ resistor, a $100\,\text{mH}$ inductor to ground and a ground.
2. Put CH1 between the resistor and the inductor.
3. Set $1\,\text{V/div}$ and $500\,\mu\text{s/div}$, so the screen is $5\,\text{ms} = 5\tau$.
4. Press Reset, then Run.
5. CH1 starts near $5\,\text{V}$ and falls. At $1\,\text{ms}$, two divisions across, it reads about $1.84\,\text{V}$. It ends near zero.
6. An ammeter in series settles at about $50\,\text{mA}$.

## Worked examples

### 1. Basic

Find the energy in a $10\,\text{mH}$ inductor carrying $2\,\text{A}$.

$$W = \tfrac{1}{2} \times 0.010 \times 2^2 = 20\,\text{mJ}$$

### 2. Exam style

$L = 0.5\,\text{H}$ and $R = 50\,\Omega$ are connected to $10\,\text{V}$. When does the current reach $150\,\text{mA}$?

$$\tau = 10\,\text{ms} \qquad I_{final} = 200\,\text{mA}$$

$$150 = 200\left(1 - e^{-t/10\,\text{ms}}\right) \qquad t = 10 \ln 4 = 13.9\,\text{ms}$$

### 3. Design

Find the inductance that has $1\,\text{k}\Omega$ reactance at $10\,\text{kHz}$.

$$L = \frac{X_L}{2\pi f} = \frac{1000}{2\pi \times 10^4} = 15.9\,\text{mH}$$

## Mistakes to watch for

- **An inductor straight across a DC source.** With no resistance, the current keeps climbing for as long as you run.
- **Switching off a coil with no path for its current.** A real circuit produces a high voltage spike. Put a [[flyback diode]] across the coil.
- **Using millihenries as henries.** The time constant is 1000 times wrong.
- **Using $RC$ for an RL circuit.** The time constant is $L/R$, so a larger $R$ makes it faster.
- **Expecting a real transformer to work on DC.** Its output would be zero once the flux stops changing.

## Check yourself

1. What is the voltage across an ideal inductor carrying steady DC? **Answer:** Zero.
2. What is $\tau$ for $20\,\text{mH}$ and $10\,\Omega$? **Answer:** $2\,\text{ms}$.
3. What is $X_L$ for $1\,\text{mH}$ at $1\,\text{kHz}$? **Answer:** $6.28\,\Omega$.
4. Current rises at $100\,\text{A/s}$ through $50\,\text{mH}$. What is the voltage? **Answer:** $5\,\text{V}$.
5. A transformer has $n = 2$ and $6\,\text{V}$ RMS in. What comes out? **Answer:** $12\,\text{V}$ RMS, with half the current available for the same power.
