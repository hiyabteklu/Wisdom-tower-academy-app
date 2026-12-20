# Wisdom Tower Academy: UI Polish & Efficiency Plan (Resources, Progress Tracker, Refresh)

**Implementer instructions (read first)**

- Implement this ENTIRE plan in one pass. No slicing, no "phase 1 only", no stubs, no TODO placeholders.
- First explore the repo: find the Home hub, Other Resources screens, Progress/"Your Status" screens, the data layer (Supabase + Appwrite calls), and the theme/design tokens. Match existing architecture, naming and libraries. Add new files where needed; do not rewrite unrelated code.
- Keep the existing dark theme and cyan/teal brand accent. Do not break existing data logic, auth, or navigation.
- Respect the system "reduce motion / animator duration scale = 0" setting: when off, show final values immediately.
- Target smooth 60fps on low-end Android phones. Animate only transform/alpha/draw properties; avoid layout-thrashing and avoid recomposing whole screens for per-frame values.
- When done, list every file changed and any assumptions.

---

## Context

- Both backends are on FREE plans (Supabase free, Appwrite downgraded to free). User count is growing, so bandwidth, requests and realtime connections must be spent carefully.
- Current problems: Other Resources screens look flat; progress tracker is static and slow on weak networks; the "expand" button for the progress tracker on the hub is small and easy to miss; there is no manual refresh, and auto refresh runs too often.

---

## Part 1: Other Resources: premium visual redesign

Affects: the "Other resources" section on Home (hub), and the full "Other resources" screen (category chips, article cards, student story).

### 1.1 Design tokens (add to theme)

Give each category its own accent gradient (dark-theme friendly, saturated but not neon). Suggested:

| Category | Accent gradient (start, end) |
|---|---|
| Study Techniques | amber `#FFB347` to `#FF8A3D` |
| Campus Life | emerald `#34D399` to `#10B981` |
| Universities | sky blue `#4CC9F0` to `#4361EE` |
| Departments | violet `#A78BFA` to `#7C3AED` |
| Scholarships | gold `#FACC15` to `#F59E0B` |
| Success Stories | rose `#FB7185` to `#F43F5E` |
| Student Story (hero) | teal to cyan (brand) with a gold highlight for the score |

Expose these as a single `ResourceAccent` map keyed by category so cards, chips, pills, headers and article screens all pull from the same source.

### 1.2 Hub section: category cards (2-column grid)

Each card:
- Background: dark glass surface with a subtle diagonal gradient tinted by the category accent (about 12-18% opacity) plus a soft radial glow in the top-right corner.
- 1dp gradient border (accent at ~50% opacity fading to transparent) for a premium edge.
- Icon sits in a rounded "icon chip" with a filled accent gradient and a soft outer glow (not the current flat grey square). Icon is white or dark-on-accent for contrast.
- Title in bold white. Count ("7 guides", "45 campuses", etc.) becomes a **pill**: rounded, accent at ~20% background, accent text, tiny leading dot or icon.
- Arrow becomes a small circular accent-tinted button; on press it nudges right 4dp.
- Press feedback: scale to 0.97 with spring, subtle brightness lift, light haptic.
- Entrance: staggered fade + slide-up (40-60ms stagger per card, 350ms, ease-out) the first time the section becomes visible. Do not replay on every recomposition or scroll.
- Idle micro-motion (very subtle, cheap): a slow shimmering sweep across the icon chip every ~6s, or a gentle glow breathing. Must stay inexpensive.

### 1.3 Student Story hero card

- Full-width card with a gradient border that slowly rotates or shimmers once on entrance.
- Student photo in a circular avatar with a gradient ring (gold-to-teal) and a tiny "star/medal" badge.
- Score "583.03/600" is count-up animated (0 to value, 900ms, decelerate), with the "/600" in a muted color. Add a small pill row: "EUEE", "2018", and a "Student story" label pill.
- Add a thin progress bar under the score showing score/600 filling up with the same animation.
- Keep the whole card tappable with the same press feedback as other cards.

### 1.4 "Browse all 45" universities strip

