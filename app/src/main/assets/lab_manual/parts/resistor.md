# Resistor

> A resistor is a two-terminal passive component that enforces a controlled ratio between voltage and current, shedding electrical power safely as heat.

## Drift, scattering, and why Ohm's law holds

Inside a metal or resistive film, valence electrons wander rapidly in random directions at thermal speeds even with zero voltage applied. Apply a potential difference $V$ across a bar of length $L$ and cross-section $A$ and a uniform electric field $E = V/L$ accelerates those free electrons along the bar. Within roughly a hundred-trillionth of a second each accelerated electron collides with a vibrating lattice atom or impurity, transferring its extra kinetic energy into atomic vibration (heat) before accelerating again. Averaged over trillions of collisions, the electrons advance at a slow steady [[drift velocity]] proportional to $E$. Because current scales with drift velocity and $E$ scales with $V$, current tracks voltage linearly as long as the material's temperature stays roughly constant:

$$V = IR$$

The geometry and intrinsic material property combine in the resistance formula:

$$R = \frac{\rho L}{A}$$

Doubling the path length doubles the number of scattering opportunities, doubling $R$. Doubling the cross-sectional area opens twice as many parallel lanes for charge carriers, halving $R$. Resistivity $\rho$ spans more than twenty orders of magnitude across nature — from silver ($\approx 1.6 \times 10^{-8}\,\Omega\cdot\text{m}$) through nichrome alloys ($\approx 1.1 \times 10^{-6}\,\Omega\cdot\text{m}$) to fused quartz ($> 10^{16}\,\Omega\cdot\text{m}$). Because resistors never store charge or magnetic flux inside an ideal bar, current entering pin 1 always equals current leaving pin 2; what drops across the part is the energy per coulomb carried by that current.

## Construction, materials, and package families

Manufacturers tailor resistive materials to balance precision, stability, noise, surge handling, and cost. **Carbon film** parts deposit a thin carbon layer on a ceramic rod and spiral-cut a groove with a laser or diamond wheel to stretch $L$ and dial in the exact value; they are inexpensive general-purpose resistors, typically $\pm 5\%$ tolerance with noticeable temperature drift (around $-250$ to $-500\,\text{ppm}/^\circ\text{C}$) and higher excess electrical noise. **Metal film** resistors replace carbon with a nickel-chromium alloy vacuum-sputtered onto ceramic, giving tight tolerances ($\pm 1\%$ or $\pm 0.1\%$), low temperature drift (typically $\pm 50$ or $\pm 15\,\text{ppm}/^\circ\text{C}$), and far quieter operation in audio and instrumentation amplifiers. **Wirewound** resistors wrap fine nichrome or manganin wire around a ceramic core and seal it in vitreous enamel or aluminum heatsinks; they handle watts to hundreds of watts and tight precision, though the coiled geometry introduces series inductance that spoils high-frequency response. **Thick-film chip** (SMD) resistors print a ruthenium-oxide glass paste onto an alumina wafer and laser-trim it; standard rectangular packages such as 0805 ($2.0 \times 1.25\,\text{mm}$, typically $0.125\,\text{W}$) and 1206 ($3.2 \times 1.6\,\text{mm}$, typically $0.25\,\text{W}$) dominate modern printed circuit boards. **Thin-film SMD** parts deliver superior precision and noise at higher cost.

## Decoding bands and printed digits

Axial through-hole resistors are too narrow for legible numbers, so standard EIA colour bands wrap around the ceramic body. Reading starts at the band grouped closest to one end and finishes at the wider-spaced tolerance band.

$$\begin{array}{l|cccccccccc} \text{Colour} & \text{Black} & \text{Brown} & \text{Red} & \text{Orange} & \text{Yellow} & \text{Green} & \text{Blue} & \text{Violet} & \text{Grey} & \text{White} \\ \hline \text{Digit} & 0 & 1 & 2 & 3 & 4 & 5 & 6 & 7 & 8 & 9 \end{array}$$

On a **four-band** (typically $\pm 5\%$ gold or $\pm 10\%$ silver) resistor, the first two bands are digits and the third adds that many zeros. Yellow–violet–red–gold decodes to $47 \times 10^2 = 4700\,\Omega = 4.7\,\text{k}\Omega \pm 5\%$, meaning the actual resistance can lie anywhere between $4465\,\Omega$ and $4935\,\Omega$. On a **five-band** precision metal-film part (often blue-bodied, $\pm 1\%$ brown or $\pm 0.5\%$ green), three digits precede the multiplier: brown–black–black–red–brown is $100 \times 10^2 = 10.0\,\text{k}\Omega \pm 1\%$. Silver and gold in the multiplier slot mean $\times 0.01$ and $\times 0.1$ respectively, letting values like $0.47\,\Omega$ and $4.7\,\Omega$ fit the code.

