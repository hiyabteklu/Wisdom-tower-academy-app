# FLAG_SECURE guide (screenshot and screen recording protection)

Read this before touching FLAG_SECURE. The code is the truth, this file only tells you where to look.

## The two modes

- RELEASE MODE: `ScreenProtection.ENABLED = true`. Used when an update is released to students.
- MARKETING MODE: `ScreenProtection.ENABLED = false`. Used by the owner to record demos and social media content.

The owner releases with protection ON, then switches it OFF right after, so he can record. When he asks to turn it on or off, change ONE line only:

`app/src/main/java/com/wisdomtower/academy/ScreenProtection.kt` -> `const val ENABLED`

Never delete the switch, never add FLAG_SECURE anywhere else, never remove the clearFlags calls.

## Where protection is applied (when ENABLED = true)

Protection is applied only while one of these screens is on screen, through `SecureContentCaptureProtection()` in `ui/study/SecureContentCaptureProtection.kt`:

- PdfReaderScreen (books and PDFs)
- NotesReaderScreen
- FlashcardsScreen
- QuizExamScreen
- VideoPlayerScreen
- CompetitionExamScreen

## Always open, in both modes (no protection ever)

- Onboarding
- Home screen (welcome message down to the end of the home scroll, nothing opened from it)
- My Status section of the student dashboard (students may screenshot and share it)
- Login and sign-up
- Update screens and the forced-update popup
- Admin screens
- Everything else not in the protected list above

Reason: marketing posts use home, onboarding and My Status, and login and update screens must stay capturable so failures can be screenshotted and debugged.

## How it is wired

1. `WisdomTowerApplication.kt` calls `clearFlags(FLAG_SECURE)` on every activity at creation. This stays on purpose, so no window keeps the flag by mistake.
2. `SecureContentCaptureProtection.kt` adds the flag only while a protected screen is composed, and only when `ScreenProtection.ENABLED` is true. It removes the flag when the screen closes.
3. New protected screen? Call `SecureContentCaptureProtection()` at the top of that screen and add it to the list above.

## Checklist for the owner request "turn protection on" or "off"

1. Edit `ScreenProtection.ENABLED` only.
2. Update the line below with the date and mode.
3. Push to main.

Last mode set: MARKETING MODE (ENABLED = false), 2026-12-31.
