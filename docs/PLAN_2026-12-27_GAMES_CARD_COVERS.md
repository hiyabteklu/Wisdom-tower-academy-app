# Plan: game cards use the same code cover as the other hubs (2026-12-27)

## Owner request
The games cards in every course hub must use the same code-drawn thumbnail as the other hub cards. Titles: "Games Match" and "Games Defense".

## Verified facts (code read, not compiled)
- `ui/games/GamePreviewCard.kt` draws its own Canvas artwork (tower, matching cards). Its only caller found by search is `ui/study/StudyWorkspaceScreen.kt`.
- Other hub cards use `OpenCardLayout` with a `code-cover://hubs/<slug>` image (`ui/packages/OpenCard.kt`, `ui/packages/CodeCover.kt`).
- `codeCoverText` turns `hubs/games-match` into the title `GAMES MATCH`, with the verified badge.
- Faint side icons come from the `HUB_ICONS` map in `CodeCover.kt`.

## Changes (2 files, one commit)

### 1. `ui/games/GamePreviewCard.kt`: replace the whole file
Keeps the same function signature, so the caller does not change. All Canvas artwork goes away.

```kotlin
package com.wisdomtower.academy.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.ui.packages.OpenCardLayout
import com.wisdomtower.academy.ui.packages.codeCoverUri

/** Course-hub card for the two games: the same code cover and "Open" button as the other hub cards. */
@Composable
fun GamePreviewCard(
    game: String,
    chapterCount: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val slug = if (game == GameSetsRepository.GAME_DEFENSE) "games-defense" else "games-match"
    val status = when {
        chapterCount == null -> null
        chapterCount <= 0 -> "Coming soon"
        chapterCount == 1 -> "1 chapter"
        else -> "$chapterCount chapters"
    }
    OpenCardLayout(
        image = codeCoverUri("hubs/$slug"),
        subtitle = status,
        modifier = modifier,
        onClick = onClick,
        titleSlot = {}
    )
}
```

### 2. `ui/packages/CodeCover.kt`: small edit only, do not regenerate the file
Add the import:

```kotlin
import androidx.compose.material.icons.filled.Shield
```

Add two entries to `HUB_ICONS`:

```kotlin
    "games-match" to (Icons.Default.Style to Icons.Default.Link),
    "games-defense" to (Icons.Default.Shield to Icons.Default.LocalFireDepartment),
```

## Do not change
Click behaviour, chapter counts, level picker, locks, purchase screen, game screens, other hub covers.

## Done when
- CI is green on `main`.
- On the phone, in a course hub: both game cards look like the other hub cards (metal background, neon title, gold Wisdom Tower band, badge), the chapter count or "Coming soon" sits beside "Open", and each card opens its game.
- Checked in Day, Night and Transparent themes.

## Status
Implemented in `ui/games/GamePreviewCard.kt` and `ui/packages/CodeCover.kt` (2026-12-27). Not pulled, committed, pushed, CI-checked, or tested on a phone (no `.git`, JDK, Gradle, or GitHub access in this container).
