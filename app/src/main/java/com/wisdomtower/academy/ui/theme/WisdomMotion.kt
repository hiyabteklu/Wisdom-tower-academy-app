package com.wisdomtower.academy.ui.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role

/**
 * Wisdom Motion: the ONE place for the app's motion values (docs/UI_MOTION_PLAN.md & SPEC-FOUNDATION 4).
 * Calm, iOS-like. All timing, easing, spring, stagger, and reduce-motion rules live here.
 */
object WisdomMotion {
    // Legacy aliases preserved for existing callers
    const val RevealMs = 280
    const val ConcealMs = 220
    const val ConcealFadeMs = 160
    const val ColorMs = 240

    // SPEC-FOUNDATION 4 duration tokens
    const val InstantMs = 100
    const val QuickMs = 180
    const val StandardMs = 280
    const val EmphasizedMs = 420
    const val AmbientMinMs = 1600
    const val AmbientMaxMs = 4000

    // SPEC-FOUNDATION 4 easing curves
    val EnterEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val ExitEasing: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val MoveFadeEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // SPEC-FOUNDATION 4 springs (never bouncy on content or cards)
    val PressSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMedium
    )
    val SettleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow
    )
    val IconPopSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMedium
    )

    /** 40 ms stagger, capped at 5 items (200 ms max). */
    fun staggerDelayMs(index: Int): Int = minOf(index.coerceAtLeast(0), 5) * 40

    fun <T> enterTween(durationMs: Int = StandardMs, delayMs: Int = 0): TweenSpec<T> =
        tween(durationMillis = durationMs, delayMillis = delayMs, easing = EnterEasing)

    fun <T> exitTween(durationMs: Int = QuickMs, delayMs: Int = 0): TweenSpec<T> =
        tween(durationMillis = durationMs, delayMillis = delayMs, easing = ExitEasing)

    fun <T> moveFadeTween(durationMs: Int = QuickMs, delayMs: Int = 0): TweenSpec<T> =
        tween(durationMillis = durationMs, delayMillis = delayMs, easing = MoveFadeEasing)

    val RevealIn: EnterTransition =
        expandVertically(expandFrom = Alignment.Top, animationSpec = tween(RevealMs, easing = EnterEasing)) +
            fadeIn(animationSpec = tween(RevealMs, easing = EnterEasing))

    val ConcealOut: ExitTransition =
        shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(ConcealMs, easing = ExitEasing)) +
            fadeOut(animationSpec = tween(ConcealFadeMs, easing = ExitEasing))
}

/** True when Android's animator duration scale is 0 (Settings -> Accessibility -> Remove animations). */
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/** Returns [spec] normally, or [reduced] (defaults to instant snap) when reduce-motion is enabled. */
@Composable
fun <T> motionSpec(
    spec: AnimationSpec<T>,
    reduced: AnimationSpec<T> = snap()
): AnimationSpec<T> = if (LocalReduceMotion.current) reduced else spec

/** A section that opens and closes smoothly (accordions, forms). Replaces a plain `if (open) { ... }`. */
@Composable
fun WisdomExpandable(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduceMotion) fadeIn(tween(80)) else WisdomMotion.RevealIn,
        exit = if (reduceMotion) fadeOut(tween(80)) else WisdomMotion.ConcealOut
    ) {
        content()
    }
}

/** Colour that glides between selected and not selected (chips, pills, borders, text). */
@Composable
fun wisdomAnimatedColor(selected: Boolean, selectedColor: Color, idleColor: Color): Color {
    val reduceMotion = LocalReduceMotion.current
    val color by animateColorAsState(
        targetValue = if (selected) selectedColor else idleColor,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
        label = "wisdomAnimatedColor"
    )
    return color
}


/** Centralized V2 motion tokens for restrained, tactile interactions. */
object WisdomMotionV2 {
    const val PressInMs = 100
    const val PressScale = 0.97f
    const val ReturnEntranceMs = 180
    const val PushStiffness = 260f
    const val PopStiffness = 340f
}

/**
 * Adds a subtle press scale and light release haptic to an existing clickable surface.
 * The same interactionSource must be passed to the clickable/toggleable modifier.
 */
@Composable
fun Modifier.wisdomPress(interactionSource: InteractionSource): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) WisdomMotionV2.PressScale else 1f,
        animationSpec = if (reduceMotion) snap()
        else if (pressed) WisdomMotion.PressSpring
        else WisdomMotion.SettleSpring,
        label = "wisdomPressScale"
    )
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction: Interaction ->
            if (interaction is PressInteraction.Release) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}


/**
 * A complete clickable with the shared press-scale and light release haptic.
 * Use this where a control does not already own an InteractionSource.
 */
fun Modifier.wisdomPressClickable(
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .wisdomPress(source)
        .clickable(
            interactionSource = source,
            indication = null,
            role = role,
            onClick = onClick
        )
}
