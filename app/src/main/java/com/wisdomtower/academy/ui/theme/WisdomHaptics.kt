package com.wisdomtower.academy.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * UI Polish Plan — Phase 0 (P0-C) & Phase 4 (P4-A).
 * Three haptic levels using View.performHapticFeedback only (zero VIBRATE permission).
 * Never fire haptics on scroll or timers — only on deliberate taps and outcomes.
 */
enum class WisdomHaptic {
    /** Tabs, switches, chips, cards, primary buttons. */
    Tick,
    /** Order sent, save done, level won, PDF saved. */
    Confirm,
    /** Wrong answer, form error, blocked action. */
    Reject,
    None
}

fun performWisdomHaptic(view: View, haptic: WisdomHaptic) {
    if (haptic == WisdomHaptic.None) return
    val constant = when (haptic) {
        WisdomHaptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
        WisdomHaptic.Confirm -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        WisdomHaptic.Reject -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        WisdomHaptic.None -> return
    }
    try {
        view.performHapticFeedback(constant)
    } catch (_: Exception) {
    }
}

/**
 * Shared pressable modifier (SPEC-FOUNDATION 4 & 5):
 * - Scales to 0.97 on press with WisdomMotion.PressSpring / SettleSpring (skipped when reduce-motion is on)
 * - Clipped Material3 ripple matching [shape]
 * - Enforces a minimum physical hit area of [minPhysicalHit] (default 44 dp physical, compensated by UiScale)
 * - Fires [haptic] on click
 */
fun Modifier.wisdomPressable(
    shape: Shape = RoundedCornerShape(WisdomRadius.Card),
    enabled: Boolean = true,
    haptic: WisdomHaptic = WisdomHaptic.Tick,
    role: Role? = Role.Button,
    minPhysicalHit: Dp = 44.dp,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) snap()
        else if (pressed) WisdomMotion.PressSpring
        else WisdomMotion.SettleSpring,
        label = "wisdomPressableScale"
    )
    val minHit = if (minPhysicalHit > 0.dp) unscaled(minPhysicalHit) else 0.dp

    this
        .then(if (minHit > 0.dp) Modifier.sizeIn(minWidth = minHit, minHeight = minHit) else Modifier)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            role = role,
            onClick = {
                performWisdomHaptic(view, haptic)
                onClick()
            }
        )
}
