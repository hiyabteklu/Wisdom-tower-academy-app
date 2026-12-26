# Lecture Content Production Manual

Draft 1, 2026-12-26. For writing lesson scripts for the Android lecture player from any source.

**Agents:** read this file first. You should not need to reread the player code to write a lesson. Add new facts to section 13.

Sources for draft 1: `app/src/main/assets/notes/lecture.js`, `lecture-fx.js`, `richtext.js`, `LectureHost.kt`, `voice/LectureAudio.kt`, the V2 and V3 lecture plans, and the two live lessons (Electronics II Ch 3, Economics Ch 4). Where a plan and the code differ, this manual follows the code. Nothing here was tested on a phone.

## 1. How a lesson works

A lesson is plain text, one item per line.

| Line | Meaning |
|---|---|
| Plain text | Spoken aloud |
| `#@name ...` | Command (board, drawing, sound) |
| `@ask question` | Quiz question, spoken aloud |
| Other lines starting with `#` | Comment, ignored |
| Blank | Ignored |

- Commands go **above** the spoken line they belong to. Several commands appear one after another while that line is read.
- A spoken line with no `write`, `tex`, `draw`, `art`, `fx`, `pop` or `recap` above it gets an automatic bullet: its longest sentence, cut at about 80 characters.
- Every command must start with `#@`. A line such as `@section Costs` is read aloud.
- Scenes stay on screen, so the student can scroll back.

## 2. Voice writing rules

- The voice reads the raw line. Put no LaTeX, Markdown or symbols in spoken lines.
- Write for the ear: "V-plus", "A-d", "six millivolts", "equals".
- Use very easy English (listeners are not native speakers), in the voice of an experienced professor.
- One idea per line. Short lines make jumping and editing easier.
- Audio is saved per line, so editing one line remakes only that line.
- The phone voice cuts a line after 3,900 characters.

## 3. Structure commands

```
#@section 1. Name of section     header text
#@title Big title                large title, also a tick on the time bar
#@clear                          divider line
```

## 4. Board text and maths

```
#@write • Full key point         bullet; supports **bold** *italic* ==highlight== [[key term]] $math$
#@tex MC=\frac{w}{MP_L}          one display equation (KaTeX, \cancel works)
#@pop BIG WORDS                  large words with a screen shake
#@emoji 🔥                       large emoji that fades away
#@recap point | point | x wrong idea
```

`#@emoji 🤔` also adds a thinking pause of about 1.8 s after that line.

## 5. Pointing at the board

```
#@circle words
#@underline words
#@strike words
#@zoom                           pushes in on the last drawing or equation
```

The words must already be on the board, spelled the same (case does not matter). The most recent match is used. `#@mark` and `#@ring` only underline. `@show` has no visible effect in the current player.

## 6. Sounds

`#@sfx name` with: tick, click, pop, whoosh, swipe, thud, punch, zap, ding, riser, wrong, win. Most items already make their own sound.

## 7. Quiz

```
#@emoji 🤔
@ask Which cost does not change when rent rises?
#@choice Average cost | *Marginal cost | Total cost
```

`*` marks the right answer. `#@choice` goes directly after `@ask`. Playback waits for the student. Never use `|` inside a choice.

## 8. Ready-made drawings (`#@draw type ...`)

Parts are split by `|`.

| Type | Syntax | Note |
|---|---|---|
| flow | `flow A \| B \| C` | cards with arrows |
| cycle | `cycle A \| B \| C` | flow that loops back |
| story | `story 🌾 Flour \| 🍞 Bread \| caption` | caption = last part with no emoji; plain characters only in it |
| vs | `vs Title: p1; p2 \| Title: p1; p2` | side by side |
| bars | `bars 1 worker=10 \| 2 workers=30` | bar race |
| big | `big 90 dB \| note` | one large figure |
| eq | `eq TP \| ÷ \| L \| = \| AP` | operators: = + − × ÷ (use the true minus sign) |
| table | `table H1;H2 \| a;b \| c;d` | rows `\|`, cells `;`, first row is the head |
| check | `check good point \| x bad point` | ticks and crosses |
| gauge | `gauge label \| 70` | 0 to 100 |
| plot | `plot MC \| 6,3,6,15 \| AVC \| 10,7,6,7` | name then values; x is the position; up to 3 lines |
| steps | `steps First \| Second` | numbered bullets |
| formula | `formula text` | same as `write` |

Op-amp and electronics only:

```
#@draw circuit inverting|noninverting|follower|summer|subtractor|integrator|differentiator   (pick one)
#@draw pins 2,3 | note            741 chip, listed pins light up
#@draw scope in=10 out=40 invert clip=30 | caption     amplitudes in canvas units
#@draw clipping supply=12 rest=6 peak=8
#@draw transfer        (also: bode, slew, triangle, spikes; fixed pictures with fixed labels)
```

