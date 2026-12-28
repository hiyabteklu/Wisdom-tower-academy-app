# Lab manual rewrite plan

Work directly on `main`. Edit the existing files. No branches.

## Goal
Each chapter reads like a manufacturer's component manual written by a good physics author: full, specific to that part, never a filled-in form.

## Files (under app/src/main)
- Chapters: `assets/lab_manual/parts/*.md`
- Instruments: `assets/lab_manual/instruments/*.md`
- Family mapping: `partTypeToFamily` in `java/com/wisdomtower/academy/ui/lab/LabDocScreen.kt`
- Card text: `definition` in `java/com/wisdomtower/academy/data/lab/manual/Manual*.kt`

## What every chapter must teach
Weave these in, ordered and titled to suit the part:
- Definition and purpose
- Internal composition, materials, structure, packages, main types
- Operating principle and theory, with derivations where they explain something
- Symbol, pins, polarity, how to identify them on a real part
- Behaviour in a circuit (DC, switching, AC) and typical circuits
- Ratings and markings, and what each value means when choosing a part
- Where it is used
- Wiring, handling and safety
- How it fails: cause, symptom, how to test, how to prevent
- Measurement, on the bench and in the simulator
- Worked examples and questions with answers

## Rules
- Do not reuse one set of headings across files.
- Explanation in paragraphs. Lists and tables only where the content is a list or table.
- Depth follows the part: a transistor needs far more than a junction dot.
- Ratings are labelled typical unless tied to a named part number. Invent nothing.
- Recalculate every number. State where the simulator differs from real hardware and check that against the code.
- Keep the markup: `$…$`, `$$…$$`, `==highlight==`, `[[term]]`, `>` summary, KaTeX `array` for tables.

## Status
`ground.md` and `resistor.md` have a first rewrite. Redo them too, since they predate the sections on construction, uses and failure.

## Later
- Card definitions: one full sentence, about 90 characters.
- Card and chapter page styling.
- Run `LabMasterTests` after Kotlin edits.
- Confirm the resistor 0.5 W warning in the solver code.
