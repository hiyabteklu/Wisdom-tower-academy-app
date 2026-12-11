# UI Polish SPEC: Screens, micro-details, web layer (read only the section your slice names)

Rule for every screen slice: keep behaviour and data exactly as is. Replace look and motion only. Use the Foundation tokens and primitives (Phase 0-1 must exist first; if not, do those slices first). Check Day and Night. Do not invent course names, prices or numbers; copy what the screen already shows.

## P3-A Home (HomeScreen.kt)
- Order top to bottom: greeting line (name only, 1 line) > one hero card (continue where you left off, or the best next action) > Study tools row (icons only, 6, horizontal) > package/resource rows.
- Hero card: surface1 + hairline, one accent text, one CTA. No gradient, no illustration noise. On first open it slides up 12dp + fades (standard 280).
- Resource rows: neutral cards, ONE accent WisdomCyan (already started 2026-12-02). Header rows: Section type style + a quiet "See all" text button.
- Horizontal row: no custom snap or settle effects if they cost frames; use plain scroll with 16dp contentPadding. If the settle effect stays, prove it on device first.
- Scroll: top bar gains a hairline only after scrolling 8dp (alpha 0 to 1 in 120 ms). No header parallax on list items.
- Remove any auto-nudge animation. A row that moves by itself reads as cheap; use a single 280 ms hint only the first ever time.

## P3-B Packages + PaidPurchaseScreen
- Package cards: code-based thumbnails stay; add a 1 line title + price in tabular numbers. Premium packages use the amber highlight on ONE element (the price or a small badge), never on the whole card.
- "What you get" list: icon + 3-6 word line, 40 ms stagger (first 6), check icons draw/fade in.
- Primary button pinned at the bottom with safe-area padding; press = Tick haptic; loading state in-button (no full-screen spinner).
- Success moment (after payment confirmed, existing flow): one 420 ms check mark draw, Confirm haptic, short line. No confetti.
- Locked-game gate (S5) opens this screen with the same enter transition as any push.

## P3-C Learning hub
- Package > semester > chapter navigation uses shared-axis X push. Chapter rows: number (tabular) + title + quiet progress line (2dp, accent on hairline). No per-row colour.
- Resource type tiles (books, notes, flashcards, banks, exams, life-savers): same icon family, same size, no colour coding by type; selected/pressed = surface2.
- Skeleton rows while loading; EmptyState for a chapter with no resources (short, honest).

## P3-D Account + Settings
- Account: avatar (initials, accent on surface2) > name > package chips > grouped list rows (icon, label, chevron). Groups separated by 24dp, no card per row.
- Settings: switches animate thumb with the settle spring + Tick haptic. Theme switch (Day/Night) cross-fades the whole app 280 ms instead of an instant flip. UNSURE: whether the theme change currently recomposes the WebView; do not touch that.

## P3-E Games (LevelPickerScreen.kt, GameHubScreen.kt, GameTabScreen.kt)
- Level cards: flat, selected = accent hairline + 12% accent fill, selection moves 180 ms. Play button stays pinned (2026-12-02 fix) and uses WisdomButton primary.
- Match: card flip keeps the approved flip (owner approved Oct 22); polish = flip 320 ms with perspective (cameraDistance 12 * density), matched pair pulses once and fades to surface2, wrong pair shakes 6dp x2 (180 ms) + Reject haptic.
- Wisdom Defense: keep W5 power-ups (approved). HUD uses Section/Caption styles, one accent; damage/score numbers count with tabular figures; power-up use = 180 ms scale pop + Tick.
- Result screen: score counts up once (700 ms), best score marked with the amber highlight, Replay primary + Back text button.

## P3-F Cover Page Generator
- Remove the top header tag; Clear and Download PDF live inside the scrollable form (owner order, still true). Templates, colours and preview fit one screen (keep).
- Template picker: horizontal row of mini A4 thumbnails, selected = accent hairline; preview crossfades 200 ms when template or colour changes (never a jump). Colour swatches: 28dp circles, selected = 2dp ring + tiny scale 1.1.
- Download PDF: in-button progress, then Confirm haptic and the button reads "Saved" for 1.5 s.
- Premium templates and colours (owner wish) are a separate content slice; this slice only polishes the UI.

## P3-G Notebook (D6f)
- Note list: title + date (muted) + one-line preview, swipe actions with 180 ms reveal. New note = FAB-free: a plain "New" text button in the top bar.
- Editor: toolbar sits above the keyboard with the keyboard's own animation timing (imePadding); save indicator is a tiny "Saved" caption that fades, never a toast.

## P3-H Sign in / Sign up
- One column, big title (Display), fields with 12dp radius and a label that floats on focus (180 ms), inline error text under the field (Reject haptic once), primary button full width with in-button loading.
- Keep the auth mirror behaviour from ARCHITECTURE section 3 unchanged.

## P3-I Dialogs, menu, sheets, toasts
- Hamburger card dialog: radius 24, 5 links, rows 52dp, enter 280 from top-left origin (scale 0.96 + fade), exit 180.
- Bottom sheets: 24dp top radius, drag handle 32x4dp, scrim 40%, settle spring on release.
- Toasts: bottom pill above the nav bar, surface2 + hairline, 2.5 s, slide up 12dp + fade; never stack more than one.

## M Micro-details (Phase 4)
- P4-A Haptics map: apply the Foundation section 4 map to every interactive surface listed above, once, in one slice.
- P4-B Count-ups (percent, price on first view, score) 600-700 ms decelerate, run once per screen visit, never on scroll. Success moments: check draw + Confirm haptic only.
- P4-C Pull-to-refresh (only where refresh exists): small accent spinner, no stretch gimmicks. Overscroll uses the system stretch effect; do not replace it.
- P4-D Icon audit: list every icon family in use; migrate to one (Material Symbols Rounded outlined if already bundled, else the current dominant set). No emoji as UI icons. Same size per slot.
- P4-E App icon: adaptive icon with a clean foreground and a themed (monochrome) layer for Android 13+. UNSURE whether res/mipmap-anydpi already has a monochrome layer; check one file. System splash: same page colour as Compose splash (P2-F).

## W Web layer handoff (other repo: hiyabteklu/Wisdom-tower-academy)
Most learning pages render in the WebView, so students feel those pages most. Give the website agent THIS list (copy into that repo as docs/APP_FEEL_PLAN.md):
- Mirror tokens: colours, radii (12/16/24), spacing 4px grid, Outfit headings, hairline borders, one accent 0x22E0FF, no gradients/glow/rainbow.
- Motion in CSS: only transform + opacity, durations 100/180/280/420 ms, easing cubic-bezier(0.05,0.7,0.1,1) in and cubic-bezier(0.3,0,0.8,0.15) out; honour prefers-reduced-motion.
- Press feedback: :active scale(0.97) 100 ms on cards and buttons; remove 300 ms tap delay (touch-action: manipulation); -webkit-tap-highlight-color transparent.
- Page transitions: fade-through 200 ms between routes (View Transitions API if the WebView supports it, otherwise a CSS fade on the route container).
- Skeletons instead of spinners for lists; same shapes as the real content.
- Flashcards: keep the 3D flip; add the same press scale and 320 ms flip timing as the native Match game.
- Background colour of html/body = app page colour so the native handoff never flashes.
- Never add anything that reads layout in scroll handlers (jank on low-end phones).
Native side (this repo) may only inject CSS/JS through the existing injection path; UNSURE where it lives, find it with a narrow read before any slice that needs it.
