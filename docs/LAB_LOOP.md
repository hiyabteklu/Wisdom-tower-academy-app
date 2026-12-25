# Virtual Lab loop (live, read this first)

Owner goal (2026-12-25): the lab is a native part of the app, and works as smoothly as a good mobile circuit simulator (reference: PROTO), in our brand.

## Loop (every agent)
1. Read only this file. Take the first open slice.
2. Read only the files it needs.
3. One slice, commit, push. Tick it and add one log line.
4. Before your limit: stop and write done / next / blocked in the log.
5. Owner replies in 2-3 lines. No long reports.

Rules: AGENTS.md safety rules apply. Public repo: never commit the reference APK, or any of its code or assets.

## Owner feedback (do not lose)
- Likes the oscilloscope look. Keep it.
- The WHOLE lab is ONE screen with its own navigation: buttons and drawers, styled like our app, with good simulation effects.
- Simulation must feel real: signals are plotted over time, never a static picture sliding.
- Follow the reference behaviour closely.

## Reference behaviour (in words)
- Live scope while editing; crosshair reads live values; per-trace line style and size.
- Automatic wire routing; drag handles.
- Simulation speed, time step and wire resistance settings.
- Convergence failure shows a plain message: lower the time step.
- Example circuits, import into current circuit, confirm before delete all.

## Slices
- [x] S1 Lab hosted inside the Academy activity (commit 7de3c75).
- [x] S6a Real left-to-right sweep in LabScopeEngine. Needs a phone check.
- [ ] S2 One lab screen: full-screen board, lab's own bottom bar (Parts, Scope, Generator, Meter, More) opening drawers over the board. Remove separate lab pages/tabs. App colours. Read LabHost.kt and LabCockpit.kt.
- [ ] S3 Instruments off the board into the scope drawer (LabCanvas.kt, LabBoardInstruments.kt).
- [ ] S4 Touch and wiring.
- [ ] S5 Centred, bounded board.
- [ ] S6b Beam dot and glow, crosshair, trace style; slower default draw speed.
- [ ] S8 Current-flow animation on wires.
- [ ] S7 Plain simulation errors, examples, import, delete-all confirm.

## Log
- 2026-12-25: loop created. Owner reports Actions green.
- 2026-12-25: S6a pushed (not compiled or phone-tested here). Next: check Actions, then S2. SweepRecorder.kt is unused.
