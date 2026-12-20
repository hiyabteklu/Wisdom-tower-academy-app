package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
 * Cohesive obsidian / silver / muted-accent tokens for Other Resources and full guide screens.
 * No rainbow colors, no red, no bright neon. Readable in Night, Day, and Transparent modes.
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

    fun softTintBrush(
        alphaTop: Float = if (AppThemeMode.isDark) 0.10f else 0.08f,
        alphaBottom: Float = if (AppThemeMode.isDark) 0.03f else 0.02f
    ): Brush =
        Brush.linearGradient(
            colors = listOf(
                activeStart.copy(alpha = alphaTop),
                activeEnd.copy(alpha = alphaBottom)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )

    fun borderBrush(pressed: Boolean = false): Brush {
        val alpha = if (pressed) 0.42f else if (AppThemeMode.isDark) 0.18f else 0.16f
        return Brush.linearGradient(
            listOf(activeStart.copy(alpha = alpha), activeEnd.copy(alpha = alpha * 0.65f))
        )
    }

    /** Readable foreground text/icon accent guaranteed against glass fill in Night and Day. */
    val readableInk: Color
        get() = if (AppThemeMode.isDark) activeStart else activeEnd

    /** Contrast-safe ink for text/icons rendered ON TOP of a filled accent chip. */
    val onGradient: Color
        get() {
            val midLum = (activeStart.luminance() + activeEnd.luminance()) * 0.5f
            return if (midLum > 0.52f) Color(0xFF0F172A) else Color.White
        }
}

object ResourceAccents {
    // Unified refined silver/slate/low-opacity-sage/low-opacity-lavender palette (no rainbow, no red)
    val StudyTechniques = ResourceAccent(
        id = "study-techniques",
        start = Color(0xFFE2E8F0),
        end = Color(0xFF94A3B8),
        lightStart = Color(0xFF334155),
        lightEnd = Color(0xFF0F172A)
    )
    val CampusLife = ResourceAccent(
        id = "campus-life",
        start = Color(0xFFA7F3D0),
        end = Color(0xFF6EE7B7),
        lightStart = Color(0xFF047857),
        lightEnd = Color(0xFF065F46)
    )
    val Universities = ResourceAccent(
        id = "universities",
        start = Color(0xFFCBD5E1),
        end = Color(0xFF94A3B8),
        lightStart = Color(0xFF334155),
        lightEnd = Color(0xFF1E293B)
    )
    val Departments = ResourceAccent(
        id = "departments",
        start = Color(0xFFDDD6FE),
        end = Color(0xFFA78BFA),
        lightStart = Color(0xFF5B21B6),
        lightEnd = Color(0xFF4C1D95)
    )
    val Scholarships = ResourceAccent(
        id = "scholarships",
        start = Color(0xFFE2E8F0),
        end = Color(0xFF6EE7B7),
        lightStart = Color(0xFF334155),
        lightEnd = Color(0xFF065F46)
    )
    val SuccessStories = ResourceAccent(
        id = "success-stories",
        start = Color(0xFFD6D3D1),
        end = Color(0xFF94A3B8),
        lightStart = Color(0xFF334155),
        lightEnd = Color(0xFF1E293B)
    )
    val StudentStory = ResourceAccent(
        id = "student-story",
        start = Color(0xFFE2E8F0),
        end = Color(0xFF94A3B8),
        lightStart = Color(0xFF334155),
        lightEnd = Color(0xFF0F172A)
    )

