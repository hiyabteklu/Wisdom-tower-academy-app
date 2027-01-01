# Which Lab Code Is Live

READ THIS BEFORE EDITING ANY LAB UI FILE.

`ui/lab3/Lab3Switch.kt` has `USE_LAB3 = true`. The workspace the user sees is **Lab3**.

## Live (edit these)

| Area | Files |
| --- | --- |
| Workspace screen | `ui/lab3/Lab3Screen.kt`, `Lab3Board.kt`, `Lab3BoardDraw.kt` |
| Taps, selection, wiring, dragging | `ui/lab3/Lab3Editor.kt` (tap logic), `Lab3Gestures.kt`, `Lab3Hit.kt` |
| Action bar, play, reset | `ui/lab3/Lab3Actions.kt` |
| Instruments | `Lab3Scope*.kt`, `Lab3Generator.kt`, `Lab3Meter.kt`, `Lab3Bench*.kt` |
| Circuit state and edits | `ui/lab/LabViewModel.kt`, `data/lab/LabEditorOps.kt` |
| Simulation | `data/lab/sim/*` and `ui/lab2/Lab2SimController.kt` (still used by Lab3) |

## Legacy (do NOT edit to fix workspace behaviour)

| File | Why it misleads |
| --- | --- |
| `ui/lab/LabCanvas.kt` | Old board gesture code. It toggles switches on tap, but Lab3 does not use it. |
| `ui/lab2/Lab2Screen.kt` | Old screen, only reached when `USE_LAB3 = false`. |
| `ui/lab2/Lab2BoardCanvas.kt`, `Lab2ScopePanel.kt`, `Lab2LibraryDrawer.kt`, `Lab2ValueKnobSheet.kt` | Old lab2 UI. |

`Lab2SimController.kt`, `Lab2Colors` and `Lab2Models.kt` are still imported by Lab3. Do not delete them.

## Rule for agents

Before changing tap, drag or selection behaviour, find the handler in `ui/lab3/`. If you are editing `LabCanvas.kt` or `Lab2*` for a workspace bug, stop: you are in the wrong file.

## Switch tap (fixed 2027-01-01)

A single tap on `spst_switch`, `push_switch`, `spdt_switch`, `dpdt_switch` or `logic_in` toggles it. The code is in `Lab3Editor.tap`. Earlier "single tap" commits edited the legacy `LabCanvas.kt`, which is why the bug stayed.

## Safe cleanup plan (not done yet, needs a build)

1. Set `USE_LAB3` code path permanent and delete `Lab2Screen.kt` and the `else` branch in `Lab3Switch.kt`.
2. Delete `ui/lab/LabCanvas.kt` and the unused `Lab2*` UI files.
3. Run the Lab check on GitHub Actions after each step and fix compile errors before the next.
