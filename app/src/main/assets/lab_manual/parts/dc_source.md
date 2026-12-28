# DC Voltage, Rails, and Current Sources

> Independent DC sources continuously supply energy to a loop, either clamping a steady potential difference between two nodes or forcing a fixed current regardless of load resistance.

## How a source pushes charge uphill

In a passive loop, every resistor steals kinetic energy from drifting electrons and radiates it as heat. A source does the opposite job: non-electrical energy — chemical reactions inside a battery, regulated mains conversion inside a bench supply, or solar radiation in a photodiode cell — lifts charge carriers back up to a higher electric potential. The energy imparted to each coulomb is the source's [[electromotive force]] (emf), measured in volts ($\text{J/C}$).

This family gathers three distinct schematic primitives from `PartCatalog`: the two-terminal **DC voltage source** (`dc_source`, pins `+` and `-`), the single-pin **power rail** (`rail`, holding its connected wire at `v` volts relative to ground `0`), and the two-terminal **DC current source** (`current_source`, pins `+` and `-`). A separate **Device Battery** (`device_battery`) adds internal series resistance and appears with full chemical detail in the special sources chapter.

## Ideal constraints versus physical supplies

An ideal voltage source enforces $v_+ - v_- = V_s$ regardless of how much current the external circuit demands; its Thévenin internal resistance is strictly $0\,\Omega$. An ideal current source enforces $i = I_s$ regardless of how high the terminal voltage must climb to push that current; its Norton parallel resistance is strictly $\infty$. Power delivered by a source when current leaves its positive terminal equals $P = V I$ (when current is forced *into* the positive terminal — as happens when charging a battery — the source absorbs power instead).

Real voltage sources sag under load because of [[internal resistance]] $r$ from battery electrolytes, copper traces, and output pass transistors:

$$V_{\text{terminal}} = V_s - I r \qquad I = \frac{V_s}{R_L + r}$$

A fresh alkaline AA cell typically sits around $1.55\,\text{V}$ open-circuit with $r \approx 0.15$–$0.30\,\Omega$, climbing past several ohms as it depletes. A bench DC power supply hides tiny milliohm regulation error behind a feedback amplifier until load current hits its programmable **current limit** (CC mode), where it smoothly converts from a constant-voltage source into a constant-current source to keep parts from smoking. A real current source (such as a BJT current mirror or LED driver) obeys $i = I_s$ only while its output stays inside its [[compliance voltage]] window; open-circuit it, and it simply hits the supply rail instead of generating infinite voltage.

## Reading current-source polarity in this lab

Check `SourceDevices.kt` before trusting arrow memory: `CurrentSourceDevice` calls `mna.stampCurrent(nPos, nNeg, i)`, which injects conventional current from the `+` pin **through the source** to the `-` pin — meaning current leaves the `-` pin into your external circuit. That follows the classic SPICE passive-sign convention. Grounding the `+` pin and wiring a $1\,\text{k}\Omega$ resistor from `-` to ground with $I_s = 10\,\text{mA}$ therefore drives the `-` node to $+10.0\,\text{V}$. Reversing the pins swings the resistor node to $-10.0\,\text{V}$.

## Series, parallel, and small-signal roles

Stacking identical-polarity DC voltage sources in series sums their voltages ($9\,\text{V} + 9\,\text{V} = 18\,\text{V}$), while wiring two sources across a shared midpoint ground produces a dual $\pm V$ rail. Placing two unequal ideal voltage sources directly in parallel creates a mathematical contradiction (demanding two different potentials on one wire), and on real hardware dumps massive fault current between them. Current sources obey the exact dual rule: parallel current sources sum their currents cleanly ($I_1 + I_2$), whereas unequal ideal current sources in series conflict.

When analysing AC ripple or small audio signals riding on a DC bias (the [[superposition]] theorem), every ideal independent DC voltage source is replaced by a short circuit to ground (since $\Delta V = 0$), and every ideal independent DC current source is replaced by an open circuit (since $\Delta I = 0$).

## Bench safety, ratings, and typical failure modes

Battery banks and bench supplies store substantial energy. Shorting a lithium-ion cell or lead-acid car battery can deliver tens to hundreds of amperes, melting test leads, igniting insulation, or rupturing the cell violently; always fuse battery leads right at the positive post. When powering a fresh prototype from a bench supply, dial the voltage before connecting, and set the current limit slightly above expected draw (say $100\,\text{mA}$ for a small logic board) so a wiring slip dims the LED and flips CC mode instead of vaporising silicon.

Common failure modes include dead cells (open or high $r$ under load even though an unloaded voltmeter reads close to nominal), blown output protection fuses on bench supplies, and noisy dried-out bulk filter capacitors inside wall adapters that leak heavy $100/120\,\text{Hz}$ ripple onto the DC bus. To test a suspect battery honestly, measure voltage *under a realistic load resistor* rather than open-circuit.

## What the simulator actually solves

`VoltageSourceDevice` (`SourceDevices.kt`) stamps an exact ideal branch-current equation with $0\,\Omega$ internal resistance, unlimited output current, zero noise, zero ripple, and full output already active at $t = 0$. `Power Rail` (`rail`) is identical to a `dc_source` whose `-` pin is tied internally to node $0$ (ground). `Simulator.kt` rejects direct short circuits across `dc_source` pins with `ShortCircuitedSource`. Putting two unequal ideal voltage sources directly in parallel makes the MNA matrix singular (`Unsolvable`). Leaving a `current_source` open sends its current solely through `GMIN` ($10^{-12}\,\text{S}$ per node), producing absurd gigavolt node values or solver overflow.

## Worked battery-sag check

A $9\,\text{V}$ battery with $r = 1.0\,\Omega$ drives an $8.0\,\Omega$ heater load. Loop current is $I = 9.0/(8.0 + 1.0) = 1.0\,\text{A}$. Terminal voltage sags from $9.0\,\text{V}$ to $V_{\text{terminal}} = 9.0 - 1.0(1.0) = 8.0\,\text{V}$; load receives $8.0\,\text{W}$ while $1.0\,\text{W}$ heats the battery internally (giving $8/9 \approx 88.9\%$ efficiency).
