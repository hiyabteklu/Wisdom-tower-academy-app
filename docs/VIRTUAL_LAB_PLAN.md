# ECE Virtual Lab: build plan

For the coding agent (Google AI Studio or any other). The owner is NOT a coder: do all code, config and docs yourself. Ask him only for things listed in "Owner's manual jobs", in simple words.
Experiments, test values and logic IC list: `docs/VIRTUAL_LAB_CONTENT.md`.

## Owner's orders (these win over anything else in the repo)
1. **Work nonstop, as far as you possibly can.** Do P0 to P12 in order without stopping to ask or report. Stop only when your capacity runs out or at P13.
2. **Paid feature.** Needs at least one Electrical and Computer Engineering year package (any of Year 1 to 5). See section 5.
3. **Full screen, cool, our app theme, circuit-board look.** See section 4.
4. **Inside the existing app.** Never a separate or sample app, new module, web version or second app id. Do not change `applicationId` or add `applicationIdSuffix`.

## 0. How to work
1. Start from the LATEST `main` on GitHub. Never push an old workspace copy over newer commits.
2. Read this file, the content file, `AGENTS.md`. Continue from the Progress log at the bottom.
3. AGENTS.md read limits, "one small slice" and patch-script size rules are for a small free-tier assistant; they do not apply here. All its other rules apply.
4. One commit per phase, pushed to GitHub. Keep `main` compiling. If you cannot run a build, review your code carefully, write "not compiled" in the log and continue.
5. When you must stop, add the log line: what is done, what is next.

## 1. Hard rules
- Native Kotlin + Compose Canvas. No new app dependencies. Lab works offline. No Supabase, payment or release changes. The only access change allowed is the one read-only function in section 5. Year 3 packages and their selling stay untouched.
- Never edit `MainActivity.kt` (CI restores it by script). Never touch `.env*`, keys, `google-services.json`. After an export, confirm `.env.example` was not blanked.
- Public repo: no third-party app assets, icons, circuits, fonts, sounds or datasheet PDFs. Draw our own symbols. No GPL code.
- A part appears in the palette only when it really simulates.
- Never claim something builds or works without evidence.

## 2. Architecture
Base: `app/src/main/java/com/wisdomtower/academy/`. One job per file, about 300 lines max.

`data/lab/` (pure Kotlin, no `android.*` or `org.json`):
- `model/`: `LabPart(id, type, x, y, rotation, params: Map<String, Double>)`, `Wire(from, to)` between `PinRef(partId, pin)` or junctions, `LabCircuit(parts, wires, settings)`
- `PartCatalog.kt`: per type: name, category, pins and grid offsets, params with unit, default, min, max
- `NodeBuilder.kt`: joins wired pins into nodes (union-find); ground = node 0
- `sim/Matrix.kt`: LU solve with partial pivoting
- `sim/Device.kt`: interface `stamp(mna, time, dt, guess)`, `commit(solution)`, `reset()`
- `sim/Simulator.kt`: `step()`, node voltages, part currents, `LabError`
- `sim/devices/`: one file per family

`ui/lab/`: `LabActivity`, `LabScreen`, `LabViewModel`, `LabCanvas`, `LabBoard`, `LabSymbols`, `LabPalette`, `LabInspector`, `LabSettingsSheet`, `LabScope`, `LabStore`, `LabExperiments`.

## 3. Engine spec
- Modified Nodal Analysis. Extra unknown current for each voltage source, inductor or op-amp output as needed.
- R: conductance. C and L: companion models, backward Euler first; trapezoidal option later.
- Diodes and transistors: Newton-Raphson, junction voltage limiting, max 100 iterations, tolerance 1e-6 V. Add 1e-12 S from nodes to ground to avoid singular matrices.
- Ideal switch: 1e-3 ohm closed, 1e12 ohm open.
- Logic: 0/5 V, threshold 2.5 V, one-step propagation delay, output resistance 50 ohm. Edge-triggered parts act on rising edge.
- Default dt 5 us; user can change it. Run on `Dispatchers.Default`; publish a UI snapshot about 30 times per second. Stop when the screen leaves or app is backgrounded.
- Errors shown in plain words: "Add a ground", "Voltage source is short-circuited", "This circuit cannot be solved". No crashes, no NaN on screen.

