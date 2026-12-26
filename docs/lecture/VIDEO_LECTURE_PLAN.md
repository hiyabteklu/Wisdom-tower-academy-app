# Video-style lectures, offline (owner approved 2026-12-26)

Everything runs on the phone inside `app/src/main/assets/notes/lecture.js`. No live AI. The lesson script directs it.

## Slices (tick when pushed)
- [ ] 1. Spotlight: light circling the edge of the current block, rest dimmed (dim by default, not blur: weak phones).
      Marker sweep over exact words, hand-drawn circle.
- [ ] 2. Smart board: handwriting lines for calculations, circle / cross out terms.
- [ ] 3. Offline drawings (SVG made by code): graphs, circuits.
- [ ] 4. Lecture mode: progress bar, sections, replay 10 s / previous, tappable "your turn" answers.
- [ ] 5. Rewrite ECE / Year 3 / Semester 1 / Electronics 2 / Chapter 3 script (Supabase `lecture_lessons`).

## Lesson text format
One item per line. A plain line is spoken. Keep spoken lines short (one or two sentences).

Old app versions read unknown `@` words aloud, so every NEW command starts with `#@`
(old apps ignore `#` lines). `@show`, `@draw`, `@ask` keep working as before.

| Line | Effect |
|---|---|
| `@show words from the note` | spotlight the block containing those words |
| `#@mark exact words` | marker sweep over those words |
| `#@ring exact words` | hand-drawn circle around those words |
| `#@section Name` | section title, used for the progress bar |
| `#@title Text` | clear the board and write a heading |
| `#@write V = I R` | write one line on the board |
| `#@circle 3 mA` | circle that text on the board |
| `#@strike text` | cross it out on the board |
| `#@clear` | clear and hide the board |
| `#@draw name key=value` | drawing made by code (see lecture.js for names) |
| `@ask question` | pause and think |
| `#@choice wrong | *right | wrong` | tappable answers for the `@ask` above it |

Rules: highlighted words must be copied exactly from the note. Calculations are written and checked
beforehand. A teacher approves every script.
