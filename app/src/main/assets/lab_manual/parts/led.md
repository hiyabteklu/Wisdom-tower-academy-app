# Light Emitting Diodes

> A diode that gives out light when current flows forward. The pins are anode (A) and cathode (K).

## What it is and how it is built

An LED is a small semiconductor chip with a PN junction, mounted under a clear or tinted lens. On a common through-hole LED the longer leg is the anode, and the flat side of the body marks the cathode.

The chip is a compound such as gallium arsenide phosphide or indium gallium nitride. The material, not the lens, decides the colour.

## The physics

Forward bias pushes electrons and holes into the junction. When an electron falls into a hole it gives up energy. In an LED material much of that energy leaves as a [[photon]].

The photon energy matches the [[band gap]] $E_g$ of the material. A larger gap gives bluer light and needs a higher voltage.

## The equation

The wavelength is

$$\lambda = \frac{hc}{E_g}$$

where $h$ is Planck's constant in J s, $c$ the speed of light in m/s, $E_g$ in joules and $\lambda$ in metres. With $E_g$ in electron volts, $\lambda \approx 1240 / E_g$ nanometres.

Electrically it follows the diode equation

$$i = I_S\left(e^{v/(nV_T)} - 1\right)$$

Our LED uses $I_S = 10^{-22}\,\text{A}$, $V_T = 25.85\,\text{mV}$ and an adjustable $n$ (default $1.8$). At the default the forward voltage is about $2.04\,\text{V}$ at $1\,\text{mA}$ and $2.14\,\text{V}$ at $10\,\text{mA}$.

The series resistor is

$$R = \frac{V_s - V_F}{I}$$

## Behaviour

**DC:** almost no current below the forward voltage, then current rises steeply. Brightness grows with current.

**Switch-on transient:** our LED responds at once.

**AC:** it lights only during the forward half. At low frequency you see flashing, and at high frequency the eye sees a steady glow.

## Real parts and our model

- Typical small LEDs run at a few milliamperes up to about $20\,\text{mA}$.
- Real forward voltage depends on colour, roughly $1.8$ to $3.3\,\text{V}$.
- Real LEDs tolerate only a small reverse voltage, often about $5\,\text{V}$.
- In our model, changing $n$ changes the forward voltage. It does not select a true colour.
- Keep $n$ at $2.0$ or below. Well above that, the model barely conducts, which is a limit of the simulator and not of real LEDs.

## Measure it here

1. Place a $9\,\text{V}$ source, a $680\,\Omega$ resistor, an LED to ground and a ground.
2. Put CH1 on the anode and set $1\,\text{V/div}$.
3. CH1 reads about $2.14\,\text{V}$.
4. An ammeter in series reads about $10\,\text{mA}$.
5. Change the resistor to $6.8\,\text{k}\Omega$. The current falls to about $1\,\text{mA}$ while the voltage drops only a little.

## Worked examples

### 1. Basic

$5\,\text{V}$ supply, $V_F = 2\,\text{V}$, $R = 330\,\Omega$.

$$I = \frac{3}{330} = 9.1\,\text{mA}$$

### 2. Exam style

Find the colour region for $E_g = 1.9\,\text{eV}$.

$$\lambda = \frac{1240}{1.9} = 653\,\text{nm}$$

That is red.

### 3. Design

Three LEDs in series, each $2\,\text{V}$, run at $15\,\text{mA}$ from $12\,\text{V}$.

$$R = \frac{12 - 6}{0.015} = 400\,\Omega$$

The nearby value $390\,\Omega$ gives $15.4\,\text{mA}$.

## Mistakes to watch for

- **No resistor.** The current is very large and a real LED fails.
- **LED reversed.** It stays dark and the full voltage appears across it.
- **Supply below the forward voltage.** It stays dark.
- **Sharing one resistor between parallel LEDs.** Real ones share current unevenly.

## Check yourself

1. Which needs more voltage, red or blue? **Answer:** Blue.
2. What decides the colour? **Answer:** The band gap of the material.
3. Do series LEDs carry the same current? **Answer:** Yes.
4. What happens to current if $R$ is made larger? **Answer:** It falls.
5. What power does an LED take at $2\,\text{V}$ and $10\,\text{mA}$? **Answer:** $20\,\text{mW}$.
