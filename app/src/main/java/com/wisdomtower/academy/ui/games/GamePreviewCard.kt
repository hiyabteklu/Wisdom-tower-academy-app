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
