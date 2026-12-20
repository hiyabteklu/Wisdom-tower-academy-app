package com.wisdomtower.academy.ui.study

import kotlin.math.roundToInt

/**
 * Single shared duration and percentage rounding helper for Progress / Your Status screens
 * (Plan §2.3 — eliminates the previous mismatch where RangePanel rounded (s+30)/60,
 * StatusCappedTotals rounded (s/60.0).roundToInt(), and DayPanel/CardData floored s/60).
 *
 * Canonical rule: round to the nearest whole minute (half-up) everywhere.
 */
object StudyTimeFormat {

    /** Rounds seconds to nearest whole minute (half-up). Returns 0 for <= 0. */
    fun roundedMinutes(seconds: Long): Int {
        if (seconds <= 0L) return 0
        return ((seconds + 30L) / 60L).toInt()
    }

    /** Formats seconds as compact human duration ("—", "<1m", "42m", "1h 15m"). */
    fun formatDuration(seconds: Long, zeroText: String = "—"): String {
        if (seconds <= 0L) return zeroText
        if (seconds < 30L) return "<1m"
        val totalMin = roundedMinutes(seconds)
        return formatMinutes(totalMin, zeroText = zeroText)
    }

    /** Formats already-rounded minutes ("—", "42m", "1h 15m"). */
    fun formatMinutes(minutes: Int, zeroText: String = "—"): String {
        if (minutes <= 0) return zeroText
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    /** Formats seconds as decimal hours with one decimal ("0.0h", "1.5h"). */
    fun formatHours(seconds: Long): String {
        if (seconds <= 0L) return "0.0h"
        val tenths = (seconds / 360.0).roundToInt()
        return "${tenths / 10}.${tenths % 10}h"
    }

    /** Computes safe rounded percentage 0..100, or null when denominator <= 0. */
    fun percent(numerator: Long, denominator: Long): Int? {
        if (denominator <= 0L) return null
        return ((numerator.coerceIn(0L, denominator).toDouble() / denominator.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    /** Computes safe rounded percentage 0..100 from Int inputs. */
    fun percent(numerator: Int, denominator: Int): Int? =
        percent(numerator.toLong(), denominator.toLong())
}
