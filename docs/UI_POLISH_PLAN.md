# UI/UX Polish Plan: the "luxury pass" (owner order 2026-12-11)

The app is functional and loved by students. This update changes NOTHING about features, content, access, payments or data. It only raises the FEEL: design, motion, transitions, haptics, detail. Target = the finish of premium apps: calm, precise, fast, consistent. NOT more effects.

Do ONE slice per session. Commit and push after each slice. Follow AGENTS.md quota rules (read only what the slice names).

Specs (read only the section a slice names):
- docs/UI_POLISH_SPEC_FOUNDATION.md : tokens, motion, primitives, navigation, performance, accessibility
- docs/UI_POLISH_SPEC_SCREENS.md : per-screen specs, micro-details, web-layer handoff

## What exists (from HANDOFF + ARCHITECTURE, 2026-12-11; do not re-read to plan)
- Native Android, Kotlin + Compose (BOM 2024.09.00) beside a WebView shell. Books, notes, flashcards, exams, banks, AI tutor and checkout mostly render in the WebView from the website repo (hiyabteklu/Wisdom-tower-academy). So polish has TWO layers: native (this repo) and web (other repo, see SCREENS spec section W).
- Existing names: WisdomCyan, WisdomGlassFill, WisdomBorderWhite, WisdomDarkOnCyan, wisdomReveal, wisdomHeaderParallax, AppThemeMode.isDark, the `animate` reduce-motion flag. Fonts: Outfit (headlines), Tinos (notes). Night bg 0xFF060B14, card surface 0xFF0C1424, accent 0xFF22E0FF.
- Known problems to fix on the way: AI-generated look (rainbow accents, glass cards, dense labels, marketing text); Home scroll freeze (suspects left in HANDOFF: wisdomReveal / wisdomHeaderParallax on list items); Day colour mismatch (splash/onboarding F7F9FC vs app ivory E9E5DC); Day mode shows a dark system splash first.
- UNSURE: exact package paths of Color.kt, Type.kt, StructuralNav.kt and where the tab host lives. Find them with ONE small read, then write the path in the slice log.

## The 12 luxury rules (every slice obeys these)
1. One accent: WisdomCyan. One amber highlight per screen max, reserved for premium/paid. No violet, rose, emerald, sky rainbow.
2. Flat surfaces in 3 tonal steps + 1dp hairline border. No gradients on UI, no glow, no neon shadows, no glass cards, no cards inside cards.
3. Motion only moves transform and alpha (graphicsLayer lambdas). Never animate layout size/padding on lists.
4. Every motion uses the shared tokens (WisdomMotion). No ad-hoc tween(…) numbers in screens.
5. Interactions respond in under 100 ms (press scale + haptic). Transitions 180-420 ms. Nothing blocks input while animating.
6. At most ONE looping ambient animation per screen. Most screens have none.
7. Stagger entrances by 40 ms, only the first 6 items, then the rest appear together.
8. No blur / RenderEffect on scrolling content (low-end phones).
9. Same radius, spacing and type scale everywhere (4dp grid).
10. Words: short, plain. No body paragraphs where a label or icon does the job.
11. Day and Night are equally finished. Check both for every slice.
12. Reduce-motion (`animate` false) = no movement, only instant or short fades. Never skip content.

