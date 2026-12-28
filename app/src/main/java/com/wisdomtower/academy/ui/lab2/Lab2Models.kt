package com.wisdomtower.academy.ui.lab2

import androidx.compose.ui.graphics.Color
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.parseEngineering
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppBackgroundOption
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Academy-matched colour tokens for the rebuilt Virtual Lab (`ui/lab2`).
 * Uses getters so Night / Day / Photo2 theme switches apply immediately.
 */
object Lab2Colors {
    val title: Color
        get() = if (AppThemeMode.isDark) Color(0xFFF4F7FB) else Color(0xFF0B1B33)

    val gold: Color
        get() = WisdomCyan

    val onGold: Color
        get() = WisdomDarkOnCyan

    val blue: Color
        get() = if (AppThemeMode.isDark) WisdomAccentSky else Color(0xFF0369A1)

    val onBlue: Color
        get() = if (AppThemeMode.isDark) Color(0xFF07111F) else Color(0xFFFFFFFF)

    val body: Color get() = WisdomInk
    val secondary: Color get() = WisdomMuted
    val error: Color get() = WisdomAccentRose
    val warning: Color get() = WisdomAccentAmber
    val positive: Color get() = if (AppThemeMode.isDark) WisdomAccentEmerald else Color(0xFF15803D)
    val negative: Color get() = if (AppThemeMode.isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
    val neutralWire: Color get() = if (AppThemeMode.isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val boardBase: Color
        get() = when {
            !AppThemeMode.isDark -> Color(0xFFF4F1EA)
            AppBackground.selected == AppBackgroundOption.Photo2 -> Color(0x660B1422)
            else -> Color(0xFF0B1320)
        }

    val boardDot: Color
        get() = if (AppThemeMode.isDark) Color(0x28F4F7FB) else Color(0x260B1B33)

    val boardMajorDot: Color
        get() = if (AppThemeMode.isDark) Color(0x46F4F7FB) else Color(0x440B1B33)

    val symbolStroke: Color
        get() = if (AppThemeMode.isDark) Color(0xFFF0F4F8) else Color(0xFF0B1B33)

    val symbolFill: Color
        get() = if (AppThemeMode.isDark) Color(0xFF0F1929) else Color(0xFFFBF9F4)

    val pinFill: Color
        get() = if (AppThemeMode.isDark) Color(0xFFC7D3E3) else Color(0xFF283C55)

    // Scope chassis stays dark instrument matte across themes.
    val scopeChassis: Color = Color(0xFF0C121D)
    val scopeChassisBorder: Color = Color(0x44F4F7FB)
    val scopeScreenBg: Color = Color(0xFF05080D)
    val scopeGrid: Color = Color(0x28F4F7FB)
    val scopeAxis: Color = Color(0x52F4F7FB)
    val scopeText: Color = Color(0xFFF4F7FB)
    val scopeMuted: Color = Color(0xFF9FB0C4)
    val scopeTrigger: Color = Color(0xFFFCD34D)
    val scopeMath: Color = Color(0xFFA78BFA)

    val traceColors: List<Color> = listOf(
        Color(0xFFFCD34D), // CH1 gold
        Color(0xFF38BDF8), // CH2 sky
        Color(0xFF34D399), // CH3 emerald
        Color(0xFFFB7185)  // CH4 rose
    )

    val wireSwatches: List<Pair<String, Long?>> = listOf(
        "Auto" to null,
        "Red" to 0xFFD93B3B,
        "Black" to 0xFF23282E,
        "Yellow" to 0xFFE6B82E,
        "Green" to 0xFF2FA85A,
        "Blue" to 0xFF2E79D6,
        "Orange" to 0xFFE6782E,
        "Purple" to 0xFF8C52CC,
        "White" to 0xFFEAECEF
    )

    /** Voltage-mapped wire colour: green (+), red (-), neutral grey near 0 V. */
    fun voltageColor(voltage: Double): Color {
        if (!voltage.isFinite()) return neutralWire
        val v = voltage.coerceIn(-12.0, 12.0)
        val mag = abs(v)
        if (mag < 0.08) return neutralWire
        val t = (mag / 5.0).coerceIn(0.25, 1.0).toFloat()
        val target = if (v > 0.0) positive else negative
        return lerpColor(neutralWire, target, t)
    }

    private fun lerpColor(a: Color, b: Color, t: Float): Color {
        val k = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * k,
            green = a.green + (b.green - a.green) * k,
            blue = a.blue + (b.blue - a.blue) * k,
            alpha = a.alpha + (b.alpha - a.alpha) * k
        )
    }
}

/** One oscilloscope probe channel in `ui/lab2`. */
data class Lab2ProbeChannel(
    val index: Int,
    val enabled: Boolean = false,
    val partId: String? = null,
    val pin: Int = 0,
    val refPartId: String? = null,
    val refPin: Int = 0,
    val voltDiv: Double = 2.0,
    val offsetDiv: Float = 0f,
    val coupling: ScopeCoupling = ScopeCoupling.DC,
    val probeAtten: Int = 1,
    val inverted: Boolean = false
) {
    val isConnected: Boolean get() = enabled && partId != null
    val hasGroundClip: Boolean get() = refPartId != null
}

/** Authoritative UI + simulation configuration for the rebuilt oscilloscope. */
data class Lab2ScopeState(
    val visible: Boolean = true,
    val tall: Boolean = false,
    val activeChannel: Int = 0,
    val timeDivSec: Double = 5e-4,
    val triggerChannel: Int = 0,
    val triggerLevelV: Double = 0.0,
    val triggerEdge: TriggerEdge = TriggerEdge.RISING,
    val triggerMode: TriggerMode = TriggerMode.AUTO,
    val running: Boolean = true,
    val singleArmed: Boolean = false,
    val singleTriggered: Boolean = false,
    val mathEnabled: Boolean = false,
    val showCrosshair: Boolean = false,
    val crosshairA: Float = 0.25f,
    val crosshairB: Float = 0.75f,
    val channels: List<Lab2ProbeChannel> = listOf(
        Lab2ProbeChannel(index = 0, enabled = true),
        Lab2ProbeChannel(index = 1, enabled = false),
        Lab2ProbeChannel(index = 2, enabled = false),
        Lab2ProbeChannel(index = 3, enabled = false)
    )
) {
    val windowSec: Double get() = timeDivSec * 10.0
}

/** Identifies which probe tip or ground clip the user is moving or attaching. */
data class Lab2ProbeTarget(
    val channel: Int,
    val isGroundClip: Boolean
)

/** Real-time simulation speed presets (simulated seconds per wall-clock second). Strictly independent of scope time/div. */
object Lab2SpeedPresets {
    val all: DoubleArray = doubleArrayOf(
        1e-4,   // 0.1 ms/s (1 kHz sine completes 1 cycle every 10 s)
        5e-4,   // 0.5 ms/s
        1e-3,   // 1 ms/s
        2e-3,   // 2 ms/s
        5e-3,   // 5 ms/s
        1e-2,   // 10 ms/s
        5e-2,   // 50 ms/s
        0.1,    // 0.1 s/s (RC charging τ=0.1 s completes in 1 s)
        0.2,    // 0.2 s/s
        0.5,    // 0.5 s/s
        1.0     // 1x real time
    )

