# Specialty Power and RF Signal Sources

> Sources that go beyond ideal DC rails and plain sine waves: electrochemical `device_battery`, photovoltaic `solar_cell`, `audio_input`, `microphone`, `noise_source`, `am_source`, `fm_source`, linear chirp `wobbulator`, and single-pin `antenna`.

## Energy harvesters and carrier-based signals

Where an ideal voltage source holds terminal voltage rock-steady regardless of load, real portable supplies sag under current draw, and real communications signals encode low-frequency messages onto high-frequency carriers:

- **Device battery (`device_battery`):** modeled by its **Thévenin equivalent**—an ideal chemical electromotive force $E$ (default **$3.7\,\text{V}$**, typical of a single-cell Li-ion battery) in series with an internal source resistance $r$ (default **$0.15\,\Omega$**). Terminal voltage falls linearly with load current:

$$V = E - I r$$

The lost voltage $I r$ converts directly into heat inside the cell ($P_{\text{int}} = I^2 r$). Real batteries also drop $E$ as state-of-charge depletes and grow higher internal resistance as they age or turn cold—effects not simulated here.

- **Solar cell (`solar_cell`):** a large-area silicon $p$–$n$ photodiode operated in the fourth quadrant (reverse current flowing *out* of the junction while forward voltage develops across it). Photons with energy exceeding silicon's $1.1\,\text{eV}$ band gap knock loose electron–hole pairs; the built-in depletion field sweeps electrons to the $n$-side and holes to the $p$-side, creating a light-proportional short-circuit current $I_{\text{sc}}$ in parallel with an intrinsic silicon diode:

$$I = I_{\text{sc}} - I_S\!\left(e^{V/(n V_T)} - 1\right)$$

Because one silicon cell tops out around $0.55$–$0.65\,\text{V}$ open-circuit (default **$0.6\,\text{V}$** here at full illumination), practical solar panels wire cells in **series** to build voltage and in **parallel** to build current.

- **Amplitude modulation (`am_source`):** varies the envelope height of a fast carrier $f_c$ using a slower message frequency $f_m$ and modulation index $m$ (for undistorted envelope detection, keep $0 \le m \le 1$; exceeding $m = 1$ causes over-modulation phase reversals):

$$v(t) = A\,(1 + m\sin 2\pi f_m t)\sin 2\pi f_c t$$

In the frequency domain, AM produces three clean tones: the carrier $f_c$ plus upper and lower sidebands at $f_c + f_m$ and $f_c - f_m$, occupying total bandwidth $2 f_m$.

- **Frequency modulation (`fm_source`):** holds envelope amplitude constant while varying the instantaneous frequency back and forth by peak deviation $\Delta f$ around $f_c$:

$$v(t) = A\sin\!\left(2\pi f_c t + \beta\sin 2\pi f_m t\right) \qquad \beta = \frac{\Delta f}{f_m}$$

By **Carson's rule**, roughly $98\%$ of the FM signal's power sits inside bandwidth $B \approx 2(\Delta f + f_m)$—wider than AM, yet far more immune to amplitude-burst static and impulse noise.

- **Audio (`audio_input`), microphone (`microphone`), noise (`noise_source`), sweep generator (`wobbulator`), and antenna (`antenna`):** `audio_input` and `microphone` output clean sine waves (default **$440\,\text{Hz}$** musical A4 on `microphone`—**not** live input from your phone's hardware mic). `noise_source` generates repeatable pseudo-random samples spanning $[-A, +A]$ via a deterministic hash generator. `wobbulator` emits a linear frequency chirp sweeping repeatedly from $f_{\text{start}}$ to $f_{\text{stop}}$ over its sweep period—perfect for tracing filter frequency responses directly on the oscilloscope. `antenna` is a **single-pin** sine source referenced internally to ground.

## Solver models vs. physical sources (`SourceDevices.kt`)

Every source in this group is an idealized mathematical generator:

- `BatteryDevice` has constant $E$ and $r$—it **never discharges**, never overheats, and never limits peak short-circuit current beyond $E/r$ ($3.7/0.15 = 24.7\,\text{A}$ default!). Real Li-ion packs require protection circuits against short circuits, over-charge ($>4.2\,\text{V}$), and deep discharge ($<2.5$–$3.0\,\text{V}$).
- `SolarCellDevice` uses $I_{\text{sc}} = I \times \text{light}$ across a silicon diode ($V_T = 0.02585\,\text{V}$, $n = 1.5$), ignoring series/shunt leakage resistances, temperature drift ($-2\,\text{mV/}^\circ\text{C}$ on $V_{oc}$), and shading hotspots.
- `audio_input`/`microphone`, `am_source`, `fm_source`, `noise_source`, `wobbulator`, and `antenna` behave as **ideal zero-impedance voltage sources** with no thermal noise floor, no harmonic distortion, and no output current limit.

## Viewing sag, envelopes, and chirps on the scope

1. Connect a default `device_battery` ($3.7\,\text{V}$, $0.15\,\Omega$) across a $10\,\Omega$ load. Terminal voltage reads $3.7 \times 10/10.15 = 3.65\,\text{V}$.
2. Place an `am_source` with its `-` pin grounded and watch `+` on CH1 at $500\,\mu\text{s/div}$. Slowing the time base reveals the outer message envelope; zooming in reveals the individual carrier cycles inside.
3. Wire a `solar_cell` across an ammeter or low-value load and drag its `Light` parameter downward: output current tracks light linearly while open-circuit voltage drops only logarithmically.

## Worked problems

### Battery sag under load

With $E = 3.7\,\text{V}$, $r = 0.15\,\Omega$, and a $1.0\,\text{A}$ load:

$$V_{\text{term}} = 3.7 - (1.0)(0.15) = 3.55\,\text{V} \qquad P_{\text{internal}} = I^2 r = 0.15\,\text{W}$$

### AM envelope peaks

For $A = 5.0\,\text{V}$ and modulation index $m = 0.5$:

$$V_{\max} = 5.0(1 + 0.5) = 7.5\,\text{V} \qquad V_{\min} = 5.0(1 - 0.5) = 2.5\,\text{V}$$

### FM bandwidth via Carson's rule

With peak deviation $\Delta f = 1500\,\text{Hz}$ and message tone $f_m = 500\,\text{Hz}$:

$$\beta = \frac{1500}{500} = 3.0 \qquad B \approx 2(1500 + 500) = 4.0\,\text{kHz}$$
