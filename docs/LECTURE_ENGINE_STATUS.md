# Lecture engine status (2026-12-26)

Read with `PLAN_LECTURE_ENGINE.md`. Its "nothing implemented" line is out of date.

## In the repo

- Figure kits: graph.function, math.numberline, blocks.flow, cycle, tree, timeline (`lecture-kits.js`)
- Quiz voice fix in `LectureAudio.kt`
- `lecture/registry.json` (used by the checker only)
- `scripts/lecture/`: check.mjs, overlap.mjs, registry.test.mjs, preview.html
- Supabase: `lecture_lesson_versions` with trigger, checked with a rolled-back edit

## Not verified

- Phase 0 test (both live lessons play unchanged on a phone). Box stays unticked.
- check.mjs, overlap.mjs and registry.test.mjs ran only against a stand-in for `lecture-kits.js`.
- preview.html has never been opened.

## Next

1. Run the three scripts against the real code, then build the APK and play both lessons.
2. Phase 0 leftovers: preview saving a picture of each figure, KaTeX in preview.
3. Phase 1: supply and demand (curve intersection), data charts, mind map, cause and effect, comparison.
4. Do not publish a lesson using `#@fig` until students have an APK with `lecture-kits.js`.