## 4. Look and screen
**Full screen:** `LabActivity` (declared in the manifest, same app), edge to edge, system bars hidden (swipe to show), no app top bar or bottom nav. Respect the notch with insets. Rotation keeps the circuit.

**Theme:** wrap in the app's theme and follow Day, Night, Transparent: `WisdomColors`, `WisdomCyan` accent, glass panels (`wisdomGlass` / `WisdomGlassCard`), app fonts, haptics, display size, reduce-motion.

**Circuit-board look** (drawn by us in `LabBoard`): PCB background with faint copper traces, solder pads and vias over the grid; very subtle so parts stay readable; wires look like glowing traces; current shown as moving dots; small power-on animation when Run is pressed (none with reduce-motion). Day theme uses a light board.

- Pan and pinch zoom. Parts and wires snap to grid.
- Add button opens a palette: categories, search, two columns of symbol + name.
- Tap palette item: placed at screen centre. Drag moves. Tap selects: rotate, delete, duplicate, edit value (number + unit: p n u m k M).
- Wiring: tap a pin, then tap another pin or a wire (makes a junction).
- Buttons: run/pause, reset, undo, redo, back.
- Settings: show voltage, current dots, labels, values; IEC symbols; time step; simulation speed; current speed.
- Wire colour shows positive, zero, negative voltage.
- Scope: pick a node or part, trace on top, RMS, peak-to-peak, min, max, average; time and volt scale; close and hide.
- Save, open, rename, delete circuits on the phone (JSON with a `version` field). Ask before discarding unsaved work.

## 5. Entry point and paid lock
**Card:** `ui/games/GameHubScreen.kt`, `CourseStep`: "Virtual Lab" `OpenCard` in the same grid as the course card, shown when `packageList` has an ECE package (`eceYearOf(pkg) != null`). Use `eceYearCover(year)` as picture until the owner gives artwork. Label it "Package required" when locked. Pass an `onOpenLab` callback to `ui/games/GameTabScreen.kt`.

**Who can open:** signed in AND owns any ECE Year 1-5 package (either semester counts, Year 3 too), or `__all__`. Do NOT use `CourseAccess.owned` from `staticAccess`: it opens everything when enforcement is off. Add to `data/content/ContentAccess.kt`, changing nothing else there:
```kotlin
suspend fun ownsAnyEce(signedIn: Boolean): Boolean {
    if (!signedIn) return false
    val access = liveAccess(true) ?: return false
    return access.packages.any { it == ALL_PACKAGES || it.startsWith("ece-y") }
}
```
It reuses the saved answer offline.

**Locked tap:** open the same `PaidPurchaseScreen` that locked games use, for the student's own ECE year package (see how `GameTabScreen` and `rememberPaidOfferForScope` do it; read `PaidCheckoutOffer.kt`, do not invent scope paths or prices). No offer (Play build or no price): show "Package required" text, no price. After a purchase or grant the lab opens without reinstalling.

**Check again** inside `LabActivity`; close it if not owned. Add "Virtual Lab" to the ECE bullet on the purchase screen ONLY after P4 works.