## 9. Art scenes (`#@art name`)

Fixed animated pictures: mic, amp, chip, pair, pushpull, balance, stages, stairs, market, bicycle, loop, rails, ideal, mixer, tank, edges. Most are drawn for op-amp topics. A wrong name shows nothing.

## 10. Drawing your own

Colours: gold cyan pink green red violet orange white grey. `[c]` = optional colour. Items are split by `;`, so text cannot contain `;`. A badly written item is skipped without an error.

### `#@draw sketch` (canvas 300 wide, 180 high)

```
line|arrow|flow x1 y1 x2 y2 [c]
rect x y w h [c] [label]
circle x y r [c] [label]
curve x1 y1 cx cy x2 y2 [c]
wave x y width amp cycles [c]
res x y [c] [name]        resistor, 34 wide
cap x y [c] [name]        capacitor, 34 wide
ground x y
text x y [c] words        x is the LEFT edge
```

Example: `#@draw sketch rect 20 70 80 40 cyan Inputs; arrow 105 90 175 90 gold; rect 180 70 90 40 pink Output`

### `#@fx` (animated, canvas 300 x 160)

```
line|arrow|flow x1 y1 x2 y2 [c]        curve x1 y1 cx cy x2 y2 [c]
path [c] SVG-path-data
box x y w h [c] [label]                bar x y w h [c] [label]     y is the base, grows up
text x y [c] words                     pop x y [c] words           x is the CENTRE
emoji x y symbol
ring x y r [c]     pulsing highlight   mark x y w h [c]   blinking highlighter
spot x y r         dims the rest       spin x y r [c]     orbit x y r [c]
point x1 y1 x2 y2 ...                  a hand visits each spot
move [c] seconds SVG-path-data         a dot runs along the path
current [c] SVG-path-data              stream of charges
signal x y width amp cycles [c]        travelling wave
wait seconds
```

Path data may use only path letters, digits, spaces, `.`, `,` and `-`.

Example: `#@fx box 10 60 70 40 gold Input; arrow 85 80 140 80; ring 180 80 30 green; move cyan 2 M85 80L140 80; pop 150 25 gold GROWTH`

### `#@on` (draws over the LAST drawing)

Uses the `fx` items in that drawing's own coordinates. Each `#@on` replaces the one before. Extra items: `focus n` (keep card, row or column n and dim the rest; for flow, table, vs) and `clear`.

| Last drawing | Canvas |
|---|---|
| sketch | 300 x 180 |
| fx, art | 300 x 160 |
| plot | 300 x 146 |
| circuit | 300 x 218 |
| pins, scope, gauge, clipping, transfer etc. | 300 x 130 |
| flow, cycle, story, vs, bars, big, eq, table, check | text layout: use `focus n` where it applies |

## 11. Recommended workflow: source to lesson

1. Read the source and list every definition, formula, example and common mistake.
2. Split into numbered sections.
3. For each idea: title, one hook from daily life, explanation, board bullet or equation, drawing, point at it.
4. Work every example step by step, one `#@tex` per step, and recheck each number.
5. Put a quiz after each section.
6. End with `#@recap`, a few `@ask` questions and `#@pop CHAPTER COMPLETE`.

Template:

```
#@section 1. Name
#@title Short title
#@draw flow Start | Change | Result
A question or daily-life picture that opens the idea.
#@write • The [[key term]] with its full meaning
The explanation in easy words.
#@tex y = f(x)
Here y is the result and x is what we change.
#@emoji 🤔
@ask A check question?
#@choice Wrong | *Right | Wrong
```

Checklist before publishing:

- [ ] Every command starts with `#@`
- [ ] No LaTeX or Markdown in spoken lines
- [ ] Words used by circle, underline and strike are already on the board
- [ ] No `|` or `;` inside drawing text
- [ ] Every `@ask` has `#@choice` with one `*`
- [ ] Numbers and answers match the source

## 12. Publishing and known issues

- Table `lecture_lessons`: `resource_id` (the id of the short note in `learning_resources`), `script`, `published`, `updated_at`.
- The app reads it through `rpc/open_lecture`, which applies the same access check as the note. The lesson button shows only when a published lesson exists. The phone keeps a copy for offline use.
- Back up the old script before replacing it.
- Lesson text changes need no new APK. New commands or drawings do.

Known issues on 2026-12-26:

- The Economics Ch 4 lesson has 8 `@section` lines without `#`, so they are read aloud.
- "Prepare voice" skips `@ask` lines, although the player speaks them.
- The V3 plan does not list `#@fx` or `#@on`.

## 13. Contributions

Add one entry per fact: date, agent, fact, and how it was checked (code, phone test, or owner request).
