# Ground

> The reference point of a circuit, defined as $0\,\text{V}$. Every other node voltage is measured from it.

## What it is and how it is built

Ground has one pin. On a real board it is usually a large copper area or a thick track that many parts connect to.

Three things are often called ground:

- **Signal ground:** the shared return and reference inside a circuit.
- **Chassis ground:** the metal case of a device.
- **Earth ground:** a real connection into the soil, used for safety.

## The physics

Voltage is the difference in energy per unit charge between two points. A single point has no voltage on its own. Choosing one node as zero gives every other node a definite number.

Current that leaves a source must return to it. Ground wiring is often that return path.

## The equation

By definition

$$v_{ground} = 0\,\text{V}$$

The voltage across a part between nodes $a$ and $b$ is

$$v_{ab} = v_a - v_b$$

with every value in volts. Moving the ground changes the node voltages, but it does not change any voltage across a part or any current.

The simulator solves [[Kirchhoff's current law]] at every other node:

$$\sum i = 0$$

## Behaviour

**DC, switch-on and AC:** ideal ground stays at exactly $0\,\text{V}$ at all times and at every frequency. It has no transient behaviour.

## Real parts and our model

- A real ground wire has resistance, so two points on it can differ by some millivolts.
- It has inductance, which matters for fast signals and causes noise.
- On a real oscilloscope the probe ground clips are usually connected to earth. Clipping one to a live node can short that node.
- Our ground is ideal. All ground symbols are treated as the same point.

## Measure it here

1. Build a $10\,\text{V}$ DC source with two $1\,\text{k}\Omega$ resistors in series.
2. Ground the $-$ pin and press Run. The midpoint reads $5\,\text{V}$ and the top reads $10\,\text{V}$.
3. Move the ground to the midpoint. The top now reads $+5\,\text{V}$ and the bottom $-5\,\text{V}$.
4. On the scope at $2\,\text{V/div}$, the traces sit $2.5$ divisions above and below zero.
5. The current is $5\,\text{mA}$ in both cases.

## Worked examples

### 1. Basic

Node A is at $7\,\text{V}$ and node B is at $3\,\text{V}$. Then $v_{AB} = 4\,\text{V}$.

### 2. Exam style

Three $1\,\text{k}\Omega$ resistors in series are fed by $12\,\text{V}$, with the bottom grounded. The node voltages from the top are

$$12\,\text{V}, \quad 8\,\text{V}, \quad 4\,\text{V}, \quad 0\,\text{V}$$

### 3. Design

You need $+6\,\text{V}$ and $-6\,\text{V}$ from two $6\,\text{V}$ sources. Connect them in series and ground the joint between them.

## Mistakes to watch for

- **No ground at all.** The simulator says to add one.
- **Grounding both ends of a part.** The part is shorted and carries no useful voltage.
- **Thinking ground absorbs current.** Current returns through it to the source.
- **Reading a scope channel as the voltage across a floating part.** A channel reads from ground. Subtract the two node voltages.

## Check yourself

1. What is the voltage of the ground node? **Answer:** $0\,\text{V}$, by definition.
2. Does moving ground change the current? **Answer:** No.
3. Node X is at $-3\,\text{V}$ and node Y at $2\,\text{V}$. What is $v_{XY}$? **Answer:** $-5\,\text{V}$.
4. Are two separate ground symbols connected? **Answer:** Yes.
5. Why can a single point not have a voltage alone? **Answer:** Voltage is always a difference between two points.
