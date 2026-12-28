# Resistor

> A resistor is a two-terminal component that opposes electric current and converts electrical energy into heat. Its opposition, called resistance $R$, is measured in ohms ($\Omega$).

## What happens inside

A voltage across the resistor sets up an electric field that pushes the free electrons. They speed up, collide with the vibrating atoms of the material, lose that extra speed and start again. The result is a steady average drift, and the energy lost in the collisions appears as heat.

The resistor does not use up current. The same current leaves as enters. What falls across it is the energy carried by each coulomb, which is the voltage.

For most resistors at a steady temperature, current is proportional to voltage. This is [[Ohm's law]]:

$$V = IR$$

One ohm lets one ampere flow when one volt is applied. The resistance of a uniform conductor depends on its material and shape:

$$R = \frac{\rho L}{A}$$

A longer path (larger $L$) resists more. A thicker one (larger area $A$) resists less. $\rho$ is the [[resistivity]] of the material.

## Reading the value

Small resistors carry coloured bands.

$$\begin{array}{l|cccccccccc} \text{Colour} & \text{Black} & \text{Brown} & \text{Red} & \text{Orange} & \text{Yellow} & \text{Green} & \text{Blue} & \text{Violet} & \text{Grey} & \text{White} \\ \hline \text{Digit} & 0 & 1 & 2 & 3 & 4 & 5 & 6 & 7 & 8 & 9 \end{array}$$

On a four-band part, the first two bands are digits, the third is the number of zeros and the fourth is the tolerance (gold $\pm5\%$, silver $\pm10\%$). Yellow, violet, red, gold is $4700\,\Omega = 4.7\,\text{k}\Omega \pm5\%$, so the true value lies between $4465$ and $4935\,\Omega$.

On surface-mount parts, **103** means $10$ followed by 3 zeros, or $10\,\text{k}\Omega$. **4R7** means $4.7\,\Omega$.

## Power and heat

$$P = VI = I^2R = \frac{V^2}{R}$$

Take $470\,\Omega$ across $12\,\text{V}$. The current is $25.5\,\text{mA}$ and the power is $0.31\,\text{W}$. A quarter-watt resistor would overheat. Choose a rating of at least twice the calculated power, here $1\,\text{W}$.

The board warns you when a resistor exceeds $0.5\,\text{W}$. A real part with a smaller rating can burn before that.

## Series and parallel

In series, one current passes through each resistor in turn, so the resistances add. In parallel, each has the same voltage and opens another path, so the total falls below the smallest.

$$R_{series} = R_1 + R_2 \qquad \frac{1}{R_{parallel}} = \frac{1}{R_1} + \frac{1}{R_2}$$

Two series resistors share a voltage in proportion to their values. This is the voltage divider:

$$V_{out} = V_{in}\,\frac{R_2}{R_1 + R_2}$$

## Try it on the board

1. Wire a $10\,\text{V}$ source, two $1\,\text{k}\Omega$ resistors in series and a ground.
2. Run. The midpoint is at $5\,\text{V}$, and an ammeter in series reads $5\,\text{mA}$.
3. Add a third $1\,\text{k}\Omega$ from the midpoint to ground. The midpoint falls to $3.33\,\text{V}$.

The third resistor is a load. It draws current and pulls the divider down, which is why a divider makes a poor power supply.

## Measuring a real resistor

Switch the power off. Lift one leg out of the circuit so no other path is measured with it. Set the multimeter to $\Omega$ and touch a probe to each leg, without your fingers on both tips. A reading inside the tolerance is good. **OL** on a high enough range means the resistor is open. A reading near zero means a short.

To measure its current while powered, break the circuit and put the ammeter **in series**. To measure its voltage, put the voltmeter **across** it.

## Safety

- ==Never connect an ammeter across a resistor or a supply. It is nearly a short circuit.==
- A working resistor can be hot enough to burn skin.
- To limit current, the resistor must be in series with the part it protects.

For an LED dropping $2\,\text{V}$ on a $9\,\text{V}$ supply at $10\,\text{mA}$:

$$R = \frac{9-2}{0.010} = 700\,\Omega$$

The standard $680\,\Omega$ gives about $10.3\,\text{mA}$.

## Resistors that change

A **potentiometer** has a track with a sliding contact: pins T (top), W (wiper) and B (bottom). Here the setting $p$ runs from $0.01$ to $0.99$, measured from the top, so $R_{TW} = pR$ and $R_{WB} = (1-p)R$. With $V$ on T, B grounded and nothing loading W, the wiper is at $V(1-p)$.

An **NTC thermistor** has less resistance when hotter. The model is $R(T) = R_{25}\,e^{-0.035(T-25)}$, with $T$ in $^\circ\text{C}$. A $10\,\text{k}\Omega$ part reads about $24\,\text{k}\Omega$ at $0^\circ\text{C}$ and $4.2\,\text{k}\Omega$ at $50^\circ\text{C}$. You set the temperature yourself.

## Ideal and real

The simulated resistor has its exact marked value at every frequency. Real ones have tolerance, drift with temperature, add a little noise, and show small inductance and capacitance at high frequency.

## Think it through

1. $R$ doubles at the same voltage. What happens to the current? **Answer:** It halves.
2. A wire is stretched to twice its length at the same volume. What is its resistance? **Answer:** Four times as large.
3. What power does $100\,\Omega$ take from a sine of $10\,\text{V}$ peak? **Answer:** $V_{rms} = 7.07\,\text{V}$, so $0.5\,\text{W}$.