Surface-mount chips carry miniature alphanumeric markings. Three-digit codes like 103 mean $10 \times 10^3 = 10\,\text{k}\Omega$; 472 means $4.7\,\text{k}\Omega$; 4R7 uses R as the decimal point for $4.7\,\Omega$. Four-digit codes appear on $\pm 1\%$ chips: 1002 reads $100 \times 10^2 = 10.0\,\text{k}\Omega$. Standard values follow logarithmic [[E-series]] steps (E12 gives 12 values per decade for $\pm 10\%$ tolerance; E24 gives 24 for $\pm 5\%$; E96 gives 96 for $\pm 1\%$) so neighboring tolerances overlap cleanly without gaps.

## Ratings, derating, and temperature drift

Every resistor carries four quiet specifications that matter as much as its resistance. **Power rating** ($P_{\max}$, typically $0.125\,\text{W}$, $0.25\,\text{W}$, $0.5\,\text{W}$, $1\,\text{W}$, $5\,\text{W}$) is measured in still air at a specified ambient temperature — usually $70^\circ\text{C}$ for general-purpose film parts — and derates linearly to zero at the maximum surface temperature (typically $155^\circ\text{C}$). Good engineering practice runs a resistor at no more than half its rated power so it stays touchable and drifts minimally. Power dissipation follows:

$$P = VI = I^2R = \frac{V^2}{R}$$

**Maximum working voltage** limits electric stress across the spiral cut; a tiny $0.25\,\text{W}$ axial resistor is often limited to about $250\,\text{V}$ even though $P = V^2/R$ on a $1\,\text{M}\Omega$ part would stay tiny at $500\,\text{V}$. **Temperature coefficient** ($\alpha$ or TCR, in $\text{ppm}/^\circ\text{C}$) tells how resistance shifts as the body heats: $R(T) = R_0\,[1 + \alpha(T - T_0)]$. **Parasitic inductance and capacitance** matter above tens of megahertz, where an axial wirewound coil acts like an inductor and an SMD chip's parallel stray capacitance ($\sim 0.05$–$0.2\,\text{pF}$) bypasses gigahertz signals.

## Behaviour in networks and AC circuits

In series, one identical current marches through every part, so drops add and total resistance is $R_{\text{eq}} = R_1 + R_2 + \cdots$. In parallel, every resistor sees the same voltage and provides an extra current lane, so conductances add: $G_{\text{eq}} = G_1 + G_2 + \cdots$, pulling $R_{\text{eq}}$ strictly below the smallest branch. A two-resistor [[voltage divider]] delivers:

$$V_{\text{out}} = V_{\text{in}}\,\frac{R_2}{R_1 + R_2}$$

Connecting a load $R_L$ across $R_2$ puts $R_2 \parallel R_L$ in the bottom leg and drags $V_{\text{out}}$ downward. A practical rule of thumb keeps divider current at least ten times higher than the load current when a steady reference voltage is needed, or buffers the tap with an op-amp. On AC waveforms, ideal resistance never shifts phase: voltage and current rise and peak simultaneously. Power averaged over a full sine cycle uses the [[root-mean-square]] voltage $V_{\text{rms}} = V_{\text{pk}}/\sqrt{2}$, giving $P_{\text{avg}} = V_{\text{rms}}^2/R = V_{\text{pk}}^2/(2R)$.

## Variable and related resistive parts

Three specialised relatives share this manual family in the Virtual Lab. A **potentiometer** (potentiometer, pins T, W, B) places a sliding carbon or cermet wiper along a fixed track of total resistance $R$. the Virtual Lab normalised wiper parameter pos runs from $0.01$ to $0.99$, dividing the track into $R_{TW} = \text{pos}\cdot R$ and $R_{WB} = (1 - \text{pos})\cdot R$. With $V_{\text{in}}$ on T, B grounded, and nothing loading W, the wiper sits at $V_{\text{in}}(1 - \text{pos})$. Audio volume pots use logarithmic (audio-taper) tracks so equal shaft rotation feels like equal loudness steps to human ears; linear pots suit sensor calibration and dimmer setpoints.

An **NTC thermistor** (thermistor) drops exponentially in resistance as temperature rises because heat frees more charge carriers inside its sintered metal-oxide ceramic. the Virtual Lab evaluates:

$$R(T) = R_{25}\,e^{-0.035\,(T - 25)}$$

with $T$ in $^\circ\text{C}$ (so a $10\,\text{k}\Omega$ part at $25^\circ\text{C}$ reads about $24.0\,\text{k}\Omega$ at $0^\circ\text{C}$ and $4.17\,\text{k}\Omega$ at $50^\circ\text{C}$). Real NTC parts are better fitted with the Beta or Steinhart–Hart equation over wide temperature spans. A **photoresistor** (photoresistor, cadmium-sulphide LDR) is covered in full in the sensors chapter; the circuit calculation model models it as a linear blend from dark resistance down toward $200\,\Omega$ plus $2\%$ of rDark.

