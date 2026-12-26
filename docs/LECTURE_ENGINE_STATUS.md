# Lecture engine status (2026-12-26)

Follow the owner rule in `PLAN_LECTURE_ENGINE.md`: finish the app, then the test lesson, then the manual.

## Written (none tested on a phone)

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody, blocks.compare, causes, mindmap
- `lecture/00-base.js` + `digital.js`, `geometry.js`: digital.gates, geometry.triangle, geometry.venn
- Voice fix, registry, checker scripts, preview, version table

## To do next

1. `LectureHost.kt` (about line 311) must load `lecture-kits-more.js` and every `.js` in `notes/lecture/`, sorted. Owner is making this edit. New kits go in that folder with `wtKit(...)` and need no further loader change.
2. Add new types to the registry and make the check scripts load the new files.
3. Circuits, then the remaining kits in the plan.
