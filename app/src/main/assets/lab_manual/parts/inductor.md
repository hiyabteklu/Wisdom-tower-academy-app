# Inductors and Transformers

> An inductor opposes changes in electric current by storing kinetic-like energy inside a magnetic field; coupling two coils on a shared magnetic core turns that same phenomenon into a transformer.

## Magnetic flux, Faraday's law, and Lenz's opposition

Whenever charge moves through a conductor, a circular magnetic field wraps around the wire. Wind that wire into $N$ adjacent turns and every loop reinforces its neighbours, concentrating magnetic flux $\Phi$ inside the coil axis. The total flux linkage $\lambda = N\Phi$ rises linearly with current $i$ until the core material saturates:

$$\lambda = L i$$

The proportionality constant is inductance $L$, measured in henries ($\text{H}$). For a long solenoid of cross-sectional area $A$ ($\text{m}^2$) and magnetic path length $l$ ($\text{m}$), wrapped around a core of magnetic permeability $\mu = \mu_0 \mu_r$ ($\mu_0 = 4\pi \times 10^{-7}\,\text{H/m}$):

$$L = \frac{\mu N^2 A}{l}$$

Inductance grows with the *square* of turns because doubling $N$ both doubles the magnetic field strength and doubles the number of loops cut by that field. Whenever current shifts, Faraday's law demands an induced terminal voltage equal to the rate of flux change, and Lenz's law flips its sign so the induced current resists the change that provoked it:

$$v = \frac{d\lambda}{dt} = L \frac{di}{dt}$$

Because power flowing into the coil is $vi = L i\,di/dt$, integrating from zero current up to $I$ gives the energy held in the magnetic field (in joules):

$$W = \int_0^I L i\,di = \frac{1}{2} L I^2$$

The direct dual of the capacitor emerges immediately: ==an inductor's current cannot jump instantaneously.== Forcing $di/dt \to \infty$ by yanking open a switch carrying coil current forces a massive voltage spike across the switch contacts — the same mechanism that fires spark plugs in a petrol engine and destroys unprotected transistors driving relay coils.

## Cores, windings, and real-world packages

Coil geometry and core chemistry define where an inductor shines:

$$\begin{array}{l|lll} \text{Core} & \text{Frequency band} & \text{Loss mechanism} & \text{Typical applications} \\ \hline \text{Air / phenolic} & \text{MHz – GHz} & \text{Copper skin effect only} & \text{RF tuning, wireless antennas} \\ \text{Ferrite (MnZn/NiZn)} & 10\,\text{kHz} - 50\,\text{MHz} & \text{Core hysteresis + winding} & \text{Buck/boost SMPS, EMI chokes} \\ \text{Powdered iron} & 1\,\text{kHz} - 1\,\text{MHz} & \text{Distributed air gap prevents snap saturation} & \text{DC-bias filter chokes} \\ \text{Laminated silicon steel} & 50 - 400\,\text{Hz} & \text{Insulated sheets suppress eddy currents} & \text{Mains transformers, audio output} \end{array}$$

Every ferromagnetic core has a **saturation flux density** $B_{\text{sat}}$ (typically $0.3$–$0.5\,\text{T}$ for ferrites, $1.5$–$2.0\,\text{T}$ for silicon steel). Push current beyond the saturation current $I_{\text{sat}}$ and magnetic domains align completely; incremental permeability collapses toward $\mu_0$, inductance plunges abruptly, and current rockets upward limited only by wire resistance. Power inductors therefore specify both $I_{\text{rms}}$ (heating limit from copper $I^2 R_{\text{DCR}}$) and $I_{\text{sat}}$ (magnetic limit where inductance drops typically $10\%$–$30\%$). Axial colour-banded chokes mimic resistor bands read in microhenries (brown–black–brown = $100\,\mu\text{H}$), while radial drum coils and shielded SMD power inductors stamp codes like `4R7` ($4.7\,\mu\text{H}$) or `101` ($100\,\mu\text{H}$). Shielded cores wrap ferrite around the outside to keep stray magnetic fields from coupling into neighbouring traces.

## DC settling, RL transients, and AC reactance

Under steady DC, $di/dt = 0$, so an ideal coil drops zero volts and behaves like a solid wire; a real coil drops $I\cdot R_{\text{DCR}}$. When a step voltage $V$ switches onto a resistor $R$ and inductor $L$ in series, KVL gives $V = iR + L\,di/dt$, producing:

$$i(t) = \frac{V}{R}\left(1 - e^{-t/\tau}\right) \qquad v_L(t) = V e^{-t/\tau} \qquad \tau = \frac{L}{R}$$

