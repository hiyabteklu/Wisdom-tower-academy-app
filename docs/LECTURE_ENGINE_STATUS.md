# Lecture engine status (2026-12-26)

Latest owner instruction: **finish the whole plan** ("phase 0 only" was a copied prompt). Follow the owner rule in `PLAN_LECTURE_ENGINE.md`.

## Written (18 figure types; none tested on a phone, Kotlin loader not built)

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody, blocks.compare, causes, mindmap
- `lecture/`: digital.gates, geometry.triangle, geometry.venn, circuit.loop (series-parallel only), computing.array, language.sentence
- Loader, registry, checkers, preview, voice fix

Tests pass on a computer: `registry.test.mjs`, `engine.test.mjs`, `check.mjs` and `overlap.mjs` on both `.wtl` samples.

## To do, in order

1. `#@step` label, move, flow, value
2. Optics and fields, thermo and fluids
3. Signals and control, K-maps, truth tables, timing, state machines; circuits from any connections; flowchart, code trace, lists, networks
4. Chemistry, biology, illustration downloads
5. Geography and history; tense timeline, dialogue
6. Supabase: lesson columns, `open_lecture` version check, assets table and bucket, kit requests
7. Test lesson, phone test (**remind the owner**), then the final manual

New kit: add a file in `notes/lecture/`, then `registry.json`, a step in a `.wtl` sample, and a script tag in `preview.html`.
