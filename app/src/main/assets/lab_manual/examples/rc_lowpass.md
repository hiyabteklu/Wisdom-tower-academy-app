# RC Low-Pass Filter

> A resistor in series and a capacitor to ground. Slow changes get through. Fast changes are mostly lost. In this circuit $R = 1\,\text{k}\Omega$, $C = 100\,\text{nF}$, and the input is a $2\,\text{V}$ peak sine at $1591.5\,\text{Hz}$.

## What is in the circuit

The source drives the resistor. The other end of the resistor is the output node. The capacitor sits between that node and ground, and the output is the voltage across the capacitor.

A capacitor is two conductors separated by an insulator. Charge does not cross the insulator. Charge $+q$ collects on one plate, an equal amount leaves the other, and an electric field builds in the gap. The voltage between the plates is proportional to the stored charge:

$$q = C\,v_C$$

$C$ is the [[capacitance]] in farads, $q$ is in coulombs, $v_C$ in volts. The energy held in the field is

$$W = \tfrac{1}{2} C v_C^2$$

## Why it filters

To change the capacitor voltage you must move charge, and all of that charge has to come through the resistor. The resistor limits how fast it can arrive.

If the input changes slowly, the capacitor has plenty of time to follow, so the output is nearly equal to the input. If the input reverses quickly, the capacitor has only started charging before the input turns around, so the output swings very little.

==The voltage across a capacitor cannot jump. It can only change as fast as current delivers charge.==

## The equation

Current through the capacitor is the rate at which its charge changes:

$$i_C = \frac{dq}{dt} = C\frac{dv_o}{dt}$$

Nothing is drawn from the output node, so the resistor current equals the capacitor current:

$$\frac{v_{in} - v_o}{R} = C\frac{dv_o}{dt}$$

Rearranged:

$$RC\frac{dv_o}{dt} + v_o = v_{in}$$

The product $\tau = RC$ has units of seconds and is called the [[time constant]]. Here

$$\tau = 1000 \times 100\times10^{-9} = 100\,\mu\text{s}$$

## Switch-on: the step response

Let the input jump from $0$ to a steady voltage $V$ at $t = 0$ with the capacitor empty. Solving the equation gives

$$v_o(t) = V\left(1 - e^{-t/\tau}\right)$$

The current starts at $V/R$, because an empty capacitor has no voltage and the whole of $V$ is across the resistor. It then dies away as the capacitor fills.

$$\begin{array}{c|c|c} t & v_o / V & \text{remaining gap} \\ \hline \tau & 0.632 & 36.8\% \\ 2\tau & 0.865 & 13.5\% \\ 3\tau & 0.950 & 5.0\% \\ 5\tau & 0.993 & 0.7\% \end{array}$$

## Sine input: gain and phase

For a steady sine of angular frequency $\omega = 2\pi f$, the capacitor has impedance $Z_C = \dfrac{1}{j\omega C}$. The circuit is then a voltage divider:

$$H(j\omega) = \frac{v_o}{v_{in}} = \frac{Z_C}{R + Z_C} = \frac{1}{1 + j\omega RC}$$

The size of $H$ is the gain, and its angle is the phase:

$$|H| = \frac{1}{\sqrt{1 + (\omega RC)^2}} \qquad \varphi = -\arctan(\omega RC)$$

The minus sign means the output lags. The capacitor voltage peaks after the input does, because it keeps rising for as long as current is still flowing in.

## The cutoff frequency

The [[cutoff frequency]] is where the resistance and the capacitor's reactance are equal, $\omega RC = 1$:

$$f_c = \frac{1}{2\pi RC} = \frac{1}{2\pi \times 1000 \times 100\times10^{-9}} = 1591.5\,\text{Hz}$$

At that frequency $|H| = 1/\sqrt{2} = 0.707$ and $\varphi = -45^\circ$. In decibels, $20\log_{10}(0.707) = -3.01\,\text{dB}$. The power delivered to a given load by this output voltage is half of what it would be at full voltage, which is why it is also called the half-power point.

$$\begin{array}{c|c|c|c} f & |H| & \text{gain (dB)} & \varphi \\ \hline 0.1 f_c & 0.995 & -0.04 & -5.7^\circ \\ f_c & 0.707 & -3.01 & -45^\circ \\ 10 f_c & 0.0995 & -20.04 & -84.3^\circ \end{array}$$

Well above cutoff, ten times the frequency gives about one tenth of the output: a fall of $20\,\text{dB}$ per decade.

## The first few hundred microseconds

