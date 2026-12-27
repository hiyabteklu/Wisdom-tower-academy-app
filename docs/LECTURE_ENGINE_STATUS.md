# Lecture engine status (2026-12-26)

Latest owner instruction: **finish the whole plan**, pushing every slice. Follow the owner rule in `PLAN_LECTURE_ENGINE.md`.

## Written

- 55 figure types; the full list is `lecture/registry.json`, usage notes are at the top of each kit file.
- Kotlin loader is built: `VideoPlayerScreen.kt` (Videos hub) reuses `LectureVoice` (`LectureHost.kt`) and loads every `lecture/*.js` in name order; lessons are listed by `public.list_lectures()` and opened by `open_lecture`.
- Supabase (done): lesson columns, `open_lecture` minimum-version check, `lecture_assets`, `lecture_kit_requests`, private bucket `lecture-assets`.
- Test figures for the 29 newest types are appended to the Chapter 4 production lesson (section `Drawing test`; remove it after testing).
- Verified (2026-12-26): `registry.test.mjs` matches all 55 types; `engine.test.mjs` compiles all 55 types and their test steps.
- Verified (2026-12-26): `sample5.wtl` and `sample6.wtl` pass `check.mjs` and `overlap.mjs`; every `app/src/main/assets/notes/lecture/*.js` passes `node --check`.
- Fixed (2026-12-26): added valid step coverage for `sample6.wtl` and adjusted reported lecture labels/canvas overlap positions.

## Not verified

- Nothing is tested on a phone. Commits use `[skip ci]`, so build a new APK first.

## Still to write

- Maps (Natural Earth), illustration SVGs and their downloader, apparatus, structural formulas, pulleys, piping, transformations.

## Then

1. Tests, build, phone test (**remind the owner**)
2. Fix what fails, add the first 26 types to the test lesson
3. Final production manual
