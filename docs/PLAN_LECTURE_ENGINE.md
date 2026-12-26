# Plan: all-subject lecture engine

2026-12-26. Owner request. Status: **plan only, nothing implemented**.
Continue this plan, do not restart it. Tick a box only when its test passes. Read `LECTURE_CONTENT_MANUAL.md` for how the player works today.

## Goal

Lessons for every subject (Grades 9-12, Freshman, ECE Years 1-5, exam pathways), with accurate drawings and animation in the style of good explainer videos, made from any source in large numbers. Science, maths and engineering figures must be correct. Social and language topics use block diagrams, timelines, maps and emoji.

## Main change

Today most drawings are placed by hand with coordinates, or are fixed op-amp pictures. That will not stay accurate over thousands of lessons.

New rule: **the lesson says what to show; the app calculates where it goes.** A graph comes from its equation, a circuit from its connections, a force diagram from its forces.

## Proposed syntax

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

| Kit | Draws | Used by |
|---|---|---|
| core | text, equations, tables, step-by-step working, highlight, quiz | all |
| blocks | flow, cycle, tree, mind map, cause and effect, comparison, timeline, emoji nodes | all, mainly social subjects |
| graph | functions, data charts, areas, tangents, supply and demand | maths, economics, science, engineering |
| geometry | shapes, angles, constructions, vectors, transformations, number line, Venn, probability tree | maths, drawing |
| mechanics | free body, motion, pulleys, beams, projectile, waves | physics, statics, dynamics |
| optics and fields | rays, lenses, field lines, vectors | physics, EM fields, antennas |
| thermo and fluids | PV diagrams, engine cycles, piping | physics, thermodynamics |
| circuit | schematic from connections, current flow, meters, phasors | physics, electronics, power, machines |
| digital | gates, truth tables, K-maps, timing, state machines | logic design, VLSI |
| signals and control | time and frequency plots, convolution, Bode, block diagrams, root locus | signals, DSP, communication, control |
| computing | flowchart, code trace, memory, arrays, linked lists, trees, networks | programming, data structures, networks |
| chemistry | atoms, electron shells, bonding, molecules, reactions, apparatus, periodic table | chemistry, materials |
| biology | labelled systems, processes, Punnett square, food web | biology |
| geography and history | maps with regions and routes, climate charts, layers of the earth, family trees | geography, history |
| language | sentence breakdown, tense timeline, dialogue bubbles | English, communication skills |
| illustrations | ready drawings with named parts (heart, cell, motor, volcano) | any |

A topic no kit covers falls back to `blocks` or `sketch`, and is logged as a kit request.

## App work

- Keep SVG inside the current WebView, offline, with no per-frame loop (weak phones).
- One file per kit under `assets/notes/lecture/`, loaded only when the lesson uses it.
- One command registry (`registry.json`) listing every kit, option and part name. The player, the checker and the manual all come from it.
- Parse maths expressions with a small parser. Never `eval`.
- Bundle small open libraries only where writing our own is not worth it: KaTeX mhchem for chemical equations, a SMILES drawer for molecules, Natural Earth data for maps. Check each licence and size before adding.
- Illustrations: SVG files with named parts, downloaded from Supabase Storage and cached, so new drawings need no new APK. Strip scripts and event handlers before showing them.
- Anatomy, maps and apparatus must be checked by a person before use.

## Supabase work

- `lecture_lessons`: add `engine_version`, `min_client_version`, `status` (draft, checked, published), `subject`, `check_report`.
- `open_lecture`: do not send a lesson to an app older than `min_client_version`.
- One `lecture_lesson_versions` table filled by a trigger, instead of a new backup table for each edit.
- `lecture_assets` table plus a Storage bucket for illustrations, with name, parts, licence and review state.
- `lecture_kit_requests` table for drawings that are missing.
- Test on a branch or copy first. RLS on every new table. Keep the current access check.

## Checking at scale

- `scripts/lecture/check.mjs`: unknown command, bad option, missing part name, `@` without `#`, LaTeX in spoken lines, quiz without one right answer, overlapping labels.
- Browser preview that plays a script at 390 x 780 and saves a picture of every figure.
- A person spot-checks facts and figures before `published`. The checker cannot judge whether the teaching is correct.

## Phases

- [ ] 0. Foundation: registry, `#@fig` / `#@+` / `#@step`, error list, checker, preview, version table. Fix the Economics `@section` lines and the skipped `@ask` voice lines. **Test:** both current lessons play unchanged.
- [ ] 1. `core`, `blocks`, `graph`. **Test:** Economics Ch 4 redone with no coordinates.
- [ ] 2. `geometry`, `mechanics`, `optics and fields`, `thermo and fluids`.
- [ ] 3. `circuit`, `digital`, `signals and control`, `computing`. **Test:** Electronics II Ch 3 redone.
- [ ] 4. `chemistry`, `biology`, illustration downloads.
- [ ] 5. `geography and history`, `language`.
- [ ] 6. General manual generated from the registry, one pilot lesson per subject tested on a real phone, then bulk production.

Each kit is done when: every type has an example in the gallery, figures are correct against a known answer, labels do not overlap at 390 px wide, and it runs smoothly on a low-end phone.

## Decisions for the owner

- Which subject goes first after phase 1.
- Who reviews lessons before publishing.
- Whether this repo stays public.