    fun format(simTimePerRealSec: Double): String = when {
        simTimePerRealSec >= 0.99 -> "1× real"
        simTimePerRealSec >= 0.05 -> "${formatEngineering(simTimePerRealSec, "s")}/s"
        else -> "${formatEngineering(simTimePerRealSec, "s")}/s"
    }

    fun step(current: Double, delta: Int): Double {
        var best = 0
        for (i in all.indices) {
            if (abs(all[i] - current) < abs(all[best] - current)) best = i
        }
        return all[(best + delta).coerceIn(0, all.lastIndex)]
    }
}

enum class KnobSensitivity(val label: String, val multiplier: Double) {
    FINE("Fine", 0.2),
    NORMAL("Normal", 1.0),
    COARSE("Coarse", 2.8)
}

/** Pure Kotlin rotary knob math: auto SI prefix, log/linear mapping, velocity-sensitive fine & coarse turning. */
object Lab2KnobMath {
    private val prefixes = arrayOf("p", "n", "\u00B5", "m", "", "k", "M", "G")

    fun useLogScale(min: Double, max: Double, isInteger: Boolean): Boolean =
        !isInteger && min > 0.0 && max / min >= 10.0

    fun valueToNorm(value: Double, min: Double, max: Double, isInteger: Boolean = false): Float {
        if (!value.isFinite() || max <= min) return 0f
        val clamped = value.coerceIn(min, max)
        return if (useLogScale(min, max, isInteger)) {
            ((ln(clamped) - ln(min)) / (ln(max) - ln(min))).toFloat().coerceIn(0f, 1f)
        } else {
            ((clamped - min) / (max - min)).toFloat().coerceIn(0f, 1f)
        }
    }

