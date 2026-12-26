# Plan: optional "better voice" download for the lecture player

Written 2026-12-26. Status: **plan only, no app code written yet.**

## What the owner asked for
- Default stays the phone's own TTS.
- A "Download better voice" button for students who have space. No complicated setup: tap, download, use.
- Same lessons, same player, same highlighting. Only the voice changes.
- Voices hosted on GitHub (or other free storage), each listed with name, description and size.
- Offline after download, free.
- APK under 20 MB (now about 12 MB).
- Must work on low-end phones: Tecno Pop/Spark/Camon, Infinix, Samsung A05-A25, M12-M24.
- Work directly on `main`, carefully. No feature branch.

## Current code (read first)
- `app/src/main/assets/notes/lecture.js`: the player. It only needs `window.WTVoice` with
  `speak(id, text, rate)`, `stop()`, `keepAwake(on)`, `openVoiceSettings()`,
  and it expects the callback `window.wtVoiceDone(id, ok)`.
- `app/src/main/java/com/wisdomtower/academy/ui/study/LectureHost.kt`: native side.
- `NotesReaderScreen.kt` loads the player.
- Lessons: Supabase `lecture_lessons` (project `amieczmpqrvavzjikbdi`). No schema or lesson change needed.
  Chapter 3 lines are up to about 375 characters.

So the whole change can sit behind `WTVoice`. Keep the JS interface the same.

## Steps (one commit each, build must pass after each)

### 0. Feasibility gate (before any UI)
- Candidate engine: sherpa-onnx (offline, Android). Candidate voices: compact English Piper, KittenTTS.
- Verify from the current releases: AAR/native library size per ABI, voice download sizes, licences.
  Phonemizer data such as espeak-ng is GPL: check what that means for this app and tell the owner.
- Ship only `armeabi-v7a` and `arm64-v8a`; check how `build-apk.yml` builds (split or universal).
- Measure the APK. **If it is 20 MB or more, stop and ask the owner.**
  Do not download native code at runtime.
- Fallback if it does not fit: no engine in the app. Link to a separate free offline TTS engine app
  that registers as a system voice, and keep using Android TextToSpeech.

### 1. Voice catalogue
- `voices.json` hosted with the voice files (GitHub Releases, for example the public
  `hiyabteklu/wisdom-tower-releases` repo).
- Fields: `id, name, description, sizeBytes, installedBytes, url, sha256, engine, minRamMb, sampleUrl`.
- New voices can then be added without an app update.

### 2. Download manager (Kotlin)
- Check free space first; show size before download; progress, cancel, resume, delete.
- Verify sha256, unpack to app-private storage, mark installed only when complete.
- Guard against zip path traversal.

### 3. Speaking
- `VoiceEngine` interface with `SystemVoice` (existing behaviour) and `DownloadedVoice`.
- Synthesise off the main thread, sentence by sentence, preparing the next one while playing,
  so there is no long wait or gap.
- Respect `rate`, `stop()`, audio focus and the existing done callback.
- Any load error, low memory or too slow synthesis: fall back to the system voice with a short message.

### 4. UI
- The player's existing **Voice** button opens a simple sheet in the app theme:
  "Phone voice (default)" plus the catalogue (name, description, size, Download / Use / Delete).
- Keep a link to the phone's voice settings there.

### 5. Test
- On the weakest phone available: APK size, time to first sound, stutter on a long paragraph,
  memory, airplane mode, interrupted download, low storage.
- Nothing is "done" until the owner has tried it on a real phone.

## Also pending (separate task)
- `scripts/patch_lab_theme.py` (Lab header and theme) was committed to `main`; check whether it has
  been applied. Only its `MainActivity.kt` header edits were test-run; nothing was compiled.
  The "Apply pending patches" workflow pushes to a new branch, so it must be merged afterwards.
