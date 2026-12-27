# Inputs, Indicators and Loads

> Logic input and probe, lamps, buzzer, fuse and displays: the parts that let you drive a circuit and see what it does.

## What they are and how they are built

- **Logic input:** a switchable source of $0$ or $5\,\text{V}$.
- **Logic probe:** shows 0 or 1 for a node.
- **Bulb:** a thin tungsten filament in a glass envelope.
- **Buzzer:** a coil or piezo disc that vibrates to make sound.
- **Fuse:** a thin conductor that melts when the current is too high.
- **Displays:** LEDs shaped as segments or bars.

## The physics

Current through resistance makes heat. In a bulb the heat makes the filament glow, and its resistance rises as it warms. In a fuse the heat melts the link. A buzzer turns electrical energy into motion of air.

## The equations

$$I = \frac{V}{R} \qquad P = I^2 R$$

with $V$ in volts, $I$ in amperes, $R$ in ohms and $P$ in watts.

Our bulb resistance rises with brightness $b$ from 0 to 1:

$$R = R_{cold}(1 + 0.8\,b)$$

## Behaviour in this simulator

- **Logic input:** $50\,\Omega$ output. The probe reads 1 at $2.5\,\text{V}$ or more.
- **Bulb:** default $20\,\Omega$ cold and $5\,\text{V}$ rated. It shows brightness in percent.
- **Buzzer:** default $32\,\Omega$. It shows ON when the voltage size reaches $2\,\text{V}$.
- **Fuse:** $0.05\,\Omega$ until the current stays above its rating for about $2\,\text{ms}$. Then it is open until Reset.
- **7-segment display:** pins a to g, each lit by a HIGH. The segments are referenced to ground.
- **14-segment and LED bar:** each input lights its own segment.

## Real parts and our model

- Real displays need current limiting resistors and are common anode or common cathode.
- A cold real filament has far lower resistance than a hot one, often ten times.
- Real fuses take longer to blow at small overloads.

## Measure it here

1. Connect $5\,\text{V}$ across the bulb. It settles near $36\,\Omega$ and about $139\,\text{mA}$.
2. Put a fuse rated $0.1\,\text{A}$ in series and reset. It blows.
3. Raise the rating to $1\,\text{A}$ and reset. The bulb stays lit.
4. Wire seven logic inputs to the display. Set a, b and c HIGH to show 7.

## Worked examples

### 1. Basic

A $32\,\Omega$ buzzer on $3\,\text{V}$ draws $94\,\text{mA}$.

### 2. Exam style

A $12\,\text{V}$, $24\,\text{W}$ load needs a fuse.

$$I = \frac{24}{12} = 2\,\text{A}$$

### 3. Design

Choose a rating above normal current with margin, such as $3\,\text{A}$, and check the wiring can carry it.

## Mistakes to watch for

- **Fuse in parallel.** It shorts the load and blows.
- **Forgetting Reset after a blown fuse.** It stays open.
- **Wrong segment order.** The digit looks scrambled.
- **Driving a heavy load from a logic output.** Use a transistor.

## Check yourself

1. Which segments show 1? **Answer:** b and c.
2. Where does a fuse go? **Answer:** In series.
3. What does the probe show at $2\,\text{V}$? **Answer:** 0.
4. Why does a bulb draw more at switch-on? **Answer:** The cold filament has lower resistance.
5. What is the power of $100\,\text{mA}$ in $36\,\Omega$? **Answer:** $0.36\,\text{W}$.
