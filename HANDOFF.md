# Handoff (current status only)
CLOSED: repo-cleanup / APK-size task (owner decision 2026-11-27). Nothing pending from it. Owner installed the APK after the cleanup: it works.
NEW TASK (2026-12-02): redesign splash + onboarding. Plan: docs/SPLASH_ONBOARDING_PLAN.md.
S1 (splash): script scripts/patch_splash_s1.py pushed. Reviewed by hand against the real BrandSplashLoader.kt on 2026-12-02: anchor text matches exactly once, AcademyLaunchScreen is the last function, every import in the new LaunchScreen.kt exists in the project theme package, BrandSplashLoader(size = 120.dp) signature matches. NOT compiled yet (no CI run). Owner runs it via Actions > Apply pending patches (script = patch_splash_s1.py, branch = splash-s1), checks the build, tests on phone, merges.
UNSURE (S1): the new default statusLabel is "Setting up your workspace". If MainActivity passes its own statusLabel the old text will still show; MainActivity was not opened. Fix only if the owner sees the old text on the phone.
Next after S1 is merged: O1 (see plan). HorizontalPager check DONE: compose BOM 2024.09.00 (foundation 1.7.x) supports it; use androidx.compose.foundation.pager.HorizontalPager, no new dependency, no fallback needed.
Not logged in docs/ECE_STATUS.md (not read, quota). Other live plan: docs/ECE_STATUS.md.
Blocked: none.

## What was done
- website-reference/ removed; AGENTS.md is the entry point; docs moved to docs/; old handoff in docs/HISTORY.md.
- .env.example restored; backup and hard rule in docs/ENV_EXAMPLE_BACKUP.md.

## Decisions (do not redo unless the owner asks)
- Tinos fonts: KEEP as is. Both sets are used (res/font by Compose Type.kt, assets/fonts by notes/richtext.css). Duplicate stays.
- Root server.js, src/, index.html, vite.config.ts, package.json, tsconfig.json: verified not used by Gradle or CI, but KEPT (owner chose to keep the current setup).
Note: other docs may still link old root paths; not scanned.
