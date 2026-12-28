# MASTER PLAN: lab fixes (ONE PASS)

## Strict rules
1. Do ONLY what this file and the two files below ask. No extra features, redesigns, refactors, renames, reformatting, new dependencies or dependency upgrades.
2. Do not remove or change any existing feature unless an item here says so.
3. Read all related code first, then implement every item in one pass. Do not stop or ask questions.
4. If something is unclear, make the smallest choice that matches real lab behaviour and list it in the report.
5. Also complete `docs/PLAN_PROBES.md` and `docs/PLAN_SCREEN_ADAPTIVE.md`. Where files conflict, this file wins.
6. No stubs, TODOs or buttons that do nothing.

## 1. Rotate
Today the part rotates and its wires follow. Required: Rotate first disconnects that part from the circuit, then turns it 90 degrees in place around its own centre. Wires do not follow or reroute to it. The rest of the circuit stays as it is. One Undo restores everything.

## 2. Component action buttons
- One clean, aligned action bar that never covers the selected part: value, probe, rotate, info, copy, replace, delete (show only what applies).
- Replace opens the component list. Picking a part swaps it in at the same position, orientation and polarity, keeping connections. Pins with no match are left disconnected. One Undo restores.
- Copy duplicates the selected part(s), with their values, into free space.

## 3. Multimeter must be as reliable as the scope and generator
Today it is a WebView that flickers, shows half drawn or appears late. Replace the WebView with native Compose drawing that looks the same. It must appear in the same frame as the other instruments and stay whole during live readings, zoom and move. Keep the rotary dial turning with the finger.

## 4. Multimeter and component behaviour
Multimeter, every dial position works or is clearly marked as not supported:
- DC V, AC V (true RMS), DC and AC current (meter in series, correct sockets).
- Resistance and capacitance (correct only with power off and the part isolated; otherwise behave as a real meter would).
- Continuity with an audible buzzer while resistance is very low. Diode test showing forward drop, OL in reverse.
- Frequency. OL when out of range. Negative sign for reversed leads. Hold, max/min, select.
- Current mode across a voltage source blows the meter fuse, with a message and a way to replace it.
Components:
- LED needs correct polarity and burns out above its current rating. Resistors have a power rating. Electrolytic capacitors fail if reversed or over voltage. Diodes and transistors respect polarity and pins. Switches and buttons really open and close.
- A damaged part is shown clearly and Reset restores it.

## 5. Value knob
- Turns endlessly, many full turns, in steps. One turn covers only a small range.
- The value and unit are always visible.
- Range buttons for the quantity (mV, V, kV; ohm, kohm, Mohm; pF, nF, uF, mF; uH, mH, H; Hz, kHz, MHz; uA, mA, A). Tapping one jumps the knob into that range.
- Respect each part's minimum and maximum.

## 6. Native screens
Instrument manuals, component list, examples, history, guides and part info currently look like see-through overlays or have their own theme. Make each a full opaque screen using the app theme, following all theme modes, with normal Back behaviour. The workspace must not show through.

## 7. Selecting and adding many parts
- In the component list and lab manual component lists: long press starts selection; tap adds one; tapping the same item again adds another, with a visible count; a way to reduce or clear. One Import button adds them all.
- Added parts are placed upright in free space, never on top of each other or on existing parts and wires.
- On the workspace: long press to highlight one or more parts, then copy or delete them.

## 8. Real pictures in manuals and descriptions
- Components use the same symbol or icon as drawn on the workspace.
- Instruments use a static, non interactive picture of the exact instrument face shown on the workspace. Reuse the same drawing code so they never differ.

## Finish
Build the app and fix all compile errors if you can. Report each item as done, partly done or not done, with files changed. Say what you actually built or ran. Never claim a build or test you did not run.
