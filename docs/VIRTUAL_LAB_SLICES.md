# Virtual Lab: slice by slice (live plan)

## Owner rejected V2 (2026-12-25)
The 3D breadboard was useless (could not be understood, moved the opposite way), awkward, and the new icons were
awkward. The previous lab was better and is being restored. Do NOT bring back: 3D or orbit camera, the V2 icon set,
the V2 screen layout. Do not copy V2 code wholesale.

## Rules for every agent (free tier)
- Do ONE slice, commit, push, add a log line, stop. Take the first slice without a DONE line.
- Keep the current flat board, icons, layout and app themes (Day, Night, Transparent).
- Read only the files the slice names (under `app/src/main/java/com/wisdomtower/academy/`). No new dependencies.
- The owner tests each slice (Actions > Lab check) before the next one. If he rejects it, revert that commit only.

## Slices
- S1 `ui/lab/LabCanvas.kt`: dragging a part follows the finger (gesture handlers were restarting).
- S2 `ui/lab/LabViewModel.kt`, `LabScope.kt`: smooth, still waves; time/div really works.
- S3 `LabCanvas.kt`: two-finger pinch zoom always works, also when starting on a part; add a "fit to screen" button.
- S4 wires: right-angle routes around parts, no needless crossings. New pure file in `data/lab/route/`, used by `LabCanvas.kt`.
- S5 `LabInspector.kt`: rename and change value easily (number + p n u m k M chips).
- S6 `LabCanvas.kt`: tapping a part or wire highlights everything connected to it.
- S7 scope: second channel (yellow CH1, cyan CH2).
- S8 scope: full screen landscape, black screen, flat buttons laid out like a bench scope (no brand name). Every button works.
- S9 scope: trigger level and edge, AUTO, RUN/STOP, cursors.
- S10 `LabBoard.kt`: nicer breadboard-style dots and boundary only. Flat, top view.

## Log
- Restore of the old lab + S1 + S2: ready in scripts/lab_slices.py. Owner runs Apply pending patches. Do not start any slice until that is merged into main.
