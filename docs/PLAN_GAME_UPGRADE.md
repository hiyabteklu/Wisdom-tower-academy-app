# Plan: game upgrade (ONE PASS)

## Strict rules
- Do only what this plan says. Do not touch other features, refactor, rename or add dependencies.
- Keep question data, scoring, progress and navigation working as now.
- Do not stop or ask questions. Never claim a build or test you did not run.

## Main goal (required)
Upgrade the two current games, multiple choice Defense and Matching, so they feel like a real battle, not static objects moving in a predictable way.

**Defense**
- Enemies move in squads that weave, flank, dive and retreat with random timing.
- Several enemy types: scout, bomber, shielded ship and a boss. Some shoot back.
- Turret turns, leads its target and fires with recoil. Explosions, debris, smoke, engine glow and camera shake.
- Correct answer powers a strong shot. Wrong answer jams the gun or drops the shield.
- Difficulty follows how the player is doing.

**Matching**
- Missile intercept: match a term with its definition to launch a missile and destroy the incoming threat.
- A wrong match lets the threat advance. A streak triggers an airstrike.
- Text stays on large, steady panels.

**Both:** questions stay readable, enough time to think, sound with a mute control, dark mood with steel and cyan matching the app theme.

## Constraints
- App is about 12 MB now. It must stay under 20 MB.
- Only free assets. Prefer CC0. Record each source and license in `docs/ASSET_LICENSES.md`.
- Use the models in `app/src/main/assets/question_games/war/` if present (roles and facing are in its `ASSET_LICENSES.md`). Add only files actually used; never a whole pack. If a needed asset is missing, draw it in code and report it.
- Smooth on low-end phones: reuse objects, limit particles, pause when in background.
- Works on 9:16 to 9:22 screens and 360x640 dp.

## Optional (only after the main goal is complete)
Two new games reusing the same models, sounds and effects, adding almost no size:
- Multiple choice: **Fighter Run**. The player flies a ship and steers into the lane of the correct answer while dodging fire.
- Matching: **Fleet Link**. Draw a link from each term to its definition to send reinforcements and hold the front line.
Skip these rather than weaken the two main games.

## Finish
Report what was done, partly done or skipped, the APK size before and after if built, and what was actually tested.
