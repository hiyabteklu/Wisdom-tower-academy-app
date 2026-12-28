# Operational Amplifiers and Comparators

> High-gain differential amplifiers designed to operate under external feedback, plus open-loop comparators. Covers the ideal 3-pin op-amp (`+`, `-`, `OUT`), the 5-pin supply-railed op-amp (`V+`, `V-`), and the comparator.

## Energy from the rails, behavior from the feedback loop

An operational amplifier is an integrated block built around three internal stages: a matched **differential input pair** that senses the voltage difference $v_+ - v_-$, a **high-gain voltage amplification stage** (commonly with an internal Miller compensation capacitor so feedback stays stable), and a **low-impedance push-pull output stage**. The input pins consume negligible energy; every milliampere leaving `OUT` is drawn from the power supply rails (`V+` and `V-`).

Because its open-loop gain $A_{OL}$ is enormous—typically $10^5$ to $10^7$ at DC—an op-amp without feedback acts like a hair-trigger switch: even a $1\,\text{mV}$ mismatch drives the output hard against one supply rail. That **is** how a **comparator** works: it compares two voltages open-loop and outputs a digital-like HIGH or LOW. Put a resistive path from `OUT` back to the **inverting (`-`)** input, however, and ==negative feedback tames the raw gain completely==, letting passive resistors dictate gain, filtering, summing, integration, and buffering with remarkable precision.

## Two golden rules—and why they hold

In the linear region, the output obeys

$$v_o = A_{OL}(v_+ - v_-)$$

Solving for the differential input gives $v_+ - v_- = v_o / A_{OL}$. When $v_o$ is a few volts and $A_{OL} = 10^5$, the inputs differ by only tens of microvolts. Under negative feedback (and only then), two simplifying rules hold:

$$v_+ \approx v_- \qquad i_+ = i_- \approx 0$$

Notice that the current rule applies strictly to the **inputs**—the output pin happily sources or sinks load and feedback current.

### Core resistor topologies

- **Voltage follower (buffer):** connect `OUT` directly to `-`, apply $v_{in}$ to `+`. Then $v_o = v_{in}$ with very high input impedance and very low output impedance, isolating delicate sensors from heavy loads.
- **Inverting amplifier:** ground `+`, feed $v_{in}$ through $R_{in}$ to `-`, and connect $R_f$ from `OUT` to `-`. Because `-` sits at a **virtual ground** ($0\,\text{V}$), KCL at `-` gives $v_{in}/R_{in} = -v_o/R_f$, so

$$\frac{v_o}{v_{in}} = -\frac{R_f}{R_{in}}$$

The input impedance equals $R_{in}$ directly, and adding extra input resistors creates an **inverting summer** whose output is $-R_f\sum (v_k/R_k)$.

- **Non-inverting amplifier:** apply $v_{in}$ to `+`, and feed a voltage divider ($R_f$ from `OUT` to `-`, $R_g$ from `-` to ground) back to `-`. Setting $v_- = v_+$ gives $v_{in} = v_o R_g/(R_g + R_f)$, so

$$\frac{v_o}{v_{in}} = 1 + \frac{R_f}{R_g}$$

- **Schmitt trigger (comparator with hysteresis):** feeding a fraction of `OUT` back to the **non-inverting (`+`)** input introduces positive feedback. With resistors $R_1$ (from `OUT` to `+`) and $R_2$ (`+` to ground), the threshold jumps between $\pm V_{\text{rail}} \frac{R_2}{R_1 + R_2}$, preventing noisy slow-moving signals from chattering at a single crossing.

## What real op-amp datasheets specify

Real monolithic op-amps (such as the classic bipolar LM741, dual LM358, JFET-input TL072, or rail-to-rail CMOS MCP6002) depart from the textbook ideal in five practical ways that determine which part fits a job:

1. **Gain–bandwidth product (GBW):** internal compensation rolls off open-loop gain at $-20\,\text{dB/decade}$ above a few hertz. A $1\,\text{MHz}$ GBW op-amp configured for gain $10$ has a $-3\,\text{dB}$ closed-loop bandwidth near $100\,\text{kHz}$.
2. **Slew rate (SR):** internal current limiting caps how fast $v_o$ can change in $\text{V}/\mu\text{s}$. For a sine wave of peak amplitude $V_p$, distortion begins above the full-power bandwidth $f_{\max} = \text{SR}/(2\pi V_p)$. An LM741 ($0.5\,\text{V}/\mu\text{s}$) delivering $10\,\text{V}$ peak clips into triangles above $7.96\,\text{kHz}$.
3. **Output swing headroom:** non-rail-to-rail parts stop $1$–$2\,\text{V}$ short of `V+` and `V-`; even "rail-to-rail output" CMOS chips stay tens of millivolts inside the rails under load.
4. **Input offset voltage ($V_{OS}$) and bias current ($I_B$):** tiny transistor mismatches shift $v_+ - v_-$ by microvolts to millivolts, and bipolar inputs pull nanoamperes to microamperes through source resistors.
5. **Input common-mode range:** driving an input too close to a supply rail can cause some older chips (like the TL072) to suffer *phase reversal*, snapping the output to the opposite rail.

