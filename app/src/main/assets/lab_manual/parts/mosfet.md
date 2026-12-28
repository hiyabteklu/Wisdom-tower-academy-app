# MOSFETs

> An insulated-gate field-effect transistor whose vertical electric field creates or pinches off a conducting semiconductor channel between drain and source. Covers enhancement-mode NMOS and PMOS devices on pins D, G, and S.

## A voltage-controlled channel beneath an insulating glass wall

Unlike a bipolar transistor, where current must physically cross the control terminal, a **Metal-Oxide-Semiconductor Field-Effect Transistor** isolates its gate behind an ultra-thin layer of silicon dioxide ($\text{SiO}_2$)—typically nanometres thick in integrated circuits and tens of nanometres in discrete power parts. Metal or heavily doped polysilicon on top, oxide in the middle, and doped silicon beneath form a parallel-plate capacitor.

In an **enhancement-mode NMOS**, two $n^+$ pockets (source and drain) sit inside a $p$-type silicon body. With $V_{GS} = 0\,\text{V}$, source and drain are separated by back-to-back $p$–$n$ junctions and no channel current flows. Raising the gate voltage positively above the source repels holes from the surface beneath the oxide and attracts mobile electrons. Once $V_{GS}$ crosses the **threshold voltage** $V_{th}$, enough electrons accumulate to invert the surface locally into an $n$-type [[channel]], linking source to drain. A **PMOS** reverses every doping type and polarity: negative $V_{GS}$ (gate pulled below source) attracts holes into a $p$-type channel.

Because the oxide is an electrical insulator, ==steady DC gate current is essentially zero==. Power is drawn from the gate driver only while charging and discharging the gate's capacitance during switching transitions.

## From triode resistance to constant-current saturation

Write the overdrive voltage as $V_{ov} = V_{GS} - V_{th}$ (using magnitudes $|V_{GS}| - |V_{th}|$ for PMOS). When $V_{ov} \le 0$, the channel does not exist and the device is in **cutoff** ($I_D = 0$).

Once $V_{ov} > 0$, increasing drain-to-source voltage $V_{DS}$ initially pushes current proportionally through the uniform resistive channel—the **triode** (also called *linear* or *ohmic*) region, valid for $V_{DS} < V_{ov}$:

$$I_D = k_p\!\left(V_{ov}V_{DS} - \tfrac{1}{2}V_{DS}^2\right)$$

As $V_{DS}$ approaches $V_{ov}$, the voltage difference between gate and channel shrinks to $V_{th}$ at the drain end, **pinching off** the channel there. Beyond $V_{DS} \ge V_{ov}$ the transistor enters **saturation** (the opposite naming convention from BJTs—here saturation means *current* saturates, making it the linear amplifier region):

$$I_D = \tfrac{1}{2}k_p V_{ov}^2\,(1 + \lambda V_{DS})$$

Here $k_p = \mu C_{ox}(W/L)$ has units of $\text{A/V}^2$ and combines carrier mobility, oxide capacitance per unit area, and channel width-to-length ratio. The small parameter $\lambda$ ($\text{V}^{-1}$) models **channel-length modulation**: higher $V_{DS}$ widens the drain depletion region and slightly shortens the effective channel, tilting the flat current curve slightly upward with output resistance $r_o \approx 1/(\lambda I_{D0})$. In saturation, the small-signal transconductance is

$$g_m = \frac{\partial I_D}{\partial V_{GS}} = k_p V_{ov}(1 + \lambda V_{DS}) \approx k_p V_{ov}$$

Notice that for a given current, MOSFET transconductance grows only as $\sqrt{I_D}$—much gentler than a BJT's exponential $I_C/V_T$—which makes MOSFET amplifiers naturally more linear over wider input swings while needing larger $V_{GS}$ headroom.

## Discrete structures, body diodes, and ESD sensitivity

Low-power signal MOSFETs (such as the 2N7000 in TO-92 or BSS138 in SOT-23) build the channel laterally across the silicon surface. Power MOSFETs (IRFZ44N, IRLZ44N, AOD4184 in TO-220 or DPAK) use vertical trench structures packing thousands of parallel micro-cells to achieve milliohm on-resistance ($R_{DS(\text{on})}$) at tens of amperes. In standard three-pin discrete parts the silicon body is shorted internally to the source, which creates a parasitic **$p$–$n$ [[body diode]]** directly from source to drain (NMOS) or drain to source (PMOS). That diode blocks normal load voltage when the switch is off, conducts if drain-to-source voltage reverses, and provides freewheeling conduction in half-bridge motor drives.

When choosing a real MOSFET as a switch, datasheet $V_{th}$ is *not* the turn-on gate voltage—it is usually tested at $I_D = 250\,\mu\text{A}$ where the channel is barely conducting. Always check the $V_{GS}$ specified for **$R_{DS(\text{on})}$** (for example, $10\,\text{V}$ on standard parts like IRFZ44N versus $4.5\,\text{V}$ or $2.5\,\text{V}$ on *logic-level* parts like IRLZ44N). Also check total gate charge $Q_g$ (which sets switching loss and driver current), maximum drain voltage $V_{DSS}$, and pulse/continuous current ratings.

The biggest physical hazard during handling is **electrostatic discharge (ESD)**. The gate oxide breaks down permanently near $20$–$100\,\text{V}$ depending on thickness, and because gate resistance is $10^{12}\,\Omega$ or higher, even brushing a pin across a charged wrist or plastic bag can punch a microscopic pinhole straight through the oxide, leaving the part permanently shorted or leaky. Grounded wrist straps and protective conductive foam prevent it.

## Switching circuits, common-source gain, and floating gates

