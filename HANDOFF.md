# Handoff (current status only)

## STATUS (2026-12-11): UI/UX POLISH PLAN (PHASES D, 0, 1, 2, 3, 4 + PHASE 5 CODE PASS) — DONE, NOT COMPILED, NOT TESTED ON A DEVICE.
All native code changes from `docs/UI_POLISH_PLAN.md` (`_DENSITY`, `_FOUNDATION`, `_SCREENS`) are applied in one run. No new dependencies, no `.env*` changes, no payments/access/Supabase/Year 3/releases behaviour changes. Static import, signature, brace-balance, and XML checks passed; **not compiled (no JDK/Gradle in this environment) and not tested on a device**.

### Done
- **Phase 0 (Foundation)**: `WisdomDesign.kt` (new: `UiScale` Mini `0.5f` / Compact `0.75f` default / Classic `1.0f`, `AppUiScale`, `LocalUiScale`, `unscaled`, `atLeastPhysicalSp`, `WisdomGlassLevel`, `WisdomColors`, `WisdomSpacing`, `WisdomRadius`, `Modifier.wisdomGlass`), `WisdomMotion.kt` (tokens + `LocalReduceMotion` + `rememberReduceMotion`), `WisdomHaptics.kt` (new: `WisdomHaptic`, `performWisdomHaptic`, `Modifier.wisdomPressable`), `Type.kt` (`WisdomType`, `tabular()`, `ethiopicSafe()`).
- **Phase 1 (Primitives & States)**: `WisdomPrimitives.kt` (new: `WisdomButton`, `WisdomSurfaceCard`, `WisdomChip`), `WisdomStates.kt` (new: `WisdomSkeletonBox`, `WisdomCardSkeletonGrid`, `WisdomEmptyState`, `WisdomErrorState`, `rememberCountUp`, `WisdomCheckDraw`, `WisdomGlassToast`), `WisdomReveal.kt` (12 dp rise + fade, 40 ms stagger capped at 5, reduce-motion instant).
- **Phase D (Compact Density & Geometry)**: `WisdomCardGeometry.kt` (new: `WisdomGridMetrics`, `LocalWisdomGridMetrics`), `Theme.kt` (root `LocalDensity` scaled by `AppUiScale`, 720 dp cap outside scaled density, 280 ms theme transition veil), `OpenCard.kt` (near-square `1f/0.95f` grid cards, `heroMode` `1.31f` welcome card, single equal `metrics.gridGap`), `DisplaySection.kt` (`DISPLAY SIZE` Mini / Compact / Classic pill selector), `AppBackdrop.kt` (`applyUiScale`), `PdfReaderScreen.kt` (fixed physical `displayMetrics.widthPixels` so UiScale never blurs PDFs).
- **Phase 2 (Navigation, Transitions & Launch)**: `WisdomTabLayer.kt`, `WisdomPushLayer.kt`, `WisdomToolSheet.kt`, `WisdomOverlayMotion.kt`, `LaunchScreen.kt`, `OnboardingV2.kt` (unified background to `AppBackground.selected.base` + reduce-motion), `MainActivity.kt` (`AppUiScale.init`, compact top bar with full title & tabular timer, themed WebView background + `textZoom` + 150 ms fade-in, modal tool overlay motion, compact Glass1 drawer, D4+P2-A `AliveBottomNav`).
- **Phase 3 & 4 (Screens, Micro-details, Icon Audit, Adaptive Icon)**:
  - `HomeScreen.kt` (D5 compact `heroMode` welcome card, single equal `metrics.gridGap`, removed `wisdomHeaderParallax` and `animateScrollToItem` settle loop, Explore arrow nudge, reduce-motion `WelcomeTitle`, haptics)
  - `LearningScreen.kt` (D3 4x2 wide `1.67f` Study Tools tiles with 1-line auto-scaling labels, single equal gap, `WisdomEmptyState`, removed parallax, haptics)
  - `PackagesScreen.kt`, `PackageDetailScreen.kt` (shared-axis X drill-down, grid metrics), `PaidPurchaseScreen.kt` (UI-only: single amber price highlight, tabular numbers, staggered check bullets, pinned bottom button with in-button spinner, 420 ms `WisdomCheckDraw`, haptics)
  - `StudyWorkspaceScreen.kt`, `HubItemListScreen.kt` (4 glass skeleton rows, `WisdomEmptyState`/`WisdomErrorState`, tabular figures, haptics)
  - `AccountScreen.kt`, `SettingsScreen.kt` (metrics, tabular figures, in-button spinners, reduce-motion, haptics)
  - `GameHubScreen.kt`, `LevelPickerScreen.kt`, `MatchScreen.kt`, `MatchResult.kt`, `DefenseHud.kt`, `DefensePowerUps.kt`, `DefenseResult.kt`, `DefenseResultScreen.kt` (skeletons, Day/Night/Transparent glass, 320 ms flip & 6 dp wrong shake, `rememberCountUp` + tabular figures, Confirm/Reject/Tick haptics, replaced all heart/fire/snowflake/shield emojis with Material vector icons)
  - `NativeCoverPageScreen.kt` (preview 200 ms `Crossfade`, animated 28 dp swatch ring/scale, in-button PDF saving spinner + `"Saved"` confirmation + haptics, kept no top header & scrollable actions)
  - `NativeNotebookScreen.kt` (one-line note preview in sheet rows, subtle fading `"Saved"` caption, `WisdomEmptyState`, tabular counts, haptics, `imePadding`)
  - `NativeSignInScreen.kt`, `SignUpAboutStep.kt` (12 dp field radius, Reject/Confirm/Tick haptics, animated choice cards, reduce-motion; auth logic untouched)
  - `HubGateDialog.kt`, `ExitGuiltDialog.kt` (24 dp radius, haptics, touch targets)
  - `res/mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml` (added `<monochrome>` layer for Android 13+ themed icons)
