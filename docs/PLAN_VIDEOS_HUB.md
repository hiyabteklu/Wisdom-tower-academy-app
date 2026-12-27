# Plan: the Books hub becomes Videos (2026-12-27)

## Owner's order
- Everywhere in the app, "Books" is now "Videos".
- Each video gets a proper Download button (real progress, percentage, then a check) and a Play button, in the same style as notes.
- Update all documents to match.

## Rules
- Work on `main`, small commits, one per task. No branches.
- No Supabase access: do not write SQL or migrations, do not edit edge functions, do not invent tables or columns.
- Do not touch `ui/labgames/`, `ui/bread3d/` or `website-reference/`.
- Do not add push or schedule triggers to workflows. Do not change versionCode.
- CI runs `scripts/restore_mainactivity.py` before building. Read it before editing `MainActivity.kt`, or the edit may be overwritten.
- Do not call anything done until it builds and has been seen on a phone.

## Database facts (checked 2026-12-27)
- Table `learning_resources`. Allowed hubs include both `books` and `videos`.
- Allowed `content_type`: `pdf`, `markdown`, `video_url`, `quiz`, `exam`, `flashcard_deck`. There is no `video`.
- There are 87 rows in hub `books` (all `pdf`) and 0 rows in hub `videos`.

## Decisions
- The Videos card reads hub id `videos`. Never relabel or move `books` rows: they are PDFs.
- `books` rows are hidden from students, not deleted.
- An uploaded video is saved as `hub = videos`, `content_type = video_url`, `storage_path = appwrite-paid:<FILE_ID>`, with `size_bytes`.
- Life Savers, notes and every other hub stay exactly as they are (Life Savers still use PDFs).

## Server contract (not built yet, done outside AI Studio)
- Same function `paid-pdf-upload`, same headers, 5 MB chunks, 50 MB total.
- Today it accepts PDF only. It will also accept `.mp4`. Until then a video upload fails with "Only PDF files are allowed"; show the server message as it is.
- `x-file-name` must keep the `.mp4` ending.

## Tasks
- [ ] 1. List every use of "book", "Book", "BOOKS" and hub `books` in `app/src` (start: `PackagesData.kt`, `CodeCover.kt`, `OpenCard.kt`, `EceCourseRow.kt`, `HubItemListScreen.kt`, `StudyWorkspaceScreen.kt`, `LearningScreen.kt`, `HomeScreen.kt`, `ContentAccess.kt`, `ResourceCatalogIndex.kt`, `CourseContentScreen.kt`, `OnboardingV2.kt`, `BroadcastComposerScreen.kt`, `NotificationsScreen.kt`, `SettingsScreen.kt`, `GuidesScreen.kt`). Separate hub meaning from other meanings (notebook, textbook as a source) and leave the others alone.
- [ ] 2. Replace the Books card, labels, icons, counts ("5 videos"), empty states, search, status and progress text with Videos. Access rules for a paid package stay the same.
- [ ] 3. Admin: Course Content > Videos uploads an `.mp4` from the phone. Reuse `PaidPdfPicker.kt` and `PaidPdfUploader.kt`. Reject files over 50 MB before uploading.
- [ ] 4. Video list: title, chapter, file size before download, Download button with the `DownloadGauge` percentage, then check and Play. Reuse `OfflineDownloadManager.kt` / `BookFileStore.kt`, but stream to disk (never load the whole file in memory) and remove any PDF-only check for videos. Support cancel, retry and delete.
- [ ] 5. Player: AndroidX Media3 (ExoPlayer). Fullscreen, rotate, seek, 0.75x to 2x speed, resume position. Keep FLAG_SECURE. Hide the app's top and bottom bars while playing.
- [ ] 6. Downloads stay in app-private storage with the same protection books have. Never expose a shareable file or a permanent URL.
- [ ] 7. Tests: update unit tests that mention books.
- [ ] 8. Docs: update every file in `docs/` and the README that describes Books as a current feature. Do not rewrite history or release notes.

## Done when
- No user-facing "Books" remains.
- A student with the package can download an mp4, see the percentage, and play it in airplane mode.
- A student without the package cannot.
- Actions > Lab check passes.
