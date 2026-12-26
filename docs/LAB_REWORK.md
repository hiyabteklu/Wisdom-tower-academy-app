# Virtual Lab rework (replaces all earlier lab plans)

Owner verdict (2026-12-26): the whole simulation is wrong. Do not patch the old lab. Build new UI in ui/lab2. Keep the circuit model, Simulator, part catalog and save/load.

## Owner requirements (a stage is done only when its items work on the phone)

### A. Looks like our app
1. Same colours, theme, fonts and transitions as the rest of the Academy app. Entering the lab must not feel like another app.
2. The board is FULL SCREEN, never a square box. All buttons and navigation float over it.
3. No duplicate bottom navigation. Only the app's own bar stays (assumption, owner may change); lab actions are floating buttons.
4. One Library drawer with clear tabs: Parts, Examples, Manuals. Nothing hidden. Parts grouped, with symbols and search.

### B. Board editing must be effortless
5. Tap a part, wire or joint: it highlights and a Delete button appears.
6. Tap a dot, pin or joint, then tap another: a wire joins them, routed automatically. Tapping an empty dot extends the wire to it. Tap elsewhere or Done to stop. Undo always visible.

### C. Values
7. Selecting a part shows a bottom action bar: Value, Manual, Rotate, Scope, Delete.
8. Value opens a large round knob with the number inside. Turn clockwise to raise, anticlockwise to lower. Smooth, controlled steps (slow turn = fine, fast turn = coarse), no jumps.
9. Unit prefix changes by itself (for example mV, V, kV, MV; same for ohm, F, H, Hz, A), small to large.
10. Any value must be reachable: fine adjustment, and tap the number to type it exactly.

### D. Scope (most important)
11. Behaves like a real oscilloscope: the signal is measured from the running simulation and plotted as time passes. A picture that only looks like a scope fails.
12. Each channel has a visible coaxial cable ending in a probe tip.
13. Highlight a part or wire, tap Scope: the tip moves and the cable re-routes to it.
14. Add a channel, move a tip (also by dragging) and disconnect it, each in one or two taps.
15. Volts/div, time/div, trigger, run/stop, crosshair and readouts all change what is really shown.

## Reference behaviour
From the sample's screen files, icons, text and example pictures; it was not run.
- One screen: dotted board, side drawer, floating control, scopes on the same screen.
- Moving current dots on wires; colour by voltage (green positive, red negative, grey near zero).
- Value chip and name chip on each part.
- Several scopes, each shown, hidden, configured or closed.
- Time step setting; plain convergence and short-circuit errors.

## Engine
- One frame clock (withFrameNanos): advance the simulator by frameTime x speed, sample, draw.
- Speed is separate from scope time/div.
- Board and scopes draw on one Canvas layer; Compose only for buttons and drawers.

## Stages (one per session, stop for the owner's OK)
- [ ] R1 Full-screen app-themed board, floating buttons, pan and zoom, RC example. (1-3)
- [ ] R2 Tap to select, wire, extend, delete, undo. (5, 6)
- [ ] R3 Frame clock, run/pause, current dots, voltage colours. Check Simulator can give current per wire.
- [ ] R4 One real live scope with coax probe: a sine builds point by point. (11-13, 15)
- [ ] R5 Multiple channels, move and disconnect probes, crosshair. (14, 15)
- [ ] R6 Action bar and value knob. (7-10)
- [ ] R7 Library drawer, manuals, errors, import/export. (4)
- [ ] R8 Delete the old lab UI.

## Rules
- Say what was not compiled or tested.
- Public repo: never commit the reference app, its code or its assets.