- **Phase 5 (Code Pass)**: Removed `wisdomHeaderParallax` from Home/Learning/Packages and the `animateScrollToItem` settle loop on Home, enforced `LocalReduceMotion` across animations, verified physical touch targets and tabular figures.

### UNSURE:
- `UNSURE:` **System splash in Day mode (`Theme.MyApplication.Splash`)**: Android XML splash cannot read in-app `AppBackground` SharedPreferences before process start, so Day mode still shows the dark system splash until `LaunchScreen.kt` takes over (which now matches `AppBackground.selected.base`).
- `UNSURE:` **Study Tools placement (`P3-A`)**: `SPEC-SCREENS P3-A` mentions Study Tools on Home, while the existing app renders Study Tools on `LearningScreen.kt` (`HomeScreen` has no `onOpenTool` callback). Kept Study Tools on `LearningScreen.kt` to avoid behaviour changes.
- `UNSURE:` **`.env.example` blanked on import**: `.env.example` already had blank values when the workspace was imported; left untouched per "Never touch `.env*`". Verify against `docs/ENV_EXAMPLE_BACKUP.md` before pushing to GitHub.
- `UNSURE:` **Device-only checks**: Ethiopic (Amharic) rendering inside near-square cards, WebView theme-switch recomposition (`SPEC-SCREENS` section W web-layer handoff), Layout Inspector recomposition counts, and 2 GB RAM device frame-rate checks require a physical device.
- `UNSURE:` **Predictive back**: Skipped to avoid dependency/manifest/navigation behaviour changes.

### What to test on a phone first
1. **Build first**: Run Gradle / GitHub Actions (`assembleDebug`) to confirm zero Kotlin or resource compilation errors.
2. **Display Size & Density**: Launch fresh in default **Compact (0.75)**, then switch to **Mini (0.50)** and **Classic (1.00)** in Settings -> Display; verify top-bar title never truncates, bottom nav labels fit on 1 line, 4x2 Study Tools tiles fit cleanly, and card grids are near-square with one equal gap everywhere.
3. **Three Themes**: Switch across **Day**, **Night**, and **Transparent** on Home, Learning, Packages, Games (Level Picker, Match, Defense, Results), Account, Settings, Cover Page, Notebook, Sign In, and Dialogs; verify the 280 ms theme cross-fade and crisp glass contrast.
4. **Home Scroll & PDF Clarity**: Scroll Home rapidly up/down and horizontally on a mid/low-end phone to confirm zero scroll freeze; open a PDF at Compact (0.75) scale to confirm sharp full-resolution rendering.
5. **Motion, Haptics & Accessibility**: Test tab switching, native push/pop, study tool sheets, Cover Page PDF save, PaidPurchaseScreen UI steps, system **Remove animations** (reduce-motion), **1.3x system font size**, and Android 13+ themed monochrome launcher icon.

