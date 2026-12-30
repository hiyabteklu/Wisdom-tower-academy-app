# Lecture Content Production Manual, version 2

2026-12-30. For writing lesson scripts for the Wisdom Tower Android lecture player. This manual is self-contained: you do not need the code or GitHub. Use only the names written here. A wrong name usually shows nothing, so never guess.

Parts: A rules and commands. B drawings. C figure kits. D stage animation. E subjects, examples, checks, publishing.

How each fact was checked: figure kit examples and the Part E lessons (except the stage one) were run through the repo's lesson checker. Everything else was read from the code or the project documents. **Nothing here was tested on a phone.**

# PART A. Rules and commands

## 0. Owner rules (they override everything else)

**The screen never stays still.** While the voice talks, something must be moving, being written or being drawn.

- Use animation and accurate drawings for most lines. Bullets and notes are for definitions and key points, not filler.
- Every spoken line has its own visual command, or a looping animation still running on screen.
- The visual shows exactly what the sentence says: same names, numbers and curve shapes as the source.
- Use comparison animations for any contrast, and emojis where they fit.
- A lesson has no automatic bullets (see section 3).

**Teach a struggling student who has no teacher.**

- Deep, unhurried teaching voice. Explain each idea in plain words before its formula.
- Never put dense formulas and definitions back to back. After a hard line, add a restatement, a daily-life picture or a short question, so the student can breathe.
- Length is fine, up to 1.5 to 2 hours, when the chapter needs it.
- Written notes, equations and calculations must stay readable and complete after the voice passes.
- Keep heavy visualization: many drawings and crisp animation. The depth and pace rule is about text and speech, not about drawing less.
- No AI-style or hype phrases (for example "examiners love this", "let's dive in", "game changer").

## 1. How a lesson works

Plain text, one item per line.

| Line | Meaning |
|---|---|
| Plain text | Spoken aloud. This is one "beat" |
| `#@name ...` | Command (board, drawing, sound) |
| `#@+ ...` | One item of the `#@fig` above it |
| `@ask question` | Quiz question, spoken aloud |
| Other lines starting with `#` | Comment, ignored |
| Blank | Ignored |

- Commands go **above** the spoken line they belong to.
- Scenes are never removed: the student can scroll back.
- Every command starts with `#@`. A line like `@section Costs` is repaired by the player for section, title, write, tex, pop, emoji and choice, but the checker rejects it. `@show` and `@draw` without `#` are commands for old lessons; do not use them.
- Commands written after the last spoken line still run, at the end.

## 2. Voice writing rules

- The voice reads the raw line. No LaTeX, Markdown or symbols in spoken lines.
- Write for the ear: "V-plus", "A-d", "six millivolts", "equals".
- Very easy English (listeners are not native speakers), in the voice of an experienced professor.
- One idea per line. Keep lines short. Aim under 75 characters when the picture does not loop.
- Audio is saved per line, so editing one line remakes only that line.
- The phone voice cuts a line after 3,900 characters.

## 3. The automatic bullet (read this carefully)

A spoken line gets an automatic bullet (a cut copy of its longest sentence, about 80 characters) unless at least one of these is above it: `#@write`, `#@tex`, `#@draw`, `#@art`, `#@fx`, `#@fig`, `#@stage`, `#@sim`, `#@pop`, `#@recap`.

These do **not** count: `#@title`, `#@section`, `#@step`, `#@do`, `#@on`, `#@emoji`, `#@cam`, `#@call`, `#@back`, `#@card`, `#@circle`, `#@underline`, `#@strike`, `#@zoom`, `#@sfx`, `#@clear`.

When a line has only commands from the second list, add `#@draw none` (draws nothing, stops the bullet):

```
#@draw none
#@step q1 focus root1
This is the first answer.
```

If a `#@fig` has a mistake it is not drawn, and that line gets an automatic bullet.

## 4. Structure commands

| Command | On screen | Sound |
|---|---|---|
| `#@section 1. Name` | Topic heading (gold) | none |
| `#@title Big title` | Subtopic heading (cyan; the first of the lesson is gold), a tick on the time bar | riser |
| `#@clear` | Divider line | none |

The player rests 0.6 s after each spoken line and 0.9 s before a new section or title.

## 5. Board text and maths

| Command | What it does | Sound |
|---|---|---|
| `#@write • Full key point` | Text on the board. Words appear in step with the voice. Supports `**bold**`, `*italic*`, `==highlight==`, `[[key term]]`, `$math$` | click |
| `#@tex MC=\frac{w}{MP_L}` | One display equation (KaTeX; `\cancel` works) | swipe, ding |
| `#@pop BIG WORDS` | Large words with a screen shake. Plain text only | punch |
| `#@recap point \| point \| x wrong idea` | "Quick recap" box with ticks; `x ` gives a cross | win |
| `#@card def\|example\|mistake\|tip text` | Teaching card with a coloured left line: Definition, Worked example, Common mistake, Exam tip. Text may use bold and `$math$`. Add `#@draw none` | none |

Colour a term inside an equation to match a drawing: `#@tex V_o=-\frac{\color{#67e8f9}{R_f}}{\color{#fde047}{R_1}}V_i`

A `#@write` line containing recall, again, remember, "back to" or "earlier" scrolls back to the last picture.

## 6. Pointing and camera

| Command | What it does |
|---|---|
| `#@circle words` | Hand-drawn circle round words already on the board |
| `#@underline words` | Underline. `#@mark` and `#@ring` also only underline |
| `#@strike words` | Cross out |
| `#@zoom` | Pushes in on the last drawing or equation |
| `#@back words` | Returns to the latest drawing that contains those words (text inside the drawing). Later `cam` and `call` act on it |
| `#@cam x y w h` | Zooms the drawing to that area, in its own canvas units. `#@cam reset` returns |
| `#@call x y tx ty words` | Label with a leader line from point (x,y) to text at (tx,ty) |

Circle, underline and strike search only `#@write`, `#@tex` and question text, newest first, ignoring capitals. Words must be spelled the same. Do not use `#@cam` on a stage drawing; use `#@do ID cam x y w h`. All commands here need `#@draw none` if nothing else is on the line.

## 7. Sounds

`#@sfx name`. Audible: tick, click, pop, whoosh, swipe, punch, zap, ding, riser, wrong, win. `thud` is accepted by the checker but **makes no sound**. Most items already make their own sound; use this rarely.

## 8. Quiz

```
#@emoji 🤔
@ask Which cost does not change when rent rises?
#@choice Average cost | *Marginal cost | Total cost
```

