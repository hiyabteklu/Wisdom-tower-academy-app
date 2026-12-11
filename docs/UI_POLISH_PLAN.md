# UI/UX Polish Plan: the luxury pass (owner order 2026-12-11, revised the same day after the owner's screenshots)

The app is functional and loved by students. This update changes NOTHING about features, content, access, payments or data. It raises the FEEL: motion, animation, transitions, consistency and a balanced compact layout. It does NOT remove the design students love.

Do ONE slice per session. Commit and push after each slice. Follow AGENTS.md quota rules (read only what the slice names).

## Protect (signature look: polish adds to it, never removes it)
- Glass / transparent surfaces (WisdomGlassFill + WisdomBorderWhite) and the Transparent theme mode with its background image.
- Rounded cards; the brushed-metal code thumbnails with neon titles and the brass WISDOM TOWER strip; the cyan accent; the pill bottom bar with the cyan-outlined selected tab + label.
- Day, Night and Transparent are three finished themes. Check every slice in all three.

## The look the owner wants as the DEFAULT
The owner's phone has an OS mini mode (smaller display size). Under it the app looked much better: near-square cards (banner + label + button all inside), compact bars, wide short study-tool tiles, better use of space. That look becomes the default for everyone. Measured numbers and the build steps: docs/UI_POLISH_SPEC_DENSITY.md. One correction asked by the owner: slightly MORE gap between cards than mini mode had.

Specs (read only the section a slice names):
- docs/UI_POLISH_SPEC_DENSITY.md : compact density + card geometry (Phase D)
- docs/UI_POLISH_SPEC_FOUNDATION.md : glass helper, tokens, motion, primitives, navigation, performance
- docs/UI_POLISH_SPEC_SCREENS.md : per-screen specs, micro-details, web-layer handoff

## What exists (from HANDOFF + ARCHITECTURE + owner screenshots, 2026-12-11; do not re-read to plan)
- Native Android, Kotlin + Compose (BOM 2024.09.00) beside a WebView shell. Books, notes, flashcards, exams, banks, AI tutor and checkout mostly render in the WebView from the website repo (hiyabteklu/Wisdom-tower-academy). Polish has two layers: native (this repo) and web (other repo, SCREENS section W).
- Existing names: WisdomCyan, WisdomGlassFill, WisdomBorderWhite, WisdomDarkOnCyan, wisdomReveal, wisdomHeaderParallax, AppThemeMode.isDark, the `animate` reduce-motion flag. Fonts: Outfit (headlines), Tinos (notes).
- Known problems: Home scroll freeze (suspects in HANDOFF: wisdomReveal / wisdomHeaderParallax on list items); inconsistent grid gaps (Home vs Learning, horizontal vs vertical); title truncated in the top bar (Wisdom Tower A...) at normal size; Day colour mismatch (splash F7F9FC vs app ivory E9E5DC); Day mode shows a dark system splash first.
- UNSURE: exact package paths of Color.kt, Type.kt, StructuralNav.kt, the shared course-card composable, and where the tab host lives. Find them with ONE small read, then write the path in the slice log.

## The 12 rules (every slice obeys these)
1. Protect the signature look above. Polish adds motion and consistency; it never strips glass, transparency, rounded corners or the cyan accent.
2. Cyan is the UI accent. Thumbnails keep their neon titles. Amber only for premium/paid highlights. The strict one-accent / no-gradient / flat rules of docs/SPLASH_ONBOARDING_PLAN.md apply ONLY to splash and onboarding.
3. Glass is defined ONCE: a single `WisdomGlass` helper (existing fill + border + radius, SPEC-FOUNDATION 1). Every card, tile, sheet and skeleton uses it. It must look right over solid colours AND over the Transparent-mode background image (use alpha, never opaque fills in new code).
4. Blur: keep whatever exists. Do not add new blur layers on scrolling lists. On low-end phones fall back to plain translucent fill.
5. Motion only moves transform and alpha (graphicsLayer lambdas). Never animate layout size/padding on lists. Every motion uses the WisdomMotion tokens, no ad-hoc tween numbers.
6. Press feedback + haptic under 100 ms on every tappable. Transitions 180-420 ms. Nothing blocks input while animating.
7. At most ONE looping ambient animation per screen.
8. Stagger entrances 40 ms, first 6 items only.
9. One geometry: card proportions, gaps and radius come from fractions of screen width (SPEC-DENSITY), never per-screen numbers.
10. Words short and plain; no body paragraphs where a label or icon works.
11. Never truncate a nav label, tool label or top-bar title at the default scale.
12. Reduce-motion (`animate` false) = no movement, only instant or short fades. Never hide content.