---

CLOSED: repo-cleanup / APK-size task (owner decision 2026-11-27). Nothing pending from it.

## STATUS (2026-12-02, fourth session): 12 PACKAGES, SAME PURCHASE SCREEN, GAMES + EUEE + COC. ALL DONE, NOT COMPILED, NOT TESTED ON A DEVICE.
Owner's 12 priority packages: Grade 9, 10, 11, 12 (EUEE comes with Grade 12), Remedial, Freshman (COC comes with Freshman), ECE Year 1 to 5 (5 separate packages), UAT. GAT and Exit Exam are left alone (under development). Price is 300 ETB for all for now (changeable in the admin dashboard).
DONE on main (one commit each):
- S1 (PaidPurchaseScreen.kt): ONE "What you get" card for every package: Both semesters (not UAT), Explain with AI (AI tutor first), Short notes, Question banks / Exams with verified solutions per chapter, Worksheets and previous years' papers with verified solutions, All in-app features and tools at no extra cost, Wisdom Defense and matching games. Freshman adds "COC ያለ ተጨማሪ ክፍያ", Grade 12 adds "EUEE ጥያቄዎች ያለ ተጨማሪ ክፍያ". No subject list.
- S2 (ContentAccess.kt): BUNDLED_WITH in ownsPackageId: coc opens with freshman, entrance-questions opens with grade-12. my_package_access unchanged.
- S3 (Supabase, live): migration bundle_coc_with_freshman_euee_with_grade12 changed content_guard.resource_visible (adds v_bundle in the enrollments and access_grants checks, additive only). Old text: only the three `v_bundle` lines are new; remove them to restore.
- Supabase data (live): catalog_items row `remedial` added (300 ETB, active, sort 60, image reuses the freshman picture; change the picture and price in the dashboard). Nothing else in Supabase was changed.
- S4 (PackageCheckout.kt, PaidCheckoutOffer.kt): PaidCheckout.offerPackageIdForScope sells grade-12 for EUEE ("entrance" scope); rememberPaidOfferForScope(scope) added, rememberPaidOffer() calls it. PaymentMethods.packageName: ECE Years 1, 2, 4, 5 are titled "ECE Year N (full year)".
- S5 (GameTabScreen.kt, GameHubScreen.kt): onLocked(gate, scopePath); a locked game chapter (Package required) opens PaidPurchaseScreen for its package; Coming soon, Play build and a package with no dashboard price keep the old text.
- Release: 1.1.3 / versionCode 7 (commit 6bb71b0). Run the Actions workflow "Build Release APK" (manual).
STILL OPEN / UNCHECKED:
- Build never run: if it fails read the first compiler error. Files touched this session: PaidPurchaseScreen.kt, ContentAccess.kt, PackageCheckout.kt, PaidCheckoutOffer.kt, PaymentMethods.kt, GameTabScreen.kt, GameHubScreen.kt.
- public.app_versions could not be read earlier: check whether a row for 1.1.3 / code 7 must be published for the in-app update check (docs/PLAN_APP_UPDATES.md).
- COC stays buyable on its own (catalog row coc, 250 ETB, default kept). Owner never answered; the "Games" bullet shows for packages that have no games yet (UAT, COC): tell the owner if that is a problem.
- Games have NO server guard (game_sets has a public select policy); the lock is client side only.
- Year 3 ECE sells separate semester packages: LOCKED, do not touch.
- learning_resources has no rows with package_id coc or entrance-questions yet.
- Do NOT change my_package_access (the website may use it).

