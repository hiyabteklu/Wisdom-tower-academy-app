# Shrinking the Libri voice

Goal: same sound quality as now. An APK of about 56 MB is acceptable if the voice is bundled.
Rule: update this file and commit after every slice, so another session can continue from here.

## Slices

- [ ] 1. **Owner, by hand** (the assistant gets 403 on workflow files): edit
  `.github/workflows/publish-voices.yml` in `hiyabteklu/wisdom-tower-releases`.
  - a. Change `vits-piper-en_US-libritts_r-medium` to `vits-piper-en_US-libritts_r-medium-fp16`
    in the `for v in` line and in the `voices` list.
  - b. In `pack.py`, replace the line
    `if p.is_file() and "test_wavs" not in p.parts]`
    with these two lines (same indentation):
    `if p.is_file() and "test_wavs" not in p.parts`
    `and not (p.name.endswith("_dict") and p.name != "en_dict")]`
- [ ] 2. Owner: run **Publish lecture voices** (tag `voices-v1`). This replaces the file for all new downloads.
- [ ] 3. Owner: delete the Libri download, download it again, and listen to a lesson that was never played before
  (saved lecture audio is reused). If it sounds worse, undo slice 1 and run the workflow again.
- [ ] 4. Only if slice 3 is good: bundle the voice and engine in the APK, copy to app storage on first use,
  arm64 APK as the main file and 32-bit separately.
- [ ] 5. Measure the real APK size from the build (56 MB is only an estimate).

## Open checks

- Voice licence: read `MODEL_CARD` in the voice zip.
- espeak-ng is GPL-3.0: check before selling a closed-source app.

## Log

- 2026-12-27: plan written.
- 2026-12-27: tried to commit slice 1, refused with 403. No workflow or release changed.
