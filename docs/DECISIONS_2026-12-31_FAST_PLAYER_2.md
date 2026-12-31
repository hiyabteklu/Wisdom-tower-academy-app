# Fast player addendum (read after DECISIONS_2026-12-31_FAST_PLAYER.md)

## Apply: run ONE script
Actions > "Apply patch to main" > script `patch_fast_all.py`. It runs patch_fast_voice.py, patch_fast_player.py and patch_fast_stage_guard.py in that order. If an assertion fails the whole run changes nothing; read the message, fix that anchor.

## Checked after the first note (these were open items)
- **stage.js**: no timers of its own. One requestAnimationFrame loop at about 30 fps that runs only while a stage on screen is busy, skips pictures marked `off` (scrolled out) and stops when nothing moves. Removing a node removes its stage state, so nothing leaks.
- **Risk found and fixed (stage guard)**: stage.js reads the later `#@do` lines (`#@emoji stage:ID ...`) from the page and applies them to the stage drawn earlier by `#@stage` (`#@art stage-N`). If the page started after the beat that drew the stage, the actions would hit nothing. `pageStart` now keeps the nearest earlier beat that drew a stage (or the title, at most 40 beats back) when the window holds `stage:` actions but not the drawing.
- **lecture-fx.js**: it replaces `scroller.scrollTo` with its own smooth aiming, so the instant scroll after a jump becomes a short smooth one on a small page. Harmless. Its `.emoji` big overlay and thinking pause do not depend on beat numbers.
- **zz-live.js**: only animates newly added pictures, skips `.still`. No index use.
- **zz-calm.js**: unchanged; its 2 s poll is cheap on a page of at most about 8 to 40 beats.

## Still unread (check only if something looks wrong)
stage3 to stage7, lecture-kits, kits-more, zz-polish, zz-studio, zz-fine, lecture-tour. If any counts `.beat` nodes or relies on the `ahead` class, use `data-i` (beat number on every `.beat`) instead.

## Real-phone test list
Jump 5 to 95 min and back; plus/minus 15 s; Selam to Dave while playing (no reload pause now); to phone voice while playing; first line after opening (loader appears only if the wait passes 250 ms, ends at the first sound, at most 4.5 s); a title beat (page clears); a quiz; a `#@stage` scene after a mid-section jump; time bar total stays near the real length after a full play.
