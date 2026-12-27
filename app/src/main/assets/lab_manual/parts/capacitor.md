# Capacitors

> A two-terminal part that stores energy in an electric field. Symbol $C$, unit farad (F). It blocks steady current and passes changing signals.

## What it is and how it is built

A capacitor is two conductors, called plates, separated by an insulator called the [[dielectric]].

- **Ceramic:** thin ceramic layers with metal between them. Small, cheap, no polarity.
- **Film:** metal on rolled or stacked plastic film. Stable, no polarity.
- **Electrolytic:** aluminium foil with a very thin oxide layer as the dielectric. Large values, but **polarised**. Reversed, it can overheat and burst.

For flat plates of area $A$ (in $\text{m}^2$) a distance $d$ (m) apart,

$$C = \frac{\varepsilon A}{d}$$

where $\varepsilon$ is the permittivity of the dielectric in F/m. A larger area or a thinner gap gives more capacitance.

## The physics

A voltage source moves electrons off one plate and onto the other. One plate is left with charge $+q$ and the other holds $-q$. Charges do not cross the insulator. An electric field forms in the gap, and that field holds the energy.

Each new bit of charge is harder to push on, because the charge already there repels it. So the voltage rises as the charge builds up.

==The voltage across a capacitor cannot jump, because charge needs time to flow.==

## The equation

Stored charge is proportional to voltage:

$$q = C v$$

with $q$ in coulombs, $v$ in volts and $C$ in farads. Current is the rate of flow of charge, so

$$i = \frac{dq}{dt} = C \frac{dv}{dt}$$

with $i$ in amperes. Moving a charge $dq$ against voltage $v$ takes work $v\,dq = C v\,dv$. Adding this up from $0$ to $V$ gives the stored energy in joules:

$$W = \int_0^V C v\,dv = \tfrac{1}{2} C V^2$$

In parallel the plate areas add. In series the voltages add:

$$C_{parallel} = C_1 + C_2 \qquad \frac{1}{C_{series}} = \frac{1}{C_1} + \frac{1}{C_2}$$

## Behaviour

### DC

Once charged, $dv/dt = 0$, so no current flows. The capacitor acts as an open circuit.

### Switch-on transient

Charge an empty capacitor through $R$ from a voltage $V$. Around the loop, $V = iR + v$. With $i = C\,dv/dt$,

$$RC\frac{dv}{dt} + v = V$$

$$v(t) = V\left(1 - e^{-t/\tau}\right) \qquad i(t) = \frac{V}{R} e^{-t/\tau} \qquad \tau = RC$$

$\tau$ is the [[time constant]] in seconds. After $1\tau$ the voltage is at $63.2\%$, and after $5\tau$ it is at $99.3\%$. Discharging through $R$ follows $v(t) = V_0 e^{-t/\tau}$.

### AC and frequency

The opposition to a sine of frequency $f$ is the [[reactance]], in ohms:

$$X_C = \frac{1}{2\pi f C}$$

High frequency means low reactance. The current **leads** the voltage by $90^\circ$. An ideal capacitor takes no average power: it stores energy and then returns it.

## Real parts and our model

- Real capacitors have tolerances, often $\pm10\%$ or $\pm20\%$ and wider for some types.
- They have a **voltage rating**. Above it the dielectric can break down.
- They have series resistance, series inductance and a small leakage current.
- Electrolytic types have polarity. Our capacitor is ideal: no polarity, no rating, no leakage.
- The simulator works in small time steps. Its default method can slightly soften fast or ringing waveforms.

## Measure it here

1. Place a $5\,\text{V}$ DC source, a $1\,\text{k}\Omega$ resistor, a $100\,\mu\text{F}$ capacitor to ground and a ground.
2. Put CH1 where the resistor meets the capacitor.
3. Set $1\,\text{V/div}$ and $50\,\text{ms/div}$, so the screen is $0.5\,\text{s} = 5\tau$.
4. Press Reset, then Run.
5. The trace starts at zero and curves upward. At $0.1\,\text{s}$, two divisions across, it reads about $3.16\,\text{V}$. It ends close to $5\,\text{V}$.
6. For AC, use a sine source with $1\,\mu\text{F}$ in series with the resistor and watch the current peak come before the capacitor voltage peak.

## Worked examples

### 1. Basic

Find the charge and energy in $470\,\mu\text{F}$ charged to $25\,\text{V}$.

$$q = 470\times10^{-6} \times 25 = 11.8\,\text{mC} \qquad W = \tfrac{1}{2} \times 470\times10^{-6} \times 25^2 = 0.147\,\text{J}$$

### 2. Exam style

A $10\,\mu\text{F}$ capacitor charges through $10\,\text{k}\Omega$ from $12\,\text{V}$. When does it reach $9\,\text{V}$?

$$\tau = 0.1\,\text{s} \qquad 9 = 12\left(1 - e^{-t/0.1}\right)$$

$$t = 0.1 \ln 4 = 139\,\text{ms}$$

### 3. Design

You want a delay of about $1\,\text{s}$ to reach half the supply, using $100\,\mu\text{F}$.

$$t = \tau \ln 2 \qquad R = \frac{1}{100\times10^{-6} \times 0.693} = 14.4\,\text{k}\Omega$$

The common value $15\,\text{k}\Omega$ gives $1.04\,\text{s}$.

## Mistakes to watch for

- **Using microfarads as farads.** The time constant comes out a million times wrong.
- **Treating a capacitor as open for AC.** The signal you thought was blocked appears on the scope.
- **Time/div far from $\tau$.** Too slow and the charging looks like a sharp step. Too fast and it looks like a straight line.
- **Swapping the series and parallel rules.** Capacitors combine the opposite way to resistors.
- **Reversing a real electrolytic.** The simulator will not warn you, but a real part can fail.

## Check yourself

1. What current flows in a fully charged capacitor on DC? **Answer:** Zero.
2. Two $10\,\mu\text{F}$ capacitors are in series. What is the total? **Answer:** $5\,\mu\text{F}$.
3. What is $X_C$ for $1\,\mu\text{F}$ at $1\,\text{kHz}$? **Answer:** $159\,\Omega$.
4. If the voltage doubles, what happens to the energy? **Answer:** It becomes four times larger.
5. A $1\,\mu\text{F}$ capacitor's voltage rises at $1000\,\text{V/s}$. What is the current? **Answer:** $1\,\text{mA}$.
