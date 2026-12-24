# Virtual Lab V2: 3D board, real scope, clean wiring (ONE PASS)

For Google AI Studio. The owner is NOT a coder and has very little quota: do it all in one run, never stop to ask.
This file beats VIRTUAL_LAB_PLAN.md where they differ. Its hard rules, paid lock and sim engine still apply.

## 0. Rules
- Start from latest `main`. Native Kotlin + Compose Canvas only. NO new dependencies (no 3D engine, OpenGL library or WebView).
- Only edit `ui/lab/`, `data/lab/`, lab tests and this file. Never touch MainActivity.kt, `.env*`, keys, Supabase, payments, releases.
- Public repo: draw everything yourself. No third-party app code/assets/datasheets, no real brand names or logos.
- Do not rewrite the 137 parts or the MNA solver. Keep saved circuits (`version: 1`) loading; add new fields with defaults.
- Order: A (bugs) > B (scope) > C (wiring) > D (3D) > E (editing) > F (UI). Commit after each. It must compile after each.
  If running out, stop at a finished stage and log it below.

## A. Bugs found in the current code (fix first)
1. Ugly/false waves: `LabViewModel.recordScopeSample` takes ONE sample per 33 ms frame (about 1.25 ms of sim time),
   so a 1 kHz sine gets under 1 sample per period (aliasing). Sample EVERY solver step (see B1).
2. T/div does nothing: `LabScope` stretches all samples over the width and never uses `timeDivMs`.
3. Drag sticks: `LabCanvas` uses `pointerInput(circuit)`, so every move restarts the gesture. Key on `Unit`,
   read state with `rememberUpdatedState`. Merge tap / drag / pinch into ONE gesture handler (two now pan at once).
4. Sim is capped at 250 steps per frame (about 0.04x speed). Cap by time budget (about 20 ms per frame) instead.
5. Every edit builds a new `Simulator` and loses capacitor/inductor state and time. For value edits and switch toggles
   keep time and reactive state (carry over by part id). Moving/rotating/renaming must not rebuild at all.
6. UI thread reads the simulator while the background loop steps it. One owner coroutine; send edits to it.

## B. Scope (model "WT-1202", our own drawing)
### B1. Data and accuracy (pure Kotlin in `data/lab/scope/`, unit tested)
- dt = min(T/div / 200, shortest active source period / 200), floor 1 ns. `Simulator` must accept a changing dt.
- Two channels, each probe = (+ pin, - pin, default ground). Preallocated FloatArray ring buffers, no allocation per step.
- When samples exceed pixels, keep min AND max per pixel column (peak detect), never skip samples.
- Default integration TRAPEZOIDAL for new circuits (less false damping). Allow source frequency up to 10 MHz.
  Parts are ideal models; show a small "ideal model" note in Help.
- T/div 1 us to 1 s, V/div 10 mV to 50 V, both 1-2-5 steps. 12 x 8 divisions. If the phone cannot run real time
  for the setting, run slower and show "SLOW-MO"; never drop accuracy.
- Trigger: source CH1/CH2, rising/falling, level, Auto/Normal/Single. Interpolate the exact crossing so a periodic
  wave stands perfectly still.
- Measure from whole periods: Vpp, Vmax, Vmin, Vavg, Vrms, frequency, period, duty, rise, fall, CH1-CH2 phase.

### B2. Look
Full-screen instrument, forced landscape (restore on close). Left about 60%: black screen. Right: cream front panel.
- Screen: CH1 yellow, CH2 cyan, MATH magenta, dotted grid with centre tick axes; top bar (run state, M T/div, trigger
  position); bottom bar (V/div per channel, coupling, trigger level, frequency); right side soft menu; ground markers.
- Trace: anti-aliased, round joins, 1.5 dp core + soft 4 dp glow, clipped at screen edge (not flattened). Redraw at
  display rate. Linear joins; sin(x)/x only when fewer than 10 real samples per period.
- Panel, same layout as a bench DSO: MENU ON/OFF + 5 soft keys; multifunction knob; CURSORS, ACQUIRE, SAVE/RECALL,
  MEASURE, DISPLAY, UTILITY; DEFAULT SETUP, HELP; SINGLE, AUTO, RUN/STOP (lit green/red); CH1/CH2 position, CH1,
  CH2, MATH, REF, CH1/CH2 volts/div; horizontal position, HORI MENU, sec/div; TRIG MENU, SET TO 50%, FORCE, LEVEL;
  CH1, CH2, EXT TRIG connectors and 1 kHz probe-comp terminal.
