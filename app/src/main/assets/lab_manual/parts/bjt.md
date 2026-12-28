# Bipolar Junction Transistors

> A three-terminal silicon device in which current entering a very thin base region controls a much larger current swept between collector and emitter. Covers NPN and PNP transistors on pins C, B, and E.

## Two back-to-back junctions that do not behave like two diodes

An NPN transistor consists of three doped silicon regions laid in sequence—a heavily doped **emitter** ($n^+$), a very thin and lightly doped **base** ($p$), and a larger, more lightly doped **collector** ($n$). On paper that looks like two opposing diodes sharing a middle terminal, yet joining two discrete 1N4148 diodes anode-to-anode never produces transistor action. The difference is geometry: the physical base layer in a real transistor is only a fraction of a micrometre to a few micrometres thick, far shorter than the distance an injected electron normally travels before recombining with a hole.

When the base–emitter junction is forward biased by roughly $0.6$–$0.7\,\text{V}$, the heavily doped emitter injects a dense flood of electrons into the base. Because the base is thin and lightly doped, the vast majority of those electrons diffuse straight across it without meeting a hole. The moment they reach the reverse-biased base–collector depletion region, its strong electric field sweeps them into the collector. Only a small fraction—roughly $1/\beta$ of the stream—recombines in the base, and the external base current exists solely to replenish those lost holes and keep the base–emitter junction forward biased. A **PNP** transistor operates by the exact mirror mechanism using holes injected from a $p^+$ emitter across a thin $n$-type base toward a more negative collector, so every voltage and current direction reverses.

## Packages, markings, and terminal identification

Small-signal general-purpose BJTs (such as the classic 2N3904/2N3906 or BC547/BC557 pairs) usually arrive in a black plastic **TO-92** package with one flat face and three inline leads, while medium-power parts occupy **TO-126** or **TO-220** packages with a metal mounting tab connected directly to the collector for heatsinking. Surface-mount equivalents typically use **SOT-23** or **SOT-223**. Pin order is *not* universal: a 2N3904 viewed with the flat face toward you and leads down reads E–B–C from left to right, whereas a BC547 reads C–B–E and a 2N2222A metal can places the emitter next to the package tab. Checking the datasheet or testing the two forward-biased diode drops with a multimeter in diode mode avoids wiring a part backwards.

On a schematic the arrow always sits on the emitter and points in the direction of conventional current when forward biased: **pointing out** for NPN ("not pointing in") and **pointing in** for PNP. In a circuit designator BJTs use the prefix `Q`.

## Ebers–Moll transport, current gain, and small-signal gain

In the forward-active region, where base–emitter is forward biased and base–collector is reverse biased, collector current rises exponentially with $V_{BE}$:

$$I_C = I_S\,e^{V_{BE}/V_T} \qquad I_B = \frac{I_C}{\beta} \qquad I_E = I_C + I_B$$

Here $I_S$ is the saturation current (scaling with emitter area and falling sharply with band gap), $V_T = kT/q \approx 25.85\,\text{mV}$ at $300\,\text{K}$, and $\beta$ (often written $h_{FE}$ on datasheets) is the dimensionless DC common-emitter current gain. Differentiating $I_C$ with respect to $V_{BE}$ gives the **transconductance** $g_m$, and differentiating $I_B$ gives the base small-signal input resistance $r_\pi$:

$$g_m = \frac{I_C}{V_T} \qquad r_\pi = \frac{\beta}{g_m}$$

Notice that $g_m$ depends directly on bias current, not on $\beta$. At $I_C = 2\,\text{mA}$ and $V_T = 25.85\,\text{mV}$, $g_m = 77.4\,\text{mS}$ and (with $\beta = 100$) $r_\pi = 1.29\,\text{k}\Omega$. Increasing collector current sharpens the slope of the exponential curve and lowers $r_\pi$ proportionally.

## Operating regions and switching vs. amplifying

