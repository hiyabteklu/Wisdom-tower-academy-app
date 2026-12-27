# 3D Breadboard game: plan and circuit skeleton

Status: PLAN ONLY. No app code yet. Follow AGENTS.md: work on `main`, never create a branch.

## Goal
Students place the GLB parts on a 3D breadboard, apply power or a function generator, read the scope, and the circuit behaves like a real one. Two modes:
- **Free build:** any wiring. The solver decides what happens. This covers "every combination".
- **Challenges:** the catalog below, each with a pass check.

## Reuse (do not rewrite)
- Solver: `data/lab/sim`. Part types and values: `data/lab/PartCatalog.kt`.
- Nets: `data/lab/NodeBuilder.kt` turns a `LabCircuit` (parts + wires) into nodes.
- Model loading: `ui/labgames/GlbModel.kt`. Scope: reuse the Lab3 pane.

## Core idea
`Board3D (holes, parts, jumpers) -> LabCircuit -> solver -> part voltages and currents -> 3D effects + scope`

Breadboard netting: each 5-hole strip (rows a-e, f-j, per column) is one node; each power rail is one node. Emit one `Wire` between consecutive occupied pins of a strip. Supply minus is `ground`.

## Skeleton (new folder `ui/bread3d`, each file under 250 lines)
| File | Job |
|---|---|
| `BreadModel.kt` | holes, strips, rails, placed parts, jumpers (pure Kotlin) |
| `BreadNetlist.kt` | board to `LabCircuit` (pure Kotlin, JVM tests) |
| `PartSpecs.kt` | GLB file, legs, pin order, values, limits |
| `BreadRenderer.kt` | many models, one model matrix each, shared camera. `GlbView` shows only one part, so this is new |
| `BreadPicking.kt` | tap ray to nearest hole or part |
| `BreadWires.kt` | legs and jumpers drawn in code |
| `BreadEffects.kt` | LED glow by current, button travel, burnt state |
| `BreadInstruments.kt` | power supply, function generator, probes |
| `BreadScreen.kt` | tray, value picker, run/stop, scope |
| `Challenges.kt` | catalog entries and pass checks |

## Parts
| GLB | `PartCatalog` type | Pin order (left to right) | Choices |
|---|---|---|---|
| `led` | `led` | A, K | colour |
| `resistor_axial`, `_blue` | `resistor` | 1, 2 | 10 ohm to 10M |
| `capacitor_ceramic`, `_film` | `capacitor` | 1, 2 | 100 pF to 1 uF |
| `capacitor_electrolytic` | `capacitor` | +, - (game checks polarity) | 1 to 1000 uF |
| `inductor_radial` | `inductor` | 1, 2 | 10 uH to 100 mH |
| `diode_switching` | `diode`, `zener` | A, K | 1N4148 or zener voltage |
| `push_button` | `push_switch` | 1, 2 | momentary |
| `to92` | `npn`, `pnp` | C, B, E (BC547/BC557) | beta |
| `to92` | `nmos` | S, G, D (2N7000) | |
| `to92` | `tl431` | REF, A, K | |
| `to220` | `reg_7805`, `reg_7812` | IN, GND, OUT | |
| `to220` | `nmos` | G, D, S (IRF540) | |
| `to220` | `scr` | K, A, G | |
| `to220` | `triac` | MT1, MT2, G | |

Map these orders to catalog pin indexes by NAME, not by position.

## Instruments
- Supply: `dc_source`, 0 to 12 V, current readout.
- Function generator: `ac_source`, `square_source`, `triangle_source`; frequency, amplitude, offset.
- Scope: CH1 and CH2 clip onto any hole. Meter: volts between two holes.

## Damage limits (NEW logic, game layer)
LED over 30 mA burns. Resistor over 0.25 W burns. Electrolytic reversed or over rating fails. Show the reason and a Reset button.

## Circuit catalog (current GLBs)
Values are starting points; verify each against the solver.

### A. First light (9 V)
- A1 LED + 470 ohm: lights, about 15 mA
- A2 LED with button
- A3 LEDs in series
- A4 LEDs in parallel, one resistor each
- A5 Voltage divider 10k/10k: 4.5 V
- A6 LED brightness with 220 ohm, 1k, 10k
- A7 Two buttons: series = AND, parallel = OR

### B. Capacitors, coils, scope
- B1 RC charge and discharge, 10k + 100 uF: tau 1 s
- B2 LED fade-out from a capacitor
- B3 Low-pass 1k + 100 nF: cutoff about 1.6 kHz
- B4 High-pass, same parts
- B5 Integrator and differentiator with a square wave
- B6 RL response
- B7 RLC resonance, 10 mH + 100 nF: about 5 kHz
- B8 Band-pass and notch filters

### C. Diodes
- C1 One-way conduction
- C2 Half-wave rectifier
- C3 Smoothing capacitor and ripple
- C4 Bridge rectifier, four diodes
- C5 Positive and negative clipper
- C6 Clamper
- C7 Voltage doubler
- C8 Diode OR and AND logic
- C9 Zener regulator 5.1 V

### D. Transistors
- D1 NPN switch driving an LED
- D2 PNP switch
- D3 NOT gate
- D4 AND, OR, NAND, NOR gates
- D5 Two-LED blinker (astable): 2 NPN, 2 x 10 uF, 2 x 47k, 2 x 470 ohm, about 1.5 Hz
- D6 One-shot timer (monostable)
- D7 Set/reset latch with two buttons
- D8 Delay-off light
- D9 Common-emitter amplifier: 47k/10k bias, 4.7k collector, 1k emitter, gain about -4.6
- D10 Emitter follower
- D11 Darlington pair
- D12 Differential pair
- D13 MOSFET switch

### E. Power and control
- E1 7805 supply from 9 V
- E2 Full supply: AC, bridge, capacitor, 7805
- E3 SCR latch
- E4 TRIAC switching AC
- E5 TL431 adjustable reference

### F. Needs NEW GLB models (solver types already exist)
Potentiometer (dimmer), 555 (blinker, tone, PWM), op-amp (gain, comparator, filters, oscillators), logic and counter ICs, 7-segment, buzzer, motor, relay, transformer, LDR, thermistor.

## Challenge format
`id, title, goal text, allowed parts, values, check`. A check reads solver results (for example LED current 5 to 20 mA, or output frequency 1 to 2 Hz), never exact hole positions, so any correct wiring passes.

## Build order (one slice per push, mark NOT compiled until CI passes)
- [ ] S1 `BreadModel`, `BreadNetlist`, tests for A1 and A5
- [ ] S2 renderer: board and camera
- [ ] S3 picking, place and remove LED and resistor
- [ ] S4 jumpers, supply, run, LED glow (A1-A7 playable)
- [ ] S5 capacitors, inductor, function generator, scope probes
- [ ] S6 diodes and damage limits
- [ ] S7 TO-92 and TO-220
- [ ] S8 challenges and pass checks

Not started until the owner says so. Test Lab3 first, since S5 reuses its scope.
