# TTS steps 2 to 4: app code written (2026-12-26)

**Not compiled and not run.** Check the build first.

- `ui/study/voice/VoiceStore.kt`: catalogue, resumable download, sha256, safe unzip, delete.
- `ui/study/voice/NaturalVoice.kt`: loads the downloaded engine and plays sentence by sentence.
- `ui/study/voice/VoiceDialog.kt`: opens from the player's Voice button.
- `com/k2fsa/sherpa/onnx/Tts.kt`: trimmed upstream API for engine 1.13.8.
- `LectureHost.kt`: uses the downloaded voice if chosen, falls back to the phone voice.

## Still to do
1. Owner adds the workflow in `STEP1.md` and runs it. Until then the dialog says voices are not available.
2. Test on a weak phone: APK size, download, resume, time to first sound, stutter, airplane mode, release build (R8).
3. Audio focus is not requested for the downloaded voice.
4. Before students get it: voice licences and espeak-ng (GPL-3.0).
