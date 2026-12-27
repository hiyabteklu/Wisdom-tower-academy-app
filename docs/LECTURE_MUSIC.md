# Lecture background music is silent

Found 2026-12-27: `app/src/main/assets/backgrounds/lecture_bg_music.mp3` is only 2 bytes, so there is no audio to play.
`ui/study/voice/LectureMusic.kt` loops that file.

- [ ] Owner: upload a real, licensed MP3 with the same name (the assistant cannot upload audio files).
  Suggested: mono, 64 kbps, about 1 minute that loops cleanly, roughly 0.5 MB.
- [ ] Build the APK and check that it plays under a lecture.
