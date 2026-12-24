package com.wisdomtower.academy.data.lab.model

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Pure Kotlin circuit model for the ECE Virtual Lab.
 * Contains no `android.*` or `org.json` imports so it can be unit-tested on the JVM.
 */

enum class PartCategory(val label: String) {
    BASIC("Basic"),
    SOURCES("Sources"),
    PASSIVE("Passive"),
    SWITCHES("Switches"),
    DIODES("Diodes"),
    TRANSISTORS("Transistors"),
    ANALOG("Analog"),
    DIGITAL("Digital"),
    ICS("ICs"),
    METERS("Meters"),
    SPECIAL("Special")
}

data class PinRef(
    val partId: String,
    val pin: Int
)

data class PinDef(
    val index: Int,
    val name: String,
    val dx: Int,
    val dy: Int
)

data class ParamDef(
    val key: String,
    val label: String,
    val unit: String,
    val defaultValue: Double,
    val min: Double,
    val max: Double,
    val isBoolean: Boolean = false,
    val isInteger: Boolean = false
)

data class LabPart(
    val id: String,
    val type: String,
    val x: Int,
    val y: Int,
    val rotation: Int = 0, // degrees: 0, 90, 180, 270
    val params: Map<String, Double> = emptyMap(),
    val label: String = "",
    val flipped: Boolean = false
) {
    fun param(key: String, fallback: Double): Double = params[key] ?: fallback
}

data class Wire(
    val id: String,
    val from: PinRef,
    val to: PinRef,
    val color: String = "auto"
)

enum class IntegrationMethod {
    BACKWARD_EULER,
    TRAPEZOIDAL
}

data class LabSettings(
    val showVoltages: Boolean = true,
    val showCurrentDots: Boolean = true,
    val showLabels: Boolean = true,
    val showValues: Boolean = true,
    val iecSymbols: Boolean = false,
    val timeStepSec: Double = 5e-6,
    val simSpeed: Double = 1.0,
    val currentSpeed: Double = 1.0,
    val integration: IntegrationMethod = IntegrationMethod.TRAPEZOIDAL,
    val breadboardMode: Boolean = true
)

data class LabCircuit(
    val parts: List<LabPart> = emptyList(),
    val wires: List<Wire> = emptyList(),
    val settings: LabSettings = LabSettings(),
    val version: Int = 1,
    val name: String = "Untitled circuit"
)

/** Rotate a grid offset (dx, dy) clockwise by 0/90/180/270 degrees. */
fun rotateOffset(dx: Int, dy: Int, rotationDeg: Int): Pair<Int, Int> {
    val norm = ((rotationDeg % 360) + 360) % 360
    return when (norm) {
        90 -> Pair(-dy, dx)
        180 -> Pair(-dx, -dy)
        270 -> Pair(dy, -dx)
        else -> Pair(dx, dy)
    }
}

/** World grid position of a pin on [part] using its local offset [pinDef] (supports flip + rotation). */
fun pinGridPos(part: LabPart, pinDef: PinDef): Pair<Int, Int> {
    val localX = if (part.flipped) -pinDef.dx else pinDef.dx
    val (rx, ry) = rotateOffset(localX, pinDef.dy, part.rotation)
    return Pair(part.x + rx, part.y + ry)
}

/** Engineering SI unit formatting (p, n, u, m, -, k, M, G). Never returns NaN or Infinity. */
fun formatEngineering(value: Double, unit: String): String {
    if (!value.isFinite()) return "-- $unit".trim()
    val mag = abs(value)
    if (mag == 0.0) return if (unit.isEmpty()) "0" else "0 $unit"
    if (unit.isEmpty() && mag >= 1.0 && mag < 1000.0 && abs(value - value.toLong()) < 1e-9) {
        return value.toLong().toString()
    }
    val prefixes = arrayOf("p", "n", "\u00B5", "m", "", "k", "M", "G")
    val exp = floor(log10(mag) / 3.0).toInt().coerceIn(-4, 3)
    val scaled = value / 10.0.pow(exp * 3.0)
    val prefix = prefixes[exp + 4]
    val num = when {
        abs(scaled) >= 100.0 -> trimTrailingZeros(formatFixed(scaled, 1))
        abs(scaled) >= 10.0 -> trimTrailingZeros(formatFixed(scaled, 2))
        else -> trimTrailingZeros(formatFixed(scaled, 3))
    }
    return if (unit.isEmpty()) "$num$prefix" else "$num $prefix$unit"
}

/** Parse a number with optional SI suffix (p, n, u/µ, m, k/K, M, G). Returns null if invalid. */
fun parseEngineering(raw: String): Double? {
    val clean = raw.trim()
        .replace("\u00B5", "u")
        .replace("Ω", "")
        .replace("ohm", "", ignoreCase = true)
        .trim()
    if (clean.isEmpty()) return null
    val last = clean.last()
    val multiplier = when (last) {
        'p' -> 1e-12
        'n' -> 1e-9
        'u' -> 1e-6
        'm' -> 1e-3
        'k', 'K' -> 1e3
        'M' -> 1e6
        'G' -> 1e9
        else -> null
    }
    val numPart = if (multiplier != null) clean.dropLast(1).trim() else clean
    val base = numPart.toDoubleOrNull() ?: return null
    val res = base * (multiplier ?: 1.0)
    return if (res.isFinite()) res else null
}

private fun formatFixed(v: Double, decimals: Int): String {
    var factor = 1.0
    repeat(decimals) { factor *= 10.0 }
    val rounded = kotlin.math.round(v * factor) / factor
    val sign = if (rounded < 0.0) "-" else ""
    val a = abs(rounded)
    val intPart = a.toLong()
    val frac = ((a - intPart) * factor + 0.5).toLong()
    val fracStr = frac.toString().padStart(decimals, '0').take(decimals)
    return if (decimals > 0) "$sign$intPart.$fracStr" else "$sign$intPart"
}

private fun trimTrailingZeros(s: String): String {
    if (!s.contains('.')) return s
    return s.trimEnd('0').trimEnd('.')
}
