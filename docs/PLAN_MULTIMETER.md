# Multimeter and game workspace: remaining work

Lab check passed before the meter size fix. The fix has not been built or seen on a phone.

## Game workspace redesign (`ui/labgames/LabGamesScreen.kt`)
Asked for by Hiyab, not done:
- Small component icons pass slowly right to left along the top. Tap one to put it in the workspace, then drag it onto the breadboard.
- Dragged parts snap magnetically to the nearest breadboard holes. Picking up and moving must be easy.
- Tapping an icon can also open the part fullscreen in 3D.
- Remove the bulb from the icon list (not true 3D). Keep it only on breadboard circuits.
- Board, scope, generator and meter zoom and pan together as one wide workspace.
- Each instrument has a visible handle and can be moved off screen in any direction. Scroll left and right.
- Workspace opens small and zooms in on every open.
- Scope and function generator must look exactly like the ones in the simulation lab (the game shows cropped parts of them).

## Meter
- Probes, with cables to the meter jacks.
- Real readings from `sim.pinVoltage` / `sim.partCurrent`. AC needs RMS. Resistance and continuity need their own test.
- Use the same meter in the simulation lab, replacing the old DMM.
- Check the angle-to-mode lists in `ui/bread3d/MultimeterFace.kt`.