## Where resistors earn their place

Because current limiting, voltage sensing, and biasing are everywhere, resistors outnumber almost every other component on a PCB. A series resistor sets LED current safely; low-value shunt resistors ($0.01$–$1\,\Omega$, 4-wire Kelvin-connected when precision matters) turn current into a small measurable voltage for battery monitors and motor controllers; pull-up and pull-down resistors ($4.7\,\text{k}\Omega$–$100\,\text{k}\Omega$) stop floating digital inputs from drifting with ambient static; feedback pairs around an op-amp set precise gain; and high-value bleed resistors discharge large filter capacitors safely after power shuts down.

## Symbols, polarity, and handling

Two schematic symbols dominate worldwide: the zig-zag line (ANSI/IEEE, common in North America) and the plain rectangle (IEC, common in Europe and international standards). Both appear in this lab and can be toggled cleanly with the ANSI/IEC button. Fixed resistors are strictly non-polar — pins 1 and 2 swap with zero effect on behaviour. When soldering through-hole parts, leave a small bend radius off the end cap so thermal expansion never cracks the ceramic rod. Avoid touching a powered resistor to test if it is warm; a $0.25\,\text{W}$ part dissipating $0.4\,\text{W}$ easily exceeds $100^\circ\text{C}$ and blisters skin on contact.

## Failure modes, testing, and prevention

Most resistor failures begin with sustained thermal overload or a short high-voltage pulse. Carbon-film parts slowly drift high in value before turning brown, smelling acrid, and cracking open (OL on an ohmmeter); some metal-film parts arc across a spiral groove and fail open silently with no obvious scorch mark. Very rarely, a carbon-composition resistor damaged by severe over-voltage or moisture shorts internally or drops sharply in resistance. Mechanical vibration can snap an unsupported axial lead flush with the body.

To test a resistor on the bench, remove all power and discharge nearby capacitors first. Lift at least one lead out of the board — otherwise parallel paths through transistors, coils, or other resistors make the ohmmeter read falsely low. Keep fingers off both bare metal probe tips when checking high values ($> 100\,\text{k}\Omega$) because human skin adds roughly $100\,\text{k}\Omega$–$1\,\text{M}\Omega$ in parallel and drags the reading down. Compare against the band tolerance; OL indicates an open crack, and any value far outside tolerance warrants replacement with at least $2\times$ power margin and adequate voltage rating. ==Never clip a multimeter set to current mode across a resistor or voltage source; the meter shunt behaves like a short circuit and blows its internal fuse or damages the board.==

zero tolerance error, zero temperature drift, zero thermal noise, and zero stray inductance or capacitance. the Virtual Lab checks power dissipation every step: if $P$ exceeds pMax (default $0.5\,\text{W}$, though the UI warning flag lights strictly above $0.5\,\text{W}$) continuously for $3\,\text{ms}$ — or just $0.5\,\text{ms}$ if $P > 2.0\,\text{W}$ — the resistor **burns permanently open** (BLOWN, $10^{12}\,\Omega$) until reset. Real $0.25\,\text{W}$ and $0.125\,\text{W}$ resistors overheat and char well below $0.5\,\text{W}$, so choose component ratings against calculated heat, not the Virtual Lab default limit.

## Worked examples

Suppose you power a red LED ($V_F \approx 2.0\,\text{V}$ at $I_F = 10\,\text{mA}$) from a $9\,\text{V}$ battery. The series resistor must absorb $9.0 - 2.0 = 7.0\,\text{V}$ at $0.010\,\text{A}$, giving $R = 7.0/0.010 = 700\,\Omega$. The nearest lower E24 value is $680\,\Omega$, yielding $I_F = 7.0/680 \approx 10.3\,\text{mA}$ and power $P = 7.0 \times 0.0103 \approx 0.072\,\text{W}$, so a standard $0.25\,\text{W}$ resistor runs comfortably with more than $3\times$ headroom. Next check a loaded divider: two $1\,\text{k}\Omega$ resistors across $10\,\text{V}$ put $5.0\,\text{V}$ at the midpoint and draw $5.0\,\text{mA}$. Adding a $1\,\text{k}\Omega$ load from midpoint to ground puts two $1\,\text{k}\Omega$ legs in parallel ($500\,\Omega$), dropping the midpoint to $10 \times 500/(1000 + 500) = 3.33\,\text{V}$.

## Check yourself

1. Decode yellow–violet–red–gold. **Answer:** $47\times10^2=4.7\,\text{k}\Omega$ with $\pm5\%$ tolerance.
2. A $2\,\text{k}\Omega$ and $3\,\text{k}\Omega$ pair is connected in series across $10\,\text{V}$. Find the voltage across the $3\,\text{k}\Omega$ resistor. **Answer:** $V=10\times3/(2+3)=6\,\text{V}$.
