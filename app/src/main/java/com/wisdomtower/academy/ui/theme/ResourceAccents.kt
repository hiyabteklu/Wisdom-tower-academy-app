package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shared Motion constants for Part 1 (Other Resources), Part 2 (Progress Tracker),
 * and Part 3 (Pull-to-Refresh). Respects [LocalReduceMotion] in all helper composables.
 */
object Motion {
    const val FastMs = 150
    const val MediumMs = 350
    const val SlowMs = 900
    const val GaugeMs = 1050
    const val ShimmerSweepMs = 6000
    const val StaggerBarMs = 60L

    val Decelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val PressSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 460f)
    val BarSpring = spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
}

/**
 * Saturated, tasteful (never neon) category gradient tokens for Other Resources
 * and matching full guide screens. Readable in Night, Day, and Transparent modes.
 */
data class ResourceAccent(
    val id: String,
    val start: Color,
    val end: Color,
    val lightStart: Color = start,
    val lightEnd: Color = end
) {
    val activeStart: Color
        get() = if (AppThemeMode.isDark) start else lightStart

    val activeEnd: Color
        get() = if (AppThemeMode.isDark) end else lightEnd

    fun gradient(): Brush = Brush.linearGradient(listOf(activeStart, activeEnd))

    fun softTintBrush(alphaTop: Float = if (AppThemeMode.isDark) 0.16f else 0.12f, alphaBottom: Float = if (AppThemeMode.isDark) 0.06f else 0.04f): Brush =
        Brush.linearGradient(
            colors = listOf(
                activeStart.copy(alpha = alphaTop),
                activeEnd.copy(alpha = alphaBottom)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )

    fun borderBrush(pressed: Boolean = false): Brush {
        val alpha = if (pressed) 0.72f else if (AppThemeMode.isDark) 0.38f else 0.34f
        return Brush.linearGradient(
            listOf(activeStart.copy(alpha = alpha), activeEnd.copy(alpha = alpha * 0.65f))
        )
    }

    /** Readable foreground text/icon accent guaranteed against glass fill in Night and Day. */
    val readableInk: Color
        get() = if (AppThemeMode.isDark) activeStart else activeEnd

    /** Contrast-safe ink for text/icons rendered ON TOP of the filled gradient chip. */
    val onGradient: Color
        get() {
            val midLum = (activeStart.luminance() + activeEnd.luminance()) * 0.5f
            return if (midLum > 0.52f) Color(0xFF0F172A) else Color.White
        }
}

object ResourceAccents {
    val StudyTechniques = ResourceAccent(
        id = "study-techniques",
        start = Color(0xFFFFB347),
        end = Color(0xFFFF8A3D),
        lightStart = Color(0xFFF59E0B),
        lightEnd = Color(0xFFEA580C)
    )
    val CampusLife = ResourceAccent(
        id = "campus-life",
        start = Color(0xFF34D399),
        end = Color(0xFF10B981),
        lightStart = Color(0xFF10B981),
        lightEnd = Color(0xFF047857)
    )
    val Universities = ResourceAccent(
        id = "universities",
        start = Color(0xFF4CC9F0),
        end = Color(0xFF4361EE),
        lightStart = Color(0xFF0EA5E9),
        lightEnd = Color(0xFF2563EB)
    )
    val Departments = ResourceAccent(
        id = "departments",
        start = Color(0xFFA78BFA),
        end = Color(0xFF7C3AED),
        lightStart = Color(0xFF8B5CF6),
        lightEnd = Color(0xFF6D28D9)
    )
    val Scholarships = ResourceAccent(
        id = "scholarships",
        start = Color(0xFFFACC15),
        end = Color(0xFFF59E0B),
        lightStart = Color(0xFFEAB308),
        lightEnd = Color(0xFFB45309)
    )
    val SuccessStories = ResourceAccent(
        id = "success-stories",
        start = Color(0xFFFB7185),
        end = Color(0xFFF43F5E),
        lightStart = Color(0xFFF43F5E),
        lightEnd = Color(0xFFBE123C)
    )
    val StudentStory = ResourceAccent(
        id = "student-story",
        start = Color(0xFF2DD4BF),
        end = Color(0xFF38BDF8),
        lightStart = Color(0xFF0D9488),
        lightEnd = Color(0xFF0284C7)
    )
    val GoldHighlight = Color(0xFFFACC15)
    val GoldDeep = Color(0xFFF59E0B)
    val BrandCyan = Color(0xFF22D3EE)
    val BrandTeal = Color(0xFF0D9488)

    private val customPalette = listOf(
        Universities,
        Departments,
        CampusLife,
        StudyTechniques,
        SuccessStories,
        Scholarships
    )

    fun forKey(raw: String): ResourceAccent {
        val k = raw.trim().lowercase(Locale.US)
        return when {
            k.contains("study") || k.contains("tip") || k.contains("technique") || k.contains("prep") -> StudyTechniques
            k.contains("campus") || k.contains("life") || k.contains("freshman-guide") -> CampusLife
            k.contains("universit") || k.contains("uni") -> Universities
            k.contains("department") || k.contains("dept") || k.contains("major") -> Departments
            k.contains("scholar") || k.contains("grant") || k.contains("bursar") -> Scholarships
            k.contains("success") || k.contains("stor") -> SuccessStories
            k.contains("student-story") || k.contains("featured") -> StudentStory
            else -> {
                val idx = ((k.hashCode().toLong() and 0x7FFFFFFFL) % customPalette.size).toInt()
                customPalette[idx]
            }
        }
    }
}

/**
 * Reusable filled gradient icon chip with an optional subtle shimmer sweep every ~6s.
 * Respects [LocalReduceMotion].
 */
@Composable
fun AccentGradientChip(
    icon: ImageVector,
    accent: ResourceAccent,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 12.dp,
    shimmer: Boolean = true,
    contentDescription: String? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(cornerRadius)
    val shimmerOffset = if (shimmer && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "chipShimmer")
        transition.animateFloat(
            initialValue = -1.2f,
            targetValue = 3.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = Motion.ShimmerSweepMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "chipShimmerOffset"
        ).value
    } else {
        -2f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accent.gradient()),
        contentAlignment = Alignment.Center
    ) {
        if (shimmer && !reduceMotion && shimmerOffset in -0.8f..1.8f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bandWidth = this.size.width * 0.48f
                val startX = shimmerOffset * this.size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, this.size.height)
                    )
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent.onGradient,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Small tinted pill showing a count or quick tag (e.g., "4 guides", "583.03 / 600", "45 campuses"). */
@Composable
fun CountPill(
    text: String,
    accent: ResourceAccent,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val shape = RoundedCornerShape(999.dp)
    val bg = if (filled) {
        accent.gradient()
    } else {
        Brush.linearGradient(
            listOf(
                accent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.18f else 0.13f),
                accent.activeEnd.copy(alpha = if (AppThemeMode.isDark) 0.12f else 0.08f)
            )
        )
    }
    val fg = if (filled) accent.onGradient else accent.readableInk
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (filled) Color.White.copy(alpha = 0.2f) else accent.activeStart.copy(alpha = 0.30f)
                ),
                shape = shape
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.sp.atLeastPhysicalSp(10.5f),
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pressable card container with 0.97 spring press scale, subtle haptic tick, accent border glow,
 * and optional ripple.
 */
