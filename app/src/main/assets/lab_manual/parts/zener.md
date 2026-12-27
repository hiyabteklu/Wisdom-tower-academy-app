# Zener Diodes

> A diode made to work safely in reverse breakdown, where its voltage stays nearly constant. Used as a simple voltage reference and clamp.

## What it is and how it is built

A Zener is a silicon PN junction with heavy, carefully controlled doping. The doping sets the breakdown voltage $V_Z$. The pins are anode (A) and cathode (K). For regulation the **cathode goes to the positive side**.

## The physics

Heavy doping makes the depletion region thin, so a modest reverse voltage creates a very strong field.

- **Zener effect:** the field pulls electrons straight through the gap by tunnelling. It dominates below about $5\,\text{V}$.
- **Avalanche effect:** fast carriers knock more carriers free. It dominates above about $6\,\text{V}$.

Breakdown is not damage, as long as the current and heat are limited.

## The equation

In regulation, with supply $V_s$ and series resistor $R_s$:

$$I_s = \frac{V_s - V_Z}{R_s} \qquad I_Z = I_s - I_L \qquad P_Z = V_Z I_Z$$

where $I_L$ is the load current, currents are in amperes and $P_Z$ is in watts. Regulation holds only while $I_Z > 0$.

## Behaviour

**DC, forward:** like an ordinary diode, about $0.6\,\text{V}$ at $10\,\text{mA}$ in our model.

**DC, reverse:** blocks until breakdown, then the voltage barely changes as current changes.

**Switch-on transient:** none in our model.

**AC:** a large sine is clipped at the breakdown voltage one way and at the forward drop the other way.

## Real parts and our model

A real Zener is rated at a stated test current, and near that current it sits close to its printed voltage. It has a power rating and drifts with temperature.

==In this simulator the breakdown voltage comes out about 0.8 V above the Zener V setting.== With the setting at $5.1\,\text{V}$ you will read about $5.9\,\text{V}$ at around $10\,\text{mA}$. Calculate with $5.9\,\text{V}$ when comparing with the meter.

## Measure it here

1. Place a $12\,\text{V}$ source and a $470\,\Omega$ resistor.
2. Connect the Zener **cathode** to the resistor and its anode to ground. Add a ground to the source.
3. Set Zener V to $5.1\,\text{V}$ and put CH1 on the cathode at $2\,\text{V/div}$.
4. CH1 reads about $5.94\,\text{V}$, nearly $3$ divisions.
5. Add $1\,\text{k}\Omega$ across the Zener. The voltage barely changes.
6. Lower the source to $8\,\text{V}$. It still regulates, with less Zener current.

## Worked examples

These use ideal printed values, as in an exam.

### 1. Basic

$V_s = 12\,\text{V}$, $R_s = 470\,\Omega$, $V_Z = 5.1\,\text{V}$, no load.

$$I_Z = \frac{6.9}{470} = 14.7\,\text{mA} \qquad P_Z = 75\,\text{mW}$$

### 2. Exam style

Add a $1\,\text{k}\Omega$ load.

$$I_L = 5.1\,\text{mA} \qquad I_Z = 14.7 - 5.1 = 9.6\,\text{mA}$$

### 3. Design

$V_s = 9\,\text{V}$, $V_Z = 5.1\,\text{V}$, load up to $10\,\text{mA}$, keep $5\,\text{mA}$ in the Zener.

$$R_s = \frac{9 - 5.1}{0.015} = 260\,\Omega$$

The nearby value $240\,\Omega$ gives a little extra current.

## Mistakes to watch for

- **Zener connected forward.** You read about $0.6\,\text{V}$.
- **No series resistor.** A very large current flows.
- **Too heavy a load.** The voltage drops below breakdown and regulation is lost.
- **Supply below $V_Z$.** The Zener does nothing.

## Check yourself

1. Which pin is positive for regulation? **Answer:** The cathode.
2. What happens to $I_Z$ when the load draws more? **Answer:** It decreases.
3. When is Zener power largest? **Answer:** With no load and the highest supply.
4. Which effect dominates at $12\,\text{V}$? **Answer:** Avalanche.
5. What does a $5.1\,\text{V}$ setting read here at about $10\,\text{mA}$? **Answer:** About $5.9\,\text{V}$.
