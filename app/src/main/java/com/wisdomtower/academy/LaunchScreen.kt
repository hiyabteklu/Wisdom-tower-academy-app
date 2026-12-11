package com.wisdomtower.academy

// SPLASH_S1_V3: clean launch screen. No sparks, no glow (owner order 2026-12-02). Logo loader, rotating tagline, one-line HUD.

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.delay

private val launchLines = listOf(
    "There's a better way to learn",
    "Books, notes, exams. One tap.",
    "Your AI tutor, always ready.",
    "Grade 9 to graduation."
)

/**
 * Full-screen launch screen shown from the system splash hand-off until the app is ready.
 * Parameters are unchanged so the caller in MainActivity needs no edit.
 */
@Composable
fun AcademyLaunchScreen(
    modifier: Modifier = Modifier,
    statusLabel: String = "Setting up your workspace",
    progress: Float? = null,
    stageText: String? = null
) {
    val background = com.wisdomtower.academy.ui.theme.AppBackground.selected.base
    val reduceMotion = com.wisdomtower.academy.ui.theme.LocalReduceMotion.current

    val transition = rememberInfiniteTransition(label = "launchScreen")
    val fallbackRamp by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "launchFallbackRamp"
    )

    val rawFraction = (progress ?: fallbackRamp).coerceIn(0.05f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 240, easing = FastOutSlowInEasing),
        label = "launchProgressFraction"
    )
    val percentInt = (animatedFraction * 100f).toInt().coerceIn(1, 100)
    val resolvedStage = stageText ?: when {
        percentInt < 28 -> "Getting your books ready"
        percentInt < 56 -> "Getting your notes ready"
        percentInt < 86 -> "Getting your exams ready"
        else -> "Almost ready"
    }

    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(1f)
        } else {
            appear.animateTo(1f, tween(com.wisdomtower.academy.ui.theme.WisdomMotion.StandardMs, easing = com.wisdomtower.academy.ui.theme.WisdomMotion.EnterEasing))
        }
    }

    var lineIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            lineIndex = (lineIndex + 1) % launchLines.size
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .semantics { contentDescription = "Wisdom Tower Academy, loading $percentInt percent" }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        // Centre: logo loader + rotating line (plain, no glow)
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .graphicsLayer {
                        alpha = appear.value
                        scaleX = 0.85f + 0.15f * appear.value
                        scaleY = 0.85f + 0.15f * appear.value
                    },
                contentAlignment = Alignment.Center
            ) {
                BrandSplashLoader(size = 140.dp)
            }
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = lineIndex,
                    animationSpec = tween(600),
                    label = "launchLine"
                ) { index ->
                    Text(
                        text = launchLines[index],
                        fontFamily = OutfitFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // HUD sits well above the bottom edge; one line of text, percent never wraps
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 32.dp, end = 32.dp, top = 36.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$percentInt%",
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = WisdomCyan,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(WisdomInk.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(WisdomCyan.copy(alpha = 0.35f), WisdomCyan)
                            )
                        )
                )
            }
            Text(
                text = resolvedStage,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = WisdomMuted
            )
        }
    }
}
