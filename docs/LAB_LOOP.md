# Virtual Lab loop (current plan: Lab3)

1. Read `docs/lab3/RULES.md`.
2. Take the next THREE unticked slices below, in order (fewer if fewer are left).
3. For each: read only its file, do it, push, tick it, add one log line, go to the next.
4. After the third (or after S7), stop.

The owner uses a phone only and tests ONCE, after S7. Never wait for a test between slices.

LAB_REWORK.md and all older lab plans are void. Do not read them.

## Slices
- [x] S1 `docs/lab3/S1.md` shell, board, run clock (pushed, not compiled)
- [x] S2 `docs/lab3/S2.md` oscilloscope pane (pushed, not compiled)
- [x] S3 `docs/lab3/S3.md` select, probes, coax cables (pushed, not compiled)
- [x] S4 `docs/lab3/S4.md` wiring, delete, drag (pushed, not compiled)
- [ ] S5 `docs/lab3/S5.md` current dots, voltage colours
- [ ] S6 `docs/lab3/S6.md` library, value knob, scope settings
- [ ] S7 `docs/lab3/S7.md` final review, then the owner's single test

## Log
- 2026-12-26: Lab3 plan written from the owner's screen recording and the lab2 code. No app code changed.
- 2026-12-26: S1 in ui/lab3, NOT compiled. LabHost switch is `scripts/patch_lab3_switch.py`, run by the owner once at the end. Add already opens the lab2 library. No release before S7.
- 2026-12-26: owner's order: three slices per agent, one test at the end.
- 2026-12-26: S2 NOT compiled. Scope pane wired in. Op-amp test checks average (-5 V) because the example's source is DC. Engine calls are synchronized; direct `buffers` reads in the UI are not (lab2 pattern).
- 2026-12-26: S3 NOT compiled. The Value button is not there yet: add it in S6 with the value knob (Lab3Actions.kt). Cables cross the readout table on their way down.
- 2026-12-26: S4 NOT compiled. A wire with N bends takes N+1 Undo taps. Ask the owner if open-ended wires are wanted.
