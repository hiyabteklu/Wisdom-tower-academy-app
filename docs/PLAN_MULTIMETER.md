# Multimeter: remaining work

Nothing below is done. The existing multimeter commits have not been compiled.

## Done
- `app/src/main/assets/multimeter.html`: the meter drawing
- `ui/bread3d/MultimeterFace.kt`: WebView, dial (16 positions), HOLD, SELECT, MAX/MIN
- `ui/bread3d/BenchInstruments.kt`: meter shown under the generator, reading fixed at 0.000

## First
Run Actions > Lab check. Fix build errors. On a phone, check dial drag, buttons, and whether the meter covers the board.

## Probes and readings (`ui/labgames/LabGamesScreen.kt`, `Stage`)
- Add red and black meter probes, like `tips` and `clips`; drop them with `view.holeAt`.
- Draw their cables in the cable `Canvas`, from the VΩ/mA/20A and COM jacks in the drawing.
- Compute the value in the simulation loop with `pinAt` and `sim.pinVoltage` / `sim.partCurrent`.
- Pass `reading` and `onMode` through `InstrumentPanel` to `MultimeterFace`.
- AC ranges need RMS over a full period. Resistance, diode and continuity need their own test, not the live voltage.
- Check the angle-to-mode lists in `MultimeterFace.kt` against the printed face.

## Simulation lab
- Find where the lab draws its old DMM (`drawBoardInstruments`, `DmmMode`) and replace it with `MultimeterFace`.

## Zoom on open (both workspaces)
- Start zoomed out, animate to the normal view on every open (`BenchView.reset` for the game).
- All three instruments visible at the start.

## Done when
- Red and black probes on a 9 V supply read about 9.00 on DC volts, negative when swapped.
- The same meter behaves the same in the lab and the game.