- Logos overlap slightly (stacked avatars, -8dp overlap) each with a thin white ring and a very soft shadow.
- "Browse all 45" becomes an accent-gradient pill button with a chevron. Logos fade in with a short stagger.

### 1.5 Section header

- "Other resources" title gets a small gradient accent bar or sparkle icon beside it; subtitle stays muted.
- Optional: a faint animated gradient mesh/blob behind the section (very low opacity, slow drift) for depth. Keep it light on GPU; disable on low-end devices or reduce motion.

### 1.6 Full "Other resources" screen

- **Category chips row:** active chip uses the category accent gradient fill with white text and a glow; inactive chips are glass with an accent-tinted icon. Selected chip animates (color crossfade + slight scale), and the content below crossfades/slides horizontally to match chip direction. Auto-scroll the selected chip into view.
- **Screen background:** subtle gradient tinted by the active category accent (crossfade when switching).
- **Intro card (e.g. "Study Techniques" header):** accent gradient icon chip, larger title, intro text with comfortable line height (1.5x), and a row of small pills (e.g. "7 guides", "~10 min read" if data allows).
- **Article/section cards (e.g. "Why the usual routine disappoints"):**
  - Left accent bar (4dp, accent gradient) or a numbered badge (01, 02, 03) in an accent chip.
  - Section titles in bold with the accent used for the number/underline.
  - Body text high-contrast, 1.5x line height; important sentences can render as a **callout/quote block** (accent tint background, rounded, left accent line, small lightbulb icon) when the content has an emphasis marker or a final "takeaway" paragraph.
  - Staggered fade-up entrance as cards scroll into view (animate once per card).
  - Subtle parallax or gradient shift in the header as the user scrolls (optional if cheap).
- **Reading progress:** thin accent progress line under the top bar that fills as the user scrolls the article.
- Same visual language (pills, gradient chips, glow) used consistently for Universities, Departments, Scholarships, Success Stories and Campus Life lists, using each category's accent.

### 1.7 Acceptance criteria (Part 1)

- No resource card or screen remains flat grey; each category is recognisable by color.
- Every count/label is a pill; every icon is in a gradient chip.
- Entrance and press animations exist and run once, smoothly.
- Text contrast meets WCAG AA on all gradient surfaces.

---

## Part 2: Progress tracker: animation, instant load, clear expand button

Affects: the hub progress card (4 gauges), the "Your Status" screen (Study time, Focus, Accuracy, Active streak), and the Week/Today/Month/Total chart view.

### 2.1 Animations

- **Gauges / rings:** sweep from 0 (or previous value) to target with a 900-1200ms decelerate curve, rounded caps, soft glow in the gauge color. Center number counts up in sync.
- **Count-up numbers:** study time hours (90.1), focus %, accuracy %, streak days, "9 h 31 min" etc. animate from the previous value (or 0 on first ever load) to the new value. Use tabular/monospaced digits so numbers do not jitter.
- **Bars (weekly chart):** grow from the baseline with a staggered delay (about 60ms per bar), small overshoot spring, then settle. The daily goal line draws in left-to-right. Switching Today/Week/Month/Total tabs animates bars morphing to new heights (not a hard swap) with a sliding tab indicator.
- **Focus progress bar:** fills left to right; the percentage counts up with it.
- **Streak:** flame icon gently pulses (scale 1.0 to 1.08, loop, low cost); the "Unbroken" pill fades/slides in. Milestone streaks (7, 14, 30) get a one-time sparkle burst.
- **Status chips ("Needs Review"):** fade + slight scale in after the number finishes.
- **Cards:** staggered entrance, same style as Part 1.
- Animations play when the screen first becomes visible, and when values change after a refresh (animate from old to new, never reset to 0 again). Do not replay on every recomposition.

### 2.2 Instant loading: cache-first, stale-while-revalidate

Goal: the tracker must render in under ~100 ms even on a dead connection.

