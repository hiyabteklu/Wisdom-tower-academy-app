# Status dashboard roadmap (written 2026-12-29)

Read AGENTS.md first. Commit to `main` only, never create a branch.

## Done

**Supabase** (project `amieczmpqrvavzjikbdi`, already live)
- Tables `activity_attempts`, `question_attempts` with read policies; view `my_score_summary`
- RPCs `log_activity`, `admin_leaderboard`, `admin_leaderboard_filters`
- Triggers copy new saves from `exam_attempts`, `learning_progress` and `game_bests`. Do not also call `log_activity` for those
- No old data copied. Flashcard trigger not tested
- Applied directly to Supabase; see docs/SUPABASE_NOTES.md for how the repo records changes (not yet done)

**App** (on `main`, NOT compiled or tested)
- `ui/competition/AdminTopScorers.kt`, shown from `LeaderboardAdminExport.kt`

## Next, in order

1. Check the GitHub Actions build. Test as admin and as student; finish an exam and check it under Today
2. Status screen (`ui/study/NativeStatusModel.kt`): 1 decimal for study time; remove the unmeasured "You may be forgetting"; do not count skipped as wrong; make 45 min daily and 15 h weekly goals agree; unify focus figures
3. Student dashboard: one "do this now" action, scores per subject and chapter, weak chapter map, planned vs actual hours
4. Collect time per question, game right/wrong counts, stable question IDs, exam dates
5. Admin: readable subject names, hub filter, verify scores before prizes
