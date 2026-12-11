package com.wisdomtower.academy.ui.theme

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI Polish Plan — Phase 0 (P0-A) & Phase D (D1).
 * Central design tokens: glass levels, theme-aware colour roles, spacing scale, corner radii,
 * and the app-wide Display Size (UiScale) preset with Mini / Compact (default) / Classic.
 *
 * Signature glass rule: preserves WisdomGlassFill, WisdomGlassFillStrong, WisdomBorderWhite,
 * and Transparent / Day / Night themes without adding solid dark chrome.
 */

enum class UiScale(val key: String, val label: String, val factor: Float) {
    Mini("mini", "Mini", 0.5f),
    Compact("compact", "Compact", 0.75f),
    Classic("classic", "Classic", 1.0f);

    companion object {
        fun fromKey(raw: String?): UiScale =
            values().firstOrNull { it.key == raw } ?: Compact
    }
}

object AppUiScale {
    private const val PREFS = "wta_display_prefs"
    private const val KEY = "ui_scale"

    private var initialized = false

    var selected: UiScale by mutableStateOf(UiScale.Compact)
        private set

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        selected = UiScale.fromKey(raw)
    }

    fun select(context: Context, scale: UiScale) {
        initialized = true
        selected = scale
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, scale.key)
            .apply()
    }
}

val LocalUiScale = compositionLocalOf { UiScale.Compact }

/**
 * Converts a desired physical dp size (e.g. 44.dp touch target) into scaled dp under [LocalUiScale],
 * so interactive hit targets stay at least 44 dp physical even in Compact (0.75) or Mini (0.5) mode.
 */
@Composable
fun unscaled(dp: Dp): Dp {
    val factor = LocalUiScale.current.factor.coerceAtLeast(0.5f)
    return (dp.value / factor).dp
}

/**
 * Returns a TextUnit in scaled sp that renders at least [minPhysicalSp] in physical sp.
 * Enforces SPEC-DENSITY floors: captions >= 11 sp physical, body >= 13 sp physical.
 */
@Composable
fun minPhysicalSp(minPhysicalSp: Float): TextUnit {
    val factor = LocalUiScale.current.factor.coerceAtLeast(0.5f)
    return (minPhysicalSp / factor).sp
}

@Composable
fun TextUnit.atLeastPhysicalSp(minPhysicalSp: Float): TextUnit {
    val factor = LocalUiScale.current.factor.coerceAtLeast(0.5f)
    return if (this.value * factor < minPhysicalSp) (minPhysicalSp / factor).sp else this
}

enum class WisdomGlassLevel {
    /** Standard cards, panels, drawer, bars (10–12% night glass / frosted ivory day). */
    Glass1,
    /** Raised overlays, selected states, badges, active chips. */
    Glass2
}

object WisdomSpacing {
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 24.dp
    val Xxl: Dp = 32.dp
}

object WisdomRadius {
    val Chip: Dp = 12.dp
    val Input: Dp = 12.dp
    val Card: Dp = 16.dp
    val Sheet: Dp = 24.dp
    val Pill: Dp = 999.dp
}

/**
 * Theme-aware colour roles (SPEC-FOUNDATION 2). All getters read [AppThemeMode.isDark] and
 * [AppBackground.selected] at composition time so Day, Night, and Transparent stay consistent.
 */
object WisdomColors {
    val page: Color
        get() = AppBackground.selected.base

    val glass1: Color
        get() = WisdomGlassFill

    val glass2: Color
        get() = WisdomGlassFillStrong

    val hairline: Color
        get() = WisdomGlassBorder

    val ink: Color
        get() = WisdomInk

    val inkMuted: Color
        get() = WisdomMuted

    val accent: Color
        get() = WisdomCyan

    val onAccent: Color
        get() = WisdomDarkOnCyan

    val highlight: Color
        get() = WisdomAccentAmber

    val success: Color
        get() = WisdomAccentEmerald

    val error: Color
        get() = WisdomAccentRose
}

/**
 * Shared glass surface modifier wrapping the signature WisdomGlassFill / WisdomGlassBorder /
 * wisdomCardShadow tokens across Day, Night, and Transparent modes.
 */
@Composable
fun Modifier.wisdomGlass(
    shape: Shape = RoundedCornerShape(WisdomRadius.Card),
    level: WisdomGlassLevel = WisdomGlassLevel.Glass1,
    borderColor: Color = WisdomColors.hairline,
    borderWidth: Dp = 1.dp
): Modifier {
    val fill = when (level) {
        WisdomGlassLevel.Glass1 -> WisdomColors.glass1
        WisdomGlassLevel.Glass2 -> WisdomColors.glass2
    }
    return this
        .wisdomCardShadow(shape)
        .clip(shape)
        .background(fill)
        .border(BorderStroke(borderWidth, borderColor), shape)
}
