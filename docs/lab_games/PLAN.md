# Lab Games plan (separate from the circuit lab)

A Games section inside the Lab, using 3D parts. The current simulator stays as it is.

## Paths (keep games here and nowhere else)
| What | Path |
| --- | --- |
| Code | `app/src/main/java/com/wisdomtower/academy/ui/labgames/` |
| 3D parts | `app/src/main/assets/lab_games/parts/` |
| Source model | `assets-src/lab_games/components.glb` |
| Plan and log | `docs/lab_games/PLAN.md` |

## Rules
- Do not edit `ui/lab3`, `ui/lab2` or `data/lab` for game work.
- The only change outside `ui/labgames` is one "Games" entry in the Lab.
- Keep the same access rules as the Lab. Do not change the ECE lock or payments.
- Model credit (CC Attribution, literallylara) must be visible in the Games screen.
- One slice per commit. Say "not compiled" until CI passes.

## Slices
- [ ] G0 Owner: upload the GLB, run `Apply pending patches` with `patch_lab_games_assets.py`, branch `lab-games-assets`, then merge it into main.
- [ ] G1 Owner decides the 3D viewer. AGENTS.md says no new dependencies, so either (a) approve a 3D library, or (b) show pre-rendered pictures of each part (no dependency, not rotatable).
- [ ] G2 "Games" entry in the Lab and an empty Games screen with the credit line.
- [ ] G3 Parts gallery: every part with its name.
- [ ] G4 First game, "Name that part": show a part, pick from four names, keep score.
- [ ] G5 Second game, "Build the board": place the listed parts on the breadboard.

## Log
- 2026-12-26: plan and split script added. No app code changed.
