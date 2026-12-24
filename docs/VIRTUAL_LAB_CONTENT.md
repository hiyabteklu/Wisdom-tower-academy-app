# Virtual Lab content (our own writing)

Use with docs/VIRTUAL_LAB_PLAN.md. Values are ideal theory, for tests and ready experiments.
Do NOT add files taken from other apps (circuits, thumbnails, icons, fonts, sounds) or manufacturer PDFs to this public repo.

## Experiments
| # | Experiment | Setup | Expected | Needs slice |
|---|---|---|---|---|
| 1 | Ohm / series | 9 V, 100 ohm + 200 ohm | 30 mA | L1 |
| 2 | Voltage divider | 10 V, 1k + 1k | 5 V | L1 |
| 3 | Parallel | 12 V, 1k parallel 2k | 18 mA total | L1 |
| 4 | RC charge | 5 V, 1k, 100 uF | 3.16 V at 0.1 s | L2 |
| 5 | RC high-pass | C 400 nF series, R 100 ohm to ground | cutoff 3.98 kHz, gain 0.707 | L2 |
| 6 | LC resonance | 10 mH, 1 uF, series R | 1.59 kHz | L2 |
| 7 | Half-wave rectifier | 5 V peak, diode, load | peak about 4.3 V | L7 |
| 8 | Inverting amplifier | Rin 1k, Rf 10k | gain -10 | L8 |
| 9 | Non-inverting amplifier | Rg 1k, Rf 10k | gain 11 | L8 |
| 10 | 555 astable | R1 1k, R2 10k, C 10 uF | about 6.9 Hz | L8 |
| 11 | Full adder | gates | S = A xor B xor Cin, Cout = majority | L9 |

Later topics: transistor switch and amplifiers, filters, counters, ALU, buck and boost converters.

## Logic ICs (L11)
Check every pinout against the manufacturer datasheet before coding it.

- 7401 quad NAND (open collector), 7402 quad NOR, 7404 hex NOT, 7409 quad AND (open collector)
- 7410 triple 3-input NAND, 7411 triple 3-input AND, 7414 hex Schmitt NOT
- 7420 dual 4-input NAND, 7421 dual 4-input AND, 7424 quad Schmitt NAND, 7425 dual 4-input NOR with strobe
- 7427 triple 3-input NOR, 7430 8-input NAND, 7432 quad OR, 7440 dual 4-input NAND buffer
- 7442 BCD to decimal, 7451 AND-OR-invert, 7485 4-bit comparator, 7486 quad XOR, 7493 4-bit counter
- 4000 dual 3-input NOR + NOT, 4001 quad NOR, 4002 dual 4-input NOR, 4011 quad NAND, 4012 dual 4-input NAND
- 4013 dual D flip-flop, 4016 quad analog switch, 4017 decade counter, 4019 quad AND-OR select
- 4023 triple NAND, 4025 triple NOR, 4026 counter with 7-segment, 4028 BCD decoder, 4030 quad XOR
- 4043 quad SR latch, 4068 8-input NAND/AND, 4071 quad OR, 4072 dual 4-input OR, 4078 8-input NOR/OR
- 4081 quad AND, 4093 quad Schmitt NAND, 4511 BCD to 7-segment
