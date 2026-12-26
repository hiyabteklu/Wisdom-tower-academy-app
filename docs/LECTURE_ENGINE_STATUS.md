# Lecture engine status (2026-12-26)

Latest owner instruction: **finish the whole plan** ("phase 0 only" was a copied prompt). Follow the owner rule in `PLAN_LECTURE_ENGINE.md`.

## Written (31 figure types; none tested on a phone, Kotlin loader not built)

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody, blocks.compare, causes, mindmap
- `lecture/`: digital.gates, truth, kmap, timing, states; control.bode, loop; geometry.triangle, venn; circuit.loop (series-parallel only); computing.array, flowchart, code, list, tree, network; language.sentence; optics.lens; thermo.pv
- Step actions: show, hide, focus, reset, label, value, move, flow
- Loader, registry, checkers, preview, voice fix

Tests passed on a computer for the first 26 types (four `.wtl` samples).

**Not yet run:** the five new computing kits (`computing-more.js`, `scripts/lecture/sample5.wtl`). Run `registry.test.mjs`, `engine.test.mjs`, `check.mjs` and `overlap.mjs` including `sample5.wtl`.

Known: each step marker plays the player's "pop" sound, even though the marker is hidden.

## To do, in order

1. Test the computing kits; circuits from any connections
2. Chemistry, biology, illustration downloads
3. Geography and history; tense timeline, dialogue; field lines, waves, motion, beams; signal time and frequency plots, convolution, root locus
4. Supabase: lesson columns, `open_lecture` version check, assets table and bucket, kit requests
5. Test lesson, phone test (**remind the owner**), then the final manual

New kit: add a file in `notes/lecture/`, then `registry.json`, a step in a `.wtl` sample, and a script tag in `preview.html`.
