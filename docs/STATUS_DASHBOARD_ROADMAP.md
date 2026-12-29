# Status dashboard roadmap (written 2026-12-29)

Any developer or AI assistant can continue from this file.

## Done

**Supabase** (project `amieczmpqrvavzjikbdi`, already live)
- Tables: `activity_attempts`, `question_attempts` (students read own rows, admins read all)
- View: `my_score_summary` (per package, subject, chapter, hub)
- RPCs: `log_activity(p jsonb)`, `admin_leaderboard(p_window, p_grade, p_package, p_scope, p_hub, p_limit)`, `admin_leaderboard_filters()`
- Triggers copy new saves automatically from `exam_attempts`, `learning_progress` (question banks, flashcards) and `game_bests`
- Do NOT also call `log_activity` for those activities (double counting)
- No old data was copied. Flashcard trigger is not yet tested
- These migrations were applied directly to Supabase; check whether `supabase/` in this repo needs a copy

**App**: branch `admin-top-scorers` (NOT on main, NOT compiled)
- `ui/competition/AdminTopScorers.kt`, shown from `LeaderboardAdminExport.kt`

## Next, in order

### 1. Ship the admin dashboard
- [ ] Build the branch, fix errors, test as admin and as student
- [ ] Finish an exam with a test account, check it under Today
- [ ] Merge into `main`

### 2. Fix the student status screen (`ui/study/NativeStatusModel.kt` and its screen)
- [ ] Show study time with 1 decimal (now 103.80000305175781)
- [ ] Remove or rewrite "You may be forgetting": it is only 75% accuracy + 25% focus, with no time element
- [ ] Do not count skipped questions as wrong (`ExamAttemptRepository` sets missed = total - score)
- [ ] Make daily goal (45 min) and weekly target (15 h) agree
- [ ] Explain or unify the differing focus figures (56%, 43%, 84% last 7 days)

### 3. New student dashboard
- [ ] "Do this now": one action from the weakest chapter
- [ ] Right / wrong / skipped and average per subject and chapter (`my_score_summary`)
- [ ] Weak chapter map (red, amber, green)
- [ ] This week: planned vs actual hours, streak

### 4. Collect more
- [ ] Time per exam and per question
- [ ] Right / wrong counts in games
- [ ] Stable question IDs (now the question's position, so do not reorder banks)
- [ ] Exam dates for countdown and readiness
- [ ] First try vs retry after 2+ days (real memory measure)

### 5. Admin extras
- [ ] Readable subject and package names instead of codes
- [ ] Hub filter (RPC already supports `p_hub`)
- [ ] Verify scores server-side before any prizes (they come from the phone)
