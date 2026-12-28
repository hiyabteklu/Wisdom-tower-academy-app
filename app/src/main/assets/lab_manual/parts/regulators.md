# Linear Voltage Regulators and the TL431 Shunt Reference

> Series pass regulators (`reg_7805`, `reg_7812`, `reg_78xx`, `reg_ams1117`) and the adjustable shunt voltage reference (`tl431`). Built to hold steady supply rails despite shifting input voltage or load current.

## Holding a rail steady by burning the excess voltage

A **linear series regulator** operates like an automatically adjusted variable resistor placed between `IN` and `OUT`. An internal error amplifier constantly compares a scaled fraction of `OUT` against a temperature-compensated silicon **bandgap reference** (around $1.25\,\text{V}$), steering a pass transistor so `OUT` stays locked at its target voltage even as `IN` droops or load current jumps.

The unavoidable price of linear simplicity is **heat**: the difference voltage $(V_{\text{in}} - V_{\text{out}})$ dropped across the internal pass transistor multiplies the full load current directly:

$$P_{\text{diss}} \approx (V_{\text{in}} - V_{\text{out}})\,I_{\text{load}}$$

When dropping $12\,\text{V}$ down to $5\,\text{V}$ at $1\,\text{A}$, the regulator burns $7\,\text{W}$ as heat while delivering only $5\,\text{W}$ to the load ($41.7\%$ efficiency). Above a watt or two of dissipation, switching (buck) regulators are normally chosen instead to save power and heatsink size.

### Dropout voltage: standard 78xx vs. LDO (`reg_ams1117`)

Every linear regulator needs a minimum headroom—its **[[dropout voltage]]** $V_{\text{drop}}$—between `IN` and `OUT` so its internal pass transistor does not fall out of regulation:

$$V_{\text{out}} = V_{\text{set}} \quad \text{when } V_{\text{in}} > V_{\text{set}} + V_{\text{drop}}$$

$$V_{\text{out}} = \max(0,\; V_{\text{in}} - V_{\text{drop}}) \quad \text{in dropout}$$

Classic **78xx** bipolar regulators (`7805` for $+5\,\text{V}$, `7812` for $+12\,\text{V}$, adjustable `reg_78xx`) use a Darlington NPN pass stage that needs roughly **$2.0\,\text{V}$** of headroom—so a `7805` requires at least $7.0\,\text{V}$ on `IN`. **Low-dropout (LDO)** regulators like the **AMS1117** shrink $V_{\text{drop}}$ to around **$1.1\,\text{V}$** (allowing $3.3\,\text{V}$ from a $5.0\,\text{V}$ USB rail cleanly), while modern PMOS-pass LDOs drop as little as $0.1$–$0.3\,\text{V}$.

### Physical packages, stability capacitors, and pin traps

Watch pinouts carefully before soldering: a **TO-220 7805** facing you with leads down reads **`IN – GND – OUT`** (with its metal tab tied to `GND`), whereas a **TO-220/SOT-223 AMS1117** reads **`ADJ/GND – OUT – IN`** (with its large tab tied to `OUT`!). Real linear regulators **require decoupling capacitors** right next to their pins—typically $0.33\,\mu\text{F}$ input and $0.1\,\mu\text{F}$ output on a 7805, and a **$10$–$22\,\mu\text{F}$ tantalum/electrolytic capacitor with moderate ESR** on an AMS1117 output—otherwise the internal feedback loop oscillates at hundreds of kilohertz, creating mystery noise and overheating.

### The TL431 adjustable shunt reference

Rather than sitting in series with the load, the three-pin **`tl431`** (`K` cathode, `A` anode, `REF`) behaves like a programmable precision Zener diode. In real hardware, an external resistor divider sets `REF` against an internal **$2.495\,\text{V}$** bandgap reference; the chip smoothly adjusts current sunk from `K` to `A` to pin `REF` right at $2.495\,\text{V}$, letting you dial any shunt reference from $2.5\,\text{V}$ up to $36\,\text{V}$ or drive optocouplers inside isolated power-supply feedback loops.

