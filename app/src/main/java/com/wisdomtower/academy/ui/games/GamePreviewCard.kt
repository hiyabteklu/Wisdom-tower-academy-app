package com.wisdomtower.academy.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDark
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.markOrigin
import com.wisdomtower.academy.ui.theme.rememberWisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomPressable

/**
 * Course-hub preview card for Wisdom Defense and Match.
 * Matches [com.wisdomtower.academy.ui.packages.OpenCard] labeled-cover dimensions, corner radius,
 * 16:9 artwork frame, and "Open" button, with Compose Canvas artwork and chapter count underneath.
 */
@Composable
fun GamePreviewCard(
    game: String,
    chapterCount: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val night = AppThemeMode.isDark
    @Suppress("UNUSED_VARIABLE")
    val reduceMotion = LocalReduceMotion.current // Static artwork respects reduced-motion preference.

    val isDefense = game == GameSetsRepository.GAME_DEFENSE
    val title = if (isDefense) "Wisdom Defense" else "Match"
    val statusLine = when {
        chapterCount == null -> "\u00A0"
        chapterCount <= 0 -> "Coming soon"
        chapterCount == 1 -> "1 chapter"
        else -> "$chapterCount chapters"
    }

    val openFill = if (night) WisdomCyan.copy(alpha = 0.12f) else WisdomCyan
    val openEdge = if (night) WisdomCyan.copy(alpha = 0.50f) else WisdomCyan
    val openText = if (night) WisdomCyan else WisdomDarkOnCyan
    val cardSource = rememberWisdomCardSource()
    val markedClick: () -> Unit = {
        cardSource.markOrigin()
        onClick()
    }
    val cornerRadius = metrics.cardCornerRadius
    val buttonRadius = (cornerRadius.value * 0.65f).coerceIn(8f, 12f).dp
    val buttonShape = RoundedCornerShape(buttonRadius)
    val accessibleLabel = if (chapterCount == null) "Open $title" else "Open $title, $statusLine"

    WisdomGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .wisdomCardSource(cardSource),
        cornerRadius = cornerRadius,
        onClick = markedClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(WisdomDark)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawGameCardBackdrop()
                    if (isDefense) {
                        drawDefenseArtwork()
                    } else {
                        drawMatchArtwork()
                    }
                    // Subtle bottom band echoing CodeCover cards without cluttering the artwork.
                    val bandHeight = size.height * 0.24f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC0D1116)),
                            startY = size.height - bandHeight * 1.4f,
                            endY = size.height
                        )
                    )
                    drawRect(
                        color = Color(0xFF8C6E3B).copy(alpha = 0.72f),
                        topLeft = Offset(0f, size.height - bandHeight * 0.92f),
                        size = Size(size.width, bandHeight * 0.08f)
                    )
                }
                Text(
                    text = title.uppercase(),
                    fontFamily = OutfitFontFamily,
                    fontSize = 11.5.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFF1F5F8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(buttonShape)
                        .background(openFill)
                        .border(BorderStroke(1.dp, openEdge), buttonShape)
                        .semantics { contentDescription = accessibleLabel }
                        .wisdomPressable(
                            shape = buttonShape,
                            haptic = WisdomHaptic.Tick,
                            role = Role.Button,
                            minPhysicalHit = 0.dp,
                            onClick = markedClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Open",
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.5.sp.atLeastPhysicalSp(12f),
                        fontWeight = FontWeight.SemiBold,
                        color = openText,
                        maxLines = 1,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
                Text(
                    text = statusLine,
                    fontSize = 11.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Medium,
                    color = if (chapterCount != null && chapterCount > 0) WisdomCyan.copy(alpha = 0.88f) else WisdomMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawGameCardBackdrop() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF14181E), Color(0xFF1E242B), Color(0xFF12161B)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    // Soft diagonal sheen matching the app's brushed dark cover feel.
    val step = size.width * 0.08f
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(
            color = Color.White.copy(alpha = 0.035f),
            start = Offset(x, 0f),
            end = Offset(x + size.height * 0.7f, size.height),
            strokeWidth = size.width * 0.008f
        )
        x += step
    }
}

