# Light-Emitting Diodes (LEDs)

> An LED is a direct-bandgap semiconductor diode built to turn electron–hole recombination energy directly into light instead of wasting all of it as lattice heat.

## Why some diodes glow and silicon does not

In ordinary silicon, the lowest conduction-band state and highest valence-band state sit at different crystal momenta, so an electron dropping back into a hole must shake the crystal lattice (emitting a phonon of heat) to conserve momentum. Compound semiconductors — gallium arsenide phosphide (`GaAsP`), aluminium indium gallium phosphide (`AlInGaP`), and indium gallium nitride (`InGaN`) — possess a **direct bandgap** where momentum matches naturally. When forward bias injects electrons from the n-region and holes from the p-region into the active junction, they recombine radiatively, shooting out a [[photon]] whose energy equals the semiconductor's [[bandgap]] $E_g$.

Photon wavelength follows Planck's relation (with $E_g$ converted to electron-volts):

$$\lambda = \frac{hc}{E_g} \approx \frac{1240\,\text{nm}\cdot\text{eV}}{E_g}$$

A narrow bandgap yields long infrared or red wavelengths and low forward voltage; a wide bandgap yields energetic blue, violet, or UV photons and requires higher forward voltage. White LEDs are almost never white chips — they pair a vivid blue `InGaN` die with a yellow yttrium-aluminium-garnet (`YAG:Ce`) phosphor coating that shifts part of the blue light into broad yellow-red wavelengths so the mixture appears white to human eyes.

## Typical colours, voltages, and packages

Plastic lens tints only diffuse light or help identify an unlit lamp; the semiconductor material sets both colour and forward drop:

$$\begin{array}{l|lll} \text{Colour} & \text{Semiconductor} & \text{Peak } \lambda & \text{Typical } V_F \text{ (at 20 mA)} \\ \hline \text{Infrared} & \text{GaAs / AlGaAs} & 850 - 940\,\text{nm} & 1.2 - 1.5\,\text{V} \\ \text{Red} & \text{AlGaAs / AlInGaP} & 625 - 660\,\text{nm} & 1.8 - 2.2\,\text{V} \\ \text{Amber / Yellow} & \text{AlInGaP} & 585 - 595\,\text{nm} & 2.0 - 2.2\,\text{V} \\ \text{True Green} & \text{InGaN} & 520 - 535\,\text{nm} & 2.8 - 3.4\,\text{V} \\ \text{Blue / White} & \text{InGaN (+ phosphor)} & 450 - 470\,\text{nm} & 2.9 - 3.5\,\text{V} \end{array}$$

Standard $3\,\text{mm}$ and $5\,\text{mm}$ radial dome packages identify polarity mechanically: the **longer lead** is the anode (`A`), while the **flattened rim** on the epoxy flange (and the larger cup-shaped anvil inside the clear lens) marks the cathode (`K`). SMD LEDs (`0603`, `0805`, `1206`, `2835`) print tiny green cathode ticks, notched corners, or T-arrows underneath. High-power lighting LEDs ($1\,\text{W}$–$100\,\text{W}$ COB arrays) mount the die onto an insulated metal slug that must be bolted to an aluminium heatsink.

## Why a resistor or constant-current driver is mandatory

Above its knee voltage, Shockley current rises exponentially — doubling slightly more than tenfold for every extra $100\,\text{mV}$ of voltage! Connecting an LED directly across a stiff voltage supply offers practically zero slope resistance to stop current from rocketing past destruction. For small indicator LEDs on a regulated DC rail, a simple series resistor sets the operating current safely:

$$R = \frac{V_s - V_F}{I_F} \qquad P_R = (V_s - V_F)\,I_F$$

Never place two naked LEDs directly in parallel behind one shared resistor. Minor manufacturing differences or slight warming drop one LED's $V_F$ marginally below its twin's, pulling most of the total current through the hotter LED until it fails or shifts brightness noticeably. Give every parallel string its own ballast resistor. In series strings, every LED carries the exact same current and their forward drops add ($V_{\text{total}} = \sum V_F$), so ensure the supply stays well above the sum.

## Dimming, AC behaviour, and reverse limits

Small indicator LEDs respond in nanoseconds, enabling crisp **pulse-width modulation (PWM)** dimming: switching full rated current ON and OFF at hundreds of hertz or kilohertz changes perceived brightness linearly with duty cycle while holding colour temperature steady (unlike lowering DC current, which slightly shifts hue). On low-frequency AC, an LED lights only on positive half-cycles and flashes visibly; ==standard LEDs tolerate only about $5\,\text{V}$ of reverse breakdown voltage==, so when driving an LED from AC higher than $5\,\text{V}_{\text{pk}}$, place a standard silicon diode (`1N4148` or `1N4007`) in anti-parallel across the LED to clamp reverse peaks to $-0.7\,\text{V}$.

## Failure modes, testing, and ESD care

Typical failures stem from missing series resistors (blowing the gold bond wire open instantly or blackening the phosphor/die), excessive reverse voltage (puncturing the fragile junction into a short or open), overheating high-power dies without heatsinking (slow lumen fade and yellowed silicone), and electrostatic discharge — blue/white `InGaN` chips are notably ESD-sensitive.

Test an LED out of circuit with a multimeter's diode mode; many handheld meters supply $2.5$–$3.2\,\text{V}$ on diode range, dimly illuminating red, yellow, and sometimes green/blue parts while displaying $V_F$ directly. If the meter cannot reach a blue LED's $3\,\text{V}$ turn-on, place a $1\,\text{k}\Omega$ resistor in series with a $5\,\text{V}$ bench supply and verify both polarity and glow safely.

## Exact LED model in this simulator

`NonlinearDevices.kt` builds `led` with `DiodeDevice(isSat = 1e-22, emissionN = n)`, where `n` defaults to `1.8` ($V_T = 25.85\,\text{mV}$). That gives $V_F \approx 2.04\,\text{V}$ at $1\,\text{mA}$ and $V_F \approx 2.14\,\text{V}$ at $10\,\text{mA}$. Raising the `Emission n` slider shifts the knee voltage upward (simulating green/blue drops electrically), though the part symbol does not emulate real spectral wavelength or thermal droop. Crucially, `Simulator.kt` actively burns an LED permanently open (`BLOWN`) if forward current exceeds **$40\,\text{mA}$** (or reverse voltage `vK - vA` exceeds **$6.0\,\text{V}$**) for $3\,\text{ms}$ — and blows it in just **$0.5\,\text{ms}$** if current surges past $80\,\text{mA}$.

## Bench experiment

Wire a $9\,\text{V}$ DC source, a $680\,\Omega$ resistor, an `led` pointing to ground, and a ground symbol. Measure CH1 on the anode: it settles near $2.14\,\text{V}$ while a series ammeter reads $(9.0 - 2.14)/680 \approx 10.1\,\text{mA}$. Raise the resistor tenfold to $6.8\,\text{k}\Omega$ and verify that current drops nearly tenfold (to $\approx 1.02\,\text{mA}$) while forward voltage barely nudges down to $\approx 2.04\,\text{V}$ — illustrating the steep exponential knee directly.
