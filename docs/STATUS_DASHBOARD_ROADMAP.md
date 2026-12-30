# Status dashboard handoff (updated 2026-12-30)

Read AGENTS.md first. Commit to `main` only. NEVER create a branch. Owner builds in GitHub Actions and tests himself. Supabase is free tier: keep egress tiny (small summary rows, one batched upload per session, server-side top-N only).

## Done on main, NOT compiled or tested
- `29257de` admin top scorers: `ui/competition/AdminTopScorers.kt`
- `b60b7ea` clean status HUD: `ui/study/NativeStatusScreen.kt`
- `1aa5fc0` rank and activity details: `ui/study/StatusDetailsPanel.kt`
- 2026-12-30 student action plan: `ui/study/StatusActionPlan.kt`, last panel on the status screen. Plain English next steps (weakest chapter with evidence, going cold, slow answers, streak, exam trend, what is good). Owner overrode the "no advice" rule for this panel only. Subjects show as codes (ECEG3071); a readable-name map is still to do
- 2026-12-30 admin `ui/admin/AcademicPerformanceScreen.kt`: added Improved, Exams boards and a Contests tab (newest/oldest, tap for ranking, grade filter, Top 3/10/20/50, image export through `LeaderboardJpgRenderer.renderRanking`)

## Done in Supabase (project `amieczmpqrvavzjikbdi`, live)
- Tables `activity_attempts`, `question_attempts`; view `my_score_summary`
- RPCs `log_activity`, `admin_leaderboard`, `admin_leaderboard_filters`, `my_status_stats`, `admin_academic_ranking`, `admin_academic_filters`
- New 2026-12-30: `my_action_plan` (student), `admin_performance_board` (improved, exams, plus study/streak/result), `admin_competitions_list`, `admin_competition_ranking`
- Backfilled `activity_attempts` on 2026-12-30 from old `exam_attempts` (133), quiz/flashcard `learning_progress` (175) and `game_bests` (30). Triggers keep it current. Do not also call `log_activity` for those
- `study_day_log` has history since 2026-10-22; "Week" starts Monday so it looks thin early in the week
- Not yet recorded in docs/SUPABASE_NOTES.md

## Next, in order (one small slice each)
1. Check the GitHub Actions build; fix compile errors first (the new files were never compiled)
2. Phone test: status screen action plan, admin Academic Performance (all tabs and image export), one finished exam
3. Video watch time: not recorded anywhere. Find the video player, save seconds watched locally, upload ONE small row per session (batched), then show it in the status screen and action plan
4. Time per exam and question (`question_attempts.seconds` exists but is not filled), game right/wrong counts, stable question IDs
5. Readable subject names in the action plan and admin boards
6. Privacy policy and Play Data safety form must mention learning activity (study time, scores, game results). No device IDs, no location

## Rules for the status screen (owner)
Numbers, gauges and charts over words, except the action plan panel. Rank shows position only, never the total. Real data only.
