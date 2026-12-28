# Lab manual rewrite plan

Work on branch `lab-manual-rewrite`. Do one or two files per session, commit, then tick them here.
Use `ground.md` and `resistor.md` as the model for tone and depth.

## Goal
Each component reads like a chapter in a good physics textbook, not a filled-in form.

## Where the text lives (all under app/src/main)
- Chapters: `assets/lab_manual/parts/<family>.md`
- Family mapping: `partTypeToFamily` in `java/com/wisdomtower/academy/ui/lab/LabDocScreen.kt`
- Short card text: `definition` in `java/com/wisdomtower/academy/data/lab/manual/Manual*.kt`
- Instrument chapters: `assets/lab_manual/instruments/`

## Writing rules
- Open with a textbook definition, then explain cause and effect in plain prose.
- Cover, in whatever order suits the part: how it works, symbol and pins, what the values and markings mean, how to wire it, how to measure and test it, ratings and safety, worked examples, questions.
- Headings are specific to the part. Do not copy one skeleton into every file.
- Lists only for real steps or sets. Short sentences. No filler.
- Say clearly where the simulator differs from real hardware.
- Keep existing markup: `$…$`, `$$…$$`, `==highlight==`, `[[term]]`, `>` summary. Tables use KaTeX `array`.
- Check every number by calculation. Check simulator behaviour against the code.

## Progress
- [x] ground
- [x] resistor (includes potentiometer, thermistor)
- [ ] capacitor  <- next
- [ ] inductor
- [ ] dc_source (includes rail)
- [ ] switch, led, diode, zener
- [ ] meters, ac_source, special_sources
- [ ] bjt, mosfet, opamp, timer_555
- [ ] logic_gates, flip_flops, combinational, analog_ics
- [ ] regulators, controlled_sources, thyristors, special_diodes, special_transistors
- [ ] io_and_indicators, sensors, protection, other_parts (junction is here)
- [ ] instrument chapters

## Later (design)
- [ ] Card definitions in `Manual*.kt`: one full sentence, about 90 characters, so the list does not cut them off.
- [ ] Check the card layout and the chapter page styling (`assets/notes/`).
- [ ] Run `LabMasterTests` after Kotlin edits.
- [ ] Confirm the resistor 0.5 W overload warning in the solver code.