- `*` marks the right answer (exactly one). `#@choice` goes directly after `@ask`. Never use `|` inside a choice. Use 2 to 4 choices (letters go up to F). `**bold**` and `$math$` work.
- After the question is read, a full-screen quiz opens with a 10 second countdown. The student taps, skips, or runs out of time (counted as wrong), then the lesson goes on.

# PART B. Drawings

## 9. Ready-made drawings: `#@draw type ...`

Parts are split by `|`. A wrong type draws nothing.

| Type | Syntax | Note |
|---|---|---|
| none | `none` | draws nothing (see section 3) |
| formula | `formula text` | same as `#@write` |
| steps | `steps First \| Second` | numbered bullets |
| flow | `flow A \| B \| C` | cards with arrows |
| cycle | `cycle A \| B \| C` | flow that loops back |
| story | `story 🌾 Flour \| 🍞 Bread \| caption` | emoji circles. The last part is the caption only if it has no emoji. Use plain keyboard characters in the caption (no curly quotes) |
| vs | `vs Title: p1; p2 \| Title: p1; p2` | side by side |
| bars | `bars 1 worker=10 \| 2 workers=30` | bar race |
| big | `big 90 dB \| note` | one large figure |
| eq | `eq TP \| ÷ \| L \| = \| AP` | operators must be exactly `=` `+` `−` `×` `÷` (true minus sign, not a hyphen) |
| table | `table H1;H2 \| a;b \| c;d` | rows `\|`, cells `;`, first row is the head |
| check | `check good point \| x bad point` | ticks and crosses |
| gauge | `gauge label \| 70` | 0 to 100. A value of 0 shows as 50, so use 1 |
| plot | `plot MC \| 6,3,6,15 \| AVC \| 10,7,6,7` | name then values; up to 3 lines; the axis always includes 0 |
| sketch | `sketch item; item` | section 11 |

Electronics only:

| Syntax | Draws |
|---|---|
| `circuit inverting` (or noninverting, follower, summer, subtractor, integrator, differentiator) | op-amp circuit with input and output signals |
| `pins 2,3 \| note` | 741 chip, listed pins light up |
| `scope in=10 out=40 invert clip=30 \| caption` | two waves; amplitudes in canvas units, about 0 to 55 |
| `clipping supply=12 rest=6 peak=8` | clipped output, volts |
| `transfer`, `bode`, `slew`, `triangle`, `spikes` | fixed pictures with fixed labels |

Example: `#@draw vs Fixed cost: rent; insurance | Variable cost: flour; power`

## 10. Fixed art scenes: `#@art name`

Animated, canvas 300 x 160: mic, amp, chip, pair, pushpull, balance, stages, stairs, market, bicycle, loop, rails, ideal, mixer, tank, edges. Most are for op-amp topics (market = noise removed from a voice; bicycle = correcting by feedback). A wrong name shows nothing.

## 11. Drawing your own

Colours: gold cyan pink green red violet orange white grey. `[c]` = optional colour. Items are split by `;`, so text cannot contain `;`. A badly written item is skipped with no error.

### 11.1 `#@draw sketch` (canvas 300 x 180)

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

### 11.2 `#@fx` animated scene (canvas 300 x 160)

Items appear one after another, 0.25 s apart.

```
line|arrow|flow x1 y1 x2 y2 [c]
curve x1 y1 cx cy x2 y2 [c]
path [c] SVG-path-data
box x y w h [c] [label]
bar x y w h [c] [label]        y is the base, grows up
text x y [c] words             x is the CENTRE
pop x y [c] words              large, x is the CENTRE
emoji x y symbol
ring x y r [c]                 pulsing highlight
mark x y w h [c]               blinking highlighter
spot x y r                     dims the rest
spin x y r [c]
orbit x y r [c]
point x1 y1 x2 y2 ...          a hand visits each spot
move [c] seconds SVG-path-data a dot runs along the path
current [c] SVG-path-data      stream of charges
signal x y width amp cycles [c] travelling wave
wait seconds
```

Path data may use only path letters, digits, spaces, `.`, `,` and `-`. Keep labels short: a box 82 wide holds about 11 characters. Keep everything inside the canvas.

Example: `#@fx box 10 60 70 40 gold Input; arrow 85 80 140 80; ring 180 80 30 green; move cyan 2 M85 80L140 80; pop 150 25 gold GROWTH`

### 11.3 `#@on` draw over the LAST drawing

Uses `fx` items in that drawing's coordinates. Each `#@on` replaces the one before. Extra items: `focus n` (keep card, side or row n, dim the rest; works on flow, cycle, eq cards, vs, table; row 1 is the table head; not on bars, story, check or `#@fig`) and `clear`. Add `#@draw none` when it is the only command.

| Last drawing | Canvas |
|---|---|
| sketch | 300 x 180 |
| fx, art, fig, sim | 300 x 160 |
| plot | 300 x 146 |
| circuit | 300 x 218 |
| pins, scope, gauge, clipping, transfer etc. | 300 x 130 |

Plot coordinates: `x = 30 + k*255/(n-1)`, `y = 125 - (value-low)/(high-low)*105`, where low and high include 0 and every series.

### 11.4 `#@sim` calculated waveforms (canvas 300 x 160)

`#@sim TYPE key=value`. TYPE: `inverting`, `noninverting`, `lowpass`, `integrator`, `slew`. Any other word draws a follower, so spell it exactly.

| Key | Meaning | Default |
|---|---|---|
| vin | input peak, V | 1 |
| f | frequency, Hz | 1000 |
| wave | `square` (otherwise sine) | sine |
| r1, rf | op-amp resistors (inverting, noninverting) | 10k, 100k |
| vsat | output limit (inverting, noninverting, integrator) | 13 |
| r, c | lowpass and integrator | 10k, 10n |
| sr | slew rate in V per microsecond | 0.5 |

Suffixes p n u m k M. Shows Vin (gold), Vo (cyan), peak values and a moving time marker. Op-amps are ideal apart from vsat.

Example: `#@sim inverting r1=10k rf=100k vin=2 vsat=13 f=1k`

## 12. Motion design

### 12.1 Why screens freeze

- Estimated line length is `0.9 + characters / 14` seconds, then the real voice length.
- Commands above a line appear one after another in the first 70% of it, at most 1.8 s apart.
- Most drawings finish building in 1.5 to 8 s. A long line needs a looping item or several timed cues.
- Only the newest picture keeps moving. Older ones stop after about 4 s.
- Best fix: shorten the line.

Keeps moving: fx `flow move ring mark spin orbit current signal point`, sketch `flow`, art scenes, `signals.plot`, `#@sim`, stage parts that are running. Moves once then still: other fx and sketch items, `#@draw` text cards, `#@write`, `#@tex`, other `#@fig` kits (use `#@step ... flow` or `#@on move ...`). Every `#@fx` scene should contain a looping item.

