# Special-Purpose Diodes: Varactor, Photodiode, Tunnel Diode, and RGB LED

> Four specialized semiconductor junctions engineered to exploit distinct physical effects: variable depletion capacitance (varactor), optical carrier generation (photodiode), quantum negative differential resistance (tunnel_diode), and tri-color electroluminescence (rgb_led).

## One basic $p$–$n$ junction, four specialized physics regimes

Standard rectifiers try to minimize junction capacitance, stay opaque to light, avoid heavy degeneracy, and emit only heat. The four devices in this chapter deliberately **maximize** each of those secondary effects:

### Varactor / Varicap (varactor)

Every reverse-biased $p$–$n$ junction forms an insulating depletion layer sandwiched between two conductive doped regions—literally a parallel-plate capacitor whose plate spacing $W$ widens as reverse voltage $V_R$ increases. On real RF varactors (such as the BB132 or SMV1234), grading the doping profile shapes the tuning curve:

$$C_j(V_R) = \frac{C_0}{\left(1 + V_R/\phi\right)^m}$$

where $C_0$ is zero-bias capacitance, $\phi$ is the built-in barrier potential ($\approx 0.6$–$0.8\,\text{V}$), and $m$ depends on the junction doping profile ($m \approx 0.5$ abrupt, $m \ge 1$ hyperabrupt). Higher reverse bias pulls the "plates" farther apart and **lowers** capacitance—letting a DC control voltage tune resonant LC tanks in voltage-controlled oscillators (VCOs) and FM radios without moving plates.

> **Important simulator limitation:** the Virtual Lab models varactor strictly as an **ordinary silicon diode** ($I_S = 10^{-12}\,\text{A}$, $n = 1.0$) with **no voltage-variable capacitance $C_j(V)$**. Do not expect an LC tank containing varactor to shift resonant frequency inside the Virtual Lab.

### Photodiode (photodiode)

Built with a thin transparent window (and often a thick intrinsic I layer in **PIN photodiodes**) so incoming photons reach the depletion zone directly. Each absorbed photon frees an electron–hole pair that the electric field sweeps straight out as reverse photocurrent $I_{ph}$:

$$I = I_S\!\left(e^{V/(n V_T)} - 1\right) - I_{ph}$$

Operating in **reverse bias (photoconductive mode)** widens the depletion region, cuts junction capacitance for gigahertz optical-fiber speed, and produces a remarkably linear current proportional to optical power. Forward biasing turns it into an ordinary diode and masks the tiny photocurrent.

### Esaki Tunnel Diode (tunnel_diode)

By doping both $p$ and $n$ sides degenerately (so heavily that the Fermi levels move *inside* the conduction and valence bands), the depletion barrier shrinks below $10\,\text{nm}$. Under tiny forward bias ($0$–$80\,\text{mV}$), electrons **quantum-tunnel** directly through the barrier, driving current sharply upward to a peak $I_p$. Pushing voltage slightly higher misaligns the filled electron states from the empty states across the gap, so **current actually falls as voltage rises**—creating true **[[negative resistance]]** ($\Delta V / \Delta I < 0$) until normal diode injection takes over past the valley voltage! Placed inside a tuned LC resonator, negative resistance cancels coil losses and drives microwave oscillators past tens of gigahertz.

### Common-Cathode RGB LED (rgb_led)

Packs three independent LED semiconductor dies—red, green, and blue—inside a single clear 4-pin housing sharing one common cathode (K, with separate anodes R, G, B). Blending their relative brightness via PWM mixes millions of colors. On real hardware, red AlGaInP dies drop roughly $1.8$–$2.1\,\text{V}$ while green/blue InGaN dies drop roughly **$2.8$–$3.4\,\text{V}$**—so **never share a single resistor on the common K pin**! If you do, the lowest-$V_F$ red die clamps the voltage and starves blue and green dark. Always put **three separate current-limiting resistors** on pins R, G, and B.

