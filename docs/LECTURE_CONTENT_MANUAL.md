# Lecture Content Production Manual

Draft 1, 2026-12-26. For writing lesson scripts for the Android lecture player from any source.

**Agents:** read this file first. You should not need to reread the player code to write a lesson. Add new facts to section 13.

Sources for draft 1: `app/src/main/assets/notes/lecture.js`, `lecture-fx.js`, `richtext.js`, `LectureHost.kt`, `voice/LectureAudio.kt`, the V2 and V3 lecture plans, and the two live lessons (Electronics II Ch 3, Economics Ch 4). Where a plan and the code differ, this manual follows the code. Nothing here was tested on a phone.

## 0. Owner rule: the screen never stays still (2026-12-27)

This is a video lecture. **While the voice talks, something must be moving, being written or being drawn.** This rule applies to every lesson.

- Use animation and accurate drawings for most lines. Bullets and notes are for definitions and key points, not filler.
- Every spoken line has its own visual command, or a looping animation that is still running on screen in view.
- The visual shows exactly what the sentence says: same names, numbers and curve shapes as the source.
- Use comparison animations for any contrast, and emojis where they fit.
- Do not rely on the automatic bullet (a cut copy of the sentence). A lesson should have none.

Full motion design is in section 14. Follow it before publishing.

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

- "Prepare voice" skips `@ask` lines, although the player speaks them.
- The V3 plan does not list `#@fx` or `#@on`.

## 13. Contributions

Add one entry per fact: date, agent, fact, and how it was checked (code, phone test, or owner request).

- 2026-12-27, Claude: owner rule, the screen never stays still while the voice talks (owner request). Motion design in section 14 (code). Economics Ch 4 had 53 lines with only the automatic bullet, now filled (script checker and desktop browser, not a phone).

## 14. Motion design

Sources: `lecture.js`, `lecture-fx.js`, `lecture-kits*.js`, `lecture/*.js` (read 2026-12-27). Needs no new APK unless a new command or drawing is added.

### 14.1 Timing: why screens freeze

- The estimated length of a line is `0.9 + characters / 14` seconds, then the real voice length after it has played once.
- The commands above a line appear one after another in the first 70% of it, at most 1.8 s apart.
- Most drawings finish in 1 to 3 s. **A line over about 75 characters needs a looping animation or several timed cues.**
- Best fix: shorten the line. One idea per line.

| Keeps moving (loops) | Moves once, then still |
|---|---|
| `flow` `move` `ring` `mark` `spin` `orbit` `current` `signal` `point` | `line` `arrow` `curve` `path` `box` `bar` `text` `pop` `emoji`, all `#@draw` text cards, `#@write`, `#@tex` |

Every `#@fx` scene should contain at least one looping item.

### 14.2 What to draw for each kind of sentence

| The voice says | Show |
|---|---|
| definition | `#@write` with [[term]], then an fx chain |
| process, cause and effect | `#@fx` boxes and arrows with a `move` dot, or `#@draw flow` |
| contrast, "but", "unlike" | two-panel fx or `#@draw vs`, then `#@on focus 1`, `#@on focus 2` |
| numbers, more or less | `#@draw bars` or fx `bar` with a `flow` line |
| curve, trend, maximum, minimum | plot, sketch or `graph.function` with `move` on the curve and `ring` on the point |
| list of examples | `#@draw story` or fx emoji row with a `move` line |
| formula | `#@tex`, then an fx that shows what it means |
| calculation | one `#@tex` or `#@draw eq` per step |
| one key word | `#@pop` |
| table row | `#@draw table`, then `#@on focus n` (row 1 is the head) |
| story or real example | emoji scene, plus a big overlay emoji |

### 14.3 Emojis

| Command | What it does |
|---|---|
| `#@emoji 💡` | Big emoji over the screen, fades out in 2 s. Not shown when scrolling back. |
| `#@emoji 🤔` | Same, and adds about 1.8 s thinking pause. Use before `@ask`. |
| `emoji x y 🏭` inside `#@fx` | Small emoji that stays in the drawing |
| `#@draw story 🌾 Flour \| 🍞 Bread` | Emoji circles with captions |

- A big emoji covers the board for a moment. Use it at turning points (idea 💡, money 💵, warning ⚠️, success ✅, mistake ❌, growth 📈, fall 📉), about one every 5 to 8 lines, never two on one line.
- A big emoji alone does not satisfy section 0, and it does not remove the automatic bullet. Add a drawing too.

### 14.4 `#@fx` scene syntax (canvas 300 x 160)

Items are split by `;`, appear one after another (0.25 s apart), colour is optional.

```
line|arrow|flow x1 y1 x2 y2 [c]     curve x1 y1 cx cy x2 y2 [c]     path [c] SVG-path-data
box x y w h [c] [label]             bar x y w h [c] [label]   (y is the base)
text x y [c] words                  pop x y [c] words         (x is the CENTRE)
emoji x y symbol
ring x y r [c]      mark x y w h [c]      spot x y r
spin x y r [c]      orbit x y r [c]       point x1 y1 x2 y2 ...
move [c] seconds SVG-path-data      current [c] SVG-path-data
signal x y width amp cycles [c]     wait seconds
```

Keep labels short: a box 82 wide holds about 11 characters. Keep everything inside the canvas. A bad item is skipped with no error.

### 14.5 `#@on`: animate what is already drawn

