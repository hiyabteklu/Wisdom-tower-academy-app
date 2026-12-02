# Handoff (current status only)
CLOSED: repo-cleanup / APK-size task (owner decision 2026-11-27). Nothing pending from it.
TASK (2026-12-02): splash + onboarding redesign. Plan: docs/SPLASH_ONBOARDING_PLAN.md.
DONE in one pass on main (owner asked for everything at once, no small slices), NOT yet compiled or tested on a device:
- S1 splash: new LaunchScreen.kt (AcademyLaunchScreen, same signature); old function removed from BrandSplashLoader.kt (loader untouched). scripts/patch_splash_s1.py is now obsolete (it prints "already patched").
- S2: new colour splash_night (#060B14) used by the system splash background and windowBackground in themes.xml. Day mode still shows a dark system splash first (Android limitation without a night-qualified setup).
- O1-O3: new OnboardingV2.kt (real HorizontalPager, 5 pages, Skip, display-only dots, Next / Start Learning, small Sign in link, permission flow copied). OnboardingScreen.kt is now a thin wrapper plus hasCompletedOnboarding / setOnboardingCompleted. Old grid pages are deleted.
- HorizontalPager supported (compose BOM 2024.09.00).
TODO: O4 polish on a real device (timings, Day mode, reduce-motion, small screens). If the build fails, read the compiler error first; the files to suspect are LaunchScreen.kt, OnboardingV2.kt.
UNSURE: MainActivity may pass its own statusLabel to AcademyLaunchScreen (old text would still show). "45+" and the 11 flagship logos were kept from the old onboarding; "+34 & Other" tile was dropped.
Other live plan: docs/ECE_STATUS.md. Not logged there (not read).
Blocked: none.

## What was done earlier
- website-reference/ removed; AGENTS.md is the entry point; docs moved to docs/; old handoff in docs/HISTORY.md.
- .env.example restored; backup and hard rule in docs/ENV_EXAMPLE_BACKUP.md.

## Decisions (do not redo unless the owner asks)
- Tinos fonts: KEEP as is. Both sets are used (res/font by Compose Type.kt, assets/fonts by notes/richtext.css). Duplicate stays.
- Root server.js, src/, index.html, vite.config.ts, package.json, tsconfig.json: verified not used by Gradle or CI, but KEPT (owner chose to keep the current setup).
Note: other docs may still link old root paths; not scanned.
