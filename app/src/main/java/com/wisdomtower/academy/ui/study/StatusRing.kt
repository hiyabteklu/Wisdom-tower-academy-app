package com.wisdomtower.academy.ui.study

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AnimatedGauge
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomMuted

private fun ringDayNight(night: Color, day: Color): Color = if (AppThemeMode.isDark) night else day

private val RingEmerald: Color get() = ringDayNight(Color(0xFF34D399), WisdomAccentEmerald)
private val RingAmber: Color get() = ringDayNight(Color(0xFFFBBF24), WisdomAccentAmber)
private val RingRose: Color get() = ringDayNight(Color(0xFFFB7185), WisdomAccentRose)
private val RingMuted: Color get() = ringDayNight(Color(0xFF94A3B8), WisdomMuted)

/** Website HUD thresholds: >= 75 emerald, >= 50 amber, below rose, no data = muted. */
internal fun statusRingColor(pct: Int?): Color = when {
    pct == null -> RingMuted
    pct >= 75 -> RingEmerald
    pct >= 50 -> RingAmber
    else -> RingRose
}

/**
 * Animated circular gauge powered by [AnimatedGauge]:
 * - Sweeps smoothly over 1050ms with decelerate curve and rounded stroke caps
 * - Soft outer glow + synchronized tabular count-up digits
 * - Animates from old→new value on refresh (never resets to 0)
 * - Respects `LocalReduceMotion`
 */
@Composable
fun StatusRing(
    value: Float?,
    color: Color,
    modifier: Modifier = Modifier,
    diameter: Dp = 56.dp,
    strokeWidth: Dp = 5.dp,
    textSize: TextUnit = 14.sp,
    centerText: String? = null
) {
    AnimatedGauge(
        value = value,
        color = color,
        modifier = modifier,
        diameter = diameter,
        strokeWidth = strokeWidth,
        textSize = textSize,
        durationMs = Motion.GaugeMs,
        centerText = centerText
    )
}
