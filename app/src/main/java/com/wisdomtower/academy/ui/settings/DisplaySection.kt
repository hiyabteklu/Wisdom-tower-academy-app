package com.wisdomtower.academy.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppBackdrop
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppUiScale
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.UiScale
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomAnimatedColor
import kotlin.math.roundToInt

/**
 * Settings > Appearance & Display Size (Phase D1 + Phase 3 P3-D):
 * 1. Theme pill: Night / Day / Transparent (preserves signature sliding glass pill).
 * 2. Display size pill: Mini (0.5) / Compact (0.75 default) / Classic (1.0).
 * Switching either applies immediately across the app and WebViews without losing state.
 */
@Composable
fun DisplayThemeSection() {
    val context = LocalContext.current
    val options = AppBackground.options
    val chosenBg = AppBackground.selected
    val bgIndex = options.indexOf(chosenBg).coerceAtLeast(0)

    val scaleOptions = remember { UiScale.values().toList() }
    val chosenScale = AppUiScale.selected
    val scaleIndex = scaleOptions.indexOf(chosenScale).coerceAtLeast(0)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "APPEARANCE",
                color = WisdomMuted,
                fontSize = 11.sp.atLeastPhysicalSp(11f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SlidingGlassPill(
                labels = options.map { it.label },
                selectedIndex = bgIndex,
                onSelect = { idx ->
                    val target = options.getOrNull(idx) ?: return@SlidingGlassPill
                    if (target != chosenBg) {
                        AppBackground.select(context, target)
                    }
                }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "DISPLAY SIZE",
                color = WisdomMuted,
                fontSize = 11.sp.atLeastPhysicalSp(11f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SlidingGlassPill(
                labels = scaleOptions.map { it.label },
                selectedIndex = scaleIndex,
                onSelect = { idx ->
                    val target = scaleOptions.getOrNull(idx) ?: return@SlidingGlassPill
                    if (target != chosenScale) {
                        AppUiScale.select(context, target)
                        AppBackdrop.refreshRegisteredScale()
                    }
                }
            )
        }
    }
}

@Composable
private fun SlidingGlassPill(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    if (labels.isEmpty()) return
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val metrics = LocalWisdomGridMetrics.current
    val pos = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, reduceMotion) {
        if (reduceMotion) {
            pos.snapTo(selectedIndex.toFloat())
        } else {
            pos.animateTo(selectedIndex.toFloat(), WisdomMotion.SettleSpring)
        }
    }

    val trackShape = RoundedCornerShape(999.dp)
    val pillHeight = maxOf(metrics.compactRowMinHeight, 48.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(pillHeight)
            .clip(trackShape)
            .background(WisdomInk.copy(alpha = 0.09f))
            .border(BorderStroke(1.dp, WisdomBorderWhite), trackShape)
            .padding(4.dp)
    ) {
        val slotWidth = maxWidth / labels.size

        Box(
            modifier = Modifier
                .offset { IntOffset((slotWidth.toPx() * pos.value).roundToInt(), 0) }
                .width(slotWidth)
                .fillMaxHeight()
                .clip(trackShape)
                .background(
                    Brush.verticalGradient(
                        listOf(WisdomCyan.copy(alpha = 0.26f), WisdomCyan.copy(alpha = 0.12f))
                    )
                )
                .border(BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.6f)), trackShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val interactionSource = remember(index) { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed && !reduceMotion) 0.96f else 1.0f,
                    animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
                    label = "pillTabScale"
                )
                val tint = wisdomAnimatedColor(isSelected, WisdomCyan, WisdomMuted)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(trackShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton
                        ) {
                            if (!isSelected) {
                                performWisdomHaptic(view, WisdomHaptic.Tick)
                                onSelect(index)
                            }
                        }
                        .semantics { this.selected = isSelected },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 14.sp.atLeastPhysicalSp(12f),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                    )
                }
            }
        }
    }
}