## 6. Phases
| Phase | Build | Done when |
|---|---|---|
| P0 | `.github/workflows/lab-check.yml`: on push touching `app/**` and manual. Copy the steps of `build-apk.yml` (MainActivity restore, JDK, google-services, Android SDK, signing from the same secrets, Gradle, icons); run `testDebugUnitTest assembleRelease -PpaidUi=true`; upload the signed APK as an artifact, and the log. No GitHub Release step. | Workflow added |
| P1 | Model, nodes, matrix, ground, wire, resistor, DC source, current source + unit tests | Experiments 1-3 pass |
| P2 | C, L, AC, square, triangle, sawtooth, pulse + tests | Experiments 4-6 pass |
| P3 | Board background, canvas, symbols, place/move/rotate/delete/wire, pan/zoom | Model operations tested |
| P4 | LabActivity, palette, inspector, run/pause/reset, card and paid lock (section 5) | Experiment 2 buildable on a phone; locked for non-owners |
| P5 | Voltmeter, ammeter, ohmmeter, probe, text label, scope | RC filter trace and readings correct |
| P6 | Save/open, undo/redo, ready experiments menu, settings | Circuit survives app restart |
| P7 | SPST, SPDT, push switch, diode, LED, Zener, Schottky, bulb, fuse, potentiometer, diode bridge | Experiment 7 passes |
| P8 | NPN, PNP, MOSFET N/P, op-amp (with and without rails), 555 | Experiments 8-10 pass |
| P9 | Gates (2 and 4 input), NOT, logic in/out, D/JK/T flip-flops, latch, counter, SIPO, PISO, mux, demux, adder, 7-segment + decoder, LED bar | Experiment 11 passes |
| P10 | VCVS, VCCS, CCVS, CCCS, transformers, relay, other switches, rail, DC motor | Tests per part |
| P11 | ADC, DAC, Schmitt triggers, 78xx, AMS1117, TL431, AD633, monostable, 7400 and 4000 ICs (verify each pinout with the manufacturer datasheet) | Tests per family |
| P12 | Noise, AM, FM, wobbulator, solar cell, thermistor, photoresistor, varistor, memristor, special diodes/thyristors, triode, darlingtons, optocoupler, crystal, antenna, spark gap, extra displays | Tests per part |
| P13 | Phone sensors, microphone, buzzer/audio, script block. **Stop and ask owner** (permissions, Play policy). | Owner approves |

Unit tests live in `app/src/test/java/com/wisdomtower/academy/lab/`. If JUnit is missing, adding it as `testImplementation` only is allowed. Allow 1% tolerance for transient results.

## 7. Quality bar
- Smooth on a 2 GB RAM phone with 50 parts; no allocation inside the per-step solve loop.
- Touch targets at least 48 dp. No simulation on the main thread.

## 8. Owner's manual jobs
1. Give the agent the latest repo and the start instruction; make sure its commits reach GitHub.
2. GitHub > Actions > Lab check. If red, send the agent the first error line or the log.
3. Download the APK from the green run and install it over the current app. Try: an account with an ECE package (opens) and one without (locked). Send screenshots of problems.
4. Before students get it: bump version, run "Build Release APK" (publishes to GitHub Releases; replaces the APK if the version was not bumped). Check whether `app_versions` needs a row.
5. Optional: card artwork (your own or licensed).

