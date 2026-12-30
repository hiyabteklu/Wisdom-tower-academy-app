# Plan: make the lecture production manual fully self-contained

For the next agent. The owner is NOT a coder: explain in plain words, be efficient (free quota), read only what this plan names.

## Goal
The lesson-writing agent will have NO access to GitHub and cannot read the player code. It only reads the manual (kept in Supabase). So the manual must contain everything the player and animation engine can do, with exact names and options, so the lesson agent never has to guess. A wrong option name makes the app silently skip a figure, so guessing equals a blank spot in the lesson.

## Starting point
`docs/LECTURE_CONTENT_MANUAL.md` (Draft 1, about 18 KB) is good for: line types, structure commands, board text and maths, pointing, sounds, quizzes, ready-made drawings, art scenes, sketch, fx, on, motion rules, workflow. Keep all of that. Do not shorten it.

What it lacks (these are the gaps to fill):
1. Section 14.7 lists about 15 figure families (`#@fig` kits) with a one-line summary and says "see X.js header" or "see registry.json". The exact option names are not in the manual.
2. The stage engine notes are not in the manual: `docs/LECTURE_STAGE.md`, `LECTURE_STAGE3.md` to `LECTURE_STAGE7.md`, `LECTURE_FIGURES.md`, `LECTURE_STYLE.md`, `LECTURE_FINE.md`, `LECTURE_MUSIC.md`, `LECTURE_STATUS.md`, `LECTURE_ENGINE_STATUS.md`, `PLAN_LECTURE_ENGINE.md`, `PLAN_2026-12-26_LECTURE_V2.md`, `PLAN_2026-12-26_LECTURE_V3.md`, `LECTURE_PLAYER_PLAN.md`, `docs/lecture/VIDEO_LECTURE_PLAN.md`, and the example `docs/lecture/stage-demo-ch4.wtl`.
3. Known issues in section 12 (the V3 plan does not list `#@fx` and `#@on`; prepare voice skips `@ask`) should be resolved or restated correctly.

## Files to read (only these)
- Docs above.
- `lecture/registry.json` (exact kit names and options) and every kit file it points to, under `app/src/main/assets/notes/lecture/`: digital.js, digital-more.js, signals.js, control.js, computing*.js, extra.js, language.js, social.js, plus the others the registry names.
- `app/src/main/assets/notes/lecture.js`, `lecture-fx.js`, `lecture-kits*.js`, `richtext.js`.
- `scripts/lecture/check.mjs` and `overlap.mjs` (what the checker rejects).
Use targeted search to list files first. Do not read unrelated app code.

## What the new manual must contain
For EVERY command, drawing, art scene, figure kit and stage feature:
- exact name and exact syntax,
- every option with its allowed values, defaults, units and canvas size,
- one tested-looking copy-paste example,
- what it does on screen, what it cannot do, and what happens on a mistake (skipped, error, blank),
- the sound and timing it adds.
Plus:
- a complete figure-kit reference: one subsection per kit family (graph.*, math.*, blocks.*, data.*, mechanics.*, fields.*, optics.*, thermo.*, circuit.*, digital.*, signals.*, control.*, computing.*, chemistry.*, biology.*, geometry.*, language.*, geography.*, and any more in the registry),
- all stage features from the STAGE docs, written as instructions for a lesson writer,
- a "which subject uses which kit" table covering every course: freshman subjects, ECE Year 1 to 5, grade 12 subjects, remedial,
- a full worked example lesson for several subject types (maths, circuits, economics, chemistry, a language or social subject),
- the pre-publish checklist and the rule that the screen never stays still.

## Rules for the work
- Nothing is cropped or summarized away. If the manual grows large, split it into numbered parts (Part A commands, Part B drawings, Part C figure kits, Part D stage, Part E examples and checklist) but keep every fact.
- Do not invent. If a fact is not in the code or docs, write "not verified" and say how it was checked (code, doc, or not tested on a phone).
- Keep the student-facing secret safe: describe how to write lessons, not how to rebuild the engine.
- Date every new fact in section 13 (Contributions).

## Where it goes
1. Write the new manual to `docs/LECTURE_CONTENT_MANUAL.md` (replace Draft 1, keep the old as `docs/archive/LECTURE_CONTENT_MANUAL_draft1.md`).
2. Publish the same text where the lesson agent reads it. The manual is served from Supabase: find that table or storage location first (ask the owner only if it cannot be found), back up the old version, then replace it.
3. Tell the owner the Supabase location and the final size.

## Done when
A lesson agent that has never seen GitHub can write a lesson for any subject using only the manual, and every `#@fig`, `#@fx` and stage option it uses is spelled exactly as the player expects.
