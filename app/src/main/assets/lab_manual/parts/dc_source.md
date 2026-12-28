# DC Voltage, Rails, and Current Sources

> A DC source supplies energy to a circuit, holding either a steady voltage between two points or a steady current through them.

## Why a circuit needs a source

Charges moving through a resistor give up energy as heat, so a current cannot continue on its own. A source puts that energy back. A battery does it by chemical reaction, a bench supply by converting mains power, and a solar cell by absorbing light. The energy given to each coulomb of charge is the [[electromotive force]] (emf), measured in volts:

$$\mathcal{E} = \frac{W}{Q}$$

## The three sources on your board

The **DC voltage source** has two terminals, $+$ and $-$, and keeps a set voltage between them.

The **power rail** has a single terminal. It holds that point at a set voltage measured from ground, which keeps busy schematics tidy. A $5\,\text{V}$ rail is a $5\,\text{V}$ source whose negative side is already connected to ground.

The **DC current source** has two terminals and drives a set current, whatever voltage that takes.

## Ideal and real sources

An ideal voltage source keeps its voltage $V_s$ however much current is drawn. It has zero internal resistance. An ideal current source keeps its current $I_s$ however high its voltage must rise. It has infinite internal resistance.

A real voltage source has some [[internal resistance]] $r$, so its terminal voltage falls as the load current $I$ grows:

$$V_t = V_s - Ir$$

With a load resistance $R_L$ the current is:

$$I = \frac{V_s}{R_L + r}$$

A fresh alkaline AA cell gives about $1.55\,\text{V}$ with no load, and typically has $r$ between $0.15$ and $0.3\,\Omega$. The resistance rises as the cell runs down.

A bench supply holds its voltage until the load reaches the **current limit** you set. It then changes to constant-current mode and lowers the voltage to protect the circuit. A real current source, such as an LED driver, works only within its [[compliance voltage]], the range of voltage it can produce.

## Which way the current flows

In the Virtual Lab, the current source sends current out of its $-$ terminal into your circuit. It returns through the $+$ terminal. Check this before you wire it.

Connect $+$ to ground, put $1\,\text{k}\Omega$ between $-$ and ground, and set $10\,\text{mA}$. The voltage at the $-$ terminal is:

$$V = IR = 0.010 \times 1000 = 10\,\text{V}$$

Swap the two terminals and the reading becomes $-10\,\text{V}$.

## Combining sources

Voltage sources in series add when they point the same way: two $9\,\text{V}$ batteries give $18\,\text{V}$. Ground the point between them and you get $+9\,\text{V}$ and $-9\,\text{V}$, a dual supply.

==Never connect unequal voltage sources directly in parallel.== A very large current flows from one into the other.

Current sources in parallel add their currents. Unequal current sources must not be put in series, because one wire cannot carry two different currents.

In [[superposition]] analysis, you switch off sources one group at a time: replace a voltage source with a wire and a current source with an open gap.

## Safety and faults

A shorted lithium-ion cell or car battery can deliver hundreds of amperes, enough to melt wires or rupture the cell. Fuse battery leads close to the positive terminal. On a bench supply, set the voltage and a low current limit before you connect a new circuit.

A worn battery may read nearly normal with no load and then collapse when used, so test it with a suitable load resistor connected. A dead bench supply may have a blown fuse. A wall adapter with dried-out capacitors produces heavy [[ripple]], an unwanted rise and fall on the DC output.

## Using it in the Virtual Lab

Lab sources are ideal: no internal resistance, no current limit, no noise, and full output from the start. To see voltage sag, add a small resistor in series with the source to act as $r$. Three mistakes to avoid:

- Do not join the two terminals of a voltage source with a plain wire. The lab reports a short circuit.
- Do not place unequal voltage sources in parallel. The circuit cannot be solved.
- Do not leave a current source unconnected. The reading becomes meaninglessly large.

## Worked example: battery under load

A $9\,\text{V}$ battery with $r = 1\,\Omega$ drives an $8\,\Omega$ heater.

$$I = \frac{9}{8 + 1} = 1\,\text{A}$$

$$V_t = 9 - (1)(1) = 8\,\text{V}$$

The heater receives $8\,\text{W}$ and $1\,\text{W}$ heats the battery, so the efficiency is $8/9$, about $88.9\%$.

## Check yourself

1. A $12\,\text{V}$ source with $r = 0.5\,\Omega$ supplies $2\,\text{A}$. What is the terminal voltage? **Answer:** $11\,\text{V}$.
2. A $5\,\text{mA}$ current source feeds $2\,\text{k}\Omega$. What voltage appears across the resistor? **Answer:** $10\,\text{V}$.
