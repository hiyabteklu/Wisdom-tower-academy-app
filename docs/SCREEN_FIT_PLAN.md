# SCREEN FIT PLAN (release day, strict)

## Goal
No screen, button, text, card, dialog, board or control is cut off or unreachable on any phone, from 9:16 to 9:21.

## Hard rules
1. Change ONLY layout and sizing. No logic, data, Supabase, auth, navigation, colors or wording changes.
2. No redesign, refactor, renaming, new libraries or "improvements".
3. Do not show or enable any hidden payment or purchase UI. Keep its visibility exactly as it is.
4. Never fix by hiding, deleting or clipping content. `overflow: hidden` is not a fix.
5. Do ALL batches in ONE pass, in order, without stopping or asking to continue. Build and commit after each batch, then go straight to the next.
6. If a fix needs a logic change, skip that item, list it in the final report and continue.
7. Never claim something was tested if it was only read in code.
8. Do not finish until every screen in every batch is in the final report.

## Test sizes (width x height, dp)
- 320x568 (small 9:16)
- 360x640 (9:16)
- 360x780 (9:19.5)
- 360x840 (9:21)
Each also with system font size 1.3x and with the keyboard open on input screens.

## Fix rules (use the project's own equivalent)
- No fixed screen-sized heights or widths. Use flex, percentages, min/max.
- Web views: use `100dvh` not `100vh`; respect `env(safe-area-inset-*)`; `min-width: 0` / `min-height: 0` on flex children; images and canvases `max-width: 100%`.
- Every page: fixed header, scrollable middle, fixed actions. Primary buttons always reachable.
- Dialogs, sheets, drawers: max height = visible screen minus safe areas, with inner scroll.
- Games, matching, labs: the board must fit BOTH width and height. Scale from the smaller of the two, recalculate on resize. Touch and drag points must still line up after scaling.
- Bottom navigation and system bars must never cover content.

## Batches
1. Onboarding, splash, login, signup, password
2. Payment and purchase screens (only those already reachable)
3. Games and matching
4. Virtual Lab
5. Exam, quiz, flashcards, competition, leaderboard
6. Readers, PDF, notes, books, downloads
7. Home, hubs, profile, settings, AI tutor, drawer, all popups

## Final report (once, after batch 7)
| Screen (file) | Problem | Fix | 320x568 | 360x640 | 360x840 |

Mark each cell: TESTED, CODE-CHECKED or NOT CHECKED.
List every screen, including unchanged and skipped ones. End with the list of changed files.
