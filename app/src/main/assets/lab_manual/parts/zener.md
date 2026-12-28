# Zener Diodes

> Engineered to operate continuously in reverse breakdown, a Zener diode holds an almost steady voltage across its terminals whenever enough reverse current keeps it past the knee.

## Two quantum mechanisms behind controlled breakdown

Ordinary rectifiers are destroyed if pushed past reverse breakdown without current limiting. A Zener diode is deliberately doped heavily on both sides of its silicon junction so that breakdown happens cleanly, repeatably, and at a precisely chosen voltage $V_Z$ (typically $2.4\,\text{V}$ up to $200\,\text{V}$). Two distinct physical mechanisms govern that reverse cliff:

Below roughly **$5.1\,\text{V}$**, heavy doping compresses the depletion region down to just tens of nanometres. A modest reverse voltage creates an enormous electric field ($> 10^6\,\text{V/cm}$) that tears valence electrons directly across the forbidden bandgap into the conduction band by quantum **tunnelling** — the true **Zener effect**. Because heat slightly narrows the bandgap, Zener breakdown exhibits a *negative* temperature coefficient (voltage falls a couple of millivolts per degree Celsius).

Above roughly **$6\,\text{V}$**, the depletion region is wider and electrons accelerate across it fast enough to collide with silicon atoms and knock free fresh electron–hole pairs, triggering a self-sustaining **avalanche breakdown**. Lattice vibrations shorten the mean free path as temperature rises, forcing a higher voltage to keep the avalanche going — so avalanche diodes have a *positive* temperature coefficient. Near **$5.1$–$5.6\,\text{V}$**, both effects share the work and nearly cancel each other's drift, explaining why `5.1 V` and `5.6 V` Zeners serve as classic temperature-stable references.

## Packages, markings, and polarity orientation

Small $0.5\,\text{W}$ signal Zeners (such as the `1N5231B` $5.1\,\text{V}$ or `BZX55C` family) look nearly identical to `1N4148` glass `DO-35` diodes; only the microscopic part code printed along the orange glass shell separates them. Power Zeners ($1\,\text{W}$–$5\,\text{W}$, e.g. `1N4733A`) use larger black epoxy `DO-41` or `DO-201` bodies, while SMD versions fill `SOD-123`, `SOD-323`, and `SMA` footprints. Like every diode, the **band marks the cathode** (`K`). When regulating voltage, **wire the cathode toward the positive rail** and the anode toward ground (reverse biased!). Forward-biased, a Zener simply behaves like an ordinary $\sim 0.6$–$0.7\,\text{V}$ silicon diode.

## Shunt-regulator design and dynamic impedance

A Zener never regulates by itself; it always needs a series resistor $R_s$ to absorb the excess supply voltage $V_s - V_Z$:

$$I_s = \frac{V_s - V_Z}{R_s} \qquad I_Z = I_s - I_L \qquad P_Z = V_Z I_Z$$

Two worst-case corners define a safe design. At **minimum supply voltage and maximum load current**, the Zener must still retain enough knee current ($I_{Z,\min}$, typically $2$–$5\,\text{mA}$ for small diodes) so regulation never drops out:

$$R_s \le \frac{V_{s,\min} - V_Z}{I_{L,\max} + I_{Z,\min}}$$

At **maximum supply voltage and zero load current** (load unplugged!), every drop of $I_s$ pours straight through the Zener:

$$P_{Z,\max} = V_Z \cdot \frac{V_{s,\max} - V_Z}{R_s}$$

Real datasheets also list **dynamic impedance** $Z_{ZT} = \Delta V_Z / \Delta I_Z$ measured at a specified test current $I_{ZT}$. Low-voltage true-Zener parts ($3.3\,\text{V}$) actually exhibit relatively soft knees ($Z_{ZT} \sim 80$–$100\,\Omega$), whereas $6.2$–$12\,\text{V}$ avalanche parts lock far more tightly ($Z_{ZT} \sim 5$–$30\,\Omega$). Note that shunt regulators waste steady current continuously even when idle, so modern power rails prefer linear/buck regulators or precision references like the `TL431`, leaving Zeners to low-current references, MOSFET gate clamps, and over-voltage clipping.

## AC clipping and protection uses

Wire two Zeners back-to-back (anode-to-anode or cathode-to-cathode) across a signal line to build a symmetric bipolar clipper that caps both positive and negative peaks near $\pm(V_Z + 0.7\,\text{V})$. Place one Zener across a sensitive op-amp or ADC pin to protect against accidental over-voltage spikes (sizing the series input resistor to keep fault current safely below $P_{Z,\max}/V_Z$). On high-energy lightning or ESD transients, dedicated TVS diodes share the exact same avalanche physics with much larger dies designed to swallow kilowatt microsecond pulses.

## Failure modes and bench testing

Over-powering a Zener without sufficient $R_s$ or heatsink copper cooks the junction straight into a **short circuit** — which conveniently acts like a crowbar protecting a downstream load until the series resistor smokes open. Less commonly, massive surge energy fuses the lead open. To identify or test an unmarked Zener, power it safely through a $1\,\text{k}\Omega$ resistor from a current-limited bench supply (say $15\,\text{V}$ or higher): forward voltage reads $\sim 0.65\,\text{V}$, and reverse voltage settles directly at $V_Z$ (or check diode mode unpowered to rule out a $0.00\,\text{V}$ short or dual `OL` open).

## Exact simulator model and limits

In `NonlinearDevices.kt`, `zener` uses `DiodeDevice(isSat = 1e-12, emissionN = 1.0, zenerV = vz)`. Forward voltage is $\approx 0.60\,\text{V}$ at $10\,\text{mA}$. Reverse breakdown is pinned analytically so current equals **$5.0\,\text{mA}$ at exactly `vz`**, rising steeply with a synthetic diode slope factor $1.4 V_T \approx 36.2\,\text{mV}$ per decade factor — meaning the simulated knee is *sharper* than a real $3.3\,\text{V}$ Zener's soft knee. Temperature coefficient and junction capacitance are absent. However, `Simulator.kt` actively monitors Zener power (`|I| * |V|`) and blows the diode permanently open (`BLOWN`) if dissipation exceeds **$0.5\,\text{W}$** for $3\,\text{ms}$.

## Board experiment

Connect a $12\,\text{V}$ DC source in series with $470\,\Omega$, then attach a $5.1\,\text{V}$ Zener with **cathode up** toward the resistor and anode grounded. CH1 on the cathode sits at $\approx 5.1\,\text{V}$ while $I_Z = (12 - 5.1)/470 \approx 14.7\,\text{mA}$ ($P_Z \approx 75\,\text{mW}$). Parallel a $1\,\text{k}\Omega$ load resistor across the Zener: load current pulls $5.1\,\text{mA}$, Zener current falls to $9.6\,\text{mA}$, and cathode voltage stays locked near $5.1\,\text{V}$.