### 12.2 What to draw for each kind of sentence

| The voice says | Show |
|---|---|
| definition | `#@write` with [[term]], then an fx chain |
| process, cause and effect | fx boxes and arrows with a `move` dot, `blocks.flow` or `blocks.causes` |
| contrast | `blocks.compare` with `#@step focus`, or `#@draw vs` with `#@on focus 1` / `focus 2` |
| numbers, more or less | `data.bars` or `#@draw bars` |
| curve, maximum, minimum | `graph.function`, then `#@step` or `#@on ring` |
| list of examples | `#@draw story` or an fx emoji row with a `move` line |
| formula | `#@tex`, then a picture of what it means |
| calculation | one `#@tex` or `#@draw eq` per step |
| one key word | `#@pop` |
| story or real example | emoji scene or stage emoji actor |

### 12.3 Emojis

| Command | What it does |
|---|---|
| `#@emoji 💡` | Big emoji over the screen, gone after 2 s. Not shown when scrolling back |
| `#@emoji 🤔` | Same, plus a 1.8 s thinking pause after the line. Use before `@ask` |
| `emoji x y 🏭` inside `#@fx` | Small emoji that stays |

Use big emojis at turning points (💡 💵 ⚠️ ✅ ❌ 📈 📉), about one every 5 to 8 lines, never two on one line. A big emoji alone does not satisfy section 0.

### 12.4 Copy-paste patterns

Chain:

```
#@fx box 6 58 82 44 cyan inputs ; arrow 90 80 108 80 gold ; box 110 58 82 44 gold firm ; arrow 194 80 210 80 gold ; box 212 58 82 44 pink output ; move green 3 M47 112L253 112
A firm turns inputs into output.
```

Comparison:

```
#@fx box 16 30 122 92 cyan ; box 162 30 122 92 pink ; emoji 77 76 🐢 ; emoji 223 76 🚀 ; text 77 108 cyan old way ; text 223 108 pink new way ; flow 140 76 160 76 gold ; text 150 148 gold same inputs, more output
The new method produces more from the same inputs.
#@draw vs Fixed: hard to change | Variable: easy to change
Some inputs are fixed, and others are variable.
#@draw none
#@on focus 1
A fixed input is hard to change.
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

# PART C. Figure kits: `#@fig`

Curves and values are calculated, so prefer these over hand drawing. Canvas 300 x 160 for every kit.

```
#@fig kit.type id=name option=value
#@+ item key=value key="value with spaces"
Spoken line.
#@draw none
#@step name focus part
Next spoken line.
```

## 13. Rules for all kits

- Always give `id=`, different for every figure in the lesson.
- A value with spaces needs double quotes. A value cannot contain a double quote.
- `#@+` lines follow the `#@fig` line with nothing between.
- A figure with a mistake is **not shown at all**, with no message to the student.
- A figure builds part by part in the order written, with entrance sounds. Write parts in teaching order.
- Colours: gold cyan pink green red violet orange white grey.
- Options not listed here are rejected by the checker.

### Steps (change a figure while you talk)

`#@step name action part`, after the figure, with `#@draw none` if it is the only command.

| Action | Effect |
|---|---|
| show, hide | part appears or disappears |
| focus | part bright, all others dim |
| reset | ends focus: `#@step name reset` |
| `label part "text"` | yellow tag above the part |
| `value part "text"` | replaces the first text in the part |
| `move part dx dy` | slides the part (two whole numbers, canvas units) |
| `flow part` | the part's lines become moving dashes (loops) |

A part name that does not exist means the step is ignored. `hidden=1` (start hidden) works **only** in graph.function, math.numberline, blocks.flow, blocks.cycle, blocks.tree and blocks.timeline. Never write `hidden=0`; it also hides. In other kits use `#@step name hide part` on the first line.

## 14. Graphs and numbers

### graph.function

Options `id`, `x=0..10` (default -5..5), `y=0..100` (default: fits the curves and includes 0).

| Item | Keys | Part name |
|---|---|---|
| `curve` (at least one) | f, label, color | curve1, curve2 |
| `point x=2` | label, color, on=curve2 | point1 |
| `point roots` | color, on | root1, root2 |
| `tangent x=1` | label, color, on | tangent1 |
| `area from=0 to=2` | label, color, on | area1 |

Formulas use `x`, `pi`, `e`, `+ - * / ^ ( )`, `2x`, sin cos tan sqrt abs ln log (base 10) exp. Put brackets after a function: `sin(2x)`. A point outside the graph, or `roots` with no crossing, breaks the figure.

```
#@fig graph.function id=g1 x=0..20 y=0..110
#@+ curve f="20*x-x^2" label=TP color=cyan
#@+ point x=10 label=top color=gold
#@+ tangent x=4
#@+ area from=0 to=4 color=green
```

### math.numberline

Options `id`, `x=-5..5`, `step=1` (at most 40 ticks). Items: `point x label color` (point1), `range from to label color` (range1).

```
#@fig math.numberline id=n1 x=-5..5 step=1
#@+ range from=-3 to=2 label=between color=green
#@+ point x=-3 label=start
```

### data.bars

1 to 8 `bar label value` (value 0 or more). Parts bar1, bar2.

```
#@fig data.bars id=b1
#@+ bar label=Revenue value=1200
#@+ bar label=Cost value=700
```

### graph.market

`demand p= slope=` (slope negative), `supply p= slope=` (slope positive), optional `shift curve=demand|supply by=`. p is the price at Q=0. The lines must cross between Q above 0 and Q = 10, before and after the shift. Parts demand, supply, eq, shifted, eq2.

```
#@fig graph.market id=m1
#@+ demand p=10 slope=-1
#@+ supply p=2 slope=1
#@+ shift curve=demand by=2
```

## 15. Block diagrams

Nodes: `node NAME label=".." icon=🌾 color=`. NAME is the part name. A label too long for its box breaks the figure, so use 1 to 3 words.

| Kit | Limits | Extra keys |
|---|---|---|
| blocks.flow | 2 to 9 nodes | |
| blocks.cycle | 2 to 6 nodes | |
| blocks.tree | 2 to 12 nodes, one without a parent | parent=NAME |
| blocks.timeline | 2 to 6 nodes | date= |

```
#@fig blocks.flow id=f1
#@+ node a label=Teff icon=🌾
#@+ node b label=Mill icon=⚙️
#@+ node c label=Injera icon=🫓
```
```
#@fig blocks.cycle id=c1
#@+ node a label=Evaporate
#@+ node b label=Condense
#@+ node c label=Rain
```
```
#@fig blocks.tree id=t1
#@+ node a label=Costs
#@+ node b label=Fixed parent=a
#@+ node c label=Variable parent=a
```
```
#@fig blocks.timeline id=tl
#@+ node a label=Adwa date=1896
#@+ node b label=Occupation date=1936
#@+ node c label=Liberation date=1941
```

