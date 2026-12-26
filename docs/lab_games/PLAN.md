# Lab Games plan (handoff, 2026-12-26)

A Games section inside the Lab, separate from the circuit simulator.

## Owner decisions
- Real 3D, using small boards.
- The WHOLE app must stay at or under 18 MB. Check the APK size after each slice.
- So: no 3D library. Draw with Android's built-in OpenGL ES (GLSurfaceView) and a small GLB reader in Kotlin.

## Paths
- Code: `app/src/main/java/com/wisdomtower/academy/ui/labgames/`
- Parts: `app/src/main/assets/lab_games/parts/`
- Source model: `assets-src/lab_games/`

## Rules
- Follow AGENTS.md. Do not edit `ui/lab3`, `ui/lab2` or `data/lab`.
- Outside `ui/labgames`, add only one "Games" entry in the Lab.
- Show the credit from `parts/CREDITS.txt` in the Games screen.
- One slice per commit. Read only the files you need.

## Slices
- [x] G0 Assets are in `parts/` on main.
- [ ] G1 Games screen pushed (UNTESTED). Owner: run `Apply pending patches` with `patch_lab_games_entry.py`, branch `lab-games-g1`, check build and APK size, merge. The button is in `LabHost.kt` because `LabHome` is not reachable from the Lab3 board.
- [ ] G2 GLB reader and 3D view of one part (rotate by drag).
- [ ] G3 Parts gallery with names.
- [ ] G4 Game "Name that part": four choices and a score.
- [ ] G5 Game "Build the board": place parts on a small board (simplify breadboard.glb, about 715 KB).

## Also waiting
Lab3 instruments (docs/LAB_LOOP.md): `LabHost.kt` on main already calls `LabScreenSwitch`, so `patch_lab3_switch.py` looks applied. Run `Lab check` to confirm it compiles.
