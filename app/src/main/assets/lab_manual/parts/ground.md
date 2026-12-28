# Ground

> Ground is the point in a circuit chosen as the zero of electric potential. All other node voltages are stated relative to it.

## Why a zero is needed

Voltage is the work needed per unit charge to move between two points, so it always belongs to a pair of points. Saying "this wire is at 5 volts" only makes sense once we agree what it is 5 volts above. That agreed point is ground.

It works like height. A table can be 1 m above the floor and 2401 m above sea level. Both are correct, and the table has not moved. Choosing a different ground changes the numbers on the nodes, but no current changes and no voltage across any part changes.

For a part connected between nodes $a$ and $b$:

$$v_{ab} = v_a - v_b$$

## Three things called ground

- **Signal ground** ($\perp$) is the shared return inside a circuit. A battery-powered radio has one, although nothing touches the soil.
- **Chassis ground** is the metal frame or case of a device.
- **Earth ground** is a real conductor buried in the soil. It exists for safety.

They are often joined, but they are not the same thing.

## Wiring it on the board

The symbol has a single pin. Connect it to the negative terminal of your supply. Every ground symbol you place is the same node, so two of them are already connected to each other. The solver needs at least one, and will ask you to add it if it is missing.

Current is not swallowed by ground. It flows along the return path and back to the source.

## See the choice of zero

1. Connect two $1\,\text{k}\Omega$ resistors in series across a $10\,\text{V}$ source.
2. Ground the negative terminal and run. The top reads $10\,\text{V}$ and the midpoint $5\,\text{V}$.
3. Move the ground to the midpoint. The top now reads $+5\,\text{V}$ and the bottom $-5\,\text{V}$.
4. Check the current. It is $5\,\text{mA}$ both times.

This is also how a split supply is made: join two sources in series and ground the joint to get, for example, $+6\,\text{V}$ and $-6\,\text{V}$.

## Measuring from ground

On a real multimeter, put the black lead on ground and move the red lead from node to node. A negative reading means that node is below ground. To find the voltage across a part with neither end grounded, measure both ends and subtract, or place the two leads directly across it.

## Safety

==An oscilloscope's ground clip is normally connected to mains earth. Clip it only to your circuit's ground. On any other node it can short that node to earth, destroying parts or the probe.==

- In mains equipment, the earth wire gives fault current a safe path so that a fuse or breaker opens. Never remove the earth pin from a plug.
- A metal case that is not earthed can become live after a fault and shock whoever touches it.
- Do not practise on mains wiring. Use low-voltage supplies.

## Real wires are not perfect

A ground wire has a little resistance and inductance. With $1\,\text{A}$ flowing through $0.05\,\Omega$, its two ends differ by $50\,\text{mV}$. That is enough to disturb a sensitive sensor, so heavy motor currents are usually given their own return path. The simulator's ground is ideal and shows none of this.

## Think it through

1. Node X is at $-3\,\text{V}$ and node Y at $2\,\text{V}$. Find $v_{XY}$. **Answer:** $-5\,\text{V}$.
2. You move ground to another node. What happens to the current in a resistor? **Answer:** Nothing.
3. Three equal resistors in series span $12\,\text{V}$, bottom grounded. What are the node voltages from the top? **Answer:** $12$, $8$, $4$ and $0\,\text{V}$.
