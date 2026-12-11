package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI Polish Plan — Phase 1 (P1-A): Shared UI Primitives (SPEC-FOUNDATION 5).
 * - WisdomButton: Primary (cyan fill), Glass (Glass1 + cyan outline), Text (bare accent text).
 *   Includes 180 ms in-button spinner crossfade (no width jump) and 38% disabled alpha.
 * - WisdomCard: Glass1/Glass2 surface with geometry-derived radius and optional wisdomPressable.
 * - WisdomChip: compact pill with animated 180 ms selection color & hairline.
 */

enum class WisdomButtonVariant {
    Primary,
    Glass,
    Text
}

@Composable
fun WisdomButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WisdomButtonVariant = WisdomButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    haptic: WisdomHaptic = WisdomHaptic.Tick,
    shape: Shape = RoundedCornerShape(WisdomRadius.Chip)
) {
    val reduceMotion = LocalReduceMotion.current
    val interactive = enabled && !loading
    val accent = WisdomColors.accent

    val containerBg = when (variant) {
        WisdomButtonVariant.Primary -> accent
        WisdomButtonVariant.Glass -> if (AppThemeMode.isDark) WisdomColors.glass1 else accent
        WisdomButtonVariant.Text -> Color.Transparent
    }
    val contentColor = when (variant) {
        WisdomButtonVariant.Primary -> WisdomColors.onAccent
        WisdomButtonVariant.Glass -> if (AppThemeMode.isDark) accent else WisdomColors.onAccent
        WisdomButtonVariant.Text -> accent
    }
    val borderStroke = when (variant) {
        WisdomButtonVariant.Glass -> if (AppThemeMode.isDark) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null
        else -> null
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.38f)
            .defaultMinSize(minHeight = unscaled(44.dp))
            .then(
                if (variant == WisdomButtonVariant.Glass && !AppThemeMode.isDark) {
                    Modifier.wisdomCardShadow(shape)
                } else {
                    Modifier
                }
            )
            .background(containerBg, shape)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .wisdomPressable(
                shape = shape,
                enabled = interactive,
                haptic = haptic,
                role = Role.Button,
                minPhysicalHit = 44.dp,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    fadeIn(tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing)) togetherWith
                        fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing))
                }
            },
            label = "wisdomButtonContent"
        ) { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        color = contentColor,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun WisdomSurfaceCard(
    modifier: Modifier = Modifier,
    level: WisdomGlassLevel = WisdomGlassLevel.Glass1,
    shape: Shape = RoundedCornerShape(LocalWisdomGridMetrics.current.cardCornerRadius),
    borderColor: Color = WisdomColors.hairline,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    haptic: WisdomHaptic = WisdomHaptic.Tick,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) {
        Modifier.wisdomPressable(
            shape = shape,
            haptic = haptic,
            role = Role.Button,
            minPhysicalHit = 44.dp,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .wisdomGlass(shape = shape, level = level, borderColor = borderColor, borderWidth = borderWidth)
            .then(clickMod),
        content = content
    )
}

@Composable
fun WisdomChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    haptic: WisdomHaptic = WisdomHaptic.Tick
) {
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(WisdomRadius.Pill)
    val accent = WisdomColors.accent

    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.14f) else WisdomColors.glass1,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
        label = "wisdomChipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.72f) else WisdomColors.hairline,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
        label = "wisdomChipBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accent else WisdomColors.inkMuted,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
        label = "wisdomChipText"
    )

    Row(
        modifier = modifier
            .background(bg, shape)
            .border(BorderStroke(1.dp, borderColor), shape)
            .wisdomPressable(
                shape = shape,
                haptic = haptic,
                role = Role.Tab,
                minPhysicalHit = 36.dp,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = textColor,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 12.sp.atLeastPhysicalSp(11f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
