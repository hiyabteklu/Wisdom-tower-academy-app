# Lab3 rules (read once, about 3 KB)

## Why lab2 failed (do not repeat)
1. The scope was painted on the board canvas at a GUESSED position (`safeBottomPx` = 86 dp). The Compose button stack on top is taller, so it covered the graph. Seen in the owner's recording.
2. Sticky wire mode: stray taps left dangling wire stubs on the board.
3. Too many buttons at once: top bar, pill row, blue banner, action bar, two chip rows.
4. Files of 28-44 KB, too big for a free agent to read and edit safely.

## Keep (do not edit, do not rewrite)
- `data/lab/**`: circuit model, Simulator (MNA with Newton loop), PartCatalog, router, scope engine, editor ops.
- `ui/lab/LabViewModel`, `LabStore`, `drawPartSymbol`.
- `ui/lab2/Lab2SimController.kt` (clock and probes), `Lab2Models.kt`, `Lab2ValueKnobSheet.kt`, `Lab2LibraryDrawer.kt`.

## Build new, in `app/src/main/java/com/wisdomtower/academy/ui/lab3/`
Max 250 lines per file. One job per file.

## Controller API (so you need not open the 33 KB file)
- `Lab2SimController(circuit)`; `.state: StateFlow<Lab2SimUiState>`
- state: `snapshot, wireCurrents, scopeState, simTimePerRealSec, running, simTimeSec, renderTick`
- `onFrameNanos(ns)`, `loadCircuit(c, timeDivSec, presets)`, `syncCircuit(c, carryState, resetScope)`, `toggleRun()`, `pause()`, `reset()`, `stepSimSpeed(+1/-1)`, `dispose()`
- `mutateScope { ... }`: `probeTargetWithSmartChannel(PinRef)`, `attachProbeTip(ch, PinRef)`, `disconnectProbeTip(ch)`, `selectChannel(ch)`, `stepVoltDiv(ch,d)`, `stepTimeDiv(d)`, `autoScale()`, `setScopeVisible(b)`
- `core.scopeEngine`, `core.toEngineConfig()`, `scopeState.channels[0..3]` (`enabled, partId, pin, voltDiv`)

## ViewModel calls used by lab2
`circuit, selectedPartId, selectedWireId, selectedPin, canUndo` (flows); `selectPart, tapPin, tapWire, tapEmptyDot, startWiringFromPin, finishWiring, movePart, beginDragSnapshot, endDrag, deleteSelected, rotateSelected, undo, addPart, updateParam, loadCircuit, pause`.
Working example of every call: `ui/lab2/Lab2Screen.kt`.

## Screen contract (never change)
```
+--------------------------+
| bar 48dp: back name undo |
+--------------------------+
| SCOPE 38% (when open)    |  nothing may cover this
+--------------------------+
| BOARD weight 1           |
|  round buttons on corners|
+--------------------------+
```
- Scope and board are SIBLINGS in a Column. Never compute one's position from a guessed height of the other.
- Idle board shows 4 buttons only: Play/Pause and Reset (bottom left), Add and Fit (bottom right).
- No pill rows, no banners, no horizontal button scrolling, no wire mode button.
- Academy theme colours and fonts only (same tokens lab2 imports). Touch targets 48 dp or more.
- The reference simulator guides BEHAVIOUR only. Never commit it, its code, assets or screenshots (public repo).

## Working rules
- Follow AGENTS.md (never touch .env*, payments, Year 3, ECE lock; no new dependencies).
- Three slices per session. Push after EACH slice.
- The owner does not test between slices. The "Owner gate" lists in slice files are your self-check now (read your code against them) and the owner's checklist at the end.
- Nothing compiles until the end, so before each push re-read your new code and check every import, name and signature against the source file that defines it. Never guess an API.
- Say "not compiled" in the log. Do not add workflow triggers.
- Running low: push only files that are complete, write done / next / blocked in HANDOFF.md, leave that slice unticked, stop.