    fun normToValue(norm: Double, min: Double, max: Double, isInteger: Boolean = false): Double {
        val n = norm.coerceIn(0.0, 1.0)
        val raw = if (useLogScale(min, max, isInteger)) {
            min * (max / min).pow(n)
        } else {
            min + (max - min) * n
        }
        return if (isInteger) kotlin.math.round(raw).coerceIn(min, max) else raw.coerceIn(min, max)
    }

    /**
     * Quantity-specific range buttons for the rotary value knob.
     * Each entry is (display label, SI multiplier relative to base unit).
     */
    fun unitRangesFor(unit: String): List<Pair<String, Double>> = when (unit.trim()) {
        "V" -> listOf("mV" to 1e-3, "V" to 1.0, "kV" to 1e3)
        "\u03A9", "Ω", "ohm" -> listOf("\u03A9" to 1.0, "k\u03A9" to 1e3, "M\u03A9" to 1e6)
        "F" -> listOf("pF" to 1e-12, "nF" to 1e-9, "\u00B5F" to 1e-6, "mF" to 1e-3)
        "H" -> listOf("\u00B5H" to 1e-6, "mH" to 1e-3, "H" to 1.0)
        "Hz" -> listOf("Hz" to 1.0, "kHz" to 1e3, "MHz" to 1e6)
        "A" -> listOf("\u00B5A" to 1e-6, "mA" to 1e-3, "A" to 1.0)
        else -> emptyList()
    }

    /** Jumps [currentValue] into the unit decade represented by [targetMult], preserving mantissa where possible. */
    fun jumpToRange(currentValue: Double, targetMult: Double, min: Double, max: Double, isInteger: Boolean): Double {
        if (targetMult <= 0.0 || !targetMult.isFinite()) return currentValue
        val absVal = abs(currentValue).takeIf { it > 0.0 } ?: targetMult
        val curDecade = 10.0.pow(kotlin.math.floor(kotlin.math.log10(absVal) / 3.0) * 3.0)
        val mantissa = (absVal / curDecade).coerceIn(1.0, 999.0)
        val sign = if (currentValue < 0.0) -1.0 else 1.0
        val raw = (sign * mantissa * targetMult).coerceIn(min, max)
        return if (isInteger) kotlin.math.round(raw).coerceIn(min, max) else raw
    }