- Draws over the LAST drawing, in that drawing's coordinates (sketch 300 x 180, fx 300 x 160, plot 300 x 146).
- Each `#@on` replaces the one before.
- `focus n` highlights card, side or row n and dims the rest. Works on flow, cycle, eq (cards only), vs, table. Not on bars, story or check.
- `#@on clear` removes the highlight.

Plot coordinates: `x = 30 + k*255/(n-1)`, `y = 125 - (value-low)/(high-low)*105`, where low and high include 0 and every series.

### 14.6 Copy-paste patterns

Chain (process or cause):

```
#@fx box 6 58 82 44 cyan inputs ; arrow 90 80 108 80 gold ; box 110 58 82 44 gold firm ; arrow 194 80 210 80 gold ; box 212 58 82 44 pink output ; move green 3 M47 112L253 112
A firm turns inputs into output.
```

Comparison:

```
#@fx box 16 30 122 92 cyan ; box 162 30 122 92 pink ; emoji 77 76 🐢 ; emoji 223 76 🚀 ; text 77 108 cyan old way ; text 223 108 pink new way ; flow 140 76 160 76 gold ; text 150 148 gold same inputs, more output
The new method produces more from the same inputs.
#@draw vs Fixed: hard to change | Variable: easy to change
#@on focus 1
#@on focus 2
#@on clear
Some inputs are fixed, and others are variable.
```

Bar race:

```
#@fx line 18 124 282 124 grey ; bar 22 124 72 84 cyan first ; bar 108 124 72 56 gold second ; bar 194 124 72 42 pink third ; text 150 18 gold each one adds less ; flow 22 30 278 30 grey
Each extra worker adds less than the one before.
```

Curve with a moving point and a marked maximum:

```
#@fx line 30 130 285 130 grey ; line 30 130 30 12 grey ; path cyan M30 130C90 125 110 40 190 30C230 25 250 40 275 55 ; ring 205 29 9 gold ; text 205 17 gold maximum ; move white 3 M30 130C90 125 110 40 190 30C230 25 250 40 275 55
Total output rises, reaches a top, and then falls.
```

Worked steps:

```
#@fx box 40 8 220 34 cyan marginal cost ; arrow 150 46 150 62 gold ; box 40 64 220 34 gold set slope to zero ; arrow 150 102 150 118 gold ; box 40 120 220 34 green find Q ; move white 3 M26 25L26 137
To find the minimum, set the slope to zero.
```

### 14.7 `#@fig` calculated figures (use these for accuracy)

Curves and values are computed, so prefer them over hand-drawn curves. One `#@+` line per part, `#@step name show|hide|focus|reset part` to animate. A part starts hidden with `hidden=1`. Step actions: `label part "text"`, `value part "text"`, `move part dx dy`, `flow part`. A figure with a mistake is not shown. Not yet tested on a phone.

```
#@fig graph.function id=g1 x=0..10 y=0..100
#@+ curve f="20*x-x^2" label="TP" color=cyan
#@+ point x=10 label="top" color=gold
Output is highest where the curve is flat.
#@fig blocks.compare id=c1
#@+ side label=Explicit points="wages; rent"
#@+ side label=Implicit points="own time; own building"
There are two kinds of cost.
#@fig data.bars id=b1
#@+ bar label=Revenue value=1200
#@+ bar label=Cost value=700
Revenue is larger than cost.
```

| Kit | Options and items |
|---|---|
| graph.function | `x= y=`, items `curve f label color`, `point`, `tangent`, `area from to` |
| math.numberline | `x= step=`, `point`, `range from to` |
| blocks.flow, cycle, tree, timeline | `node name label color icon` (tree `parent`, timeline `date`) |
| blocks.compare, causes, mindmap | `side label points` / `cause event effect` / `centre branch` |
| data.bars | `bar label value` |
| graph.market | `demand p slope`, `supply p slope`, `shift curve by` |
| mechanics.freebody, wave, projectile, beam | `force angle size label`, `resultant` / `amp cycles` / `v angle` / `load at f` |
| fields.charges, optics.lens, thermo.pv | `q=` / `f u h` / `state v p to label` |
| circuit.loop, net, phasor | `source`, `comp` / `comp type from to label` / `phasor label mag deg` |
| digital.gates, truth, kmap, timing, states | see `digital.js`, `digital-more.js` headers |
| signals.plot, conv, spectrum; control.bode, loop, rlocus | see `signals.js`, `control.js` headers |
| computing.array, flowchart, code, list, tree, network, memory | see `computing*.js`, `extra.js` headers |
| chemistry.atom, molecule, reaction, periodic | `z=` / `centre lone`, `bond` / `left right` / `mark` |
| biology.punnett, foodweb, cell | `a b` / `species`, `eats` / `type` |
| geometry.triangle, venn, angle; math.probtree | `a b c` / `set`, `both` / `deg` / `a b c` |
| language.sentence, tense, dialogue; geography.climate, layers | see `language.js`, `social.js` headers |

The exact option names are in `lecture/registry.json`.

### 14.8 Checks before publishing

```
node scripts/lecture/check.mjs lesson.wtl
node scripts/lecture/overlap.mjs lesson.wtl
```

- [ ] No spoken line relies on the automatic bullet
- [ ] Every line over 75 characters has a looping item or timed cues
- [ ] Drawings match the source: curve shapes, crossing points, numbers
- [ ] Labels fit and do not overlap (look at them, the checker does not check `#@fx`)
- [ ] Watch the lesson once on a phone and note every still moment
