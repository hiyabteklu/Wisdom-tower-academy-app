# UI Polish SPEC: Screens, micro-details, web layer (read only the section your slice names)

Every screen slice: keep behaviour and data exactly as is. Change look consistency and motion only. Use SPEC-DENSITY geometry, WisdomGlass and the Foundation tokens (Phases D and 0-1 first). Check Day, Night and Transparent. Do not invent course names, prices or numbers; copy what the screen shows.

## P3-A Home (HomeScreen.kt)
- Order: hero card (SPEC-DENSITY 7) > Study Tools panel (4 x 2, SPEC-DENSITY 5) > Curriculum header + course card grid (SPEC-DENSITY 4).
- Entrance: hero slides up 12dp + fades (280); tool tiles and the first 6 cards stagger 40 ms; nothing animates again on scroll back.
- Section header row: Section type style + glass pill button All Courses (n) with arrow; the arrow nudges 4dp on press.
- Scroll: top bar gains its hairline only after 8dp of scroll (120 ms). No header parallax on list items.
- Remove or prove on device any auto-nudge/settle effect on horizontal rows (freeze suspects in HANDOFF). A row that moves by itself reads as cheap; allow one 280 ms hint, first time ever.

## P3-B Packages + PaidPurchaseScreen
- Package cards use the shared card (SPEC-DENSITY 4). Price in tabular numbers. Premium packages get the amber highlight on ONE element (price or small badge), not the whole card.
- What you get list: icon + short line, 40 ms stagger (first 6), check icons fade/draw in.
- Primary button pinned at the bottom with safe-area padding, Tick haptic, in-button loading (no full-screen spinner).
- Success moment after payment (existing flow): 420 ms check draw, Confirm haptic, short line. No confetti.
- Locked-game gate (S5) opens this screen with the standard push transition.

## P3-C Learning hub
- Study Tools + Curriculum as Home. Package > semester > subject navigation uses shared-axis X push. Subject grid uses the shared card (screenshot: Semester 1 . Year 3 header, 2 columns, lone last card left-aligned).
- Chapter rows: number (tabular) + title + 2dp progress line (accent on hairline). Resource tiles share one icon family and size.
- Glass skeleton cards while loading; EmptyState for a chapter with no resources.

## P3-D Account + Settings
- Account: avatar (initials, accent on Glass2) > name > package chips > grouped rows (icon, label, chevron), groups 24dp apart, row height 7% W.
- Settings: Display size control (D1) at the top of Appearance next to the Day / Night / Transparent theme choice. Switches animate the thumb with the settle spring + Tick haptic. Theme change cross-fades the app 280 ms instead of flipping. UNSURE: whether a theme change recomposes the WebView; do not touch that.

## P3-E Games (LevelPickerScreen.kt, GameHubScreen.kt, GameTabScreen.kt)
- Level cards: glass, selected = cyan outline + Glass2, selection moves 180 ms. Play button stays pinned (2026-12-02 fix), glass cyan button.
- Match: keep the approved flip (Oct 22). Polish: flip 320 ms with cameraDistance 12 * density; matched pair pulses once and fades to Glass2; wrong pair shakes 6dp x2 (180 ms) + Reject haptic.
- Wisdom Defense: keep W5 power-ups (approved). HUD uses Section/Caption styles; score and damage numbers tabular; power-up use = 180 ms scale pop + Tick.
- Result screen: score counts up once (700 ms), best marked with the amber highlight, Replay primary + Back text button.

## P3-F Cover Page Generator
- Remove the top header tag; Clear and Download PDF live inside the scrollable form (owner order, still true). Templates, colours and preview fit one screen.
- Template picker: horizontal row of mini A4 thumbnails, selected = cyan outline; the preview crossfades 200 ms on template or colour change (never a jump). Colour swatches 28dp circles, selected = 2dp ring + scale 1.1.
- Download PDF: in-button progress, Confirm haptic, label reads Saved for 1.5 s.
- More premium templates and colours (owner wish) is a separate content slice.

## P3-G Notebook (D6f)
- Note list: title + date (muted) + one-line preview; swipe actions reveal in 180 ms. New note = plain New text button in the top bar.
- Editor: toolbar sits above the keyboard (imePadding); a tiny Saved caption fades in/out, never a toast.

## P3-H Sign in / Sign up
- One column, big title, fields radius 12 with a label that floats on focus (180 ms), inline error under the field (one Reject haptic), full-width primary button with in-button loading. Keep the auth mirror behaviour (ARCHITECTURE section 3).

## P3-I Dialogs, menu, sheets, toasts
- Hamburger card dialog: Glass1, radius 24, 5 links, rows 7% W, enter 280 from the top-left origin (scale 0.96 + fade), exit 180.
- Bottom sheets: 24dp top radius, drag handle 32 x 4dp, scrim 40%, settle spring on release.
- Toasts: glass pill above the bottom bar, 2.5 s, slide up 12dp + fade; never more than one.

## M Micro-details (Phase 4)
- P4-A Apply the Foundation haptic map to every interactive surface above, once, in one slice.
- P4-B Count-ups (percent, price on first view, score) 600-700 ms decelerate, once per screen visit, never on scroll. Success moments: check draw + Confirm haptic only.
- P4-C Pull-to-refresh only where refresh exists: small cyan spinner. Keep the system overscroll stretch.
- P4-D Icon audit: list the icon families in use; migrate to one family; no emoji as UI icons; same size per slot.
- P4-E Adaptive icon with a themed (monochrome) layer for Android 13+. UNSURE whether res/mipmap-anydpi has one; check one file. System splash uses the same page colour as the Compose splash (P2-F).

## W Web layer handoff (other repo: hiyabteklu/Wisdom-tower-academy)
Most learning pages render in the WebView. Give the website agent THIS list (copy into that repo as docs/APP_FEEL_PLAN.md):
- Mirror the app: same glass look and transparency, radii (12 / 24 / 7.5% of card width), 4px grid, Outfit headings, cyan accent. Match the app scale: the app Display size (D1) is passed as a WebView text zoom or injected CSS zoom; the site must not fight it.
- Motion in CSS: only transform + opacity, 100/180/280/420 ms, cubic-bezier(0.05,0.7,0.1,1) in, cubic-bezier(0.3,0,0.8,0.15) out, honour prefers-reduced-motion.
- Press feedback: :active scale(0.97) 100 ms on cards and buttons; touch-action: manipulation; transparent tap highlight.
- Route changes: fade-through 200 ms (View Transitions API if supported, else a CSS fade).
- Skeletons instead of spinners for lists, same shapes as real content.
- Flashcards keep the 3D flip; use the same 320 ms timing and press scale as the native Match game.
- html/body background = app page colour so the native handoff never flashes.
- Never read layout in scroll handlers.
Native side may only inject CSS/JS through the existing injection path; UNSURE where it lives, find it with a narrow read first.
