package com.wisdomtower.academy.ui.lab

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.scope.AcquireMode
import com.wisdomtower.academy.data.lab.scope.DisplayStyle
import com.wisdomtower.academy.data.lab.scope.MathOp
import com.wisdomtower.academy.data.lab.scope.ProbeAttenuation
import com.wisdomtower.academy.data.lab.scope.ScopeChannelConfig
import com.wisdomtower.academy.data.lab.scope.ScopeConstants
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.ScopeFrame
import com.wisdomtower.academy.data.lab.scope.ScopeSettings
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Offline storage for WT-1202 oscilloscope setups (JSON) and rendered PNG screenshots.
 * Writes strictly inside app-private `filesDir/virtual_lab/` so no storage permissions are needed.
 */
object LabScopeStore {
    private const val DIR_NAME = "virtual_lab/scope_setups"
    private const val SHOT_DIR_NAME = "virtual_lab/scope_shots"

    private fun setupDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }
    private fun shotDir(context: Context): File = File(context.filesDir, SHOT_DIR_NAME).apply { if (!exists()) mkdirs() }

    fun saveSetup(context: Context, name: String, settings: ScopeSettings): String {
        val safe = name.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifEmpty { "setup_1" }.take(32)
        val file = File(setupDir(context), "$safe.json")
        val json = JSONObject().apply {
            put("timePerDivSec", settings.timePerDivSec)
            put("horizOffsetDiv", settings.horizOffsetDiv.toDouble())
            put("acquireMode", settings.acquireMode.name)
            put("mathOp", settings.mathOp.name)
            put("displayStyle", settings.displayStyle.name)
            put("persistence", settings.persistence)
            put("xyMode", settings.xyMode)
            put("brightness", settings.brightness.toDouble())
            put("trigSource", settings.trigger.sourceChannel)
            put("trigEdge", settings.trigger.edge.name)
            put("trigLevel", settings.trigger.levelVolts)
            put("trigMode", settings.trigger.mode.name)
            put("ch1", encodeChannel(settings.ch1))
            put("ch2", encodeChannel(settings.ch2))
        }
        file.writeText(json.toString())
        return file.name
    }

    fun listSetups(context: Context): List<String> =
        setupDir(context).listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name.removeSuffix(".json") }
            .orEmpty()

    fun loadSetup(context: Context, name: String, current: ScopeSettings): ScopeSettings? {
        val file = File(setupDir(context), "$name.json")
        if (!file.exists()) return null
        return runCatching {
            val o = JSONObject(file.readText())
            current.copy(
                timePerDivSec = o.optDouble("timePerDivSec", current.timePerDivSec)
                    .coerceIn(ScopeConstants.TIME_DIV_STEPS.first(), ScopeConstants.TIME_DIV_STEPS.last()),
                horizOffsetDiv = o.optDouble("horizOffsetDiv", 0.0).toFloat(),
                acquireMode = enumOr(o.optString("acquireMode"), current.acquireMode),
                mathOp = enumOr(o.optString("mathOp"), current.mathOp),
                displayStyle = enumOr(o.optString("displayStyle"), current.displayStyle),
                persistence = o.optBoolean("persistence", false),
                xyMode = o.optBoolean("xyMode", false),
                brightness = o.optDouble("brightness", 0.9).toFloat().coerceIn(0.3f, 1f),
                trigger = current.trigger.copy(
                    sourceChannel = o.optInt("trigSource", 1).coerceIn(1, 2),
                    edge = enumOr(o.optString("trigEdge"), current.trigger.edge),
                    levelVolts = o.optDouble("trigLevel", 0.0),
                    mode = enumOr(o.optString("trigMode"), current.trigger.mode)
                ),
                ch1 = o.optJSONObject("ch1")?.let { decodeChannel(it, current.ch1) } ?: current.ch1,
                ch2 = o.optJSONObject("ch2")?.let { decodeChannel(it, current.ch2) } ?: current.ch2
            )
        }.getOrNull()
    }

    private fun encodeChannel(c: ScopeChannelConfig): JSONObject = JSONObject().apply {
        put("enabled", c.enabled)
        put("voltsPerDiv", c.voltsPerDiv)
        put("offsetDiv", c.offsetDiv.toDouble())
        put("coupling", c.coupling.name)
        put("bwLimit20Mhz", c.bwLimit20Mhz)
        put("inverted", c.inverted)
        put("fineScale", c.fineScale)
        put("attenuation", c.attenuation.name)
    }

    private fun decodeChannel(o: JSONObject, fallback: ScopeChannelConfig): ScopeChannelConfig = fallback.copy(
        enabled = o.optBoolean("enabled", fallback.enabled),
        voltsPerDiv = o.optDouble("voltsPerDiv", fallback.voltsPerDiv)
            .coerceIn(ScopeConstants.VOLT_DIV_STEPS.first(), ScopeConstants.VOLT_DIV_STEPS.last()),
        offsetDiv = o.optDouble("offsetDiv", fallback.offsetDiv.toDouble()).toFloat(),
        coupling = enumOr(o.optString("coupling"), fallback.coupling),
        bwLimit20Mhz = o.optBoolean("bwLimit20Mhz", false),
        inverted = o.optBoolean("inverted", false),
        fineScale = o.optBoolean("fineScale", false),
        attenuation = enumOr(o.optString("attenuation"), fallback.attenuation)
    )

    private inline fun <reified T : Enum<T>> enumOr(raw: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: fallback

    /** Renders the current WT-1202 screen as a PNG file inside app-private storage and returns its filename. */
    fun saveScreenshotPng(context: Context, frame: ScopeFrame, settings: ScopeSettings): String? {
        return runCatching {
            val w = 960
            val h = 600
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.BLACK)

            val padL = 24f; val padT = 46f; val padR = 24f; val padB = 56f
            val gw = w - padL - padR
            val gh = h - padT - padB

            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 140, 160, 175)
                strokeWidth = 1.4f
            }
            for (c in 0..ScopeConstants.GRID_COLS) {
                val x = padL + gw * c / ScopeConstants.GRID_COLS
                canvas.drawLine(x, padT, x, padT + gh, gridPaint)
            }
            for (r in 0..ScopeConstants.GRID_ROWS) {
                val y = padT + gh * r / ScopeConstants.GRID_ROWS
                canvas.drawLine(padL, y, padL + gw, y, gridPaint)
            }

            fun drawTrace(mins: FloatArray, maxs: FloatArray, cfg: ScopeChannelConfig, color: Int) {
                if (!cfg.enabled || mins.isEmpty()) return
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    strokeWidth = 3f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val divH = gh / ScopeConstants.GRID_ROWS
                val centerY = padT + gh * 0.5f - cfg.offsetDiv * divH
                var prevX = Float.NaN; var prevY = Float.NaN
                for (i in mins.indices) {
                    val mn = mins[i]; val mx = maxs[i]
                    if (!mn.isFinite() || !mx.isFinite()) { prevX = Float.NaN; continue }
                    val x = padL + gw * i / (mins.size - 1).coerceAtLeast(1)
                    val yMin = (centerY - (mx / cfg.voltsPerDiv).toFloat() * divH).coerceIn(padT, padT + gh)
                    val yMax = (centerY - (mn / cfg.voltsPerDiv).toFloat() * divH).coerceIn(padT, padT + gh)
                    if (yMax - yMin > 1.5f) canvas.drawLine(x, yMin, x, yMax, p)
                    val midY = (yMin + yMax) * 0.5f
                    if (prevX.isFinite()) canvas.drawLine(prevX, prevY, x, midY, p)
                    prevX = x; prevY = midY
                }
            }

            drawTrace(frame.ch1Min, frame.ch1Max, settings.ch1, Color.rgb(255, 214, 0))
            drawTrace(frame.ch2Min, frame.ch2Max, settings.ch2, Color.rgb(0, 229, 255))

            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
            }
            canvas.drawText("WT-1202  ${frame.statusText}  M ${formatEngineering(settings.timePerDivSec, "s")}/div", padL, 30f, txt)
            txt.color = Color.rgb(255, 214, 0)
            canvas.drawText("CH1 ${formatEngineering(settings.ch1.voltsPerDiv, "V")}/div  Vpp ${formatEngineering(frame.ch1Meas.vpp, "V")}", padL, h - 18f, txt)
            txt.color = Color.rgb(0, 229, 255)
            canvas.drawText("CH2 ${formatEngineering(settings.ch2.voltsPerDiv, "V")}/div  Vpp ${formatEngineering(frame.ch2Meas.vpp, "V")}", padL + 420f, h - 18f, txt)

            val file = File(shotDir(context), "wt1202_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
            bmp.recycle()
            file.name
        }.getOrNull()
    }
}
