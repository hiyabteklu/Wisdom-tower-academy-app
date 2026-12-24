package com.wisdomtower.academy.data.lab.board3d

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin resistor color code calculator (4-band standard EIA colors).
 * Returns ARGB hex integers so it has zero Android/Compose dependencies and is JVM-testable.
 */
object ResistorColorBands {
    const val BLACK = 0xFF1D1D1FL.toInt()
    const val BROWN = 0xFF6B3E26L.toInt()
    const val RED = 0xFFC62828L.toInt()
    const val ORANGE = 0xFFEF6C00L.toInt()
    const val YELLOW = 0xFFFBC02DL.toInt()
    const val GREEN = 0xFF2E7D32L.toInt()
    const val BLUE = 0xFF1565C0L.toInt()
    const val VIOLET = 0xFF6A1B9AL.toInt()
    const val GREY = 0xFF757575L.toInt()
    const val WHITE = 0xFFF5F5F5L.toInt()
    const val GOLD = 0xFFD4AF37L.toInt()
    const val SILVER = 0xFFC0C0C0L.toInt()

    private val DIGIT_COLORS = intArrayOf(
        BLACK, BROWN, RED, ORANGE, YELLOW, GREEN, BLUE, VIOLET, GREY, WHITE
    )

    val DIGIT_NAMES = arrayOf(
        "black", "brown", "red", "orange", "yellow", "green", "blue", "violet", "grey", "white"
    )

    fun bands4(ohms: Double): IntArray {
        val r = abs(ohms)
        if (!r.isFinite() || r < 0.1) return intArrayOf(BLACK, BLACK, BLACK, GOLD)
        val exp = floor(log10(r)).toInt()
        val norm = r / 10.0.pow(exp - 1) // 10..99.9
        var sig = norm.roundToInt()
        var mult = exp - 1
        if (sig >= 100) {
            sig /= 10
            mult += 1
        }
        val d1 = (sig / 10).coerceIn(0, 9)
        val d2 = (sig % 10).coerceIn(0, 9)
        val multColor = when (mult) {
            -2 -> SILVER
            -1 -> GOLD
            in 0..9 -> DIGIT_COLORS[mult]
            else -> WHITE
        }
        return intArrayOf(DIGIT_COLORS[d1], DIGIT_COLORS[d2], multColor, GOLD)
    }

    fun bandNames4(ohms: Double): List<String> {
        val colors = bands4(ohms)
        return colors.map { c ->
            when (c) {
                GOLD -> "gold"
                SILVER -> "silver"
                else -> DIGIT_NAMES.getOrElse(DIGIT_COLORS.indexOf(c)) { "brown" }
            }
        }
    }
}
