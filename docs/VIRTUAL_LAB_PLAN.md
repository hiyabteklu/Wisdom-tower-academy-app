# ECE Virtual Lab: plan (2026-12-25)

Goal: a "Virtual LAB" card in the Games tab that opens a working electronics workbench: place parts, wire them, run, measure.
Status: PLAN ONLY. No code yet.
Experiments, test values and IC list: docs/VIRTUAL_LAB_CONTENT.md.

## Decisions
- Native Kotlin + Compose Canvas. No new dependencies. Works offline. No Supabase changes.
- We write our own engine and draw our own symbols. Do not copy another app's code or icons.
- Not embedding CircuitJS in a WebView: it is GPL licensed and would bring obligations into this app.
- A part appears in the palette only when it really simulates. No dead icons.

## Files (all new, keep each under 10 KB)
- `data/lab/` (pure Kotlin, no Android imports): `Circuit.kt` (parts, pins, wires, nodes), `Matrix.kt` (linear solver), `Simulator.kt` (MNA + time stepping), `parts/*.kt` (one file per family)
- `ui/lab/`: `LabScreen.kt`, `LabCanvas.kt`, `LabSymbols.kt`, `LabPalette.kt`, `LabInspector.kt`, `LabScope.kt`, `LabStore.kt`
- Base path: `app/src/main/java/com/wisdomtower/academy/`
- Entry: a card in `ui/games/GameHubScreen.kt` (27 KB: use a patch script, docs/EDITING_LARGE_FILES.md) and one new state in `ui/games/GameTabScreen.kt`.

## Engine
- Modified Nodal Analysis. Backward Euler first for C and L, trapezoidal later.
- Newton-Raphson for diodes and transistors, with voltage limiting and an iteration cap.
- Digital parts: logic levels with a one-step delay, driven into the analog nodes.
- Simulation runs off the main thread. Default time step 5 us.
- Show a clear message for: no ground, shorted voltage source, no convergence. Never crash.

## Slices (one commit each)
- L1 Engine core: ground, wire, resistor, DC source. Test: voltage divider.
- L2 Capacitor, inductor, AC and square sources. Test: RC charge, RC filter cutoff (100 ohm + 400 nF is about 3.98 kHz).
- L3 Canvas: grid, place, move, rotate, delete, wire, pan, zoom, draw symbols.
- L4 Lab card + LabScreen + palette + value editor + run / pause / reset. **First usable version.**
- L5 Meters, probe, oscilloscope (RMS, peak-to-peak, min, max, average).
- L6 Save / load on the phone, undo, ready experiments (Ohm's law, divider, RC filter, rectifier).
- L7 Switches, diode, LED, Zener, bulb, fuse, potentiometer.
- L8 NPN, PNP, MOSFET N/P, op-amp, 555.
- L9 Gates, logic input/output, flip-flops, counter, registers, mux/demux, adder, 7-segment.
- L10 Dependent sources, transformer, relay, current source, more waveforms (triangle, sawtooth, pulse, noise).
- L11 Later: 7400 and 4000 series ICs, converters and regulators, DC motor, other special parts.
- L12 Last: phone sensors, microphone, audio. Permissions need owner approval and a Play policy check.

## Open (owner to decide; defaults used until then)
- Access: default is free for ECE students, no lock. Paid gating would be a separate slice.
- Who sees it: default is students whose level is any ECE year. UNSURE: exact level ids, read `GameEnrollment.kt` before L4.
- The lab card must not depend on a course having game chapters.

## Rules
Follow AGENTS.md. UNSURE: whether CI runs unit tests; check before claiming L1 or L2 pass.
