# Lab manual rewrite plan

Work directly on `main`. Edit the existing files. Never create a branch.

## Goal
Each chapter reads like a manufacturer's component manual written by a good physics author: full, specific to that part, never a filled-in form. It introduces the component or instrument to a student.

## Owner feedback (2026-12-28)
1. **Never describe how the app works inside.** No file names, class or function names, internal part ids, solver terms or error class names. Code may be read to check facts, never mentioned. Say "In the Virtual Lab ..." and describe only what the student sees.
2. **Native screen, real LaTeX.** No WebView.
3. **Instruments need detail:** numbers on each knob, button, socket and screen area of the picture, and a matching numbered explanation of what each does and how to use it.
4. Keep the component icons and instrument pictures already inserted.

## Files (under app/src/main)
- Chapters: `assets/lab_manual/parts/*.md`
- Instruments: `assets/lab_manual/instruments/<id>.md` (folder does not exist yet; pages are built from `InstrumentManual` data until it does)
- Reader: `java/com/wisdomtower/academy/ui/lab/LabDocScreen.kt`, math in `LabMath.kt`
- Card text: `definition` in `java/com/wisdomtower/academy/data/lab/manual/Manual*.kt`

## Steps, in order
- **S1 Math renderer.** `LabMath.kt` and `scripts/patch_lab_math.py` are pushed. Waiting for the owner to run the workflow below, then Build Release APK. Check `git log` or look for `LabRichText(` in `LabDocScreen.kt` to see if it ran. After a green build, delete the unused `NativeEquationCard` code only via patch script.
- **S2 Chapters.** Rewrite in small batches, push after each batch. `dc_source.md` is the style sample.
- **S3 Instruments.** Numbered markers on the instrument picture plus the numbered guide.
- **S4** Card definitions (one sentence, about 90 characters) and page styling.

## Workflow for S1 (owner adds it once as `.github/workflows/apply-patch-main.yml`)
```yaml
name: Apply patch to main
on:
  workflow_dispatch:
    inputs:
      script:
        description: "File name inside scripts/"
        required: true
        default: "patch_lab_math.py"
permissions:
  contents: write
jobs:
  patch:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
        with:
          ref: main
      - env:
          SCRIPT: ${{ inputs.script }}
        run: |
          python3 "scripts/$SCRIPT"
          git config user.name "github-actions[bot]"
          git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
          git add -A
          git diff --cached --quiet || git commit -m "Apply $SCRIPT"
          git push origin main
```

## What every chapter must teach
Ordered and titled to suit the part: definition and purpose; construction, materials, packages, types; operating principle with useful derivations; symbol, pins, polarity, identification; behaviour in circuits; ratings and markings; uses; wiring and safety; failures and testing; measurement on the bench and in the Virtual Lab; worked examples and questions with answers.

## Rules
- Do not reuse one set of headings across files.
- Paragraphs for explanation; lists and tables only for list or table content.
- Depth follows the part.
- Ratings are typical unless tied to a named part number. Invent nothing.
- Recalculate every number.
- Markup: `$...$`, `$$...$$` (one equation per block), `==highlight==`, `[[term]]`, `>` summary, KaTeX `array` for tables.

## Status
- [x] `dc_source.md` rewritten to the rules above
- [ ] S1 (pushed, not applied, not built)
- [ ] the other 28 chapters (`ground.md` and `resistor.md` have an older first rewrite; redo them)
- [ ] S3, S4
