# Lecture v2: crash-course style (owner request 2026-12-26)

Continue this plan. Do not restart or change approach. All app work is in
`app/src/main/assets/notes/lecture.js` (no Kotlin needed). Lesson text is in Supabase
`lecture_lessons`, resource `badc990c-b947-4dbe-8a64-9e4757afa625` (ECE Y3 S1, Electronics II, Ch 3).

## What the owner asked
- Feels like a fast-edited YouTube crash course: lots happening, lots of emojis, 3x the drawings (was 25).
- Lecturer talks like an experienced professor, in very easy English (listeners are not native speakers).
- Highlighter: not word by word. Whole sentence, or whole paragraph when less detail is needed. Better colour.
- A real blackboard slides up to 50% of the screen; the topic moves to the upper half. Bullets are full key
  points typed fast, with a quiet typing sound.
- Everything must be quick. No lag.

## Slices
- [x] A. lecture.js pushed (blackboard, typewriter + synthesized click, sentence/paragraph highlight, new drawing
      types, pop words, emoji bursts). Checked in headless Chromium at 390x780 with a fake voice, whole lesson
      plays to the end. APK not compiled, not tested on a phone.
- [x] B. New lesson is live: 150 drawings, easy English. All `@show` / `#@mark` phrases found in the note.
- [ ] C. Owner builds the APK (Actions > Build Release APK) and tests: board slides up, typing sound and its
      button, highlight, speed, lag, both voices.

## Live Supabase changes (2026-12-26)
- New table `lecture_lessons_backup_v1_ch3` (RLS on): the lesson as it was before v2.
- `lecture_lessons.script` for the resource above replaced.

Undo the lesson:
`update lecture_lessons l set script=b.script from lecture_lessons_backup_v1_ch3 b where l.resource_id=b.resource_id;`

## Lesson commands (new ones start with `#@`, old apps ignore them)
`#@mark words` highlights the sentence holding those words. `@show` highlights the paragraph.
`#@pop BIG WORDS`, `#@emoji 🔥⚡`, `#@art name`, `#@write • bullet`, `#@title`,
`#@draw flow|cycle a|b`, `story icon text|...|caption`, `vs Title: a; b|Title: c`, `bars label=value|...`,
`big 90 dB|note`, `eq a|=|b`, `gauge label|0-100`, `pins 2,3|note`, `scope in=10 out=40 invert|note`,
`circuit inverting|noninverting|follower|summer|subtractor|integrator|differentiator`,
`transfer|bode|slew|triangle|spikes`.