## Slices (tick when pushed; CI green before the next phase)
### Phase D: compact density + geometry (owner priority, biggest visible win)
- [ ] D1 UiScale: root density multiplier + Settings selector (Mini / Compact / Classic) (SPEC-DENSITY 3)
- [ ] D2 Card geometry token + one shared course/package card (SPEC-DENSITY 4)
- [ ] D3 Study Tools panel: 4 x 2 wide tiles, full labels (SPEC-DENSITY 5)
- [ ] D4 Top bar + bottom bar compact, full title shown (SPEC-DENSITY 6)
- [ ] D5 Home hero card compact (SPEC-DENSITY 7)
- [ ] D6 Apply the card geometry to Learning, Packages, Games and any other card grid; one gap everywhere (SPEC-DENSITY 8)
### Phase 0: foundation (new files only, nothing can break)
- [ ] P0-A WisdomGlass helper + colour roles for Night/Day/Transparent (SPEC-FOUNDATION 1-2)
- [ ] P0-B WisdomMotion.kt: durations, easings, springs, stagger, reduce-motion gate (SPEC-FOUNDATION 3)
- [ ] P0-C WisdomHaptics.kt + wisdomPressable modifier (SPEC-FOUNDATION 4)
- [ ] P0-D Type hierarchy, tabular numbers, Ethiopic (Amharic) line-height check (SPEC-FOUNDATION 5)
### Phase 1: primitives
- [ ] P1-A WisdomButton, WisdomCard, WisdomChip on top of WisdomGlass (SPEC-FOUNDATION 6)
- [ ] P1-B Glass skeleton, EmptyState, ErrorState (SPEC-FOUNDATION 7)
- [ ] P1-C Rewrite wisdomReveal to the token stagger. Do NOT touch wisdomHeaderParallax yet (SPEC-FOUNDATION 3)
### Phase 2: navigation and transitions
- [ ] P2-A Bottom bar: sliding selected pill, icon morph, haptic tick (SPEC-FOUNDATION 8)
- [ ] P2-B Tab content fade-through. If the tab host is in MainActivity.kt: NEVER open it, use a patch script with an anchor string (docs/EDITING_LARGE_FILES.md)
- [ ] P2-C Native screen push/pop (shared-axis X, 300 ms)
- [ ] P2-D WebView handoff: no white flash, fade in when ready (SPEC-FOUNDATION 9)
- [ ] P2-E Study tool overlays (AI Tutor, Calculator, Notebook, Timer, Planner): scale+fade in, scrim, clean exit
- [ ] P2-F Page colour unification: splash, onboarding and app share ONE page colour per theme
### Phase 3: screens (one per slice, SPEC-SCREENS section with the same id)
- [ ] P3-A Home  - [ ] P3-B Packages + PaidPurchaseScreen  - [ ] P3-C Learning hub
- [ ] P3-D Account + Settings  - [ ] P3-E Games  - [ ] P3-F Cover Page Generator
- [ ] P3-G Notebook  - [ ] P3-H Sign in / Sign up  - [ ] P3-I Dialogs, menu, sheets, toasts
### Phase 4: micro-details (SPEC-SCREENS section M)
- [ ] P4-A Haptics map  - [ ] P4-B Count-ups, success moments  - [ ] P4-C Pull-to-refresh, scroll edges
- [ ] P4-D Icon audit  - [ ] P4-E Adaptive/themed app icon + system splash
### Phase 5: proof (SPEC-FOUNDATION 10)
- [ ] P5-A Performance pass on a low-end phone  - [ ] P5-B Accessibility pass
### Web layer (other repo): hand over SPEC-SCREENS section W after P3-C.

## Slice log (HANDOFF.md, 3 lines)
done: <slice id, files> / next: <slice id> / blocked: <UNSURE items>. Never write tested without a device or CI result.

## Do not
Do not touch payments logic, access rules, Supabase, Year 3 locks, releases, .env*, or add dependencies. No behaviour changes: if a polish idea needs one, log it under UNSURE: and skip it. Keep public composable signatures unless the slice says otherwise. Never open MainActivity.kt (275 KB).

## Done when (whole app)
1. Home and Learning card grids are near-square, equal gaps, same on every screen.
2. No white or colour flash at start in Day, Night or Transparent.
3. Every tap gives press feedback + haptic under 100 ms.
4. Glass and transparency look the same quality on every screen and theme.
5. Every screen change, sheet and overlay has a matching entrance and exit.
6. Lists scroll at full frame rate on a low-end phone, no freeze.
7. Loading shows glass skeletons, never a blank frame.
8. Empty and error states are designed, short, helpful.
9. Numbers use tabular figures and count up once.
10. Amharic and English both sit cleanly in every card; no truncated labels.
11. Reduce-motion, large font and TalkBack pass.
