# ECE Virtual Lab: build plan

For the coding agent (Google AI Studio or any other). The owner is NOT a coder: do all code, config and docs yourself. Ask him only for things listed in "Owner's manual jobs", in simple words.
Experiments, test values and logic IC list: `docs/VIRTUAL_LAB_CONTENT.md`.

**The lab is a screen INSIDE the existing Wisdom Tower Academy app. Never create a separate or sample app, a new module, a web version, or a second app id. Do not change `applicationId` or add `applicationIdSuffix`.**

## 0. Before every session
1. Work from the LATEST `main` on GitHub. Never push an old workspace copy over newer commits.
2. Read this file, the content file, `AGENTS.md`. Then continue from the Progress log at the bottom.
3. The AGENTS.md read limits (4 reads, 8 KB) and its "one small slice" rule are for a small free-tier assistant; they do not apply to lab work. All other AGENTS.md rules apply.
4. **First run: do P0, P1, P2, P3 and P4 without stopping**, one commit each. P4 is the first version the owner can use. After P4, stop and report. Later runs: one phase at a time.
5. If you cannot run a build yourself, write the code anyway and say it is not compiled. If you must stop early, say why and which phase is next.

## 1. Hard rules
- Native Kotlin + Compose Canvas. No new app dependencies. Offline. No Supabase, payment, access or release changes. Year 3 packages stay untouched.
- Never edit `MainActivity.kt` (CI restores it by script). Never touch `.env*`, keys, `google-services.json`. After an export, confirm `.env.example` was not blanked.
- Public repo: no third-party app assets, icons, circuits, fonts, sounds or datasheet PDFs. Draw our own symbols. No GPL code.
- A part appears in the palette only when it really simulates.
- Never claim something builds or works without evidence.

## 2. Architecture
Base: `app/src/main/java/com/wisdomtower/academy/`. New files only, one job each, about 300 lines max.

`data/lab/` (pure Kotlin, no `android.*` or `org.json`):
- `model/`: `LabPart(id, type, x, y, rotation, params: Map<String, Double>)`, `Wire(from, to)` between `PinRef(partId, pin)` or junctions, `LabCircuit(parts, wires, settings)`
- `PartCatalog.kt`: per type: name, category, pins and grid offsets, params with unit, default, min, max
- `NodeBuilder.kt`: joins wired pins into nodes (union-find); ground = node 0
- `sim/Matrix.kt`: LU solve with partial pivoting
- `sim/Device.kt`: interface `stamp(mna, time, dt, guess)`, `commit(solution)`, `reset()`
- `sim/Simulator.kt`: `step()`, node voltages, part currents, `LabError`
- `sim/devices/`: one file per family

`ui/lab/`: `LabScreen`, `LabViewModel` (or state holder matching app style), `LabCanvas`, `LabSymbols`, `LabPalette`, `LabInspector`, `LabSettingsSheet`, `LabScope`, `LabStore`, `LabExperiments`.

## 3. Engine spec
- Modified Nodal Analysis. Extra unknown current for each voltage source, inductor or op-amp output as needed.
- R: conductance. C and L: companion models, backward Euler first; trapezoidal option later.
- Diodes and transistors: Newton-Raphson, junction voltage limiting, max 100 iterations, tolerance 1e-6 V. Add 1e-12 S from nodes to ground to avoid singular matrices.
- Ideal switch: 1e-3 ohm closed, 1e12 ohm open.
- Logic: 0/5 V, threshold 2.5 V, one-step propagation delay, output resistance 50 ohm. Edge-triggered parts act on rising edge.
- Default dt 5 us; user can change it. Run on `Dispatchers.Default`; publish a UI snapshot about 30 times per second. Stop when the screen leaves or app is backgrounded.
- Errors shown in plain words: "Add a ground", "Voltage source is short-circuited", "This circuit cannot be solved". No crashes, no NaN on screen.

## 4. Screen spec
Use the app's Wisdom theme (Day, Night, Transparent), respect display size and reduce-motion.
- Full-screen dotted grid with pan and pinch zoom. Parts and wires snap to grid.
- Add button opens a palette: categories, search, two columns of symbol + name.
- Tap palette item: placed at screen centre. Drag moves. Tap selects: rotate, delete, duplicate, edit value (number + unit: p n u m k M).
- Wiring: tap a pin, then tap another pin or a wire (makes a junction).
- Buttons: run/pause, reset, undo, redo, back.
- Settings: show voltage, current dots, labels, values; IEC symbols; time step; simulation speed; current speed.
- Voltage colouring on wires: positive, zero, negative clearly different.
- Scope: pick a node or part, trace on top, shows RMS, peak-to-peak, min, max, average; time and volt scale; close and hide.
- Save, open, rename, delete circuits on the phone (JSON with a `version` field). Ask before discarding unsaved work.

