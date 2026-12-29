# Status dashboard handoff (updated 2026-12-29)

Read AGENTS.md first. Commit to `main` only. NEVER create a branch (this also rules out the "Apply pending patches" workflow).

## Done on main, NOT compiled or tested
- `29257de` admin top scorers: `ui/competition/AdminTopScorers.kt`, shown from `LeaderboardAdminExport.kt`
- `b60b7ea` clean status HUD: `ui/study/NativeStatusScreen.kt` (rewritten)
- `1aa5fc0` rank and activity details: `ui/study/StatusDetailsPanel.kt`

## Done in Supabase (project `amieczmpqrvavzjikbdi`, live)
- Tables `activity_attempts`, `question_attempts`; view `my_score_summary`
- RPCs `log_activity`, `admin_leaderboard`, `admin_leaderboard_filters`, `my_status_stats`
- Triggers copy new saves from `exam_attempts`, `learning_progress`, `game_bests`. Do not also call `log_activity` for those
- Flashcard trigger not tested. `my_status_stats` only checked to run without errors
- Not yet recorded in the repo (see docs/SUPABASE_NOTES.md)

## Next, in order (one small slice each)
1. Check the GitHub Actions build for `1aa5fc0`; fix compile errors first
2. Phone test: status screen as a student, leaderboard as admin, finish one exam and check scores appear
3. UI cleanup from the owner's screenshots. Reused panels may still have extra text or colors
4. Video watch time: not recorded in any table seen so far. Find the video player, save seconds watched, then show it
5. Time per exam and question, game right/wrong counts, stable question IDs
6. Readable subject names and hub filter in the admin leaderboard

## Rules for the status screen (owner)
Numbers, gauges and charts over words. No advice, alerts or labels. Rank shows position only, never the total. Real data only.
