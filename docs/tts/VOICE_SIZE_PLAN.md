# Shrinking the Libri voice

Goal: same sound quality as now. An APK of about 56 MB is acceptable if the voice is bundled.
Rule: update this file and commit after every slice, so another session can continue from here.

## Slices

- [ ] 1. In `hiyabteklu/wisdom-tower-releases`, `.github/workflows/publish-voices.yml`:
  use `vits-piper-en_US-libritts_r-medium-fp16` (both places) and leave non-English espeak `*_dict` files out.
- [ ] 2. Owner: run **Publish lecture voices** (tag `voices-v1`). This replaces the file for all new downloads.
- [ ] 3. Owner: delete the Libri download, download it again, and listen to a lesson that was never played before
  (saved lecture audio is reused). If it sounds worse, revert slice 1 and run the workflow again.
- [ ] 4. Only if slice 3 is good: bundle the voice and engine in the APK, copy to app storage on first use,
  arm64 APK as the main file and 32-bit separately.
- [ ] 5. Measure the real APK size from the build (56 MB is only an estimate).

## Open checks

- Voice licence: read `MODEL_CARD` in the voice zip.
- espeak-ng is GPL-3.0: check before selling a closed-source app.

## Log

- 2026-12-27: plan written. No code or release changed yet.
