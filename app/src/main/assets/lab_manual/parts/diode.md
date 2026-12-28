# Silicon Diodes, Schottky Diodes, and Bridge Rectifiers

> A diode acts as a one-way valve for electric charge, letting current surge forward once a small voltage barrier is cleared while blocking reverse flow up to its breakdown limit.

## Forming the depletion barrier

Take a pure single crystal of silicon and dope one half with trivalent atoms such as boron (creating [[p-type]] regions rich in mobile positive vacancies called holes) and the other half with pentavalent atoms such as phosphorus (creating [[n-type]] regions rich in mobile conduction electrons). Along the atomic boundary — the [[PN junction]] — electrons diffuse spontaneously across into the p-side and recombine with holes, while holes diffuse into the n-side. Each departing electron leaves behind a fixed positively charged donor ion; each departing hole exposes a fixed negatively charged acceptor ion. Those uncovered ions set up a built-in electric field pointing from n to p that halts further diffusion, leaving a narrow carrier-free slab called the [[depletion region]].

Raising the anode (`A`, p-side) positive relative to the cathode (`K`, n-side) fights the built-in field and shrinks the depletion barrier exponentially, opening the floodgates to forward current. Reversing the polarity reinforces the built-in field, widens the carrier-free zone, and leaves only a minuscule thermal leakage current ($I_S$, typically nanoamperes or picoamperes at room temperature in silicon).

## Shockley's equation and device contrast

Across several decades of forward current, ideal PN junctions obey the [[Shockley diode equation]]:

$$i = I_S\left(e^{v / (n V_T)} - 1\right)$$

