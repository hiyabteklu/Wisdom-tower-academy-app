# Photoresistors and Analog Sensor Modules

> Transducers that turn physical variables—light, temperature, pressure, magnetic field, angular rate, humidity, or proximity—into electrical resistance or voltage. Covers photoresistor (LDR) plus the seven two-pin analog sensor blocks (sensor_pressure, sensor_gyro, sensor_light, sensor_magnetic, sensor_proximity, sensor_temperature, sensor_humidity).

## Converting physical worlds into measurable voltage

Because op-amps, comparators, and microcontroller ADCs read **voltage**, every sensor circuit ends by translating a physical effect into a clean voltage change:

- **Photoresistor / Light-Dependent Resistor (photoresistor):** a meandering track of cadmium sulfide ($\text{CdS}$) semiconductor deposited on a ceramic disc under a clear resin window. In darkness, few free charge carriers exist and resistance sits in the tens of kilohms to megohms. When visible photons strike the CdS surface, their energy promotes electrons into the conduction band, slashing resistance down to a few hundred ohms to a few kilohms. Because resistance alone cannot drive a comparator input, an LDR **must sit inside a voltage divider** paired with a fixed resistor.
- **Integrated analog sensor modules:** real MEMS barometers, Hall-effect magnetic sensors, thermistors/IC thermometers, humidity bridges, ultrasonic/IR proximity modules, and gyroscopes contain internal sensing elements, bridge amplifiers, and calibration circuitry that output a scaled DC voltage (commonly $0$–$3.3\,\text{V}$ or $0$–$5\,\text{V}$).

## Practical observation in the Virtual Lab

Place the LDR in the **top leg** (between $+5\,\text{V}$ and the output node) and a fixed pull-down resistor $R_{\text{fix}}$ in the **bottom leg** (to GND) when you want output voltage to **rise** with brighter light; swap them if you want voltage to rise in darkness (e.g., automatic dusk-to-dawn streetlight trigger). Pick $R_{\text{fix}}$ close to the geometric mean $\sqrt{R_{\text{min}}\,R_{\text{max}}}$ to maximize voltage swing across your working range. Never apply excessive power across a real small 5 mm CdS cell (typical dissipation limit $90$–$100\,\text{mW}$), and note that CdS contains toxic cadmium (restricted in many RoHS consumer products—modern designs often favor silicon photodiodes or ambient-light ICs instead).

## Bench exercise in the Virtual Lab

1. Build a light-sensing divider: $+5.0\,\text{V}$ to a default photoresistor ($R_{\text{dark}} = 100\,\text{k}\Omega$), bottom pin to a fixed $R_{\text{fix}} = 10\,\text{k}\Omega$ going to GND.
2. Monitor the midpoint junction with a voltmeter or probe.
3. Sweep Light from $0.01$ through $0.50$ to $1.00$: midpoint voltage climbs smoothly from **$0.46\,\text{V}$** through **$0.82\,\text{V}$** up to **$4.10\,\text{V}$**.

## Worked numbers

### Mid-light resistance and divider node

At $R_{\text{dark}} = 100\,\text{k}\Omega$ and $L = 0.50$:

$$R = 100\,\text{k}\Omega\,(1 - 0.98 \times 0.50) + 200\,\Omega = 51.20\,\text{k}\Omega$$

Paired with $R_{\text{fix}} = 10\,\text{k}\Omega$ on $5.0\,\text{V}$:

$$V_{\text{out}} = 5.0 \times \frac{10.0}{10.0 + 51.20} = 0.817\,\text{V}$$

### Full-light voltage and comparator trip point

At $L = 1.00$, $R = 2.20\,\text{k}\Omega$:

$$V_{\text{out}} = 5.0 \times \frac{10.0}{10.0 + 2.20} = 4.098\,\text{V}$$

Setting a downstream comparator (or Schmitt trigger) threshold near **$2.0\,\text{V}$** sits cleanly inside the transition band, switching reliably between dim and bright lighting—solving $5 \times 10/(10 + R) = 2.0$ gives $R = 15.0\,\text{k}\Omega$, corresponding to $L \approx 0.869$.

## Check yourself

1. An LDR is placed in the upper leg of a divider and a fixed resistor is connected from the midpoint to ground. What happens to midpoint voltage as the LDR resistance falls in brighter light? **Answer:** The midpoint voltage rises.
2. A $10\,\text{k}\Omega$ fixed resistor is connected below an LDR of $10\,\text{k}\Omega$ across $5\,\text{V}$. Find the midpoint voltage. **Answer:** $2.5\,\text{V}$, because the two equal resistances divide the supply equally.