**blocks.compare**: 2 or 3 `side label points="a; b"` (at most 4 points). Parts side1, side2.

```
#@fig blocks.compare id=cp
#@+ side label=Explicit points="wages; rent"
#@+ side label=Implicit points="own time; own building"
```

**blocks.causes**: exactly one `event`, up to 4 `cause` and 4 `effect`, each with `label`. Parts cause1, event, effect1.

```
#@fig blocks.causes id=cs
#@+ cause label=Drought
#@+ cause label=Pests
#@+ event label="Low harvest"
#@+ effect label="High price"
```

**blocks.mindmap**: one `centre`, 1 to 6 `branch`, each with `label`. Parts centre, branch1.

```
#@fig blocks.mindmap id=mm
#@+ centre label=Market
#@+ branch label=Buyers
#@+ branch label=Sellers
#@+ branch label=Price
```

## 16. Physics

**mechanics.freebody**: `force angle size label` (angle in degrees: 0 right, 90 up, 180 left, 270 down; size above 0) and optional `resultant`. Parts force1, resultant. If the resultant points the same way as a force, their labels overlap.

```
#@fig mechanics.freebody id=fb
#@+ force angle=270 size=50 label=mg
#@+ force angle=90 size=80 label=N
#@+ force angle=0 size=30 label=F
#@+ resultant
```

**mechanics.wave**: `amp` (only changes the label), `cycles` 1.5 to 6. Parts wave, wavelength, amplitude.

```
#@fig mechanics.wave id=wv amp=2 cycles=3
```

**mechanics.projectile**: `v` in m/s, `angle` between 0 and 90; g = 9.8. Height, range and time are calculated. Parts path, velocity, apex, range.

```
#@fig mechanics.projectile id=pj v=20 angle=45
```

**mechanics.beam**: `length`; 1 to 4 `load at f` (kN). Reactions and shear force are calculated. Parts beam, load1, ra, rb, shear.

```
#@fig mechanics.beam id=bm length=6
#@+ load at=2 f=10
#@+ load at=4 f=5
```

**fields.charges**: `q=` one or two non-zero charges, comma separated. Field lines calculated. Parts lines, q1, q2.

```
#@fig fields.charges id=ch q=1,-1
```

**optics.lens** (thin lens): `f` (negative = diverging), `u` object distance above 0 and different from f, `h` object height. Image distance and magnification shown. Parts lens, object, rays, image.

```
#@fig optics.lens id=ln f=10 u=30 h=8
```

**thermo.pv**: 2 to 6 `state v p to label`. `to` = line, isothermal or adiabatic (gamma 1.4), the path to the next state. For curved paths the numbers must truly fit (within 2%). `close=yes` on the figure joins last to first. Parts state1, path1.

```
#@fig thermo.pv id=pv
#@+ state label=A v=1 p=4 to=isothermal
#@+ state label=B v=4 p=1 to=line
#@+ state label=C v=1 p=1
```

## 17. Circuits

**circuit.loop**: one `source label`, then `comp id type label group`. Types resistor, capacitor, inductor, lamp, switch. Same `group` = parallel. 1 to 4 places, at most 3 in parallel. Do not use id V. Parts V and the ids.

```
#@fig circuit.loop id=cl
#@+ source label=12V
#@+ comp id=R1 type=resistor label=R1
#@+ comp id=R2 type=resistor group=p
#@+ comp id=R3 type=resistor group=p
```

**circuit.net**: any connections. 2 to 9 `comp id type from to label`. Types as above plus vsource and isource. Node `0` is ground and is required. At most 4 other nodes, each with at least 2 connections. For vsource, `from` is the + end. For isource, the arrow tip is at `to`. It draws only; it does not calculate. Parts ids and node names.

```
#@fig circuit.net id=cn
#@+ comp id=V1 type=vsource from=a to=0 label=10V
#@+ comp id=R1 type=resistor from=a to=b label=2k
#@+ comp id=R2 type=resistor from=b to=0 label=3k
```

**circuit.phasor**: 1 to 4 `phasor label mag deg`. Parts ph1, ph2.

```
#@fig circuit.phasor id=ph
#@+ phasor label=V mag=10 deg=0
#@+ phasor label=I mag=5 deg=-37
```

## 18. Digital logic

**digital.gates**: `gate id type in`. Types and, or, not, nand, nor, xor. `not` takes one input, the others two (`in=A,B`). An input that is not an earlier gate id is a signal. 1 to 6 gates, at most 6 signals. The last gate is output Y. Parts gate ids.

```
#@fig digital.gates id=dg
#@+ gate id=g1 type=and in=A,B
#@+ gate id=g2 type=or in=g1,C
```

**digital.truth**: `f="AB+C'"`, 1 to 3 capital-letter variables; `+` OR, side by side AND, `'` NOT, brackets. Table calculated. Parts row0 to row7.

```
#@fig digital.truth id=tt f="AB+C'"
```

