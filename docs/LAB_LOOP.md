# Virtual Lab loop (current plan: Lab3)

1. Read `docs/lab3/RULES.md`.
2. Take the FIRST unticked slice below and read only its file.
3. Do that one slice, tick it, add one log line, stop.

LAB_REWORK.md and all older lab plans are void. Do not read them.

## Slices
- [x] S1 `docs/lab3/S1.md` shell, board, run clock (code pushed; owner gate pending)
- [ ] S2 `docs/lab3/S2.md` oscilloscope pane (most important)
- [ ] S3 `docs/lab3/S3.md` select, probes, coax cables
- [ ] S4 `docs/lab3/S4.md` wiring, delete, drag
- [ ] S5 `docs/lab3/S5.md` current dots, voltage colours
- [ ] S6 `docs/lab3/S6.md` library, value knob, scope settings
- [ ] S7 `docs/lab3/S7.md` release gate and cleanup

## Log
- 2026-12-26: Lab3 plan written from the owner's screen recording and the lab2 code. No app code changed.
- 2026-12-26: S1 in ui/lab3, NOT compiled. LabHost switch is `scripts/patch_lab3_switch.py` (Apply pending patches, then test and merge). Add already opens the lab2 library. Do not start S2 until the S1 gate passes. No release before S7.
