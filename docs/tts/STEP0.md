# Step 0 result: feasibility gate (2026-12-26)

**Result: a stock sherpa-onnx engine inside the app does NOT fit under 20 MB. Stopped, waiting for the owner.**
No app code changed. Nothing was built or measured by us: sizes below are other projects' published figures.

## Figures
- sherpa-onnx 1.13.8, native libs gzip compressed: arm64-v8a 9.9 MB, armeabi-v7a 9.0 MB
  (https://github.com/muxable/rtchat/issues/1500).
- Same version, arm64 uncompressed: libonnxruntime 22.2 MB + jni 4.8 MB
  (https://github.com/nytka-app/android/pull/128).
- App today: about 12 MB (owner). `app/build.gradle.kts` has no ABI filters or splits.
- Estimate with compressed libs: both ARM ABIs about 31 MB; one APK per ABI about 21 to 22 MB.

## Not verified
- Whether a custom reduced engine build could fit.
- Current voice download sizes and each voice's licence.
- espeak-ng (phonemizer used by Piper voices) is GPL-3.0: needs a licence decision.

## Options for the owner
1. **Companion app "Wisdom Voice"** (recommended): a separate Android TTS engine APK with the voice inside.
   Main app stays about 12 MB. The Download button installs it, and the app selects it automatically with
   `TextToSpeech(context, listener, enginePackage)`; phone voice if it is absent.
2. Raise the app limit to about 35 MB and keep everything in one app, voices downloaded separately.
3. Try a custom reduced engine build first (uncertain, more work).