zero capacitance**).
- **photodiode:** $I_S = 10^{-12}\,\text{A}$, $n = 1.0$, **$I_{ph} = \text{Light} \times 2.0\,\text{mA}$** (far larger than real silicon photodiodes, which typically deliver nanoamperes to tens of microamperes under room light so you can observe readings directly without a high-gain op-amp transimpedance stage!).
- **tunnel_diode:** genuine Esaki peak **$I_p = 5.0\,\text{mA}$ at $V_p = 80\,\text{mV}$**, falling across a true negative-differential-resistance slope before rising again on the normal diode curve.
- **rgb_led:** common cathode K, three independent diodes all with emission coefficient **$n = 2.0$** and slightly stepped saturation currents:
  - Red: $I_S = 2\times 10^{-18}\,\text{A}$ ($V_F \approx 1.87\,\text{V}$ at $10\,\text{mA}$)
  - Green: $I_S = 1\times 10^{-18}\,\text{A}$ ($V_F \approx 1.91\,\text{V}$ at $10\,\text{mA}$)
  - Blue: $I_S = 5\times 10^{-19}\,\text{A}$ ($V_F \approx 1.94\,\text{V}$ at $10\,\text{mA}$)
  *(Note that real blue and green InGaN LEDs sit roughly $1\,\text{V}$ higher than red—all three simulated colors cluster tightly near $1.9\,\text{V}$ at $10\,\text{mA}$.)*

## Lab verification: reverse-biased photodiode

1. Connect a $+10.0\,\text{V}$ source through a $10\,\text{k}\Omega$ pull-up resistor to the **cathode** of a photodiode, and ground the **anode** (reverse bias).
2. Set Light = 0.25. Photocurrent is $0.25 \times 2.0\,\text{mA} = 0.50\,\text{mA}$, pulling the cathode down to $10.0 - (0.50\,\text{mA})(10\,\text{k}\Omega) = \mathbf{5.00\,\text{V}}$.
3. Increase Light to $0.40$ ($0.80\,\text{mA}$): cathode falls to **$2.00\,\text{V}$**. Notice that driving Light above $0.50$ pushes the node toward $0\,\text{V}$ (forward-saturating the junction).

## Worked calculations

### Photodiode sensitivity

With $I_{ph} = \text{Light} \times 2.0\,\text{mA}$, Light = 0.25 generates:

$$I_{ph} = 0.25 \times 2.0\,\text{mA} = 0.50\,\text{mA}$$

Across a $10\,\text{k}\Omega$ load resistor, that drops $V = I R = 0.50\,\text{mA} \times 10\,\text{k}\Omega = 5.00\,\text{V}$.

### Per-channel RGB resistor sizing

Drive one channel of the simulated rgb_led ($V_F \approx 1.91\,\text{V}$ at $10\,\text{mA}$) from $+5.0\,\text{V}$:

$$R = \frac{5.0 - 1.91}{0.010} = 309\,\Omega$$

Choose **$330\,\Omega$** (giving $9.36\,\text{mA}$) separately on each anode (R, G, B). On a **real** $3.2\,\text{V}$ blue LED driven from $5.0\,\text{V}$ at $10\,\text{mA}$, that blue resistor shrinks to $(5.0 - 3.2)/0.010 = 180\,\Omega$.

### Real varactor capacitance swing

For an abrupt silicon varactor with $C_0 = 40\,\text{pF}$, $\phi = 0.7\,\text{V}$, and $m = 0.5$, raising reverse bias from $0\,\text{V}$ to $10\,\text{V}$ tunes capacitance down to:

$$C_j(10\,\text{V}) = \frac{40}{\sqrt{1 + 10/0.7}} = \frac{40}{\sqrt{15.29}} = 10.2\,\text{pF}$$

Nearly a $4{:}1$ capacitance shift—doubling resonant LC frequency ($\propto 1/\sqrt{LC}$).

## Check yourself

1. Why is a photodiode commonly operated in reverse bias? **Answer:** Reverse bias widens the depletion region and lets light-generated current be measured with a fast, approximately linear response over its operating range.
2. What physical property of a varactor is used in electronic tuning? **Answer:** Its junction capacitance changes with reverse-bias voltage, allowing an LC resonant frequency to be adjusted.