**digital.kmap**: `vars` 2 to 4, `ones=`, `dc=` (don't care) cell numbers; `group cells=` must be a valid group of 1, 2, 4, 8 or 16 cells. Parts m0, m1, group1.

```
#@fig digital.kmap id=km vars=4 ones=0,1,4,5 dc=2
#@+ group cells=0,1,4,5
```

**digital.timing**: 1 to 4 `signal name bits` (2 to 16 bits). Parts sig1.

```
#@fig digital.timing id=tm
#@+ signal name=CLK bits=0101
#@+ signal name=Q bits=0011
```

**digital.states**: 2 to 5 `state id label`, then `edge from to label`. Parts state ids, edge1.

```
#@fig digital.states id=st
#@+ state id=S0
#@+ state id=S1
#@+ edge from=S0 to=S1 label=1
#@+ edge from=S1 to=S0 label=0
```

## 19. Signals and control

**signals.plot**: a moving oscilloscope. `shape` = sine, square, triangle, ramp (drawn as sawtooth), step, impulse, exp. `cycles` (default 2), `amp` (default 1; 0.5 is half height, any value of 1 or more fills the screen). Part signal. **Warning: a misspelled shape is not rejected. It draws a sine wave under your word.**

```
#@fig signals.plot id=sp shape=sine amp=1 cycles=2
```

**signals.conv**: `x=` and `h=`, at most 6 numbers each; the convolution is calculated. Parts x, h, y.

```
#@fig signals.conv id=cv x=1,1,1 h=1,2
```

**signals.spectrum**: `f=` frequencies and `a=` amplitudes, same count, up to 7, none negative. Parts s1, s2.

```
#@fig signals.spectrum id=sc f=1,3,5 a=1,0.33,0.2
```

**control.bode**: `gain` (not 0), `poles`, `zeros` as corner frequencies of 0 or more (0 = at s=0); at least one pole or zero. Parts mag, phase.

```
#@fig control.bode id=bd gain=10 poles=1,100 zeros=10
```

**control.loop**: `g`, `h` block labels, at most 12 characters, no spaces unless quoted. Negative feedback. Parts input, sum, forward, output, feedback.

```
#@fig control.loop id=lp g=G(s) h=H(s)
```

**control.rlocus**: real `poles` (1 to 4) and `zeros` (fewer than poles), between -20 and 20. Parts locus, poles, zeros.

```
#@fig control.rlocus id=rl poles=0,-2,-4 zeros=-5
```

## 20. Computing

**computing.array**: 1 to 10 `cell value` (4 characters). Index numbers from 0 shown. Parts cell1.

```
#@fig computing.array id=ar
#@+ cell value=5
#@+ cell value=2
#@+ cell value=9
```

**computing.flowchart**: 2 to 5 `step id type label no`, top to bottom. type start, process, decision, end. label up to 22 characters. `no=` names another step. Parts the ids.

```
#@fig computing.flowchart id=fc
#@+ step id=s type=start label=Start
#@+ step id=t type=decision label="n > 0?" no=e
#@+ step id=p type=process label="print n"
#@+ step id=e type=end label=End
```

**computing.code**: 1 to 9 short `line text indent`. Use focus to trace. No double quotes inside the code. Parts line1.

```
#@fig computing.code id=cd
#@+ line text="for i in range(3):"
#@+ line text="print(i)" indent=1
```

**computing.list** (linked list): 1 to 5 `node value` (3 characters). Parts node1, null.

```
#@fig computing.list id=li
#@+ node value=5
#@+ node value=8
```

**computing.tree** (binary search tree): `values=` up to 15 different whole numbers 0 to 999, at most 4 levels. Parts n50, n30.

```
#@fig computing.tree id=tr values=50,30,70,20
```

**computing.network**: 2 to 8 `node id`, then `link from to cost`. `path=A-C` calculates the shortest route. Parts node ids, link1, path.

```
#@fig computing.network id=nw path=A-C
#@+ node id=A
#@+ node id=B
#@+ node id=C
#@+ link from=A to=B cost=4
#@+ link from=B to=C cost=1
#@+ link from=A to=C cost=9
```

**computing.memory**: 1 to 6 `cell name value addr`. Parts m1.

```
#@fig computing.memory id=me
#@+ cell name=x value=5 addr=100
#@+ cell name=p value=100 addr=104
```

## 21. Chemistry and biology

**chemistry.atom**: `z` 1 to 20. Parts nucleus, shell1.

```
#@fig chemistry.atom id=at z=11
```

**chemistry.molecule**: `centre`, `lone` pairs, `bond atom order` (1 to 3). Allowed bonds+lone: 1+0, 2+0, 3+0, 2+1, 4+0, 3+1, 2+2. Shape name calculated. Parts centre, bond1, lone1, shape.

```
#@fig chemistry.molecule id=mo centre=O lone=2
#@+ bond atom=H order=1
#@+ bond atom=H order=1
```

**chemistry.reaction**: `left` and `right` must balance, at most 6 elements. No charges or state symbols. Parts left, right, el1.

```
#@fig chemistry.reaction id=rx left=2H2+O2 right=2H2O
```

**chemistry.periodic**: first 20 elements; `mark` 1 to 20. Parts e1 to e20.

```
#@fig chemistry.periodic id=pe mark=11
```

**biology.punnett**: `a`, `b` = two alleles of one gene (Aa). Ratio calculated. Parts c1 to c4, ratio.

```
#@fig biology.punnett id=pn a=Aa b=Aa
```

**biology.foodweb**: 2 to 10 `species id level name` (level 1 to 4, at most 4 per level, 11 characters), then `eats from to` going to a higher level. Parts species ids, link1.

```
#@fig biology.foodweb id=fw
#@+ species id=grass level=1 name=Grass
#@+ species id=goat level=2 name=Goat
#@+ species id=hyena level=3 name=Hyena
#@+ eats from=grass to=goat
#@+ eats from=goat to=hyena
```

**biology.cell**: `type=plant` or `animal`. Parts membrane, cytoplasm, nucleus, mitochondrion; plant also wall, vacuole, chloroplast.

```
#@fig biology.cell id=ce type=plant
```

## 22. Geometry and probability

**geometry.triangle**: sides `a b c` that make a triangle; angles calculated. Parts a b c A B C.

```
#@fig geometry.triangle id=tg a=3 b=4 c=5
```

**geometry.venn**: two `set label`, optional `both label`. Parts set1, set2, both.

```
#@fig geometry.venn id=vn
#@+ set label=Even
#@+ set label=Prime
#@+ both label=2
```

**geometry.angle**: `deg` above 0 and below 360. Parts rays, angle.

```
#@fig geometry.angle id=an deg=60
```

**math.probtree**: `a` = P(A), `b` = P(B given A), `c` = P(B given not A). Parts p1 to p4.

```
#@fig math.probtree id=pt a=0.6 b=0.5 c=0.2
```

## 23. Language and geography

**language.sentence**: 1 to 6 `word text role`. Parts word1.

```
#@fig language.sentence id=se
#@+ word text=Abebe role=subject
#@+ word text=reads role=verb
#@+ word text="a book" role=object
```

**language.tense**: 1 to 6 `event when label`; when = past, now, future; label up to 14 characters; 2 per time at most. Parts e1.

```
#@fig language.tense id=te
#@+ event when=past label=ate
#@+ event when=now label=eating
#@+ event when=future label="will eat"
```

**language.dialogue**: 1 to 5 `say who text` (36 characters). Parts m1.

```
#@fig language.dialogue id=di
#@+ say who=Sara text="Where is the library?"
#@+ say who=Dawit text="Next to the hall."
```

**geography.climate**: `temp=` and `rain=`, 12 monthly values each. Parts temp, rain.

```
#@fig geography.climate id=cm temp=16,17,18,18,18,17,15,15,16,16,15,15 rain=13,38,68,86,86,138,280,300,170,35,9,6
```

**geography.layers**: layers of the Earth. Parts crust, mantle, outer, inner.

```
#@fig geography.layers id=ly
```

# PART D. Stage animation: `#@stage`

Free animation on a canvas **300 wide, 220 high** (x right, y down).

**Version warning.** The project notes say stage drawings need app version code 8 or later, and older apps draw nothing. The app's build file currently says 7. Not verified which version students have. Ask the owner before relying on a stage for something essential. No checker tests stage lines, and none of it was seen on a phone.

## 24. Basics

```
#@stage s1
#@part ball circle x=40 y=110 radius=12 color=gold
#@part road path d="M20 150H280" color=grey
Here is a ball on a road.
#@draw none
#@do s1 to ball x=260 ; say ball text="moved"
The ball moves to the far end.
```

- `#@stage ID` starts a stage. Use a new ID every time. ID and part names use letters, numbers and _ only.
- `#@part NAME KIND key=value` lines belong to the latest stage.
- `#@do ID verb part key=value ; verb part` animates it. A line with only `#@do` needs `#@draw none`.
- `#@stage ID upgrade` hides the `#@fx` and `#@on` lines after it (until the next title, section, figure or drawing), so old apps still show them.
- Time runs only while the lesson plays.

Common keys: x y, s (size, 1), r (turn, degrees), o (opacity), color, fill, width, soft=1 (shading), label, lx ly (label offset), font, ink (label colour), group, hidden=1, in=PARENT (child moves with parent), on="path" with t=0..1 (travel along it).

Colours: gold cyan pink green violet white grey red orange blue. Basic shapes also: brown skin dark teal.

| Verb | Effect |
|---|---|
| `show part`, `hide part` | appear, disappear |
| `draw part dur=1.5` | the line traces itself |
| `to part x= y= s= r= o= color= d=` | glides to new values (also a k t ang radius cycles amp ph vx vy run) |
| `run part`, `stop part` | starts or stops its movement |
| `loop part x= y= s= r= per=2 spin=4` | repeating wobble or spin; `loop part t=1 per=4` travels its path again and again; `loop part` alone stops |
| `say part text=".."` | changes the label (no `;` in text) |
| `focus a,b` | dims all other parts (names or groups); `focus` alone clears |
| `cam x y w h` | zooms; `cam` alone resets |

Add `after=3` to any item to delay it 3 seconds.

## 25. Basic kinds

| Kind | Keys |
|---|---|
| path | d= (SVG path) |
| circle, ellipse | radius, or rx ry |
| box | w h round |
| tri | arrow-head shape |
| text | label |
| cap | capacitor, charges swap with a swarm named in of= |
| coil | glows with the swarm in of= |
| swarm | moving dots: n (40 max), size, on="path" mode=flow, or area="x y w h"; of= |
| plot | fn=sine cosine square triangle decay rise line parabola; x y (left end of zero line) w amp cycles ph speed |
| vector | x y vx vy in canvas units (negative vy is up) |
| field | type=spread source rotation vortex uniform shear saddle charges wires; x y k ang; q="x,y,q;x,y,q"; area="x y w h"; gap; dots |
| probe | of=FIELD x y radius mode=flux or circ, ratio=1: live outflow or circulation |
| paddle | of=FIELD x y: turns with local curl |

50 canvas units = 1 physics unit. Declare the field before its probe and paddle. `run` makes field particles, plot speed and paddles move.

Example (LC tank):

```
#@stage lc
#@part loop path d="M50 117V85H120V101M120 149V165H50V133" color=grey
#@part q swarm of=q on="M50 85H120V165H50Z" n=14 color=gold
#@part c cap of=q x=50 y=125
#@part l coil of=q x=120 y=125
#@draw none
#@do lc run q
The charge moves back and forth between the capacitor and the coil.
```

## 26. Graph, 3D, phasor and symbol kinds

Formulas: `x a k t p pi e`, `+ - * / ^`, sin cos tan exp ln log sqrt abs sign floor atan step sinc. Write `2*x`, never `2x`. A bad formula draws nothing.

| Kind | Keys |
|---|---|
| graph | axes: x y (BOTTOM LEFT), w h, xr=0..10, yr=-1..1, xl yl |
| func | same x y w h xr yr; f="a*sin(k*x+p)"; g= for parametric (x=f, y=g) with u=0..6.28; shade=0..3; rect=1 (cycles = number of rectangles); dot=1 or tangent=1 at x=t |
| solid | shape=axes, vector (q="1,1,0;0,1,1"), cube, sphere, cylinder, surface (f uses x and z), helix, emwave; size tilt ang speed color2 |
| phasor | radius ang speed wave=1 w cycles |
| symbol | type=resistor inductor capacitor battery vsource acsource isource diode zener led lamp ground switch npn pnp nmos pmos opamp and or not nand nor xor; 60 wide, centred; r= turns it. switch: k=0 closed, k=1 open (default) |
| readout | live number: f= pre= unit= places= |

`to` can change a k t ph ang radius cycles x y s r.

```
#@stage d1
#@part ax graph x=40 y=190 xr=0..6 yr=0..36 xl=x yl=y
#@part c func x=40 y=190 xr=0..6 yr=0..36 f=x^2 tangent=1 t=1 color=gold
#@draw none
#@do d1 draw ax ; draw c dur=2
This curve is y equals x squared.
#@draw none
#@do d1 to c t=5
Watch the tangent become steeper as we move right.
```

## 27. Physics simulator and free shapes

**sim**: the script gives the law, the app solves it. `#@part s sim x=150 y=110 bodies="a:0,1,1,2,0;b:-1,0,2"`. Body = `name:x,y,mass,vx,vy` in units (50 = 1 unit, y UP, origin at the part's x,y).

| Key | Meaning |
|---|---|
| force | `"a: -4*x, -9.8*m"` (formulas of x y vx vy m t and constants; several split by `;`; `all:` applies to every body) |
| consts | `"K=3,G=9.8"` |
| link | `"a-b spring k L damp; a-ground rod L; a-b gravity G; a-b coulomb K; a-b repel K"`. ground is at 0,0; another point needs all numbers: `a-ground rod 2 0 0 0 1` puts it at x=0 y=1 |
| g, drag | gravity, drag |
| walls=1, box="-3 -2 3 2", bounce=0.9 | walls |
| pin="a", trail=1, vectors=1, names=1 | hold still, show path, velocity, names |

`run s` starts it. To restart, send a new number: `to s k=2`, then `k=3`.

```
#@stage orbit
#@part s sim x=150 y=110 bodies="sun:0,0,8;p:1.4,0,1,0,2.4" link="p-sun gravity 8" pin="sun" trail=1 names=1
#@draw none
#@do orbit run s
The planet keeps falling toward the sun and keeps missing it.
```

| Kind | Keys |
|---|---|
| shape | pts="0,0 50,0 25,40" closed=1 fill=gold fo=0.3 dash=1 |
| curve | fx="40*cos(u)" fy="40*sin(u)" u=0..6.28 arrow=1 n= (canvas units from the part's x,y, y up) |
| arrows | one arrow from formulas: fx="2" fy="1" scale=30 text="F"; animate with `to a= k=` |
| mark | type=arc (ang radius), brace (w) or dim (w, default); text= |
| table | rows="V,I;1,2;2,4" cw rh; `to t=2` shows 2 rows |

## 28. DC circuit solver

`#@part c1 circuit x=60 y=60 nodes="a:0,0;b:100,0;c:100,80;d:0,80" ground=d parts="V1 vsource d a 12; R1 resistor a b 100; R2 resistor b c 200; R3 resistor c d 100"`

- A part is `ID type nodeA nodeB value`. vsource or battery (volts; node B is the + end), resistor or lamp (ohms), isource (amps, pushes from A to B), switch, diode, led.
- Every current is calculated and labelled. `run c1` moves the charge dots.
- Switch, diode and led use the part's `k`: **k=0 conducts, k=1 (the default) is open or blocking**. Change with `to c1 k=0`.
- DC only. No capacitor or inductor. Parts have no symbols: add `symbol` parts on top.

## 29. Emoji actors

`#@part cat emoji sym=🐱 x=60 y=150 size=36 say="cat"`

- Keyframes: `x=0 y=0 key="0:40,150;2:200,100,1.5,20;4:260,150,1,0,0"` (time:x,y,size,turn,opacity). Play with `run`, or scrub with `to cat t=2`. `loop=1` repeats. `ease=smooth|linear|in|out|bounce`.
- Behaviours: bounce=1 (seconds per hop) height=14, shake=3, pulse=1, spin=4, flip=1. **They move only after `run cat`.**
- Move it with `to cat x=200 s=1.5`.
- Do not use `on=` with an emoji kind: reading the code, the movement is applied twice and it lands in the wrong place. To follow a path, use `key=`, or a `text` kind: `#@part car text label=🚗 on="M20 150H280"` then `to car t=1`.

```
#@stage walk
#@part man emoji sym=🚶 x=0 y=0 key="0:30,150;4:270,150" loop=1
#@draw none
#@do walk run man
A worker walks from home to the factory.
```

## 30. Time circuits, AC, transistor, unit circle, waves

`#@do ID run part` repeats. `to part t=1` is one pass.

| Kind | Keys (x y = lower left of graph) |
|---|---|
| transient | type=rc, rl or rlc; volt res cap ind w h |
| ac | res ind cap freq w h (x y = left end of zero line); series RLC, true phase |
| bjt | vcc rc beta ib (microamps) swing w h; common emitter load line |
| unitcircle | size w (x y = centre) |
| medium | mode=transverse or long, amp, w |

Plain numbers in SI units: `cap=0.000001` is 1 uF.

```
#@stage t1
#@part a transient x=60 y=170 type=rc volt=10 res=1000 cap=0.000001
#@draw none
#@do t1 run a
The capacitor voltage climbs fast at first, then slows down.
```

**Stage cannot do:** chemistry bonding, cell structures, fluids, heat flow.

# PART E. Subjects, examples, checks, publishing

## 31. Which subject uses which kit

Every subject also uses `#@write`, `#@tex`, `#@fx`, `#@draw` and quizzes.

| Course | Main kits and tools |
|---|---|
| Mathematics, Applied Math I, Maths for natural or social science (Grades 9-12, Freshman, Remedial) | graph.function, math.numberline, geometry.*, math.probtree, stage graph/func/unitcircle |
| Physics (Grades 9-12, Freshman) | mechanics.*, fields.charges, optics.lens, thermo.pv, stage sim/vector/field |
| Chemistry | chemistry.*, data.bars, blocks.flow |
| Biology | biology.*, blocks.cycle, blocks.tree |
| Economics (also Econ1011), Entrepreneurship | graph.market, graph.function, data.bars, blocks.compare |
| Geography | geography.*, data.bars, blocks.causes |
| History, Civics, Anthropology, Global Trends | blocks.timeline, blocks.causes, blocks.compare, blocks.mindmap |
| English, English 1 and 2 | language.*, blocks.compare |
| Logic | geometry.venn, blocks.tree, digital.truth |
| Psychology, Inclusiveness, Physical Fitness | blocks.*, emoji actors, data.bars |
| Emerging Technology | blocks.*, computing.network |
| C++ Programming, ECEg3101 Object Oriented Programming, programming and data structures courses | computing.* |
| ECEg2041 to 2070, ECEg3071 Applied Electronics II, microelectronics, labs and workshops | circuit.*, `#@draw circuit/pins/scope/clipping`, `#@sim`, stage circuit/transient/bjt |
| ECEg3081 Signals and Systems, signal processing, communication | signals.*, stage plot/phasor |
| Control courses | control.*, graph.function |
| ECEg3102 Digital Logic Design, computer architecture, microcomputers, embedded | digital.*, computing.memory |
| ECEg3051 Electromagnetic Fields, waves, antennas | fields.charges, stage field/probe/paddle/solid |
| ECEg3052 Materials, ECEg3061 Computational Methods | chemistry.atom, data.bars, graph.function, computing.flowchart |
| ECEg3082 Network Analysis, power systems, machines, installation | circuit.net, circuit.phasor, stage ac/symbol |
| MEng3052 Thermodynamics | thermo.pv, graph.function |
| MEng2061, Math2061, CEng2051 and any course not listed | course names not checked: choose by the topic of the chapter |
| Computer networks and security | computing.network, computing.flowchart |
| COC and aptitude | by topic |

ECE Year 1 and Year 5 had no course list available: choose by topic. Remedial subjects follow the row of the same subject.

## 32. Worked examples

These passed the checker with no automatic bullets. Real lessons are much longer and slower.

### Mathematics

```
#@section 1. Quadratic equations
#@title Where a curve meets zero
#@fig graph.function id=q1 x=-1..5
#@+ curve f="x^2-4x+3" color=cyan label=y
#@+ point id=low x=2 label=lowest color=gold hidden=1
Picture a ball that goes down, touches a lowest point, and comes back up.
#@draw none
#@step q1 show low
The lowest point of this curve is at x equals two.
#@tex x^2-4x+3=0
We want the places where the height of the curve is zero.
#@tex (x-1)(x-3)=0
We split the expression into two brackets.
#@write • A product is zero only when **one factor is zero**
So either the first bracket is zero, or the second one is.
#@fig math.numberline id=q2 x=0..5 step=1
#@+ point x=1 label=first color=green
#@+ point x=3 label=second color=pink
The two answers are one and three.
#@emoji 🤔
@ask What are the two answers of x squared minus five x plus six equals zero?
#@choice *Two and three | One and six | Minus two and minus three
```

### Circuits

```
#@section 2. A voltage divider
#@title Two resistors share a voltage
#@fig circuit.net id=vd
#@+ comp id=V1 type=vsource from=a to=0 label=10V
#@+ comp id=R1 type=resistor from=a to=b label=2k
#@+ comp id=R2 type=resistor from=b to=0 label=3k
Here a ten volt source feeds two resistors, one after the other.
#@draw none
#@step vd focus R2
We want the voltage across the lower resistor.
#@tex V_{out}=V_s\frac{R_2}{R_1+R_2}
The lower resistor takes its share of the total resistance.
#@tex V_{out}=10\times\frac{3}{2+3}=6\,V
Three parts out of five, taken from ten volts, gives six volts.
```

### Economics

```
#@section 3. Supply and demand
#@title When buyers want more
#@fig graph.market id=ec
#@+ demand p=10 slope=-1
#@+ supply p=2 slope=1
#@+ shift curve=demand by=2
#@step ec hide shifted
#@step ec hide eq2
The falling line shows buyers, and the rising line shows sellers. They meet at four units and a price of six.
#@draw none
#@step ec show shifted
Now more people want the good, so the demand line moves up.
#@draw none
#@step ec show eq2
The new meeting point is five units at a price of seven.
#@recap Demand up raises price | It also raises quantity | x The supply line did not move by itself
```

### Chemistry

```
#@section 4. Making water
#@title Balancing a reaction
#@fig chemistry.molecule id=w1 centre=O lone=2
#@+ bond atom=H order=1
#@+ bond atom=H order=1
A water molecule has one oxygen atom holding two hydrogen atoms, and it is bent.
#@fig chemistry.reaction id=w2 left=2H2+O2 right=2H2O
Two molecules of hydrogen and one of oxygen make two molecules of water.
#@draw none
#@step w2 focus el1
Count the hydrogen. There are four on the left and four on the right.
```

### Language

```
#@section 5. Past, now and future
#@title Three times of one verb
#@fig language.tense id=en
#@+ event when=past label=ate
#@+ event when=now label=eating
#@+ event when=future label="will eat"
Think about one meal, seen from three different moments.
#@write • [[Past tense]]: the action is already finished
When the meal is finished, we say, I ate.
#@fig language.sentence id=en2
#@+ word text=I role=subject
#@+ word text="will eat" role=verb
#@+ word text=injera role=object
For a meal that has not started, we say, I will eat injera.
#@pop WELL DONE
#@emoji ✅
You have finished these short examples.
```

### Stage lesson (from the project's demo, not checked)

```
#@title Tank, amplifier and feedback
#@stage osc
#@part loop path d="M50 117V85H120V101M120 149V165H50V133" group=tank color=grey
#@part in path d="M120 85H150V125H178" group=amp
#@part amp tri x=200 y=125 group=amp color=cyan label="amp" lx=-6
#@part dc box x=200 y=45 w=90 group=amp color=gold label="DC supply" hidden=1
#@part fb path d="M228 125H265V195H85V165" group=feedback color=pink hidden=1
#@part fbq swarm on="M228 125H265V195H85V165" n=9 mode=flow group=feedback color=pink hidden=1
#@part q swarm of=q on="M50 85H120V165H50Z" n=14 group=tank color=gold
#@part c cap of=q x=50 y=125 group=tank
#@part l coil of=q x=120 y=125 group=tank
#@draw none
A feedback oscillator has a tank, an amplifier and a feedback path.
#@draw none
#@do osc focus tank ; run q
The tank decides how fast the signal swings.
#@draw none
#@do osc focus amp,tank ; show dc
The amplifier takes energy from the supply and replaces what the tank loses.
#@draw none
#@do osc focus feedback ; show fb ; show fbq ; run fbq
The feedback path sends part of the output back, with the correct timing.
```

## 33. Workflow: source to lesson

1. Read the source. List every definition, formula, example and common mistake.
2. Split into numbered sections.
3. For each idea: title, one hook from daily life, explanation, board bullet or equation, drawing, point at it.
4. Work every example step by step, one `#@tex` per step. Recheck each number.
5. Put a quiz after each section.
6. End with `#@recap`, a few `@ask` questions and `#@pop CHAPTER COMPLETE`.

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

## 34. Checklist before publishing

- [ ] Every command starts with `#@`
- [ ] No LaTeX or Markdown in spoken lines
- [ ] No spoken line relies on the automatic bullet (section 3)
- [ ] Something moves or is drawn on every line; long lines have a looping item or several cues
- [ ] Every figure has its own id; every part named in a step exists
- [ ] Spelling of every kit, option, shape and sim type checked against this manual
- [ ] Words used by circle, underline and strike are already on the board
- [ ] No `|` or `;` inside drawing text
- [ ] Every `@ask` has `#@choice` with one `*`
- [ ] Numbers, curve shapes and answers match the source
- [ ] Labels fit and do not overlap
- [ ] A struggling student could follow it alone
- [ ] Watched once on a phone, noting every still moment and wrong picture

For someone with the repo: `node scripts/lecture/check.mjs lesson.wtl` and `overlap.mjs`. As of 2026-12-30 both crash on current code (`scripts/lecture/load.mjs` needs `setInterval`, `clearInterval` and `window` in its test box). They do not check `#@fx`, stage parts, `#@sim` settings or `signals.plot` shapes.

## 35. Publishing

- Table `lecture_lessons`: resource_id (id of the short note in `learning_resources`), script, published, status, subject, engine_version, min_client_version, check_report, updated_at.
- The app reads it through `open_lecture`, with the same access check as the note. It also does not send a lesson to an app older than `min_client_version`. The lesson button shows only when a published lesson exists. The phone keeps a copy for offline use.
- Back up the old script before replacing it (old versions also go to `lecture_lesson_versions`).
- Lesson text changes need no new app build. New commands or drawings do.

## 36. Contributions

One entry per fact: date, agent, fact, how checked.

- 2026-12-27, Claude: the screen never stays still while the voice talks (owner request). Motion design (code). Economics Ch 4 had 53 lines with only the automatic bullet, filled (checker and desktop browser).
- 2026-12-30, Claude: version 2. All kit names, options and limits added (code; examples run through the checker). Stage, sim, camera and card commands added (code and docs). Teaching rules added (owner requests).
- 2026-12-30, Claude: corrections to draft 1 (code): `thud` is silent; `@section` style lines are repaired by the player; "Prepare voice" now includes `@ask` lines; `#@fx` and `#@on` are part of the player.
- 2026-12-30, Claude: traps found (code): commands that do not stop the automatic bullet; misspelled signal shapes and sim types still draw something; hidden=1 works only in six kits; circuit switch and diode default to open; emoji with on= moves twice; checker scripts crash.
