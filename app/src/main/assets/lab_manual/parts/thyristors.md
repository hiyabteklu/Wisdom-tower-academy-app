# Thyristors: SCR, TRIAC, and DIAC

> Four-layer regenerative semiconductor switches that latch ON when triggered and remain conducting until load current falls below a holding threshold. Built for AC phase control, crowbar protection, and high-power switching (`scr`, `triac`, `diac`).

## Regenerative four-layer silicon latching

Unlike a BJT or MOSFET—which turns off the instant you remove base or gate drive—a **thyristor** keeps itself latched ON through internal positive feedback. Structurally, an **SCR (Silicon Controlled Rectifier)** alternates four doped layers (`P–N–P–N`) across anode (`A`), cathode (`K`), and gate (`G`). Conceptually you can split it diagonally into an interlocked **PNP** and **NPN** transistor pair: the PNP's collector feeds the NPN's base, and the NPN's collector feeds the PNP's base.

Apply a positive pulse to `G` while `A` is positive with respect to `K`, and the NPN starts conducting. Its collector current turns on the PNP, whose collector feeds *more* base current back into the NPN—driving both transistors hard into saturation within microseconds. ==Once latched, removing gate current does nothing; the SCR stays ON until external circuit current drops below its holding current $I_H$.==

- **SCR (`scr`):** unidirectional—blocks reverse voltage and conducts only from `A` to `K` once triggered.
- **TRIAC (`triac`):** equivalent to two anti-parallel SCRs sharing one gate on terminals `MT1`, `MT2`, and `G`. Conducts in **both** AC half-cycles and triggers with either gate polarity relative to `MT1` (common in household light dimmers and AC fan speed controls).
- **DIAC (`diac`):** a **gateless**, bidirectional two-terminal breakover switch. It blocks current in both directions until voltage reaches its breakover threshold $V_{BO}$ (typically $30$–$32\,\text{V}$ on parts like the DB3), then snaps rapidly into conduction—ideal for firing a TRIAC gate symmetrically from an RC timing network.

## Phase control on AC mains

On a DC bus, turning off an SCR requires an external switch, crowbar, or commutation capacitor to interrupt anode current. On an AC waveform, current naturally crosses zero twice every cycle, automatically resetting the thyristor. By delaying the gate trigger by firing angle $\alpha$ ($0 \le \alpha \le \pi$ radians) into each positive half-sine of peak $V_p$, an SCR feeds only the remaining slice of the wave to the load:

$$V_{\text{avg}} = \frac{1}{2\pi}\int_{\alpha}^{\pi} V_p \sin\theta\,d\theta = \frac{V_p}{2\pi}(1 + \cos\alpha)$$

At $\alpha = 0$, the SCR delivers the full half-wave average $V_p/\pi$; at $\alpha = \pi/2$ ($90^\circ$), half the quarter-wave area passes ($V_p/2\pi$); at $\alpha = \pi$, output drops to zero. In a real AC dimmer, the sudden vertical current jump at angle $\alpha$ generates broad electromagnetic interference (EMI), which is why real wall dimmers include a series RF choke inductor and X-rated capacitor snubber.

## Real-world hazards and datasheet limits

Real SCRs and TRIACs drop roughly **$1.0$–$1.7\,\text{V}$** across the conducting stack (meaning a TRIAC passing $10\,\text{A}$ dissipates $10$–$15\,\text{W}$ and demands a heatsink!), exhibit distinct **latching current** ($I_L$, higher, needed to turn on reliably) vs. **holding current** ($I_H$, lower, needed to stay on), and can false-trigger if voltage rises too steeply across an off device ($dV/dt$ triggering through internal junction capacitance). Driving inductive loads like AC motors requires an RC snubber across `MT1–MT2` to tame $dV/dt$ spikes.

## Exact models in `NonlinearDevices.kt`

- **`ScrDevice` (`scr`):** gate-to-cathode resistance is **`500 Ω`**. Latches ON to **`R_on = 0.5 Ω`** when $V_{AK} > 0.7\,\text{V}$ and $V_{GK} > 0.65\,\text{V}$. Turns off when $V_{AK} \le 0.0025\,\text{V}$ (corresponding to **$I_H = 5.0\,\text{mA}$** holding current).
- **`TriacDevice` (`triac`):** gate-to-`MT1` resistance is **`500 Ω`**. Latches ON to **`R_on = 0.5 Ω`** when $|V_{G-\text{MT1}}| > 0.65\,\text{V}$ and $|V_{\text{MT2}-\text{MT1}}| > 0.7\,\text{V}$. **Crucial solver threshold:** it turns off when $|V_{\text{MT2}-\text{MT1}}| < 0.05\,\text{V}$—equivalent to a relatively high **`100 mA` holding current**! On a $12\,\text{V}$ test rail, use a load resistor of **$100\,\Omega$ or less** ($12/100.5 = 119\,\text{mA}$) so the TRIAC stays latched after the gate pulse ends.
- **`BreakdownDevice` (`diac`):** presents **`10 GΩ`** while blocking, snaps to **`10 Ω`** once $|V| \ge V_{\text{break}}$ (default **`30 V`**), and drops out when $|I| \le 1\,\text{mA}$.

Unlike physical parts, none of these three models include the real $1$–$1.7\,\text{V}$ on-state diode drop, $dV/dt$ false triggering, or gate-sensitivity quadrants.

## Demonstrating DC latching in the lab

1. Connect a $12\,\text{V}$ DC source through a $100\,\Omega$ load resistor to `A` of an `scr`, and ground `K`.
2. Wire a $5\,\text{V}$ trigger source through a momentary push button and $1\,\text{k}\Omega$ series resistor to `G`.
3. Press and release the button. Because `500 Ω` `G–K` pulls $V_{GK} = 5 \times 500/1500 = 1.67\,\text{V}$ (well above $0.65\,\text{V}$), the SCR fires immediately—and **stays latched near $0.06\,\text{V}$** even after you release the button.
4. Interrupt the $12\,\text{V}$ anode path briefly with a series switch. Current drops below $5\,\text{mA}$, and the SCR resets to open-circuit.

## Worked calculations

### Simulated SCR on-state current

For $V_s = 12\,\text{V}$, $R_L = 100\,\Omega$, and $R_{\text{on}} = 0.5\,\Omega$:

$$I = \frac{12.0}{100 + 0.5} = 119.4\,\text{mA} \qquad V_{AK} = 0.1194 \times 0.5 = 0.060\,\text{V}$$

### Half-wave rectified mains average voltage

A $230\,\text{V}_{\text{RMS}}$ sine wave peaks at $V_p = 230\sqrt{2} \approx 325\,\text{V}$. Triggered halfway through each positive half-cycle ($\alpha = 90^\circ$):

$$V_{\text{avg}} = \frac{325}{2\pi}\,(1 + \cos 90^\circ) = \frac{325}{6.283} = 51.7\,\text{V}$$

### Gate divider check

With a $5\,\text{V}$ control source, $1\,\text{k}\Omega$ series gate resistor, and the solver's $500\,\Omega$ `G–K` resistance:

$$V_{GK} = 5.0 \times \frac{500}{1000 + 500} = 1.67\,\text{V} \qquad I_G = \frac{5.0}{1500} = 3.33\,\text{mA}$$

Exceeding the $0.65\,\text{V}$ turn-on threshold comfortably without overloading the gate.
