package com.wisdomtower.academy.ui.lab

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.pinGridPos
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Shared PDF and PNG export helper for both the instrument workspace and the 3D breadboard lab.
 * Uses the existing FileProvider cache directory (`lab-exports/`, authority `${applicationId}.updatefiles`).
 */
object LabExport {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "lab-exports").apply { mkdirs() }

    private fun safeName(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48).ifEmpty { "circuit" }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.updatefiles",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export $title"))
    }

    fun exportCircuitPdf(context: Context, circuit: LabCircuit) {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        drawCircuitSheet(page.canvas, pageW.toFloat(), pageH.toFloat(), circuit)
        doc.finishPage(page)
        val file = File(exportDir(context), "${safeName(circuit.name)}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", circuit.name)
    }

    fun exportCircuitPng(context: Context, circuit: LabCircuit) {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawCircuitSheet(Canvas(bitmap), width.toFloat(), height.toFloat(), circuit)
        val file = File(exportDir(context), "${safeName(circuit.name)}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bitmap.recycle()
        shareFile(context, file, "image/png", circuit.name)
    }

    fun exportSummaryPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>
    ) {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        drawSummarySheet(page.canvas, pageW.toFloat(), pageH.toFloat(), title, subtitle, lines)
        doc.finishPage(page)
        val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", title)
    }

    fun exportSummaryPng(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>,
        snapshot: Bitmap? = null
    ) {
        val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.png")
        if (snapshot != null) {
            FileOutputStream(file).use { snapshot.compress(Bitmap.CompressFormat.PNG, 95, it) }
        } else {
            val width = 1080
            val height = 1440
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            drawSummarySheet(Canvas(bitmap), width.toFloat(), height.toFloat(), title, subtitle, lines)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            bitmap.recycle()
        }
        shareFile(context, file, "image/png", title)
    }

    private fun drawCircuitSheet(canvas: Canvas, w: Float, h: Float, circuit: LabCircuit) {
        val scale = w / 595f
        val pad = 36f * scale
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1B33")
            textSize = 20f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11f * scale
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
        }
        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val partPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
        }
        val partFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1B33")
            textSize = 9.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var y = pad + 18f * scale
        canvas.drawText(circuit.name, pad, y, titlePaint)
        y += 18f * scale
        canvas.drawText(
            "${circuit.parts.size} parts  ·  ${circuit.wires.size} wires",
            pad,
            y,
            subPaint
        )
        y += 16f * scale

        val diagramRect = RectF(pad, y, w - pad, y + 320f * scale)
        canvas.drawRoundRect(diagramRect, 10f * scale, 10f * scale, boxPaint)
        canvas.drawRoundRect(diagramRect, 10f * scale, 10f * scale, borderPaint)

        val pinCoords = HashMap<Pair<String, Int>, Pair<Float, Float>>()
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        circuit.parts.forEach { part ->
            val def = PartCatalog.get(part.type)
            val pins = def?.pins.orEmpty()
            if (pins.isEmpty()) {
                val px = part.x.toFloat()
                val py = part.y.toFloat()
                minX = min(minX, px - 1f); maxX = max(maxX, px + 1f)
                minY = min(minY, py - 1f); maxY = max(maxY, py + 1f)
            } else {
                pins.forEach { pin ->
                    val (gx, gy) = pinGridPos(part, pin)
                    val fx = gx.toFloat(); val fy = gy.toFloat()
                    pinCoords[part.id to pin.index] = fx to fy
                    minX = min(minX, fx); maxX = max(maxX, fx)
                    minY = min(minY, fy); maxY = max(maxY, fy)
                }
            }
        }

        if (minX.isFinite() && maxX.isFinite()) {
            val innerPad = 34f * scale
            val spanX = (maxX - minX).coerceAtLeast(4f)
            val spanY = (maxY - minY).coerceAtLeast(4f)
            val cell = min(
                (diagramRect.width() - innerPad * 2f) / spanX,
                (diagramRect.height() - innerPad * 2f) / spanY
            )
            val cx = diagramRect.centerX()
            val cy = diagramRect.centerY()
            val midX = (minX + maxX) * 0.5f
            val midY = (minY + maxY) * 0.5f

            fun mapX(gx: Float) = cx + (gx - midX) * cell
            fun mapY(gy: Float) = cy + (gy - midY) * cell

            circuit.wires.forEach { wire ->
                val a = pinCoords[wire.from.partId to wire.from.pin] ?: return@forEach
                val b = pinCoords[wire.to.partId to wire.to.pin] ?: return@forEach
                val x1 = mapX(a.first); val y1 = mapY(a.second)
                val x2 = mapX(b.first); val y2 = mapY(b.second)
                canvas.drawLine(x1, y1, x2, y1, wirePaint)
                canvas.drawLine(x2, y1, x2, y2, wirePaint)
            }

            circuit.parts.forEach { part ->
                val px = mapX(part.x.toFloat())
                val py = mapY(part.y.toFloat())
                val def = PartCatalog.get(part.type)
                val text = part.label.ifBlank { def?.displayName ?: part.type }
                val halfW = (18f * scale).coerceAtLeast(text.length * 3.1f * scale)
                val halfH = 10f * scale
                val r = RectF(px - halfW, py - halfH, px + halfW, py + halfH)
                canvas.drawRoundRect(r, 4f * scale, 4f * scale, partFillPaint)
                canvas.drawRoundRect(r, 4f * scale, 4f * scale, partPaint)
                canvas.drawText(
                    text.take(12),
                    px - labelPaint.measureText(text.take(12)) * 0.5f,
                    py + 3.2f * scale,
                    labelPaint
                )
            }
        } else {
            canvas.drawText("Empty circuit", diagramRect.left + 20f * scale, diagramRect.centerY(), subPaint)
        }

        y = diagramRect.bottom + 24f * scale
        canvas.drawText("Components", pad, y, titlePaint.apply { textSize = 13f * scale })
        y += 16f * scale
        val maxYLine = h - pad
        circuit.parts.forEach { part ->
            if (y > maxYLine) return@forEach
            val def = PartCatalog.get(part.type)
            val name = def?.displayName ?: part.type
            val tag = if (part.label.isNotBlank()) " (${part.label})" else ""
            canvas.drawText("• $name$tag", pad + 6f * scale, y, subPaint)
            y += 15f * scale
        }
        if (circuit.wires.isNotEmpty() && y + 24f * scale < maxYLine) {
            y += 8f * scale
            canvas.drawText("Connections", pad, y, titlePaint)
            y += 16f * scale
            circuit.wires.forEach { w ->
                if (y > maxYLine) return@forEach
                canvas.drawText(
                    "• ${w.from.partId}:${w.from.pin} -> ${w.to.partId}:${w.to.pin}",
                    pad + 6f * scale,
                    y,
                    subPaint
                )
                y += 14f * scale
            }
        }
    }

    private fun drawSummarySheet(
        canvas: Canvas,
        w: Float,
        h: Float,
        title: String,
        subtitle: String,
        lines: List<String>
    ) {
        val scale = w / 595f
        val pad = 36f * scale
        canvas.drawColor(Color.WHITE)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1B33")
            textSize = 20f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f * scale
        }
        var y = pad + 20f * scale
        canvas.drawText(title, pad, y, titlePaint)
        y += 20f * scale
        canvas.drawText(subtitle, pad, y, subPaint)
        y += 22f * scale
        val maxY = h - pad
        lines.forEach { line ->
            if (y > maxY) return@forEach
            canvas.drawText(line, pad, y, subPaint)
            y += 16f * scale
        }
    }
}
