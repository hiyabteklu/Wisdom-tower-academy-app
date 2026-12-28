# Periodic Signal and AC Sources

> Time-varying sources reverse or pulse their output periodically, exposing how resistive, capacitive, and inductive networks reshape amplitude, phase, and harmonic content across frequency.

## From rotating coils to synthesized waveforms

Alternating current originally came from copper windings spinning inside a magnetic field, naturally tracing a smooth sine curve governed by Faraday's law. On modern engineering benches, a [[function generator]] stores a cycle numerically in memory, clocks it out through a fast digital-to-analog converter, filters away staircase steps, and buffers the output through a wide-bandwidth amplifier — typically with a calibrated $50\,\Omega$ output impedance so reflections stay controlled down coaxial cables.

The Virtual Lab provides five two-terminal waveform sources: **AC Sine**, **Square Wave**, **Triangle Wave**, **Sawtooth Wave**, and **Pulse Source**. Each source has positive and negative terminals, and its waveform settings can be adjusted without changing the circuit wiring.

zers.

## RMS heating power and harmonic spectra

To compare AC waveforms against DC heating power inside a resistor $R$, engineers use the [[root-mean-square]] (RMS) value, defined as the square root of the time-averaged square of voltage over one period:

$$\begin{array}{l|ll} \text{Waveform (zero offset)} & V_{\text{rms}} & \text{Harmonic content} \\ \hline \text{Sine} & A / \sqrt{2} \approx 0.707\,A & \text{Pure fundamental } f \text{ only} \\ \text{Square (}D = 0.5\text{)} & A & \text{Odd harmonics } (f, 3f, 5f, \dots) \propto 1/n \\ \text{Triangle} & A / \sqrt{3} \approx 0.577\,A & \text{Odd harmonics } \propto 1/n^2 \\ \text{Sawtooth} & A / \sqrt{3} \approx 0.577\,A & \text{All harmonics } (f, 2f, 3f, \dots) \propto 1/n \end{array}$$

If a non-zero DC offset $V_{\text{off}}$ rides on any symmetric zero-mean wave, the total RMS becomes $\sqrt{V_{\text{off}}^2 + V_{\text{ac,rms}}^2}$.

Why does harmonic content matter on the bench? A sine wave passes through any linear RC or LC filter keeping its exact sinusoidal shape — only its size and phase change. A square wave, built from infinitely many odd harmonics, hits a low-pass RC filter and exits with rounded shoulders because the high-frequency harmonics get attenuated far more strongly than the fundamental. Conversely, pass that square wave through a high-pass filter and the steady flat tops droop into sharp positive and negative spikes at each edge.

## Real hardware limits, cabling, and safety

Real bench generators typically exhibit $50\,\Omega$ series output resistance. That explains a classic beginner surprise: setting a generator to "5 Vpp" for a $50\,\Omega$ load actually prints $10\,\text{V}_{\text{pp}}$ when probed by a high-impedance ($1\,\text{M}\Omega$ or $10\,\text{M}\Omega$) oscilloscope because half the voltage drops across the internal $50\,\Omega$ resistor when terminated properly. Real square waves also have finite rise times (nanoseconds) and overshoot on unmatched coaxial cables, whereas simulated edges snap cleanly in a single time step.

On AC mains work (far higher voltage and energy than any lab generator), remember that household "$230\,\text{V}$" or "$120\,\text{V}$" specifies RMS — the actual peak voltages swing to $\pm 325\,\text{V}$ and $\pm 170\,\text{V}$ respectively. Never tie a grounded generator BNC shell across floating elevated nodes; keep low-voltage bench signals isolated from mains wiring.

## Reading waveforms accurately with the Virtual Lab

The Virtual Lab presents ideal source waveforms. A physical generator has finite output resistance, current capability and rise time. At very high frequencies, a scope's time scale and sampling rate must be chosen carefully to avoid missing fast transitions.


To inspect waveforms cleanly, wire an ac_source ($A = 5\,\text{V}$, $f = 1\,\text{kHz}$, offset $0\,\text{V}$) across a $1\,\text{k}\Omega$ resistor with - grounded. Place CH1 on +, dial $2\,\text{V/div}$ and $200\,\mu\text{s/div}$ ($10$ divisions $= 2\,\text{ms} = 2$ full cycles). Peaks land $2.5$ divisions above and below centre ($10\,\text{V}_{\text{pp}}$), and one cycle spans exactly $5$ divisions. Dial offset to $+2\,\text{V}$ and watch the whole wave lift exactly one division upward while RMS climbs from $3.54\,\text{V}$ to $\sqrt{2^2 + 3.536^2} \approx 4.06\,\text{V}$.

## Worked design example

You need a $10\,\text{kHz}$ PWM drive jumping between $0\,\text{V}$ and $5\,\text{V}$, staying high for $20\,\mu\text{s}$ per cycle. Period is $T = 1/10000 = 100\,\mu\text{s}$, so duty cycle is $D = 20/100 = 0.20$. Use pulse_source with vLow = 0, vHigh = 5, f = 10000, duty = 0.2. Average DC value equals $0.2 \times 5 + 0.8 \times 0 = 1.0\,\text{V}$.

## Check yourself

1. A periodic source completes 250 cycles each second. What are its period and angular frequency? **Answer:** $T=1/250=4.0\,\text{ms}$ and $\omega=2\pi f=500\pi\approx1571\,\text{rad/s}$.
2. A sine source has a peak voltage of $6\,\text{V}$. Find its peak-to-peak and RMS voltages. **Answer:** $V_{pp}=12\,\text{V}$ and $V_{rms}=6/\sqrt2\approx4.24\,\text{V}$.
