# Handoff 2026-12-31: Signals and Systems Ch4 lesson + lecture player performance

## 1. Lesson work done (Supabase project "Wisdom tower academy", id amieczmpqrvavzjikbdi)
- Lesson: ECEg 3081 Signals and Systems Analysis, Chapter 4, lecture_lessons.resource_id = 54e27ea1-f836-458e-81d4-bf7192d1d027 (scope ece/sem-1/eceg3081, published, status testing, engine 2).
- Source: ch4.pdf (Fourier series, sections 4.1 to 4.5, Exercises 1 and 2, Problems 1 to 4).
- Audit found: sections up to Question 3 mostly upgraded; from Problem 1 onward the lesson was flat (static path stages, no emoji actors, no story, what-if, look-alike or quiz) per the new manual rules (lecture_lesson_plan rows index, manual-part-1, manual-part-4).
- Fix applied in place (no backups, per owner storage rule): about 30 new #@stage scenes with moving emoji actors, 3+ #@do verbs, story, what-if, look-alike and an @ask quiz, inserted after these titles: Problem 1, Integration by parts, Problem 2, One set of waves instead of two, Problem 3, Problem 4, The analysis equation, Relation to the trigonometric series, Polar form and spectra, The existence question, Why properties help, Linearity and amplitude scaling, Parseval's theorem, Time shifting, Time scaling and reversal, Differentiation and integration, Conditions 1 to 3, Question 2a to 2d, Two basic periodic signals, Periodic signals that are not sinusoids, Finding the fundamental of a sum, Quarter-wave symmetry, Question 2, Question 3, Question 1 (exponential), A full problem (power), How the ideas connect. Stage ids: hw0 ib0 sw0 ex0 sq0 fw0 an0 rl0 po0 ex1 pr0 li0 pa0 ts0 tr0 di0 d1a d2a d3a q2a q2b q2c q2d bp0 ns0 fs0 qw0 rc0 rs0 qe0 fp0 rc1 (plus hw1, hw2, sw1, ib stages inside the same blocks).
- Script length 260,604 -> about 294,000 characters. All inserted stage ids verified present.
- Layout fix: emoji actors drifted off screen / overlapped text. Cause: wide key paths and labels too long for the 300x220 canvas. Applied: all emoji x,y and key= points clamped to x 35..265, y 45..185; say labels longer than 12 chars shortened. Owner will test on phone; report any scene still drifting (candidates: hw0, tr0, q2d, ts0).
- Not done / ideas: original source figures (Figures 1 to 17) were not re-checked against old stages; early sections 1 to 2 only lightly touched; Problem 1/2/3/4 main solution stages (hr, hrp, hrb etc.) still use static paths with a swarm dot and could get emoji actors too.

## 2. Player performance problems (repo files: app/src/main/assets/notes/lecture.js plus notes/lecture/*.js patches; stage.js not read)
Symptoms: on 90-100 minute lessons, seeking with the progress bar lags or freezes (worst on budget phones); total time drifts from 90 to 100+ minutes.
Causes found by reading lecture.js, zz-replay.js, zz-calm.js, zz-pace.js:
1. seek -> playAt -> ensure(i) builds EVERY skipped beat synchronously (KaTeX, SVG, stage parts) from built+1 to i. Big forward jump = hundreds of scenes in one frame.
2. Scenes are never removed, so the DOM grows to thousands of nodes. ensure() also toggles the "ahead" class on every beat on every line (O(n)).
3. zz-replay.js MutationObserver on the whole lesson (subtree + class/style attributes) runs sweep() with querySelectorAll over all .beat/.hand/.wtline on every change; cost grows with lesson length.
4. zz-calm.js setInterval every 2 s walks all .pic and toggles classes and pauseAnimations on every svg.
5. playAt(..., true) smooth-scrolls across the whole page after a seek.
6. Time is only an estimate (0.9 + chars/14 per line, corrected as lines are heard), and progress never steps backwards, so the total drifts. total()/startOf() are O(n) every 250 ms.
7. Authored stages with looping emoji and shake add GPU/CPU load on weak phones.

## 3. Plan agreed with owner (in this order)
A. Save generated audio on the device (cache per lesson line). Cuts TTS CPU and heat, and gives exact line durations so the timeline is stable (replace estimated dur with measured, store per lesson).
B. Video-style screen: drop scroll-back. Keep only the current section (or last few beats) in the DOM; older scenes scroll up and are removed. Seek = redraw only the target section, constant work at minute 5 or 95. Keep Back 15 s / Forward 15 s and add jump to previous / next title. Build placeholders instead of replaying skipped beats; no smooth scroll on seek.
C. Cheap wins either way: ensure() toggles "ahead" only on the changed range; remove the global MutationObserver sweep (clean up on seek instead); run the calm timer only on the current and next pic; content-visibility:auto on .beat if scrolling stays; prefix sums for total()/startOf().
D. Authoring: cap simultaneous looping actors per stage, and stop actors of earlier stages.
Trade-off the owner accepted: students cannot scroll up to reread; mitigated by jump-to-title and back 15 s.

## 4. Open questions for next agent
- Verify the real player version in the app (this repo's lecture/ folder has stage.js, stage3 to stage7; confirm which build students run).
- Read stage.js and stage7.js for per-actor animation cost before editing.
- Measure on a real budget phone before and after; nothing here was measured.
