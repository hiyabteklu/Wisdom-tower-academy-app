# Handoff (current status only)
CLOSED: repo-cleanup / APK-size task (owner decision 2026-11-27). Nothing pending from it.
DONE on main (2026-12-02), NOT compiled or tested: docs/LAST_PLAN.md applied. (1) Home Other resources cards and headers are neutral: WisdomGlassFill + WisdomBorderWhite, ONE accent WisdomCyan (builders still pass old accent values, ignored). (2) Scroll freeze: removed the custom pointerInput on the LazyRow and the 28-step nudge loop (now one animateScrollBy, stops on drag). bleedPastScreenPadding hack and snap fling KEPT: if the freeze remains, next suspects are the bleed hack (see LAST_PLAN Fix 2, items 1 and 4) then the snap fling. (3) LaunchScreen.kt: sparks and glow removed. OnboardingV2.kt not checked for the same effect.
scripts/patch_home_two_row_snap.py is OBSOLETE (applied directly in commit bc3e2c2); do not run it.
TASK (2026-12-02): splash + onboarding redesign. Plan: docs/SPLASH_ONBOARDING_PLAN.md.
DONE on main (owner asked for everything at once, no small slices), NOT yet compiled or tested on a device:
- S1 splash: LaunchScreen.kt (AcademyLaunchScreen, same signature); old function removed from BrandSplashLoader.kt (loader untouched). scripts/patch_splash_s1.py is obsolete (prints "already patched").
- S2: colour splash_night (#060B14) used by the system splash background and windowBackground in themes.xml. Day mode still shows a dark system splash first (Android limitation without a night-qualified setup).
- O1-O3: OnboardingV2.kt (real HorizontalPager, 5 pages, Skip, display-only dots, Next / Start Learning, small Sign in link, permission flow copied). OnboardingScreen.kt is a thin wrapper plus hasCompletedOnboarding / setOnboardingCompleted. Old grid pages deleted.
- HorizontalPager supported (compose BOM 2024.09.00). No new dependency.
- O4 code review (2026-12-02, by reading only, no build): all imports and theme tokens checked against Color.kt and BrandSplashLoader.kt, no compile problem found. Fixed in OnboardingV2.kt: (1) text and icons on the cyan button / lit circles used a fixed dark colour, unreadable on the deep teal of Day mode, now WisdomDarkOnCyan (dark at night, white by day); (2) a page that is no longer the settled page resets to 0, so swiping back no longer flashes the finished page before replaying; (3) page 4 got tighter spacing (80sp number, 24dp gaps) so it fits small screens.
TODO: O4 polish on a real device (timings, Day mode, reduce-motion, small screens). If the build fails, read the compiler error first; the files to suspect are HomeScreen.kt, LaunchScreen.kt, OnboardingV2.kt.
UNSURE: MainActivity may pass its own statusLabel to AcademyLaunchScreen (old text would still show; MainActivity not opened). "45+" and the 11 flagship logos were kept from the old onboarding; "+34 & Other" tile was dropped. Day splash/onboarding background is F7F9FC (per plan) while the app's Day page is ivory E9E5DC, so the hand-off to the app shows a slight colour change.
Other live plan: docs/ECE_STATUS.md. Not logged there (not read).
Blocked: none.

## What was done earlier
- website-reference/ removed; AGENTS.md is the entry point; docs moved to docs/; old handoff in docs/HISTORY.md.
- .env.example restored; backup and hard rule in docs/ENV_EXAMPLE_BACKUP.md.

## Decisions (do not redo unless the owner asks)
- Tinos fonts: KEEP as is. Both sets are used (res/font by Compose Type.kt, assets/fonts by notes/richtext.css). Duplicate stays.
- Root server.js, src/, index.html, vite.config.ts, package.json, tsconfig.json: verified not used by Gradle or CI, but KEPT (owner chose to keep the current setup).
Note: other docs may still link old root paths; not scanned.
