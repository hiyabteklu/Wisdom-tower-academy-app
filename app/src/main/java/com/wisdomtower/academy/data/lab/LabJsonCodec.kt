package com.wisdomtower.academy.data.lab

import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire

/**
 * Pure Kotlin JSON serializer/deserializer for [LabCircuit] (`"version": 1`).
 * Contains zero `org.json` or `android.*` dependencies so it runs directly on the JVM.
 */
object LabJsonCodec {
    const val CURRENT_VERSION = 1

    fun encode(circuit: LabCircuit): String {
        val sb = StringBuilder(512)
        sb.append('{')
        sb.append("\"version\":").append(CURRENT_VERSION).append(',')
        sb.append("\"name\":").append(quote(circuit.name)).append(',')
        sb.append("\"settings\":{")
        val s = circuit.settings
        sb.append("\"showVoltages\":").append(s.showVoltages).append(',')
        sb.append("\"showCurrentDots\":").append(s.showCurrentDots).append(',')
        sb.append("\"showLabels\":").append(s.showLabels).append(',')
        sb.append("\"showValues\":").append(s.showValues).append(',')
        sb.append("\"iecSymbols\":").append(s.iecSymbols).append(',')
        sb.append("\"timeStepSec\":").append(safeNum(s.timeStepSec)).append(',')
        sb.append("\"simSpeed\":").append(safeNum(s.simSpeed)).append(',')
        sb.append("\"currentSpeed\":").append(safeNum(s.currentSpeed)).append(',')
        sb.append("\"integration\":").append(quote(s.integration.name))
        sb.append("},")

        sb.append("\"parts\":[")
        circuit.parts.forEachIndexed { idx, part ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":").append(quote(part.id)).append(',')
            sb.append("\"type\":").append(quote(part.type)).append(',')
            sb.append("\"x\":").append(part.x).append(',')
            sb.append("\"y\":").append(part.y).append(',')
            sb.append("\"rotation\":").append(part.rotation).append(',')
            sb.append("\"label\":").append(quote(part.label)).append(',')
            sb.append("\"params\":{")
            var first = true
            for ((k, v) in part.params) {
                if (!first) sb.append(',')
                first = false
                sb.append(quote(k)).append(':').append(safeNum(v))
            }
            sb.append("}}")
        }
        sb.append("],")

