# PLAN 2026-12-25: games inside course hubs, Lab in bottom navigation

Owner request. This is UI and navigation only. Do the slices **in order**, one commit each. The app must build after every slice.

## Ground rules
- Follow AGENTS.md (free tier). This plan is the permission for the changes below, including a patch to MainActivity.kt and game cards on ECE Year 3 courses (no other Year 3 change).
- **No database change.** `game_sets` already allows reading published rows and is keyed by `scope_path`. No SQL, no policy change.
- Do not change access rules, payments, prices, game logic or the lab simulator. No new dependencies or image files.
- Large files (MainActivity.kt, LabCockpit.kt): never resend them. Use a patch script in `scripts/` that stops without writing unless every anchor matches exactly once. Run it with the "Apply pending patches" workflow (see docs/EDITING_LARGE_FILES.md).

## Slice 0: green build first
`LabMasterTests` had 1 failing test. If `scripts/fix_junction_delete.py` is not yet applied and merged, do that first. Run "Lab check" and confirm it passes.

## Slice 1: two game cards in every eligible course (6 cards become 8)
Keep the Game tab as it is in this slice.

Eligible: `contentScope` starts with `freshman/`, `grade/`, `remedial/` or `ece/` (ECE Years 1-5). Nothing else (no COC, UAT, GAT, Exit Exam, entrance).

1. `ui/study/StudyWorkspaceScreen.kt`
   - After the hub grid items, add two cards when eligible: **Wisdom Defense** (`GameSetsRepository.GAME_DEFENSE`) and **Match** (`GameSetsRepository.GAME_MATCH`). Do NOT add them to `NATIVE_LEARNING_HUBS` (other screens use that list). Put them in the same `openGrid` call so the grid stays 2 x 4.
   - Add `data class Game(val game: String) : WorkspaceView`. Handle it in the `subView` `when`. Back returns to the grid (`else -> null` already does).
2. `ui/games/GameHubScreen.kt`
   - Make `ChapterStep` `internal` and give it an optional `onlyGame: String? = null`, so it lists only that game's line. Default behaviour unchanged.
3. `ui/games/GameTabScreen.kt`
   - Add optional `fixedSubject: GameHubSubject? = null` and `fixedGame: String? = null`. When set, show `ChapterStep(fixedSubject, ..., onlyGame = fixedGame)` instead of `GameHubScreen`, and skip the `comingSoon` level check. Reuse the existing load, level picker, `GameAccess.gate`, purchase screen and result saving. Do not copy that logic.
   - Its `LaunchedEffect`s (`GameResultsRepository.flushPending`, `PackagePrices.refresh`) must keep running.
   - Use `scopePath = contentScope`. `GameSetsRepository` already handles the `freshman/mathematics` alias and both ECE semesters.
4. New `ui/games/GamePreviewCard.kt`
   - Same width, height, corner and "Open" button as `OpenCard`. Artwork drawn with Compose `Canvas` only. Defense: tower, shield, incoming shots. Match: two flipped cards joined by a line. Respect the app's reduced-motion / accessibility setting; a still picture is fine.
   - Under the button: number of chapters with a set for that game, or "Coming soon" when none.
5. Games must stay full screen: check `GameFullScreen.active` still hides the bottom bar when a game starts from a course.

## Slice 2: Lab opens straight on the workspace
Today the lab opens on the list screen (`LabHome`). It must open on the board with scope, generator and multimeter (`LabCockpit`).

1. `ui/lab/LabActivity.kt`: initial `page` is `"board"` instead of `"home"`.
2. `ui/lab/LabCockpit.kt`: the top-left menu button opens the library (`LabHome`: new circuit, continue, saved, instruments, components, examples). Add a separate `onOpenLibrary` callback if the button and system Back currently share `onExit`.
3. Back on the board leaves the lab (`finish()`), keeping the existing unsaved-changes confirmation.
4. Back on `LabHome` returns to the board (not out of the lab). Opening a saved circuit or example still goes to the board.

Nothing in `LabHome` is removed.

## Slice 3: bottom navigation "Game" becomes "Lab" (only after Slice 1 works on a phone)
Patch `MainActivity.kt`. Anchors:
- `object Packages : BottomNavItem("Game", Icons.Filled.SportsEsports, ...)`: change label to "Lab" and use a lab icon from the icons already available.
- The bottom bar's click handling (`AliveBottomNav`): tapping this item must NOT change `selectedIndex`. It runs the lab access check instead.
- Access check: same as `onOpenLab` in `GameTabScreen.kt` (`ContentAccess.ownsAnyEce`; open `LabActivity`, else the purchase screen for the ECE year, else the "Package required" message). Move it into one shared function.
- Student who is not ECE: show "Virtual Lab is for ECE students." and do not open a purchase screen. (Owner: change this if you want something else.)
- `WisdomTabLayer(tab = 2, ...)` hosts `GameTabScreen` under native package pages. First find every place that sets `selectedIndex = 2`, navigates to tab 2 or reads the package origin tab, and send each to Home (0) with its package page still working. Only then remove `GameTabScreen` from that layer.
- Search for `GameLaunch.kind` and remove or redirect any shortcut that relied on the Game tab.
- Keep the other four tabs' indexes unchanged.

## Slice 4: cleanup
Remove the now unused course / semester / subject steps and the Virtual Lab card from `GameHubScreen.kt`, keeping `ChapterStep`. Only if nothing references them.

## Phone test (after each slice, "Lab check" workflow builds the APK)
- [ ] Freshman, Grade 9-12, Remedial, ECE course: 8 cards. COC, UAT, GAT, Exit: unchanged.
- [ ] ECE: both games list chapters and play; Back goes game > chapters > course.
- [ ] Locked chapter shows the purchase screen. Course with no sets shows "Coming soon".
- [ ] Offline download of a game and saved stars still work.
- [ ] Lab tab: ECE owner lands on the board; menu opens the library; Back behaves as in Slice 2.
- [ ] Lab tab: non-owner cannot get in.
- [ ] Home, Learning, Profile, Settings and package pages open as before.

## Content note (live database, 2026-12-25)
Game sets exist for ECE (12 subjects) and Freshman (3 subjects) only. Grade 9-12 and Remedial will show "Coming soon" until sets are added in Admin > Game Sets. That is expected, not a bug.
