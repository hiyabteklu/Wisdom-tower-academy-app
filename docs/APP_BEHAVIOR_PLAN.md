# App behaviour plan: strict, one pass

## 0. Rules
1. Do every section in one pass. Do not ask questions, stop, or deliver a part.
2. Do ONLY what is written here. No redesign, no extra features, no new colours, fonts or styles.
3. Colours come only from section 1 of docs/COLOR_AUDIT_PLAN.md. Reuse existing components before creating any.
4. Edit source files on main directly. No patch scripts.
5. Do not break or lose user data: saved designs, downloads, progress.

## 1. No second headers (check EVERY screen and hub)
- Keep only the app top bar and the bottom navigation.
- Remove in-content headers: Back buttons/rows, large titles (e.g. "EXTRAS"), subtitles, and any row repeating what the user tapped to get there.
- Where a label is needed to identify the screen, use one small muted text (like "History"): transparent, no bar or background, and it is the FIRST ITEM INSIDE the scrolling list, so it scrolls away. Never sticky or overlaid.
- The freed space goes to content.
- Android system Back must work on every screen whose Back button is removed.

## 2. Downloaded items (all hubs: notes, flashcards, question banks, life savers, exams, videos and any other)
- Replace the green check circle and chevron on a downloaded item with: an "Open" button (button tokens) and a small trash icon button (low-opacity red).
- Trash deletes only that item's download, after a small confirm popup. The item then shows Download again. Keep "Remove saved".
- Downloading and progress states: reuse the video lesson downloader's circle.
- Updates: when the Supabase version is newer than the saved one, show a low-opacity yellow "Update" state in place of Open, as the video lessons do. The item cannot be opened until updated. Keep the trash icon. A failed update keeps the old file and shows Update again. When offline and the version cannot be checked, Open works.
- Remove the type tags ("LIFE SAVER", "NOTES", "FLASHCARDS", "QUESTION BANK" and the like).
- Remove the "Saved offline" texts. Keep the title, chapter and question count.

## 3. Lab navigation height
The lab section's five-tab bar must be the SAME composable as the main bottom navigation: same height, padding, icon size, selected pill and animation. Only icons and labels differ. No custom heights anywhere.

## 4. Back = one level up, never tab history
Order: close popup/sheet -> close detail or guide -> leave the lab section to the Lab landing -> Home -> exit.
Switching tabs REPLACES the current tab (no back-stack entry). Back must never replay Simulate -> History -> Examples. Autosave the open design before leaving. Apply this to both workspaces.

## 5. Lab workspace lists
- Examples: each row has two buttons: "Guide" (a real button, low-opacity cyan, not plain text) and "Import +" (low-opacity green).
- Components: each row has a "Guide" button that opens that component's guide.

## 6. "3D games / Build your own circuit" section
Give it the same bottom navigation as section 3, replacing its current footer. Five tabs:
1. Components: the existing 3D parts viewer. Swipe or arrows move through the parts in order. A part rotates by itself until the user touches it; then the user controls rotation and zoom. Remove the "Build your own circuit" button.
2. Examples: the existing example circuits.
3. New project: an empty breadboard. The first edit to an opened example turns it into a new project here (a copy; the example stays unchanged).
4. History: saved designs with Open, Rename, Delete, Export as PDF, Export as image.
5. Guide: short help for wiring and controls, plus the steps and hints of the open example.

On the breadboard, actions are floating buttons with transparent backgrounds, not a second bar or grid: Undo, Redo, Delete, Wire, Power, Hint, Reset. Tap a wire or part to select it (show it selected), then Delete removes it. Undo/Redo cover add, move, wire and delete. Reset asks to confirm. Buttons must not cover the board.

The other (instrument) workspace's History also gets Rename, Export as PDF and Export as image.

## 7. Proof before finishing
- The project compiles. If you cannot build, say so.
- Report each section as Done / Not done, with files changed. For section 1 list every screen checked. Never claim something you did not do or open.
