# Lab Realism Fix Status

Goal: every lab component and instrument behaves like real hardware and like Proto Circuit Simulator. The lab is used for graded university work, so accuracy matters more than speed.

**Nothing below has been compiled or run.** The build and the Lab check workflow on GitHub Actions are the next step. Expect a few compile errors to fix.

## Done (pushed to main)

| File | What changed |
| --- | --- |
| `RealOpAmpDevice.kt` | Single-pole op-amp (100 MHz GBW, 50 ohm output, smooth rail clamp), wired to `opamp_railed`. |
| `PassiveDevices.kt` | Crystal uses the Butterworth-Van Dyke model. Varistor power law. NTC beta equation. Photoresistor lux power law. Bulb hot filament with inrush. Fuse I squared t rule. |
| `AnalogExtraDevices.kt` | Transformer with magnetising inductance and winding resistance. Centre-tap from two transformers. Relay coil R-L with hysteresis. DC motor with armature inductance, back-EMF, inertia. |
| `SemiconductorDevices.kt` | BJT Early effect and base-collector junction. MOSFET channel-length modulation and subthreshold leakage. 555 real dividers and supply draw. Optocoupler photo-current source. Triode Child-Langmuir 3/2 law. |
| `SourceDevices.kt` | Triangle starts at 0 V. Sweep keeps phase continuous. Solar cell single-diode with shunt resistance. Battery sag. Band-limited noise source. |
| `NonlinearDevices.kt` | SCR and TRIAC gate trigger and holding current. Varactor voltage-dependent capacitance. Diode series resistance. Smooth tunnel diode. Switch contact resistance. |
| `MeterDevices.kt` | Voltmeter 10 Mohm input. Ohmmeter reads open circuit as OL and flags powered circuits. Ammeter burden. Frequency meter with hysteresis and timeout. |
| `LogicDevices.kt` | Audited. One-step propagation delay, 2.5 V threshold, 50 ohm output drive, Schmitt hysteresis 1.6 V and 3.4 V all match the design doc. No change needed. |
| `LabModels.kt` | Default integration is now trapezoidal. The step size already follows 1/200 of the shortest source period (`Lab2SimController.chooseDtSec`). |
| Example circuits | The 300 kHz phase-shift example already uses `opamp_railed`. |

## Remaining

| Item | Note |
| --- | --- |
| `IcDevices.kt` audit | Not read yet. Check 7805 dropout and output drive. |
| Build check | Run Lab check on GitHub Actions and send any compile error. |

## Known risks to check after the first build

1. `MosfetDevice` and `BjtDevice` were rewritten. Compare an NMOS common-source and an NPN common-emitter amplifier with Proto Circuit Simulator.
2. `TransformerDevice` sign convention for the secondary current. A 1:1 transformer with a resistor load should give secondary voltage equal to primary minus small copper drops.
3. `DcMotorDevice` back-EMF is added to the inductor branch row. Current should fall as RPM rises.
4. `TriodeDevice` builder had a redundant `vth` lookup to remove.
5. Existing tests in `LabMasterTests.kt` may assert old behaviour, for example the crystal and the fuse trip time.
6. Trapezoidal is now the default. It can ring on hard switching (diodes, relays, logic edges). If a switching circuit rings, use Backward Euler for it in Simulation settings. Older saved circuits keep whatever integration they saved.

## How to verify

1. GitHub Actions, run Lab check, send any compile error.
2. Open the 300 kHz oscillator with feedback 54, 56 and 58 kohm and compare with Proto Circuit Simulator. The frequency should move by a few kHz, not run away.
3. Bulb inrush: 5 V across a 5 V bulb should show a large initial current that falls over tens of milliseconds.
