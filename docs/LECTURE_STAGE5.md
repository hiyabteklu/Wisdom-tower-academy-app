# Stage engine 5 (`assets/notes/lecture/stage5*.js`)

Subject parts for physics, maths and electrical and computer engineering. Each file needs `stage3.js` and a new build. Built in pieces; this page grows with each piece.

## 5a circuit (DC solver)
`#@part c1 circuit nodes="a:0,0;b:100,0;c:100,80;d:0,80" ground=d parts="V1 vsource d a 12; R1 resistor a b 100; R2 resistor b c 200; R3 resistor c d 100"`
A part is `ID type nodeA nodeB value`. Types: vsource battery (volts, drives node B above node A), resistor lamp (ohms), isource (amps), switch diode led (closed or conducting when `k=0` for a switch; `k=1` opens it; a diode or led blocks when `k=1`).
The engine solves every node voltage and current by nodal analysis, labels each part with its real value, and moves charge dots along each wire in the current's direction, faster for more current.
Checked here: series chain, parallel branches, voltage divider, current source, open and closed switch, all against hand calculation.

Limits: DC only, no capacitor or inductor behaviour over time, diode is on or off (no curve). Part symbols are not drawn by this file: place `symbol` parts from stage3 on top of the wires. Put `to c1 k=1` in a script to change the switch state and watch every value update.
