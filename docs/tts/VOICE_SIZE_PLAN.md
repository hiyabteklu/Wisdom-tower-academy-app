# Shrinking the Libri voice

Goal: same sound quality as now. An APK of about 56 MB is acceptable if the voice is bundled.
Rule: update this file and commit after every slice, so another session can continue from here.

## Slices

- [x] 1. Owner replaced the workflow in `hiyabteklu/wisdom-tower-releases` (copy: `docs/tts/publish-voices.yml`).
- [ ] 2. **Publish lecture voices** (tag `voices-v1`): running as of 2026-12-27, result not checked.
- [ ] 3. Owner: delete the Libri download, download it again, and listen to a lesson that was never played before
  (saved lecture audio is reused). If it sounds worse, restore the old workflow and run it again.
- [ ] 4. Only if slice 3 is good: bundle the voice and engine in the APK, copy to app storage on first use,
  arm64 APK as the main file and 32-bit separately.
- [ ] 5. Measure the real APK size from the build (56 MB is only an estimate).

## APK cleanup (sizes are raw file sizes, not APK savings)

- [ ] C1. Tinos fonts are stored twice (`assets/fonts` and `res/font`, about 2.2 MB each set). The WebView pages
  (`assets/notes/*.css/html`) need `assets/fonts`, so keep that set, load it from Compose (`ui/theme/Type.kt`)
  and `StatusCardRenderer.kt` too, then delete the four `res/font/tinos_*.ttf`. Needs a green CI build.
  Note: task B in `docs/AI_STUDIO_NEXT.md` says keep `res/font`, but its own rule then deletes nothing.
- [ ] C2. `animation.gif` (851 KB, copied into the APK): try animated WebP and compare by eye.
- [ ] C3. `assets/images/home/academy.jpg` (346 KB): re-save smaller or as WebP.
- Already on: code minify and resource shrinking in the release build.

## Open checks

- Voice licence: read `MODEL_CARD` in the voice zip.
- espeak-ng is GPL-3.0: check before selling a closed-source app.

## Log

- 2026-12-27: plan written.
- 2026-12-27: tried to commit slice 1, refused with 403.
- 2026-12-27: Libri-only replacement workflow saved. Owner applied it and started the run.
- 2026-12-27: checked build settings and some bundled files; added cleanup slices C1 to C3. No app code changed.
