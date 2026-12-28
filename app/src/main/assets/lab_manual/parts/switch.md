# Switches and Electromagnetic Relays

> Mechanical switches open or bridge a metallic air gap directly by hand, while a relay couples a small low-power electromagnet to a completely isolated set of moving contacts.

## Poles, throws, and physical contact anatomy

Every mechanical switch is classified by **poles** (how many independent moving wipers it carries) and **throws** (how many stationary contact positions each wiper can touch):

$$\begin{array}{l|lll} \text{Part} & \text{Pins in catalog} & \text{Switching action} & \text{Typical use} \\ \hline \text{SPST (spst_switch)} & 1, 2 & \text{Connect or isolate one path} & \text{Power toggle, enable line} \\ \text{Push button (push_switch)} & 1, 2 & \text{Momentary make when held} & \text{Reset, keypad, doorbell} \\ \text{SPDT (spdt_switch)} & C, A, B & \text{Steer common C between A and B} & \text{Selector, two-way light} \\ \text{DPDT (dpdt_switch)} & \text{C1/A1/B1, C2/A2/B2} & \text{Two ganged SPDT levers together} & \text{Motor polarity reversal} \\ \text{Relay (relay)} & \text{C+, C-, COM, NC, NO} & \text{Coil pulls COM from NC to NO} & \text{Isolated high-load control} \end{array}$$

Contacts in light-signal switches use gold plating over nickel to stop insulating oxide films from forming at microampere currents. Power switches and relays swap gold for silver-nickel (AgNi) or silver-tin-oxide (AgSnO2) rivets that resist welding under hot switching arcs. Slide switches, rockers, tact buttons, and toggle switches all mount snap-action springs inside so contacts snap cleanly rather than creeping slowly through an arc-forming half-gap.

## Why relays provide galvanic isolation

Inside an electromagnetic relay, an insulated copper coil wraps around a soft-iron core attached to a pivoted armature. Sending current $I_c = V_c/R_c$ through pins C+ and C- magnetises the core, pulling the armature against a return spring until COM lifts off the **normally closed (NC)** anvil and slams onto **normally open (NO)**. Zero conductive wire links coil and contacts — typically yielding $1$–$4\,\text{kV}$ of **galvanic isolation** between a delicate $3.3\,\text{V}$ microcontroller and a $230\,\text{V}$ heater load.

Note the built-in mechanical **hysteresis**: a relay pulls in at a higher voltage ($V_{\text{pull}}$, say $70$–$75\%$ of nominal coil rating) because the open air gap gives the magnet weak leverage, yet holds closed down to a much lower dropout voltage ($V_{\text{drop}}$, often $10$–$60\%$ of rating) once the armature seals flush against the iron core. That deadband prevents nervous chattering around the switching threshold.

## Contact bounce, arcing, and inductive kick

Two real-world phenomena bite every newcomer. First, metal contacts collide elastically like tiny hammers: for roughly **$1$–$10\,\text{ms}$** after pressing a push button, contacts **bounce** open and shut a dozen times. An LED hides the flicker from human eyes, yet a fast flip-flop or microcontroller interrupt counts ten button presses for one tap — requiring a hardware RC debounce filter (often paired with a Schmitt trigger) or software delay.

Second, opening contacts that carry inductive current (or turning off a transistor driving a relay coil) forces $L\,di/dt$ to jump sharply across the gap, carving microscopic pits out of the silver pads or killing the driver transistor. DC coils need a reverse-biased **flyback diode** (1N4007 or 1N4148, cathode to positive supply) right across C+/C-; switching heavy AC loads across contacts benefits from an RC snubber or MOV varistor. Observe separate **AC vs. DC contact ratings**: AC arcs extinguish automatically every half-cycle at zero current, whereas a DC arc sustains stubbornly, cutting a relay's DC voltage rating far below its AC figure.

## Common failures and bench testing

Switch failures show up as intermittent high-resistance oxidation, bent internal springs, or contact points **welded shut** after an inrush surge (such as cold incandescent filaments or motor startup). Relay coils occasionally break open from thermal fatigue or vibration. Measure switches **unpowered** in continuity/resistance mode: a clean closed contact reads under $0.2\,\Omega$, open reads OL. For a relay, measure coil resistance first (typically $50$–$500\,\Omega$ for $5$–$12\,\text{V}$ miniature relays), then energise the coil and confirm COM–NC opens while COM–NO drops cleanly below $0.2\,\Omega$.

## Real switches and relays

The Virtual Lab uses idealised switching: contacts change state immediately and do not bounce or wear. A physical relay has coil inductance, a finite pull-in and release time, contact resistance, and possible contact bounce. A real inductive coil also needs suitable suppression to control the voltage spike when it is switched off.

## Circuit drill

Wire a $5\,\text{V}$ DC source through an spst_switch to a $1\,\text{k}\Omega$ resistor grounded at the bottom. Open, CH1 at the switch–resistor node reads $0\,\text{V}$ while the full $5\,\text{V}$ drops across the open switch; closed, CH1 steps straight to $5.0\,\text{V}$ and $5.0\,\text{mA}$ flows. Add a $100\,\mu\text{F}$ capacitor across the resistor and toggle open: the capacitor holds charge and decays exponentially ($\tau = 100\,\text{ms}$) through the resistor instead of dropping vertically.

## Check yourself

1. In an SPDT switch, which terminal is connected to either of the two selectable outputs? **Answer:** The common terminal is switched between throw A and throw B.
2. Why is a flyback or suppression component often placed across a relay coil? **Answer:** The coil's inductance produces a high voltage when current is interrupted; suppression limits that transient and protects the driver.
