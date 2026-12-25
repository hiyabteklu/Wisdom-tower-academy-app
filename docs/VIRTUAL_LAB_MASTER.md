# Virtual Lab MASTER order (owner, 2026-12-25)

For Google AI Studio. Do everything in ONE run, without stopping. Commit and push after each part below. The owner is not a coder.
This file wins over older lab docs where they differ. Also do sections A (wiring through dots), B (zoom and 3D) and C (detailed pages) of `VIRTUAL_LAB_NEXT.md`, using its four model examples. Screen buttons: `VIRTUAL_LAB_UI.md`.
The goal is a serious instrument that feels as smooth as a good commercial simulator, not a cartoon. Use our own brand and drawings; copy no assets.

## Part 0. Make it build
The latest `LabCockpit.kt`, `LabHome.kt`, `LabActivity.kt` were never compiled. Fix all errors.

## Part 1. Smooth and solid
- Simulation runs off the main thread. The screen redraws from one immutable snapshot, at display frame rate.
- A moving trace or current dot must not recompose the whole screen: draw in separate Canvas layers, cache the grid and symbols, no allocation per frame.
- Ring buffers for scope data. Keep peaks when drawing (min/max per pixel column).
- Gestures: no jumps, no accidental moves (small drag threshold), fling to scroll, pinch around the fingers, 48 dp touch targets, pins snap generously.
- Test with 50 parts on a 2 GB phone. Target 60 fps while idle and panning, 30 fps at least while simulating.

## Part 2. Look like real equipment
- One stroke width family, sharp symbols, consistent sizes, aligned to the grid.
- Labels never cover pins, wires or symbols. Small, calm typography; values in engineering units.
- Restrained colour: neutral parts, accent for selection, clear positive/zero/negative wire colours.
- Parts react truthfully: LED and bulb brightness follow current, switches move, meters show live numbers, overloaded parts show a warning.

## Part 3. Scope lives ON the workspace
- The scope is an instrument placed in board coordinates ABOVE the circuit. It is never a floating overlay and never covers the circuit or other screens.
- The workspace is large in all directions (at least 4 screens wide and 4 tall), grows when parts near an edge, and scrolls freely up, down, left and right.
- Scroll up to the scope, down to the circuit. It pans, zooms and tilts with the board.
- A small **Scope** and **Circuit** jump button glides between them; **Fit** shows both.
- Probe leads are drawn from each channel (CH1-CH4, own colour) to the probed point.
- Real controls on its face: V/div and position knobs per channel, T/div, trigger level/edge/mode, run/stop, single, cursors, readouts (RMS, P-P, Min, Max, Avg, Frequency). Knobs turn by dragging and step by tapping.
- Function generator and multimeter are built the same way, as instruments on the board.

## Part 4. Every component works
- Go through `PartCatalog` and the drawer one by one. For each: symbol, pins, editable values, correct simulation, unit test, works after save/load, rotate, duplicate, undo.
- A part that does not yet simulate correctly is finished now; if truly impossible offline, remove it from the drawer and list it.
- Write `docs/VIRTUAL_LAB_PART_STATUS.md`: part, pass/fail, test name. Never mark pass without a test.

## Part 5. All manuals
- One full page for EVERY component in the drawer and EVERY instrument, to the depth of the model examples: definition, symbol and pins, principle, behaviour and graph, formulas with units, worked example, common mistakes, "Try it" circuit.
- Instrument pages use our real control drawings with numbered callouts and step-by-step reading.
- Store the text as app data, one file per family, so it works offline.

## Part 6. Worked examples
Each has: goal, circuit (loads ready wired and tidy, with probes set), steps, theory with numbers, what to read on the instruments, expected result, one question with answer. Verify every number with a test.
| Example | Setup | Expected |
|---|---|---|
| Voltage divider | 10 V, 1k + 1k | 5 V |
| Parallel currents | 12 V, 1k parallel 2k | 12 + 6 = 18 mA |
| Thevenin | 12 V, 4k series, 12k to ground, 6k load | Vth 9 V, Rth 3k, load 6 V |
| RC charging | 5 V, 1k, 100 uF | 3.16 V at 0.1 s |
| RL rise | 10 V, 100 ohm, 100 mH | 63.2 mA at 1 ms, final 100 mA |
| RC low-pass | 1k, 100 nF | cutoff 1.59 kHz |
| RC high-pass | 400 nF, 100 ohm | cutoff 3.98 kHz |
| Series RLC | 10 ohm, 10 mH, 1 uF | resonance 1.59 kHz, Q 10 |
| Half-wave rectifier | 5 V peak, diode, load | peak about 4.3 V |
| Bridge rectifier | 10 V peak | peak about 8.6 V |
| Zener regulator | 12 V, 470 ohm, 5.1 V Zener, 1k load | 14.7 mA total, 5.1 mA load |
| LED resistor | 5 V, 2 V LED, 330 ohm | about 9.1 mA |
| Transistor switch | NPN, 5 V, base 10k, collector 1k | saturated, output near 0 V |
| Inverting op-amp | 1k in, 10k feedback | gain -10 |
| Non-inverting op-amp | 1k, 10k | gain 11 |
| 555 astable | 1k, 10k, 10 uF | about 6.9 Hz |
| Full adder | gates | full truth table |
| Counter and 7-segment | clock, counter, decoder | counts 0 to 9 |
Add more for any family not covered.

## Finish
Update the Progress log in `VIRTUAL_LAB_PLAN.md`: done, not done, not tested.
