# Colour audit: strict one-pass plan

## 0. Rules (no exceptions)
1. Change COLOURS ONLY: colour values, alpha, gradients, shadow and scrim colours.
2. Do NOT change layout, size, spacing, shape, radius, font, text, icons, animation, logic or navigation.
3. Do NOT invent a colour, shade, gradient, glow or token. Use only section 1.
4. Do NOT ask questions, stop, or deliver part of the work. Finish every section in one pass.
5. Do NOT "improve", redesign, refactor or rename anything.
6. Edit the source files on main directly. Do not write patch scripts. The files in scripts/ are history: do not run or edit them.
7. If something is not covered, use the nearest row of section 2 and list it in the report.

## 1. The only allowed colours
Read the real values from `ui/theme/Color.kt` and `ui/theme/WisdomGlass.kt`. Kotlin must reference tokens, not hex.

| Use | Token / value |
|---|---|
| Text, icons | WisdomInk, WisdomMuted |
| Cards, rows, boxes | WisdomGlassFill, WisdomGlassFillStrong, WisdomGlassFillQuiet |
| Edges | WisdomGlassBorder |
| Popups, dialogs, sheets, toasts | WisdomPopupFill over WisdomPopupScrim |
| Floating bars | WisdomBarFill |
| Buttons, selected chips and tabs | WisdomButtonFill, WisdomButtonEdge, WisdomOnButton |
| Switches | wisdomSwitchColors() |
| Accent text, icons, thin lines, progress | WisdomCyan |
| Gold headings and highlights | the existing gold (#F1DFB4 at night) and the existing gold in notes |
| Success, correct, downloaded | the same subtle green as the download check mark |

Low opacity only (fill 0.10-0.18, edge 0.40-0.55, coloured or ink text, NEVER a solid fill):
red = wrong, missed, delete account; yellow = password, current question, flag; purple = admin, Explain with AI; status dashboard accents.

Day mode: keep the day values of the same tokens. Do not change the background picture or its waves, university logos, portraits, lab instrument faces, component drawings (wire and resistor band colours) or game artwork.

## 2. Fixed replacements
| Found | Replace with |
|---|---|
| Solid or bright cyan button, chip, tab, toggle | Button tokens |
| Solid green button (Submit & View Results) | Button tokens |
| Solid orange or amber button (Score Card, Next) | Button tokens |
| Solid red segment (Missed) | low-opacity red |
| Near-black or navy card (quiz, result, AI tutor, formula box, code box) | Glass tokens |
| Near-black, navy or see-through popup or overlay | WisdomPopupFill + WisdomPopupScrim |
| Dark toast ("Updated just now") | WisdomPopupFill, green check |
| Dark bottom bar or action bar | WisdomBarFill |

A popup must never let the text behind it be read. A card inside a popup uses the glass tokens.

## 3. Where to look (all of it)
- Every `.kt` file under app/src/main/java (all of ui/, plus MainActivity and the top-level screens).
- Every `.html`, `.css`, `.js` file under app/src/main/assets (notes, flashcards, quizzes, formulas, lab manuals, tutor). For web files define CSS variables equal to the tokens above and use only those.
- XML colours, themes and drawables under app/src/main/res (not the launcher icon).
- Colours set from Kotlin into a WebView.

Search for: `Color(0x`, `Color.Black`, `Color.White`, `Color.Cyan`, `parseColor`, `Brush.`, `containerColor`, `#[0-9a-fA-F]{3,8}`, `rgb(`, `rgba(`, `hsl(`, `linear-gradient`, `box-shadow`.

## 4. Must be fixed (seen on the phone)
1. Question bank: score card, question cards, option rows, bottom action bar, "Right Away / After Finish" switch.
2. Result popup "Practice Completed": it is navy, and sometimes see-through with page text behind it.
3. "Finish this practice?" popup.
4. Exam screens and exam result: same treatment.
5. Ask AI Tutor card, user bubble and answer card.
6. Lab manuals and component pages: the dark formula boxes.
7. "Updated just now" toast.

## 5. Proof before finishing
1. Run the searches again. Every remaining literal colour must be a theme definition or an exception from section 1.
2. The project must compile (check imports). If you cannot build, say so.
3. Report: a table of file, old colour, new token; then anything left unchanged and why. Never claim a file was checked if it was not opened.