1. Persist the last known progress snapshot locally (Room, DataStore or equivalent already used in the app), keyed by user id and including: study time totals, focus %, accuracy %, solved/total drills, retention index, streak, per-day study minutes for the last 30+ days, best day, active days, average per active day, week range, and a `lastSyncedAt` timestamp.
2. On opening the hub or progress screen: read the snapshot synchronously/first and render it immediately with animations. No spinner and no empty state if a snapshot exists.
3. In parallel, fetch fresh data from Supabase in the background with a short timeout (about 8s) and one retry with backoff. When the response arrives, diff against the snapshot; if values changed, write them to cache and animate from old to new values. If the response is identical, do nothing visually.
4. If there is no snapshot (first install), show skeleton shimmer placeholders shaped like the gauges and bars, never a blank screen or a full-screen spinner.
5. On network failure keep showing cached data and show a small, calm "Showing saved progress. Updated 2h ago" caption with a retry hint (pull-to-refresh). No error dialogs.
6. Show a subtle "Updated just now / 5 min ago" caption under the header; a thin linear indicator may show only while a background fetch is in flight.
7. Compute derived values locally from cached rows where possible (best day, averages, active days) so switching Today/Week/Month/Total is instant and needs no network.
8. Write local changes (study session time, drill results) to the local cache immediately (optimistic), and sync to the server in batches (see Part 3).

### 2.3 Data consistency fixes (seen in screenshots)

- Focus shows 51% on "Your Status" but 91% in the Week view; Best day shows "3 h 41 min" in one place and "3 h 40 min" in the text summary. Use one shared formatter and one shared rounding rule (floor vs round) for durations app-wide. Label each metric's range clearly (e.g. "All time" vs "Last 7 days") so different values are not confusing.
- Make the "Counting 7 subjects: 3rd Year (ECE)" note part of the cached snapshot so it also appears instantly.

### 2.4 Hub: prominent "expand" button

Currently the expand control is tiny. Replace it with a clear, thumb-friendly call to action placed directly beneath the 4 gauges:

- Full-width button inside the progress card, minimum height 48dp, rounded 16dp, brand cyan-to-teal gradient fill, dark or white label, text **"View full progress"** with a chart icon on the left and an animated chevron/arrow on the right.
- Gentle attention animation: a single soft glow pulse or shimmer sweep on first appearance per session, then idle (no endless loop).
- Press feedback: scale 0.98, haptic tick. Ripple in the accent color.
- Optional secondary hint line under the 4 gauges: "Tap to see your weekly chart, focus and streak".
- The whole progress card also remains tappable, but the button is the obvious target. Touch target at least 48dp x 48dp, with a content description for accessibility.

### 2.5 Acceptance criteria (Part 2)

- Gauges, bars, numbers all animate on entry and on value change.
- With airplane mode on, the hub and Your Status screens show last-known data instantly with animations.
- With a throttled/slow connection, UI never waits on the network to appear.
- The expand button is clearly visible and is the most obvious tappable element in the progress card.

---

## Part 3: Bandwidth-efficient refresh + global pull-to-refresh

### 3.1 Global pull-to-refresh

