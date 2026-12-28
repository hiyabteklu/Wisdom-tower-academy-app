# Ground

> Ground is the node a circuit treats as zero volts, giving every other voltage in the schematic a common reference and every return current a continuous path back to its source.

## Voltage needs a benchmark

Electric potential has no absolute zero that matters inside a closed circuit. Moving a coulomb of charge from point $a$ to point $b$ releases or absorbs an amount of energy determined solely by the difference between those two places, never by either number taken alone:

$$v_{ab} = v_a - v_b$$

Engineers pick one convenient conductor and declare its potential to be $0\,\text{V}$ so that a node voltage $v_a$ can stand as shorthand for $v_a - v_{\text{GND}}$. Relocating that label works exactly like shifting a surveyor's datum from sea level to the ground floor of a building. The elevation printed next to every doorway changes by the exact height of the lobby, yet every staircase keeps the same rise and run. In a circuit, moving the ground symbol shifts all printed node potentials by the same constant offset while leaving every branch voltage, every branch current, and every milliwatt of heat untouched.

## Three meanings hiding behind one word

Field technicians use the word ground for three physically different structures that only sometimes share a wire. A [[signal ground]] is an internal reference conductor — a copper plane on a printed circuit board, or the negative strap of a handheld battery pack — that lets amplifiers, microcontrollers, and sensors agree on zero volts without ever touching the planet. A [[chassis ground]] is the conductive metal enclosure of an instrument or appliance; bonding it to a reference shields delicate inner tracks from external electric fields and gives stray leakage currents a path to exit safely. An [[earth ground]] is a physical copper rod or buried grid bonded into damp soil and wired to the protective-earth prong of a mains outlet. Earth ground exists first for human safety: if a live wire frays and touches an earthed steel kettle body, fault current surges straight into earth and trips the breaker or blows the fuse before a hand touches the metal.

Confusion between those three concepts ruins equipment. A battery-powered multimeter floats relative to mains earth, so either probe can touch a live node without sending current to the floor. A bench oscilloscope is usually different: its BNC outer shell and alligator ground clip are wired through the power cord straight to mains earth. ==Clipping a grounded scope lead to any circuit node other than earth-referenced ground creates a dead short through the probe braid and can burn the board trace, blow the probe, or trip the bench supply.==

## Anatomy of a real return path

On paper, ground is a single crisp triangle or three tapering bars; on hardware, it is a piece of copper that carries current and obeys physics. Printed circuit boards dedicate entire unbroken layers — ground planes — to the return path because a wide flat sheet of copper has far lower resistance and inductance than a skinny trace. In a standard $1\,\text{oz/ft}^2$ copper layer ($35\,\mu\text{m}$ thick, room-temperature resistivity $\rho \approx 1.72 \times 10^{-8}\,\Omega\cdot\text{m}$), a narrow $0.25\,\text{mm}$ trace that is $100\,\text{mm}$ long has resistance:

$$R = \frac{\rho L}{A} = \frac{1.72 \times 10^{-8} \times 0.10}{0.25 \times 10^{-3} \times 35 \times 10^{-6}} \approx 0.197\,\Omega$$

If a motor pulse draws $2\,\text{A}$ down that trace, the "ground" end near the motor sits $0.39\,\text{V}$ above the power supply negative terminal. An analog sensor sharing that same strip mistakes the $0.39\,\text{V}$ bounce for a real signal, a failure known as [[ground bounce]] or common-impedance coupling. Audio consoles, battery chargers, and precision measurement rigs avoid the trap with [[star grounding]]: high-current motor or power returns run on separate heavy leads back to one central point at the supply bulk capacitor, meeting the sensitive signal return only at that single tie. On a PCB, widening a trace to a solid plane drops sheet resistance to roughly $0.5\,\text{m}\Omega$ per square and shrinks stray loop inductance so fast digital edges return directly underneath the signal trace that launched them.

## Symbols, connections, and split supplies

