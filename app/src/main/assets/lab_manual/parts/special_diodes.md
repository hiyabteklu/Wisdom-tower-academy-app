# Special Diodes

> Varactor, photodiode, tunnel diode and RGB LED: junctions built for a particular job.

## What they are and how they are built

- **Varactor:** a diode used as a voltage-controlled capacitor.
- **Photodiode:** a junction with a window that lets light in.
- **Tunnel diode:** a very heavily doped junction.
- **RGB LED:** red, green and blue chips in one body with a shared cathode (pins K, R, G, B).

## The physics

Reverse bias widens a varactor's depletion region, like moving capacitor plates apart. In a photodiode, light makes electron and hole pairs that the junction field sweeps out as current. In a tunnel diode, electrons pass straight through the thin barrier at low voltage, and this stops as the voltage rises.

## The equations

A real varactor follows roughly

$$C = \frac{C_0}{(1 + V_R / \phi)^m}$$

A photodiode current is

$$i = I_S\left(e^{v/V_T} - 1\right) - I_{ph}$$

Our model uses $I_{ph} = \text{Light} \times 2\,\text{mA}$. Capacitance is in farads, $V_R$ is reverse voltage, and currents are in amperes.

## Behaviour

- **Varactor:** ==here it behaves as a plain diode, with no capacitance.==
- **Photodiode:** in reverse bias the current follows the light.
- **Tunnel diode:** current peaks at about $5\,\text{mA}$ near $0.08\,\text{V}$, then **falls** as voltage rises to about $0.3\,\text{V}$. This is [[negative resistance]].
- **RGB LED:** each colour is a separate junction of about $1.9\,\text{V}$ at $10\,\text{mA}$.

None of these has a switch-on delay in our model.

## Real parts and our model

Real blue and green chips need about $3\,\text{V}$. Real photodiodes give microamperes, far less than ours.

## Measure it here

1. Connect $10\,\text{V}$, then $10\,\text{k}\Omega$, then the photodiode cathode. Ground the anode and the source.
2. Set Light to $0.25$. CH1 on the cathode reads about $5\,\text{V}$.
3. Raise the light. The voltage falls.

## Worked examples

### 1. Basic

Light $0.25$ gives $0.5\,\text{mA}$.

### 2. Exam style

With $10\,\text{k}\Omega$ that current drops $5\,\text{V}$.

### 3. Design

For an RGB colour at $10\,\text{mA}$ from $5\,\text{V}$:

$$R = \frac{5 - 1.9}{0.01} = 310\,\Omega$$

Use $330\,\Omega$ on each colour pin.

## Mistakes to watch for

- **Photodiode forward biased.** It acts as an ordinary diode.
- **One resistor on the RGB cathode.** Colours affect each other.
- **Expecting varactor tuning here.** It is not modelled.

## Check yourself

1. What does more reverse voltage do to a real varactor? **Answer:** Lowers its capacitance.
2. Which bias suits a photodiode? **Answer:** Reverse.
3. What is negative resistance? **Answer:** Current falls when voltage rises.
4. Which RGB pin is common? **Answer:** K, the cathode.
5. What current does full light give here? **Answer:** $2\,\text{mA}$.
