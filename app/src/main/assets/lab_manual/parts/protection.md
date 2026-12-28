# Over-Voltage Protection: Varistor and Spark Gap

> Shunt transient-suppression devices that stay invisible at normal operating voltage, then divert destructive spikes away from sensitive electronics. Covers the bidirectional metal-oxide varistor (`varistor`) and gas/air `spark_gap`.

## Clamping vs. crowbarring: two distinct ways to stop a spike

Power lines, relay coils, lightning coupling, and electrostatic discharge inject brief high-voltage surges lasting microseconds to milliseconds. Protection parts sit in **parallel** with the protected circuit and turn on fast—using two very different electrical strategies:

- **Metal-Oxide Varistor / MOV (`varistor`):** a sintered disc of zinc oxide ($\text{ZnO}$) ceramic grains separated by thin bismuth/cobalt oxide grain boundaries. Each microscopic boundary behaves like a pair of back-to-back Zener junctions; millions in series and parallel give a **symmetric, bidirectional** nonlinear resistor whose current jumps dramatically above its breakdown voltage. An MOV **clamps**: it holds voltage near its clamp level $V_c$ while absorbing surge energy, then returns cleanly to high impedance as soon as the spike drops below $V_c$.
- **Spark Gap / Gas Discharge Tube (`spark_gap`):** two precision metal electrodes separated by a controlled air or noble-gas gap inside a ceramic capsule. Below breakdown, the gas is a near-perfect insulator ($>10\,\text{G}\Omega$). Once voltage exceeds the strike level $V_{\text{break}}$, electrons avalanche into a glowing ionized plasma arc—**crowbarring** the line straight down to a few ohms! Unlike an MOV, an arc **stays latched on** even after the spike vanishes, continuing to conduct until current drops below its holding threshold (a hazard on DC supplies capable of feeding sustained arc current without an upstream fuse!).

## Exact models inside `PassiveDevices.kt` and `NonlinearDevices.kt`

- **`VaristorDevice` (`varistor`):** symmetric two-state resistor with default clamp **$V_c = 12\,\text{V}$**. Below $|V| = V_c$ it stamps **$10\,\text{M}\Omega$** (`1e-7 S`). Above $|V| = V_c$ it conducts across a **$10\,\Omega$** (`0.1 S`) clamping slope:

$$I = \frac{|V| - V_c}{10\,\Omega}$$

It turns off immediately the instant $|V|$ drops back below $V_c$.
- **`BreakdownDevice` (`spark_gap`):** symmetric latching switch with default strike voltage **$V_{\text{break}} = 100\,\text{V}$**. Before striking it presents **$10\,\text{G}\Omega$**; once $|V| \ge V_{\text{break}}$, it snaps down to **$2\,\Omega$**, and remains ON until branch current falls to **$|I| \le 1\,\text{mA}$**.

### What real surge parts suffer that the simulator omits

Real MOVs absorb a finite **single-pulse energy rating (in joules)**; each heavy strike permanently degrades the grain boundaries, lowering clamping voltage and raising leakage current until the MOV eventually shorts thermally (which is why UL-listed mains surge strips pair every MOV with a thermal fuse!). Real gas discharge tubes exhibit microsecond turn-on lag and can follow-on short the mains until a breaker trips. Neither device in this simulator ages, heats up, delays, or explodes—making them safe to explore repeatedly.

## Critical placement rules

Always place a **series impedance—a fuse, PTC resettable polyfuse, or surge-limiting resistor—upstream** of any MOV or spark gap. Without series limiting, diverting a low-impedance fault through a $2\,\Omega$ arc or $10\,\Omega$ clamp dumps massive current across the suppressor and melts wires before protection helps. Also pick $V_c$ comfortably **above** the highest normal peak supply voltage (for AC mains, remember RMS $\times \sqrt{2}$ plus $+10\%$ line tolerance—a $230\,\text{V}_{\text{RMS}}$ line peaks near $325\,\text{V}$, so you choose a MOV rated well above that peak!).

## Seeing clamping vs. latching in the lab

1. Connect a $24\,\text{V}$ DC source in series with a $1.0\,\text{k}\Omega$ resistor into a default `varistor` ($V_c = 12\,\text{V}$) tied to `GND`.
2. Measure the varistor node: it clamps firmly at **$12.12\,\text{V}$**, passing **$11.88\,\text{mA}$** through the $1.0\,\text{k}\Omega$ series resistor.
3. Reduce the supply to $10\,\text{V}$ (below $12\,\text{V}$): current drops to $1\,\mu\text{A}$ and the full $10.0\,\text{V}$ sits across the varistor.
4. Now substitute a default `spark_gap` ($V_{\text{break}} = 100\,\text{V}$) fed from $200\,\text{V}$ through $1.0\,\text{k}\Omega$: it strikes immediately and collapses all the way down to **$0.40\,\text{V}$**! Drop the supply to $50\,\text{V}$—notice it **stays latched ON** because $50/1002 = 49.9\,\text{mA}$ is still far above the $1\,\text{mA}$ holding current!

## Worked calculations

### Varistor clamp node solution

With $V_s = 24\,\text{V}$, $R_s = 1000\,\Omega$, and a $V_c = 12\,\text{V}$ varistor ($10\,\Omega$ incremental clamp resistance), equate branch currents:

$$\frac{24 - V}{1000} = \frac{V - 12}{10} \implies 24 - V = 100\,V - 1200 \implies V = \frac{1224}{101} = 12.12\,\text{V}$$

$$I = \frac{24 - 12.12}{1000} = 11.88\,\text{mA}$$

### Spark-gap arc voltage and power split

With $V_s = 200\,\text{V}$, $R_s = 1000\,\Omega$, and a struck $2\,\Omega$ spark gap:

$$I = \frac{200}{1000 + 2} = 199.6\,\text{mA} \qquad V_{\text{gap}} = 0.1996 \times 2 = 0.40\,\text{V}$$

Almost the entire energy ($I^2 R_s = 39.8\,\text{W}$) dumps into the series resistor while only $0.08\,\text{W}$ lands inside the ionized arc—showing precisely why crowbars shield downstream electronics so effectively.

### Picking a DC-rail MOV

For a nominal $12\,\text{V}$ automotive/industrial bus (whose healthy charging voltage can reach $14.4\,\text{V}$), choosing $V_c = 12\,\text{V}$ forces continuous standby conduction. Picking **$V_c \approx 18\,\text{V}$** keeps leakage tiny at $14.4\,\text{V}$ while clamping high-energy load-dump transients well below downstream $30$–$40\,\text{V}$ regulators.