/** Still Canvas artwork: tower silhouette, curved protective shield, and incoming shot streaks. */
private fun DrawScope.drawDefenseArtwork() {
    val w = size.width
    val h = size.height
    val groundY = h * 0.76f
    val towerX = w * 0.27f

    // Subtle horizon baseline
    drawLine(
        color = Color(0xFF9AA7B4).copy(alpha = 0.28f),
        start = Offset(w * 0.08f, groundY),
        end = Offset(w * 0.92f, groundY),
        strokeWidth = h * 0.015f,
        cap = StrokeCap.Round
    )

    // Tower base & shaft
    val towerPath = Path().apply {
        moveTo(towerX - w * 0.075f, groundY)
        lineTo(towerX - w * 0.052f, h * 0.26f)
        lineTo(towerX + w * 0.052f, h * 0.26f)
        lineTo(towerX + w * 0.075f, groundY)
        close()
    }
    drawPath(
        path = towerPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFC8D3DC), Color(0xFF6B7785)),
            startY = h * 0.24f,
            endY = groundY
        )
    )
    // Battlement crown
    val capW = w * 0.135f
    val capH = h * 0.08f
    drawRoundRect(
        color = Color(0xFFDDE5EC),
        topLeft = Offset(towerX - capW / 2f, h * 0.20f),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(h * 0.02f, h * 0.02f)
    )
    // Tower window
    drawRoundRect(
        color = Color(0xFF1A232B),
        topLeft = Offset(towerX - w * 0.018f, h * 0.36f),
        size = Size(w * 0.036f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.018f, w * 0.018f)
    )
    drawRoundRect(
        color = Color(0xFF7AD7D9).copy(alpha = 0.72f),
        topLeft = Offset(towerX - w * 0.012f, h * 0.38f),
        size = Size(w * 0.024f, h * 0.095f),
        cornerRadius = CornerRadius(w * 0.012f, w * 0.012f)
    )

    // Protective shield arc in front of the tower
    val shieldRectSize = Size(w * 0.22f, h * 0.56f)
    val shieldTopLeft = Offset(w * 0.33f, h * 0.17f)
    drawArc(
        color = Color(0xFF7AD7D9).copy(alpha = 0.20f),
        startAngle = -68f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = shieldTopLeft,
        size = shieldRectSize,
        style = Stroke(width = w * 0.030f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xFF9BE6E8).copy(alpha = 0.85f),
        startAngle = -68f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = shieldTopLeft,
        size = shieldRectSize,
        style = Stroke(width = w * 0.014f, cap = StrokeCap.Round)
    )

    // Incoming shots arcing toward the shield
    val shots = listOf(
        Triple(Offset(w * 0.88f, h * 0.21f), Offset(w * 0.56f, h * 0.31f), 1.0f),
        Triple(Offset(w * 0.84f, h * 0.44f), Offset(w * 0.57f, h * 0.47f), 0.78f),
        Triple(Offset(w * 0.90f, h * 0.63f), Offset(w * 0.55f, h * 0.59f), 0.62f)
    )
    shots.forEach { (start, end, alpha) ->
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color(0xFFB5C4D1).copy(alpha = alpha * 0.72f), Color(0xFFE7EEF4).copy(alpha = alpha)),
                start = start,
                end = end
            ),
            start = start,
            end = end,
            strokeWidth = h * 0.022f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFEAF2F6).copy(alpha = alpha),
            radius = h * 0.026f,
            center = end
        )
        drawCircle(
            color = Color(0xFF7AD7D9).copy(alpha = alpha * 0.42f),
            radius = h * 0.052f,
            center = end,
            style = Stroke(width = h * 0.012f)
        )
    }
}

