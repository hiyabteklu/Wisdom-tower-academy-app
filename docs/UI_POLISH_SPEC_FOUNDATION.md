# UI Polish SPEC: Foundation (read only the section your slice names)

All new code goes in NEW small files first. UNSURE: package path; place beside Color.kt/Type.kt (find with one read). No new dependencies: use only what Compose BOM 2024.09.00 ships. Experimental APIs: use @OptIn only if the slice needs it, and prefer the stable alternative.

## 1. Spacing, radius, surfaces (WisdomDesign.kt)
- Spacing grid 4dp: 4, 8, 12, 16, 24, 32, 48. Screen side padding 16dp (matches Home today). Section gap 24dp. Card inner padding 16dp.
- Radius: 12 (chips, inputs), 16 (cards), 24 (sheets, dialogs), full (pills, avatars). One radius per component type, never mixed.
- Surfaces (Night): page 0xFF060B14, surface1 0xFF0C1424 (cards), surface2 PROPOSED 0xFF121C30 (raised/pressed). Hairline = ink at 8% alpha, 1dp. Replaces WisdomGlassFill + WisdomBorderWhite in new work.
- No shadows in Night. In Day, one soft shadow level only (blur 12dp, alpha 8%) or hairline only.
- Ink: primary text 0xFFF2F6FB (Night), muted = ink 60% alpha. Day inks chosen once in the token file, contrast 4.5:1 minimum.

## 2. Colour roles and Day/Night
- Roles: page, surface1, surface2, hairline, ink, inkMuted, accent (WisdomCyan), onAccent (WisdomDarkOnCyan), highlight (amber, premium only), success/error (muted, used for text and icon only, never big fills).
- ONE page colour per theme shared by system splash, Compose splash, onboarding and app. Day: use the app's Day page colour (ivory 0xFFE9E5DC today) everywhere, since students live in the app. Remove F7F9FC from splash/onboarding in slice P2-F. UNSURE: if the owner prefers F7F9FC, change the app instead; ask once.
- Day system splash is dark today (Android limitation). Fix only if a night-qualified setup is already possible without a new dependency; otherwise log UNSURE.

## 3. Motion tokens (WisdomMotion.kt)
- Durations ms: instant 100, quick 180, standard 280, emphasized 420. Ambient loops 1600-4000.
- Easing: enter = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f) (decelerate). Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f) (accelerate), exits are 30% shorter than enters. Move/fade = CubicBezierEasing(0.2f, 0f, 0f, 1f).
- Springs: press = spring(dampingRatio 0.8f, stiffness StiffnessMedium). settle = spring(0.85f, StiffnessMediumLow). No overshoot on big elements. Small overshoot (0.7f damping) only on icons and badges.
- Stagger helper: delay = min(index, 5) * 40 ms. Items past 5 share the 5th delay.
- Reduce-motion gate: one function `motionOr(spec, instant)`; every token reads the existing `animate` flag so screens never check it themselves.
- wisdomReveal (P1-C): graphicsLayer { alpha, translationY = 12.dp } driven by one Animatable per item started once when first composed; no pointerInput, no layout reads, no re-run on scroll back. If the Home freeze remains, this file is the first suspect: replace per-item reveal by a single group reveal.

## 4. Press feedback + haptics (WisdomHaptics.kt)
- Modifier `wisdomPressable(onClick, haptic = Tick)`: scale to 0.97 with press spring while pressed, back with settle spring, ripple limited to the shape, minimum 48dp target, TalkBack role Button.
- Haptics via LocalHapticFeedback / View.performHapticFeedback. Map: Tick = tab change, toggles, chips. Confirm = purchase success, quiz correct, download done (HapticFeedbackConstants.CONFIRM on API 30+, fallback LongPress-light). Reject = wrong answer, error (REJECT on API 30+, fallback TextHandleMove). Never haptic on scroll, on every list item, or on timers.
- Respect the system haptics setting (View already does). Add an in-app toggle only if Settings already has a section for it; otherwise UNSURE.

