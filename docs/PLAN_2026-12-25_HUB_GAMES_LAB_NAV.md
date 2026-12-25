# PLAN 2026-12-25: games inside course hubs, Lab in bottom navigation

Owner request. **Finish all steps in one run. Do not stop or wait for approval between steps.**

## How to run this plan
- This overrides the "one slice" rule in AGENTS.md for this plan only.
- Do steps 0, 1, 2, 2B, 3, 4 in that order. Commit and push after each step (so nothing is lost if the session ends), then continue at once.
- Phone testing happens once, at the end.
- If you cannot run Python or a build, do not claim you did. Say so in HANDOFF.md.
- Only if you are forced to stop: write done / next / blocked in HANDOFF.md.

## Ground rules
- Follow the rest of AGENTS.md (free tier). This plan is the permission for the changes below, including a patch to MainActivity.kt and game cards on ECE Year 3 courses (no other Year 3 change).
- **No database change.** `game_sets` already allows reading published rows and is keyed by `scope_path`. No SQL, no policy change.
- The only access change is the Lab (step 2B): anyone can open and view it, editing needs an ECE package. Do not change other access rules, payments, prices, game logic or the lab simulator. No new dependencies or image files.
- Large files (MainActivity.kt, LabCockpit.kt): never resend them. Use a patch script in `scripts/` that stops without writing unless every anchor matches exactly once. If you can run Python, run it and commit the result. If you cannot, put ALL large-file edits in one script, `scripts/patch_hub_games_lab_nav.py`, so the owner runs it once with the "Apply pending patches" workflow. That script must be the last thing left, and the app must still build before it is run.

## Step 0: green build first
`LabMasterTests` had 1 failing test. If `scripts/fix_junction_delete.py` is not yet applied, apply it (it is safe to run twice).

## Step 1: two game cards in every eligible course (6 cards become 8)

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

## Step 2: Lab opens straight on the workspace
Today the lab opens on the list screen (`LabHome`). It must open on the board with scope, generator and multimeter (`LabCockpit`).

1. `ui/lab/LabActivity.kt`: initial `page` is `"board"` instead of `"home"`.
2. `ui/lab/LabCockpit.kt`: the top-left menu button opens the library (`LabHome`: new circuit, continue, saved, instruments, components, examples). Add a separate `onOpenLibrary` callback if the button and system Back currently share `onExit`.
3. Back on the board leaves the lab (`finish()`), keeping the existing unsaved-changes confirmation.
4. Back on `LabHome` returns to the board (not out of the lab). Opening a saved circuit or example still goes to the board.

Nothing in `LabHome` is removed.

## Step 2B: everyone can view the Lab, only ECE owners can edit
The Lab is not tied to a grade or year. **Anyone** can open it, including signed-out users. **Editing** needs at least one ECE package (Year 1-5, either semester): `ContentAccess.ownsAnyEce(signedIn)`, already correct, do not change it.

1. `ui/lab/LabActivity.kt`: remove `if (!allowed) finish()` and the "Package required" screen. Show the lab at once and pass the answer to `labViewModel.canEdit`. Re-check when the user changes and on resume (after a purchase).
2. `ui/lab/LabViewModel.kt`: add `canEdit` (StateFlow, **default false**). When false, these return without changing anything and raise one "editLocked" event:
   `addPart`, `movePart`, `beginDragSnapshot`, `rotateSelected`, `duplicateSelected`, `deleteSelected`, `setWireColor`, `toggleSelectedOrPart`, `updateParam`, `updateLabel`, `renameCircuit`, `tapPin` (wiring only), `tapEmptyDot` (wiring only), `tapWire` (splitting only), `undo`, `redo`, `undoWiringPointOrEdit`, `toggleFuncGenEnabled`, `cycleFuncGenWave`, `stepFuncGenFreq`, `stepFuncGenAmp`.
   Put the check at the TOP of each function (several change state before they commit). `endDrag` must still be safe.
3. Still allowed without a package: run / pause / reset, zoom and pan, all oscilloscope controls and probe placement, multimeter mode, selecting a part to read its values, simulation settings, opening examples and manuals.
4. `LabHome.kt` and `LabScreen.kt`: "+ New circuit", save, import, rename, copy and delete show the same locked message. Opening and sharing stay.
5. Locked message: "Enroll in any ECE package (Year 1-5) to build and edit circuits." For an ECE student add a button that opens the purchase screen for their year; others just close it.
6. `ui/games/GameTabScreen.kt`: the existing Virtual Lab card must now open the lab for anyone (no purchase screen).

## Step 3: bottom navigation "Game" becomes "Lab"
Patch `MainActivity.kt`. Anchors:
- `object Packages : BottomNavItem("Game", Icons.Filled.SportsEsports, ...)`: change label to "Lab" and use a lab icon from the icons already available.
- The bottom bar's click handling (`AliveBottomNav`): tapping this item must NOT change `selectedIndex`. It starts `LabActivity` for every user. No access check here (step 2B handles editing).
- `WisdomTabLayer(tab = 2, ...)` hosts `GameTabScreen` under native package pages. First find every place that sets `selectedIndex = 2`, navigates to tab 2 or reads the package origin tab, and send each to Home (0) with its package page still working. Only then remove `GameTabScreen` from that layer.
- Search for `GameLaunch.kind` and remove or redirect any shortcut that relied on the Game tab.
- Keep the other four tabs' indexes unchanged.

## Step 4: cleanup
Remove the now unused course / semester / subject steps and the Virtual Lab card from `GameHubScreen.kt`, keeping `ChapterStep`. Only if nothing references them. If step 3 is waiting in an unrun script, skip this step.

## Final phone test (owner: run "Lab check" to build the APK)
- [ ] Freshman, Grade 9-12, Remedial, ECE course: 8 cards. COC, UAT, GAT, Exit: unchanged.
- [ ] ECE: both games list chapters and play; Back goes game > chapters > course.
- [ ] Locked chapter shows the purchase screen. Course with no sets shows "Coming soon".
- [ ] Offline download of a game and saved stars still work.
- [ ] Lab tab: opens on the board for every user; menu opens the library; Back behaves as in step 2.
- [ ] No ECE package (and signed out): can view and run, cannot add, move, wire, delete, change values or save.
- [ ] Any ECE package, Year 1-5: can edit everything. Editing unlocks after buying, without reinstalling.
- [ ] Home, Learning, Profile, Settings and package pages open as before.

## Content note (live database, 2026-12-25)
Game sets exist for ECE (12 subjects) and Freshman (3 subjects) only. Grade 9-12 and Remedial will show "Coming soon" until sets are added in Admin > Game Sets. That is expected, not a bug.