@Composable
fun PressableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    pressScaleTarget: Float = 0.97f,
    rippleColor: Color = WisdomCyan.copy(alpha = 0.16f),
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable (pressed: Boolean) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val hapticsView = LocalView.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressScaleTarget else 1f,
        animationSpec = if (reduceMotion) snap() else Motion.PressSpring,
        label = "pressableCardScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = rippleColor),
                role = Role.Button,
                onClick = {
                    performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                    onClick()
                }
            )
    ) {
        content(pressed)
    }
}

/**
 * Subtle shimmer placeholder skeleton shown ONLY on true first install (no cached data yet).
 */
@Composable
fun ShimmerSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val baseColor = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val peakColor = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)

    if (reduceMotion) {
        Box(modifier = modifier.clip(shape).background(baseColor))
        return
    }

    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonShift"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(baseColor, peakColor, baseColor),
                    start = Offset(shift * 500f, 0f),
                    end = Offset(shift * 500f + 320f, 180f)
                )
            )
    )
}

/**
 * Tabular/monospaced count-up text that animates from its PREVIOUS value to the new target
 * (never resets to 0 on refresh). Respects [LocalReduceMotion].
 */
@Composable
fun AnimatedCounter(
    targetValue: Float,
    modifier: Modifier = Modifier,
    durationMs: Int = Motion.SlowMs,
    color: Color = WisdomInk,
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    fontFamily: androidx.compose.ui.text.font.FontFamily = OutfitFontFamily,
    formatter: (Float) -> String = { it.roundToInt().toString() },
    onFinished: (() -> Unit)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduceMotion) targetValue else 0f) }
    var lastTarget by remember { mutableFloatStateOf(if (reduceMotion) targetValue else 0f) }

    LaunchedEffect(targetValue, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(targetValue)
            lastTarget = targetValue
            onFinished?.invoke()
        } else {
            // Animate from current animated value (never reset to 0 on refresh)
            if (anim.value != targetValue) {
                anim.animateTo(
                    targetValue = targetValue,
                    animationSpec = tween(durationMillis = durationMs, easing = Motion.Decelerate)
                )
                lastTarget = targetValue
                onFinished?.invoke()
            } else if (lastTarget == targetValue) {
                onFinished?.invoke()
            }
        }
    }

    Text(
        text = formatter(anim.value),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = 1,
        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        modifier = modifier
    )
}

/**
 * Circular animated gauge (used directly or by StatusRing) sweeping smoothly over 900–1200ms
 * with rounded stroke caps, soft halo glow, and synchronized count-up tabular digits.
 */
