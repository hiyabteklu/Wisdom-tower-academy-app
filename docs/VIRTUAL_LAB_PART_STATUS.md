# Virtual Lab Part Status

Honest audit generated from `PartCatalog.kt`, `data/lab/sim/devices/*.kt`, `data/lab/manual/*.kt`, `ui/lab/LabSymbols.kt`, and `app/src/test/java/com/wisdomtower/academy/lab/`.

**Important:** This container has no JDK, Kotlin compiler, or Gradle. Unit tests are written and ready, **NOT executed on JVM here**. Run **GitHub → Actions → Lab check** after pushing to verify.

- Total catalog parts: **154**
- Missing simulator builders: **0**
- Missing offline manuals: **0**
- Missing drawer categories: **11**
- Worked examples: **18**
- Examples referenced in `LabMasterTests.kt`: **10/18**

| Part ID | Display Name | Category | Sim File | Manual | Symbol | Status |
| --- | --- | --- | --- | --- | --- | --- |
| `ground` | Ground | BASIC | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `junction` | Junction | BASIC | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `resistor` | Resistor | BASIC | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `capacitor` | Capacitor | BASIC | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `inductor` | Inductor | BASIC | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `dc_source` | DC Voltage | BASIC | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `device_battery` | Device Battery | SOURCES | `SourceDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `rail` | Power Rail | BASIC | `SourceDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `spst_switch` | SPST Switch | BASIC | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `led` | LED | BASIC | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `rgb_led` | RGB LED | DIODES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `diode` | Diode | BASIC | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `probe` | Probe | BASIC | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `voltmeter` | Voltmeter | BASIC | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `ammeter` | Ammeter | BASIC | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `current_source` | DC Current | SOURCES | `SourceDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `ac_source` | AC Sine | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `audio_input` | Audio Signal | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `microphone` | Microphone Input | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `square_source` | Square Wave | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `triangle_source` | Triangle Wave | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `sawtooth_source` | Sawtooth Wave | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `pulse_source` | Pulse Source | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `noise_source` | Noise Source | SOURCES | `SourceDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `am_source` | AM Source | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `fm_source` | FM Source | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `wobbulator` | Sweep Gen | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `solar_cell` | Solar Cell | SOURCES | `SourceDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `antenna` | Antenna | SOURCES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `potentiometer` | Potentiometer | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `bulb` | Bulb | PASSIVE | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `buzzer` | Buzzer | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `fuse` | Fuse | PASSIVE | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `thermistor` | Thermistor NTC | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `photoresistor` | Photoresistor | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `varistor` | Varistor | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `memristor` | Memristor | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `crystal` | Crystal | PASSIVE | `PassiveDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `push_switch` | Push Button | SWITCHES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `spdt_switch` | SPDT Switch | SWITCHES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `dpdt_switch` | DPDT Switch | SWITCHES | `NonlinearDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `relay` | Relay | SWITCHES | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `schottky` | Schottky | DIODES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `zener` | Zener Diode | DIODES | `Simulator.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `varactor` | Varactor | DIODES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `photodiode` | Photodiode | DIODES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `diode_bridge` | Bridge Rectifier | DIODES | `NonlinearDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `tunnel_diode` | Tunnel Diode | DIODES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `scr` | SCR | DIODES | `NonlinearDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `diac` | DIAC | DIODES | `NonlinearDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `triac` | TRIAC | DIODES | `NonlinearDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `npn` | NPN BJT | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `pnp` | PNP BJT | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `darlington_npn` | Darlington NPN | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `darlington_pnp` | Darlington PNP | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `nmos` | NMOS FET | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `pmos` | PMOS FET | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `optocoupler` | Optocoupler | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `triode` | Triode Tube | TRANSISTORS | `SemiconductorDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `opamp` | Op-Amp (Ideal) | ANALOG | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `opamp_railed` | Op-Amp (Railed) | ANALOG | `SemiconductorDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `timer_555` | 555 Timer | ANALOG | `SemiconductorDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `vcvs` | VCVS | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `vccs` | VCCS | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ccvs` | CCVS | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `cccs` | CCCS | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `transformer` | Transformer | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `transformer_ct` | CT Transformer | ANALOG | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `logic_in` | Logic Input | DIGITAL | `LogicDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `logic_out` | Logic Probe | DIGITAL | `LogicDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `gate_not` | NOT Gate | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_buf` | Buffer | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `schmitt_not` | Schmitt NOT | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `schmitt_nand` | Schmitt NAND | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_and2` | AND (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_or2` | OR (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_nand2` | NAND (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_nor2` | NOR (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_xor2` | XOR (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_xnor2` | XNOR (2-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_and4` | AND (4-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_or4` | OR (4-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_nand4` | NAND (4-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `gate_nor4` | NOR (4-in) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ff_d` | D Flip-Flop | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ff_jk` | JK Flip-Flop | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ff_t` | T Flip-Flop | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `latch_sr` | SR Latch | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `counter_4` | 4-Bit Counter | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sipo_4` | SIPO 4-Bit | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `piso_4` | PISO 4-Bit | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `mux_2` | MUX 2:1 | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `demux_2` | DEMUX 1:2 | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `full_adder` | Full Adder | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `bcd_7seg` | BCD to 7-Seg | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `seven_seg` | 7-Seg Display | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `fourteen_seg` | 14-Segment Display | DIGITAL | `LogicDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `led_bar` | LED Bar (8) | DIGITAL | `LogicDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `adc_4` | 4-Bit ADC | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `dac_4` | 4-Bit DAC | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `reg_7805` | 7805 (+5V) | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `reg_7812` | 7812 (+12V) | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `reg_78xx` | 78xx Reg | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `reg_ams1117` | AMS1117 LDO | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `tl431` | TL431 Ref | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ad633` | AD633 Mult | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `monostable` | Monostable | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4017` | 4017 Decade | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7485` | 7485 Compare | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4016` | 4016 Analog SW | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4051` | 4051 8:1 Analog MUX | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4052` | 4052 Dual 4:1 MUX | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4053` | 4053 Triple SPDT MUX | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7493` | 7493 Counter | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4511` | 4511 BCD-7Seg | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7401` | 7401 NAND OC | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7402` | 7402 NOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7404` | 7404 Hex NOT | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7408` | 7408 AND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7409` | 7409 AND OC | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7410` | 7410 3-NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7411` | 7411 3-AND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7414` | 7414 Sch NOT | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7420` | 7420 4-NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7421` | 7421 4-AND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7424` | 7424 Sch NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7427` | 7427 3-NOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7432` | 7432 OR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7440` | 7440 NAND Buf | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_7486` | 7486 XOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4001` | 4001 NOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4002` | 4002 4-NOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4011` | 4011 NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4012` | 4012 4-NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4013` | 4013 D-FF | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4025` | 4025 3-NOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4030` | 4030 XOR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4043` | 4043 SR Latch | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4071` | 4071 OR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4072` | 4072 4-OR | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4081` | 4081 AND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ic_4093` | 4093 Sch NAND | ICS | `IcDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `ohmmeter` | Ohmmeter | METERS | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `frequency_meter` | Frequency Meter | METERS | `MeterDevices.kt` | Yes | Dedicated | Audit-OK (needs JVM run) |
| `text_label` | Text Label | METERS | `MeterDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `dc_motor` | DC Motor | SPECIAL | `AnalogExtraDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `spark_gap` | Spark Gap | SPECIAL | `NonlinearDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_pressure` | Pressure Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_gyro` | Gyroscope Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_light` | Light Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_magnetic` | Magnetic Field Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_proximity` | Proximity Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_temperature` | Temperature Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
| `sensor_humidity` | Humidity Sensor | SPECIAL | `SourceDevices.kt` | Yes | Shared/IC | Audit-OK (needs JVM run) |
