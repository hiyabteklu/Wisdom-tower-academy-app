package com.wisdomtower.academy.ui.games.match

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.games.common.GameTheme
import com.wisdomtower.academy.ui.theme.WisdomCyan

/**
 * Match HUD (docs/GAMES_FEEL_PLAN.md slice M3): progress bar on top with a streak chip at its end.
 * The chip shows from a streak of 2 and pops each time the streak grows. Its space is always
 * reserved so the bar does not jump.
 */
@Composable
internal fun MatchProgressBar(
    matched: Int,
    total: Int,
    streak: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val target = if (total <= 0) 0f else (matched.toFloat() / total).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(if (reduceMotion) 0 else 350),
        label = "matchProgress"
    )
    val barShape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(11.dp)
                .clip(barShape)
                .background(Color(0x26FFFFFF))
                .border(1.dp, Color(0x3322E0FF), barShape)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(barShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(WisdomCyan, GameTheme.correct, Color(0xFFA7F3D0))
                        )
                    )
            )
            // Top glass specular highlight across the progress track
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.widthIn(min = 56.dp), contentAlignment = Alignment.CenterEnd) {
            StreakChip(streak = streak, reduceMotion = reduceMotion)
        }
    }
}

@Composable
private fun StreakChip(streak: Int, reduceMotion: Boolean) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(streak) {
        if (streak >= 2 && !reduceMotion) {
            pop.snapTo(1.38f)
            pop.animateTo(1f, tween(240))
        } else {
            pop.snapTo(1f)
        }
    }
    if (streak < 2) return
    val shape = RoundedCornerShape(12.dp)
    val hot = streak >= 4
    val accent = if (hot) Color(0xFFFB7185) else GameTheme.amber
    val bgBrush = if (hot) {
        Brush.verticalGradient(listOf(Color(0x55F43F5E), Color(0x33FB923C)))
    } else {
        Brush.verticalGradient(listOf(Color(0x44FFB020), Color(0x22D97706)))
    }
    Text(
        text = "x$streak",
        color = accent,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clip(shape)
            .background(bgBrush)
            .border(1.5.dp, accent, shape)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}
