# Data Converters, Analog Multiplier, Monostable, and CMOS Analog Switches

> Mixed-signal interface ICs bridging continuous voltages and discrete binary words. Covers `adc_4`, `dac_4`, `ad633`, `monostable`, the `ic_4016` bilateral switch, and the `ic_4051` / `ic_4052` / `ic_4053` analog multiplexers.

## Moving cleanly between analog voltage and digital code

Real sensors produce continuous voltages, while microcontrollers compute discrete binary numbers. This family gathers the essential building blocks that digitize, reconstruct, multiply, stretch, and route those signals:

### 4-bit ADC (`adc_4`) and 4-bit DAC (`dac_4`)

With $4$ bits (`D0` LSB through `D3` MSB), there are $2^4 = 16$ discrete output codes spanning `0` (`0000`) to `15` (`1111`). Both blocks scale against an external reference voltage $V_{\text{ref}}$ (default $5.0\,\text{V}$):

$$\text{code} = \operatorname{round}\!\left(\frac{V_{in}}{V_{\text{ref}}} \times 15\right) \qquad V_{DAC} = \frac{\text{code}}{15}\,V_{\text{ref}}$$

Each single-code step ($\Delta V = V_{\text{ref}}/15 \approx 0.333\,\text{V}$ at $5\,\text{V}$) defines the **quantization resolution**: any real analog value between two adjacent steps rounds to the nearest code, introducing up to $\pm \tfrac{1}{2}\,\text{LSB}$ ($\pm 0.167\,\text{V}$) of quantization error that can never be removed after conversion. Always leave `VREF` connected—leaving it open collapses scaling.

### Four-quadrant analog multiplier (`ad633`)

Named after the real Analog Devices **AD633** IC, this chip computes the scaled product of two differential voltages plus a summing offset:

$$W = \frac{(X_1 - X_2)(Y_1 - Y_2)}{10} + Z$$

The internal divide-by-10 scale factor prevents a product like $10\,\text{V} \times 10\,\text{V} = 100\,\text{V}$ from instantly saturating the supply rails. Wiring $X$ and $Y$ together computes squares ($V^2/10$); multiplying a carrier sine wave by an audio signal plus DC offset produces classic AM modulation; feeding a frequency-matched carrier creates a synchronous phase detector.

### Non-retriggerable pulse stretcher (`monostable`)

Triggered by a rising edge crossing $2.5\,\text{V}$ on `TRG`, the `monostable` drives `Q` HIGH (and `Q'` LOW) for its configured pulse width `pw` (default **$1.0\,\text{ms}$**). Because it is **non-retriggerable**, any extra rising edges arriving while `Q` is already HIGH are ignored completely until the pulse finishes—making it clean for switch debouncing and dead-time generation. (Unlike a real 74LS121/74HC123, whose pulse width is set by external $R$ and $C$ timing components subject to tolerance and leakage, `pw` is typed directly as a parameter here.)

### Bidirectional CMOS switches and multiplexers (`ic_4016`, `ic_4051`, `ic_4052`, `ic_4053`)

Inside a CD4016 or CD405x chip, back-to-back **NMOS and PMOS transmission gates** conduct signals in *either* direction when enabled, acting like miniature solid-state relays with **no coil, no bounce, and no polarity restriction**. Every multiplexer shares an active-high inhibit pin **`EN`** (`>= 2.5 V` turns **all** channels completely off):

- **`ic_4016`:** single bilateral switch linking `A` and `B` when `CTL` is HIGH.
- **`ic_4051`:** 8:1 analog multiplexer connecting `COM` to one of `X0..X7` selected by binary code `(C, B, A)` where **`A` is the LSB**.
- **`ic_4052`:** dual 4:1 multiplexer switching `COM X` (`X0..X3`) and `COM Y` (`Y0..Y3`) in lockstep via `(B, A)`.
- **`ic_4053`:** triple independent SPDT switch—`A` selects `X0/X1`, `B` selects `Y0/Y1`, and `C` selects `Z0/Z1`.

Because each switch carries a finite on-resistance ($R_{\text{on}}$), feeding a low-impedance load forms a voltage divider that attenuates the signal and can vary with signal voltage on real silicon (creating slight distortion in audio paths unless the downstream load is at least $10\times$–$100\times$ larger than $R_{\text{on}}$).

## Real chips vs. exact solver models in `IcDevices.kt`

- **`Adc4Device`:** stamps a **$10\,\text{M}\Omega$** (`1e-7 S`) load at `VIN`, clamps code to `0..15`, and converts instantaneously with **no clock, no sample-and-hold aperture error, and no SAR conversion delay**. Real ADCs require a finite acquisition time, anti-aliasing low-pass filtering below the Nyquist rate ($f_s/2$), and exhibit differential/integral nonlinearity (DNL/INL).
- **`Dac4Device`:** drives `VOUT` through **$50\,\Omega$** with zero settling glitch.
- **`Ad633Device`:** drives `W` through **$10\,\Omega$** with **no $\pm 10\,\text{V}$ supply clipping**—real AD633s run from $\pm 5\,\text{V}$ to $\pm 18\,\text{V}$ rails and clip just short of them.
- **Switches (`ic_4016`, `ic_4051..4053`):** **$150\,\Omega$** ON resistance; OFF resistance is **$1\,\text{G}\Omega$** on `ic_4016` and open-circuit on the multiplexers. Unlike physical CMOS switches (which destroy their ESD diodes if an analog signal exceeds $V_{DD}$ or drops below $V_{EE}$), the simulated switches impose **no supply-voltage clipping limit**.

## Bench check on the canvas

1. Place an `adc_4`, wire `VREF` to $+5.0\,\text{V}$ and `VIN` to $+2.0\,\text{V}$, and read `D3..D0` with logic probes. Because $(2/5)\times 15 = 6$, the outputs read `D3=0, D2=1, D1=1, D0=0` (`0110`).
2. Feed `D0..D3` straight into a `dac_4` with `VREF` at $+5.0\,\text{V}$. `VOUT` settles cleanly at $6/15 \times 5 = 2.00\,\text{V}$.
3. Raise `VIN` to $2.15\,\text{V}$: still `0110` ($6.45$ rounds to $6$), demonstrating quantization dead-band directly.

## Worked calculations

### DAC output level

Code `10` (`1010₂`: `D3=1, D2=0, D1=1, D0=0`) with $V_{\text{ref}} = 5.0\,\text{V}$:

$$V_{DAC} = \frac{10}{15} \times 5.0 = 3.333\,\text{V}$$

### AD633 differential product

With $X_1 = 5.0\,\text{V}$, $X_2 = 0\,\text{V}$, $Y_1 = 4.0\,\text{V}$, $Y_2 = 0\,\text{V}$, and $Z = 0\,\text{V}$:

$$W = \frac{(5.0 - 0)(4.0 - 0)}{10} + 0 = 2.00\,\text{V}$$

To double the output amplitude to $4.00\,\text{V}$, either raise $Z$ to $+2.0\,\text{V}$ or apply $+8.0\,\text{V}$ on $Y_1$.

### Switch on-resistance attenuation

Passing $5.0\,\text{V}$ through a closed `ic_4016` ($R_{\text{on}} = 150\,\Omega$) into a $1\,\text{k}\Omega$ load loses over $13\%$ of the signal:

$$V_{\text{load}} = 5.0 \times \frac{1000}{1000 + 150} = 4.35\,\text{V}$$

Feeding the same switch into a $100\,\text{k}\Omega$ op-amp input buffer raises $V_{\text{load}}$ to $4.993\,\text{V}$ ($0.15\%$ loss).
