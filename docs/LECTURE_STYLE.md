# Lecture style (app layers: zz-polish.js, zz-studio.js)

## Applies to all lessons

- `#@section` is the topic (gold), `#@title` is the subtopic (cyan). The first title of a lesson is gold.
- Text is upright serif and left aligned. Do not rely on centring or italics.
- Figures build element by element in the order written, so write parts in teaching order.
- The build lasts about as long as the spoken line, so put a figure command just above the line that explains it.
- A line with board text that says "recall", "again", "remember", "back to" or "earlier" returns to the last figure.

## New commands (add `#@draw none` if the line has no other board command)

- `#@sim TYPE key=value` computed waveforms. TYPE: inverting, noninverting (r1 rf vsat), lowpass, integrator (r c), slew (sr in V/us). All: vin (peak V), f (Hz), wave=square. Suffixes p n u m k M.
  Example: `#@sim inverting r1=10k rf=100k vin=2 vsat=13 f=1k`
  Op-amp types are ideal apart from vsat; slew models the slew limit only.
- `#@cam x y w h` zooms the figure to that area (figure coordinates); `#@cam reset` returns.
- `#@call x y tx ty words` callout with a leader line from (x,y) to the label at (tx,ty).
- `#@back words` returns to the latest figure containing those words; following cam and call act on it.
- `#@card def|example|mistake|tip text` teaching card.
- Colour-matched equations need no new command: `#@tex V_o=-\frac{\color{#67e8f9}{R_f}}{\color{#fde047}{R_1}}V_i`
