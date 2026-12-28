# Lab Manual Completion Record

Work is performed directly on `main`. Changes are grouped into substantial commits; no workflow is dispatched for individual files.

## Scope completed

### Component chapters

All 29 student-facing component chapters under `app/src/main/assets/lab_manual/parts/` have been reviewed and brought into the current authoring pass.

- Explanations describe the component, its physical principle, circuit behaviour, terminals, applications, practical limitations and safe measurement.
- Internal source filenames, class names, solver implementation details and error messages have been removed from student-facing prose.
- Worked calculations, bench observations and solved review questions are included across the chapter set.
- Real hardware limitations are explained in student language where the Virtual Lab uses an idealised representation.
- Existing component symbols and illustrations are retained.

### Instrument guides

The five guides are maintained in `ManualInstruments.kt`:

- Digital Storage Oscilloscope
- Reading a Sine Wave
- Function Generator
- Digital Multimeter
- Wiring, Junctions and Ground

The scope, sine-wave, generator and multimeter previews now show numbered markers over the actual native instrument artwork. The matching numbered explanations are displayed in the guide. The descriptions have been checked against the controls and sockets drawn by the native instrument components.

The multimeter guide distinguishes working measurement functions from the TEMP and NCV positions that currently display N/A, and identifies the hFE strip as a printed guide rather than a working input.

### Native reading and mathematics

- `LabMath.kt` provides native Compose LaTeX rendering through JLatexMath.
- `LabDocScreen.kt` uses the native inline and display-equation renderers; no WebView is used.
- The instrument fallback guide no longer displays the obsolete “Full chapter not written yet” warning.
- Existing native component-symbol and reader styling are retained.

### Component-card copy

Card definitions were reviewed for short, student-facing wording. Internal model terminology and unnecessary default-value details were removed from the definitions that needed correction.

## Verification status

**Writing and integration pass: complete.**

**Consolidated verification: pending.** Run one build and the relevant unit tests after the writing pass, then inspect the instrument marker placement and equation rendering on an Android device. Do not run separate builds or workflows per chapter. Keep the legacy equation fallback until the consolidated build confirms the native renderer is stable.

## Commit safety

- Push substantial batches to `main`.
- Use the expected current branch head when updating the reference.
- Never force-push or rewrite history.
- Do not dispatch the build workflow for each content batch.
