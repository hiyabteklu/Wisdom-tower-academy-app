# Fast lecture player: decisions, reasoning, progress (2026-12-31)

Follows docs/HANDOFF_2026-12-31_LECTURE_AND_PLAYER.md (read that first). Target phones: 2 to 4 GB RAM (Infinix class). The owner's 8 GB phone also lags and heats, so budget phones are worse.

## How to apply (the owner taps these on the phone)
Actions > "Apply patch to main" > run twice, one script each, in this order:
1. `patch_fast_voice.py` (Kotlin: voice)
2. `patch_fast_player.py` (JS: player, zz-replay.js, zz-pace.js)
Each script asserts every anchor exists exactly once and changes nothing if one is missing. If one fails, read the assertion text: the anchor moved, fix the anchor, do not loosen the check. Then build and test on a real phone.

## Decisions (owner approved) and why
1. **One screen at a time, like a video.** No scroll-back, no "back to where it is playing". Only the progress bar and Back/Forward 15 s move in time. Why: scenes were never removed, so the page grew to thousands of nodes and a jump built every skipped scene in one frame. Now only the current section is on the page (from its title, at most the last 8 beats, `KEEP`). A jump drops the page and draws just the target section, so minute 5 and minute 95 cost the same. Old scenes are removed, not paused.
2. **Speaker change must not reload the model.** `Tts.kt` read the speaker once when the model loaded, so Selam/Dave switching released and reloaded the whole ONNX model (seconds on a weak phone). The speaker is now read on every `generate`. `VoiceSpeaker.choose` calls `NaturalVoice.jump()` instead of `unload()`.
3. **Background work must give way.** `prepareAhead` ran on the same single thread as speaking, scanned every remaining line (SHA-1 plus file check per line, for the whole lesson, on EVERY spoken line) and finished its current line before the next line could start. Now: only `LOOKAHEAD = 3` lines ahead, the lesson text is read once and cached, the next line is finished but later ones and everything after a jump (`abandon` counter) stop at the next sentence.
4. **Warm the model** when the lecture opens (`NaturalVoice.warm`), so the first line does not wait for model load. Uses the same "risky" crash guard as normal speaking.
5. **Sync: the drawing waits for the first sound.** Native tells JS when audio really starts (`wtVoiceStart`; Piper/Libri via the first AudioTrack play, phone voice via `onStart`). Until then the brand gear loader (ported to SVG/CSS from `BrandSplashLoader.kt`, transform-only) fills the empty screen. It shows only if the wait passes 250 ms, fades out the moment sound starts, and gives up after 4.5 s (drawing then starts anyway). Reason: the friend's phone drew animations seconds before the voice.
6. **Honest time bar.** `WTVoice.durations()` returns the exact seconds of every saved line (reads a 4 byte header, no decoding). `measured()` puts them into the timeline (+0.6 s pause, +0.9 s before a title, as zz-pace). Measuring a played line now starts at the first sound, not at the start of the request, so slow synthesis no longer inflates the total (this was the 90 to 100+ minute drift). Totals use prefix sums and binary search instead of O(n) loops every 250 ms.
7. **No global MutationObserver** in zz-replay.js (sweep removed): a jump now removes the page, so nothing stale is left. zz-pace.js reads the beat number from `data-i` because the page no longer holds all beats.

## Not done / open (do these next, measure first)
- Nothing was measured on a real budget phone. Test: jump 5 to 95 min, jump back, +/-15 s, change Selam/Dave while playing, change to phone voice while playing, first line after opening, a title beat (page clear), a quiz beat, resume after pause.
- Check other layers for code that counts `.beat` nodes or uses the `ahead` class: stage.js, stage3 to stage7, zz-live, zz-polish, zz-studio, zz-fine, lecture-fx. None were read. zz-calm.js still polls every 2 s (cheap now that the page is small; could be removed).
- Timers or animation loops owned by stage*.js scenes are not stopped when their node is removed. Read stage.js and stage7.js; if they keep intervals, clear them when the node leaves the page.
- Authoring cap (plan D): limit simultaneous looping emoji actors per `#@stage`, stop actors of earlier stages.
- The loader has no logo in the centre (BrandLoader is Compose). Add the logo image if wanted.
- Duplicate lines in a lesson map to the first occurrence in the 3-line look-ahead (same behaviour as before). Passing the beat number from JS would fix it.
- The audio is still saved only after a full play or "Prepare audio". A jump to an unplayed part still makes only the landing line plus 3 ahead, which is the intended cheap path.
- Fallback idea if the neural voice cannot keep up on 2 GB phones: after a long wait, speak that one line with the phone voice.
