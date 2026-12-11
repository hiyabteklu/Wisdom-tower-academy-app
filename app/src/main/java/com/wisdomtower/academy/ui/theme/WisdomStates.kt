package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * UI Polish Plan — Phase 1 (P1-B), Phase 3 (P3-I toast), & Phase 4 (P4-B count-up & check draw).
 * Shared loading skeletons, empty state, error state, glass pill toast, count-up helper, and 420 ms check draw.
 */

@Composable
fun WisdomSkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalWisdomGridMetrics.current.cardCornerRadius)
) {
    val reduceMotion = LocalReduceMotion.current
    val pulseAlpha = if (reduceMotion) {
        0.70f
    } else {
        val transition = rememberInfiniteTransition(label = "wisdomSkeleton")
        val value by transition.animateFloat(
            initialValue = 0.50f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wisdomSkeletonAlpha"
        )
        value
    }

    Box(
        modifier = modifier
            .graphicsLayer { alpha = pulseAlpha }
            .clip(shape)
            .background(WisdomColors.glass1)
            .border(BorderStroke(1.dp, WisdomColors.hairline), shape)
    )
}

/**
 * 2-column skeleton grid matching the exact compact card geometry (SPEC-DENSITY 4) so
 * loading -> loaded never causes a layout jump.
 */
@Composable
fun WisdomCardSkeletonGrid(
    rows: Int = 2,
    modifier: Modifier = Modifier
) {
    val metrics = LocalWisdomGridMetrics.current
    val cardShape = RoundedCornerShape(metrics.cardCornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin),
        verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.gridGap)
            ) {
                repeat(2) {
                    WisdomSkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(metrics.cardAspectRatio),
                        shape = cardShape
                    )
                }
            }
        }
    }
}

@Composable
fun WisdomEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .wisdomGlass(shape = RoundedCornerShape(WisdomRadius.Card))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = WisdomColors.inkMuted,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = WisdomType.section,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = WisdomType.body.copy(color = WisdomColors.inkMuted, fontSize = 13.sp, lineHeight = 19.sp),
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            WisdomButton(
                text = actionLabel,
                onClick = onAction,
                variant = WisdomButtonVariant.Glass
            )
        }
    }
}

@Composable
fun WisdomErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    isOffline: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .wisdomGlass(
                shape = RoundedCornerShape(WisdomRadius.Card),
                borderColor = WisdomColors.error.copy(alpha = 0.45f)
            )
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (isOffline) Icons.Filled.WifiOff else Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = if (isOffline) WisdomColors.highlight else WisdomColors.error,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isOffline) "You are offline" else "Could not load",
            style = WisdomType.section,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isOffline) {
                "Connect to the internet and try again. Downloaded materials remain in your Offline Vault."
            } else {
                message
            },
            style = WisdomType.body.copy(color = WisdomColors.inkMuted, fontSize = 13.sp, lineHeight = 19.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        WisdomButton(
            text = "Retry",
            onClick = onRetry,
            variant = WisdomButtonVariant.Primary
        )
    }
}

/**
 * Phase 4 (P4-B): Smooth once-per-visit integer count-up (600–700 ms decelerate).
 * Immediately returns [target] when reduce-motion is enabled.
 */
@Composable
fun rememberCountUp(
    target: Int,
    durationMs: Int = 650,
    key: Any = target
): Int {
    val reduceMotion = LocalReduceMotion.current
    val anim = remember(key) { Animatable(if (reduceMotion) target.toFloat() else 0f) }
    LaunchedEffect(key, target, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(target.toFloat())
        } else {
            anim.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = durationMs, easing = WisdomMotion.EnterEasing)
            )
        }
    }
    return anim.value.roundToInt()
}

/**
 * Phase 4 (P4-B): Clean 420 ms checkmark path draw for success moments (no confetti).
 */
@Composable
fun WisdomCheckDraw(
    modifier: Modifier = Modifier,
    color: Color = WisdomColors.success,
    size: Dp = 44.dp,
    strokeWidth: Dp = 3.5.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = WisdomMotion.EmphasizedMs, easing = WisdomMotion.EnterEasing)
            )
        }
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokePx = strokeWidth.toPx()
        // Soft circle track
        drawCircle(
            color = color.copy(alpha = 0.16f),
            radius = minOf(w, h) * 0.48f,
            center = Offset(w / 2f, h / 2f)
        )
        drawCircle(
            color = color.copy(alpha = 0.55f),
            radius = minOf(w, h) * 0.48f,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        val fullPath = Path().apply {
            moveTo(w * 0.27f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.68f)
            lineTo(w * 0.74f, h * 0.34f)
        }
        val drawnPath = Path()
        val measure = PathMeasure()
        measure.setPath(fullPath, false)
        measure.getSegment(0f, measure.length * progress.value, drawnPath, true)
        drawPath(
            path = drawnPath,
            color = color,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Phase 3 (P3-I): Single glass pill toast floating above the bottom bar (slide up 12 dp + fade).
 */
@Composable
fun WisdomGlassToast(
    message: String?,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(WisdomRadius.Pill)
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = if (reduceMotion) {
            fadeIn(snap())
        } else {
            fadeIn(tween(WisdomMotion.QuickMs, easing = WisdomMotion.EnterEasing)) +
                slideInVertically(tween(WisdomMotion.QuickMs, easing = WisdomMotion.EnterEasing)) { 24 }
        },
        exit = if (reduceMotion) {
            fadeOut(snap())
        } else {
            fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)) +
                slideOutVertically(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)) { 24 }
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .wisdomCardShadow(shape)
                .clip(shape)
                .background(WisdomPopupFill)
                .border(BorderStroke(1.dp, WisdomColors.accent.copy(alpha = 0.45f)), shape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message.orEmpty(),
                color = WisdomColors.ink,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
