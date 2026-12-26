# Lecture engine status (2026-12-26)

Latest owner instruction: **phase 0 only**, in small commits, tick the box only when its test passes.

## Written (none tested on a phone, Kotlin loader not built yet)

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody, blocks.compare, causes, mindmap
- `lecture/00-base.js` + `digital.js`, `geometry.js`: digital.gates, geometry.triangle, geometry.venn
- `LectureHost.kt` loads all of the above (commit 94a8c547)
- Voice fix, registry (all 15 types), checker scripts, preview

## Tests (pass on a computer, 2026-12-26)

- `node scripts/lecture/registry.test.mjs`
- `node scripts/lecture/engine.test.mjs`
- `node scripts/lecture/check.mjs scripts/lecture/sample.wtl`
- `node scripts/lecture/overlap.mjs scripts/lecture/sample.wtl`
- `preview.html` loaded `sample.wtl` in headless Chromium with no errors

## Phase 0 box: not ticked

- `#@step` has show, hide, focus, reset. The plan also names label, move, flow, value: not built.
- Version table: the plan says done in Supabase; not re-checked.
- No phone test.