An NMOS works best as a **low-side switch** (source grounded, load between $+V$ and drain) because $V_{GS}$ stays cleanly referenced to ground. A PMOS works best as a **high-side switch** (source at $+V$, load between drain and ground), turning on when its gate is pulled well below $+V$. Always include a pull-down resistor (typically $10\,\text{k}\Omega$–$100\,\text{k}\Omega$) on an NMOS gate or a pull-up on a PMOS gate driven by a microcontroller: during reset, a floating gate holds whatever charge drifts onto it and can leave the transistor half-on, dissipating heavy $V_{DS} I_D$ heat.

In high-speed switching, add a small series gate resistor ($10\,\Omega$–$100\,\Omega$) to damp ringing between the gate capacitance and trace inductance. As a **common-source amplifier** biased in saturation, a small gate signal $v_{gs}$ drives drain current variation $g_m v_{gs}$ through $R_D$, giving an inverted gain of $-g_m (R_D \parallel r_o)$.

## Failures and quick bench tests

MOSFETs most commonly fail as a drain-to-source short from over-voltage avalanching or thermal runaway, or as a gate-to-source short/leakage from ESD or over-driving $V_{GS}$ past its typical $\pm 20\,\text{V}$ limit. Out of circuit, a multimeter in diode mode checks the intrinsic body diode (around $0.4$–$0.7\,\text{V}$ from S to D on NMOS, open D to S when the gate is discharged). Touching the red probe briefly to the gate charges $C_{gs}$, latching the channel open so D-to-S suddenly reads near $0\,\text{V}$; shorting G to S turns it off again.

## How the Virtual Lab simplifies real silicon


- **No gate capacitance ($C_{gs}$, $C_{gd}$):** transitions happen instantaneously with zero Miller plateau or driver current spikes.
- **No body diode:** reverse current does not flow from source to drain in an NMOS.
- **No subthreshold leakage:** below $V_{th}$, $I_D$ is strictly zero.
- **No thermal, $R_{DS(\text{on})}$, or breakdown limits:** driving excessive voltage or current never damages the simulated device.

## Measuring transfer behavior in the lab

1. Connect a $10\,\text{V}$ supply through $R_D = 470\,\Omega$ to the drain D of an NMOS, and ground the source S.
2. Drive gate G from a second DC source set to $2.5\,\text{V}$.
3. Read the drain node on CH1 ($2\,\text{V/div}$) or a voltmeter: it settles near $5.06\,\text{V}$, showing $I_D = (10 - 5.06)/470 \approx 10.5\,\text{mA}$.
4. Lower the gate source to $1.0\,\text{V}$ (below $V_{th} = 1.5\,\text{V}$). The drain snaps all the way up to $10\,\text{V}$.

## Worked problems

### Saturation current ignoring channel-length modulation

With defaults $k_p = 0.02\,\text{A/V}^2$, $V_{th} = 1.5\,\text{V}$, and $V_{GS} = 2.5\,\text{V}$ ($V_{ov} = 1.0\,\text{V}$):

$$I_D = \tfrac{1}{2}(0.02)(1.0)^2 = 10.0\,\text{mA} \qquad g_m = k_p V_{ov} = 20.0\,\text{mS}$$

### Operating point with $\lambda = 0.01\,\text{V}^{-1}$

Now connect $V_{DD} = 10\,\text{V}$ through $R_D = 470\,\Omega$. Assuming saturation, $I_D = 0.01\,(1 + 0.01 V_D)$:

$$V_D = 10 - 470 \times 0.01\,(1 + 0.01 V_D) = 5.3 - 0.047 V_D \implies V_D = \frac{5.3}{1.047} = 5.062\,\text{V}$$

Because $V_{DS} = 5.062\,\text{V} \ge V_{ov} = 1.0\,\text{V}$, saturation is confirmed, and $I_D = (10 - 5.062)/470 = 10.51\,\text{mA}$. Output resistance is $r_o \approx 1/(0.01 \times 0.01) = 10\,\text{k}\Omega$.

### Low-side switch in triode

Drive a $1\,\text{k}\Omega$ load on $V_{DD} = 10\,\text{V}$ with $V_{GS} = 5.0\,\text{V}$ ($V_{ov} = 3.5\,\text{V}$). Setting load current equal to the triode equation yields:

$$\frac{10 - V_{DS}}{1000} = 0.02\!\left(3.5 V_{DS} - \tfrac{1}{2}V_{DS}^2\right) \implies 10 V_{DS}^2 - 71 V_{DS} + 10 = 0$$

Taking the physical root below $V_{ov}$:

$$V_{DS} = \frac{71 - \sqrt{71^2 - 400}}{20} = \frac{71 - 68.125}{20} = 0.144\,\text{V} \qquad I_D = 9.86\,\text{mA}$$

The effective switch resistance is $R_{DS(\text{on})} = 0.144/0.00986 = 14.6\,\Omega$ (closely matching the small-$V_{DS}$ estimate $1/(k_p V_{ov}) = 14.3\,\Omega$), dissipating $1.42\,\text{mW}$. By contrast, a real power MOSFET passing $5\,\text{A}$ through $R_{DS(\text{on})} = 30\,\text{m}\Omega$ dissipates $I^2 R = 5^2 \times 0.03 = 0.75\,\text{W}$.

## Check yourself

1. An enhancement NMOS has threshold voltage $V_{th}=2\,\text{V}$. Is a gate-source voltage of $1\,\text{V}$ sufficient to form its channel? **Answer:** No. It is below threshold, so the device is in cutoff in the basic model.
2. Why is the MOSFET gate described as insulated? **Answer:** A thin oxide separates the gate from the channel, so steady-state gate current is very small, although the gate capacitances still need charging during switching.
