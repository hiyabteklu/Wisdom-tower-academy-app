# Kitten nano test

## Status, 2026-12-27

- PR #143 merged `kitten-test` into `main`. Harmless: the Kitten path only runs when a voice folder has `voices.bin`,
  and the app on `main` still downloads from `voices-v1`.
- `publish-kitten-test.yml` is now in `wisdom-tower-releases`. Whether its run succeeded was not checked.
- Music loop uploaded to `main`.
- **Still broken:** `publish-voices.yml` in `wisdom-tower-releases` still packs Libri fp16.
  `docs/tts/publish-voices.yml` here now holds the full Libri version: copy it over and run it.

## To try Kitten

On branch `kitten-test` only: in `VoiceStore.kt` use `voices-kitten-test/voices.json`; in `app/build.gradle.kts`
set `versionName` to `1.1.3-kitten`; then run Build Release APK on that branch.
Before going back to the normal APK, delete the test voice download.
