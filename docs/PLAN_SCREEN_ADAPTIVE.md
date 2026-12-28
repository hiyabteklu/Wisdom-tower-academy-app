# Plan: make every screen adapt to any phone height

## Goal
The app was designed and tested on a tall phone (about 9:20). On shorter phones nothing may be cut off, pushed off screen, overlapping or squeezed. Every control must stay visible or reachable by scrolling. The design on tall phones should look the same as now.

## Test sizes
- Aspect ratios 9:16 to 9:22.
- Small screen: 360 x 640 dp (most important).
- Font scale 1.0 and 1.3.
- 3-button navigation and gesture navigation.
- Keyboard open on every screen with text input.
- Split-screen: must not crash or trap the user.

## Task
Read the whole app: every screen, dialog, bottom sheet and popup, including HTML files in `app/src/main/assets` shown in WebViews.

Look for:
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

## Order
1. Login, sign up, onboarding.
2. Dialogs, bottom sheets, popups.
3. Home, tabs, profile, settings.
4. Lessons, quizzes, exams.
5. Lab, lab games, instruments.

## Report
First list each risk (file, line, problem, fix), then apply the fixes. Say which screens were actually run and which were only checked by reading the code.
