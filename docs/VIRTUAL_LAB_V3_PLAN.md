# Virtual Lab V3: make it feel like Wisdom Tower Academy

Written 2026-12-25 from the owner's review and a read of the current code. For Google AI Studio (Pro).

**This is the live lab plan.** For lab work it replaces VIRTUAL_LAB_SLICES.md, VIRTUAL_LAB_V2_PLAN.md and VIRTUAL_LAB_UI.md, and the "one small slice" and "never open MainActivity" rules in AGENTS.md. Do run A below completely. Do not stop to ask questions.

## 0. Rules

- Native Kotlin and Compose. The only WebView allowed is the existing notes page (section 7). No new dependencies.
- Edit: `ui/lab/`, `data/lab/`, lab tests, `assets/lab_manual/`, `assets/notes/index.html` (additions only), a new `ui/theme/WisdomPillBar.kt`, and two small spots in `MainActivity.kt` (section 1). MainActivity is about 280 KB: make targeted edits, never rewrite or reprint it.
- Never touch `.env*`, keys, Supabase, payments, access rules or releases. Keep the rule: viewing is free, editing needs any ECE package.
- Keep every existing feature, all parts, the solver, and loading of saved circuits.
- **No 3D, no orbit camera, no custom V2 icon set.** The owner already rejected them.
- Keep Day, Night and Transparent themes.
- The repo must compile. Unit tests for every new pure-Kotlin class. Do not claim anything was run if it was not.

## 1. Same app, not a second app

What breaks it today: system bars are hidden, buttons are text characters in cyan circles, tabs are a flat strip on the bottom edge, cyan titles on near-black.

- **Lab tab icon** (`MainActivity.kt`, `BottomNavItem.Packages`, title "Lab"): `Icons.Filled.Science` becomes `Icons.Filled.Lightbulb`. Also replace any other flask icon used for the lab.
- **System bars:** remove `hideSystemBars()` and `onWindowFocusChanged` from `LabActivity`. Use normal insets. Only the full-screen scope may go immersive.
- **Background:** `AtmosphereBackground` behind every lab screen, `WisdomGlassCard` for surfaces, app fonts from `Type.kt`, app haptics and `WisdomMotion` springs.
- **Top bar:** same height, type and back arrow as other Academy screens.
- **Bottom bar:** create `ui/theme/WisdomPillBar.kt` that looks and moves like `AliveBottomNav` in MainActivity (read that function only): floating capsule, no band behind it, sliding selection pill, active label opens beside its icon, clear of the navigation bar with a margin. Do not move or change `AliveBottomNav` itself.
- **Icons:** Material icons, one style. No `\u2630`, `\u2699`, `+`, `\u25B6` text buttons.

### Colour (new file `ui/lab/LabColors.kt`)

No `WisdomCyan` anywhere in `ui/lab/`. No cyan text, borders, glows or traces.

| Role | Night | Day |
|---|---|---|
| Screen and card titles | #F4F7FB | #0B1B33 |
| Section headings, primary action (Run) | gold #FCD34D, dark text on gold fills | #92400E, white text on fills |
| Highlight, selection, links, focus | blue #38BDF8 | #0369A1 |
| Body / secondary | WisdomInk / WisdomMuted | same |
| Error, overload | WisdomAccentRose | same |

Gold marks titles and the one main action. Blue means "this is selected or connected". Nothing else gets colour.

Scope traces: CH1 gold, CH2 blue, CH3 white, CH4 rose. The scope screen stays black in all themes (use the night values on it).

## 2. Layout (ours, not a simulator clone)

Drop the Proto layout: left 2-column parts drawer, right settings drawer, round corner buttons, export hidden behind "Actions".

```
[back]  RC Low-Pass          [undo] [redo] [more]

               board (the whole area)

          [ 1k  | rotate | copy | delete ]     only when selected
     ( Parts    Wire    RUN    Scope    Fit )   WisdomPillBar
```