Here $V_T = kT/q \approx 25.85\,\text{mV}$ at $300\,\text{K}$ ($k$ is Boltzmann's constant, $q$ the elementary charge), $n$ is the ideality/emission factor ($1$ for pure diffusion, approaching $2$ when recombination dominates), and $I_S$ scales with junction area and material barrier height. Inverting for forward drop at $i \gg I_S$ yields $v \approx n V_T \ln(i/I_S)$, showing why diode voltage climbs only about $60\,\text{mV}$ (for $n=1$) every time current jumps tenfold.

A **Schottky diode** (`schottky`) swaps the p-type silicon for a metal film (such as platinum, titanium, or aluminium) deposited directly onto n-type silicon. Current travels purely by majority electrons crossing the Schottky barrier without minority-carrier storage, giving two huge practical rewards: a much lower forward voltage drop (typically $0.2$–$0.4\,\text{V}$ instead of $0.65$–$0.75\,\text{V}$) and virtually instant turn-off recovery with zero reverse-recovery current spike. The trade-off is higher reverse leakage current (microamperes to milliamperes when hot) and lower typical reverse-voltage ratings ($20$–$100\,\text{V}$).

A **bridge rectifier** (`diode_bridge`, pins `AC1`, `+`, `AC2`, `-`) houses four matched rectifier diodes wired in a diamond so both positive and negative AC half-cycles steer current through the load in the same direction. Two diodes always conduct in series per half-cycle, subtracting two forward drops from the input peak while doubling ripple frequency to $2f$.

## Packages, stripes, and pin identification

Through-hole general-purpose rectifiers (like the classic $1\,\text{A}$, $1000\,\text{V}$ `1N4007`) and fast signal diodes (like `1N4148` in glass `DO-35`) wrap a solid **silver, white, or black band** around the **cathode** (`K`) end. Schottky rectifiers (`1N5819`, `SS14`) use the exact same cathode stripe convention. Four-pin bridge modules (round `WOB`, inline `KBP`, or square heatsink packages) emboss `~` (or `AC`) at the two alternating input legs, `+` at the joined cathodes, and `-` at the joined anodes. On schematics, the triangle arrowhead points in the direction of conventional forward current, pushing against the vertical bar representing the cathode wall.

## Rectification, clamping, and protection roles

In DC circuits, diodes block accidental reverse-battery insertion (Schottky diodes cut wasted battery voltage in half), steer backup batteries together cleanly (**OR-ing**), and absorb inductive spikes across relay coils or solenoids (**flyback** freewheeling). In AC circuits, a single diode creates a half-wave rectifier whose peak output is $V_{\text{pk}} - V_F$ and ripple frequency equals $f$. A bridge rectifier with a bulk smoothing capacitor $C$ feeds steady DC load current $I_L$ with approximate peak-to-peak droop:

$$\Delta V \approx \frac{I_L}{f_{\text{ripple}}\,C}$$

where $f_{\text{ripple}} = f$ for half-wave and $2f$ for full-wave rectification. High-frequency signal diodes demodulate AM radio envelopes and clamp sensitive ADC inputs safely inside supply rails.

## Ratings, thermal drift, and why diodes die

Three datasheet limits govern selection: **average forward current** ($I_{F(\text{avg})}$), **peak repetitive reverse voltage** ($V_{\text{RRM}}$, always pick at least $1.5\times$ to $2\times$ the worst reverse peak across the diode — note that a half-wave capacitive filter puts $2V_{\text{pk}}$ across the diode!), and **reverse recovery time** ($t_{rr}$, microseconds for slow mains rectifiers like `1N4007`, nanoseconds for fast-recovery or Schottky parts in switching converters). Forward voltage drops by roughly $2\,\text{mV}/^\circ\text{C}$ as a silicon die heats up; that negative temperature coefficient means two diodes wired directly in parallel do not share current evenly — the hotter one steals more current and enters thermal runaway.

Most failed diodes short dead from over-current heating or over-voltage avalanche punches; severe fault surges can then blast the bonded wire open, showing `OL` both ways. Check a diode unpowered using a multimeter's **diode-test mode**: forward reading sits around $0.5$–$0.7\,\text{V}$ for silicon ($0.15$–$0.35\,\text{V}$ for Schottky) and `OL` when reversed. Reading $0.00\,\text{V}$ in both directions proves a shorted junction; `OL` in both directions proves an open break.

## Simulator models versus real silicon

`DiodeDevice` in `NonlinearDevices.kt` solves the Shockley equation via Newton-Raphson with SPICE-style voltage limiting and a soft conductance cap ($10^3\,\text{S}$). Exact defaults are: `diode` uses $I_S = 10^{-14}\,\text{A}$, $n = 1.0$ (giving $\approx 0.66\,\text{V}$ at $1\,\text{mA}$, $\approx 0.71\,\text{V}$ at $10\,\text{mA}$); `schottky` uses $I_S = 10^{-7}\,\text{A}$, $n = 1.05$ ($\approx 0.31\,\text{V}$ at $10\,\text{mA}$); `diode_bridge` wraps four standard `DiodeDevice`s (`isSat = 1e-12`, $n = 1.0$, $\approx 0.59\,\text{V}$ each at $10\,\text{mA}$). Real junction capacitance, temperature shift, reverse recovery charge, and reverse breakdown voltage are omitted — though `Simulator.kt` permanently blows `diode` and `schottky` parts open (`BLOWN`) if $|I| > 1.0\,\text{A}$ for $3\,\text{ms}$.

==Never tie ground to both the AC source negative lead and the bridge rectifier DC minus pin simultaneously== — doing so shorts out the lower rectifier diode and breaks rectification. Ground only the DC `-` output pin when exploring a bridge circuit.

## Lab check

Wire a $5\,\text{V}$ peak, $1\,\text{kHz}$ sine source in series with a silicon diode pointing away from the source and a $1\,\text{k}\Omega$ load resistor to ground. Probe source (CH2) and load (CH1) at $2\,\text{V/div}$, $200\,\mu\text{s/div}$. CH1 clips away the negative lobes and peaks near $4.31\,\text{V}$ ($5.0 - 0.69$). Flip the diode around to view the negative half-cycles, then parallel a $10\,\mu\text{F}$ capacitor across the resistor to watch the waveform flatten into DC with small ripple.
