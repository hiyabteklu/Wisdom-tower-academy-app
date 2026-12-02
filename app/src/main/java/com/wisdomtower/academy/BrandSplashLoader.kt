package com.wisdomtower.academy

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted

/**
 * The splash loader (neon rings, spinning gear ticks, animated brand logo in the middle) as a public composable, so
 * any screen can use the same loading animation as the app start. It is an exact copy of `CustomCenteredLoader` /
 * `FuturisticGearRings` in `MainActivity.kt` (those stay private there and are untouched). No text, no percent, no
 * card: draw it on top of whatever background the screen has.
 *
 * D7a (docs/DAY_MODE_PLAN.md, owner order 2026-10-19): by day the bright neon cyan (00E5FF) is almost invisible on the
 * ivory page, so the rings, ticks and arcs use the deep day colours of the Ivory & Navy palette (teal 0B7285, sky 0369A1,
 * indigo 4338CA, the same values as `WisdomLightPalette`). At night every colour below is the old literal, so night is
 * unchanged. The logo in the middle ([BrandLoader], the packed GIF) is not changed by this slice.
 */
@Composable
fun BrandSplashLoader(modifier: Modifier = Modifier, size: Dp = 110.dp) {
    val brandSize = size * (64f / 110f)
    // Read while composing, so the loader follows the Day / Night switch.
    val isDark = AppThemeMode.isDark
    val ringHairline = if (isDark) Color(0x3300E5FF) else Color(0x330B7285)
    val tickEven = if (isDark) Color(0xFF00E5FF) else Color(0xFF0B7285)
    val tickOdd = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val outerArcColors = if (isDark) {
        listOf(Color(0x0000E5FF), Color(0x5500E5FF), Color(0xFF00E5FF), Color(0xFF38BDF8))
    } else {
        listOf(Color(0x000B7285), Color(0x550B7285), Color(0xFF0B7285), Color(0xFF0369A1))
    }
    val innerArcColors = if (isDark) {
        listOf(Color(0x00818CF8), Color(0x55818CF8), Color(0xFF818CF8), Color(0xFF00E5FF))
    } else {
        listOf(Color(0x004338CA), Color(0x554338CA), Color(0xFF4338CA), Color(0xFF0B7285))
    }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        val transition = rememberInfiniteTransition(label = "brandSplashLoader")
        val fastSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fastSpin"
        )
        val gearSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gearSpin"
        )
        val counterSpin by transition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "counterSpin"
        )

        val numTicks = 16
        val tickInnerRatio = 0.68f
        val tickOuterRatio = 0.88f
        val tickWidth = 3.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerOffset = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.width / 2f - 3.dp.toPx()
            val innerRadius = outerRadius * 0.62f
            val rGearInner = outerRadius * tickInnerRatio
            val rGearOuter = outerRadius * tickOuterRatio
            val tickPx = tickWidth.toPx()

            drawCircle(
                color = ringHairline,
                radius = rGearInner,
                center = centerOffset,
                style = Stroke(width = 1.dp.toPx())
            )

            for (i in 0 until numTicks) {
                val tickAngle = gearSpin + (i * 360f / numTicks)
                val rad = Math.toRadians(tickAngle.toDouble())
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                val p1 = Offset(centerOffset.x + rGearInner * cos, centerOffset.y + rGearInner * sin)
                val p2 = Offset(centerOffset.x + rGearOuter * cos, centerOffset.y + rGearOuter * sin)
                val tickColor = if (i % 2 == 0) tickEven else tickOdd
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = tickPx,
                    cap = StrokeCap.Round
                )
            }

            drawArc(
                brush = Brush.sweepGradient(outerArcColors),
                startAngle = fastSpin,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - outerRadius, centerOffset.y - outerRadius),
                size = Size(outerRadius * 2, outerRadius * 2),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            drawArc(
                brush = Brush.sweepGradient(innerArcColors),
                startAngle = counterSpin,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - innerRadius, centerOffset.y - innerRadius),
                size = Size(innerRadius * 2, innerRadius * 2),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        BrandLoader(size = brandSize, showCard = false)
    }
}

/**
 * Full-screen designed launch screen that stays up from the moment the Android system SplashScreen hands off to
 * Compose until the app and Home screen are ready, with zero blank or transparent frames.
 * Respects Day / Dark mode and TalkBack accessibility.
 */
