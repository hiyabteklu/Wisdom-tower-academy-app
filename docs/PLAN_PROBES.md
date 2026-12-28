# Plan: Lab3 instrument probes (ONE PASS)

Read the current code in `app/src/main/java/com/wisdomtower/academy/ui/lab3`, implement everything below, build and finish. Do not stop or ask questions.

## 1. Probes share their instrument's layer
Problem: `Lab3Screen.kt` draws `Lab3Cables` and `Lab3MeterLeads` inside a `zIndex(1f)` box, above all instruments.

Required: each instrument and its own leads, plugs and tips form one layer. If the generator is in front of the multimeter, the multimeter body AND its probes are behind the generator, including the parts lying over the circuit.
- Split drawing per instrument and give each lead canvas the same `bench.z(id)` as its instrument, drawn just after it.
- Tapping an instrument, or starting to drag one of its probes, brings the whole layer to the front.
- Touch follows what is visible: a tip hidden under another instrument cannot be grabbed. A visible tip can be grabbed even when it lies over an instrument (today the instrument takes the touch before the board gets it).
- Toolbar buttons stay above everything.

## 2. Function generator always has its probe
Problem: `Lab3Cables.kt` returns early when `lab3Source(circuit)` is null, so circuits without an AC or pulse source show no generator probe.

Required: a red signal tip and a black ground tip are always present, like the multimeter. Each can be dragged to any pin or wire and pulled off again.
- With both attached and power on, the generator drives those two points with its frequency, amplitude and waveform. With either one loose it drives nothing.
- Circuits that already contain a signal source must not get a second one: there the tips start attached to that source, and moving them moves the output.

## 3. Easier scope probes
Problem: parked scope tips are very short and hard to see and grab.

Required for scope and generator, in the style of the multimeter probes:
- A long visible probe body with a metal point for both signal and ground.
- Red and black tips hang apart, at least 48 dp between their grab areas on screen at default zoom.
- Touch target of each tip at least 48 dp, covering the whole probe body.
- Parked tips of CH1, CH2 and the generator must not overlap each other.
- Dropping a tip on empty board returns it to its parked place. It must always be possible to drag it out again.

## Keep
Multimeter behaviour, instrument move and pinch zoom, circuit editing.

## Finish
Give a short report of what changed. Say what you actually built or ran; never claim a test you did not run.
