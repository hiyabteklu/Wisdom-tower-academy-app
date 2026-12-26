# Lecture v3: video-style lesson (owner request 2026-12-26)

Replaces the screen design of v2. App work is in `app/src/main/assets/notes/lecture.js` and `LectureHost.kt`.
Supabase was not changed.

## Player
Full screen, note hidden, app theme behind it. Scenes stay on screen, so the student can scroll from start to
the current point (or end) and tap "Back to where it is playing". Bottom bar: tap or drag to jump, -15 s,
play/pause, +15 s, speed, SFX. Times are estimated from the text and corrected as lines are heard. Jumps land on
the start of a spoken line.

## Lesson commands
Each plain line is spoken. Commands go on their own lines before the line they belong to.

- Scenes: `#@section name`, `#@title Big title` (also a tick on the bar), `#@clear` (divider).
- Text and maths: `#@write • bullet`, `#@tex LaTeX` (`\cancel` works), `#@pop BIG WORDS`, `#@emoji 🔥`,
  `#@recap a | b | x wrong thing`.
- Pointing: `#@circle words`, `#@underline words`, `#@strike words` (words of an earlier board line), `#@zoom`.
- Sound: `#@sfx name` (tick click pop whoosh swipe thud punch zap ding riser wrong win).
- Quiz: `@ask question`, then `#@choice *right | wrong`.
- `#@art name` and `#@draw ...`: `flow|cycle a|b`, `story icon text|...|caption`, `vs Title: a; b|Title: c`,
  `bars label=value|...`, `big 90 dB|note`, `eq a|=|b`, `table a;b | 1;2`, `check good | x bad`,
  `plot name | 1,4,9 | name | 9,4,1`, `gauge label|0-100`, `pins 2,3|note`, `scope in=10 out=40 invert|note`,
  `circuit inverting|noninverting|follower|summer|subtractor|integrator|differentiator`,
  `transfer|bode|slew|triangle|spikes`, `clipping supply=12 rest=6 peak=8`.
- Free drawing, canvas 300x180, items split by `;`:
  `#@draw sketch arrow 10 90 80 90 cyan; res 90 90 gold R1; flow 124 90 200 90 green; circle 220 90 20 pink out`.
  Items: `line|arrow|flow x1 y1 x2 y2`, `rect x y w h`, `circle x y r`, `curve x1 y1 cx cy x2 y2`,
  `wave x y width amp cycles`, `res|cap|ground x y`, `text x y words`. Then an optional colour
  (gold cyan pink green red violet orange white grey) and label.

## Status
Checked in headless Chromium at 390x780 with a fake voice. APK not compiled, not tested on a phone.