## 5. Type scale (Type.kt, P0-D)
- Outfit Black: Display 32/36 (hero, rare). Outfit Bold: Title 22/28. Outfit SemiBold: Section 16/22. Body 15/22 regular. Caption 12/16 muted.
- Tabular numbers for price, percent, score, timer (fontFeatureSettings = "tnum"). Letter-spacing 0 on body, -0.5sp on Display only.
- Ethiopic (Amharic): minimum line-height 1.5x font size, no letter-spacing, check a real string (e.g. "COC ያለ ተጨማሪ ክፍያ") in every card. UNSURE: which font renders Ethiopic on the app; confirm on a device.
- Notes keep Tinos (richtext.css). Do not change notes typography here.

## 6. Primitives (P1-A)
- WisdomButton: primary (accent fill, onAccent text, 52dp tall, radius 16), secondary (surface1 + hairline), text. Press = wisdomPressable. Loading state swaps label for a 20dp spinner with a 180 ms crossfade, width stays fixed. Disabled = 38% alpha, no motion.
- WisdomCard: surface1 + hairline + radius 16, optional onClick via wisdomPressable. NEVER a card inside a card: use a divider or spacing.
- WisdomChip: 32dp, radius full, selected = accent text + accent 12% fill; the selection indicator animates 180 ms.
- Icons: one family, 24dp, 1.75dp stroke feel, ink or accent only.

## 7. Loading, empty, error (P1-B)
- Skeleton: flat surface2 blocks with a single slow alpha pulse (0.5 to 0.9, 1400 ms), NO shimmer sweep, NO gradient. Same shape and size as the real content so nothing jumps.
- Crossfade skeleton to content 180 ms.
- EmptyState: one icon (48dp, muted), one 2-4 word title, one short line, one optional button. EmptyState and ErrorState share the same layout.
- ErrorState: plain reason + Retry. Offline gets its own wording and never looks like a crash.

## 8. Navigation transitions (P2-A to P2-C)
- Bottom bar: indicator = 3dp accent pill that slides between tabs with the settle spring; selected icon fades filled to outlined variant in 180 ms; label fades; Tick haptic on change; re-tap on the current tab scrolls to top. No capsule boxes, no dots, no gradients (matches the 2026-09-25 decision).
- Tab content: fade-through. Old out 90 ms, new in 210 ms with 8dp translationY. No horizontal slide between tabs.
- Push/pop (native screens): shared-axis X, 300 ms, incoming from 30dp right + fade, outgoing 30dp left + fade to 0.6. Back = reverse. Back never plays slower than forward.
- Predictive back: support Android 14 back-gesture preview ONLY if the activity already opts in or androidx.activity is new enough with no dependency change. UNSURE: check once; otherwise skip.

## 9. WebView handoff and overlays (P2-D, P2-E)
- WebView background colour = page colour of the current theme (before first load) so there is never a white flash. UNSURE: where the WebView is created; find with a narrow read, do not open MainActivity.kt.
- Hide the WebView at alpha 0 until the page signals ready (existing loader logic), then fade it in 150 ms. Existing loader rules from ARCHITECTURE stay (circular, no card, debounced).
- Study tool overlays: enter scale 0.96 to 1 + fade, 280 ms enter curve, scrim 0 to 40% alpha; exit 180 ms. Underlying study page stays alive (ARCHITECTURE rule 11). Swipe-down dismiss only if it does not conflict with inner scrolling; otherwise skip.
- Dialogs and sheets: radius 24, scrim 40%, enter 280 / exit 180, buttons use WisdomButton.

## 10. Performance and accessibility proof (P5)
- Lists: stable keys, no state reads inside composition for frame-driven values (use lambdas), animateItem for reorders only, no nested pointerInput on LazyColumn/LazyRow, no animateScrollToItem loops.
- Check with Layout Inspector recomposition counts on Home, Learning, Games. Target: scrolling does not recompose item content.
- Low-end device test (2 GB RAM class). If a screen drops frames, remove the ambient loop first, then the stagger, then the reveal.
- A11y: every tappable 48dp, contentDescription on icon-only controls, focus order top to bottom, 1.3x font does not clip, contrast 4.5:1 body / 3:1 large, reduce-motion leaves content readable.
