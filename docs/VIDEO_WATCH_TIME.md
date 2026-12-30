# Video watch time and question timing (2026-12-30)

No new table or function is needed. The status screen and `my_status_stats` already total `learning_progress.total_seconds` per hub, and the admin study board reads `study_day_log`.

## Video watch time (do this inside the Videos hub, PLAN_VIDEOS_HUB.md)
1. The Videos player must save progress the same way notes and readers do: write `learning_progress` (progress_pct, total_seconds, focus_seconds, last_opened_at) for the video's resource id, and feed `study_day_log` through the same study timer the readers use.
2. Count only seconds while the video is playing and the app is in the foreground. Pause the counter on pause, background, or screen off.
3. Save locally every 15 seconds. Upload at most once per session close or every 2 minutes, one small row. Never one request per second.
4. After that, the hub shows up in `my_status_stats.hubs` as `videos` with no server change. Add a Videos line to `StatusDetailsPanel` if wanted.

## Per-question timing (exams and quizzes)
`question_attempts.seconds` exists but is empty. In the exam and quiz views, keep seconds per question locally and send them inside the existing `exam_attempts.answers` or `meta` JSON on submit, no extra request. Then extend the `private.capture_exam` trigger to copy them into `question_attempts.seconds`. The student action plan already uses `seconds` for its "slow answers" card once it is filled.

## Game right/wrong counts
Add `correct` and `wrong` to the game save, then extend `private.capture_game`. Keep it one write per finished game.

## Privacy
Learning activity only. No device IDs, no location. Mention study time, scores and game results in the privacy policy and the Play Data safety form.