@Composable
fun AcademyLaunchScreen(
    modifier: Modifier = Modifier,
    statusLabel: String = "Preparing your academic workspace…",
    progress: Float? = null,
    stageText: String? = null
) {
    val isDark = AppThemeMode.isDark
    val bgTop = if (isDark) Color(0xFF040914) else Color(0xFFF5F8FC)
    val bgMid = if (isDark) Color(0xFF060B15) else Color(0xFFEEF3FA)
    val bgBottom = if (isDark) Color(0xFF0A1426) else Color(0xFFE5EDF8)

    val transition = rememberInfiniteTransition(label = "launchScreen")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "launchPulse"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "launchShimmer"
    )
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
    val animatedFraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "launchProgressFraction"
    )
    val percentInt = (animatedFraction * 100f).toInt().coerceIn(1, 100)
    val resolvedStage = stageText ?: when {
        percentInt < 28 -> "Verifying release & study vault…"
        percentInt < 56 -> "Indexing EUEE, Freshman & ECE modules…"
        percentInt < 86 -> "Synchronizing offline study engine…"
        else -> "Workspace ready — launching…"
    }

    val cyan = WisdomCyan
    val violet = WisdomAccentViolet
    val amber = WisdomAccentAmber

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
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
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        // Architectural background radar / orbital rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val c = Offset(size.width / 2f, size.height * 0.39f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = if (isDark) 0.16f else 0.12f),
                        violet.copy(alpha = if (isDark) 0.08f else 0.05f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = minDim * 0.62f * pulse
                ),
                radius = minDim * 0.62f * pulse,
                center = c
            )
            drawCircle(
                color = cyan.copy(alpha = 0.14f),
                radius = minDim * 0.33f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = violet.copy(alpha = 0.12f),
                radius = minDim * 0.45f,
                center = c,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge pill: "There's a better way to learn!"
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(CircleShape)
                    .background(cyan.copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, cyan.copy(alpha = 0.38f)), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(amber)
                )
                Text(
                    text = "There's a better way to learn!",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    color = cyan
                )
            }

            // Center emblem + brand title + discipline tags
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BrandSplashLoader(size = 162.dp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Wisdom Tower",
                        fontFamily = OutfitFontFamily,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Black,
                        color = WisdomInk,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "A C A D E M Y",
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        color = cyan,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "Grades 9–12 · EUEE · Remedial · Freshman · ECE Y1–Y5 · Exit Exam",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Prominent real-progress HUD card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(Color(0xE60B1528), Color(0xF2070E1C))
                            } else {
                                listOf(Color(0xF5FFFFFF), Color(0xEBF1F6FD))
                            }
                        )
                    )
                    .border(
                        BorderStroke(
                            1.2.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    cyan.copy(alpha = 0.55f),
                                    violet.copy(alpha = 0.45f),
                                    cyan.copy(alpha = 0.30f)
                                )
                            )
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            fontFamily = OutfitFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WisdomInk
                        )
                        Text(
                            text = resolvedStage,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cyan
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(cyan.copy(alpha = 0.14f))
                            .border(BorderStroke(1.dp, cyan.copy(alpha = 0.42f)), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$percentInt%",
                            fontFamily = OutfitFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = cyan
                        )
                    }
                }

                // High-impact glowing progress bar with live fill + subtle shimmer sweep
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(WisdomInk.copy(alpha = if (isDark) 0.12f else 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(cyan, violet, cyan)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.32f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = (shimmer * 1.4f - 0.2f) * size.width
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // 4-step milestone chips showing real startup progression
                val milestones = listOf(
                    "Core Engine" to 20,
                    "Catalog" to 45,
                    "Study Vault" to 75,
                    "Ready" to 95
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    milestones.forEach { (label, threshold) ->
                        val reached = percentInt >= threshold
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (reached) cyan.copy(alpha = 0.15f)
                                    else WisdomInk.copy(alpha = 0.05f)
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (reached) cyan.copy(alpha = 0.45f)
                                        else WisdomBorderWhite
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) cyan else WisdomMuted.copy(alpha = 0.45f))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (reached) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (reached) WisdomInk else WisdomMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
