# Lecture background music is silent

Found 2026-12-27: `app/src/main/assets/backgrounds/lecture_bg_music.mp3` is only 2 bytes, so there is no audio to play.
`ui/study/voice/LectureMusic.kt` loops that file.

- [x] Smaller loop made from the owner's file: 48 s, mono, 48 kbps, about 288 KB (was 3.9 MB, 121 s).
  The assistant gave it to the owner in chat; it is not in the repo yet.
- [ ] Owner: upload it over the 2-byte file (same name). Confirm the licence allows use in an app.
- [ ] Build the APK; check that it plays under a lecture and that the loop point sounds smooth.
