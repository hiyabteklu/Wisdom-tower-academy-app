# UI Polish SPEC: Compact density + card geometry (Phase D)

Origin: owner screenshots 2026-12-11, six images, 1080 px wide. Three screens (Home, Learning tools, Learning Year 3 subjects) in NORMAL view versus the owner's OS MINI MODE. The owner loves the mini look and wants it as the default, with slightly more gap between cards. Glass and transparency stay.

All px below are at width W = 1080, measured by eye from the screenshots (about +-3 px). Always implement as FRACTIONS of width, never as fixed dp per device.

## 1. What changed between the two views
In mini mode the OS lowers the density, so every dp/sp size renders about HALF as big while the 2-column grid still fills the width. Result: same content, much more per screen.

| Element | Normal | Mini (target look) | Target rule |
|---|---|---|---|
| Top bar height (below status bar) | 152 (14.1% W) | 76 (7.0% W) | 7.0% W; show full title Wisdom Tower Academy |
| Screen side margin | 48 (4.4%) | 25 (2.3%) | 2.4% W |
| Course card size | 476 x 662 (h/w 1.39) | 506 x 482 (h/w 0.95) | aspect h/w 0.95, near-square |
| Card: thumbnail share of height | 33% | 49% | 49% |
| Card: brass logo strip | 46 | 50 (10%) | 10% |
| Card: title zone | about 35% | 24% | 24% (1-2 lines) |
| Card: Open button | 128 tall (19%) | 65 tall (13.5%) | 13.5% |
| Grid gaps | H 32, V 67 | H 17, V 20-35 (inconsistent) | ONE gap both directions: 2.4% W (about 26 px). Owner asked for slightly more than mini |
| Card corner radius | about 62 (13% of card w) | about 38 (7.5% of card w) | 7.5% of card width |
| Study tools tile | 205 x 280 portrait | 236 x 141 landscape, 4 cols x 2 rows, gap about 13 | landscape 1.67:1, labels never truncated |
| Bottom bar pill height | 156 (14.4% W) | 76 (7.0% W) | 7.0% W |
| Home hero card | 980 x 965, image 57% | 1030 x 786, image 74% | w:h = 1.31, image 74% of height |
| Type and icons | 2x | 1x | scale with D1 |

In normal view the title shows Wisdom Tower A... (truncated) and tool labels show Your stat... and Cover Pa...; mini shows them in full. Rule 11 forbids that.

## 2. Two layers, built in this order
1. D1 reproduces the density change in-app (type, icons, bars, padding all scale together).
2. D2-D6 lock the card and grid GEOMETRY by fractions, so the shapes stay right on any phone width and any scale.

## 3. D1 UiScale (root density multiplier)
- At the app root wrap content in CompositionLocalProvider(LocalDensity provides Density(density = base.density * k, fontScale = base.fontScale)). k is the UiScale. Keep the user's system font scale as is.
- Presets in Settings, Display size, 3-option control: Mini k = 0.5 (matches the owner's phone under OS mini mode), Compact k = 0.75, Classic k = 1.0 (today's look). Stored with the existing local settings mechanism (UNSURE where). Changing it cross-fades 280 ms, no restart.
- DEFAULT: Compact 0.75 (UNSURE: the owner picks after trying all three on a phone; one constant in WisdomDesign.kt).
- TESTING WARNING: turn the phone's OS mini mode OFF before testing, otherwise the two scales stack (0.5 x k).
- Touch targets: keep every tappable at least 44 dp PHYSICAL after scaling. Add helper `unscaled(dp)` = dp / k and use it for minimumInteractiveComponentSize. At Mini a bare 20 dp-high button is too small for fingers; the helper pads the hit area, not the look.
- Legibility: at Mini, caption text is about 6-7 sp physical on a normal 6 inch phone. Captions floor at 11 sp physical (unscaled). The owner's own phone is large, so Mini is fine for him; the default must stay readable for all students.
- UNSURE checks before merging: (a) no branch on screenWidthDp / WindowSizeClass flips to a tablet layout when the dp width doubles; (b) WebView pages: scale them to match with WebSettings.textZoom = k * 100 or an injected CSS zoom; find the WebView setup with a narrow read, do not open MainActivity.kt; (c) status bar and system insets are px based, leave them.

## 4. D2 Card geometry (one shared composable)
- New file WisdomCardGeometry.kt (tokens) + ONE shared card composable used by Home, Learning and Packages grids (UNSURE: find the existing course-card composable by one read of HomeScreen.kt, reuse its look).
- BoxWithConstraints gives the grid width W. gap = 0.024 * W. side margin = 0.024 * W. card width = (W - 2 * margin - gap) / 2.
- Card: aspectRatio(1f / 0.95f) (width / height). Inside, a Column with weights: thumbnail 0.49, brass logo strip 0.10, title zone 0.24, button 0.135 (rest = padding). Radius = 0.075 * card width. Glass fill + white border from WisdomGlass.
- Thumbnail look unchanged (code-based, brushed metal, neon title, brass strip). The neon title must fit ONE line at any card width: autoscale with a min size.
- Title zone: 1 or 2 lines, then ellipsis. Open button: glass, cyan outline, label centred; press = wisdomPressable.
- Same card for ECE, Freshman, Grade and subject cards so every grid matches.

## 5. D3 Study Tools panel
- 8 tiles, 4 columns x 2 rows: Timer, Planner, Targets, Notebook, Calculator, AI Tutor, Your status, Cover Page. Tile ratio 1.67:1 (wide, short). Icon badge (rounded square, 26% of tile width) on top, label under it, one line, never truncated (autoscale down to a min size).
- Panel header STUDY TOOLS in small caps, muted. Panel and tiles are glass. Tile gap = half the card gap (0.012 * W).
- Keep behaviour, including the cyan-outlined Cover Page tile (UNSURE whether that is a new or last-used marker; keep as is).

## 6. D4 Bars
- Top bar height 7.0% W: hamburger left, logo tile, full title Wisdom Tower Academy on one line, trophy and bell right. Hairline under it. Status bar area unchanged.
- Bottom bar: floating glass pill, height 7.0% W, side inset 3.4% W. Selected tab = cyan-outlined pill with icon + label (keep), other tabs icon only. The selected pill width is content-based, no label truncation.
- Content must scroll under the bar with enough end padding so the last card clears it.

## 7. D5 Home hero card
- Hero w:h = 1.31; image 74% of height, then Welcome back + name (name in cyan) and the Open button, all inside the glass card. Keep the image as is.
- Greeting block never taller than the image's lower edge + 26% of card height.

## 8. D6 Apply everywhere
- Grids to check: Home course rows, Learning curriculum and semester subject lists (Semester 1 . Year 3 header: 3.4% W text), Packages, Games hub and level pickers, Account/Settings group rows (compact row height 7% W).
- One gap value everywhere. Today Home vertical gap 35, Learning vertical gap 20 and horizontal 17 (all px): replace by the single token.
- Last row alignment: a lone card on the last row stays left, same width as the others (as in screenshot 6).

## Done when (Phase D)
Home first screen shows the hero, a full row of cards and part of the next row. Learning shows about 3.5 card rows. Study Tools fit in a panel of about 36% of the screen width in height. No truncated bar title or tool label. Gaps equal both directions. Check in Day, Night and Transparent, at Compact and Mini, and with large system font.
