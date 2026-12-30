# Lecture engine: status and handoff (30 Dec 2026)

## Built and on main
Files in `app/src/main/assets/notes/lecture/`, each with a doc in `docs/`:
- `stage3.js`: graphs, 3D, phasors, circuit symbols, readouts
- `stage4.js`: general physics simulator, freeform shapes, tables
- `stage5a.js`: DC circuit solver
- `stage6.js`: emoji actors (keyframes, paths, behaviours)
- `stage7.js`: RC, RL, RLC transients, AC phase, transistor load line, unit circle, medium waves
- `zz-fine.js`: caps every stage dot at radius 1.6 and thins every line to about half. Constants at the top of the file.

Needs an app build with `versionCode` 8 or later.

## Not yet seen on a phone
Nothing above has been viewed on a real device. Only the maths and the drawing code were tested outside the app. The test lesson is in Supabase: package `ece-y3-sem-1`, scope `ece/sem-1/eceg3071`, title "TEST — Animation engine showcase", resource id `6dae8dda-c90b-4bf3-a440-0ab356c7b946`, 13 scenes, status testing, published true. It is live in the database, so hide it (published false) after testing.

## Next steps
1. Build the APK, play the test lesson, note every scene that looks wrong by its number.
2. Fix the failing scenes (small file each), then check line and dot size in light and dark.
3. Lesson Production Manual v11 is a doc in Claude. Export it as PDF from the chat. After testing, correct the manual wherever the engine differs.
4. Only then regenerate lessons with the new manual.

## Known limits
- Chemistry bonds and cell structures have no dedicated animated parts.
- Fluids and heat flow are not simulated.
- The DC circuit solver has no capacitor or inductor; use `transient` and `ac`.
- The `ac` part is a series RLC only; `bjt` is a common emitter load line only.
- Emoji look different on each Android version.
