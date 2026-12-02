# LAST PLAN (2026-12-02)

Written at the end of a session because the previous agent hit its usage limit. Nothing below has been done yet. Nothing here has been compiled or tested.
Owner order: do all four fixes together, push to `main`, no small slices. Read `AGENTS.md` and `HANDOFF.md` first.

## The owner's words (verbatim)

> Fix this.... The cards too red, and awkward bright colors on these other resources section naturalize them so it matches our color plate
> And its vertical scrolling sometimes freez, especially when I started to swipe horizontal then vertical it stops there, only if I tapped other nearby section I can scroll it up, like on the free space out of the 2 rows etc... Fix this. Also the splash screen sparkles/glowing thing is unnecessary, it makes it look like Ai generated. So avoid it

Context: this follows commit `bc3e2c2` (Home "Other resources" as two stacked rows, snap scrolling, bleed to the screen edge, summary line removed). That commit was applied straight to `ui/home/HomeScreen.kt`. `scripts/patch_home_two_row_snap.py` is therefore obsolete; do not run it (HANDOFF still lists it as PATCH READY, fix that line).

## Fix 1: colours of the Other resources cards (neutral, on the palette)

Problem: every card and section header is tinted with a per-card accent (rose, orange, amber, violet, emerald, sky, purple...), drawn as a gradient fill at 18 to 20 percent plus a 40 percent accent border. Scholarships, Campus Life 01, Study Techniques 03 and 06 are rose, Departments is orange, so the whole block reads red and bright. It does not match the rest of the app, which is the navy / ivory palette with ONE cyan accent (`ui/theme/Color.kt`).

File: `app/src/main/java/com/wisdomtower/academy/ui/home/HomeScreen.kt`.

Do:
- Cards (`ResourceSectionCard`, `UniversityHorizontalCard`): drop the accent gradient and the accent border. Use the same surface as the other Home cards: fill `WisdomCard` (or `WisdomGlassFill`, whichever the OpenCard / other cards use; match them), border `WisdomCardBorderSubtle` 1dp, text `WisdomInk`, secondary text `WisdomMuted`.
- One accent only: `WisdomCyan` for the badge pill text and its tint (about 12 to 14 percent fill, `WisdomCardBorder` outline), the icon chip, the meta text. No other `WisdomAccent*` on these cards.
- Simplest way: in `ResourceSectionCardData` builders and in `OTHER_RESOURCES` set every `accentColor` to `WisdomCyan` (or ignore `accentColor` inside the two card composables and use `WisdomCyan` directly, then delete the unused field values). The Featured star on universities: use `WisdomCyan` or `WisdomMuted`, not amber.
- Section header (`ResourceHorizontalSection`): icon circle and "Explore" pill also use `WisdomCyan` at low alpha, not `guide.accentColor`.
- `OTHER_RESOURCES` must stay a getter (`get() = listOf(...)`), mode aware (see the D3 comment).
- Check BOTH modes: Dark (cards must stay glassy, readable) and Day (ivory E9E5DC page, ivory cards; no dark-on-dark or light-on-light). Keep token reads inside composition/draw (never a top-level `val x = WisdomCyan`).
- Leave the programs grid (`OpenCard`, `openGrid`) and the welcome card alone.

## Fix 2: vertical scroll freezes after a horizontal swipe

Symptom: swipe a row sideways, then try to scroll the page vertically with a finger on that row: the page stops responding. Scrolling works again only after touching another nearby section, or the empty space outside the two rows. So the stuck state is tied to the horizontal `LazyRow` (nested scroll inside the page `LazyColumn`). Root cause is NOT confirmed; find it by reading, then fix. Suspects, most likely first:

