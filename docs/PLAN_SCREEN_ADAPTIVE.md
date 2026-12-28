# Plan: make every screen adapt to any phone height (ONE PASS)

## How to work
Do the whole plan in a single pass: read all the code, implement every fix, finish. Do not stop between sections, do not ask questions and do not wait for approval. Where something is unclear, choose the safest option that keeps the tall-phone design, and note it in the final report.

## Goal
The app was designed and tested on a tall phone (about 9:20). On shorter phones nothing may be cut off, pushed off screen, overlapping or squeezed. Every control must stay visible or reachable by scrolling. The design on tall phones should look the same as now.

## Design for
- Aspect ratios 9:16 to 9:22.
- Small screen: 360 x 640 dp (most important).
- Font scale 1.0 and 1.3.
- 3-button navigation and gesture navigation.
- Keyboard open on every screen with text input.
- Split-screen: must not crash or trap the user.

## Scope
Every screen, dialog, bottom sheet and popup, including login, onboarding, home, tabs, profile, settings, lessons, quizzes, exams, lab, lab games, instruments, and HTML files in `app/src/main/assets` shown in WebViews.

## Look for
- Fixed heights (`height`, `requiredHeight`, `size`, `heightIn(min=...)`) on large containers.
- Large fixed paddings, spacers or offsets used to position things.
- `Column` screens with no `verticalScroll` or `LazyColumn` whose content can exceed the height.
- Buttons placed after fixed-size content, so they get pushed off the bottom.
- Missing system bar or keyboard insets.
- Fixed pixel values in canvas drawing and in HTML/CSS (including `100vh` assumptions).

## How to fix
- Scroll long content. Keep main actions pinned at the bottom.
- Give flexible areas (3D view, lab board, images) `weight(1f)` so they absorb the height difference.
- Do not shrink text or touch targets (minimum 48 dp) to make things fit.
- Never nest a vertically scrolling list inside another vertical scroll.
- Use `BoxWithConstraints` only where a layout really must change on short screens.
- Make no redesign and change no behavior.

## Finish
Build the app if you can and fix any compile errors. Then give one short report: what changed (file and problem), and which screens were actually run versus only checked by reading the code. Never claim a test or build you did not run.