## Progress log
Agent: after each phase add one line: phase, date, commit, build result, what is next.
- Plan written 2026-12-25. No lab code yet. Next: P0.
- P0, 2026-12-24, no .git in container (pending owner push), not run on GitHub Actions — updated `.github/workflows/lab-check.yml` to copy `build-apk.yml` (JDK 21, Android SDK, Gradle 9.3.1, MainActivity restore, google-services, signing secrets, icons), run `testDebugUnitTest assembleRelease -PpaidUi=true`, and upload signed APK + log with no GitHub Release step. Next: P1-P12 below.
- P1-P2, 2026-12-24, no .git, not compiled (no JDK/Gradle in container) — added pure-Kotlin `data/lab/model/LabModels.kt`, `NodeBuilder.kt`, `sim/Matrix.kt`, `sim/Device.kt`, `sim/Simulator.kt`, `PassiveDevices.kt`, `SourceDevices.kt`, and unit tests `LabDcTests.kt`, `LabAcTests.kt`. Verified Equations via Python MNA twin (Exp 1: 30.0 mA, Exp 2: 5.0 V, Exp 3: 18.0 mA, Exp 4: 3.160 V at 0.1 s, Exp 5: gain 0.7071 at 3978.9 Hz, Exp 6: resonance peak at 1591.5 Hz).
- P3-P6, 2026-12-24, no .git, not compiled — added `PartCatalog.kt` (137 parts matching simulator 1:1), `LabEditorOps.kt`, `LabJsonCodec.kt` (`version: 1`), `ui/lab/` (`LabBoard`, `LabSymbols`, `LabCanvas`, `LabViewModel`, `LabPalette`, `LabInspector`, `LabScope`, `LabSettingsSheet`, `LabStore`, `LabExperiments`, `LabScreen`, `LabActivity`), `LabEditorOpsTests.kt`, manifest entry for `LabActivity`, `ownsAnyEce` in `ContentAccess.kt`, and `"Virtual Lab"` card + `PaidPurchaseScreen` lock wiring in `GameHubScreen.kt` / `GameTabScreen.kt`.
- P7-P12, 2026-12-24, no .git, not compiled — implemented & cataloged switches, diodes/LED/Zener/Schottky/bridge/thyristors, bulb/fuse/pot, BJT/Darlington/MOSFET/op-amp/555/optocoupler/triode, digital gates/FFs/latch/counter/SIPO/PISO/mux/demux/full adder/7-seg/LED bar, controlled sources/transformers/relay/DC motor, ADC/DAC/regulators/TL431/AD633/monostable/4017/7485/4016/7493/4511 & core 7400/4000 ICs, AM/FM/noise/sweep/solar/sensors/antenna/crystal/spark gap, plus unit tests `LabNonlinearTests.kt`, `LabActiveTests.kt`, `LabDigitalAndIcTests.kt`. Fixed missing `buildSemiconductorDevice` import, `LinearRegulatorDevice.isNonlinear`, and `BjtDevice` reverse-transport Jacobian. Static checks passed (37 files, 0 errors, 137/137 catalog parity, XML valid, `.env.example` untouched). Python MNA twin verified Exp 7 (4.31 V peak), Exp 8 (-5.00 V), Exp 9 (+5.50 V), Exp 10 (6.78 Hz), Exp 11 (8/8 truth table). Stopped before P13 per plan (awaiting owner approval). Next: owner pushes workspace to GitHub, runs **Lab check** workflow, downloads signed APK, and tests on phone.
- MASTER + NEXT (§A–C) + UI, 2026-12-24, no .git in container (not committed/pushed), not compiled (no JDK/kotlinc/Gradle in container) — implemented: (1) `Device.kt`/`PassiveDevices.kt`/`SemiconductorDevices.kt`/`Simulator.kt`: mutable dynamic `dt`, `shortestSourcePeriodSec()`, state carry-over across edits (`exportState`/`importState`), `stepWithCallback`/`stepSingle`, power & overload warnings; (2) `data/lab/scope/LabScopeEngine.kt`: 4-ch preallocated ring buffers, peak-detect min/max, linear-interpolated trigger (Auto/Normal/Single), cursors, RMS/P-P/Min/Max/Avg/Freq; (3) `data/lab/view/LabTiltMath.kt`: 2.5D tilt/spin camera with 15% deadzone, ±30°/±45° limits, <4° snap flat, exact inverse ray-plane projection; (4) `data/lab/route/WireRouter.kt` + `LabEditorOps.kt`: orthogonal router, hop-arc crossings, dot-wiring junctions (solid dot ONLY when >=3 wires meet), unconnected-pin detection; (5) `data/lab/manual/*.kt`: offline family manuals covering all 154 `PartCatalog` parts + instrument guides including "Reading a Sine Wave"; (6) `ui/lab/LabBoardInstruments.kt`: Oscilloscope, Function Generator, and Multimeter LIVE ON the workspace board above the circuit with probe leads; (7) `ui/lab/LabCanvas.kt`/`LabViewModel.kt`/`LabCockpit.kt`/`LabPalette.kt`/`LabSettingsSheet.kt`/`LabManualScreen.kt`/`LabHome.kt`/`LabActivity.kt`: Proto-style layout, left/right drawers, 18 worked examples with Q&A & probe presets, `LabMasterTests.kt`, and `docs/VIRTUAL_LAB_PART_STATUS.md`. **Not done / not tested on JVM**: GitHub push, Gradle compile, JUnit execution, and real 2 GB phone FPS profiling. Next: owner pushes changes to GitHub and runs **Actions → Lab check**.

