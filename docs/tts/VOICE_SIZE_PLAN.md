# Shrinking the Libri voice

Goal: same sound quality as now. An APK of about 56 MB is acceptable if the voice is bundled.
Rule: update this file and commit after every slice, so another session can continue from here.

## Slices

- [x] 1. Owner replaced the workflow in `hiyabteklu/wisdom-tower-releases` (copy: `docs/tts/publish-voices.yml`,
  which is the FAILED fp16 version, do not reuse as is).
- [x] 2. Workflow run. The app showed Libri as 47 MB.
- [ ] 3. **FAILED:** after downloading, the app fell back to the phone voice. Cause not yet known
  (suspects: the fp16 model on engine 1.13.8, or the removed dictionaries).
- [ ] 3b. **Next, urgent:** owner restores full Libri in the workflow and runs it again:
  remove `-fp16` in both places (`v=` and `root=`), delete the `and not (p.name.endswith("_dict")...` line,
  close the list with `]`. Then delete the download, download again and test a never-played lesson.
- [ ] 3c. If full Libri works, try each change alone on a separate test release, never on `voices-v1`.
- [ ] 4. On hold: bundle the voice in the APK.
- [ ] 5. Measure the real APK size from the build.

## Other voices (researched 2026-12-27, none tested)

- Supertonic 3 int8: about 129 MB, OpenRAIL-M (use restrictions), strong phones. App code already supports it.
- Kitten nano int8: about 25 MB, Apache-2.0, 8 voices. Needs app code. Quality against Libri unknown.
- Kokoro English int8: about 103 MB, Apache-2.0. Needs app code. Likely slower.
- Another Piper voice: no app code, similar size to Libri, check each `MODEL_CARD`.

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

- 2026-12-27: plan written; workflow commit refused with 403; owner applied the fp16 workflow by hand.
- 2026-12-27: cleanup slices C1 to C3 added.
- 2026-12-27: fp16 build does not speak on the owner's phone. Rollback instructions given. No app code changed.
- 2026-12-27: other voices researched.
