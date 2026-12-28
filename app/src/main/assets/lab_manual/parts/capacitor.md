# Capacitors

> A capacitor stores separated electric charge across an insulating gap, turning a pair of conductors into a reservoir that resists sudden jumps in voltage while welcoming changing currents.

## Energy held in an electric field

Place two conductive plates close together separated by a thin insulator — the [[dielectric]] — and connect a battery across them. Electrons leave one plate and accumulate on the other; none can leap directly through the gap, so the first plate sits at $+q$ and the second at $-q$. Inside the dielectric, bound dipoles stretch slightly under the resulting electric field $E = v/d$, weakening the internal field and allowing more charge to be packed onto the plates for each volt applied. That scaling factor is the capacitance $C$, measured in farads ($\text{F}$):

$$C = \frac{\varepsilon A}{d}$$

Here $A$ is the overlapping plate area ($\text{m}^2$), $d$ is the gap thickness ($\text{m}$), and $\varepsilon = \varepsilon_0 \varepsilon_r$ is the dielectric permittivity ($\varepsilon_0 \approx 8.854 \times 10^{-12}\,\text{F/m}$). Expanding plate area or shrinking gap thickness lifts capacitance; introducing a high-$\varepsilon_r$ ceramic boosts it by thousands of times in the same footprint.

Because $q = C v$, moving charge onto the plates produces a current proportional to the *slope* of voltage in time:

$$i = \frac{dq}{dt} = C \frac{dv}{dt}$$

Every new bit of charge pushed onto the positive plate fights the repulsion of the charge already waiting there. Pushing an increment $dq$ across voltage $v$ costs work $dW = v\,dq = C v\,dv$; integrating from $0$ up to $V$ yields the stored electrostatic energy in joules:

$$W = \int_0^V C v\,dv = \frac{1}{2} C V^2$$

Notice the consequence: ==changing a capacitor's voltage instantaneously would require $dv/dt = \infty$, demanding infinite current.== In any physical circuit with finite resistance, capacitor voltage is always continuous across a switching event.

## Dielectrics, packages, and why types differ

No single dielectric wins on size, precision, voltage rating, and cost simultaneously, so engineers pick from distinct construction families:

$$\begin{array}{l|llll} \text{Family} & \text{Dielectric} & \text{Typical range} & \text{Polarity} & \text{Best trait} \\ \hline \text{MLCC ceramic} & \text{NP0/C0G, X7R, Y5V} & 1\,\text{pF} - 47\,\mu\text{F} & \text{Non-polar} & \text{Tiny ESL/ESR, fast decoupling} \\ \text{Film} & \text{PET, PP, PPS} & 1\,\text{nF} - 10\,\mu\text{F} & \text{Non-polar} & \text{Low loss, stable audio/timing} \\ \text{Al electrolytic} & \text{Al}_2\text{O}_3\text{ + wet electrolyte} & 1\,\mu\text{F} - 100\,\text{mF} & \text{Polarised} & \text{Huge } C\cdot V \text{ per dollar} \\ \text{Tantalum} & \text{Ta}_2\text{O}_5\text{ solid} & 0.1\,\mu\text{F} - 1000\,\mu\text{F} & \text{Polarised} & \text{Compact bulk, stable over } T \end{array}$$

**Class 1 ceramics (C0G/NP0)** barely shift capacitance with temperature or applied DC bias and suit oscillators and RF filters; **Class 2 ceramics (X7R, X5R)** cram far more microfarads into miniature 0603/0805 SMD chips, at the cost of losing a large slice of their marked capacitance when biased near their rated voltage. **Polypropylene (PP) film** capacitors boast ultra-low dielectric absorption and tight stability for precision integrators, crossovers, and motor-run duties. **Aluminium electrolytics** etch microscopic tunnels into foil sheets to multiply surface area and grow an atomically thin anodic oxide film ($\text{Al}_2\text{O}_3$); the liquid or gel electrolyte acts as the second plate. Because that oxide stays intact only when the anode is positive relative to the cathode, reversing an electrolytic destroys the insulator, generates hydrogen gas, and can vent or burst the metal can violently.

## Markings, leads, and identifying polarity

Small disc or chip ceramics omit polarity stripes because either lead can sit higher. Three-digit codes on ceramic discs read in picofarads: 104 means $10 \times 10^4\,\text{pF} = 100\,\text{nF} = 0.1\,\mu\text{F}$; 471 means $470\,\text{pF}$; 220 means $22\,\text{pF}$. Film capacitors print full values with letter tolerances (J = $\pm 5\%$, K = $\pm 10\%$, M = $\pm 20\%$), e.g. 100nK 250V. Axial and radial aluminium electrolytics print capacitance and maximum working voltage plainly on the sleeve alongside a thick stripe — usually white, grey, or black with minus signs — running down the **negative** lead; on a brand-new uncut part the negative lead is also shorter. Solid **tantalum** capacitors reverse that habit: the bar on the body marks the **positive** anode, a classic trap during assembly.

## Combining parts, transients, and AC reactance

Wiring capacitors in parallel places their plate areas side by side, so capacitances add: $C_{\text{eq}} = C_1 + C_2$. Placing them in series increases the effective dielectric thickness while forcing the same charge $q$ onto each plate, so reciprocals add just like parallel resistors: $1/C_{\text{eq}} = 1/C_1 + 1/C_2$. Note that two equal capacitors in series halve the capacitance and ideally double the combined voltage span only when balancing resistors equalise leakage currents.

