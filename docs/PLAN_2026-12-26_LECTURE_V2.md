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

## Slices (tick when pushed)
- [ ] A. lecture.js: blackboard, fast typewriter + quiet synthesized click, sentence/paragraph highlight,
      remove lag (no per-frame loop, no full-screen shadow), more drawing types, pop words, emoji bursts.
- [ ] B. Rewrite the lesson (back up first), 75+ drawings, easy English, load into Supabase.
- [ ] C. Owner builds the APK (Actions > Build Release APK) and tests on the phone.

## Lesson commands (new ones start with `#@`, old apps ignore them)
`#@mark words` = highlight the whole sentence holding those words. `@show` = highlight the paragraph.
`#@pop BIG WORDS`, `#@emoji 🔥⚡` (burst), `#@draw flow|vs|bars|big|cycle|gauge|pins|scope ...`.
Database changes so far: none.
