# Virtual Lab: next work (owner's order)

Do all of it without stopping, in this order. Keep every working feature. No automatic workflow triggers.
First: `LabCockpit.kt`, `LabHome.kt` and `LabActivity.kt` were written without a compiler. Fix any errors.

## A. Wiring through breadboard dots
- While wiring, tapping an empty grid dot places a junction there and wiring continues from it.
- Wiring can also start on an empty dot. Finish by tapping a pin or wire, tapping the last dot again, or pressing Done.
- Snap to the nearest dot, finger-friendly. Preview the segment. Undo removes one point.
- Junctions can be dragged (wires follow) and deleted. Show a solid node only where 3 or more wires meet; corners stay clean.
- Crossing wires do not connect unless there is a junction. Save/load keeps junctions. Add unit tests.

## B. Zoom and 3D view
- Pinch zooms around the point between the fingers. Two fingers drag to pan.
- A **3D** button toggles view mode. Off: flat top view, normal editing. On: one-finger swipe on empty board moves the camera.
- The board follows the finger around the screen centre. Split each finger movement into:
  - part going AROUND the centre = spin (at the bottom left, swiping up turns clockwise; bottom right, the opposite)
  - part going TOWARD/AWAY from the centre = tilt (top/bottom of screen: tilt up/down; left/right side: tilt left/right)
- Within 15% of the centre, use tilt only, so spin never jumps.
- Limits: tilt 30 degrees at most, spin 45 degrees at most. The circuit is always readable from above. Soft stop at limits, snap to flat within 4 degrees.
- Double tap on empty board or a **Top view** button returns to flat.
- Taps and drags must hit the right dot when tilted (use the inverse projection). Replace the old reversed-direction behaviour.

## C. Instruments and Components pages
- Each entry shows the SAME symbol as the components drawer (reuse `LabSymbols`). Tap opens a full page.
- Component page: definition, symbol and pins, working principle, behaviour (with a graph where useful), formulas with units, worked example, common mistakes, "Try it" button that loads the circuit.
- Instrument page: use drawings of OUR real controls (same composables as the scope, knobs and meters), numbered callouts, what each control does, step-by-step reading.
- Write every listed part to the depth of the examples below. Check all numbers with the simulator.

## Model example 1: Resistor
- Definition: a two-pin part that opposes current. Unit ohm. No polarity.
- Principle: moving charges collide inside the material and give up energy as heat.
- Behaviour: current rises in a straight line with voltage (V = I x R), at once, for DC and AC. Power P = V x I = I^2 x R.
- Example: 9 V with 100 ohm and 200 ohm in series. R = 300 ohm, I = 30 mA, drops 3 V and 6 V, power 0.09 W and 0.18 W.
- Mistakes: ignoring the power rating; putting an ammeter across it.

## Model example 2: Capacitor
- Definition: two conductors separated by an insulator, storing charge. Q = C x V. Unit farad. Electrolytic types have polarity.
- Principle: charge piles up on the plates and builds an electric field that stores energy, E = 1/2 x C x V^2.
- Behaviour: current i = C x dV/dt, so its voltage cannot jump. Empty it acts like a short; fully charged on DC it acts like an open circuit.
- Example: 5 V, 1 kohm, 100 uF. Time constant 0.1 s. Start current 5 mA. 3.16 V at 0.1 s, about 4.97 V at 0.5 s.
- Mistakes: reversing an electrolytic; assuming it charges instantly.

## Model example 3: Diode
- Definition: a two-pin part (anode, cathode) that conducts mainly from anode to cathode.
- Principle: a P-N junction. Forward bias shrinks the depletion region; reverse bias widens it.
- Behaviour: almost no current below about 0.6 V, then it rises steeply. Silicon drop about 0.7 V. Too much reverse voltage causes breakdown.
- Example: 5 V, 1 kohm, diode in series. I = about (5 - 0.7) / 1000 = 4.3 mA.
- Mistakes: no series resistor; reading the band (cathode) backwards.

## Model measurement example: reading a sine wave on our scope
Circuit: AC source 2 V peak, 1 kHz, 1 kohm to ground.
1. Wire a ground. Open the scope, choose CH1, pick the resistor, pin on the source side.
2. Set V/div to 2 V and T/div to 500 us. Press Run.
3. Height: top to bottom is 2 squares x 2 V = 4 V peak-to-peak. Peak = 2 V.
4. Width: one cycle is 2 squares x 500 us = 1 ms. Frequency = 1 / 1 ms = 1 kHz.
5. RMS = 2 / 1.414 = 1.41 V. Average = 0 V. These must match the readout row.
- If flat at 0 V: a pin is not connected. If cut off: raise V/div. If squeezed: lower T/div.
- Check whether the AC source value in the app means peak or RMS, and label it on screen.