    /**
     * Endless multi-turn stepping: one full turn covers only a small fraction of the active range
     * so turning repeatedly moves smoothly across the entire min..max span in discrete steps.
     */
    fun stepEndlessByAngleDelta(
        currentValue: Double,
        deltaRad: Double,
        min: Double,
        max: Double,
        isInteger: Boolean = false,
        sensitivity: KnobSensitivity = KnobSensitivity.NORMAL
    ): Double {
        if (!deltaRad.isFinite() || deltaRad == 0.0 || max <= min) return currentValue
        val turns = deltaRad / (2.0 * PI)
        val raw = if (isInteger) {
            val stepPerTurn = 12.0 * sensitivity.multiplier
            currentValue + turns * stepPerTurn
        } else {
            val absV = abs(currentValue).coerceAtLeast(maxOf(abs(min), 1e-12))
            // Small per-turn travel so the knob feels like a real multi-turn encoder:
            // Fine ≈ 10% per turn, Normal ≈ 50% per turn, Coarse ≈ 140% per turn
            val perTurnFrac = 0.50 * sensitivity.multiplier
            if (currentValue >= 0.0 && min >= 0.0) {
                val baseStep = maxOf(absV, 10.0.pow(kotlin.math.floor(kotlin.math.log10(absV.coerceAtLeast(1e-12)))))
                currentValue + turns * baseStep * perTurnFrac
            } else {
                val span = (max - min).coerceAtLeast(1e-12)
                currentValue + turns * span * 0.08 * sensitivity.multiplier
            }
        }
        val clamped = raw.coerceIn(min, max)
        return if (isInteger) kotlin.math.round(clamped).coerceIn(min, max) else clamped
    }

    /**
     * Converts a clockwise-positive angle change [deltaRad] into an updated parameter value.
     * Slow turns automatically drop into fine precision; fast turns accelerate smoothly into coarse travel.
     */
    fun stepByAngleDelta(
        currentValue: Double,
        deltaRad: Double,
        angularSpeedRadPerSec: Double,
        min: Double,
        max: Double,
        isInteger: Boolean = false,
        sensitivity: KnobSensitivity = KnobSensitivity.NORMAL
    ): Double {
        if (!deltaRad.isFinite() || deltaRad == 0.0 || max <= min) return currentValue
        val velocityFactor = when {
            angularSpeedRadPerSec < 1.2 -> 0.42
            angularSpeedRadPerSec < 3.5 -> 0.85
            angularSpeedRadPerSec < 7.5 -> 1.35
            else -> 2.1
        }
        val turns = deltaRad / (2.0 * PI)
        val baseSpan = if (useLogScale(min, max, isInteger)) 0.22 else 0.30
        val deltaNorm = turns * baseSpan * sensitivity.multiplier * velocityFactor
        val nextNorm = (valueToNorm(currentValue, min, max, isInteger).toDouble() + deltaNorm).coerceIn(0.0, 1.0)
        return normToValue(nextNorm, min, max, isInteger)
    }

    /** Formats a value with automatic SI prefix (p, n, µ, m, k, M, G). */
    fun formatAutoPrefix(value: Double, unit: String): String = formatEngineering(value, unit)

    /** Splits a value into (short number string, prefix+unit string) for crisp display inside a rotary knob. */
    fun splitNumberAndUnit(value: Double, unit: String): Pair<String, String> {
        if (!value.isFinite()) return "--" to unit
        val full = formatEngineering(value, unit).trim()
        val idx = full.indexOf(' ')
        if (idx > 0) {
            return full.substring(0, idx) to full.substring(idx + 1)
        }
        // Handle unitless values with SI suffix attached (e.g. "4.7k")
        if (full.length >= 2 && full.last().toString() in prefixes) {
            return full.dropLast(1) to full.last().toString()
        }
        return full to unit
    }

    /** Parses user-typed numbers with optional SI suffix (p, n, u/µ, m, k, M, G) and unit symbols. */
    fun parseUserInput(raw: String, unit: String): Double? {
        var clean = raw.trim()
            .replace("µ", "u")
            .replace("Ω", "")
            .replace("ohm", "", ignoreCase = true)
            .trim()
        if (unit.isNotEmpty() && clean.endsWith(unit, ignoreCase = true)) {
            clean = clean.dropLast(unit.length).trim()
        }
        // Strip trailing F, H, V, A, Hz if user typed them after the prefix
        for (suffix in listOf("Hz", "V", "A", "F", "H", "W", "s")) {
            if (clean.endsWith(suffix, ignoreCase = true) && clean.length > suffix.length) {
                clean = clean.dropLast(suffix.length).trim()
                break
            }
        }
        return parseEngineering(clean)
    }
}

/**
 * Pure Kotlin solver that computes signed current (amperes) flowing from `wire.from` -> `wire.to`
 * on every wire using KCL over each electrical net. Used exclusively to drive moving current dots
 * so dots stop at 0 A, reverse on negative half-cycles, and scale smoothly with real magnitude.
 */
object Lab2WireCurrents {
    private data class Edge(val wireId: String, val to: PinRef, val sign: Double)