## Earlier today (second session)
DONE on main (2026-12-02, second session), NOT compiled or tested on a device. Owner asked for three fixes:
(1) HOME SCROLL FREEZE, second pass (HomeScreen.kt). Removed the two remaining suspects from docs/LAST_PLAN.md Fix 2: the bleedPastScreenPadding layout hack and rememberSnapFlingBehavior. The Home LazyColumn now has NO horizontal contentPadding (vertical 20dp only); every other Home item pads itself 16dp (hero, welcome card, resources header, section header rows, and a private homeOpenGrid that replaces openGrid on Home only). The horizontal LazyRow is naturally full width with its own 16dp contentPadding. Snap is replaced by a small "settle" effect: when the row stops, animateScrollToItem to the nearest column (skipped at the end of the row). If the freeze STILL happens, next steps in order: delete the settle effect, then delete the auto-nudge effect, then look at wisdomReveal / wisdomHeaderParallax on the list items.
(2) GAMES PLAY BUTTON (LevelPickerScreen.kt, shared by Match and Wisdom Defense). The three level cards are now in a scrollable area (weight 1f) and the Play button is pinned under it, so it can no longer be pushed off the bottom on small phones, big fonts or when "Best" lines add height. If it is still hidden on a phone, the cause is the app's bottom bar covering the screen (check how MainActivity pads the Games tab).
(3) PAID PURCHASE SCREEN (PaidPurchaseScreen.kt, Offer step): see S1 above for the current list.
Earlier today (same date), also NOT compiled or tested: docs/LAST_PLAN.md applied. (1) Home Other resources cards and headers are neutral: WisdomGlassFill + WisdomBorderWhite, ONE accent WisdomCyan (builders still pass old accent values, ignored). (2) First scroll-freeze pass: removed the custom pointerInput on the LazyRow and the 28-step nudge loop (now one animateScrollBy, stops on drag). (3) LaunchScreen.kt: sparks and glow removed. OnboardingV2.kt not checked for the same effect.
scripts/patch_home_two_row_snap.py is OBSOLETE (applied directly in commit bc3e2c2); do not run it.
TASK (2026-12-02): splash + onboarding redesign. Plan: docs/SPLASH_ONBOARDING_PLAN.md.
DONE on main (owner asked for everything at once, no small slices), NOT yet compiled or tested on a device:
- S1 splash: LaunchScreen.kt (AcademyLaunchScreen, same signature); old function removed from BrandSplashLoader.kt (loader untouched). scripts/patch_splash_s1.py is obsolete (prints "already patched").
- S2: colour splash_night (#060B14) used by the system splash background and windowBackground in themes.xml. Day mode still shows a dark system splash first (Android limitation without a night-qualified setup).
- O1-O3: OnboardingV2.kt (real HorizontalPager, 5 pages, Skip, display-only dots, Next / Start Learning, small Sign in link, permission flow copied). OnboardingScreen.kt is a thin wrapper plus hasCompletedOnboarding / setOnboardingCompleted. Old grid pages deleted.
- HorizontalPager supported (compose BOM 2024.09.00). No new dependency.
- O4 code review (2026-12-02, by reading only, no build): all imports and theme tokens checked against Color.kt and BrandSplashLoader.kt, no compile problem found. Fixed in OnboardingV2.kt: (1) text and icons on the cyan button / lit circles used a fixed dark colour, unreadable on the deep teal of Day mode, now WisdomDarkOnCyan (dark at night, white by day); (2) a page that is no longer the settled page resets to 0, so swiping back no longer flashes the finished page before replaying; (3) page 4 got tighter spacing (80sp number, 24dp gaps) so it fits small screens.
TODO: O4 polish on a real device (timings, Day mode, reduce-motion, small screens). If the build fails, read the compiler error first; the files to suspect are HomeScreen.kt (new this session: homeOpenGrid, settle effect), PaidPurchaseScreen.kt, LevelPickerScreen.kt, LaunchScreen.kt, OnboardingV2.kt.
UNSURE: MainActivity may pass its own statusLabel to AcademyLaunchScreen (old text would still show; MainActivity not opened). "45+" and the 11 flagship logos were kept from the old onboarding; "+34 & Other" tile was dropped. Day splash/onboarding background is F7F9FC (per plan) while the app's Day page is ivory E9E5DC, so the hand-off to the app shows a slight colour change.
Other live plan: docs/ECE_STATUS.md. Not logged there (not read).

## What was done earlier
- website-reference/ removed; AGENTS.md is the entry point; docs moved to docs/; old handoff in docs/HISTORY.md.
- .env.example restored; backup and hard rule in docs/ENV_EXAMPLE_BACKUP.md.

## Decisions (do not redo unless the owner asks)
- Tinos fonts: KEEP as is. Both sets are used (res/font by Compose Type.kt, assets/fonts by notes/richtext.css). Duplicate stays.
- Root server.js, src/, index.html, vite.config.ts, package.json, tsconfig.json: verified not used by Gradle or CI, but KEPT (owner chose to keep the current setup).
Note: other docs may still link old root paths; not scanned.