A BJT behaves differently depending on the bias polarity of both junctions:

- **Cutoff** occurs when $V_{BE}$ is too low to turn on the base–emitter junction (near $0\,\text{V}$ or reverse biased). Essentially no current flows in any lead, so in a common-emitter circuit with pull-up resistor $R_C$ the collector floats to $V_{CC}$.
- **Forward active** puts the base–emitter junction forward biased and the base–collector junction reverse biased ($V_{CE} > V_{BE}$ safely). The transistor acts like a current-controlled current source ($I_C \approx \beta I_B$), which is the region required for linear amplification.
- **Saturation** happens when the external collector circuit cannot supply $\beta I_B$—for example, when $R_C$ pulls $V_C$ down until the base–collector junction becomes forward biased too. In saturation $I_C = \beta I_B$ breaks down completely: collector current is set by $(V_{CC} - V_{CE(\text{sat})})/R_C$ instead. Real silicon BJTs drop a typical $V_{CE(\text{sat})}$ of $0.1$–$0.3\,\text{V}$ depending on load current and base overdrive.

When driving a load as an **open/closed switch**, designers deliberately overdrive the base using a forced gain $\beta_{\text{forced}} \approx 10$ (even if the datasheet lists $h_{FE} = 100$ or more) so that cold temperatures and part-to-part gain spread cannot pull the switch out of saturation. At **AC**, a common-emitter amplifier biases $Q$ in the middle of the active region and injects a small signal onto the base; the resulting collector current variation across $R_C$ produces an **inverted** output voltage with magnitude $g_m R_C$ (or roughly $R_C / R_E$ when an unbypassed emitter resistor $R_E$ adds local negative feedback to stabilize gain against temperature and $\beta$ variation).

## Temperature drift, ratings, and how transistors fail

Because $V_{BE}$ drops by roughly $-2\,\text{mV/}^\circ\text{C}$ at constant current while $\beta$ rises with temperature, a fixed base resistor bias point drifts steadily toward saturation as a transistor warms up—creating **thermal runaway** in high-current stages unless an emitter resistor provides negative feedback. Every datasheet also bounds operation by $V_{CEO}$ (maximum collector–emitter voltage with base open), $I_{C(\max)}$, total package dissipation $P_D \approx V_{CE} I_C + V_{BE} I_B$, and reverse emitter–base breakdown $V_{EBO}$ (often only $5$–$7\,\text{V}$, because the heavily doped emitter makes that junction behave like a low-voltage Zener).

Common failures stem from omitting a base series resistor (dumping excessive current into the $V_{BE}$ junction and fusing its bond wire), exceeding $P_D$ without a heatsink (melting the die into a collector–emitter short), or driving an inductive relay coil without a flyback diode (the inductive voltage spike punches straight through $V_{CEO}$). A quick multimeter diode-mode test checks two separate forward drops (about $0.55$–$0.75\,\text{V}$ for silicon): B-to-E and B-to-C on NPN, E-to-B and C-to-B on PNP, with open readings in all other combinations including C-to-E in both directions.

## What this simulator models and what it leaves out

`BjtDevice` implements a simplified Ebers–Moll transport model on pins `0 = C`, `1 = B`, `2 = E` with thermal voltage $V_T = 0.02585\,\text{V}$, fixed $I_S = 10^{-13}\,\text{A}$, and default $\beta = 100$. Because the solver sets forward and reverse gain equal ($\beta_F = \beta_R$), a transistor wired with collector and emitter swapped behaves identically here—whereas a real part exhibits a much lower reverse $\beta$ (often $1$–$5$) and breaks down near $5$–$7\,\text{V}$. Junction conductances $g_m$ and $g_o$ are clamped at $50.0\,\text{S}$ for numerical stability. The model omits the Early effect (output conductance is flat in the active region), junction capacitances ($C_{be}$, $C_{bc}$, so there is no Miller roll-off or turn-off storage-time delay), temperature dependence, saturation voltage floor (simulated $V_{CE(\text{sat})}$ can fall well below $0.1\,\text{V}$), and voltage/power breakdown.

