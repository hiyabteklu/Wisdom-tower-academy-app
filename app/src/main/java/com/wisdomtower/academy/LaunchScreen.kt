package com.wisdomtower.academy

// SPLASH_S1_V4: minimal centered launch screen. Low-opacity silver & muted green palette,
// progress HUD centered directly beneath the spinner and tagline (no bold cyan on black).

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.delay

private val launchLines = listOf(
    "There's a better way to learn",
    "Videos, notes, exams. One tap.",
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
    val isDark = AppThemeMode.isDark

    val trackColor = if (isDark) Color.White.copy(alpha = 0.08f) else WisdomInk.copy(alpha = 0.09f)
    val fillBrush = if (isDark) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF34D399).copy(alpha = 0.36f),
                Color(0xFFCBD5E1).copy(alpha = 0.68f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF059669).copy(alpha = 0.42f),
                Color(0xFF475569).copy(alpha = 0.62f)
            )
        )
    }
    val pctColor = if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.78f) else Color(0xFF334155).copy(alpha = 0.85f)
    val stageColor = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.78f) else WisdomMuted.copy(alpha = 0.86f)
    val titleColor = if (isDark) Color(0xFFE2E8F0) else WisdomInk

    val transition = rememberInfiniteTransition(label = "launchScreen")
    val fallbackRamp by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "launchFallbackRamp"
    )

    val rawFraction = (progress ?: fallbackRamp).coerceIn(0.05f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "launchProgressFraction"
    )
    val percentInt = (animatedFraction * 100f).toInt().coerceIn(1, 100)
    val resolvedStage = stageText ?: when {
        percentInt < 28 -> "Getting your videos ready"
        percentInt < 56 -> "Getting your notes ready"
        percentInt < 86 -> "Getting your exams ready"
        else -> "Almost ready"
    }

    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(1f)
        } else {
            appear.animateTo(
                1f,
                tween(
                    com.wisdomtower.academy.ui.theme.WisdomMotion.StandardMs,
                    easing = com.wisdomtower.academy.ui.theme.WisdomMotion.EnterEasing
                )
            )
        }
    }

    var lineIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2200)
            lineIndex = (lineIndex + 1) % launchLines.size
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .systemBarsPadding()
            .semantics { contentDescription = "Wisdom Tower Academy, loading $percentInt percent" }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 520.dp
        val haloSize = if (compact) (maxHeight * 0.34f).coerceIn(112.dp, 200.dp) else 200.dp
        val loaderSize = (haloSize * 0.66f).coerceIn(76.dp, 132.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .graphicsLayer {
                        alpha = appear.value
                        scaleX = 0.90f + 0.10f * appear.value
                        scaleY = 0.90f + 0.10f * appear.value
                    },
                contentAlignment = Alignment.Center
            ) {
                BrandSplashLoader(size = loaderSize)
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp),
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
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Minimal centered progress block right below the spinner & tagline
            Column(
                modifier = Modifier
                    .widthIn(max = 248.dp)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = appear.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(fillBrush)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resolvedStage.ifBlank { statusLabel },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = stageColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$percentInt%",
                        fontFamily = OutfitFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pctColor,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}