    fun compute(circuit: LabCircuit, partCurrents: Map<String, Double>): Map<String, Double> {
        val result = HashMap<String, Double>(circuit.wires.size)
        if (circuit.wires.isEmpty() || partCurrents.isEmpty()) return result

        val partById = circuit.parts.associateBy { it.id }
        val adj = HashMap<PinRef, MutableList<Edge>>(circuit.wires.size * 2)
        for (w in circuit.wires) {
            if (!partById.containsKey(w.from.partId) || !partById.containsKey(w.to.partId)) continue
            adj.getOrPut(w.from) { ArrayList() }.add(Edge(w.id, w.to, 1.0))
            adj.getOrPut(w.to) { ArrayList() }.add(Edge(w.id, w.from, -1.0))
        }

        // Compute current injected INTO the wire net from each pin.
        val injection = HashMap<PinRef, Double>(circuit.parts.size * 2)
        for (p in circuit.parts) {
            if (p.type == NodeBuilder.JUNCTION_TYPE) continue
            val iPart = partCurrents[p.id] ?: continue
            if (!iPart.isFinite() || abs(iPart) < 1e-12) continue
            val def = PartCatalog.get(p.type) ?: continue
            when {
                // Ground absorbs return current from the net; handled as root sink below.
                p.type == NodeBuilder.GROUND_TYPE -> Unit
                def.pins.size >= 2 -> {
                    val p0 = PinRef(p.id, def.pins[0].index)
                    val p1 = PinRef(p.id, def.pins[1].index)
                    // Convention in Device.kt: current() is positive leaving pin 1 into pin 0 for sources,
                    // or entering pin 0 and leaving pin 1 for passives. Either way sign is opposite at the 2 pins.
                    val isSource = p.type.endsWith("_source") || p.type == "battery" || p.type == "current_source"
                    if (isSource) {
                        injection[p0] = (injection[p0] ?: 0.0) + iPart
                        injection[p1] = (injection[p1] ?: 0.0) - iPart
                    } else {
                        injection[p0] = (injection[p0] ?: 0.0) - iPart
                        injection[p1] = (injection[p1] ?: 0.0) + iPart
                    }
                }
            }
        }

        // Walk each connected component of wires with a spanning tree and accumulate subtree injections.
        val visited = HashSet<PinRef>(adj.size)
        for (start in adj.keys) {
            if (!visited.add(start)) continue
            val order = ArrayList<PinRef>()
            val parent = HashMap<PinRef, PinRef>()
            val parentEdge = HashMap<PinRef, Edge>()
            val queue = ArrayDeque<PinRef>()
            queue.add(start)
            while (queue.isNotEmpty()) {
                val u = queue.removeFirst()
                order.add(u)
                val edges = adj[u] ?: continue
                for (e in edges) {
                    if (visited.add(e.to)) {
                        parent[e.to] = u
                        parentEdge[e.to] = e
                        queue.add(e.to)
                    }
                }
            }

            // Accumulate KCL bottom-up so each tree wire carries the exact net current crossing it.
            val sumInj = HashMap<PinRef, Double>(order.size)
            for (u in order) sumInj[u] = injection[u] ?: 0.0
            for (idx in order.size - 1 downTo 1) {
                val child = order[idx]
                val par = parent[child] ?: continue
                val edge = parentEdge[child] ?: continue
                val flow = sumInj[child] ?: 0.0
                // Edge points from `par` -> `child` with direction `edge.sign`.
                // Current entering `par` from `child` is `flow`, so along `par -> child` it is `-flow`.
                result[edge.wireId] = -flow * edge.sign
                sumInj[par] = (sumInj[par] ?: 0.0) + flow
            }
        }
        return result
    }
}