Note the contrast with RC circuits: larger resistance *shortens* $\tau = L/R$ because the resistor dissipates magnetic energy faster. At $t = 0^+$, current stays zero and the full supply voltage sits across $L$; after $5\tau$, current approaches $V/R$ and coil voltage sinks near zero.

On a sine wave of frequency $f$, current **lags** voltage by $90^\circ$ and the opposition is inductive [[reactance]]:

$$X_L = 2\pi f L$$

Unlike a capacitor, reactance climbs steadily with frequency — low resistance to DC, high impedance to ripple and RF noise. Real inductors deviate from ideal behaviour because adjacent turns form **inter-winding capacitance**, turning the coil into a parallel resonant tank above its self-resonant frequency (SRF).

When two uncoupled coils share no magnetic field, they combine identically to resistors: $L_{\text{series}} = L_1 + L_2$ and $1/L_{\text{parallel}} = 1/L_1 + 1/L_2$. Coupled coils add or subtract mutual inductance $\pm 2M$ depending on winding dot polarity.

## Transformers and centre-tapped windings

Wind a primary coil ($N_p$ turns) and secondary coil ($N_s$ turns) on the same magnetic core and shared changing flux links both. With turns ratio $n = N_s/N_p$, an ideal lossless transformer transforms voltage upward, current downward, and impedance by $n^2$:

$$\frac{v_s}{v_p} = n \qquad \frac{i_p}{i_s} = n \qquad Z_{\text{reflected}} = \frac{Z_L}{n^2}$$

A mains step-down transformer ($n < 1$) turns $230\,\text{V}_{\text{rms}}$ wall power into safe low-voltage AC while galvanically isolating the secondary from mains earth. The **centre-tapped transformer** (`transformer_ct`, pins `P+`, `P-`, `S+`, `CT`, `S-`) splits the secondary symmetrically around a middle tap `CT`, supplying two equal opposite-phase voltages ideal for two-diode full-wave rectifiers or split $\pm V$ rails. Always check dot markings when phasing parallel or series windings; connecting two secondary halves out of phase cancels the voltage or creates a dead short.

## Handling, safety, and failure modes

Inductors are mechanically tougher than semiconductors, yet two hazards bite regularly. First, interrupting current through an un-snubbed relay coil, solenoid, or motor produces a flyback spike $L\,di/dt$ reaching tens or hundreds of volts in microseconds — enough to punch through MOSFET gates or arc switch contacts. Place a reverse-biased [[flyback diode]] (or RC snubber on AC coils) across the coil so current circulates safely when power cuts. Second, mains transformers carry lethal primary voltage and heavy energy; never probe primary terminals without isolation safety rating, and always fuse the primary side.

Typical failures include shorted enamel turns (causing severe overheating, hum, and blown primary fuses), open hairline breaks at terminal lugs (`OL` on an ohmmeter), and cracked ferrite cores from mechanical drops (raising reluctance and cutting inductance sharply). Test a suspect coil out of circuit with an ohmmeter first to check winding continuity against expected DCR, then with an LCR meter at its working frequency to catch shorted turns that drop $L$ dramatically even though DC resistance looks nearly normal.

## How the simulator models coils and transformers

`InductorDevice` in `PassiveDevices.kt` adds an explicit branch-current unknown to the MNA matrix for crisp stability and models `rs` (series winding resistance, defaulting to $0\,\Omega$ in `PartCatalog`). Core saturation, eddy/hysteresis losses, inter-winding capacitance, and current heating limits are not simulated. ==Putting an ideal inductor (`rs = 0`) straight across a DC voltage source causes current to ramp upward forever with no limit.==

`TransformerDevice` (`AnalogExtraDevices.kt`) stamps the exact ideal algebraic constraint $v_s = n v_p$, $i_p = -n i_s$ (with `CenterTapTransformerDevice` built from two half-ratio `TransformerDevice`s). ==Because that algebraic stamp does not depend on $d\Phi/dt$, the simulated transformer passes steady DC straight through — unlike any real magnetic transformer, which only couples changing flux and would saturate or blow a fuse on DC.== Always tie both primary and secondary sides to a valid ground reference path in the simulator (or through high-value return resistors if testing floating isolation).

## Bench walkthrough

Connect a $5\,\text{V}$ DC source, a $100\,\Omega$ resistor, and a $100\,\text{mH}$ inductor (`rs = 0`) to ground ($\tau = L/R = 1.0\,\text{ms}$). Probe the node between $R$ and $L$ with CH1 at $1\,\text{V/div}$ and $500\,\mu\text{s/div}$ ($5\tau$ full screen). Press Reset, then Run: voltage starts at $5.0\,\text{V}$, drops to $5e^{-1} \approx 1.84\,\text{V}$ at $1\,\text{ms}$ (two divisions across), and settles near $0\,\text{V}$ while a series ammeter climbs toward $50\,\text{mA}$.