        sb.append("\"wires\":[")
        circuit.wires.forEachIndexed { idx, w ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":").append(quote(w.id)).append(',')
            sb.append("\"fromPart\":").append(quote(w.from.partId)).append(',')
            sb.append("\"fromPin\":").append(w.from.pin).append(',')
            sb.append("\"toPart\":").append(quote(w.to.partId)).append(',')
            sb.append("\"toPin\":").append(w.to.pin)
            if (w.colorHex != null) {
                sb.append(",\"colorHex\":").append(quote(w.colorHex.toString(16)))
            }
            if (w.via.isNotEmpty()) {
                sb.append(",\"via\":").append(quote(w.via.joinToString(";") { "${it.first}:${it.second}" }))
            }
            sb.append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    fun decode(json: String): LabCircuit? {
        return try {
            val root = MiniJsonParser(json).parseValue() as? Map<*, *> ?: return null
            val version = (root["version"] as? Number)?.toInt() ?: CURRENT_VERSION
            val name = (root["name"] as? String).orEmpty().ifBlank { "Untitled circuit" }

            val sMap = root["settings"] as? Map<*, *>
            val settings = if (sMap != null) {
                val integRaw = sMap["integration"] as? String
                val integ = IntegrationMethod.entries.firstOrNull { it.name == integRaw }
                    ?: IntegrationMethod.BACKWARD_EULER
                LabSettings(
                    showVoltages = sMap["showVoltages"] as? Boolean ?: true,
                    showCurrentDots = sMap["showCurrentDots"] as? Boolean ?: true,
                    showLabels = sMap["showLabels"] as? Boolean ?: true,
                    showValues = sMap["showValues"] as? Boolean ?: true,
                    iecSymbols = sMap["iecSymbols"] as? Boolean ?: false,
                    timeStepSec = ((sMap["timeStepSec"] as? Number)?.toDouble() ?: 5e-6).coerceIn(1e-9, 0.05),
                    simSpeed = ((sMap["simSpeed"] as? Number)?.toDouble() ?: 1.0).coerceIn(0.1, 10.0),
                    currentSpeed = ((sMap["currentSpeed"] as? Number)?.toDouble() ?: 1.0).coerceIn(0.1, 5.0),
                    integration = integ
                )
            } else {
                LabSettings()
            }

            val partsRaw = root["parts"] as? List<*> ?: emptyList<Any>()
            val parts = ArrayList<LabPart>(partsRaw.size)
            for (item in partsRaw) {
                val m = item as? Map<*, *> ?: continue
                val id = m["id"] as? String ?: continue
                val type = m["type"] as? String ?: continue
                val x = (m["x"] as? Number)?.toInt() ?: 0
                val y = (m["y"] as? Number)?.toInt() ?: 0
                val rot = (m["rotation"] as? Number)?.toInt() ?: 0
                val label = (m["label"] as? String).orEmpty()
                val paramsRaw = m["params"] as? Map<*, *>
                val params = LinkedHashMap<String, Double>()
                if (paramsRaw != null) {
                    for ((k, v) in paramsRaw) {
                        val key = k as? String ?: continue
                        val num = (v as? Number)?.toDouble() ?: continue
                        if (num.isFinite()) params[key] = num
                    }
                }
                parts.add(LabPart(id = id, type = type, x = x, y = y, rotation = rot, params = params, label = label))
            }

            val wiresRaw = root["wires"] as? List<*> ?: emptyList<Any>()
            val wires = ArrayList<Wire>(wiresRaw.size)
            for (item in wiresRaw) {
                val m = item as? Map<*, *> ?: continue
                val id = m["id"] as? String ?: continue
                val fp = m["fromPart"] as? String ?: continue
                val fPin = (m["fromPin"] as? Number)?.toInt() ?: continue
                val tp = m["toPart"] as? String ?: continue
                val tPin = (m["toPin"] as? Number)?.toInt() ?: continue
                val cRaw = m["colorHex"] as? String
                val colorHex = cRaw?.removePrefix("#")?.removePrefix("0x")?.toLongOrNull(16)
                val via = (m["via"] as? String).orEmpty().split(";").mapNotNull { s ->
                    val x = s.substringBefore(':').toIntOrNull()
                    val y = s.substringAfter(':').toIntOrNull()
                    if (x != null && y != null) x to y else null
                }
                wires.add(Wire(id, PinRef(fp, fPin), PinRef(tp, tPin), colorHex = colorHex, via = via))
            }

            LabCircuit(parts = parts, wires = wires, settings = settings, version = version, name = name)
        } catch (_: Exception) {
            null
        }
    }

    private fun safeNum(v: Double): String = if (v.isFinite()) v.toString() else "0.0"

    private fun quote(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append("\\u").append(c.code.toString(16).padStart(4, '0')) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expect("true", true)
                'f' -> expect("false", false)
                'n' -> expect("null", null)
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') { pos++; return map }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (pos >= src.length || src[pos] != ':') error("Expected ':'")
                pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (pos < src.length && src[pos] == ',') { pos++; continue }
                if (pos < src.length && src[pos] == '}') { pos++; return map }
                error("Expected ',' or '}'")
            }
            error("Unterminated object")
        }

        private fun parseArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') { pos++; return list }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') { pos++; continue }
                if (pos < src.length && src[pos] == ']') { pos++; return list }
                error("Expected ',' or ']'")
            }
            error("Unterminated array")
        }

        private fun parseString(): String {
            if (pos >= src.length || src[pos] != '"') error("Expected '\"'")
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    if (pos >= src.length) error("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Double {
            val start = pos
            if (pos < src.length && src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            return src.substring(start, pos).toDouble()
        }

        private fun expect(token: String, value: Any?): Any? {
            if (!src.startsWith(token, pos)) error("Expected $token")
            pos += token.length
            return value
        }

        private fun skipWs() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) {
                pos++
            }
        }
    }
}