## Bench check inside the lab

1. Place a $10\,\text{V}$ DC source, wire $470\,\text{k}\Omega$ from $+10\,\text{V}$ to `B`, wire $2.2\,\text{k}\Omega$ from $+10\,\text{V}$ to `C`, and ground `E` and the source return.
2. Probe `C` with the voltmeter or CH1 at $2\,\text{V/div}$. Because $I_S = 10^{-13}\,\text{A}$ sets $V_{BE} \approx 0.613\,\text{V}$ near $2\,\text{mA}$, base current is $(10 - 0.613)/470\,\text{k}\Omega = 19.97\,\mu\text{A}$, collector current is $2.00\,\text{mA}$, and $V_C$ sits right near $5.61\,\text{V}$.
3. Reduce $R_B$ to $47\,\text{k}\Omega$. Base current climbs toward $199\,\mu\text{A}$, so $\beta I_B \approx 20\,\text{mA}$ easily exceeds the external limit $10/2.2\,\text{k}\Omega = 4.55\,\text{mA}$; the collector drops near $0\,\text{V}$ in deep saturation.

## Quantitative walkthroughs

### Bias point from fixed base current

With $I_B = 20\,\mu\text{A}$ and $\beta = 100$ in the active region:

$$I_C = 100 \times 20\,\mu\text{A} = 2.00\,\text{mA} \qquad I_E = I_C + I_B = 2.02\,\text{mA}$$

### Stabilized voltage-divider amplifier

Consider $V_{CC} = 12\,\text{V}$, $R_1 = 33\,\text{k}\Omega$ (to $V_{CC}$), $R_2 = 10\,\text{k}\Omega$ (to ground), $R_C = 2.2\,\text{k}\Omega$, $R_E = 1\,\text{k}\Omega$, and $\beta = 100$. Replacing the divider with its Thévenin equivalent gives $V_{TH} = 12 \times 10/(33 + 10) = 2.791\,\text{V}$ and $R_{TH} = (33 \times 10)/43 = 7.674\,\text{k}\Omega$. Taking $V_{BE} \approx 0.61\,\text{V}$:

$$I_B = \frac{V_{TH} - V_{BE}}{R_{TH} + (\beta + 1)R_E} = \frac{2.791 - 0.61}{7.674\,\text{k}\Omega + 101\,\text{k}\Omega} = 20.07\,\mu\text{A}$$

That fixes $I_C = 2.01\,\text{mA}$, $I_E = 2.03\,\text{mA}$, $V_E = 2.03\,\text{V}$, $V_C = 12 - (2.01\,\text{mA})(2.2\,\text{k}\Omega) = 7.59\,\text{V}$, and $V_{CE} = 5.56\,\text{V}$—comfortably in the active region. Because $(\beta+1)R_E = 101\,\text{k}\Omega$ dominates $R_{TH} = 7.67\,\text{k}\Omega$, doubling $\beta$ barely shifts $I_C$. With a bypass capacitor across $R_E$ the AC voltage gain approaches $-g_m R_C \approx -170$; leaving a $220\,\Omega$ emitter resistor unbypassed tames gain to $-g_m R_C / (1 + g_m R_E) \approx -9.45$.

### Saturated low-side driver

To switch a $20\,\text{mA}$ load from a $5\,\text{V}$ logic pin using forced gain $10$, supply $I_B = 2\,\text{mA}$. Assuming $V_{BE(\text{sat})} \approx 0.7\,\text{V}$:

$$R_B = \frac{5 - 0.7}{0.002} = 2.15\,\text{k}\Omega$$

The nearest standard E24 value is $2.2\,\text{k}\Omega$, giving $I_B = 1.95\,\text{mA}$ and dissipating $(4.3)^2/2200 = 8.4\,\text{mW}$ in the base resistor.
