# Lab Realism Fix Status

Goal: every lab component and instrument behaves like real hardware and like Proto Circuit Simulator. The lab is used for graded university work, so accuracy matters more than speed.

**Nothing below has been compiled or run.** The build and the Lab check workflow on GitHub Actions are the next step once all fixes land. Expect a few compile errors to fix.

## Done (pushed to main)

| File | What changed |
| --- | --- |
| `RealOpAmpDevice.kt` | Single-pole op-amp (100 MHz GBW, 50 ohm output, smooth rail clamp), wired to `opamp_railed`. Earlier commit. |
| `PassiveDevices.kt` | Crystal now uses the Butterworth-Van Dyke model. Varistor uses the power-law I = I0 (V/Vn)^alpha. NTC thermistor uses the beta equation. Photoresistor uses the lux power law. Bulb has a hot filament that heats and cools (inrush current). Fuse uses an I squared t melting rule. |
| `AnalogExtraDevices.kt` | Transformer has magnetising inductance (blocks DC) and winding resistance. Centre-tap transformer built from two of them. Relay coil is an R-L branch with hysteresis. DC motor has armature inductance, back-EMF and rotor inertia. |
| `SemiconductorDevices.kt` | BJT has the Early effect and a base-collector junction (saturation is natural). MOSFET has channel-length modulation, subthreshold leakage and source/drain swap. 555 has the always-present 5k divider and 6 mA supply draw. Optocoupler is a photo-current source with a saturation knee. Triode uses the Child-Langmuir 3/2 law. |
| `SourceDevices.kt` | Triangle wave now starts at 0 V. Sweep generator keeps phase continuous across sweeps. Solar cell is a single-diode model with shunt resistance and light-scaled photocurrent. Sources report power. |

## Remaining

| File | Planned fix |
| --- | --- |
| `NonlinearDevices.kt` | SCR and TRIAC holding current and gate trigger current. Varactor voltage-dependent capacitance. Tunnel diode smoothing. Switch contact resistance. Diode series resistance and junction capacitance. Zener temperature-independent knee check. |
| `MeterDevices.kt` | Ohmmeter must not inject current into a powered circuit. Voltmeter 10 Mohm input. Frequency meter gate time. |
| `LogicDevices.kt` and `IcDevices.kt` | Audit only: propagation delay, logic thresholds, output drive strength, 7805 dropout. |
| Solver | Default time step and integration method. The app still defaults to backward Euler at 5 us, which damps oscillators. Trapezoidal with a step of 1/100 of the fastest period is the fix. |
| Example circuits | Switch the 300 kHz phase-shift example to `opamp_railed`. |

## Known risks to check after the first build

1. `MosfetDevice` and `BjtDevice` were rewritten. Compare an NMOS common-source and an NPN common-emitter amplifier with Proto Circuit Simulator.
2. `TransformerDevice` sign convention for the secondary current. Check a 1:1 transformer with a resistor load: secondary voltage should equal primary voltage minus small copper drops.
3. `DcMotorDevice` back-EMF is added to the inductor branch row. Check that current falls as RPM rises.
4. `TriodeDevice` builder had a redundant `vth` lookup that should be removed.
5. Existing unit tests in `LabMasterTests.kt` may assert old behaviour, for example the crystal and the fuse trip time.

## How to verify

1. GitHub Actions, run Lab check, send me any compile error.
2. Open the 300 kHz oscillator with feedback 54, 56 and 58 kohm and compare with Proto Circuit Simulator. The frequency should move by a few kHz, not run away.
3. Bulb inrush: 5 V across a 5 V bulb should show a large initial current that falls over tens of milliseconds.
