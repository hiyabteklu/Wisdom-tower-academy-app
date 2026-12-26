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
- [ ] G0 Owner: run `Apply pending patches` with `patch_lab_games_rename_split.py`, branch `lab-games-assets`, merge into main. Check whether this is done first.
- [ ] G1 Games entry and empty screen with credit.
- [ ] G2 GLB reader and 3D view of one part (rotate by drag).
- [ ] G3 Parts gallery with names.
- [ ] G4 Game "Name that part": four choices and a score.
- [ ] G5 Game "Build the board": place parts on a small board (simplify breadboard.glb, about 636 KB).

## Also waiting
Lab3 instruments (docs/LAB_LOOP.md) are not compiled: run `patch_lab3_switch.py` on branch `lab3-final`, then `Lab check`.