The gain formula describes the circuit after it has settled. If the sine starts at $t = 0$ with an empty capacitor, the full solution at $f = f_c$ is

$$v_o(t) = 1.414\sin(\omega t - 45^\circ) + 1.0\,e^{-t/\tau} \quad \text{volts}$$

The second term is what makes $v_o(0) = 0$. It has practically gone after $5\tau = 0.5\,\text{ms}$, less than one period. So the first cycle on the scope sits slightly high, and later cycles are symmetric about zero.

## Real parts and our model

- A real resistor and capacitor have tolerances. With $\pm5\%$ and $\pm10\%$, the cutoff can be roughly $\pm15\%$ away from the calculated value.
- A real capacitor has some series resistance and inductance, and leaks a little. These matter at high frequencies or over long hold times. The model here is an ideal capacitor.
- A real signal generator often has $50\,\Omega$ output resistance, which adds to $R$. Our source has none.
- Anything connected to the output draws current and changes the filter. See the third example below.

## Measure it here

1. Open the example. CH1 is on the output, CH2 on the input.
2. Set both channels to $1\,\text{V/div}$ and time to $200\,\mu\text{s/div}$, then press Run. The screen is $2\,\text{ms}$ wide, a little over three periods.
3. The period is $T = 1/1591.5 = 628\,\mu\text{s}$, about $3.1$ divisions.
4. CH2 peaks at $2.00\,\text{V}$. CH1 peaks at $1.41\,\text{V}$.
5. CH1 crosses zero later than CH2 by $\Delta t \approx 79\,\mu\text{s}$. The phase is $360^\circ \times \Delta t / T = 45^\circ$.
6. Change the source to $159\,\text{Hz}$: the traces nearly coincide. Change it to $15.9\,\text{kHz}$: CH1 shrinks to about $0.2\,\text{V}$ and lags by almost a quarter period. Adjust time/div each time.

## Worked examples

### 1. Gain at a given frequency

Find the output peak at $f = 5\,\text{kHz}$.

$$\omega RC = 2\pi \times 5000 \times 10^{-4} = 3.14$$

$$|H| = \frac{1}{\sqrt{1 + 3.14^2}} = 0.303 \qquad v_{o,pk} = 0.303 \times 2 = 0.61\,\text{V}$$

$$\varphi = -\arctan(3.14) = -72.3^\circ$$

### 2. Design

You need $f_c = 5\,\text{kHz}$ and have a $10\,\text{nF}$ capacitor.

$$R = \frac{1}{2\pi f_c C} = \frac{1}{2\pi \times 5000 \times 10^{-8}} = 3183\,\Omega$$

The nearest common value is $3.3\,\text{k}\Omega$, which gives $f_c = 4.82\,\text{kHz}$.

### 3. Adding a load

A $1\,\text{k}\Omega$ load is connected across the capacitor. At DC the two resistors divide the input, so the gain is $0.5$. The capacitor now sees $R \parallel R_L = 500\,\Omega$:

$$f_c = \frac{1}{2\pi \times 500 \times 10^{-7}} = 3183\,\text{Hz}$$

The load halved the output and doubled the cutoff. To avoid this, make $R_L \gg R$ or put a buffer after the capacitor.

## Mistakes to watch for

- Using $f$ where $\omega$ belongs. Your cutoff comes out $2\pi$ times wrong.
- Saying the gain at cutoff is one half. The voltage gain is $0.707$; the power is one half.
- Taking the output across the resistor. That is a high-pass filter, and low frequencies disappear.
- Reading peak-to-peak as peak. The input here is $4\,\text{V}$ peak-to-peak and $2\,\text{V}$ peak.

## Check yourself

1. What is $f_c$ if $C$ is doubled? **Answer:** $\tau$ doubles, so $f_c$ halves to $796\,\text{Hz}$.
2. What is the RMS output at cutoff? **Answer:** $1.414/\sqrt{2} = 1.00\,\text{V}$.
3. What is the average power in the resistor at cutoff? **Answer:** The resistor voltage is also $1.414\,\text{V}$ peak, so $I_{rms} = 1.00\,\text{mA}$ and $P = I_{rms}^2 R = 1.0\,\text{mW}$.
4. How long does a $5\,\text{V}$ step take to reach $2.5\,\text{V}$? **Answer:** $t = \tau \ln 2 = 69.3\,\mu\text{s}$.
5. Why can the output never lag by more than $90^\circ$? **Answer:** There is one energy store, and $\arctan$ approaches but does not pass $90^\circ$.
