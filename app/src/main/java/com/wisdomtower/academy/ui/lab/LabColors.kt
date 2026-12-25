package com.wisdomtower.academy.ui.lab

import androidx.compose.ui.graphics.Color
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppBackgroundOption
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted

/**
 * Virtual Lab V3 colour tokens.
 * Strict rule: zero cyan, zero gradients, zero glows.
 * Gold marks section headings and the primary Run action.
 * Blue marks selection, connected nets, links, and focus.
 * Error / overload uses WisdomAccentRose.
 */
object LabColors {
    // Screen and card titles
    val title: Color
        get() = if (AppThemeMode.isDark) Color(0xFFF4F7FB) else Color(0xFF0B1B33)

    // Section headings & primary action (Run)
    val gold: Color
        get() = if (AppThemeMode.isDark) Color(0xFFFCD34D) else Color(0xFF92400E)

    // Text/icon color placed on top of a solid gold fill
    val onGold: Color
        get() = if (AppThemeMode.isDark) Color(0xFF0B1B33) else Color(0xFFFFFFFF)

    // Highlight, selection, connected net, links, focus
    val blue: Color
        get() = if (AppThemeMode.isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)

    // Text/icon color placed on top of a solid blue fill
    val onBlue: Color
        get() = if (AppThemeMode.isDark) Color(0xFF07111F) else Color(0xFFFFFFFF)

    // Body and secondary text
    val body: Color get() = WisdomInk
    val secondary: Color get() = WisdomMuted

    // Error, overload, overlap warning
    val error: Color get() = WisdomAccentRose

    // Open-pin warning after Run
    val warning: Color get() = WisdomAccentAmber

    // Plain board surface (Night, Day, Transparent)
    val boardSurface: Color
        get() = when {
            !AppThemeMode.isDark -> Color(0xFFF4F1EA)
            AppBackground.selected == AppBackgroundOption.Photo2 -> Color(0xA60B1422)
            else -> Color(0xFF0B1320)
        }

    // Surrounding canvas void outside the bounded board edge
    val boardVoid: Color
        get() = when {
            !AppThemeMode.isDark -> Color(0xFFE5E0D5)
            AppBackground.selected == AppBackgroundOption.Photo2 -> Color.Transparent
            else -> Color(0xFF070C16)
        }

    val boardBorder: Color
        get() = if (AppThemeMode.isDark) Color(0x38F4F7FB) else Color(0x2E0B1B33)

    val gridDot: Color
        get() = if (AppThemeMode.isDark) Color(0x24F4F7FB) else Color(0x240B1B33)

    val majorGridDot: Color
        get() = if (AppThemeMode.isDark) Color(0x40F4F7FB) else Color(0x400B1B33)

    val wireAuto: Color
        get() = if (AppThemeMode.isDark) Color(0xFFDCE4EE) else Color(0xFF1E2E44)

    val symbolStroke: Color
        get() = if (AppThemeMode.isDark) Color(0xFFF0F4F8) else Color(0xFF0B1B33)

    val symbolFill: Color
        get() = if (AppThemeMode.isDark) Color(0xFF0F1929) else Color(0xFFFBF9F4)

    val pinFill: Color
        get() = if (AppThemeMode.isDark) Color(0xFFC7D3E3) else Color(0xFF283C55)

    // Scope always stays black in all themes using the night trace palette:
    // CH1 gold, CH2 blue, CH3 white, CH4 rose.
    val scopeScreenBg: Color = Color(0xFF05080D)
    val scopeGridLine: Color = Color(0x29F4F7FB)
    val scopeAxisLine: Color = Color(0x52F4F7FB)
    val scopeText: Color = Color(0xFFF4F7FB)
    val scopeMutedText: Color = Color(0xFF9FB0C4)
    val scopeTrigger: Color = Color(0xFFFCD34D)

    val scopeTraces: List<Color> = listOf(
        Color(0xFFFCD34D), // CH1 gold
        Color(0xFF38BDF8), // CH2 blue
        Color(0xFFF4F7FB), // CH3 white
        Color(0xFFF43F5E)  // CH4 rose
    )
}
