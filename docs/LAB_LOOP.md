# Virtual Lab loop (live, read this first)

Owner goal (2026-12-25): the lab is a native part of the app, and works as smoothly as a good mobile circuit simulator (reference: PROTO), in our brand.

## Loop (every agent)
1. Read only this file. Take the first open slice.
2. Read only the files it needs. For detail, read one section of VIRTUAL_LAB_V3_PLAN.md, not the whole file.
3. One slice, commit, push. Tick it and add one log line.
4. Before your limit: stop and write done / next / blocked in the log.
5. Owner replies in 2-3 lines. No long reports or repo tours.

Rules: AGENTS.md safety rules apply. Public repo: never commit the reference APK, or any of its code or assets. Build behaviour from the notes below, with our own design.

## Reference behaviour (in words)
- Live scope while editing; crosshair reads live values; per-trace line style and size.
- Automatic wire routing; drag handles.
- Simulation speed, time step and wire resistance settings.
- Convergence failure shows a plain message: lower the time step.
- Example circuits, import a circuit into the current one, confirm before delete all.

## Slices
- [ ] S0 Check GitHub Actions is green (owner or agent). Fix compile errors before anything else. Lab V3 code has not been verified to compile.
- [x] S1 Lab hosted inside the Academy activity (LabHost.kt, commit 7de3c75). Needs a phone check.
- [ ] S2 Lab tab looks and moves like the other tabs: colours, background, main bottom bar. Check how MainActivity calls LabHost (targeted read only). Remove LabActivity if unused.
- [ ] S3 Instruments off the board into the scope sheet (V3 section 2; LabCanvas.kt, LabBoardInstruments.kt).
- [ ] S4 Touch and wiring (V3 section 4).
- [ ] S5 Centred, bounded board (V3 section 3).
- [ ] S6 Scope sweep, crosshair, trace style (V3 section 6).
- [ ] S7 Plain simulation errors, examples, import, delete-all confirm.

## Log
- 2026-12-25: loop created. Next: S0. Not verified: build, on-device behaviour.
