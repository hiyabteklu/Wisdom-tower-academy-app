# Watch time, question timing, game counts (2026-12-30): ALL DONE, simple version, not compiled or tested

- Video lessons: `ui/study/VideoPlayerScreen.kt` counts watched time with `ActiveStudyTimer` and saves through `LearningProgressRepository.saveProgress` about every 2 minutes and on leaving. It feeds `learning_progress` and `study_day_log`, so the status screen and the admin study board include it.
- Exam and question timing: `QuizExamScreen.kt` sends the time from opening to submit; `ExamAttemptRepository.kt` stores it as `exam_attempts.meta.seconds`; the trigger `private.capture_exam` copies it to `activity_attempts.duration_sec` and spreads it evenly into `question_attempts.seconds` (average seconds per question, capped at 600). Old attempts have no timing. The student action plan "slow answers" card uses it. Question banks (not exams) do not send timing.
- Game right and wrong: already recorded as `game_bests.plays` and `wins` (losses = plays minus wins). No change needed.
- Not planned: exact per-question timing would need changes inside `assets/notes/quiz.html`. Only do that if the average proves too coarse.

Privacy: learning activity only. Mention study time, scores and game results in the privacy policy and the Play Data safety form.
