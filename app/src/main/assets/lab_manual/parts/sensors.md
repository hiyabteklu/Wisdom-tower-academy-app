# Photoresistors and Analog Sensor Modules

> Transducers that turn physical variables—light, temperature, pressure, magnetic field, angular rate, humidity, or proximity—into electrical resistance or voltage. Covers `photoresistor` (LDR) plus the seven two-pin analog sensor blocks (`sensor_pressure`, `sensor_gyro`, `sensor_light`, `sensor_magnetic`, `sensor_proximity`, `sensor_temperature`, `sensor_humidity`).

## Converting physical worlds into measurable voltage

Because op-amps, comparators, and microcontroller ADCs read **voltage**, every sensor circuit ends by translating a physical effect into a clean voltage change:

- **Photoresistor / Light-Dependent Resistor (`photoresistor`):** a meandering track of cadmium sulfide ($\text{CdS}$) semiconductor deposited on a ceramic disc under a clear resin window. In darkness, few free charge carriers exist and resistance sits in the tens of kilohms to megohms. When visible photons strike the CdS surface, their energy promotes electrons into the conduction band, slashing resistance down to a few hundred ohms to a few kilohms. Because resistance alone cannot drive a comparator input, an LDR **must sit inside a voltage divider** paired with a fixed resistor.
- **Integrated analog sensor modules:** real MEMS barometers, Hall-effect magnetic sensors, thermistors/IC thermometers, humidity bridges, ultrasonic/IR proximity modules, and gyroscopes contain internal sensing elements, bridge amplifiers, and calibration circuitry that output a scaled DC voltage (commonly $0$–$3.3\,\text{V}$ or $0$–$5\,\text{V}$).

## Exact formulas in `PassiveDevices.kt` and `SourceDevices.kt`

### Simulated LDR curve

Real CdS photoresistors obey an approximate inverse power law ($R \propto E^{-\gamma}$, with $\gamma \approx 0.7$–$0.9$) and respond slowly over tens of milliseconds to seconds (showing noticeable lag when lights snap off). Here, `photoresistor` uses a simplified **linear blend** controlled by the `Light` parameter $L \in [0.01, 1.0]$:

$$R(L) = R_{\text{dark}}\,(1 - 0.98\,L) + 200\,\Omega$$

Notice how clean the endpoints are for default $R_{\text{dark}} = 100\,\text{k}\Omega$: near darkness ($L = 0.01$) gives $99.2\,\text{k}\Omega$, half light ($L = 0.50$) gives $51.2\,\text{k}\Omega$, and full brightness ($L = 1.00$) drops to **$2.20\,\text{k}\Omega$**.

### Two-pin sensor blocks

All seven module parts (`sensor_pressure`, `sensor_gyro`, `sensor_light`, `sensor_magnetic`, `sensor_proximity`, `sensor_temperature`, `sensor_humidity`) share the exact same electrical model: an **ideal DC voltage source** across pins `OUT` and `GND` holding the user-adjusted `value` parameter clamped between **`0.0 V` and `5.0 V`** (default **$2.5\,\text{V}$**, except `sensor_proximity` which defaults to **$0.0\,\text{V}$**).

Real modules require regulated power pins (`VCC`, `GND`), decoupling capacitors, and datasheet transfer equations (plus warm-up drift and self-heating error). Inside the lab, they act as convenient calibrated test voltages so you can focus on designing the downstream amplifier, comparator, ADC, or alarm logic—just remember never to leave `GND` floating!

## Practical divider wiring and failure checks

Place the LDR in the **top leg** (between $+5\,\text{V}$ and the output node) and a fixed pull-down resistor $R_{\text{fix}}$ in the **bottom leg** (to `GND`) when you want output voltage to **rise** with brighter light; swap them if you want voltage to rise in darkness (e.g., automatic dusk-to-dawn streetlight trigger). Pick $R_{\text{fix}}$ close to the geometric mean $\sqrt{R_{\text{min}}\,R_{\text{max}}}$ to maximize voltage swing across your working range. Never apply excessive power across a real small 5 mm CdS cell (typical dissipation limit $90$–$100\,\text{mW}$), and note that CdS contains toxic cadmium (restricted in many RoHS consumer products—modern designs often favor silicon photodiodes or ambient-light ICs instead).

## Bench exercise in the simulator

1. Build a light-sensing divider: $+5.0\,\text{V}$ to a default `photoresistor` ($R_{\text{dark}} = 100\,\text{k}\Omega$), bottom pin to a fixed $R_{\text{fix}} = 10\,\text{k}\Omega$ going to `GND`.
2. Monitor the midpoint junction with a voltmeter or probe.
3. Sweep `Light` from $0.01$ through $0.50$ to $1.00$: midpoint voltage climbs smoothly from **$0.46\,\text{V}$** through **$0.82\,\text{V}$** up to **$4.10\,\text{V}$**.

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
