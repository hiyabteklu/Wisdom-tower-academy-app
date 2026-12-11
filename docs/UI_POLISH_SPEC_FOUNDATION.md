# UI Polish SPEC: Foundation (read only the section your slice names)

All new code goes in NEW small files first. UNSURE: package path; place beside Color.kt/Type.kt (find with one read). No new dependencies: use only what Compose BOM 2024.09.00 ships. Sizes below are at Classic scale (k = 1); UiScale (SPEC-DENSITY 3) scales them together.

## 1. Glass, spacing, radius (WisdomDesign.kt)
- ONE helper `WisdomGlass(shape, level)` wraps the EXISTING WisdomGlassFill + WisdomBorderWhite (1dp) and returns the modifier/surface. Do not invent new fill colours; read the existing values once and centralise them. UNSURE: whether the current glass is real blur or a translucent fill; keep whichever it is.
- Levels: Glass1 = cards, tiles, panels (today's look). Glass2 = raised/pressed/selected (Glass1 + a little more fill alpha, or the cyan outline when selected).
- Must look right over the solid Night/Day page AND over the Transparent-mode background image: translucent fills only, never opaque in new code.
- Spacing grid 4dp: 4, 8, 12, 16, 24, 32. Geometry (card shape, gaps, side margin, radius) comes from fractions of width: SPEC-DENSITY 4. Other radii: 12 chips/inputs, 24 sheets/dialogs, full for pills.
- Ink: primary text and muted (60% alpha) from existing theme; contrast 4.5:1 minimum in Day, Night and Transparent.

## 2. Colour roles and themes
- Roles: page, glass1, glass2, hairline (WisdomBorderWhite), ink, inkMuted, accent (WisdomCyan), onAccent (WisdomDarkOnCyan), highlight (amber, premium only), success/error (text and icon only).
- Three themes: Night, Day, Transparent. Every primitive is verified in all three.
- ONE page colour per theme shared by system splash, Compose splash, onboarding and app. Day: use the app's Day page colour (ivory 0xFFE9E5DC) everywhere; remove F7F9FC from splash/onboarding in slice P2-F. UNSURE: if the owner prefers F7F9FC, change the app instead; ask once.
- Day system splash is dark today (Android limitation). Fix only if a night-qualified setup already works without a new dependency; otherwise log UNSURE.

## 3. Motion tokens (WisdomMotion.kt)
- Durations ms: instant 100, quick 180, standard 280, emphasized 420. Ambient loops 1600-4000.
- Easing: enter = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f). Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f), 30% shorter than enters. Move/fade = CubicBezierEasing(0.2f, 0f, 0f, 1f).
- Springs: press = spring(0.8f, StiffnessMedium). settle = spring(0.85f, StiffnessMediumLow). No overshoot on big elements; small overshoot (0.7f) only on icons and badges.
- Stagger: delay = min(index, 5) * 40 ms.
- Reduce-motion gate: one function `motionOr(spec, instant)` reading the existing `animate` flag; screens never check it themselves.
- wisdomReveal (P1-C): graphicsLayer { alpha, translationY = 12.dp } from one Animatable per item, started once on first composition; no pointerInput, no layout reads, no re-run on scroll back. If the Home freeze remains, replace per-item reveal by one group reveal.

## 4. Press feedback + haptics (WisdomHaptics.kt)
- Modifier `wisdomPressable(onClick, haptic = Tick)`: scale 0.97 on press (press spring), back with settle spring, ripple clipped to the shape, hit area at least 44dp physical (use unscaled(), SPEC-DENSITY 3), role Button.
- Haptic map: Tick = tab change, toggles, chips. Confirm = purchase success, correct answer, download done (CONFIRM on API 30+, fallback LongPress-light). Reject = wrong answer, error (REJECT on API 30+, fallback TextHandleMove). Never on scroll, on every list item or on timers.

## 5. Type scale (Type.kt, P0-D)
- Outfit Black Display 32/36 (rare). Outfit Bold Title 22/28. Outfit SemiBold Section 16/22. Body 15/22. Caption 12/16 muted, floor 11sp physical.
- Tabular numbers for price, percent, score, timer (fontFeatureSettings tnum).
- Ethiopic (Amharic): line-height at least 1.5x, no letter-spacing; test a real Amharic string in every card. UNSURE: which font renders Ethiopic; confirm on a device.
- Notes keep Tinos (richtext.css). Not touched here.

## 6. Primitives (P1-A) all built on WisdomGlass
- WisdomButton: primary (accent fill, onAccent text), glass (Glass1 + cyan outline, like Open today), text. Press = wisdomPressable. Loading = label swaps to a 20dp spinner, 180 ms crossfade, width fixed. Disabled = 38% alpha.
- WisdomCard: Glass1 + radius from geometry; optional onClick via wisdomPressable.
- WisdomChip: 32dp, full radius, selected = accent text + accent 12% fill, indicator animates 180 ms.
- Icons: one family, 24dp, accent or ink only.

## 7. Loading, empty, error (P1-B)
- Skeleton: Glass1 blocks with one slow alpha pulse (0.5 to 0.9, 1400 ms), no shimmer sweep. Same shape and size as the real content. Crossfade to content 180 ms.
- EmptyState: one icon 48dp muted, 2-4 word title, one short line, optional button. ErrorState: plain reason + Retry; offline has its own wording.

## 8. Navigation transitions (P2-A to P2-C)
- Bottom bar: the selected cyan-outlined pill slides between tabs with the settle spring; its label fades in/out; icon fills in 180 ms; Tick haptic; re-tap scrolls to top. Keep the pill and the label (signature).
- Tab content: fade-through. Old out 90 ms, new in 210 ms with 8dp translationY. No horizontal slide between tabs.
- Push/pop: shared-axis X, 300 ms, incoming from 30dp right + fade, outgoing 30dp left + fade to 0.6. Back never slower than forward.
- Predictive back: only if the activity already opts in or androidx.activity is new enough with no dependency change. UNSURE; otherwise skip.

## 9. WebView handoff and overlays (P2-D, P2-E)
- WebView background = page colour of the current theme before first load: no white flash. UNSURE where the WebView is created; narrow read, never open MainActivity.kt.
- Keep the WebView at alpha 0 until the page is ready (existing loader logic), then fade in 150 ms. Existing loader rules from ARCHITECTURE stay.
- Study tool overlays: enter scale 0.96 to 1 + fade, 280 ms, scrim 0 to 40% alpha; exit 180 ms. The page underneath stays alive (ARCHITECTURE rule 11). Swipe-down dismiss only if it does not fight inner scrolling.
- Dialogs and sheets: Glass1, radius 24, scrim 40%, enter 280 / exit 180.

## 10. Performance and accessibility proof (P5)
- Lists: stable keys, frame-driven values read in lambdas (not composition), animateItem for reorders only, no nested pointerInput on LazyColumn/LazyRow, no animateScrollToItem loops.
- Layout Inspector recomposition counts on Home, Learning, Games: scrolling must not recompose item content.
- Low-end test (2 GB RAM class). If a screen drops frames remove, in order: ambient loop, stagger, reveal, then any blur.
- A11y: tappable 44dp physical, contentDescription on icon-only controls, 1.3x system font does not clip, contrast 4.5:1 body / 3:1 large, reduce-motion leaves content readable.