- **Parts:** bottom sheet, about 70% height. Search on top, then a row of category chips, then a "Recently used" row, then a list: drawn symbol, name, one line saying what it does, and a book button that opens its chapter. Tap adds the part to the nearest free spot in the middle of the view and selects it.
- **More:** one bottom sheet for everything that was in the right drawer and the files page: Rename, Save, Open, Share circuit file, Export picture (PNG), Manuals, Display switches, then "Simulation" (integration, time step, speeds) collapsed. No control lives in two places.
- **Scope:** bottom sheet at about 45% so the probe and the wave are seen together. Tabs inside: Scope, Generator, Meter. A full-screen button opens the landscape bench scope.
- **Instruments leave the board.** They are now drawn in world coordinates above the circuit, which is why the circuit never sits in the middle. Remove them from `LabCanvas`. Probes stay on the board as small tags in the channel colour.
- **Lab library** (`LabHome`): same pill bar with Instruments, Parts, My circuits, Examples. Back returns to the board.

## 3. Workspace: centred and bounded

New pure class `data/lab/view/BoardViewport.kt` owns all camera math. `LabCanvas` asks it, never computes its own.

- Board = bounding box of the circuit plus 8 cells margin, at least 28 x 40 cells. Draw its rounded edge. Recompute only after a drag ends, never under the finger.
- On open, load, rotate of the phone, and Fit: the circuit is centred in the free area between the top bar and the pill bar, cell size 22 to 44 dp.
- Zoom: minimum = whole board visible, maximum = 2x the default. Pinch keeps the point between the fingers fixed.
- Pan: clamped to the board. If the board is smaller than the view on an axis, it is centred on that axis.
- **No fling and no glide.** The board stops when the finger stops. Delete the velocity loop.
- **Delete the decorative copper traces and vias in `LabBoard.kt`.** They look like wires. Plain board, quiet dot grid.

## 4. Touch and wiring

One gesture handler. What the first finger lands on decides, in this order:

| Lands on | Tap | Drag |
|---|---|---|
| Pin (22 dp) | start wire | draw wire, release to connect |
| End handle of selected wire | | move that end to another pin |
| Part body | select | move |
| Wire (14 dp) | select wire | pan |
| Empty | clear selection | pan |

Two fingers always pan and zoom.

Faults to fix: a drag that starts on a pin moves the part today; part hit boxes are at least 2.6 cells wide and swallow nearby wires; tapping a switch toggles it, so it cannot be selected.

- While drawing, the preview uses the same `WireRouter` as the finished wire, so nothing jumps on release. The wire starts at the pin, the target pin grows a ring within 24 dp and the wire snaps to it with a haptic tick.
- Release on a pin: connect, done. On a wire: join with a junction, done. On empty board: leave a corner and keep wiring; a small bar shows "Back one point" and "Cancel". Tap, tap wiring still works.
- **Disconnect:** tapping a wire selects it and shows a handle at each end and a delete button. Drag a handle to another pin to move the connection. Drag it onto empty board to remove the wire. Long-press on a wire cuts it at once, with an Undo snackbar.
- Deleting a wire also removes junctions left with one or no connections. One gesture = one undo step.
- Parts snap to the grid, cannot overlap (show the outline in rose and return), and wires reroute while dragging.
- Switches and logic inputs: tap selects, double tap flips, and the selection pill has Open/Close as its first button.
- Draw wires as flat 2.5 dp lines with round corners. Remove the rubber rim, shine stripe and metal ferrules. Auto colour is a soft white (day: navy). Voltage colouring is off by default. Junction dot where 3 or more meet; hop arc where wires only cross.

## 5. Highlighting

Pure function `data/lab/LabNets.kt`: all pins, wires and junctions on the same electrical net as a given pin or wire. Unit test it.

- Select a wire or pin: the whole net turns blue with a soft halo; everything else drops to 35% opacity. A chip shows the node voltage and how many pins are on it.
- Select a part: part and its pins blue, wires attached to it tinted blue, the rest at 55%. Chip: voltage across, current, power.
- Unconnected pins: hollow ring. Amber only after Run is pressed with that pin still open, with a plain message naming the part.
- No highlight state may stay after deselect, delete, undo or loading another circuit.

## 6. Oscilloscope: the beam paints in time