1. `bleedPastScreenPadding` custom `layout` hack: the LazyRow is measured 32dp wider than its parent and placed at a negative x, but reports the parent's size. Hit testing and gesture arbitration against the reported bounds can drop touches in the bleed area. Remove the hack. Proper way: give the page `LazyColumn` NO horizontal `contentPadding` (keep vertical), add `Modifier.padding(horizontal = 16.dp)` to every other item (hero, welcome card, `openGrid`, header, section headings), and let the LazyRow be naturally full width with its own `contentPadding(horizontal = 16.dp)`. Cards then still slide to the real screen edge and there is no negative placement.
2. The custom `pointerInput(guide.path) { awaitPointerEventScope { awaitFirstDown(requireUnconsumed = false, pass = Initial) ... } }` on the LazyRow. It runs once and writes state on the first touch. It is only there to stop the auto-nudge; `collectIsDraggedAsState` already does that. Delete the pointerInput.
3. The auto-nudge: a loop of 28 separate `animateScrollBy` calls (18ms each) holding the scroll mutex, started from a `LaunchedEffect`. A touch can land between calls. Replace with ONE `rowState.animateScrollBy(distance, tween(450, easing = FastOutSlowInEasing))` (or remove the nudge entirely, see the note below), once per row per app session, cancelled if the row is touched or dragged (`isDragged`) or the user scrolls the page. Measure the real first column width as now; if it is 0 do nothing.
4. `rememberSnapFlingBehavior(rowState)` on the LazyRow while a fling is running: touching during the snap animation hands the gesture to the row. First fix 1 to 3, then test; if it still freezes, test once with the default fling (`flingBehavior` removed) to confirm whether snapping is involved, and if so use `rememberSnapFlingBehavior(rowState, SnapPosition.Start)` (foundation 1.7 API, Compose BOM 2024.09.00) or `ScrollableDefaults.flingBehavior()` with a manual `animateScrollToItem` on drag end.
5. Per-card `graphicsLayer` press scale + `clickable(indication = null)` + `wisdomCardSource` / `wisdomReveal` / `wisdomHeaderParallax` modifiers on the list: check none of them consumes pointer events or re-measures during scroll.

Note: if the nudge cannot be made fully safe, drop it. A reliable scroll matters more than the hint (the next column already peeks at the right edge, which is the hint).

Acceptance (owner tests on a phone): swipe a row sideways, then immediately swipe vertically starting on that same row, on a card, on the gap between the two cards, and on the free space around the rows: the page always scrolls. Fast flings in both directions. Last column rests flush at the right edge. Tapping a card still opens it.

## Fix 3: remove the splash sparkles and glow

File: `app/src/main/java/com/wisdomtower/academy/LaunchScreen.kt` (`AcademyLaunchScreen`).

Remove:
- the `Canvas` block "Sparks drifting upward" (22 drifting cyan dots) and the `drift` infinite animation;
- the radial cyan halo behind the logo (`drawBehind { ... radialGradient ... }`) and the `glow` infinite animation.

Keep: `BrandSplashLoader(size = 140.dp)` centred, the rotating tagline, the one-line status + percent + thin progress bar + stage text, the appear fade/scale of the logo (plain, no glow). Keep the function signature exactly (`modifier, statusLabel, progress, stageText`), the dark/day background colours and the touch-blocking `pointerInput`. Then delete the imports that become unused (`Canvas`, `drawBehind`, `Offset`, `PI`, `sin`, `LinearEasing`, `RepeatMode`/`infiniteRepeatable` only if no longer used; `fallbackRamp` still needs the infinite transition). Do not touch `BrandSplashLoader.kt`.

Also look at `OnboardingV2.kt` for the same kind of decoration (glow halos, drifting dots). If found, tell the owner; remove only if it is the same effect.
Acceptance: splash is a clean logo loader, tagline and progress, no particles, no halo.

## Fix 4: housekeeping (same push)

- `HANDOFF.md`: replace the stale PATCH READY line (home two-row patch is applied directly, commit `bc3e2c2`), and state that this plan was executed or is pending.
- Mention in HANDOFF that none of this has been compiled; the first Gradle build is the real test. If it fails, read the compiler error first; files to suspect: `HomeScreen.kt`, `LaunchScreen.kt`, `OnboardingV2.kt`.

## Do not

- No new dependency, no change to navigation, data, or the programs grid.
- No new colours: use only `ui/theme/Color.kt` tokens.
- Do not run `scripts/patch_home_two_row_snap.py`.
- Do not split into slices; one push to `main` (owner's rule: everything at once).