## Crucial solver simplifications in `IcDevices.kt`

The simulated regulator and reference models are intentionally streamlined for schematic clarity, which introduces **three major differences from real hardware**:

- **No input-to-output current balance (`LinearRegulatorDevice`):** the solver stamps a fixed **`10 kΩ` input-to-GND load** plus an independent regulated voltage source with **`0.2 Ω` output resistance**. **Input current does *not* increase with load current!** Never rely on simulated `IN` current to compute real efficiency or heatsink power—always calculate $P = (V_{\text{in}} - V_{\text{out}}) I_{\text{load}}$ by hand.
- **No current limit, thermal shutdown, or stability capacitors:** real 7805/AMS1117 parts limit current (typically $1$–$1.5\,\text{A}$) and shut down around $125$–$150\,^\circ\text{C}$; the solver never limits current, never oscillates without capacitors, and ignores capacitor ESR.
- **`Tl431Device` is a threshold switch, not a linear amplifier:** when $V_{\text{REF}} - V_A \ge 2.495\,\text{V}$, `K`–`A` snaps to **`0.5 Ω` (`2.0 S`)**; below $2.495\,\text{V}$, it stays **`1 MΩ` (`1e-6 S`)**. It works reliably as a sharp $2.495\,\text{V}$ comparator/crowbar trigger, **not** inside a smooth linear feedback divider.

## Measuring dropout directly on the grid

1. Wire a $9.0\,\text{V}$ DC source to `IN` of a `reg_7805`, ground `GND`, and connect a $100\,\Omega$ load from `OUT` to ground.
2. Voltmeter across `OUT` reads **$4.99\,\text{V}$** (the $0.2\,\Omega$ output impedance drops $49.9\,\text{mA} \times 0.2\,\Omega = 10\,\text{mV}$).
3. Step `IN` down to $6.0\,\text{V}$ (below $5.0 + 2.0 = 7.0\,\text{V}$). Because `IN` enters dropout, `OUT` collapses to $6.0 - 2.0 = 4.0\,\text{V}$ (reading **$3.99\,\text{V}$** under the $100\,\Omega$ load).
4. Swap to `reg_ams1117` set to $3.3\,\text{V}$ powered from $5.0\,\text{V}$: $5.0 > 3.3 + 1.1 = 4.4\,\text{V}$, so `OUT` holds steady at **$3.29\,\text{V}$**.

## Quantitative examples

### Load current through `reg_7805`

On a $9\,\text{V}$ input with a $100\,\Omega$ load ($R_{\text{out}} = 0.2\,\Omega$):

$$V_{\text{out}} = 5.0 \times \frac{100}{100 + 0.2} = 4.990\,\text{V} \qquad I_{\text{load}} = \frac{4.990}{100} = 49.9\,\text{mA}$$

### Thermal check on real silicon

Stepping $12\,\text{V}$ down to $5\,\text{V}$ at $0.50\,\text{A}$ with a real TO-220 7805:

$$P = (12 - 5) \times 0.50 = 3.50\,\text{W}$$

Without a heatsink, a bare TO-220 package ($\theta_{JA} \approx 50$–$65\,^\circ\text{C/W}$ typical) would attempt to rise $175$–$228\,^\circ\text{C}$ above room temperature—tripping thermal shutdown instantly. Mount it to a heatsink sized around $\theta_{SA} \le 10\,^\circ\text{C/W}$ to keep junction temperature safe.

### Picking between `78xx` and `AMS1117`

To generate $+3.3\,\text{V}$ from a regulated $+5.0\,\text{V}$ bus: a `78xx` needs $3.3 + 2.0 = 5.3\,\text{V}$ minimum and fails into dropout, whereas an `AMS1117` needs $3.3 + 1.1 = 4.4\,\text{V}$ minimum and keeps $0.6\,\text{V}$ of healthy margin.
