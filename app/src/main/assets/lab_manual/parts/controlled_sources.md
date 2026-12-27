# Controlled Sources

> Sources whose output depends on a voltage or current elsewhere.

## What they are

Each has output pins O+ and O- and control pins C+ and C-.

- **VCVS:** voltage controls voltage.
- **VCCS:** voltage controls current.
- **CCVS:** current controls voltage.
- **CCCS:** current controls current.

## The equations

$$V_o = A V_c \qquad I_o = g_m V_c$$

$$V_o = r_m I_c \qquad I_o = \beta I_c$$

## Behaviour

- Voltage-controlled types draw no current at C+ and C-.
- Current-controlled types act as a plain wire from C+ to C-, so put them **in series** with the current.
- Output current flows from O+ to O- **inside** the source, as in SPICE. A load from O+ to ground, with O- grounded, sees a negative voltage.

## Real parts and our model

These are ideal. They have no supply limits, bandwidth or saturation. They are used to model transistors and amplifiers.

## Measure it here

1. Connect $5\,\text{V}$, a $1\,\text{k}\Omega$ resistor, then C+ of a CCVS. Ground C-.
2. Ground O- and put a $1\,\text{k}\Omega$ load from O+ to ground.
3. With $r_m = 100\,\Omega$, O+ reads $0.5\,\text{V}$.

## Worked examples

### 1. Basic

VCVS with $A = 2$ and $V_c = 3\,\text{V}$ gives $6\,\text{V}$.

### 2. Exam style

VCCS, $g_m = 10\,\text{mS}$, $V_c = 1\,\text{V}$, $1\,\text{k}\Omega$ load: $V_o = -10\,\text{V}$.

### 3. Design

For a CCCS output of $10\,\text{mA}$ from $2\,\text{mA}$ control, set $\beta = 5$.

## Mistakes to watch for

- **Putting a current sense across a source.** It is a short circuit.
- **Forgetting the sign** of the output current.

## Check yourself

1. Which models a BJT best? **Answer:** CCCS.
2. Unit of $g_m$? **Answer:** Siemens.
3. Do VCVS control pins draw current? **Answer:** No.
