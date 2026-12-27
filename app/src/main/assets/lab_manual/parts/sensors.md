# Sensors and Light-Dependent Resistor

> Parts that turn a physical quantity into something you can measure.

## What they are

- **Photoresistor (LDR):** a resistor whose value falls as light rises.
- **Sensor modules** (pressure, gyro, light, magnetic, proximity, temperature, humidity): two pins, OUT and GND.

## The equations

Our LDR follows

$$R = R_{dark}(1 - 0.98L) + 200$$

where $L$ is the Light setting from $0.01$ to $1$. A sensor module simply holds OUT at its **Output** setting, from $0$ to $5\,\text{V}$, above GND.

## Real parts and our model

A real LDR responds non-linearly and slowly. Real sensors need power and calibration. Ours need no supply, and you set the output by hand.

## Measure it here

1. Connect $5\,\text{V}$ to the LDR, then a $10\,\text{k}\Omega$ resistor to ground.
2. Measure the point between them.
3. Raise the Light setting. The voltage rises.

## Worked examples

### 1. Basic

$R_{dark} = 100\,\text{k}\Omega$, $L = 0.5$ gives $R = 51.2\,\text{k}\Omega$.

### 2. Exam style

In the divider above: $V = 5 \times \frac{10}{10 + 51.2} = 0.82\,\text{V}$.

### 3. Design

At $L = 1$, $R = 2.2\,\text{k}\Omega$ and $V = 4.10\,\text{V}$. A threshold of $2\,\text{V}$ separates light from dim.

## Mistakes to watch for

- **No fixed resistor.** An LDR alone across a supply gives no changing voltage.
- **Leaving GND open** on a sensor module.

## Check yourself

1. More light means more or less resistance? **Answer:** Less.
2. What sets a sensor module's voltage? **Answer:** Its Output setting.
3. Largest sensor output? **Answer:** $5\,\text{V}$.
