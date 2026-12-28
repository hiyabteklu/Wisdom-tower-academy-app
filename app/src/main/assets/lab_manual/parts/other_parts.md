# DC Motor, Memristor, Crystal, and Wire Junction

> Four distinct electrical elements covering electromechanical motion (`dc_motor`), charge-dependent memory resistance (`memristor`), frequency control (`crystal`), and schematic topology (`junction`).

## Four unrelated roles sharing the miscellaneous bin

### Brushed DC motor (`dc_motor`)

Current flowing through copper armature windings inside a permanent magnetic field produces mechanical torque $\tau = K_t I$. The instant the rotor begins spinning, those exact same copper conductors cut back across the magnetic field and act as a generator—inducing an opposing **back-EMF** $E = K_e \omega$ proportional to angular speed $\omega$ ($\text{rad/s}$). In consistent SI units, $K_t = K_e$ numerically. Applying voltage $V$ across armature resistance $R$ drives current:

$$I = \frac{V - K_e \omega}{R}$$

At standstill ($\omega = 0$), back-EMF is zero and the motor draws its huge **stall/starting current** $I_{\text{stall}} = V/R$. As the shaft accelerates, back-EMF grows and throttles current down automatically until electromagnetic torque matches friction plus external shaft load. On real hardware, always place a **flyback diode** across a unidirectional DC motor (or an H-bridge with clamp diodes for bidirectional drive) to absorb high-voltage inductive kickback from the winding inductance when switching off.

### Memristor (`memristor`)

Proposed by Leon Chua in 1971 as the fourth fundamental two-terminal passive element alongside $R$, $C$, and $L$, a **memristor** ("memory resistor") alters its resistance based on the cumulative electric charge $q(t) = \int I\,dt$ that has flowed through it—and **retains** that resistance when power is turned off. Physical titanium-dioxide ($\text{TiO}_2$) thin-film devices shift oxygen vacancies between conductive and insulating regions under an electric field, tracing a distinctive pinched hysteresis loop on an AC $I$–$V$ plot.

### Quartz crystal resonator (`crystal`)

A thin slice of piezoelectric quartz cut at a precise crystal angle vibrates mechanically at an extraordinarily stable natural frequency (typically $32.768\,\text{kHz}$ for watches or $4$–$40\,\text{MHz}$ for microcontrollers). Electrically, a real crystal behaves like a high-$Q$ ($Q = 10^4$ to $10^6$) series RLC branch shunted by holder capacitance $C_0$, giving part-per-million frequency accuracy far tighter than any RC oscillator.

> **Critical simulator caveat:** `CrystalDevice` in `AnalogExtraDevices.kt` does **not** simulate a resonant RLC quartz crystal. It stamps a simplified time-varying conductance (`qFactor / 40.0` modulated by $\sin 2\pi f t$), acting roughly like a small fluctuating resistor of tens of ohms. **Do not use it to build or test Pierce/Colpitts crystal oscillators inside this simulator.**

### Wire junction (`junction`)

A single-pin electrical tie node marking explicitly that crossing wires share one copper net. In schematic drawing, two lines crossing perpendicular **without** a junction dot stay completely insulated from one another; dropping a `junction` binds them together (`NoOpDevice` in the solver, purely topological).

## Solver physics verified from `PassiveDevices.kt` and `AnalogExtraDevices.kt`

- **`DcMotorDevice`:** defaults **$R = 5.0\,\Omega$**, **$K_e = K_t = 0.05\,\text{V/(rad/s)}$**, rotor inertia **$J = 0.005\,\text{kg}\cdot\text{m}^2$**, viscous friction **$b = 0.002\,\text{N}\cdot\text{m}\cdot\text{s/rad}$**, speed clamped to $\pm 5000\,\text{rad/s}$. Omits armature winding inductance (no inductive kickback spike) and commutator brush arc noise.
- **`MemristorDevice`:** internal state $x \in [0, 1]$ initializes at **`0.5`** and updates every step by $\Delta x = I\,\Delta t \times 25.0$. Instantaneous resistance interpolates linearly between $R_{\text{off}}$ and $R_{\text{on}}$:

$$R(x) = R_{\text{off}}(1 - x) + R_{\text{on}} x$$

Current entering pin `1` toward pin `2` increases $x$, lowering resistance toward $R_{\text{on}}$; reversing current raises it back toward $R_{\text{off}}$.
- **`CrystalDevice`:** simplified sinusoidal conductance modulator only (no piezoelectric resonance or phase shift).

## Watching back-EMF reduce motor current live

1. Connect a $12.0\,\text{V}$ DC source in series with an `ammeter` across a default `dc_motor`.
2. At $t = 0$, the shaft is stopped ($\omega = 0$), so current spikes immediately to **$2.40\,\text{A}$**.
3. Let the simulation run several seconds (use a larger time step since the mechanical time constant is $\tau_m = JR/(bR + K_e^2) = 2.0\,\text{s}$). As the rotor accelerates toward $48\,\text{rad/s}$ ($\approx 458\,\text{RPM}$), back-EMF climbs to $2.40\,\text{V}$ and steady current settles smoothly at **$1.92\,\text{A}$**.

## Worked calculations

### Complete DC motor steady-state check

At steady speed ($\dot{\omega} = 0$), motor torque balances viscous friction: $K_e I = b\omega$. Substituting $I = (V - K_e \omega)/R$:

$$\omega_{\text{ss}} = \frac{K_e V}{b R + K_e^2} = \frac{0.05 \times 12.0}{(0.002)(5.0) + (0.05)^2} = \frac{0.60}{0.0125} = 48.0\,\text{rad/s}$$

Converting to revolutions per minute:

$$\text{RPM} = 48.0 \times \frac{60}{2\pi} = 458.4\,\text{RPM}$$

Back-EMF reaches $E = 0.05 \times 48.0 = 2.40\,\text{V}$, so current settles at $I_{\text{ss}} = (12.0 - 2.40)/5.0 = 1.92\,\text{A}$. Checking power conservation: electrical input $12.0 \times 1.92 = 23.04\,\text{W}$ splits cleanly between copper heating ($I^2 R = 1.92^2 \times 5 = 18.43\,\text{W}$) and shaft friction power ($E I = b\omega^2 = 4.61\,\text{W}$).

### Initial memristor resistance

With $R_{\text{on}} = 100\,\Omega$, $R_{\text{off}} = 10\,\text{k}\Omega$, and initial state $x = 0.5$:

$$R(0.5) = 10000(0.5) + 100(0.5) = 5.05\,\text{k}\Omega$$

### Supply sizing lesson

Powering a real DC motor from a current-limited supply set just above its $1.92\,\text{A}$ running current can prevent the shaft from ever breaking free of stall ($2.40\,\text{A}$ needed at start)—always budget for **stall/inrush current** or implement soft-start PWM ramping.