/** Still Canvas artwork: two flipped cards joined by a curved matching line. */
private fun DrawScope.drawMatchArtwork() {
    val w = size.width
    val h = size.height
    val cardW = w * 0.24f
    val cardH = h * 0.46f
    val leftCenter = Offset(w * 0.29f, h * 0.43f)
    val rightCenter = Offset(w * 0.71f, h * 0.43f)

    // Connecting curve between the two matched cards
    val linkPath = Path().apply {
        moveTo(leftCenter.x + cardW * 0.34f, leftCenter.y)
        cubicTo(
            w * 0.44f, h * 0.16f,
            w * 0.56f, h * 0.70f,
            rightCenter.x - cardW * 0.34f, rightCenter.y
        )
    }
    drawPath(
        path = linkPath,
        color = Color(0xFF7AD7D9).copy(alpha = 0.24f),
        style = Stroke(width = h * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = linkPath,
        color = Color(0xFF9BE6E8).copy(alpha = 0.90f),
        style = Stroke(width = h * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Left flipped card
    rotate(degrees = -9f, pivot = leftCenter) {
        val topLeft = Offset(leftCenter.x - cardW / 2f, leftCenter.y - cardH / 2f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF28313A), Color(0xFF1D242B)),
                startY = topLeft.y,
                endY = topLeft.y + cardH
            ),
            topLeft = topLeft,
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFF9BE6E8).copy(alpha = 0.55f),
            topLeft = topLeft,
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
            style = Stroke(width = h * 0.015f)
        )
        // Card text-line glyphs
        drawLine(
            color = Color(0xFFE6EDF3).copy(alpha = 0.85f),
            start = Offset(topLeft.x + cardW * 0.22f, topLeft.y + cardH * 0.36f),
            end = Offset(topLeft.x + cardW * 0.78f, topLeft.y + cardH * 0.36f),
            strokeWidth = h * 0.026f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFA2B1BE).copy(alpha = 0.70f),
            start = Offset(topLeft.x + cardW * 0.22f, topLeft.y + cardH * 0.56f),
            end = Offset(topLeft.x + cardW * 0.64f, topLeft.y + cardH * 0.56f),
            strokeWidth = h * 0.022f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF7AD7D9).copy(alpha = 0.70f),
            start = Offset(topLeft.x + cardW * 0.22f, topLeft.y + cardH * 0.73f),
            end = Offset(topLeft.x + cardW * 0.50f, topLeft.y + cardH * 0.73f),
            strokeWidth = h * 0.020f,
            cap = StrokeCap.Round
        )
    }

    // Right flipped card
    rotate(degrees = 9f, pivot = rightCenter) {
        val topLeft = Offset(rightCenter.x - cardW / 2f, rightCenter.y - cardH / 2f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF28313A), Color(0xFF1D242B)),
                startY = topLeft.y,
                endY = topLeft.y + cardH
            ),
            topLeft = topLeft,
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFC4CFD8).copy(alpha = 0.55f),
            topLeft = topLeft,
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
            style = Stroke(width = h * 0.015f)
        )
        // Matching symbol ring + check mark glyph
        val symCenter = Offset(rightCenter.x, topLeft.y + cardH * 0.42f)
        drawCircle(
            color = Color(0xFF7AD7D9).copy(alpha = 0.25f),
            radius = cardW * 0.24f,
            center = symCenter
        )
        drawCircle(
            color = Color(0xFF9BE6E8).copy(alpha = 0.85f),
            radius = cardW * 0.24f,
            center = symCenter,
            style = Stroke(width = h * 0.016f)
        )
        val check = Path().apply {
            moveTo(symCenter.x - cardW * 0.11f, symCenter.y)
            lineTo(symCenter.x - cardW * 0.02f, symCenter.y + cardW * 0.09f)
            lineTo(symCenter.x + cardW * 0.12f, symCenter.y - cardW * 0.08f)
        }
        drawPath(
            path = check,
            color = Color(0xFFEAF3F5),
            style = Stroke(width = h * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = Color(0xFFA2B1BE).copy(alpha = 0.72f),
            start = Offset(topLeft.x + cardW * 0.24f, topLeft.y + cardH * 0.76f),
            end = Offset(topLeft.x + cardW * 0.76f, topLeft.y + cardH * 0.76f),
            strokeWidth = h * 0.020f,
            cap = StrokeCap.Round
        )
    }

    // Link anchor dots
    drawCircle(
        color = Color(0xFFEAF3F5),
        radius = h * 0.028f,
        center = Offset(leftCenter.x + cardW * 0.34f, leftCenter.y)
    )
    drawCircle(
        color = Color(0xFFEAF3F5),
        radius = h * 0.028f,
        center = Offset(rightCenter.x - cardW * 0.34f, rightCenter.y)
    )
}