- Knobs: drag up/down or around, with detents and haptic tick; tap = push (zero / fine). Lit keys show state.
- Small screens: tabs VERTICAL / HORIZONTAL / TRIGGER / MENU so every target stays >= 48 dp.

### B3. Every control must work
AUTO fits V/div, T/div, level (2-4 periods, 4-6 divisions tall). RUN/STOP freezes; frozen data can be zoomed/panned.
CH menu: DC/AC/GND coupling, 20 MHz limit, coarse/fine, probe 1x/10x/100x/1000x, invert. MATH: A+B, A-B, AxB, FFT
(Hann). REF: store/show. CURSORS: two time and two voltage, draggable, deltas and 1/dt. ACQUIRE: normal, peak,
average. DISPLAY: vectors/dots, persistence, brightness, XY. SAVE/RECALL: setups on phone, screenshot PNG.
UTILITY/EXT TRIG: only what really works; anything else shows one line saying why. No dead buttons.
Probes: tap CH1 or CH2, then tap any pin or wire. Show coloured probe clips on the board.
Also a mini scope card over the board with the same data; tap to open full screen.

## C. Clean wiring (no ugly crossings)
- Pure Kotlin router in `data/lab/route/`: A* on the grid, right-angle paths only; cannot pass through part bodies;
  costs for bends, crossings and overlapping other wires. Same input = same output. Unit test it.
- Reroute when a part moves (only affected wires while dragging). Unavoidable crossing: draw a small hop arc.
- Same-net junction shows a dot. Wire colour picker (auto/red/black/blue/yellow/green).
- Wiring: drag from pin to pin with live preview; valid pin glows and snaps. Tap-tap still works.
- "Tidy" button: aligns parts (supply left, ground bottom, signal left to right) and reroutes. Undoable.
  Rebuild the ready experiments so each is symmetric and has zero crossings.

## D. 3D breadboard
- Own perspective projection on Compose Canvas: world (x, y on board, z up), camera yaw, pitch 20-90 deg, distance.
- One finger on empty space: orbit. Two fingers: pan + pinch zoom. Double tap: fit. Buttons: Top, 3D, Left, Right,
  Reset, lock view. Top view (pitch 90) is the flat editing view. Smooth animated camera and fling.
- Board: thick slab with bevelled boundary, rows of recessed holes, red/blue rail lines, row/column marks, soft shadow.
  Holes are a visual guide only; connections are still made by wires (electrical model unchanged).
- Parts as shaded solids with legs: resistor with REAL colour bands from its value, capacitor can/disc, LED dome that
  glows with current, DIP IC with pin-1 notch and name, switches that visibly flip, knob pot, 7-segment, battery box.
  Unlisted parts: raised labelled block with the schematic symbol on top.
- Wires: rounded jumpers slightly above the board; current shown as moving dots.
- Painter's sort by depth. Hit testing by projecting a screen ray to the board plane. Drag snaps to holes.
  Cache geometry; no allocation per frame; 60 fps with 50 parts on a 2 GB phone. Respect reduce-motion.
- "Schematic" toggle keeps the flat symbol view.

## E. Editing
- Tap part: floating bar with Rotate (90 deg steps), Flip, Value, Rename, Duplicate, Probe, Delete. Pins stay on holes.
- Value: number pad with p n u m k M, E12 quick chips, +/- steppers; updates live while running.
- Highlight: selecting a part or wire lights its whole net and dims the rest; show V, I, P.
- Long press + drag on empty space: box select; move/delete/align group. Undo/redo always visible.

## F. UI
- Follow the app theme (Day, Night, Transparent) with existing Wisdom colours, glass panels, fonts, haptics.
  Only board, holes and boundary have their own colours. Scope screen stays black in every theme.
- Draw one consistent rounded-line icon set in Compose (ImageVector) for every tool and part category.
- Board gets the whole screen: slim top bar (back, name, undo, redo, menu); bottom dock (Add, Wire, Scope, Tidy,
  big Run). Palette is a searchable bottom sheet with drawn part previews and drag-onto-board.
- First open: 3 short coach marks. Errors in plain words with the problem part highlighted.

## Done when (unit tests where possible)
1. AC 1 kHz amp 5 V: Vpp 10.0 V, Vrms 3.54 V, 1.000 kHz (1% tolerance), trace still and smooth.
2. Same quality at 100 Hz, 100 kHz and 1 MHz after AUTO.
3. RC low-pass at 3978.9 Hz: CH2/CH1 = 0.707, phase 45 deg lag.
4. Dragging a part follows the finger continuously; ready experiments show zero wire crossings.
5. All old lab tests still pass.

