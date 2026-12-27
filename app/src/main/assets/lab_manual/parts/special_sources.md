# Signal and Power Sources

> Battery, solar cell, audio and microphone signals, noise, AM, FM, sweep generator and antenna.

## What they are and how they are built

A battery converts chemical energy. A solar cell is a large PN junction. A microphone turns sound into a small voltage. Radio sources copy the signals used to carry information, and an antenna picks them up as a weak voltage.

## The physics

Each gives energy to charges. In a solar cell, light frees electron and hole pairs, and the junction field separates them. In radio, information is placed on a fast [[carrier]] by changing its size or its frequency.

## The equations

Battery with internal resistance $r$ and load current $I$:

$$V = E - Ir$$

Amplitude modulation with carrier $f_c$, message $f_m$ and index $m$:

$$v = A\,(1 + m\sin 2\pi f_m t)\sin 2\pi f_c t$$

Frequency modulation with deviation $\Delta f$:

$$v = A\sin\left(2\pi f_c t + \beta\sin 2\pi f_m t\right) \qquad \beta = \frac{\Delta f}{f_m}$$

Voltages are in volts, frequencies in hertz and $t$ in seconds.

## Behaviour

- **Device battery:** default $3.7\,\text{V}$ with $0.15\,\Omega$ inside.
- **Solar cell:** current grows with the Light setting. Open voltage is about $0.6\,\text{V}$ at full light by default.
- **Audio and microphone:** small sine waves. The microphone defaults to $440\,\text{Hz}$. It does not listen to your phone microphone.
- **Noise:** irregular values, repeatable.
- **Sweep generator:** frequency rises from start to stop, then repeats.
- **Antenna:** one pin, a sine measured from ground.

## Real parts and our model

- Real batteries run down and their resistance rises.
- Real solar cell output depends on temperature and angle.
- Real sources have noise and limited current. Ours are simplified.

## Measure it here

1. Connect the battery to $10\,\Omega$. The terminal voltage is about $3.65\,\text{V}$.
2. View the AM source with CH1 on its $+$ pin, $-$ grounded, at $500\,\mu\text{s/div}$. The envelope repeats every $2\,\text{ms}$.
3. Lower the solar cell Light setting and watch the current fall.

## Worked examples

### 1. Basic

$E = 3.7\,\text{V}$, $r = 0.15\,\Omega$, $I = 1\,\text{A}$ gives $V = 3.55\,\text{V}$.

### 2. Exam style

AM with $A = 5\,\text{V}$ and $m = 0.5$ has a largest peak of $7.5\,\text{V}$ and a smallest of $2.5\,\text{V}$.

### 3. Design

FM with $\Delta f = 1500\,\text{Hz}$ and $f_m = 500\,\text{Hz}$ has $\beta = 3$. By Carson's rule the bandwidth is about $2(1500 + 500) = 4\,\text{kHz}$.

## Mistakes to watch for

- **Time/div too slow for the carrier.** The wave looks like a solid block.
- **No ground.** The signal has no reference.
- **Expecting a solar cell to give high voltage.** Put cells in series.

## Check yourself

1. What does AM change? **Answer:** The amplitude.
2. What does FM change? **Answer:** The frequency.
3. How many $0.6\,\text{V}$ cells give $3\,\text{V}$ open? **Answer:** Five.
4. Where does $Ir$ go? **Answer:** Heat inside the battery.
5. What is the period at $440\,\text{Hz}$? **Answer:** $2.27\,\text{ms}$.
