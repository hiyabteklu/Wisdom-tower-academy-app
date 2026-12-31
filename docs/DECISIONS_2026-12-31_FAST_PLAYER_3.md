# Fast player addendum 3 (read after DECISIONS_2026-12-31_FAST_PLAYER.md and _2.md)

## Status
Nothing is applied to the app yet. The patch scripts are written and pushed, the owner must run Actions > "Apply patch to main" > `patch_fast_all.py` once (voice, player, stage guard, polish, in order, all-or-nothing). Then build and test on a real phone.

## Checked in this round
- **zz-polish.js had a real bug with the one-screen page.** It used the beat's position among the page children as the beat number, to pick the line length and text for word timing and for "back to an earlier figure". With only one section on the page that number is wrong after any jump or title. Fixed by `scripts/patch_fast_polish.py`: it reads `data-i` (set on every beat by the player patch) and falls back to the old way if missing.
- **zz-studio.js**: uses `.beat:not(.ahead) .pic` only to find the latest picture and for `#@back`. Fine with one section. One limit: `#@back` can only find a picture still on the page, so it works inside the current section only.
- **stage7.js**: no timers of its own, drawing is driven by the stage.js frame loop. Fine.
- **zz-fine.js**: scans every stage drawing 8 times a second. Cheap now (page is small). Could be raised to every 400 ms later if a phone still heats.
- Still unread and not expected to matter: stage3 to stage6, lecture-kits, kits-more, lecture-tour.

## Real-phone test list (same as before)
Jump 5 to 95 min and back; plus/minus 15 s; Selam to Dave while playing; phone voice while playing; first line after opening (loader only after 250 ms, gone at the first sound, 4.5 s cap); a title beat; a quiz; a `#@stage` scene after a mid-section jump; total time stays near the real length after a full play. If a scene looks wrong, send the lesson and section name.

## Next after the test (only if the test shows a need)
- Authoring cap on looping emoji actors per `#@stage` (plan D).
- Raise zz-fine interval; stop zz-calm poll.
- Phone-voice fallback for one line if the neural voice is too slow on 2 GB phones.