In schematics you will meet three distinct ground emblems: the stacked horizontal bars for earth ground, the open triangle for signal reference, and the diagonal rake for chassis ground. In this simulator there is a single `ground` symbol carrying one pin (`GND`, offset vertically at the top of the stacked bars). Every `ground` part you place on the board is merged into node $0$ inside the net builder, so two ground symbols placed on opposite corners of the canvas act as an ideal zero-ohm wire joining those nodes without drawing a line across the sheet.

Ground is never a drain where charge vanishes. By Kirchhoff's current law, every milliampere leaving the positive terminal of a source and flowing downward into ground travels along the return copper back into the negative terminal of that same source. Connecting two $9\,\text{V}$ sources in series and placing ground at their junction produces a split supply of $+9\,\text{V}$ and $-9\,\text{V}$ relative to that centre node — the standard power rail arrangement for dual-supply audio amplifiers and op-amp circuits.

## When return paths fail

A broken or high-resistance ground connection rarely announces itself with smoke right away; instead it makes unrelated circuits misbehave together. When an automotive tail-light loses its chassis bolt to corrosion, current from the brake filament sneaks backward through the turn-signal bulb to find another return path, causing both lamps to glow dimly and blink out of phase. On a lab breadboard, a loose jumper to the negative rail lets an op-amp output rail unpredictably or fills an oscilloscope trace with steady $50\,\text{Hz}$ or $60\,\text{Hz}$ mains hum picked up capacitively from room wiring.

To verify a real ground path with a handheld meter, kill power first and measure resistance or continuity from each module's ground pad directly to the supply negative terminal; a healthy bond reads well under $0.5\,\Omega$ once you subtract the probe-lead resistance. Under load, switch to DC millivolts and place both probes along the return strap itself — one near the supply, one near the load — to measure the true voltage drop created by load current. Re-torque star lugs, clean oxidized washers, add a heavy parallel braid, or stitch PCB planes with vias to eliminate the voltage offset.

## Safety and bench discipline

Because protective earth saves lives on AC mains equipment, never tape over, cut off, or defeat the third prong of a mains plug with a two-pin adapter. Double-insulated appliances (marked with a square inside a square) omit the earth pin legally because two independent barriers isolate live copper from anything a user can touch. When probing a circuit powered from a mains wall adapter or grounded bench supply, confirm whether the negative output terminal is floating or tied to earth before clipping a scope lead; when in doubt, power low-voltage experiments from an isolated battery pack or bench transformer and stay away from live mains wiring.

## How the simulator treats ground

The Modified Nodal Analysis solver in `Simulator.kt` anchors node $0$ at an exact mathematical $0\,\text{V}$ and requires at least one `ground` symbol anywhere in the circuit; omitting it halts simulation with a missing-ground error. Every node receives a tiny `GMIN` $= 10^{-12}\,\text{S}$ leakage path ($1\,\text{T}\Omega$) to node $0$ strictly to prevent singular matrices on floating islands. Unlike real copper foils and jumper leads, simulated ground has zero resistance, zero inductance, zero ground bounce, and zero mutual coupling between digital and analog currents. A real voltage probe's black lead belongs on signal ground; moving the red probe to any node reveals positive or negative potential relative to that anchor.

## Worked reference-node check

Consider three resistors — $1\,\text{k}\Omega$, $2\,\text{k}\Omega$, and $3\,\text{k}\Omega$ — wired in series across a $12\,\text{V}$ DC supply. Total resistance is $6\,\text{k}\Omega$, so loop current is $I = 12/6000 = 2\,\text{mA}$. Voltage drops are $2\,\text{V}$, $4\,\text{V}$, and $6\,\text{V}$ respectively. If ground sits at the bottom of the $3\,\text{k}\Omega$ resistor, the four nodes from top to bottom read $12\,\text{V}$, $10\,\text{V}$, $6\,\text{V}$, and $0\,\text{V}$. Move the ground symbol to the node between the $1\,\text{k}\Omega$ and $2\,\text{k}\Omega$ resistors and the same four nodes immediately read $+2\,\text{V}$, $0\,\text{V}$, $-4\,\text{V}$, and $-10\,\text{V}$, while every voltage difference and the $2\,\text{mA}$ current remain identical.