## 5. Entry point
- `ui/games/GameHubScreen.kt`, `CourseStep`: show a "Virtual Lab" `OpenCard` in the same grid as the course card, only when `packageList` has an ECE package (`eceYearOf(pkg) != null`). Add an `onOpenLab: () -> Unit` parameter to `GameHubScreen` and pass it down.
- Card picture: reuse `eceYearCover(year)` until the owner gives artwork.
- `ui/games/GameTabScreen.kt`: add `labOpen` state (`rememberSaveable`), show `LabScreen` when true, include it in `BackHandler`.
- Free for all ECE students (owner may change later). No package check.
- Check that the app's bottom bar does not cover lab buttons. If hiding it needs `MainActivity.kt`, keep the bar and pad instead.

## 6. Phases
| Phase | Build | Done when |
|---|---|---|
| P0 | `.github/workflows/lab-check.yml`: on push touching `app/**` and manual. Copy the steps of `build-apk.yml` (MainActivity restore, JDK, google-services, Android SDK, signing from the same secrets, Gradle, icons); run `testDebugUnitTest assembleRelease -PpaidUi=true`; upload the signed APK as an artifact, and the log. **No GitHub Release step.** | Workflow file added |
| P1 | Model, nodes, matrix, ground, wire, resistor, DC source, current source + unit tests | Experiments 1-3 pass |
| P2 | C, L, AC, square, triangle, sawtooth, pulse + tests | Experiments 4-6 pass |
| P3 | Canvas, symbols, place/move/rotate/delete/wire, pan/zoom | Compiles; model operations tested |
| P4 | LabScreen, palette, inspector, run/pause/reset, lab card (section 5) | **Owner can build experiment 2 on his phone** |
| P5 | Voltmeter, ammeter, ohmmeter, probe, text label, scope | RC filter trace and readings correct |
| P6 | Save/open, undo/redo, ready experiments menu, settings | Circuit survives app restart |
| P7 | SPST, SPDT, push switch, diode, LED, Zener, Schottky, bulb, fuse, potentiometer, diode bridge | Experiment 7 passes |
| P8 | NPN, PNP, MOSFET N/P, op-amp (with and without rails), 555 | Experiments 8-10 pass |
| P9 | Gates (2 and 4 input), NOT, logic in/out, D/JK/T flip-flops, latch, counter, SIPO, PISO, mux, demux, adder, 7-segment + decoder, LED bar | Experiment 11 passes |
| P10 | VCVS, VCCS, CCVS, CCCS, transformers, relay, other switches, rail, DC motor | Tests per part |
| P11 | ADC, DAC, Schmitt triggers, 78xx, AMS1117, TL431, AD633, monostable, 7400 and 4000 ICs (verify each pinout with the manufacturer datasheet) | Tests per family |
| P12 | Remaining: noise, AM, FM, wobbulator, solar cell, thermistor, photoresistor, varistor, memristor, special diodes/thyristors, triode, darlingtons, optocoupler, crystal, antenna, spark gap, extra displays | Tests per part |
| P13 | Phone sensors, microphone, buzzer/audio, script block. **Ask owner first** (permissions, Play policy). | Owner approves |

Unit tests live in `app/src/test/java/com/wisdomtower/academy/lab/`. If JUnit is missing, adding it as `testImplementation` only is allowed. Allow 1% tolerance for transient results.

## 7. Quality bar
- Smooth on a 2 GB RAM phone with 50 parts; no allocation inside the per-step solve loop.
- Touch targets at least 48 dp. No work on the main thread. Rotation keeps the circuit.

## 8. Owner's manual jobs
1. Give the agent the latest repo and the start instruction; export/push its commits to GitHub.
2. GitHub > Actions > Lab check. If red, send the agent the first error line or the log.
3. From P4: download the APK from the green Lab check run and install it over the current app (same app, same signature). Try the listed experiment; send screenshots of problems.
4. Before students get it: bump version, run "Build Release APK" (it publishes to GitHub Releases, and replaces the APK if the version was not bumped). Check whether the in-app update table `app_versions` needs a row.
5. Decide: keep free or make paid; optional card artwork (your own or licensed).

## Progress log
Agent: after each phase add one line: phase, date, commit, build result, what is next.
- Plan written 2026-12-25. No lab code yet. Next: P0.
