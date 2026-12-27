# Lab game and multimeter: remaining work

## Lab game
No instruments or probes (scope, function generator, multimeter). Removed from `LabGamesScreen.kt`; do not add them back.

Asked for, not done:
- Small component icons pass slowly right to left along the top. Tap one to put it in the workspace, then drag it onto the breadboard.
- Dragged parts snap to the nearest breadboard holes.
- Tapping an icon can also open the part fullscreen in 3D.
- Bulb only on breadboard circuits, not in the icon list.
- Board zooms and pans in a wide workspace. Opens small and zooms in on every open.

## Multimeter (simulation lab only)
- `assets/multimeter.html` and `ui/bread3d/MultimeterFace.kt` exist but are not used on any screen.
- Needs probes, real readings, and to replace the old DMM in the simulation lab.
