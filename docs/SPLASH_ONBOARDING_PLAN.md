# Splash + Onboarding redesign (owner order 2026-12-02)

Owner problem: both screens look AI-generated (rainbow accents, glass cards, dense labels, marketing text).
Goal: clean, few powerful words, lots of motion, icons and logos. Minimal colour.
Do ONE slice per session. Commit and push after each slice. Follow AGENTS.md quota rules.

## What exists now (read on 2026-12-02, do not re-read to plan)
- Splash = `AcademyLaunchScreen()` in `BrandSplashLoader.kt` (24 KB, second half of the file). Busy: top pill, radar rings, 162dp loader, title, a dense tag line ("Grades 9-12 . EUEE . ..."), a glass HUD card with status + stage + percent + shimmer bar + 4 milestone chips, cyan + violet + amber.
- `BrandSplashLoader()` (first half of the file) is the spinner. It is also used by onboarding page 5. KEEP it exactly as is. Do not change its signature.
- Onboarding = `OnboardingScreen(onFinished, onOpenAuth)` in `OnboardingScreen.kt` (53 KB). 5 pages, hand-rolled drag + AnimatedContent (not a pager), every page is an icon grid with 5-12 labels in a different accent colour, Back button, Skip, tappable dots, tappable university wall, Sign-in button. "There's a Better Way to Learn!" is currently page 5's title.
- Must survive any change: `OnboardingScreen(onFinished, onOpenAuth)` signature, `hasCompletedOnboarding()`, `setOnboardingCompleted()`, the POST_NOTIFICATIONS flow in `finishOnboarding()`, reduce-motion flag (`animate`), Day/Night via `AppThemeMode.isDark`.
- MainActivity.kt (275 KB): NEVER open. Call sites keep working because signatures stay.

## Design rules (both screens)
- One flat background per theme: night 0xFF060B14, day 0xFFF7F9FC. No AtmosphereBackground, no gradients, no radar rings.
- One accent only: WisdomCyan. Ink + muted for text. Amber allowed for a single highlight per screen. No violet, rose, emerald, sky rainbow.
- No cards-in-cards, no glass tiles with coloured borders. Icons and logos sit directly on the flat background.
- Fonts: Outfit Black for headlines. No body paragraphs anywhere.
- Motion must be quick: entrance 300-400 ms, 50 ms stagger, then a calm ambient loop. Respect `animate` (reduce motion).

## Splash spec (`AcademyLaunchScreen`)
Keep the parameters `statusLabel`, `progress`, `stageText` so callers do not change. Keep the consume-all-touches box and the TalkBack semantics. No blank frame.
- Full-screen flat background.
- Centre: `BrandSplashLoader` (the spinner), about 120dp.
- Under it, one line: "There's a better way to learn" (fades up in 300 ms). Nothing else in the centre.
- Bottom HUD, no card: line 1 "Setting up your workspace" (default statusLabel) + percent on the right; a thin 4dp progress line under it (cyan on faint ink, no shimmer, no gradient); line 2 one short stage word in muted text.
- Remove: top pill, tag line, milestone chips, radar rings, violet, amber, shimmer, glass card.
- Stage text: 4 short stages, plain words, tied to the real `progress` value (no invented work).

## Onboarding spec (5 screens, horizontal swipe only)
Real HorizontalPager (finger-follow). No vertical scroll, no tappable lists or logo walls, no Back button, dots are display only. Small "Skip" stays top right (needed for the permission flow). Bottom: one Next button, last page one Start Learning button + a small text link "Sign in".
Each page = one animated visual + a headline of 2-4 words. No sub-text.
1. "Study smarter." Brand logo pops, 6 tool icons (tutor, cover page, GPA, timer, planner, notes) fly out and orbit. No labels.
2. "Grade 9 to graduation." One horizontal line draws itself across the screen, 5 icons light up in order (school, quiz, remedial, ECE, exit exam). No labels.
3. "Everything in one tap." 6 hub icons (books, notes, flashcards, banks, exams, life-savers) assemble into one tidy ring and pulse once. No labels.
4. "Your university." A row of real university logos (UniversityLogoTile) auto-scrolls horizontally, a big "45+" counts up. Not tappable.
5. "Let's go." Logo with a single pulse ring, then the buttons. (The splash now owns "There's a better way to learn".)
Animation starts when the page becomes the settled current page, never off-screen.

## Slices (one per session)
- [ ] S1 Splash: replace `AcademyLaunchScreen` only. Read: this plan + docs/EDITING_LARGE_FILES.md + the function (second half of BrandSplashLoader.kt). Patch script, not a resend. Done when CI build is green and the screen matches the spec.
- [ ] S2 (optional) Android system splash handoff: make the theme windowBackground and splash colour the same flat colour so there is no flash before Compose. UNSURE: exact file, probably res/values/themes.xml. Read only that.
- [ ] O1 New file `OnboardingV2.kt` (new file, small): pager shell, dots, Skip, bottom buttons, permission flow copied from the old file, pages 1 and 2. Old `OnboardingScreen` is untouched, so the build cannot break.
- [ ] O2 Pages 3 and 4 in `OnboardingV2.kt`.
- [ ] O3 Page 5, then switch: `OnboardingScreen()` becomes a thin wrapper that calls the V2 shell, delete the old page composables with a patch script, keep `hasCompletedOnboarding` and `setOnboardingCompleted`.
- [ ] O4 Polish pass on the real device: timings, Day mode, reduce-motion, small screens.

## Check before O1
UNSURE: Compose foundation version supports `HorizontalPager` (needs foundation 1.4+). Read the version line in app/build.gradle.kts or libs.versions.toml only. If too old, use the existing drag gesture but with a finger-follow offset. No new dependencies either way.

## Rules
- Never invent numbers ("45+" universities and "+34 & Other" come from the current code; keep them, mark UNSURE: if they look stale).
- Do not touch payments, access rules, Year 3, Supabase, releases.
- Never claim a slice is tested without a device or CI evidence.