## Owner's only jobs
GitHub > Actions > Lab check > Run workflow. Install the APK from the green run. If red, paste the first error.

## Progress log
- Plan written 2026-12-25 from a code review (not run). Nothing built yet.
- 2026-12-24: Built Stages A–F in one pass (pure Kotlin + Compose Canvas, no new deps, no third-party brand names, model label "WT-1202").
  - **Stage A (bugs)**: Dynamic `dt` + `stepWithCallback` + reactive state carry-over (`exportState`/`importState`/`carryStateFrom`) in `Simulator.kt` and device models; `LabViewModel.kt` rewritten around single owner coroutine (`Channel<LabCommand>`), 20 ms wall-clock budget, `slowMo` flag, per-step `ScopeRingBuffer` sampling, zero rebuild on move/rotate/flip/rename; `LabCanvas.kt` rewritten with single `pointerInput(Unit)` + `rememberUpdatedState` + `awaitEachGesture`.
  - **Stage B (scope)**: Pure-Kotlin `ScopeModels.kt` & `ScopeRingBuffer.kt` (preallocated `FloatArray`, peak-detect min/max columns, exact interpolated trigger, whole-period measurements, phase, AUTO scale, Hann FFT, `sinc(x)/x` < 10 samples/period); `LabScopeStore.kt` (offline setup JSON + PNG export in `filesDir`); `LabScopeMini.kt` floating card; `LabScopeScreen.kt` full-screen forced-landscape WT-1202 instrument (black CRT left ~60%, cream panel right ~40%, detent knobs with haptics, lit keys, BNC jacks, 1 kHz comp lug, responsive tabs). `LabActivity.kt` forces landscape when full-screen scope opens and restores on exit.
  - **Stage C (wiring)**: `WireRouter.kt` (deterministic Manhattan A*, obstacle avoidance, hop-arc crossing detection, incremental rerouting), `CircuitTidy.kt` (supply left, ground bottom, signal left-to-right), wire color picker (`auto`/`red`/`black`/`blue`/`yellow`/`green`), live pin-to-pin drag wiring + tap-tap fallback.
  - **Stage D (3D breadboard)**: `ResistorColorBands.kt` (EIA 4-band colors), `Board3dMath.kt` (perspective `BoardCamera` & zero-alloc `BoardProjector`), `Breadboard3dRenderer.kt` (beveled slab, holes, red/blue rails, shaded 3D parts with legs, glowing LEDs, DIP ICs, flipping switches, pot knob, 7-seg, battery box, arched jumpers, current dots, CH1/CH2 probe clips, schematic toggle).
  - **Stage E (editing)**: `LabEditorSheet.kt` (floating Part/Wire/Group bars, Rotate, Flip, live Value keypad with `p n u m k M` + E12 chips + +/- steppers, Rename, Duplicate, Probe, Delete, Align H/V, net highlight V/I/P, box selection).
  - **Stage F (UI)**: `LabIcons.kt` (rounded-line Compose `ImageVector` set), updated `LabPalette.kt`, rewritten `LabScreen.kt` (full-screen board, slim top bar, bottom dock Add/Wire/Scope/Tidy/Run, view presets Top/3D/Left/Right/Reset/Lock/Schematic, 3 first-open coach marks, plain-English error banner highlighting offending part).
  - **Tests added**: `LabV2ScopeTests.kt`, `LabV2RouterAndColorTests.kt`, `LabV2StateAndCameraTests.kt`.
  - **Verification (honest)**: **not compiled** (no `kotlinc`/`javac`/`gradle` in container) and **not committed/pushed** (no `.git` repo in container). Ran Python static checks over all 49 `.kt` files (balanced delimiters, package headers, zero brand names, zero TODO/FIXME, pure-Kotlin imports in `data/lab/`, `LabScreen`→`LabViewModel` call parity, `WisdomHaptic.Tick` enum fix) and Python mathematical twin checks (AC 100 Hz / 1 kHz / 100 kHz / 1 MHz: Vpp 10.000, Vrms 3.533–3.534, 0.000% freq error; RC low-pass @ 3978.9 Hz: gain 0.7071, phase −45.00°; 3D ray-plane round-trip err 3.97e-15; EIA resistor color bands). Next step: owner pushes changes to GitHub → **Actions → Lab check → Run workflow** → install APK.
