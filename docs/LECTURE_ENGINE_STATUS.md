# Lecture engine status (2026-12-26)

Latest owner instruction: **finish the whole plan** ("phase 0 only" was a copied prompt). Follow the owner rule in `PLAN_LECTURE_ENGINE.md`.

## Written (20 figure types; none tested on a phone, Kotlin loader not built)

- `lecture-kits.js`: graph.function, math.numberline, blocks.flow, cycle, tree, timeline
- `lecture-kits-more.js`: data.bars, graph.market, mechanics.freebody, blocks.compare, causes, mindmap
- `lecture/`: digital.gates, geometry.triangle, geometry.venn, circuit.loop (series-parallel only), computing.array, language.sentence, optics.lens, thermo.pv
- Step actions: show, hide, focus, reset, label, value, move, flow (`lecture/actions.js`)
- Loader, registry, checkers, preview, voice fix

Tests pass on a computer: `registry.test.mjs`, `engine.test.mjs`, `check.mjs` on the three `.wtl` samples.

Known: each step marker plays the player's "pop" sound (from its emoji command), even though the marker is hidden.

## To do, in order

1. Signals and control; K-maps, truth tables, timing, state machines
2. Circuits from any connections; flowchart, code trace, linked lists, trees, networks
3. Chemistry, biology, illustration downloads
4. Geography and history; tense timeline, dialogue; field lines, waves, motion, beams
5. Supabase: lesson columns, `open_lecture` version check, assets table and bucket, kit requests
6. Test lesson, phone test (**remind the owner**), then the final manual

New kit: add a file in `notes/lecture/`, then `registry.json`, a step in a `.wtl` sample, and a script tag in `preview.html`.