- Add a reusable `PullToRefresh` wrapper (Compose `PullToRefreshBox` or equivalent in the project's UI toolkit) and apply it to EVERY screen that shows remote data: Home hub, Learning, Games, Profile, Settings where relevant, Other Resources (all categories), Universities, Departments, Scholarships, Success Stories, Progress/Your Status, and any list or detail screens.
- Screens with short, non-scrollable content must still support the gesture (make the container scrollable / always-overscroll).
- Visual: custom, clean indicator in brand colors: a circular arc spinner with accent gradient, a small logo or refresh icon that rotates with pull distance, a soft scale/fade as the user drags, and a satisfying snap + light haptic when the threshold is passed. On completion show a brief check animation and a small caption "Updated just now" that fades out. Match the dark theme (indicator sits on a glass circle with a subtle glow).
- Refreshing must not clear existing content; show data in place and update it (animate changed numbers).
- Pull-to-refresh must not conflict with horizontal chip rows, charts or nested scrolling.

### 3.2 Central sync layer

Create a single `RefreshCoordinator` / `SyncManager` (repository-level) that all screens use:

- `refresh(key, force: Boolean)` where `key` is a data domain (progress, resources, universities, departments, scholarships, stories, profile, notifications, leaderboard).
- **Per-domain TTLs** (auto refresh only happens if data is older than TTL), starting values (put them in one config file so they are easy to tune):

| Domain | Auto TTL | Notes |
|---|---|---|
| Progress / status | 10 min | only while screen visible |
| Notifications badge | 10-15 min | foreground only |
| Leaderboard / trophy | 15 min | |
| Profile | 30 min | |
| Resources (guides, stories) | 24 h | rarely changes |
| Universities / departments | 7 days | very static |
| Scholarships | 24 h | |

- **Manual pull-to-refresh overrides TTL:** `force = true` bypasses the TTL and fetches what is new for that screen's domains (plus shared ones such as notifications badge).
- **Cooldown:** ignore repeated forced refreshes within about 5 seconds for the same domain (return the in-flight job) to prevent spam.
- **Request coalescing:** if two screens ask for the same domain at once, share one in-flight request.
- **No timers/polling in the background.** Remove or lengthen any existing `delay()` loops, periodic workers, or short-interval auto refresh. Auto refresh runs only (a) when the screen opens and data is past its TTL, or (b) when the app returns to the foreground and data is past its TTL. Nothing runs when the app is in the background.
- **Pause when offline:** check connectivity before fetching; skip when offline and keep cache.

### 3.3 Reduce payloads and requests

- **Delta sync:** store `lastSyncedAt` per domain; query only rows with `updated_at > lastSyncedAt` (ensure `updated_at` columns/triggers exist in Supabase; add the SQL migration to `docs/` if missing). Merge into local cache; handle deletions with a soft-delete flag or a periodic full resync (weekly).
- **Select only needed columns** (no `select *`), and paginate lists (page size about 20) with a local cache.
- **Static content (universities, departments, guides):** fetch once, cache locally with a version/hash; re-check at most once per TTL using a lightweight "version" endpoint or `count + max(updated_at)` query.
- **Images and logos:** enable disk + memory caching (Coil/Glide) with long cache lifetimes; request appropriately sized images; never re-download university logos on every refresh.
- **Study-time and drill telemetry:** do NOT write to the backend on every event. Accumulate locally and flush in batches (e.g. every 3-5 minutes while active, on app background, and on screen exit), as one upsert per batch. Retry on next launch if it fails.
- **Realtime subscriptions:** avoid persistent realtime channels on the free plan unless absolutely required; if any exist, replace them with TTL + pull-to-refresh.
- **Appwrite:** same rules: limit queries, request only needed attributes, batch writes, cache responses; avoid calling it on every screen open.
- Add lightweight debug logging (debug builds only) that prints each network call with its domain, reason (`ttl`, `resume`, `manual`), and payload size, so the request budget can be audited.

### 3.4 Acceptance criteria (Part 3)

- Pull down on any data screen triggers the branded refresh effect and fetches fresh data for that screen's domains.
- Auto refresh never fires more often than its TTL; no background polling remains.
- Opening a screen twice within its TTL makes zero network calls.
- Forced refresh while offline keeps cached data and shows a gentle "You're offline, showing saved data" message.
- Request count per typical session (open app, visit hub, progress, resources) drops measurably versus before.

---

## Shared implementation notes

- Create reusable components: `AccentGradientChip`, `CountPill`, `AnimatedCounter`, `AnimatedGauge`, `AnimatedBarChart`, `ShimmerSkeleton`, `PressableCard`, `PullToRefresh`, `ResourceAccent` tokens.
- All animation durations/curves live in one `Motion` object (fast 150ms, medium 350ms, slow 900ms, standard decelerate/spring).
- Keep each animation's state hoisted and keyed so it plays once per appearance and re-animates only on value change.
- Add previews for the main new components if the project uses them.
- Do not add heavy new dependencies. Prefer what the project already includes.

## Definition of done

All three parts are fully implemented, the app builds, no existing feature regresses, and a short summary lists changed files, new files, config values (TTLs) and any required Supabase/Appwrite changes.
