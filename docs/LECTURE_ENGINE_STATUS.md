# Lecture engine status (2026-12-26)

Follow the owner rule in `PLAN_LECTURE_ENGINE.md`: finish the app, then the test lesson, then the manual.

## Written

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody (tested in Node, not on a phone)
- Voice fix, registry, checker scripts, preview, version table

## To do next

1. Add `"notes/lecture-kits-more.js"` after `lecture-kits.js` in the file list in `LectureHost.kt` (about line 311). Until then the new kits do not load.
2. Add the three new types to the registry and make the check scripts load the new file.
3. Remaining kits in the plan.