    // Restrained champagne-silver and muted slate-teal accents (no screaming cyan or yellow)
    val GoldHighlight = Color(0xFFD6D3D1)
    val GoldDeep = Color(0xFF94A3B8)
    val BrandCyan = Color(0xFF94A3B8)
    val BrandTeal = Color(0xFF64748B)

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
 * Clean low-opacity glass icon chip with subtle hairline border matching the obsidian/silver app language.
 */
@Composable
fun AccentGradientChip(
    icon: ImageVector,
    accent: ResourceAccent,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 12.dp,
    shimmer: Boolean = false,
    contentDescription: String? = null
) {
    val isDark = AppThemeMode.isDark
    val shape = RoundedCornerShape(cornerRadius)
    val fillColor = if (isDark) {
        accent.activeStart.copy(alpha = 0.10f)
    } else {
        accent.activeEnd.copy(alpha = 0.08f)
    }
    val strokeColor = if (isDark) {
        accent.activeStart.copy(alpha = 0.18f)
    } else {
        accent.activeEnd.copy(alpha = 0.18f)
    }
    val tint = if (isDark) accent.activeStart else accent.activeEnd

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(fillColor)
            .border(BorderStroke(1.dp, strokeColor), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Small subtle glass pill showing a count or quick tag (e.g., "4 guides", "EUEE", "2018"). */
@Composable
fun CountPill(
    text: String,
    accent: ResourceAccent,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val isDark = AppThemeMode.isDark
    val shape = RoundedCornerShape(8.dp)
    val bg = when {
        filled && isDark -> Color.White.copy(alpha = 0.14f)
        filled -> WisdomInk.copy(alpha = 0.10f)
        isDark -> Color.White.copy(alpha = 0.06f)
        else -> WisdomInk.copy(alpha = 0.05f)
    }
    val stroke = when {
        filled && isDark -> Color.White.copy(alpha = 0.22f)
        filled -> WisdomInk.copy(alpha = 0.20f)
        isDark -> Color.White.copy(alpha = 0.11f)
        else -> WisdomInk.copy(alpha = 0.11f)
    }
    val fg = when {
        filled -> WisdomInk
        isDark -> Color(0xFFCBD5E1)
        else -> accent.readableInk
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, stroke), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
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
 * Pressable card container with 0.97 spring press scale, subtle haptic tick, and soft ripple.
 */
@Composable
fun PressableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    pressScaleTarget: Float = 0.97f,
    rippleColor: Color = Color.White.copy(alpha = 0.12f),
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
    val baseColor = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f)
    val peakColor = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.11f)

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
 * Crisp circular animated gauge (zero outer halo/sponge glow) sweeping smoothly over 900–1200ms
 * with clean stroke caps and synchronized tabular count-up digits.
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

            // Crisp background track ring
            drawArc(
                color = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.10f) else WisdomInk.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            // Crisp solid foreground sweep (no outer halo glow)
            if (hasData && anim.value > 0.005f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * anim.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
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

/** One bar entry for [AnimatedBarChart]. Set [focusValue] to draw a crisp stacked Focus + Other bar. */
data class BarChartEntry(
    val label: String,
    val value: Float,
    val valueLabel: String = "",
    val highlighted: Boolean = false,
    val focusValue: Float? = null
)

/**
 * Crisp animated vertical bar chart matching the original flat-bottom stacked bar design:
 * - Solid crisp fills (no pill rounding, no sponge gradient)
 * - Optional stacked [focusColor] bottom + [barColor] top when [BarChartEntry.focusValue] is provided
 * - Subtle 2dp top corners only, flat bottom resting cleanly on baseline
 * - Staggered 60ms spring entrance + optional thin amber daily-goal line drawing left-to-right
 */
@Composable
fun AnimatedBarChart(
    entries: List<BarChartEntry>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    barColor: Color = WisdomAccentSky,
    barColorEnd: Color = barColor,
    focusColor: Color = WisdomAccentEmerald,
    goalColor: Color = WisdomAccentAmber,
    goalFraction: Float? = null,
    goalLabel: String? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val maxVal = remember(entries) { entries.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f }
    val goalLineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val barPath = remember { Path() }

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
            val lineColor = goalColor.copy(alpha = 0.78f)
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
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }
            if (!goalLabel.isNullOrBlank()) {
                Text(
                    text = goalLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = goalColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (entries.size > 14) 2.dp else 8.dp),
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
                            val barWidth = (size.width * 0.72f).coerceAtMost(30.dp.toPx()).coerceAtLeast(2.dp.toPx())
                            val x = (size.width - barWidth) / 2f
                            val topRadiusPx = 2.dp.toPx().coerceAtMost(barWidth / 2f)
                            val topCorner = CornerRadius(topRadiusPx, topRadiusPx)

                            if (entry.value > 0f && barAnim.value > 0f) {
                                val minBarPx = 2.dp.toPx()
                                val totalHeightPx = (size.height * barAnim.value).coerceAtLeast(minBarPx)
                                val topY = size.height - totalHeightPx

                                val rawFocus = entry.focusValue?.coerceIn(0f, entry.value)
                                if (rawFocus != null && rawFocus > 0f) {
                                    val focusRatio = (rawFocus / entry.value).coerceIn(0f, 1f)
                                    val focusHeightPx = totalHeightPx * focusRatio
                                    val otherHeightPx = (totalHeightPx - focusHeightPx).coerceAtLeast(0f)

                                    if (otherHeightPx > 0.5f) {
                                        // Top segment: other study time with crisp 2dp top corners
                                        barPath.reset()
                                        barPath.addRoundRect(
                                            RoundRect(
                                                left = x,
                                                top = topY,
                                                right = x + barWidth,
                                                bottom = topY + otherHeightPx,
                                                topLeftCornerRadius = topCorner,
                                                topRightCornerRadius = topCorner,
                                                bottomRightCornerRadius = CornerRadius.Zero,
                                                bottomLeftCornerRadius = CornerRadius.Zero
                                            )
                                        )
                                        drawPath(path = barPath, color = barColor)

                                        // Bottom segment: solid flat focus time
                                        drawRect(
                                            color = focusColor,
                                            topLeft = Offset(x, size.height - focusHeightPx),
                                            size = Size(barWidth, focusHeightPx)
                                        )
                                    } else {
                                        // Entire bar is focus time: crisp 2dp top corners, flat bottom
                                        barPath.reset()
                                        barPath.addRoundRect(
                                            RoundRect(
                                                left = x,
                                                top = topY,
                                                right = x + barWidth,
                                                bottom = size.height,
                                                topLeftCornerRadius = topCorner,
                                                topRightCornerRadius = topCorner,
                                                bottomRightCornerRadius = CornerRadius.Zero,
                                                bottomLeftCornerRadius = CornerRadius.Zero
                                            )
                                        )
                                        drawPath(path = barPath, color = focusColor)
                                    }
                                } else {
                                    // Single solid crisp bar: 2dp top corners, flat bottom
                                    barPath.reset()
                                    barPath.addRoundRect(
                                        RoundRect(
                                            left = x,
                                            top = topY,
                                            right = x + barWidth,
                                            bottom = size.height,
                                            topLeftCornerRadius = topCorner,
                                            topRightCornerRadius = topCorner,
                                            bottomRightCornerRadius = CornerRadius.Zero,
                                            bottomLeftCornerRadius = CornerRadius.Zero
                                        )
                                    )
                                    drawPath(path = barPath, color = barColor)
                                }
                            } else {
                                // Empty day: crisp thin baseline tick
                                val emptyH = 2.dp.toPx()
                                drawRect(
                                    color = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.14f),
                                    topLeft = Offset(x, size.height - emptyH),
                                    size = Size(barWidth, emptyH)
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
    val activeColor = if (AppThemeMode.isDark) accent.activeStart.copy(alpha = 0.72f) else accent.activeEnd.copy(alpha = 0.72f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        val frac = progress().coerceIn(0f, 1f)
        if (frac > 0f) {
            drawRect(
                color = WisdomInk.copy(alpha = 0.08f),
                size = size
            )
            drawRect(
                color = activeColor,
                size = Size(width = size.width * frac, height = size.height)
            )
        }
    }
}
