# Code banner: animated home banner published from Supabase

Status (2026-12-29): PLAN ONLY. Nothing below is built. Owner wants it built BEFORE the app is released (release is today).

## Goal
Replace the static home banner video with a short animation **script** (a few KB), drawn by the app. Silent, autoplays, loops, 16:9, same frame as the current Home Banner. The owner publishes a new script on Supabase and users see it with **no app update**.

## Owner requirements
- Works like the lesson scripts: a script of commands that the app turns into motion.
- **Rich set of animation skills** shipped in the app before release. Do not ship a minimal set.
- Stored on Supabase in its own row.
- No sound. Plays on a weak connection.

## Reuse
Read first: `ui/study/LectureHost.kt` (WebView + bundled JS engine + script from Supabase with saved copy), `assets/notes/lecture.js`, `assets/notes/lecture*`, `docs/PLAN_LECTURE_ENGINE.md`. Also find the existing Home Banner admin screen and home screen banner code.
Keep the banner engine separate (`assets/banner/`) so ads cannot break lessons.

## Design
1. **Engine (bundled in the APK):** `assets/banner/banner.html` + JS. Runs in a WebView with network and file access off. The script is **data only** (JSON): never `eval`, never inject script text as HTML.
2. **Script:** `{ "v": 1, "scenes": [ { "seconds": 3, "background": ..., "items": [ { "type": ..., "in": ..., "out": ..., "at": 0.2, ... } ] } ] }`. Positions in percent of the 16:9 frame. Unknown types or effects are skipped, never crash.
3. **Skills to ship:**
   - Text: typewriter, word/letter reveal, slide, pop, glow, gradient, highlight, neon, counter
   - Motion: fade, slide, zoom, rotate, flip, bounce, spring, shake, pulse, float, path movement
   - Transitions: cut, fade, wipe, push, circle reveal, zoom through
   - Backgrounds: gradient shift, particles, grid, waves, aurora, spotlight
   - Objects: shapes, lines, arrows, drawn SVG paths, icons, badges, ribbons, cards, pathway grid, laptop and phone mockups, progress bar, bar/pie charts, price tag with strike-through, countdown, CTA button, confetti, logo
   - Math/engineering: formula reveal, waveform, simple circuit drawing
   - Images: optional, small, cached; the banner must look complete without them
4. **Supabase:** table `home_banner` with a single row: `id` (fixed 1), `script jsonb`, `enabled bool`, `min_engine int`, `updated_at`. RLS: everyone may SELECT; only the admin may write (reuse the app's existing admin check). Size limit about 20 KB.
5. **App behaviour:** show the saved script at once, fetch in the background, save if `updated_at` changed. Disabled, invalid, too new (`min_engine`) or nothing saved: show the current banner picture/video. Pause when off screen or app in background. Respect the phone's reduced-motion setting.
6. **Admin:** in the Home Banner screen add paste script, preview, publish, back to default.
7. **Docs:** write `docs/BANNER_SCRIPT.md` listing every command with an example, so any agent can write a new ad. Include a 15 second sample promoting the pathways (Grade 9-12, Freshman, UAT, COC, ECE years).

## Order of work
1. Engine + skills + sample script (check in a browser).
2. Android banner view with cache and fallback.
3. Supabase table + RLS + sample row.
4. Admin preview and publish.
5. Build (Actions), test on a phone online, offline and on slow data.

## Done means
Compiles, seen playing on a phone, a row edit changes the banner without reinstalling, offline shows the saved banner.

## Note
New scripts need no update. A **new skill** does, which is why the set above must ship in the first release.
