# Handoff: Lab game and multimeter (2026-12-27)

Read this first. It replaces `PLAN_MULTIMETER.md`.

## Rules
- Work on `main`, small commits. No branches.
- **No instruments or probes in the lab game** (scope, function generator, multimeter).
- Don't call anything done until it builds and has been seen on a phone.
- Build: GitHub > Actions > Lab check (tests circuits, builds the APK).

## State
- Lab check passed earlier on 2026-12-27. Later commits (WebView size fix, instrument removal) are **not built**.
- Game code: `app/src/main/java/com/wisdomtower/academy/ui/labgames/LabGamesScreen.kt`
- 3D board: `.../ui/bread3d/` (`BenchView.kt`, `BreadCircuits.kt`). Check `BreadGame.kt` and `BreadGameView.kt` for drag code to reuse.

## Tasks, in order
- [ ] 0. Build `main`, fix errors, open the parts shelf and several circuits. Check the camera framing and that signal-driven circuits still make sense with no visible source.
- [ ] 1. Parts tray: small icons drifting slowly right to left along the top. No bulb. Touching pauses the drift. Tap adds the part to the workspace; also offer the fullscreen 3D view.
- [ ] 2. Drag and drop: move placed parts; on release snap to the nearest valid holes (`BenchView.holeAt`, `onGrab`, `onHold`, `onRelease`). Reject occupied holes. Allow removing a part.
- [ ] 3. Simulation follows the board. `Stage` now does `remember { circuit.board() }` and restarts only on power/switch changes: make the board state and add it to the `LaunchedEffect` keys.
- [ ] 4. Camera: wide workspace, pinch zoom, pan left and right. Open zoomed out, then animate in on every open. `onFlick` (page change) and double-tap reset must not fire while dragging or panning.
- [ ] 5. Simulation lab only: replace the old DMM with `ui/bread3d/MultimeterFace.kt` (`assets/multimeter.html`). Add probes and real readings (AC as RMS; resistance and continuity need their own test). Check the dial angle-to-mode lists. `BenchInstruments.kt` is now unused.

## Tests
- A part dropped near holes lands in them and the circuit responds.
- Dragging never changes page.
- Meter on a 9 V supply reads about 9.00 DC, negative with probes swapped.

## Ask Hiyab
Does tapping a part build on an empty board (its own page) or add to the ready-made circuits? Assumed: an empty board page.
