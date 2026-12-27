# Varistor and Spark Gap

> Parts that protect a circuit from high voltage.

## What they are

- **Varistor (MOV):** almost open until the voltage passes its clamp value, then holds it near that value.
- **Spark gap:** open until it strikes, then nearly a short.

## The equations

Varistor above its clamp voltage $V_c$:

$$I = \frac{|V| - V_c}{10\,\Omega}$$

Spark gap once struck:

$$R = 2\,\Omega$$

## Behaviour

- The varistor works in both directions and stops conducting when the voltage falls below $V_c$.
- The spark gap stays on until its current drops below $1\,\text{mA}$.

## Real parts and our model

Real parts wear out, have response delays and limits on surge energy. Ours never fail.

## Measure it here

1. Connect $24\,\text{V}$, a $1\,\text{k}\Omega$ resistor, then the varistor ($12\,\text{V}$) to ground.
2. The varistor holds about $12.1\,\text{V}$.
3. Lower the source to $10\,\text{V}$. All of it now appears across the varistor.

## Worked examples

### 1. Basic

Current above: $(24 - 12.12)/1000 = 11.9\,\text{mA}$.

### 2. Exam style

A $100\,\text{V}$ spark gap on $200\,\text{V}$ with $1\,\text{k}\Omega$ strikes and drops about $0.4\,\text{V}$.

### 3. Design

On a $12\,\text{V}$ rail, choose a clamp above $12\,\text{V}$, such as $18\,\text{V}$.

## Mistakes to watch for

- **No series resistor or fuse.** Nothing limits the surge current.
- **Clamp below the normal supply.** It conducts all the time.

## Check yourself

1. Which clamps and which shorts? **Answer:** Varistor clamps, spark gap shorts.
2. Does a varistor care about polarity? **Answer:** No.
3. How does a spark gap turn off? **Answer:** Its current falls below the holding level.
