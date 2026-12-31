package com.wisdomtower.academy

// OB_BRAND: one place for the brand look shared by the splash and the onboarding.
// Same canvas, same silver + emerald accent, same Outfit Bold headline, same still breathing logo in a thin ring.
// The splash (LaunchScreen.kt, BrandSplashLoader.kt) is the reference. Change the values here, not in each page.

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.theme.AppThemeMode

/** Brand tokens. Getters, so they follow the day / night switch while composing or drawing. */
object ObBrand {
    /** Solid page, identical to the splash canvas. */
    val canvas: Color get() = if (AppThemeMode.isDark) Color(0xFF0B1220) else Color(0xFFF8F5EE)

    /** Headline ink, identical to the splash wordmark. */
    val ink: Color get() = if (AppThemeMode.isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

    /** Quiet text and idle dots, identical to the splash tagline colour. */
    val muted: Color get() = if (AppThemeMode.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    /** The single accent: emerald, identical to the splash arc and ACADEMY label. */
    val accent: Color get() = if (AppThemeMode.isDark) Color(0xFF34D399) else Color(0xFF059669)

    /** Text and icons that sit ON a solid accent fill. */
    val onAccent: Color get() = if (AppThemeMode.isDark) Color(0xFF052E22) else Color(0xFFFFFFFF)

    /** Silver, identical to the splash ring tail. Used for icons and thin lines. */
    val silver: Color get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0) else Color(0xFF475569)

    /** Hairline, identical to the splash ring track. */
    val hairline: Color get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0).copy(alpha = 0.16f) else Color(0xFF334155).copy(alpha = 0.16f)

    /** Soft fill for quiet shapes (rows, tracks). */
    val soft: Color get() = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.07f) else Color(0xFF0F172A).copy(alpha = 0.06f)

    /** One highlight per screen at most (graduation cap). Warm gold, never orange. */
    val highlight: Color get() = if (AppThemeMode.isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
}

/** One size for every small icon on every page, so nothing looks patterned or random. */
val ObIconSize = 30.dp

/** One size for every circular icon badge. */
val ObBadgeSize = 56.dp

/** One logo size for the hero pages, so page 1 and the last page match. */
val ObLogoSize = 168.dp

/** Entrance timing shared by all pages. */
const val ObEntranceMs = 700

/**
 * The brand logo exactly as the splash draws it: the still logo breathing gently inside one thin silver hairline ring.
 * No GIF, no spinner arc (onboarding is not waiting for anything), no glow.
 * [ringed] false draws only the breathing logo.
 */
@Composable
fun ObBrandMark(size: Dp = ObLogoSize, animate: Boolean = true, ringed: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "obBrandMark")
    val breathe by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "obBreathe"
    )
    val scale = if (animate) breathe else 1f
    val hairline = ObBrand.hairline
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        if (ringed) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    color = hairline,
                    radius = this.size.width / 2f - 4.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            contentAlignment = Alignment.Center
        ) {
            BrandLogo(size = size * 0.50f)
        }
    }
}
