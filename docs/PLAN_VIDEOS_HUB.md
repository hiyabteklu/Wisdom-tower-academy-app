# Plan: the Books hub becomes Videos (revised 2026-12-27)

## Owner's order
- Everywhere in the app, "Books" is now "Videos".
- A "video" is a **scripted animated lesson** (the Play lecture player), NOT an MP4 file. No video upload, no MP4 player, no ExoPlayer.
- The player and its settings (voice model, voice, music, speed and the rest) move out of Short Notes into Videos.
- Each lesson gets a Download button (real progress, percentage, then a check) and a Play button, in the style of notes.
- Update all documents to match.

## Rules
- Work on `main`, small commits, one per task. No branches.
- No Supabase access: no SQL, migrations, edge function changes or invented tables.
- Do not touch `ui/labgames/`, `ui/bread3d/` or `website-reference/`.
- Do not change the lesson scripts, the player's drawing behaviour, or versionCode.
- Do not add push or schedule triggers to workflows.
- CI runs `scripts/restore_mainactivity.py` before building. Read it before editing `MainActivity.kt`.
- Do not call anything done until it builds and has been seen on a phone.

## Facts (checked 2026-12-27)
- Lessons live in table `lecture_lessons` (`resource_id`, `script`, `published`, `engine_version`, `min_client_version`, `status`).
- `resource_id` points at a `short-notes` markdown row. There are 6 lessons today: Applied Electronics II ch1-ch5 and Economics ch4 (ECE Year 3, Sem 1).
- Only admins can read the table directly. Students get lessons through whatever the current player code calls: reuse that exactly.
- All old `books` rows were deleted (PDF storage no longer exists). Life Savers still use PDFs.

## Code to read first
`ui/study/LectureHost.kt`, `ui/study/NotesReaderScreen.kt`, `ui/study/voice/` (all files), `assets/notes/lecture*.js`, `ui/settings/SettingsScreen.kt`, `ui/settings/DisplaySection.kt`, `docs/LECTURE_ENGINE_STATUS.md`.

## Tasks
- [ ] 1. List every use of the Books hub in `app/src`, and every entry point to the player and its settings.
- [ ] 2. Replace the Books card, labels, icons, counts ("5 videos"), empty states, search and status text with Videos. Same paid-package access rules.
- [ ] 3. Videos list: per course, one row per note that has a published lesson (title, chapter). Keep the note's `hub` as `short-notes`. Empty courses say "Videos coming soon". If listing lessons needs a server query that does not exist, stop and describe what you need.
- [ ] 4. Play opens the existing player fullscreen. Remove "Play lecture" from the notes reader.
- [ ] 5. Move voice, voice-model download, music and player settings into Videos. Keep users' saved choices and already downloaded voice models.
- [ ] 6. Download: save the script and what it needs for offline play in app-private storage, with `DownloadGauge` progress, size shown first, cancel, retry and delete.
- [ ] 7. Update unit tests.
- [ ] 8. Update `docs/` and the README where they describe current features. Leave history and release notes.
- [ ] 9. Admin: remove Books PDF upload from Course Content. Keep Life Saver upload.

## Done when
- No user-facing "Books" remains.
- A student with the package can download a lesson and play it in airplane mode; one without the package cannot.
- Short notes still open and read normally.
- Actions > Lab check passes.
