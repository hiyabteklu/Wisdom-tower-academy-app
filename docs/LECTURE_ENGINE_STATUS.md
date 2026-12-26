# Lecture engine status (2026-12-26)

Latest owner instruction: **finish the whole plan**, pushing every slice. Follow the owner rule in `PLAN_LECTURE_ENGINE.md`.

## Written

- 58 figure types; the full list is `lecture/registry.json`, usage notes are at the top of each kit file.
- Kotlin loader is built: `LectureHost.kt` loads every `lecture/*.js` in name order.
- Supabase (done): lesson columns, `open_lecture` minimum-version check, `lecture_assets`, `lecture_kit_requests`, private bucket `lecture-assets`.
- Test figures for the 32 newest types are appended to the Chapter 4 production lesson (section `Drawing test`; remove it after testing).

## Not verified

- Everything after the first 26 types (from `computing-more.js` on) has **never been run**, not even a syntax check. One syntax error stops every lecture in a new build.
- Run `registry.test.mjs`, `engine.test.mjs`, `check.mjs`, `overlap.mjs` with `sample5.wtl` and `sample6.wtl`. The tests may need `00-draw.js` loaded.
- Nothing is tested on a phone. Commits use `[skip ci]`, so build a new APK first.

## Still to write

- Maps (Natural Earth), illustration SVGs and their downloader, apparatus, structural formulas, pulleys, piping, transformations.

## Then

1. Tests, build, phone test (**remind the owner**)
2. Fix what fails, add the first 26 types to the test lesson
3. Final production manual