At steady DC, after all charge has settled, $dv/dt = 0$ and the capacitor behaves as an open circuit. During a switch-on transient charging through a resistor $R$ from a step voltage $V$, KVL demands $V = iR + v = RC\,dv/dt + v$, solving to:

$$v(t) = V\left(1 - e^{-t/\tau}\right) \qquad i(t) = \frac{V}{R} e^{-t/\tau} \qquad \tau = RC$$

The [[time constant]] $\tau = RC$ (in seconds) marks the point where voltage reaches $63.2\%$ of its final value; by $5\tau$ it passes $99.3\%$. Discharging an initially charged capacitor $V_0$ through $R$ decays symmetrically as $v(t) = V_0 e^{-t/\tau}$.

For a sinusoidal voltage $v(t) = V_{\text{pk}}\sin(2\pi f t)$, differentiating yields $i(t) = 2\pi f C V_{\text{pk}}\cos(2\pi f t)$, so current **leads** voltage by $90^\circ$ and its magnitude follows capacitive [[reactance]]:

$$X_C = \frac{1}{2\pi f C}$$

At $1\,\text{kHz}$, a $1\,\mu\text{F}$ capacitor presents $X_C \approx 159\,\Omega$; at $1\,\text{MHz}$, only $0.159\,\Omega$, which explains why decoupling capacitors act like virtual short circuits to switching noise while blocking DC power rails from ground. Because voltage and current are orthogonal, an ideal capacitor absorbs zero average real power — it borrows energy for half a cycle and hands it straight back.

## Real-world parasitics and ratings

Every physical capacitor carries a tiny **equivalent series resistance (ESR)** from leads, foils, and electrolyte; a tiny **equivalent series inductance (ESL)** from package loops; and a finite **leakage current** through the imperfect dielectric. Above its [[self-resonant frequency]] $f_{\text{SRF}} = 1/(2\pi\sqrt{L_{\text{ESL}}C})$, a capacitor stops acting capacitive and behaves like an inductor. In switching power supplies, high ripple current through a poor-ESR electrolytic turns $I_{\text{rms}}^2\cdot\text{ESR}$ directly into internal heat, shortening lifetime sharply — a widely used rule (Arrhenius behaviour) notes that electrolytic life roughly halves for every $10^\circ\text{C}$ rise above ambient, so choosing $105^\circ\text{C}$-rated parts with generous voltage headroom (typically $1.5\times$ to $2\times$ the operating DC rail) pays off dramatically.

## How capacitors fail and how to stay safe

The most common failure on aging boards is an electrolytic drying out: its electrolyte slowly evaporates through the rubber bung, driving ESR sky-high and dropping capacitance until power rails ripple, monitors refuse to start, or switching supplies squeal. Visually, the top cross-scored vent domes outward or leaks brownish crust. Over-voltage or reverse-polarity surges puncture the dielectric, turning a film, ceramic, or tantalum capacitor into a dead short — often cracking an MLCC visibly or igniting a tantalum bead.

==Always discharge high-voltage or large bulk filter capacitors through a power resistor (not a screwdriver blade) before touching a board or attaching an ohmmeter.== A $470\,\mu\text{F}$ capacitor charged to $400\,\text{V}$ holds $\frac{1}{2}(470\times 10^{-6})(400)^2 = 37.6\,\text{J}$ — lethal shock territory and enough to weld metal tips together. To test a removed capacitor on the bench, use a meter's capacitance mode or an LCR/ESR tester; a basic resistance range only hints at health (a good electrolytic climbs smoothly from low ohms toward OL, whereas a shorted part stays near $0\,\Omega$).

## Using a capacitor in the Virtual Lab

In the Virtual Lab, the capacitor is idealised: equivalent series resistance, lead inductance, leakage current, dielectric absorption and ceramic voltage derating are not represented. A real electrolytic capacitor must be connected with the correct polarity. Excess reverse voltage can damage it, and a capacitor can retain a dangerous charge after the supply is disconnected. Discharge it safely before handling or measuring a real circuit.

## What a real capacitor adds

The Virtual Lab idealises the capacitor and does not reproduce every real-world loss. A physical part has equivalent series resistance, lead inductance and leakage. Electrolytic capacitors must be connected with the correct polarity, and a capacitor can retain charge after the supply is removed. Discharge it safely before handling or measuring a real circuit.

## Bench experiment

Wire a $5\,\text{V}$ DC source in series with a $1\,\text{k}\Omega$ resistor and a $100\,\mu\text{F}$ capacitor to ground ($\tau = 100\,\text{ms}$). Attach CH1 of the oscilloscope to the RC junction, set $1\,\text{V/div}$ and $50\,\text{ms/div}$ ($10$ divisions $= 0.5\,\text{s} = 5\tau$), press Reset, then Run. The voltage rises from $0\,\text{V}$, crosses $5(1 - e^{-1}) \approx 3.16\,\text{V}$ at $100\,\text{ms}$ (two divisions right), and settles above $4.96\,\text{V}$ at the right edge of the screen.

## Check yourself

1. A $100\,\mu\text{F}$ capacitor is charged to $10\,\text{V}$. Find its charge. **Answer:** $Q=CV=100\times10^{-6}\times10=1.0\,\text{mC}$.
2. A $10\,\text{k}\Omega$ resistor charges a $100\,\mu\text{F}$ capacitor. Find the time constant. **Answer:** $\tau=RC=1.0\,\text{s}$.