Why it looks premade today (`LabScopeEngine.computeWindowStart`): the screen is a window cut from a history buffer. It takes the newest trigger, and when that trigger is less than half a window old it falls back to `latest - window`. So the picture jumps between locked and sliding, and a finished wave travels right to left. The 8192-sample buffer can also be too short to fill the window.

Replace the history window with a sweep. New pure class `data/lab/scope/SweepRecorder.kt`.

- The screen is 600 columns, 10 divisions. Each column keeps min and max. `screenSec = 10 * timeDiv`.
- `dt = min(screenSec / 2000, shortestSourcePeriod / 100)`.
- Beam position is simulated time since sweep start divided by screenSec. **Columns right of the beam are never drawn from the new sweep.**
- Pace by the wall clock: each frame (16 ms) advance simulation by `screenSec * frameSeconds / max(screenSec, 1.5)`. Slow settings run in real time. Fast settings take 1.5 s per sweep and show "slowed 300x" (the real factor).
- Trigger: at the end of a sweep, step without painting until CH-source crosses the level on the chosen edge (interpolate). Start painting at the left edge there. Auto: if no crossing within one screenSec, start anyway. Normal: keep the last trace and wait. Single: one sweep, then stop.
- After Reset then Run, the first sweep starts at t = 0 without waiting, so RC and RL step responses are seen from the start.
- The previous sweep stays at 25% opacity ahead of the beam. A small dot marks the beam head.
- Pause or Stop freezes the beam where it is. Changing time/div clears and restarts. Changing volts/div only redraws.
- Measurements come from the last complete sweep; show dashes until one exists.
- Horizontal position = delay after trigger, 0 to 10 divisions.
- If the phone cannot keep up, the sweep gets slower. Never skip samples.

Tests: 1 kHz 5 V peak sine reads 10.0 Vpp and 1.000 kHz within 1%; two successive triggered sweeps match column for column; halfway through a sweep, columns past 300 are empty; in the RC low-pass example CH1/CH2 = 0.707 within 2%.

## 7. Real maths: use the notes renderer

Rule: **no formula is ever drawn with a Compose `Text` in the lab.** No monospace formula boxes, no `V_rms = V_pk / \u221A2` strings.

