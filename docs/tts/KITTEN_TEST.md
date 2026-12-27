# Kitten nano test

Students are not affected: separate release tag and separate app branch (`kitten-test`). Do not merge.

## Slices

- [x] K1. Branch `kitten-test`: `Tts.kt` loads a Kitten voice when `voices.bin` is beside the model. Not built yet.
- [ ] K2. Owner: in `wisdom-tower-releases`, add `.github/workflows/publish-kitten-test.yml`
  (copy of `docs/tts/publish-kitten-test.yml`) and run it.
- [ ] K3. Owner, on branch `kitten-test` only:
  - `ui/study/voice/VoiceStore.kt`: `voices-v1/voices.json` to `voices-kitten-test/voices.json`
  - `app/build.gradle.kts`: `versionName = "1.1.3"` to `"1.1.3-kitten"` (keeps the real release APK from being overwritten)
- [ ] K4. Owner: run **Build Release APK** with branch `kitten-test`, install, download, listen.
- [ ] K5. Before going back: tap **Delete download** on the test voice, then install the normal APK.

## Separate and still open

Restore full Libri on `voices-v1` (step 3b in `VOICE_SIZE_PLAN.md`).
