# Darlington Pairs, Optocouplers, and Vacuum Triodes

> Three distinct high-gain or electrically isolating active devices: compound `darlington_npn`/`darlington_pnp` transistors, light-coupled `optocoupler` isolators, and the thermionic `triode` vacuum tube.

## Stacking gain, crossing an air gap with photons, and steering electrons in vacuum

Though drawn from completely different eras and manufacturing processes, each of these three parts solves a limitation that a single standard BJT cannot handle alone:

### Darlington pair (`darlington_npn`, `darlington_pnp`)

Inside a single 3-pin package (like a TIP120 NPN, TIP127 PNP, or BC517), the emitter of a driver transistor feeds directly into the base of a larger output transistor sharing a common collector. Because the second transistor amplifies the *entire* emitter current of the first, the composite current gain multiplies:

$$\beta_{\text{total}} = \beta_1 \beta_2 + \beta_1 + \beta_2 \approx \beta_1 \beta_2$$

Two modest transistors with $\beta = 50$ yield $\beta_{\text{total}} \approx 2600$, letting microamperes of logic drive switch amperes of solenoid or motor current. On real hardware you pay **two voltage penalties**: total base–emitter drop doubles to roughly **$1.2$–$1.4\,\text{V}$** (two $V_{BE}$ drops in series), and saturation voltage $V_{CE(\text{sat})}$ never drops below roughly **$0.7$–$1.2\,\text{V}$** (because the output transistor's collector cannot fall lower than the driver's $V_{CE(\text{sat})}$ plus the output's $V_{BE}$), raising heat loss at high load current.

### Optocoupler / Optoisolator (`optocoupler`)

An infrared LED aimed across a clear insulating plastic or silicone barrier at a silicon phototransistor inside one sealed DIP-4/SMD package (`A`, `K` on the input LED; `C`, `E` on the output transistor). Zero copper connects input to output—only **photons** cross the gap—providing typical dielectric isolation ratings of **$2.5$–$5.0\,\text{kV}_{\text{RMS}}$** to break ground loops, block mains-voltage faults from reaching microcontrollers, and cross floating high-side reference potentials.

The key datasheet ratio is **Current Transfer Ratio (CTR)**:

$$\text{CTR} = \frac{I_C}{I_F} \times 100\%$$

General-purpose optocouplers (such as the PC817 or 4N35) span typical CTRs of $50\%$–$600\%$, drift downward slowly with LED aging and temperature, and switch slowly (microseconds) because the large light-collecting base–collector capacitance acts like a Miller integrator unless kept lightly loaded. Always put a **series current-limiting resistor** on the LED input just like any ordinary LED—and never tie the input and output grounds together on a real PCB when galvanic isolation is the goal!

### Thermionic Vacuum Triode (`triode`)

Before semiconductors existed, amplification relied on boiling free electrons off a glowing tungsten or oxide-coated **cathode (`K`)** heated inside an evacuated glass envelope (typically $6.3\,\text{V}$ or $12.6\,\text{V}$ heater supply on real tubes like a 12AX7). A positively biased metal **plate/anode (`P`)** attracts the electron cloud through the open wires of a concentric **control grid (`G`)** parked between them. Holding the grid *negative* relative to `K` repels electrons back toward the cathode—modulating plate current with virtually zero DC grid current! Real triodes obey the nonlinear three-halves power Child–Langmuir space-charge law and feature three classic parameters: amplification factor $\mu$, dynamic plate resistance $r_p$, and transconductance $g_m = \mu / r_p$.

## Model approximations inside `SemiconductorDevices.kt`

- **`darlington_npn` / `darlington_pnp`:** implemented as a **single `BjtDevice` with default $\beta = 1000.0$** and $I_S = 10^{-13}\,\text{A}$. It captures the massive current gain, **but drops only one single silicon $V_{BE} \approx 0.6\,\text{V}$ and saturates near $0\,\text{V}$**, unlike a real Darlington's $\sim 1.3\,\text{V}$ $V_{BE}$ and $\sim 0.8$–$1.0\,\text{V}$ $V_{CE(\text{sat})}$.
- **`OptocouplerDevice`:** input LED uses `DiodeDevice(isSat = 1e-20, emissionN = 1.6)`, giving **$V_F \approx 1.71\,\text{V}$ at $10\,\text{mA}$**. On the isolated output, `C`–`E` behaves as a variable resistor rather than a true saturating phototransistor: when $I_F \le 1\,\text{mA}$ it sits at **`1 GΩ`**; when $I_F > 1\,\text{mA}$ its resistance tracks $R_{\text{on}} = \operatorname{clamp}(0.1/I_F,\; 20\,\Omega,\; 5000\,\Omega)$—reaching **$20\,\Omega$** above $5\,\text{mA}$ (and at $10\,\text{mA}$). There is no CTR saturation limit or microsecond turn-off tail.
- **`TriodeDevice`:** pins `0 = P`, `1 = G`, `2 = K`, defaults **$\mu = 20.0$**, **$r_p = 5.0\,\text{k}\Omega$**. Uses a piecewise-linear law rather than Child–Langmuir's $3/2$ exponent:

$$I_P = \frac{V_{PK} + \mu V_{GK}}{r_p} \quad \text{for } V_{PK} + \mu V_{GK} > 0, \qquad I_P = 0 \text{ otherwise}$$

There is no filament heater warmup, no grid current when $V_{GK} > 0$, and no inter-electrode Miller capacitance.

## Testing optical isolation on the canvas

1. Drive the `optocoupler` LED (`A`–`K`) from a $5.0\,\text{V}$ source through a $330\,\Omega$ resistor ($I_F = (5.0 - 1.71)/330 = 9.96\,\text{mA}$).
2. Wire an independent output loop: $+5.0\,\text{V}$ through a $1.0\,\text{k}\Omega$ pull-up resistor to `C`, and tie `E` to the output loop's return.
3. With input ON, `C` drops to $5.0 \times 20/1020 = 0.098\,\text{V}$. Open the LED switch: `C` jumps cleanly back up to $5.00\,\text{V}$.

## Worked calculations

### Compound Darlington gain

Two transistors with $\beta_1 = \beta_2 = 50$ paired in Darlington configuration:

$$\beta_{\text{total}} = 50 \times 50 + 50 + 50 = 2600$$

### Triode plate current and cutoff

With defaults $\mu = 20$ and $r_p = 5.0\,\text{k}\Omega$, biased at $V_{PK} = 100\,\text{V}$ and $V_{GK} = -2.0\,\text{V}$:

$$I_P = \frac{100 + 20(-2.0)}{5000} = \frac{60}{5000} = 12.0\,\text{mA}$$

Setting $V_{PK} + 20 V_{GK} = 0$ finds complete grid cutoff at $V_{GK} = -100/20 = \mathbf{-5.0\,\text{V}}$. Its transconductance is $g_m = \mu / r_p = 20/5000 = 4.0\,\text{mS}$.

### Optocoupler LED resistor and CTR

At $10\,\text{mA}$ through the simulated optocoupler LED ($V_F \approx 1.71\,\text{V}$) from $5.0\,\text{V}$:

$$R = \frac{5.0 - 1.71}{0.010} = 329\,\Omega \quad (\text{standard } 330\,\Omega)$$

On a real optocoupler passing $I_C = 5.0\,\text{mA}$ at $I_F = 10\,\text{mA}$: $\text{CTR} = (5.0/10.0) \times 100\% = 50\%$.
