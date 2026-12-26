# Plan: all-subject lecture engine

2026-12-26. Owner request. Status: **in progress**, see `LECTURE_ENGINE_STATUS.md`.
Continue this plan, do not restart it. Read `LECTURE_CONTENT_MANUAL.md` for how the player works.

## Owner rule (2026-12-26, overrides the phase order and tests below)

1. **Finish the whole app side first.** The player must know and be ready for everything: every kit, drawing, animation and illustration, for any subject. Build all phases one after another without waiting for a phone test between them.
2. Push every small slice, so no work is lost.
3. **Then** make one test lesson in Supabase that uses every animation, drawing and illustration the app can do (or update the two existing test lessons), and play it on the phone.
4. **Only after it works**, write the final production manual, the one used for lessons sold in the channel. It must be bulletproof for any lesson.

The Supabase parts already played on the phone and worked. New app features are not tested yet. Tick a box when the code is written; mark it verified only after the test lesson.

## Goal

Lessons for every subject (Grades 9-12, Freshman, ECE Years 1-5, exam pathways), with accurate drawings and animation in the style of good explainer videos, made from any source in large numbers. Science, maths and engineering figures must be correct. Social and language topics use block diagrams, timelines, maps and emoji.

## Main change

**The lesson says what to show; the app calculates where it goes.** A graph comes from its equation, a circuit from its connections, a force diagram from its forces.

```
#@fig graph.function id=g1 x=-4..4
#@+ curve f="x^2-4" color=cyan
#@+ point roots color=gold
We look for where the curve crosses zero.
#@step g1 focus root1
This is the first root.
```

- `#@fig kit.type` makes a figure. `#@+` adds one line to it.
- `#@step id action part` acts on a **named part**: show, hide, focus, label, move, flow, value. No coordinates.
- Current players ignore `#@+` lines, so none of them is read aloud.
- All old commands keep working.

## Kits and subjects

| Kit | Draws |
|---|---|
| core | text, equations, tables, step-by-step working, highlight, quiz |
| blocks | flow, cycle, tree, mind map, cause and effect, comparison, timeline, emoji nodes |
| graph | functions, data charts, areas, tangents, supply and demand |
| geometry | shapes, angles, constructions, vectors, transformations, number line, Venn, probability tree |
| mechanics | free body, motion, pulleys, beams, projectile, waves |
| optics and fields | rays, lenses, field lines, vectors |
| thermo and fluids | PV diagrams, engine cycles, piping |
| circuit | schematic from connections, current flow, meters, phasors |
| digital | gates, truth tables, K-maps, timing, state machines |
| signals and control | time and frequency plots, convolution, Bode, block diagrams, root locus |
| computing | flowchart, code trace, memory, arrays, linked lists, trees, networks |
| chemistry | atoms, electron shells, bonding, molecules, reactions, apparatus, periodic table |
| biology | labelled systems, processes, Punnett square, food web |
| geography and history | maps with regions and routes, climate charts, layers of the earth, family trees |
| language | sentence breakdown, tense timeline, dialogue bubbles |
| illustrations | ready drawings with named parts (heart, cell, motor, volcano) |

A topic no kit covers falls back to `blocks` or `sketch`, and is logged as a kit request.

## App work

- Keep SVG inside the current WebView, offline, with no per-frame loop (weak phones).
- Kit files live in `assets/notes/`. Every new file must also be listed in `LectureHost.kt`.
- One command registry (`lecture/registry.json`) listing every kit, option and part name.
- Parse maths expressions with a small parser. Never `eval`.
- Bundle small open libraries only where writing our own is not worth it: KaTeX mhchem, a SMILES drawer, Natural Earth data. Check each licence and size first.
- Illustrations: SVG files with named parts, downloaded from Supabase Storage and cached. Strip scripts and event handlers.
- Anatomy, maps and apparatus must be checked by a person before use.

## Supabase work

- `lecture_lessons`: add `engine_version`, `min_client_version`, `status`, `subject`, `check_report`.
- `open_lecture`: do not send a lesson to an app older than `min_client_version`.
- `lecture_lesson_versions` filled by a trigger (done).
- `lecture_assets` table and Storage bucket for illustrations.
- `lecture_kit_requests` table for missing drawings.
- RLS on every new table. Keep the current access check.

## Phases

- [ ] 0. Foundation: registry, `#@fig` / `#@+` / `#@step`, error list, checker, preview, version table, Economics and voice fixes.
- [ ] 1. `core`, `blocks`, `graph`.
- [ ] 2. `geometry`, `mechanics`, `optics and fields`, `thermo and fluids`.
- [ ] 3. `circuit`, `digital`, `signals and control`, `computing`.
- [ ] 4. `chemistry`, `biology`, illustration downloads.
- [ ] 5. `geography and history`, `language`.
- [ ] 6. Test lesson with everything, played on the phone. Then the final production manual, then bulk production.

## Decisions for the owner

- Who reviews lessons before publishing.
- Whether this repo stays public.