## Slices (tick when pushed; CI green required before the next phase)
### Phase 0: foundation (new files only, nothing can break)
- [ ] P0-A WisdomDesign.kt: spacing, radius, surface and hairline tokens, Day/Night colour roles (SPEC-FOUNDATION 1-2)
- [ ] P0-B WisdomMotion.kt: durations, easings, springs, stagger helper, reduce-motion gate (SPEC-FOUNDATION 3)
- [ ] P0-C WisdomHaptics.kt + WisdomPressable modifier (press scale + haptic) (SPEC-FOUNDATION 4)
- [ ] P0-D Type scale: Outfit hierarchy, tabular numbers, Ethiopic (Amharic) line-height check (SPEC-FOUNDATION 5)
### Phase 1: primitives
- [ ] P1-A WisdomButton (primary/secondary/text), WisdomCard, WisdomChip (SPEC-FOUNDATION 6)
- [ ] P1-B Skeleton, EmptyState, ErrorState, InlineLoader (SPEC-FOUNDATION 7)
- [ ] P1-C Rewrite wisdomReveal to the token stagger (cap 6, transform+alpha only). Do NOT touch wisdomHeaderParallax yet. (SPEC-FOUNDATION 3)
### Phase 2: navigation and transitions
- [ ] P2-A Bottom bar in StructuralNav.kt: sliding indicator, icon fill morph, haptic tick (SPEC-FOUNDATION 8)
- [ ] P2-B Tab content fade-through. If the tab host is in MainActivity.kt: NEVER open it, use a patch script with an anchor string (docs/EDITING_LARGE_FILES.md) (SPEC-FOUNDATION 8)
- [ ] P2-C Native screen push/pop (shared-axis X, 300 ms) (SPEC-FOUNDATION 8)
- [ ] P2-D WebView handoff: WebView background = app surface (no white flash), fade in when ready, loader crossfade (SPEC-FOUNDATION 9)
- [ ] P2-E Study tool overlays (AI Tutor, Calculator, Notebook, Timer, Planner): scale+fade in, scrim, clean exit (SPEC-FOUNDATION 9)
- [ ] P2-F Day/Night colour unification: splash, onboarding and app share ONE page colour per theme (SPEC-FOUNDATION 2)
### Phase 3: screens (one per slice)
- [ ] P3-A Home  - [ ] P3-B Packages + PaidPurchaseScreen  - [ ] P3-C Learning hub
- [ ] P3-D Account + Settings  - [ ] P3-E Games (LevelPicker, GameHub, Match, Defense)
- [ ] P3-F Cover Page Generator  - [ ] P3-G Notebook  - [ ] P3-H Sign in / Sign up
- [ ] P3-I Dialogs, hamburger menu, bottom sheets, toasts
(each: SPEC-SCREENS section with the same id)
### Phase 4: micro-details (SPEC-SCREENS section M)
- [ ] P4-A Haptics map  - [ ] P4-B Count-ups and success moments  - [ ] P4-C Pull-to-refresh and scroll edges
- [ ] P4-D Icon audit (one family, one stroke weight)  - [ ] P4-E Adaptive/themed app icon + system splash polish
### Phase 5: proof (SPEC-FOUNDATION 10)
- [ ] P5-A Performance pass on a low-end phone  - [ ] P5-B Accessibility pass (TalkBack, 1.3x font, 48dp targets, contrast)
### Web layer (other repo) : hand over SPEC-SCREENS section W after P3-C is done.

## Slice log format (write in HANDOFF.md, 3 lines)
done: <slice id, files> / next: <slice id> / blocked: <UNSURE items>. Never write "tested" without a device or CI result.

## Do not
Do not touch payments logic, access rules, Supabase, Year 3, releases, .env*, or add dependencies. No behaviour changes: if a polish idea needs one, write it under UNSURE: and skip it. Keep every public composable signature unless the slice says otherwise. Never open MainActivity.kt (275 KB).

## Done when (the luxury test, whole app)
1. Cold start to first interactive screen has no white or colour flash in Day or Night.
2. Every tap target gives press feedback + haptic in under 100 ms.
3. No screen uses more than one accent + one highlight.
4. Every screen change, sheet and overlay has an entrance and an exit that match.
5. Lists scroll at full frame rate on a low-end phone, with no freeze.
6. Loading shows skeletons, never a blank frame or a bare spinner on a full page.
7. Empty and error states are designed, short and helpful.
8. Numbers (prices, percent, scores) use tabular figures and count up once.
9. Amharic and English text both sit cleanly in every card.
10. Reduce-motion, 1.3x font and TalkBack pass.
