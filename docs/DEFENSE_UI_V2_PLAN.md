# Wisdom Defense UI v2: real game feel

For the AI writing the code. Read `AGENTS.md` first. Do the slices in order, one commit each.

## Goal
A serious sci-fi combat game, not a cartoon. Same questions, same rules.

## Do not change
- `WisdomDefenseEngine`, level tuning, scoring, power-up rules, result saving, access locks.
- No new dependencies. No `.env*`, payment or Supabase changes.
- Keep reduce-motion, `lowEnd`, haptics, sounds, accessibility button semantics and press-and-hold to read an answer.

## Layout (top to bottom)
1. Slim HUD: Exit, wave progress, hearts as shield segments.
2. Battlefield (`weight(1f)`), with the wall at its bottom.
3. Gun, centered, directly above the question.
4. Question panel, with the Easy hint inside it.
5. Four answers in a 2x2 grid at the very bottom, above the system navigation bar.

The gun must never cover the question or answers. Text is never drawn over enemies.

## S1: Layout
- `WisdomDefenseScreen.kt`: move the question and hint from the top to below the battlefield.
- Replace the side-column cockpit in `DefenseCockpit.kt` with: gun deck, then question, then 2x2 answers.
- Draw the gun in its own deck (about 120 dp). Recalculate `defenseCannonPivot` and `defenseCannonTip` from that deck so shots start exactly at the muzzle. Remove the old overhang and side-column math.
- Use this 2x2 layout on all widths. Remove the duplicate fallback.
- Small screens or 1.3x font: shrink the gun deck first (min 90 dp). Battlefield keeps at least 35% of the height. Answers allow 3 lines.

## S2: Art direction
- Palette: near-black steel, gunmetal, one cyan energy color, orange for fire and damage. No pastel, no round cute shapes, no faces.
- Enemies: armored drones, walkers and a siege mech in place of slimes and golems (visual only, same engine kinds). Metal shading, rim light, glowing sensor, ground shadow, walking or hover motion.
- Battlefield: deeper perspective, distant ruined skyline, fog by depth, searchlights.
- Wall: fortified barricade that shows cracks, sparks and smoke as hearts drop.
- Gun: heavy twin-rail turret with layered metal, recoil, heat glow and vents.
- Answers: tactical panels with A to D markers. States: ready, pressed, fired, wrong (red, disabled).

## S3: Combat feel
- Turret turns smoothly and locks on with a reticle before firing.
- Correct: tracer, impact flash, sparks, debris, short hit-stop (about 60 ms), light screen shake.
- Wrong: shot deflects off a shield, red pulse, enemy lunges.
- Last enemy and boss: slow motion and a larger explosion.
- Reduce-motion turns off shake, hit-stop and slow motion. `lowEnd` halves particles and drops fog and searchlights.
- Create no new objects per frame in draw code where it can be avoided.

## Art assets (optional, best result)
Canvas shapes alone tend to look flat. If original or properly licensed transparent WebP sprites are available (3 enemies, boss, turret base, barrel, background), put them in `res/drawable-nodpi`, under 1.5 MB in total, and draw them on the existing Canvas. Keep Canvas art as the fallback. Never use art taken from other games.

## Done when
- `assembleDebug` passes.
- On a phone: layout order is correct, muzzle and shot line up, long questions and answers are readable, all three levels play, and a mid or low-end phone stays smooth.