Always decouple `V+` and `V-` close to the package with $100\,\text{nF}$ ceramic capacitors to ground to prevent high-frequency oscillation. Never leave an unused op-amp channel inside a dual/quad package floating; wire it as a follower tied to a quiet mid-supply voltage.

## Pins, variants, and exact solver behavior

This lab includes three entries sharing the `opamp` manual: the 3-pin ideal `opamp` (`0 = +`, `1 = -`, `2 = OUT`), the 5-pin `opamp_railed` (adding `3 = V+` and `4 = V-`), and `comparator`. `OpAmpDevice` uses a fixed DC open-loop gain of **$A_{OL} = 10^5$**, infinite input impedance (zero bias current, zero offset), and zero output impedance. The ideal 3-pin part imposes **no voltage limit whatsoever**—an open-loop $1\,\text{V}$ difference predicts $100\,000\,\text{V}$—whereas `opamp_railed` clamps strictly to the voltages connected at `V+` and `V-` with zero headroom drop. Because there is no GBW roll-off and no slew-rate limit, gain remains flat at every frequency and fast steps settle instantaneously.

## Real-world failures and verification

Overdriving an input beyond the supply rails without series current-limiting resistors destroys internal ESD clamp diodes or latches up CMOS substrates. Shorting `OUT` directly to a rail or heavy capacitive load can overheat the output stage or trigger continuous oscillation. On a bench, a quick health check wires the op-amp as a unity-gain follower with a mid-supply DC input and checks that `OUT` tracks `+` within a few millivolts without buzzing on an oscilloscope.

## Hands-on verification in the simulator

1. Place an `opamp` (or `opamp_railed` powered from $\pm 12\,\text{V}$) and ground the `+` input.
2. Wire $R_{in} = 1\,\text{k}\Omega$ from a $0.2\,\text{V}$ peak, $1\,\text{kHz}$ sine source to `-`, and $R_f = 10\,\text{k}\Omega$ from `OUT` to `-`.
3. Display `OUT` on CH1 and the source on CH2 at $1\,\text{V/div}$, $200\,\mu\text{s/div}$.
4. CH1 swings to $2.0\,\text{V}$ peak ($10\times$ gain) exactly $180^\circ$ out of phase with CH2, while the `-` node stays pinned near $0\,\text{V}$ (virtual ground).

## Worked calculations

### Finite open-loop gain error

For the inverting stage above ($R_{in} = 1\,\text{k}\Omega$, $R_f = 10\,\text{k}\Omega$), ideal gain is $-10$ and the feedback factor is $\beta_f = R_{in}/(R_{in}+R_f) = 1/11$. Using the solver's exact $A_{OL} = 10^5$:

$$A_{CL} = \frac{-R_f/R_{in}}{1 + \frac{1}{A_{OL}\beta_f}} = \frac{-10}{1 + 11/10^5} = -9.9989$$

A finite gain of $10^5$ produces barely $0.011\%$ error—confirming why the golden rules are so accurate.

### Non-inverting gain and railed clipping

With $R_g = 1\,\text{k}\Omega$, $R_f = 10\,\text{k}\Omega$, and $v_{in} = 0.3\,\text{V}$:

$$v_o = \left(1 + \frac{10\,\text{k}}{1\,\text{k}}\right) \times 0.3 = 3.3\,\text{V}$$

Swap to `opamp_railed` powered from $\pm 12\,\text{V}$ and apply $v_{in} = 2.0\,\text{V}$. Ideal math asks for $+22\,\text{V}$, so the railed simulator clamps `OUT` sharply at $+12\,\text{V}$ (a real non-rail-to-rail op-amp would stop near $+10$ to $+10.5\,\text{V}$).

### Weighted inverting summer

To build $v_o = -(v_1 + 2v_2)$ with a $20\,\text{k}\Omega$ feedback resistor:

$$R_1 = \frac{R_f}{1} = 20\,\text{k}\Omega \qquad R_2 = \frac{R_f}{2} = 10\,\text{k}\Omega$$

### Comparator hysteresis band

A Schmitt trigger swinging between $+5\,\text{V}$ and $-5\,\text{V}$ with $R_1 = 10\,\text{k}\Omega$ (`OUT` to `+`) and $R_2 = 10\,\text{k}\Omega$ (`+` to ground) flips at:

$$V_{TH} = \pm 5\,\text{V} \times \frac{10}{10 + 10} = \pm 2.5\,\text{V}$$

giving a $5\,\text{V}$ noise-immune dead band.
