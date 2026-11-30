# PLAN 2026-11-30: "Other resources" edge to edge redesign

Owner request: the Other resources screen wastes horizontal space. Text sits in a thin column between two sets of vertical borders. Make it edge to edge, free to the left and right, with better design and animation. Same level as the rest of the app.

Scope: ONE file, `app/src/main/java/com/wisdomtower/academy/ui/guides/GuidesScreen.kt` (about 112 KB). Look and motion only. No text changes, no data changes, no new dependencies.

STATUS: plan only. Nothing here is written or compiled. The first branch build is the real test. Write UNSURE: in the log for anything not verified.

## Rules for the implementer (from AGENTS.md)
- Do ONE slice at a time. Commit and push after EACH slice. Put the app change on a branch and open a pull request. Not on main.
- The file is over 10 KB: do not resend it. Use a patch script (docs/EDITING_LARGE_FILES.md), same style as scripts/apply_u4_scholarship_article.py.
- Never open MainActivity.kt. Do not touch Year 3, payments, access rules, Supabase policies, releases, .env*.
- Wording of every guide text stays exactly as it is. Only layout, colors, shapes and motion change.
- If budget may run out, write 3 lines in HANDOFF.md: done / next / blocked.

## What is wrong (measured in the code)
Text is wrapped in three padded layers:
1. `GuidesScreen` LazyColumn: `contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)`
2. `WisdomModernCard` (used by `GuideCard`, `UniversityDetailCard`, `DepartmentDetailCard`, `SuccessStoryCardItem`, `ScholarshipCardItem`): own border, plus `Column(Modifier.padding(20.dp))`
3. `InfoBox` (and `AccordionCard`): own clip, background, border, plus `padding(18.dp)` (accordion body 18.dp)

Total: text starts 54.dp from each screen edge. On a 390 dp phone the reading column is about 280 dp (72 percent). The two sets of vertical lines in the screenshot are the card border (layer 2) and the InfoBox border (layer 3). Seen in: University card, "More", "Campus Geography & Setup".

Same stack elsewhere: `GuideCard` > `AccordionCard` (Study Techniques habits, Campus Life), `GuideCard` > `InfoBox` (Study technique steps).

## Design rules
- Text column target: at least 88 percent of screen width on a 390 dp phone (side space 20 dp or less on each side, counting every border and padding).
- Maximum ONE container level around any text. No border inside a border.
- Long reading text (open card details, guide sections) is flat: separated by spacing, a 1 dp hairline (`WisdomInk.copy(alpha = 0.08f)`) and an accent line, not by boxes.
- Collapsed list cards (universities, departments, stories, scholarships) may stay cards, with a 12 dp side margin instead of 16 dp plus the extra layers.
- Dark and light mode both. Text sits on `AtmosphereBackground` or `WisdomGlassFill`. Check contrast of `GuideBodyColor` and `GuideSoftColor` on the background after borders are gone.
- Wide screens: content max width 640.dp, centered. Phones stay edge to edge.

## Slice 1: padding and nesting (biggest gain, lowest risk)
1. Add near the tokens: `private val GuideSide = 16.dp` and `private val GuideTextSide = 20.dp`, and a helper `private fun Modifier.guideInset() = this.padding(horizontal = GuideSide)`.
2. `GuidesScreen`: change the LazyColumn to `contentPadding = PaddingValues(vertical = 16.dp)`. Apply `guideInset()` to: the `top_nav` Row, the `GuideTabRow` (use `contentPadding` on its scroll Row or start/end spacers so the pills can scroll under the edge), and to these inside the sections: `GuideHeaderCard`, `BadgeRow` (use `LazyRow contentPadding`), `GuideSearchField`, the filter-chip LazyRows (use `contentPadding`), `FactBadge`, `EmptyNoteCard`, `FreeResourcesStateCard`, `TipHeader`.
3. `GuideCard`: stop using a bordered rounded `WisdomModernCard`. New look: full width, no corner radius, background `accent.copy(alpha = 0.06f)` (or `WisdomGlassFill` when accent is null), 1 dp hairline on top and bottom, `Column(Modifier.padding(horizontal = GuideTextSide, vertical = 20.dp))`. Keep the same `content` slot so no caller changes.
4. `InfoBox`: remove clip, background and border. New look: a Column with the same title row (IconTile + title in accent), then the content. Separate it from the previous block with a 1 dp hairline and 4 dp extra top spacing. No horizontal padding of its own. Optional: a 2 dp accent line under the title row that fades out to the right (`Brush.horizontalGradient`).
5. `AccordionCard`: remove the 26 dp rounded border and fill. Keep the row (icon, title, chevron) and the spring expand. Give it a hairline divider between items. Body padding start = 0 (text lines up with the title column, not indented 18 dp). When open, show the accent only as a 3 dp line on the left of the open item that animates in with the existing `edge` animation.
6. `UniversityDetailCard`, `DepartmentDetailCard`: card side margin 12 dp (`Modifier.padding(horizontal = 12.dp)` on the WisdomModernCard), inner `padding(16.dp)`. The expanded details inside use the new flat `InfoBox`.
7. `TipSectionCard`, `SchArticleCard`, `GuideHeaderCard`, `InfoBox` quote boxes, `StoryCover`: keep as cards for now, side margin 12 dp, inner padding 18 dp. Revisit in slice 4.

