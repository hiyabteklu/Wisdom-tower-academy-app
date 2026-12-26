# Virtual Lab rework (replaces all earlier lab plans)

Owner verdict (2026-12-26): the whole simulation is wrong. Do not patch the old lab screen. Rebuild it.

## What the reference does
Seen in its screen files, icons, text and example pictures. It was not run, so motion details need the owner's confirmation.

**One screen**
- Black dotted-grid board fills the screen. Everything happens on it.
- Parts are picked from a strip at the bottom; settings slide in from a side drawer; a floating button controls the simulation.
- Selecting a part shows a small action bar and value editor over the same board.

**The circuit is alive**
- Moving yellow dots on every wire and part show current.
- Wires and part halves are coloured by voltage (green positive, red negative, grey near zero).
- Each part has a value chip (2 kHz, 100 ohm) and a name chip (R1).

**Scopes**
- Drawn on the same screen as the board, several at once, each can be shown, hidden, set up or closed.
- Attached to a part; shows live values; crosshair reads values; line size, opacity and fit-Y settings.

**Other**: time step setting; plain errors (convergence, shorted source, no current path, part over its limit); examples; component search; import and export.

## Why ours fails
- Lab is split into separate pages and sheets.
- Board is static: no current dots, no voltage colours.
- Scope redraws a sample window on each state update; simulation speed is tied to scope time/div, so motion does not feel like time passing.

## Architecture (new package ui/lab2)
- Keep: circuit model, Simulator, part catalog, save/load. Replace: all lab UI.
- One frame clock (withFrameNanos). Each frame: advance the simulator by frameTime x speed, sample the traces, draw.
- Speed is its own user setting. Changing scope scale never changes simulation speed.
- Traces: new points appear at the leading edge as simulated time advances. No finished waveform is ever shifted as a picture.
- Board and scopes are one Canvas layer; Compose is only for bars and drawers, in app colours and fonts.

## Stages (one per session, each must build and be checked on the phone)
- [ ] R1 New screen: dotted board, pan and zoom, RC example drawn with chips. Lab tab opens it.
- [ ] R2 Frame clock, Run/Pause/Reset, speed; voltage colours and current dots. Check first that Simulator can give current per wire.
- [ ] R3 One live scope on screen: sine builds point by point, smooth at 60 fps.
- [ ] R4 Multiple scopes, crosshair, show/hide/close, line settings.
- [ ] R5 Editing: part strip, drag, wire by dragging pin to pin with automatic routing, action bar, value editor, undo.
- [ ] R6 Side drawer settings, plain errors, examples, search, import/export.
- [ ] R7 Delete the old lab UI.

## Rules
- Stop after each stage and wait for the owner's OK.
- Say what was not compiled or tested.
- Public repo: never commit the reference app, its code or its assets.
