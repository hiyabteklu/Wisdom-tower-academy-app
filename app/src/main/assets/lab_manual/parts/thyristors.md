# SCR, TRIAC and DIAC

> Semiconductor switches that stay on once triggered. Used to control power.

## What they are and how they are built

They are stacks of P and N silicon layers.

- **SCR:** anode (A), cathode (K), gate (G). Conducts one way.
- **TRIAC:** MT1, MT2, gate. Conducts both ways.
- **DIAC:** two pins. Conducts both ways after a breakover voltage.

## The physics

An SCR behaves like two transistors, each feeding the other's base. A small gate current starts the loop, and it then keeps itself on. It stops only when the current falls too low. This is [[latching]].

## The equations

After triggering, with supply $V_s$ and load $R_L$:

$$I = \frac{V_s}{R_L + R_{on}}$$

Our $R_{on}$ is $0.5\,\Omega$ for SCR and TRIAC. For a lamp fired at angle $\alpha$ on half a sine of peak $V_p$, the SCR average load voltage is

$$V_{avg} = \frac{V_p}{2\pi}(1 + \cos\alpha)$$

## Behaviour

- **DC:** once on, removing the gate signal does not turn it off.
- **Switch-on:** the SCR needs the gate about $0.65\,\text{V}$ above the cathode and the anode about $0.7\,\text{V}$ above it.
- **AC:** an SCR turns off each time the current reaches zero.
- **TRIAC:** triggered by either gate polarity relative to MT1. In our model it drops out when the voltage across it is under $0.05\,\text{V}$, which means below about $100\,\text{mA}$. Use a load of $100\,\Omega$ or less.
- **DIAC:** default breakover $30\,\text{V}$, then about $10\,\Omega$.

## Real parts and our model

Real devices have holding and latching currents, about $1.5\,\text{V}$ on-state drop, and can false trigger on fast voltage steps. Our model has none of the last two.

## Measure it here

1. Connect $12\,\text{V}$, then $100\,\Omega$, then the SCR anode. Ground the cathode.
2. Feed the gate from a second $5\,\text{V}$ source through a push button and $1\,\text{k}\Omega$.
3. Press and release. The anode stays near $0\,\text{V}$: it remains on.
4. Break the anode supply with a switch. It turns off.

## Worked examples

### 1. Basic

$12\,\text{V}$ into $100\,\Omega$ gives about $119\,\text{mA}$.

### 2. Exam style

$V_p = 325\,\text{V}$, $\alpha = 90^\circ$ gives $V_{avg} = 51.7\,\text{V}$.

### 3. Design

Gate resistor from $5\,\text{V}$: our gate is $500\,\Omega$, so $1\,\text{k}\Omega$ puts $1.67\,\text{V}$ on it, enough to trigger.

## Mistakes to watch for

- **Expecting it to turn off with the gate.** It will not.
- **No load resistor.** The current is huge.
- **SCR in an AC circuit expecting both halves.** It gives one.

## Check yourself

1. Which conducts both ways? **Answer:** TRIAC and DIAC.
2. How do you turn off an SCR? **Answer:** Remove the anode current.
3. What is $V_{avg}$ at $\alpha = 0$? **Answer:** $V_p/\pi$.
4. Does a DIAC have a gate? **Answer:** No.
5. What is latching? **Answer:** Staying on after the trigger ends.