@Composable
fun AnimatedGauge(
    value: Float?,
    color: Color,
    modifier: Modifier = Modifier,
    diameter: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    textSize: TextUnit = 14.sp,
    durationMs: Int = Motion.GaugeMs,
    centerText: String? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val target = (value ?: 0f).coerceIn(0f, 1f)
    val anim = remember { Animatable(if (reduceMotion) target else 0f) }

    LaunchedEffect(value, reduceMotion) {
        val next = (value ?: 0f).coerceIn(0f, 1f)
        if (reduceMotion || value == null) {
            anim.snapTo(next)
        } else {
            anim.animateTo(
                targetValue = next,
                animationSpec = tween(durationMillis = durationMs, easing = Motion.Decelerate)
            )
        }
    }

    val hasData = value != null
    val displayedPct = (anim.value.coerceIn(0f, 1f) * 100f).roundToInt()
    val text = centerText ?: if (!hasData) "—" else "$displayedPct%"

    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val half = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(half, half)

            // Track ring
            drawArc(
                color = color.copy(alpha = if (hasData) 0.18f else 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            // Soft outer glow under active sweep
            if (hasData && anim.value > 0.005f) {
                drawArc(
                    color = color.copy(alpha = if (AppThemeMode.isDark) 0.22f else 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f * anim.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * anim.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = text,
            fontSize = textSize,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

/** One bar entry for [AnimatedBarChart]. */
data class BarChartEntry(
    val label: String,
    val value: Float,
    val valueLabel: String = "",
    val highlighted: Boolean = false
)

/**
 * Animated vertical bar chart with staggered 60ms entrance, spring height morphing on tab switches,
 * and an optional daily goal line that draws left-to-right.
 */
@Composable
fun AnimatedBarChart(
    entries: List<BarChartEntry>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    barColor: Color = ResourceAccents.BrandCyan,
    barColorEnd: Color = ResourceAccents.BrandTeal,
    goalFraction: Float? = null,
    goalLabel: String? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val maxVal = remember(entries) { entries.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f }
    val goalLineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(goalFraction, reduceMotion) {
        if (goalFraction != null && goalFraction > 0f) {
            if (reduceMotion) goalLineProgress.snapTo(1f)
            else {
                goalLineProgress.snapTo(0f)
                goalLineProgress.animateTo(1f, tween(520, delayMillis = 160, easing = Motion.Decelerate))
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth().height(height)) {
        if (goalFraction != null && goalFraction in 0.05f..0.98f) {
            val lineColor = WisdomAccentAmber.copy(alpha = 0.72f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(bottom = 22.dp, top = 16.dp)
            ) {
                val y = size.height * (1f - goalFraction)
                val endX = size.width * goalLineProgress.value
                drawLine(
                    color = lineColor,
                    start = Offset(0f, y),
                    end = Offset(endX, y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (!goalLabel.isNullOrBlank()) {
                Text(
                    text = goalLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomAccentAmber,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            entries.forEachIndexed { index, entry ->
                val targetFrac = (entry.value / maxVal).coerceIn(0f, 1f)
                val barAnim = remember(index) { Animatable(if (reduceMotion) targetFrac else 0f) }
                LaunchedEffect(targetFrac, reduceMotion) {
                    if (reduceMotion) {
                        barAnim.snapTo(targetFrac)
                    } else {
                        delay(minOf(index, 12) * Motion.StaggerBarMs)
                        barAnim.animateTo(targetValue = targetFrac, animationSpec = Motion.BarSpring)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val minBarPx = if (entry.value > 0f) 6.dp.toPx() else 2.dp.toPx()
                            val barHeightPx = (size.height * barAnim.value).coerceAtLeast(minBarPx)
                            val barWidth = (size.width * 0.68f).coerceAtMost(24.dp.toPx())
                            val x = (size.width - barWidth) / 2f
                            val y = size.height - barHeightPx
                            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            if (entry.value > 0f) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            if (entry.highlighted) barColor else barColor.copy(alpha = 0.85f),
                                            if (entry.highlighted) barColorEnd else barColorEnd.copy(alpha = 0.60f)
                                        ),
                                        startY = y,
                                        endY = size.height
                                    ),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeightPx),
                                    cornerRadius = radius
                                )
                            } else {
                                drawRoundRect(
                                    color = WisdomInk.copy(alpha = 0.10f),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeightPx),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                    Text(
                        text = entry.label,
                        fontSize = 10.sp.atLeastPhysicalSp(9.5f),
                        fontWeight = if (entry.highlighted) FontWeight.Bold else FontWeight.Medium,
                        color = if (entry.highlighted) WisdomInk else WisdomMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
    }
}

/** Thin reading progress bar drawn directly under the top bar on guide/article screens. */
@Composable
fun ReadingProgressBar(
    progress: () -> Float,
    accent: ResourceAccent,
    modifier: Modifier = Modifier
) {
    val activeBrush = accent.gradient()
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
    ) {
        val frac = progress().coerceIn(0f, 1f)
        if (frac > 0f) {
            drawRect(
                color = WisdomInk.copy(alpha = 0.08f),
                size = size
            )
            drawRect(
                brush = activeBrush,
                size = Size(width = size.width * frac, height = size.height)
            )
        }
    }
}
