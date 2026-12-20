package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Branded, experimental-API-free Pull-to-Refresh wrapper (Plan Part 3).
 *
 * - Dark/glass circular indicator with brand cyan→teal arc spinner
 * - Pull icon rotates smoothly with pull distance
 * - Haptic tick when crossing threshold
 * - Brief check mark + fading "Updated just now" pill on completion
 * - Supports "You're offline, showing saved data" feedback when [offlineNotice] is true
 * - Never conflicts with horizontal chip rows or charts (vertical-dominant slop filter)
 * - Keeps existing content completely visible in place (zero blanking)
 */
@Composable
fun WisdomPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentStart: Color = ResourceAccents.BrandCyan,
    accentEnd: Color = ResourceAccents.BrandTeal,
    offlineNotice: Boolean = false,
    topPadding: Dp = 12.dp,
    statusMessageOverride: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()

    val thresholdPx = with(density) { 82.dp.toPx() }
    val maxPullPx = with(density) { 126.dp.toPx() }
    val indicatorRestPx = with(density) { 64.dp.toPx() }

    val pullOffset = remember { Animatable(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    var wasRefreshing by remember { mutableStateOf(false) }
    var showDoneCheck by remember { mutableStateOf(false) }
    var statusPillText by remember { mutableStateOf<String?>(null) }
    var statusPillIsOffline by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    val currentRefreshing by rememberUpdatedState(isRefreshing)
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOffline by rememberUpdatedState(offlineNotice)
    val currentOverride by rememberUpdatedState(statusMessageOverride)

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            wasRefreshing = true
            showDoneCheck = false
            pullOffset.animateTo(indicatorRestPx, tween(if (reduceMotion) 0 else 200))
        } else if (wasRefreshing) {
            wasRefreshing = false
            val isOff = currentOffline
            showDoneCheck = !isOff
            statusPillIsOffline = isOff
            statusPillText = currentOverride ?: if (isOff) "You're offline, showing saved data" else "Updated just now"
            delay(if (isOff) 1900L else 900L)
            showDoneCheck = false
            pullOffset.animateTo(0f, tween(if (reduceMotion) 0 else 240))
            delay(if (isOff) 1200L else 900L)
            statusPillText = null
        } else if (pullOffset.value > 0f && !crossedThreshold) {
            pullOffset.animateTo(0f, tween(if (reduceMotion) 0 else 200))
        }
    }

    val nestedScrollConnection = remember(thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!currentEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                // If user pushes back up while indicator is visible, retract it first.
                if (available.y < 0f && pullOffset.value > 0f && !currentRefreshing) {
                    val consumed = maxOf(available.y, -pullOffset.value)
                    val target = (pullOffset.value + consumed).coerceAtLeast(0f)
                    dragAccumulator = target / 0.52f
                    val crossed = target >= thresholdPx
                    if (crossed != crossedThreshold) crossedThreshold = crossed
                    scope.launch { pullOffset.snapTo(target) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!currentEnabled || currentRefreshing || source != NestedScrollSource.UserInput) {
                    return Offset.Zero
                }
                // Only capture clearly vertical downward overscroll so horizontal carousels stay silky.
                if (available.y > 0f && abs(available.y) >= abs(available.x) * 1.15f) {
                    dragAccumulator = (dragAccumulator + available.y).coerceAtMost(maxPullPx / 0.48f)
                    // Progressive resistance feel
                    val target = (dragAccumulator * 0.52f).coerceIn(0f, maxPullPx)
                    val crossed = target >= thresholdPx
                    if (crossed && !crossedThreshold) {
                        crossedThreshold = true
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                    } else if (!crossed && crossedThreshold) {
                        crossedThreshold = false
                    }
                    scope.launch { pullOffset.snapTo(target) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!currentEnabled) return Velocity.Zero
                val triggered = crossedThreshold && !currentRefreshing
                crossedThreshold = false
                dragAccumulator = 0f
                if (triggered) {
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                    pullOffset.animateTo(indicatorRestPx, tween(if (reduceMotion) 0 else 180))
                    currentOnRefresh()
                } else if (!currentRefreshing && pullOffset.value > 0f) {
                    pullOffset.animateTo(0f, tween(if (reduceMotion) 0 else 220))
                }
                return Velocity.Zero
            }
        }
    }

    val progress = (pullOffset.value / thresholdPx).coerceIn(0f, 1.3f)
    val showIndicator = isRefreshing || showDoneCheck || pullOffset.value > 4f
    val spinAngle = if (isRefreshing && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "ptrSpin")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ptrSpinAngle"
        ).value
    } else {
        (progress * 260f)
    }

    Box(modifier = modifier.nestedScroll(nestedScrollConnection)) {
        content()

        // Branded floating circular glass indicator
        if (showIndicator) {
            val circleBg = if (AppThemeMode.isDark) Color(0xE6101B29) else Color(0xF5FFFFFF)
            val borderTint = if (showDoneCheck) {
                WisdomAccentEmerald.copy(alpha = 0.55f)
            } else {
                accentStart.copy(alpha = if (crossedThreshold || isRefreshing) 0.55f else 0.28f)
            }
            val indicatorScale = if (isRefreshing || showDoneCheck) 1f else (0.70f + (progress.coerceAtMost(1f) * 0.30f))
            val translateY = with(density) { topPadding.toPx() } + (pullOffset.value - 42f).coerceAtLeast(0f)

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = translateY
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                        alpha = if (isRefreshing || showDoneCheck) 1f else progress.coerceIn(0f, 1f)
                    }
                    .size(42.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(circleBg)
                    .border(BorderStroke(1.dp, borderTint), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    val strokePx = 2.4.dp.toPx()
                    val half = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val sweep = when {
                        showDoneCheck -> 360f
                        isRefreshing -> 250f
                        else -> (progress.coerceIn(0f, 1f) * 300f)
                    }
                    drawArc(
                        brush = Brush.sweepGradient(
                            if (showDoneCheck) {
                                listOf(WisdomAccentEmerald, WisdomAccentEmerald.copy(alpha = 0.65f), WisdomAccentEmerald)
                            } else {
                                listOf(accentStart, accentEnd, accentStart)
                            }
                        ),
                        startAngle = -90f + if (isRefreshing) spinAngle else 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(half, half),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = when {
                        showDoneCheck -> Icons.Filled.Check
                        else -> Icons.Filled.Refresh
                    },
                    contentDescription = if (isRefreshing) "Refreshing" else "Pull to refresh",
                    tint = if (showDoneCheck) WisdomAccentEmerald else accentStart,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            rotationZ = if (showDoneCheck) 0f else spinAngle
                        }
                )
            }
        }

        // Transient fading pill ("Updated just now" / "You're offline, showing saved data")
        AnimatedVisibility(
            visible = !statusPillText.isNullOrBlank() && !isRefreshing,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(260)) + slideOutVertically(tween(240)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topPadding + 52.dp)
        ) {
            val pillColor = if (statusPillIsOffline) WisdomAccentAmber else WisdomAccentEmerald
            val pillBg = if (AppThemeMode.isDark) Color(0xEC0F172A) else Color(0xF8FFFFFF)
            Row(
                modifier = Modifier
                    .shadow(6.dp, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .border(BorderStroke(1.dp, pillColor.copy(alpha = 0.45f)), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (statusPillIsOffline) Icons.Filled.WifiOff else Icons.Filled.Check,
                    contentDescription = null,
                    tint = pillColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = statusPillText.orEmpty(),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp.atLeastPhysicalSp(10.5f),
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomInk,
                    maxLines = 1
                )
            }
        }
    }
}
