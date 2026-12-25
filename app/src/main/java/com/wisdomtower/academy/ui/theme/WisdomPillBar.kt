package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/** One item inside [WisdomPillBar]. */
data class WisdomPillItem(
    val label: String,
    val icon: ImageVector,
    val isPrimary: Boolean = false,
    val isActive: Boolean = false
)

/**
 * Floating capsule pill bar matching the main app's AliveBottomNav:
 * - No solid band behind it; sits cleanly above the navigation bar inset with margin.
 * - Sliding selection pill uses [WisdomMotion.SettleSpring].
 * - Active label opens beside its Material icon; respects [LocalReduceMotion] and haptics.
 * - Supports an optional flat primary action pill (e.g. gold Run) without gradients or glows.
 */
@Composable
fun WisdomPillBar(
    items: List<WisdomPillItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectionAccent: Color = WisdomAccentSky,
    primaryFill: Color = WisdomAccentAmber,
    primaryContentColor: Color = Color(0xFF0B1B33),
    reselectable: Boolean = true,
    includeNavigationBarPadding: Boolean = true
) {
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val metrics = LocalWisdomGridMetrics.current
    val lastIndex = (items.size - 1).coerceAtLeast(0)
    val clampedSelected = selectedIndex.coerceIn(0, lastIndex)
    val pos = remember { Animatable(clampedSelected.toFloat()) }
    val showSlider = selectedIndex in items.indices

    LaunchedEffect(selectedIndex, reduceMotion) {
        if (selectedIndex in items.indices) {
            val target = selectedIndex.toFloat()
            if (reduceMotion) pos.snapTo(target) else pos.animateTo(target, WisdomMotion.SettleSpring)
        }
    }

    val trackShape = RoundedCornerShape(999.dp)
    val trackFill = if (AppThemeMode.isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
    val trackBorder = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.14f) else WisdomBorderWhite
    val barHeight = metrics.bottomBarHeight
    val sideInset = metrics.bottomBarSideInset

    val outerModifier = if (includeNavigationBarPadding) {
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = sideInset, vertical = 8.dp)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = sideInset, vertical = 8.dp)
    }

    Box(modifier = outerModifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(trackShape)
                .background(trackFill)
                .border(1.dp, trackBorder, trackShape)
        ) {
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    // child 0: sliding selection pill (flat, no gradient, no glow)
                    Box(
                        modifier = Modifier
                            .clip(trackShape)
                            .graphicsLayer { alpha = if (showSlider) 1f else 0f }
                            .background(selectionAccent.copy(alpha = if (AppThemeMode.isDark) 0.20f else 0.14f))
                            .border(BorderStroke(1.dp, selectionAccent.copy(alpha = 0.65f)), trackShape)
                    )
                    // children 1..n: pill items
                    items.forEachIndexed { index, item ->
                        val selected = selectedIndex == index
                        val interactionSource = remember(index) { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed && !reduceMotion) 0.96f else 1.0f,
                            animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
                            label = "pillItemScale"
                        )
                        val targetTint = when {
                            item.isPrimary -> primaryContentColor
                            selected || item.isActive -> selectionAccent
                            else -> WisdomMuted
                        }
                        val tint by animateColorAsState(
                            targetValue = targetTint,
                            animationSpec = if (reduceMotion) snap() else tween(
                                WisdomMotion.QuickMs,
                                easing = WisdomMotion.MoveFadeEasing
                            ),
                            label = "pillTint"
                        )
                        val itemBg = if (item.isPrimary) {
                            Modifier
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                .clip(trackShape)
                                .background(primaryFill)
                        } else {
                            Modifier.clip(trackShape)
                        }

                        Box(
                            modifier = itemBg
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    performWisdomHaptic(
                                        view,
                                        if (item.isPrimary) WisdomHaptic.Confirm else WisdomHaptic.Tick
                                    )
                                    if (index != selectedIndex || reselectable) onItemSelected(index)
                                }
                                .semantics { this.selected = selected || item.isActive },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                val alwaysShowLabel = item.isPrimary
                                if (alwaysShowLabel) {
                                    Text(
                                        text = item.label,
                                        color = tint,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier
                                            .clearAndSetSemantics { }
                                            .padding(start = 5.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clipToBounds()
                                            .layout { measurable, _ ->
                                                val placeable = measurable.measure(Constraints())
                                                val near = if (showSlider) {
                                                    (1f - abs(pos.value.coerceIn(0f, lastIndex.toFloat()) - index))
                                                        .coerceAtLeast(0f)
                                                } else {
                                                    0f
                                                }
                                                val w = (placeable.width * near).roundToInt()
                                                layout(w, placeable.height) { placeable.placeRelative(0, 0) }
                                            }
                                            .graphicsLayer {
                                                val near = if (showSlider) {
                                                    (1f - abs(pos.value.coerceIn(0f, lastIndex.toFloat()) - index))
                                                        .coerceAtLeast(0f)
                                                } else {
                                                    0f
                                                }
                                                alpha = ((near - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                            }
                                    ) {
                                        Text(
                                            text = item.label,
                                            color = tint,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                            modifier = Modifier
                                                .clearAndSetSemantics { }
                                                .padding(start = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { measurables, constraints ->
                val n = measurables.size - 1
                val insetPx = 4.dp.roundToPx()
                val trackW = constraints.maxWidth
                val trackH = constraints.maxHeight
                val pillHeightPx = (trackH - insetPx * 2).coerceAtLeast(28.dp.roundToPx())
                if (n <= 0) return@Layout layout(trackW, trackH) {}
                val innerPx = (trackW - insetPx * 2).coerceAtLeast(0)

                val p = pos.value.coerceIn(0f, (n - 1).coerceAtLeast(0).toFloat())
                val weights = FloatArray(n) { i ->
                    when {
                        items[i].isPrimary -> 1.45f
                        showSlider -> 1f + 1.35f * (1f - abs(p - i)).coerceAtLeast(0f)
                        else -> 1f
                    }
                }
                val total = weights.sum().coerceAtLeast(0.001f)
                val unit = innerPx / total

                val edges = IntArray(n + 1)
                var cum = 0f
                for (i in 0 until n) {
                    edges[i] = insetPx + (unit * cum).roundToInt()
                    cum += weights[i]
                }
                edges[n] = insetPx + innerPx

                val itemPlaceables = Array(n) { i ->
                    val w = (edges[i + 1] - edges[i]).coerceAtLeast(0)
                    measurables[i + 1].measure(Constraints.fixed(w, trackH))
                }

                val lo = kotlin.math.floor(p).toInt().coerceIn(0, n - 1)
                val hi = kotlin.math.ceil(p).toInt().coerceIn(0, n - 1)
                val f = p - lo
                val pillLeft = (edges[lo] + (edges[hi] - edges[lo]) * f).roundToInt()
                val pillRight = (edges[lo + 1] + (edges[hi + 1] - edges[lo + 1]) * f).roundToInt()
                val pillW = (pillRight - pillLeft).coerceAtLeast(0)
                val pillPlaceable = measurables[0].measure(Constraints.fixed(pillW, pillHeightPx))

                layout(trackW, trackH) {
                    pillPlaceable.placeRelative(pillLeft, (trackH - pillHeightPx) / 2)
                    for (i in 0 until n) {
                        itemPlaceables[i].placeRelative(edges[i], 0)
                    }
                }
            }
        }
    }
}
