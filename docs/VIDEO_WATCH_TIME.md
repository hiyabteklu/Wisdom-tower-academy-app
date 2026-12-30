# Video watch time and question timing (updated 2026-12-30)

## Video watch time: DONE (not compiled or tested)
`ui/study/VideoPlayerScreen.kt` now uses `rememberActiveStudyTimer`, nudges it every 30 s (a lesson is watched, not touched, so all watched time counts as focus), and saves through `LearningProgressRepository.saveProgress` about every 2 minutes and once when the student leaves. That writes `learning_progress` and the daily `study_day_log`, so the status screen hub totals and the admin study board include videos with no server change. Progress percent is sent as 0 (the stored higher value is kept). Optional later: send the real lesson progress percent.

## Per-question timing (exams and quizzes): TODO
`question_attempts.seconds` exists but is empty. In the exam and quiz views keep seconds per question locally and send them inside the existing `exam_attempts.answers` or `meta` JSON on submit, no extra request. Then extend `private.capture_exam` to copy them into `question_attempts.seconds`. The student action plan already uses `seconds` for its "slow answers" card once it is filled.

## Game right/wrong counts: TODO
Add `correct` and `wrong` to the game save, then extend `private.capture_game`. One write per finished game.

## Privacy
Learning activity only. No device IDs, no location. Mention study time, scores and game results in the privacy policy and the Play Data safety form.