- Add `window.setLabDoc(markdown)` to `assets/notes/index.html`: renders with `WTRich.render`, adds class `wt-lab` to `<html>`, **no tutor panel**, no saved scroll, calls `WTBridge.onReady`. `setNote` stays exactly as it is.
- Under `.wt-lab`, `.study-h2` and `.study-h3` are gold (day #92400E), highlight and callout bars blue. No cyan. Notes elsewhere do not change.
- New `ui/lab/LabDocScreen.kt`: the same WebView setup and transparency handling as `NotesReaderScreen` (`AppBackdrop`), network blocked. Top bar with title, the part symbol, and "Try it on the board". The existing characteristic curve is a second tab, "Graph".
- Component chapters, instrument manuals and examples all open `LabDocScreen`. Example cards show only title, goal and "Read" / "Open circuit"; theory and Q&A live in the document.
- The inspector shows values with units only. Any equation is a link to the chapter.
- Convert the formula strings in `ManualInstruments.kt` and `LabExperiments.kt` to LaTeX. Delete the old Compose manual screens once nothing uses them.
- Dialect: `#`, `##`, `###`, `>`, lists, `**bold**`, `[[key term]]`, `==highlight==`, `---`, `$...$`, `$$...$$`. No HTML, no pipe tables (use a LaTeX `array`).

## 8. Content: chapters, not captions

One file per chapter: `assets/lab_manual/examples/<experiment id>.md`, `instruments/<manual id>.md`, `parts/<family>.md`. A map from part type to family file, so 74xx gates share one deep chapter with a pin section each.

**The bar is `assets/lab_manual/examples/rc_lowpass.md`. Match its depth.**

Every chapter has, in order:
1. What it is and how it is physically built.
2. The physics, from charge, field and energy, not from the formula.
3. The governing equation, derived line by line, every symbol with its unit.
4. Behaviour: DC, switch-on transient, AC and frequency. Say which do not apply.
5. Real component against our ideal model (tolerance, parasitics, ratings, what the simulator ignores).
6. Measuring it here: exact probe points, volts/div, time/div, expected readings.
7. Three worked examples with numbers: basic, exam style, design.
8. Mistakes, each with what you would see on the screen.
9. Five questions with worked answers.

Part and example chapters: 1,200 to 2,000 words. Instrument manuals: every control, what it changes inside the instrument, how to read the screen, and two full measurement walk-throughs. Write original text. Check every number against the simulator model; write UNSURE: in the log where you cannot.

A part without a chapter shows its current definition and prose plus "Full chapter not written yet", and hides the old formula strings.

## 9. Runs

One answer cannot hold the code and every chapter at full depth. Do them as separate runs.

| Run | Scope |
|---|---|
| A | Sections 1 to 7, tests, renderer wired, RC low-pass chapter showing |
| B | 5 instrument manuals and the other 17 example chapters |
| C | Parts: resistor, capacitor, inductor, DC and AC sources, ground, switches, diode, LED, zener, BJT, MOSFET, op-amp, 555, logic gates, flip-flops |
| D | All remaining part families |

Owner's words for each run: `Read docs/VIRTUAL_LAB_V3_PLAN.md and do run A completely. Commit to main.` (then B, C, D).

## 10. Done when

- [ ] Lightbulb on the Lab tab; system bars visible; pill bar floats like the main app.
- [ ] No cyan and no text-character buttons in `ui/lab/`.
- [ ] Every example opens centred; the board cannot be lost by swiping or zooming.
- [ ] Drag from pin to pin connects; a wire end can be moved and removed.
- [ ] Selecting a wire lights exactly its net.
- [ ] The scope beam visibly paints left to right and a triggered sine stays still.
- [ ] Manuals and examples show typeset maths.
- [ ] Parts and settings no longer use side drawers.
- [ ] Old tests and new tests pass in GitHub Actions > Lab check.

End each run with three lines here: done, not done, not verified.

## Log

- 2026-12-25: plan written and RC low-pass reference chapter added. No code changed.
- 2026-12-25 (Run A):
  - done: Sections 1–7 implemented — Lab tab icon changed to `Icons.Filled.Lightbulb` in `MainActivity.kt`; `WisdomPillBar.kt` and `LabColors.kt` added (Night/Day/Transparent, zero cyan/gradients/glows); `LabActivity.kt` restored normal system bars/insets except landscape bench scope and wrapped in `AtmosphereBackground`; `BoardViewport.kt`, `LabNets.kt`, and `SweepRecorder.kt` added with unit tests (`BoardViewportTest.kt`, `LabNetsTest.kt`, `SweepRecorderTest.kt`); `LabBoard.kt`, `LabCanvas.kt`, `LabViewModel.kt`, `LabPalette.kt`, `LabInspector.kt`, `LabSettingsSheet.kt`, `LabScope.kt`, `LabCockpit.kt`, and `LabHome.kt` rebuilt to match the V3 layout, gesture rules, net highlighting, and bottom-sheet UX; `window.setLabDoc(markdown)` + `.wt-lab` CSS added to `assets/notes/index.html` (`setNote` untouched); `LabDocScreen.kt` added with `rc_lowpass.md` loading and missing-chapter fallback hiding old formulas; `ManualInstruments.kt` and `LabExperiments.kt` converted to LaTeX (Kotlin `$` escaped); obsolete `LabManualScreen.kt`, `LabBoardInstruments.kt`, and `LabScreen.kt` deleted; unused imports cleaned.
  - not done: Runs B, C, and D chapter prose (the 5 instrument manuals, the other 17 example chapters, and the part family chapters — only `rc_lowpass.md` exists so far).
  - not verified: Kotlin/Android compilation, JUnit execution, on-device visual/gesture/scope checks, and `git commit`/push to `main` (this environment has no `.git` repository and no JDK/Gradle toolchain; only Python static checks for delimiter balance, imports, forbidden tokens, and references were run — 25 files, 0 errors).