Acceptance: on a 390 dp phone, University > More > "Campus Geography & Setup": text left edge at 29 dp or less, text width about 330 dp or more. No inner vertical border lines. Animations still work (expand, Reveal, press-in, sliding tab pill). Build passes.

## Slice 2: card grows into the page (container transform)
Applies to `UniversityDetailCard` and `DepartmentDetailCard`.
- Animate the card side margin from 12.dp (collapsed) to 0.dp (expanded) with `animateDpAsState` and the existing spring (`dampingRatio = 0.85f`, `stiffness = 300f`).
- Animate the corner radius from 28.dp to 0.dp the same way, and the side border alpha to 0 when expanded (keep top and bottom hairline).
- Expanded inner horizontal padding becomes `GuideTextSide` (20 dp).
- Keep the layout rule from the file header: details grow DOWNWARD from the "More" button, and the second "Show less" at the end stays.
- On expand, scroll the card header to the top of the viewport with `listState.animateScrollToItem` only if the card header would be off screen. Do not fight the user's scroll.
- DEFAULT DECISION (owner did not answer yet): the card expands in place into a full-width section. The other option, opening as its own full screen with a back button, is NOT part of this slice. Ask the owner before building it.

Acceptance: opening a card has no jump, the margin and corners glide, collapsing reverses it.

## Slice 3: navigation and polish motion
- Pin the tab row while scrolling: move `GuideTabRow` to a `stickyHeader` with a solid or blurred background. Keep the sliding pill. Keep `LaunchedEffect(activeSlug)` scroll behaviour.
- Reading progress: a 2 dp line under the top bar, fill = scroll fraction from `listState` (`firstVisibleItemIndex` and `firstVisibleItemScrollOffset`), color = the active tab accent (`indColor`).
- University hero: in the expanded card, show the logo (see `UniversityLogos.kt`, do not change that file) large with a gradient that fades into the background at the edges.
- Section chips inside an open card ("Campus", "Climate", "Fit", "Tips"): a horizontal chip row at the top of the details. Tapping scrolls to that section (store each section's y with `onGloballyPositioned`, scroll with `animateScrollBy`). Only show chips for sections that exist.
- Reduce motion: if the system animation scale is 0, skip `Reveal` delays and the infinite `TipHeader` glow.

## Slice 4: remaining pieces
- Tip landing and scholarship article cards (`TipSectionCard`, `SchArticleCard`): flatten to full-width sections with the big faded number, accent line, hairlines. Same text width target.
- `SuccessStoryCardItem`: cover photo full width, no side margin, no corner radius on the side; body text 20 dp side padding.
- `ScholarshipCardItem`: same card rule as slice 1 item 6.
- Cap content at 640.dp and center it (`Modifier.widthIn(max = 640.dp)` on a wrapper in `GuidesScreen`).

## Do not do
- Do not rewrite or reflow any text, labels, or data.
- Do not change `GuidesData.kt`, `FreeResourcesLive.kt`, `UniversityLogos.kt`, theme files, or navigation.
- Do not add libraries.
- Do not make a release, bump versionCode, or edit docs/RELEASES.md. The owner does releases.

## Checks before each push
- Compiles on the branch build. If not built, say NOT BUILT in the commit message.
- Look at: University card collapsed and expanded, Departments card, Study Techniques (accordion habits), Campus Life, Scholarships, Success Stories. Dark and light.
- Log in docs (3 lines) what was done and what is UNSURE.
