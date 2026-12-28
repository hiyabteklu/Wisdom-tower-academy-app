# Ground and reference connections

> Ground is the point a circuit chooses as zero volts. It gives every voltage a shared reference and provides a return path for current.

## Why a circuit needs a reference

A voltmeter measures the difference in electric potential between two points. A single point does not have a useful absolute voltage until we choose another point as the reference.

Engineers normally label one node as ground and call it $0\,\text{V}$. Every other node voltage is then measured relative to it:

$$V_{AB}=V_A-V_B$$

If point A is at $8\,\text{V}$ and point B is at $3\,\text{V}$, the voltage from A to B is $5\,\text{V}$. Repositioning the ground symbol changes the displayed node voltages, but it does not change the voltage difference across a component or the current through it.

Think of ground as the zero mark on a ruler. Moving the zero mark changes the numbers written beside each point, not the distance between the points.

## Three different meanings of ground

The word *ground* is used for several connections. They have related purposes, but they are not automatically the same conductor.

**Signal ground** is the reference used by electronic signals. It is commonly the zero-volt line shared by sensors, amplifiers and digital circuits. In a battery-powered device it may be connected to the battery negative terminal.

**Chassis ground** is the conductive metal body of an instrument or appliance. It can provide shielding and a controlled path for fault current.

**Protective earth** is the safety conductor connected to the earth contact of a mains installation. It helps a fuse or circuit breaker disconnect a faulty appliance if a live conductor touches its exposed metal case.

Do not assume that signal ground, chassis and protective earth are interchangeable. Their relationship depends on the equipment design. A battery-powered circuit may float relative to earth, while the ground clip of a mains-powered oscilloscope is commonly connected to protective earth. Connecting that clip to the wrong point can short a circuit. Use low-voltage isolated training circuits and follow the instrument's safety instructions.

## Ground is a return path, not a place where charge disappears

Current does not vanish when it reaches ground. In a complete circuit, charge travels from a source, through the load, and back to the source. Ground is simply the chosen reference and, in many circuits, part of that return path.

Kirchhoff's current law states that the total current entering a node equals the total current leaving it:

$$\sum I_{\text{in}}=\sum I_{\text{out}}$$

For example, if $12\,\text{mA}$ enters a ground junction from one branch and $5\,\text{mA}$ enters from another, $17\,\text{mA}$ must leave through the return connection.

A ground symbol therefore does not replace the need for a complete circuit. A source and load still need a conducting path between their terminals.

## Ground symbols and circuit connections

Common schematic symbols include:

- **Signal or circuit ground:** a downward-pointing triangle or a set of horizontal bars.
- **Protective earth:** the earth symbol with three descending horizontal lines.
- **Chassis ground:** a symbol indicating a connection to the equipment enclosure.

The symbol tells the reader what kind of reference is intended. Follow the circuit diagram rather than joining every ground-looking symbol without checking its meaning.

In the Virtual Lab, each ground symbol represents the same ideal circuit reference. Placing ground symbols in different parts of the drawing connects those points to one common reference even when a long wire is not drawn between them. This makes the schematic easier to read. It does not mean that real circuits can ignore the physical return conductor.

## Ground planes, wires and voltage drop

A real ground connection has resistance and inductance. Current flowing through it can create a small voltage difference between two points that are both labelled ground.

For a conductor with resistivity $\rho$, length $L$ and cross-sectional area $A$:

$$R=\frac{\rho L}{A}$$

The voltage drop is:

$$V_{\text{drop}}=IR$$

A long, thin wire has more resistance than a short, thick one. Printed circuit boards often use broad copper ground planes to provide a low-impedance return path.

If a motor draws a large changing current through a narrow shared return wire, the voltage of that wire can move slightly. A sensitive sensor connected to the same return may interpret this movement as part of its signal. This is one reason designers keep high-current and low-level signal return paths carefully arranged.

A star-ground arrangement brings separate return wires to one common point. A ground plane gives current a broad area in which to return. The right method depends on circuit frequency, current and physical layout.

## Ground in a split power supply

Ground can be placed at the junction of two series-connected sources to create positive and negative supply rails.

For two equal $9\,\text{V}$ batteries in series, connect the positive terminal of the lower battery to the negative terminal of the upper battery. Choose their junction as ground. The remaining outer terminals are then approximately $-9\,\text{V}$ and $+9\,\text{V}$ relative to the centre point.

This arrangement is useful for circuits that need voltage both above and below their reference, such as many operational-amplifier circuits.

## Measuring a ground connection

A continuity or resistance test can help find an open or poor ground connection.

1. Switch the circuit power off.
2. Check that the circuit is safe to measure and that capacitors have discharged.
3. Place one meter probe on the reference point and the other on the ground point being checked.
4. A good low-resistance connection should read close to the resistance of the test leads. A high or unstable reading suggests a loose, damaged or corroded connection.

For a powered low-voltage circuit, a voltage-drop test can reveal resistance in the return path. Measure the small voltage between two points along the return conductor while the load is operating. A larger-than-expected drop indicates that the connection or conductor may be inadequate.

Never use the resistance or continuity range on a powered circuit.

## What ground does in the Virtual Lab

The Virtual Lab uses an ideal ground reference. It treats connected ground symbols as one zero-volt node, so there is no voltage drop along that ideal connection. Real wires, connectors and copper tracks do have resistance and inductance, so a physical circuit can behave differently.

A circuit needs a ground reference before its node voltages can be interpreted. If the circuit has no ground symbol, add one to the intended reference node. Then connect the source return and other reference points as the circuit requires.

## Worked example: changing the reference point

Three resistors of $1\,\text{k}\Omega$, $2\,\text{k}\Omega$ and $3\,\text{k}\Omega$ are connected in series across a $12\,\text{V}$ source.

The total resistance is:

$$R_T=1+2+3=6\,\text{k}\Omega$$

The current is:

$$I=\frac{12}{6000}=2\,\text{mA}$$

The voltage drops are $2\,\text{V}$, $4\,\text{V}$ and $6\,\text{V}$. If ground is at the bottom of the $3\,\text{k}\Omega$ resistor, the node voltages from top to bottom are $12\,\text{V}$, $10\,\text{V}$, $6\,\text{V}$ and $0\,\text{V}$.

Move the reference to the node between the $1\,\text{k}\Omega$ and $2\,\text{k}\Omega$ resistors. The same nodes now read $+2\,\text{V}$, $0\,\text{V}$, $-4\,\text{V}$ and $-10\,\text{V}$. The voltage across every resistor and the $2\,\text{mA}$ current remain unchanged.

## Check yourself

1. A node is at $7\,\text{V}$ and another is at $2\,\text{V}$ relative to ground. What is the voltage from the first node to the second? **Answer:** $5\,\text{V}$.
2. A $20\,\text{mA}$ current flows through a return wire with resistance $0.4\,\Omega$. What is the voltage drop? **Answer:** $8\,\text{mV}$.
3. Does moving the ground symbol change the current through a resistor? **Answer:** No. It changes the node-voltage reference, not the voltage difference across the resistor.
