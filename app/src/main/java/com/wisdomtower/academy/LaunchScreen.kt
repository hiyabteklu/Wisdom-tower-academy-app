package com.wisdomtower.academy

// SPLASH_S3: branded launch screen on a SOLID canvas (never see-through, even in transparent theme).
// Soft glow, large breathing logo in one thin ring, wordmark, one quiet tagline.
// A hairline progress line shows only when the caller passes real progress.

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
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
    val reduceMotion = com.wisdomtower.academy.ui.theme.LocalReduceMotion.current
    val isDark = AppThemeMode.isDark

    val canvas = if (isDark) Color(0xFF0B1220) else Color(0xFFF8F5EE)
    val glow = if (isDark) Color(0xFF34D399).copy(alpha = 0.13f) else Color(0xFF059669).copy(alpha = 0.10f)
    val nameColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val lineColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val trackColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.10f)
    val fillColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val animatedFraction by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 320, easing = FastOutSlowInEasing),
        label = "launchProgressFraction"
    )

    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            appear.snapTo(1f)
        } else {
            appear.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
    }

    var lineIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2600)
            lineIndex = (lineIndex + 1) % launchLines.size
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(canvas)
            .background(
                Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    radius = 900f
                )
            )
            .systemBarsPadding()
            .semantics { contentDescription = "Wisdom Tower Academy, loading" }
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
        val loaderSize = if (compact) 150.dp else 200.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = appear.value
                    scaleX = 0.94f + 0.06f * appear.value
                    scaleY = 0.94f + 0.06f * appear.value
                },
                contentAlignment = Alignment.Center
            ) {
                BrandSplashLoader(size = loaderSize)
            }

            Spacer(modifier = Modifier.height(if (compact) 20.dp else 30.dp))

            Column(
                modifier = Modifier.graphicsLayer { alpha = appear.value },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Wisdom Tower",
                    fontFamily = OutfitFontFamily,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = nameColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ACADEMY",
                    fontFamily = OutfitFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 6.sp,
                    color = subColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 18.dp else 28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 26.dp)
                    .graphicsLayer { alpha = appear.value },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = lineIndex,
                    animationSpec = tween(800),
                    label = "launchLine"
                ) { index ->
                    Text(
                        text = launchLines[index],
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = lineColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (progress != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(trackColor)
                        .graphicsLayer { alpha = appear.value }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction)
                            .fillMaxHeight()
                            .background(fillColor)
                    )
                }
            }
        }
    }
}
