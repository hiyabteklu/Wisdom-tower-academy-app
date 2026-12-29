package com.wisdomtower.academy.ui.lab

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.ui.bread3d.BreadBoard
import com.wisdomtower.academy.ui.bread3d.Hole
import com.wisdomtower.academy.ui.bread3d.RailId
import com.wisdomtower.academy.ui.bread3d.allHoles
import com.wisdomtower.academy.ui.bread3d.position
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * PDF and PNG export helper for:
 * - Workspace 1 schematic circuits: clean top-view vector diagram using [drawPartSymbol] and [WireRouter].
 * - 3D breadboard designs: clean orthographic TOP, FRONT, and SIDE views.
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
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export $title").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun runExport(context: Context, block: () -> Unit) {
        runCatching(block).onFailure { err ->
            Toast.makeText(
                context,
                "Export failed: ${err.message?.take(80) ?: "unable to create file"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // -------------------------------------------------------------------------
    // Workspace 1: Clean top-view schematic export (PDF / PNG)
    // -------------------------------------------------------------------------

    private fun schematicLandscape(circuit: LabCircuit): Boolean {
        val bounds = schematicBounds(circuit) ?: return true
        val spanX = bounds.width().coerceAtLeast(1f)
        val spanY = bounds.height().coerceAtLeast(1f)
        return spanX >= spanY * 0.95f
    }

    fun exportCircuitPdf(context: Context, circuit: LabCircuit) = runExport(context) {
        val landscape = schematicLandscape(circuit)
        val pageW = if (landscape) 842 else 595
        val pageH = if (landscape) 595 else 842
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            drawSchematicTopView(page.canvas, pageW.toFloat(), pageH.toFloat(), circuit)
            doc.finishPage(page)
            val file = File(exportDir(context), "${safeName(circuit.name)}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use {
                doc.writeTo(it)
                it.flush()
            }
            shareFile(context, file, "application/pdf", circuit.name)
        } finally {
            doc.close()
        }
    }

    fun exportCircuitPng(context: Context, circuit: LabCircuit) = runExport(context) {
        val landscape = schematicLandscape(circuit)
        val width = if (landscape) 1684 else 1190
        val height = if (landscape) 1190 else 1684
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            drawSchematicTopView(Canvas(bitmap), width.toFloat(), height.toFloat(), circuit)
            val file = File(exportDir(context), "${safeName(circuit.name)}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
                it.flush()
            }
            shareFile(context, file, "image/png", circuit.name)
        } finally {
            bitmap.recycle()
        }
    }

    private fun schematicBounds(circuit: LabCircuit, routes: Map<String, List<com.wisdomtower.academy.data.lab.route.GridPoint>>? = null): RectF? {
        if (circuit.parts.isEmpty() && circuit.wires.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        fun include(x: Float, y: Float) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }

        circuit.parts.forEach { part ->
            val def = PartCatalog.get(part.type)
            if (def == null) {
                include(part.x - 2f, part.y - 2f)
                include(part.x + 2f, part.y + 2f)
            } else {
                val turned = ((part.rotation % 180) + 180) % 180 == 90
                val hw = (if (turned) def.heightCells else def.widthCells).coerceAtLeast(2) * 0.5f + 0.8f
                val hh = (if (turned) def.widthCells else def.heightCells).coerceAtLeast(2) * 0.5f + 1.2f
                include(part.x - hw, part.y - hh)
                include(part.x + hw, part.y + hh)
                def.pins.forEach { pin ->
                    val (px, py) = pinGridPos(part, pin)
                    include(px.toFloat(), py.toFloat())
                }
            }
        }
        routes?.values?.forEach { pts ->
            pts.forEach { include(it.x.toFloat(), it.y.toFloat()) }
        }
        if (!minX.isFinite() || !maxX.isFinite()) return null
        return RectF(minX, minY, maxX, maxY)
    }

    private fun isSwitchPart(type: String): Boolean =
        type == "switch" || type == "pushbutton" || type == "spst_switch" ||
            type == "push_switch" || type == "spdt_switch" || type == "dpdt_switch"

    private fun readableWireColor(hex: Long?): ComposeColor {
        if (hex == null) return ComposeColor(0xFF0F172A)
        val c = hex.toInt()
        val lum = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
        return if (lum > 205f) ComposeColor(0xFF475569) else ComposeColor(c)
    }

    private fun drawSchematicTopView(canvas: Canvas, w: Float, h: Float, circuit: LabCircuit) {
        val scale = min(w, h) / 595f
        val margin = 28f * scale
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f * scale
            textAlign = Paint.Align.RIGHT
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1f * scale
        }

        val headerBottom = margin + 18f * scale
        canvas.drawText(circuit.name.ifBlank { "Circuit Diagram" }, margin, margin + 11f * scale, headerPaint)
        canvas.drawText("TOP VIEW", w - margin, margin + 11f * scale, tagPaint)

        val diagramRect = RectF(margin, headerBottom + 6f * scale, w - margin, h - margin)
        canvas.drawRoundRect(diagramRect, 8f * scale, 8f * scale, framePaint)

        val routes = WireRouter.routeAll(circuit, useAStar = true).first
        val bounds = schematicBounds(circuit, routes)
        if (bounds == null) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 12f * scale
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Empty circuit", diagramRect.centerX(), diagramRect.centerY(), emptyPaint)
            return
        }

        val innerPad = 24f * scale
        val spanX = bounds.width().coerceAtLeast(4f)
        val spanY = bounds.height().coerceAtLeast(4f)
        val cell = min(
            (diagramRect.width() - innerPad * 2f) / spanX,
            (diagramRect.height() - innerPad * 2f) / spanY
        ).coerceIn(8f * scale, 54f * scale)
        val cx = diagramRect.centerX()
        val cy = diagramRect.centerY()
        val midX = bounds.centerX()
        val midY = bounds.centerY()

        fun mapX(gx: Float) = cx + (gx - midX) * cell
        fun mapY(gy: Float) = cy + (gy - midY) * cell

        val strokeInk = ComposeColor(0xFF0F172A)
        val fillWhite = ComposeColor.White
        val accentBlue = ComposeColor(0xFF0284C7)

        val wirePath = Path()
        val scratch = Path()
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        canvas.save()
        canvas.clipRect(diagramRect)

        val drawScope = CanvasDrawScope()
        drawScope.draw(
            density = Density(1f, 1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = ComposeCanvas(canvas),
            size = Size(w, h)
        ) {
            // Subtle engineering grid dots
            val dotR = (cell * 0.04f).coerceIn(0.6f, 1.4f * scale)
            val gx0 = kotlin.math.floor(bounds.left - 1f).toInt()
            val gx1 = kotlin.math.ceil(bounds.right + 1f).toInt()
            val gy0 = kotlin.math.floor(bounds.top - 1f).toInt()
            val gy1 = kotlin.math.ceil(bounds.bottom + 1f).toInt()
            for (gy in gy0..gy1) {
                val py = mapY(gy.toFloat())
                if (py < diagramRect.top || py > diagramRect.bottom) continue
                for (gx in gx0..gx1) {
                    val px = mapX(gx.toFloat())
                    if (px < diagramRect.left || px > diagramRect.right) continue
                    drawCircle(
                        color = if (gx % 4 == 0 && gy % 4 == 0) ComposeColor(0xFFCBD5E1) else ComposeColor(0xFFE2E8F0),
                        radius = dotR,
                        center = Offset(px, py)
                    )
                }
            }

            // Routed orthogonal wires
            val wireWidth = (cell * 0.085f).coerceIn(1.3f * scale, 3.2f * scale)
            for (wire in circuit.wires) {
                val pts = routes[wire.id] ?: continue
                if (pts.size < 2) continue
                wirePath.reset()
                wirePath.moveTo(mapX(pts[0].x.toFloat()), mapY(pts[0].y.toFloat()))
                for (i in 1 until pts.size) {
                    wirePath.lineTo(mapX(pts[i].x.toFloat()), mapY(pts[i].y.toFloat()))
                }
                drawPath(
                    path = wirePath,
                    color = readableWireColor(wire.colorHex),
                    style = Stroke(width = wireWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Exact schematic symbols
            for (part in circuit.parts) {
                val def = PartCatalog.get(part.type) ?: continue
                val at = Offset(mapX(part.x.toFloat()), mapY(part.y.toFloat()))
                if (part.type == NodeBuilder.JUNCTION_TYPE) {
                    drawCircle(strokeInk, radius = (cell * 0.14f).coerceIn(2f * scale, 4.5f * scale), center = at)
                    continue
                }
                withTransform({
                    translate(left = at.x, top = at.y)
                    rotate(degrees = part.rotation.toFloat(), pivot = Offset.Zero)
                }) {
                    drawPartSymbol(
                        type = part.type,
                        unit = cell,
                        strokeColor = strokeInk,
                        fillColor = fillWhite,
                        accentColor = accentBlue,
                        iec = circuit.settings.iecSymbols,
                        active = isSwitchPart(part.type) && part.param("closed", 0.0) >= 0.5,
                        scratchPath = scratch
                    )
                }
                for (pin in def.pins) {
                    val (px, py) = pinGridPos(part, pin)
                    drawCircle(
                        color = accentBlue,
                        radius = (cell * 0.08f).coerceIn(1.4f * scale, 3f * scale),
                        center = Offset(mapX(px.toFloat()), mapY(py.toFloat()))
                    )
                }
            }
        }

        // Crisp part labels & values drawn cleanly over white
        for (part in circuit.parts) {
            if (part.type == NodeBuilder.JUNCTION_TYPE || part.type == "ground") continue
            val def = PartCatalog.get(part.type) ?: continue
            val px = mapX(part.x.toFloat())
            val py = mapY(part.y.toFloat())
            val turned = ((part.rotation % 180) + 180) % 180 == 90
            val halfH = (if (turned) def.widthCells else def.heightCells).coerceAtLeast(2) * 0.5f * cell
            labelPaint.textSize = (cell * 0.34f).coerceIn(7.5f * scale, 11.5f * scale)
            valuePaint.textSize = (cell * 0.30f).coerceIn(7f * scale, 10.5f * scale)
            if (circuit.settings.showLabels) {
                val label = part.label.ifEmpty { part.id }
                labelPaint.color = Color.parseColor("#0F172A")
                canvas.drawText(label, px, py - halfH - 4f * scale, labelPaint)
            }
            val key = def.primaryParamKey
            val param = key?.let { def.paramDef(it) }
            if (circuit.settings.showValues && key != null && param != null && !param.isBoolean) {
                val value = formatEngineering(part.param(key, param.defaultValue), param.unit)
                valuePaint.color = Color.parseColor("#475569")
                canvas.drawText(value, px, py + halfH + valuePaint.textSize + 2f * scale, valuePaint)
            }
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 3D Breadboard game: Clean TOP, FRONT, and SIDE orthographic views
    // -------------------------------------------------------------------------

    private val RESISTOR_BANDS = intArrayOf(
        Color.parseColor("#111111"),
        Color.parseColor("#7A4A24"),
        Color.parseColor("#D32F2F"),
        Color.parseColor("#F57C00"),
        Color.parseColor("#FBC02D"),
        Color.parseColor("#388E3C"),
        Color.parseColor("#1976D2"),
        Color.parseColor("#7B1FA2"),
        Color.parseColor("#757575"),
        Color.parseColor("#EEEEEE")
    )

    private val WIRE_COLORS = intArrayOf(
        Color.parseColor("#2E9E4F"),
        Color.parseColor("#D9A81E"),
        Color.parseColor("#2979D9"),
        Color.parseColor("#E8742C"),
        Color.parseColor("#8E44AD")
    )

    fun exportBreadboardPdf(context: Context, title: String, board: BreadBoard) = runExport(context) {
        val doc = PdfDocument()
        val pageW = 842
        val pageH = 595
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            drawBreadboardOrthographicSheet(page.canvas, pageW.toFloat(), pageH.toFloat(), title, board)
            doc.finishPage(page)
            val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use {
                doc.writeTo(it)
                it.flush()
            }
            shareFile(context, file, "application/pdf", title)
        } finally {
            doc.close()
        }
    }

    fun exportBreadboardPng(context: Context, title: String, board: BreadBoard) = runExport(context) {
        val width = 1684
        val height = 1190
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            drawBreadboardOrthographicSheet(Canvas(bitmap), width.toFloat(), height.toFloat(), title, board)
            val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
                it.flush()
            }
            shareFile(context, file, "image/png", title)
        } finally {
            bitmap.recycle()
        }
    }

    private fun resistorBands(ohmsRaw: Double): Triple<Int, Int, Int> {
        var ohms = ohmsRaw.toInt().coerceAtLeast(10)
        var zeros = 0
        while (ohms >= 100 && zeros < 9) {
            ohms /= 10
            zeros++
        }
        val d1 = (ohms / 10).coerceIn(0, 9)
        val d2 = (ohms % 10).coerceIn(0, 9)
        return Triple(d1, d2, zeros.coerceIn(0, 9))
    }

    private fun drawBreadboardOrthographicSheet(
        canvas: Canvas,
        w: Float,
        h: Float,
        title: String,
        board: BreadBoard
    ) {
        val s = w / 842f
        val margin = 24f * s
        val gap = 14f * s
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f * s
        }

        canvas.drawText(title.ifBlank { "Breadboard Circuit" }, margin, margin + 12f * s, titlePaint)
        val topY = margin + 22f * s
        val bottomY = h - margin
        val availH = bottomY - topY - gap
        val topH = availH * 0.62f
        val lowerH = availH - topH
        val topRect = RectF(margin, topY, w - margin, topY + topH)
        val lowerTop = topRect.bottom + gap
        val frontW = (w - margin * 2f - gap) * 0.61f
        val frontRect = RectF(margin, lowerTop, margin + frontW, bottomY)
        val sideRect = RectF(frontRect.right + gap, lowerTop, w - margin, bottomY)

        listOf(
            topRect to "TOP VIEW",
            frontRect to "FRONT VIEW",
            sideRect to "SIDE VIEW"
        ).forEach { (rect, label) ->
            canvas.drawRoundRect(rect, 8f * s, 8f * s, frameFill)
            canvas.drawRoundRect(rect, 8f * s, 8f * s, frameStroke)
            canvas.drawText(label, rect.left + 12f * s, rect.top + 16f * s, labelPaint)
        }

        drawBreadboardTopView(canvas, topRect, board, s)
        drawBreadboardElevationView(canvas, frontRect, board, s, isFront = true)
        drawBreadboardElevationView(canvas, sideRect, board, s, isFront = false)
    }

    private fun drawBreadboardTopView(canvas: Canvas, rect: RectF, board: BreadBoard, s: Float) {
        val padX = 24f * s
        val padTop = 28f * s
        val padBot = 16f * s
        val minU = -21.2f // battery at left (flipped -x so col 1 is on left)
        val maxU = 16.6f
        val minZ = -10.8f
        val maxZ = 10.8f
        val unit = min(
            (rect.width() - padX * 2f) / (maxU - minU),
            (rect.height() - padTop - padBot) / (maxZ - minZ)
        )
        val cx = rect.centerX()
        val cy = rect.top + padTop + (rect.height() - padTop - padBot) * 0.5f
        val midU = (minU + maxU) * 0.5f
        val midZ = (minZ + maxZ) * 0.5f

        fun mx(boardX: Float) = cx + (-boardX - midU) * unit
        fun my(boardZ: Float) = cy + (boardZ - midZ) * unit

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#64748B")
            textSize = (unit * 0.55f).coerceIn(5.5f * s, 9f * s)
        }

        canvas.save()
        canvas.clipRect(rect)

        // Breadboard body
        val boardR = RectF(mx(16.2f), my(-10.2f), mx(-16.2f), my(10.2f))
        fill.color = Color.parseColor("#C9C6BA")
        canvas.drawRoundRect(boardR, 0.45f * unit, 0.45f * unit, fill)
        val topR = RectF(mx(16f), my(-10f), mx(-16f), my(10f))
        fill.color = Color.parseColor("#F1EFE6")
        canvas.drawRoundRect(topR, 0.35f * unit, 0.35f * unit, fill)
        stroke.color = Color.parseColor("#B7B4AA")
        stroke.strokeWidth = max(0.8f * s, unit * 0.05f)
        canvas.drawRoundRect(topR, 0.35f * unit, 0.35f * unit, stroke)

        // Center channel trough
        fill.color = Color.parseColor("#D5D2C6")
        canvas.drawRect(mx(15.25f), my(-0.6f), mx(-15.25f), my(0.6f), fill)

        // Rail stripes
        listOf(
            -9.2f to "#D83A3A",
            -6.8f to "#2767D1",
            6.8f to "#D83A3A",
            9.2f to "#2767D1"
        ).forEach { (z, hex) ->
            fill.color = Color.parseColor(hex)
            canvas.drawRect(mx(15f), my(z - 0.1f), mx(-15f), my(z + 0.1f), fill)
        }

        // Socket holes
        val holeHalf = unit * 0.18f
        val rimHalf = unit * 0.27f
        allHoles().forEach { h ->
            val p = h.position()
            val hx = mx(p.x)
            val hy = my(p.z)
            fill.color = Color.parseColor("#D5D2C6")
            canvas.drawRect(hx - rimHalf, hy - rimHalf, hx + rimHalf, hy + rimHalf, fill)
            fill.color = Color.parseColor("#202226")
            canvas.drawRect(hx - holeHalf, hy - holeHalf, hx + holeHalf, hy + holeHalf, fill)
        }

        // Column labels & row letters
        listOf(1, 5, 10, 15, 20, 25, 30).forEach { col ->
            val p = Hole.Main('a', col).position()
            canvas.drawText(col.toString(), mx(p.x), my(-6.2f) + text.textSize * 0.25f, text)
            canvas.drawText(col.toString(), mx(p.x), my(6.35f) + text.textSize * 0.25f, text)
        }
        text.textAlign = Paint.Align.RIGHT
        for (row in 'a'..'j') {
            val p = Hole.Main(row, 1).position()
            canvas.drawText(row.toString(), mx(15.35f), my(p.z) + text.textSize * 0.32f, text)
        }

        // 9V battery beside board with leads to top rails
        val batR = RectF(mx(20.6f), my(-10.2f), mx(17.4f), my(-5.8f))
        fill.color = Color.parseColor("#23262C")
        canvas.drawRoundRect(batR, 0.3f * unit, 0.3f * unit, fill)
        fill.color = Color.parseColor("#D4AF37")
        canvas.drawRect(batR.left, batR.centerY() - unit * 0.45f, batR.right, batR.centerY() + unit * 0.45f, fill)
        fill.color = Color.parseColor("#C9CDD3")
        canvas.drawCircle(mx(18.2f), my(-9f), 0.38f * unit, fill)
        canvas.drawCircle(mx(18.2f), my(-7f), 0.45f * unit, fill)
        fill.color = Color.parseColor("#39E36B")
        canvas.drawCircle(mx(19f), my(-6.1f), 0.22f * unit, fill)
        listOf(
            Triple(Hole.Rail(RailId.TOP_PLUS, 1), -9f, "#D32F2F"),
            Triple(Hole.Rail(RailId.TOP_MINUS, 1), -7f, "#15171A")
        ).forEach { (railHole, bz, hex) ->
            val hp = railHole.position()
            stroke.color = Color.parseColor(hex)
            stroke.strokeWidth = max(1.4f * s, unit * 0.22f)
            canvas.drawLine(mx(18.2f), my(bz), mx(hp.x), my(hp.z), stroke)
        }

        // Jumper wires (with subtle dark outline for yellow readability)
        board.jumpers.forEachIndexed { i, j ->
            val a = j.from.position()
            val b = j.to.position()
            val wireColor = WIRE_COLORS[i % WIRE_COLORS.size]
            val midBx = (a.x + b.x) * 0.5f
            val midBz = (a.z + b.z) * 0.5f - 0.35f
            val path = AndroidPath().apply {
                moveTo(mx(a.x), my(a.z))
                quadTo(mx(midBx), my(midBz), mx(b.x), my(b.z))
            }
            stroke.color = Color.parseColor("#334155")
            stroke.strokeWidth = max(2.2f * s, unit * 0.34f)
            canvas.drawPath(path, stroke)
            stroke.color = wireColor
            stroke.strokeWidth = max(1.6f * s, unit * 0.24f)
            canvas.drawPath(path, stroke)
            fill.color = Color.parseColor("#94A3B8")
            canvas.drawCircle(mx(a.x), my(a.z), unit * 0.16f, fill)
            canvas.drawCircle(mx(b.x), my(b.z), unit * 0.16f, fill)
        }

        // Components (top view)
        board.parts.forEach { part ->
            val h0 = part.holes.firstOrNull() ?: return@forEach
            val h1 = part.holes.lastOrNull() ?: return@forEach
            val a = h0.position()
            val b = h1.position()
            val ax = mx(a.x); val ay = my(a.z)
            val bx = mx(b.x); val by = my(b.z)
            val pcx = (ax + bx) * 0.5f
            val pcy = (ay + by) * 0.5f

            // Metal leads
            stroke.color = Color.parseColor("#64748B")
            stroke.strokeWidth = max(1.2f * s, unit * 0.15f)
            part.holes.forEach { hole ->
                val hp = hole.position()
                canvas.drawLine(mx(hp.x), my(hp.z), pcx, pcy, stroke)
            }

            when (part.type) {
                "resistor" -> {
                    val isBlue = (part.params["r"] ?: 470.0) >= 10000.0
                    val dx = bx - ax; val dy = by - ay
                    val len = max(hypot(dx, dy), 1f)
                    val angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    val bodyLen = (len * 0.62f).coerceIn(unit * 1.6f, unit * 2.8f)
                    val bodyH = unit * 0.86f
                    canvas.save()
                    canvas.translate(pcx, pcy)
                    canvas.rotate(angle)
                    val br = RectF(-bodyLen * 0.5f, -bodyH * 0.5f, bodyLen * 0.5f, bodyH * 0.5f)
                    fill.color = Color.parseColor(if (isBlue) "#3B82F6" else "#D8B98A")
                    canvas.drawRoundRect(br, bodyH * 0.36f, bodyH * 0.36f, fill)
                    val (d1, d2, d3) = resistorBands(part.params["r"] ?: 470.0)
                    listOf(-0.30f to RESISTOR_BANDS[d1], -0.10f to RESISTOR_BANDS[d2], 0.10f to RESISTOR_BANDS[d3], 0.32f to Color.parseColor("#C9A227")).forEach { (f, col) ->
                        fill.color = col
                        canvas.drawRect(f * bodyLen, -bodyH * 0.5f, (f + 0.10f) * bodyLen, bodyH * 0.5f, fill)
                    }
                    stroke.color = Color.parseColor("#334155")
                    stroke.strokeWidth = max(0.7f * s, unit * 0.05f)
                    canvas.drawRoundRect(br, bodyH * 0.36f, bodyH * 0.36f, stroke)
                    canvas.restore()
                }
                "led" -> {
                    fill.color = Color.parseColor("#DC2626")
                    canvas.drawCircle(pcx, pcy, unit * 0.72f, fill)
                    fill.color = Color.parseColor("#EF4444")
                    canvas.drawCircle(pcx, pcy, unit * 0.56f, fill)
                    fill.color = Color.parseColor("#FCA5A5")
                    canvas.drawCircle(pcx - unit * 0.16f, pcy - unit * 0.16f, unit * 0.16f, fill)
                    stroke.color = Color.parseColor("#7F1D1D")
                    stroke.strokeWidth = max(0.8f * s, unit * 0.06f)
                    canvas.drawCircle(pcx, pcy, unit * 0.72f, stroke)
                }
                "capacitor" -> {
                    if (part.params["pol"] == 1.0) {
                        fill.color = Color.parseColor("#1F4FA8")
                        canvas.drawCircle(pcx, pcy, unit * 0.76f, fill)
                        fill.color = Color.parseColor("#CBD5E1")
                        canvas.drawCircle(pcx, pcy, unit * 0.62f, fill)
                        stroke.color = Color.parseColor("#0F172A")
                        stroke.strokeWidth = max(0.8f * s, unit * 0.06f)
                        canvas.drawCircle(pcx, pcy, unit * 0.76f, stroke)
                    } else {
                        val cr = RectF(pcx - unit * 0.65f, pcy - unit * 0.34f, pcx + unit * 0.65f, pcy + unit * 0.34f)
                        fill.color = Color.parseColor("#E08A2E")
                        canvas.drawOval(cr, fill)
                        stroke.color = Color.parseColor("#7C2D12")
                        stroke.strokeWidth = max(0.7f * s, unit * 0.05f)
                        canvas.drawOval(cr, stroke)
                    }
                }
                "diode" -> {
                    val dx = bx - ax; val dy = by - ay
                    val angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    val bodyLen = unit * 1.4f
                    val bodyH = unit * 0.64f
                    canvas.save()
                    canvas.translate(pcx, pcy)
                    canvas.rotate(angle)
                    val dr = RectF(-bodyLen * 0.5f, -bodyH * 0.5f, bodyLen * 0.5f, bodyH * 0.5f)
                    fill.color = Color.parseColor("#17181B")
                    canvas.drawRoundRect(dr, bodyH * 0.25f, bodyH * 0.25f, fill)
                    fill.color = Color.parseColor("#CBD5E1")
                    canvas.drawRect(bodyLen * 0.16f, -bodyH * 0.5f, bodyLen * 0.34f, bodyH * 0.5f, fill)
                    canvas.restore()
                }
                "inductor" -> {
                    fill.color = Color.parseColor("#334155")
                    canvas.drawCircle(pcx, pcy, unit * 0.72f, fill)
                    fill.color = Color.parseColor("#64748B")
                    canvas.drawCircle(pcx, pcy, unit * 0.42f, fill)
                }
                "npn", "reg_7805" -> {
                    val wBox = if (part.type == "reg_7805") unit * 1.8f else unit * 1.4f
                    val hBox = unit * 0.95f
                    val tr = RectF(pcx - wBox * 0.5f, pcy - hBox * 0.5f, pcx + wBox * 0.5f, pcy + hBox * 0.5f)
                    fill.color = Color.parseColor("#1A1B1E")
                    canvas.drawRoundRect(tr, 0.2f * unit, 0.2f * unit, fill)
                    if (part.type == "reg_7805") {
                        fill.color = Color.parseColor("#94A3B8")
                        canvas.drawRect(tr.left, tr.top, tr.right, tr.top + unit * 0.24f, fill)
                    }
                }
                "bulb" -> {
                    fill.color = Color.parseColor("#FEF3C7")
                    canvas.drawCircle(pcx, pcy, unit * 0.72f, fill)
                    stroke.color = Color.parseColor("#D97706")
                    stroke.strokeWidth = max(0.8f * s, unit * 0.06f)
                    canvas.drawCircle(pcx, pcy, unit * 0.72f, stroke)
                }
                else -> {
                    val sr = RectF(pcx - unit * 0.9f, pcy - unit * 0.9f, pcx + unit * 0.9f, pcy + unit * 0.9f)
                    fill.color = Color.parseColor("#1B1D21")
                    canvas.drawRoundRect(sr, 0.2f * unit, 0.2f * unit, fill)
                    fill.color = Color.parseColor("#D32F2F")
                    canvas.drawCircle(pcx, pcy, unit * 0.5f, fill)
                }
            }
        }

        canvas.restore()
    }

    private fun drawBreadboardElevationView(
        canvas: Canvas,
        rect: RectF,
        board: BreadBoard,
        s: Float,
        isFront: Boolean
    ) {
        val padX = 20f * s
        val padTop = 26f * s
        val padBot = 18f * s

        val minH = if (isFront) -21.2f else -10.8f
        val maxH = if (isFront) 16.8f else 10.8f
        val maxLift = board.jumpers.maxOfOrNull { j ->
            val a = j.from.position(); val b = j.to.position()
            0.9f + hypot(b.x - a.x, b.z - a.z) * 0.1f
        } ?: 2.8f
        val minY = -1.6f
        val maxY = max(3.6f, maxLift + 0.8f)

        val unit = min(
            (rect.width() - padX * 2f) / (maxH - minH),
            (rect.height() - padTop - padBot) / (maxY - minY)
        )
        val cx = rect.centerX()
        val cy = rect.top + padTop + (rect.height() - padTop - padBot) * 0.5f
        val midH = (minH + maxH) * 0.5f
        val midY = (minY + maxY) * 0.5f

        fun mh(coordH: Float) = cx + (coordH - midH) * unit
        fun my(y: Float) = cy - (y - midY) * unit
        fun proj(boardX: Float, boardZ: Float) = if (isFront) -boardX else boardZ

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        canvas.save()
        canvas.clipRect(rect)

        // Breadboard slab profile
        val slabLeft = if (isFront) mh(-16.2f) else mh(-10.2f)
        val slabRight = if (isFront) mh(16.2f) else mh(10.2f)
        val slabR = RectF(slabLeft, my(0f), slabRight, my(-1.2f))
        fill.color = Color.parseColor("#E7E4DA")
        canvas.drawRect(slabR, fill)
        fill.color = Color.parseColor("#C9C6BA")
        canvas.drawRect(slabR.left, my(-0.22f), slabR.right, slabR.bottom, fill)
        stroke.color = Color.parseColor("#94A3B8")
        stroke.strokeWidth = max(0.8f * s, unit * 0.05f)
        canvas.drawRect(slabR, stroke)

        if (!isFront) {
            // Side view center channel notch & rail dots
            fill.color = Color.parseColor("#B7B4AA")
            canvas.drawRect(mh(-0.6f), my(0f), mh(0.6f), my(-0.22f), fill)
            listOf(-9.2f to "#D83A3A", -6.8f to "#2767D1", 6.8f to "#D83A3A", 9.2f to "#2767D1").forEach { (z, hex) ->
                fill.color = Color.parseColor(hex)
                canvas.drawRect(mh(z - 0.16f), my(0.06f), mh(z + 0.16f), my(0f), fill)
            }
        }

        // 9V battery standing beside the board
        val batLeft = if (isFront) mh(-20.6f) else mh(-10.2f)
        val batRight = if (isFront) mh(-17.4f) else mh(-5.8f)
        val batR = RectF(batLeft, my(2.2f), batRight, my(-0.4f))
        fill.color = Color.parseColor("#23262C")
        canvas.drawRoundRect(batR, 0.18f * unit, 0.18f * unit, fill)
        fill.color = Color.parseColor("#D4AF37")
        canvas.drawRect(batR.left, my(2.0f), batR.right, my(1.2f), fill)
        fill.color = Color.parseColor("#94A3B8")
        val snapX1 = mh(proj(18.2f, -9f))
        val snapX2 = mh(proj(18.2f, -7f))
        canvas.drawRect(snapX1 - unit * 0.3f, my(2.55f), snapX1 + unit * 0.3f, my(2.2f), fill)
        canvas.drawRect(snapX2 - unit * 0.36f, my(2.55f), snapX2 + unit * 0.36f, my(2.2f), fill)
        listOf(
            Triple(Hole.Rail(RailId.TOP_PLUS, 1), -9f, "#D32F2F"),
            Triple(Hole.Rail(RailId.TOP_MINUS, 1), -7f, "#15171A")
        ).forEach { (railHole, bz, hex) ->
            val hp = railHole.position()
            val x1 = mh(proj(18.2f, bz))
            val x2 = mh(proj(hp.x, hp.z))
            stroke.color = Color.parseColor(hex)
            stroke.strokeWidth = max(1.3f * s, unit * 0.2f)
            val wp = AndroidPath().apply {
                moveTo(x1, my(2.4f))
                lineTo(x2, my(1.4f))
                lineTo(x2, my(0f))
            }
            canvas.drawPath(wp, stroke)
        }

        // Arched jumper wires (exact height curve from BreadGameView.kt)
        board.jumpers.forEachIndexed { i, j ->
            val a = j.from.position()
            val b = j.to.position()
            val lift = 0.9f + hypot(b.x - a.x, b.z - a.z) * 0.1f
            val path = AndroidPath()
            for (step in 0..16) {
                val t = step / 16f
                val bx = a.x + (b.x - a.x) * t
                val bz = a.z + (b.z - a.z) * t
                val by = lift * sqrt(sin(PI * t).toFloat().coerceAtLeast(0f))
                val sx = mh(proj(bx, bz))
                val sy = my(by)
                if (step == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            stroke.color = Color.parseColor("#334155")
            stroke.strokeWidth = max(2.0f * s, unit * 0.30f)
            canvas.drawPath(path, stroke)
            stroke.color = WIRE_COLORS[i % WIRE_COLORS.size]
            stroke.strokeWidth = max(1.4f * s, unit * 0.22f)
            canvas.drawPath(path, stroke)
        }

        // Components in elevation view (sorted back-to-front by orthogonal depth)
        val sortedParts = board.parts.sortedBy { p ->
            val h0 = p.holes.firstOrNull()?.position() ?: return@sortedBy 0f
            if (isFront) h0.z else h0.x
        }
        sortedParts.forEach { part ->
            val h0 = part.holes.firstOrNull() ?: return@forEach
            val h1 = part.holes.lastOrNull() ?: return@forEach
            val a = h0.position()
            val b = h1.position()
            val ax = mh(proj(a.x, a.z))
            val bx = mh(proj(b.x, b.z))
            val pcx = (ax + bx) * 0.5f

            stroke.color = Color.parseColor("#64748B")
            stroke.strokeWidth = max(1.1f * s, unit * 0.14f)
            val bodyY = when (part.type) {
                "resistor" -> 0.9f
                "diode" -> 0.8f
                "led" -> 1.0f
                "capacitor" -> if (part.params["pol"] == 1.0) 0.5f else 1.1f
                "npn", "reg_7805" -> 1.1f
                "inductor" -> 1.0f
                else -> 0.4f
            }
            part.holes.forEach { hole ->
                val hp = hole.position()
                val hx = mh(proj(hp.x, hp.z))
                canvas.drawLine(hx, my(0f), hx, my(bodyY), stroke)
                canvas.drawLine(hx, my(bodyY), pcx, my(bodyY), stroke)
            }

            when (part.type) {
                "resistor" -> {
                    val isBlue = (part.params["r"] ?: 470.0) >= 10000.0
                    val half = max(abs(bx - ax) * 0.30f, unit * 0.55f)
                    val rr = RectF(pcx - half, my(1.32f), pcx + half, my(0.48f))
                    fill.color = Color.parseColor(if (isBlue) "#3B82F6" else "#D8B98A")
                    canvas.drawRoundRect(rr, rr.height() * 0.36f, rr.height() * 0.36f, fill)
                    val (d1, d2, d3) = resistorBands(part.params["r"] ?: 470.0)
                    val bw = rr.width()
                    listOf(0.18f to RESISTOR_BANDS[d1], 0.36f to RESISTOR_BANDS[d2], 0.54f to RESISTOR_BANDS[d3], 0.76f to Color.parseColor("#C9A227")).forEach { (f, col) ->
                        fill.color = col
                        canvas.drawRect(rr.left + f * bw, rr.top, rr.left + (f + 0.09f) * bw, rr.bottom, fill)
                    }
                    stroke.color = Color.parseColor("#334155")
                    stroke.strokeWidth = max(0.7f * s, unit * 0.05f)
                    canvas.drawRoundRect(rr, rr.height() * 0.36f, rr.height() * 0.36f, stroke)
                }
                "led" -> {
                    fill.color = Color.parseColor("#DC2626")
                    canvas.drawRect(pcx - unit * 0.72f, my(1.1f), pcx + unit * 0.72f, my(0.9f), fill)
                    canvas.drawRect(pcx - unit * 0.58f, my(2.05f), pcx + unit * 0.58f, my(1.1f), fill)
                    canvas.drawCircle(pcx, my(2.05f), unit * 0.58f, fill)
                    stroke.color = Color.parseColor("#7F1D1D")
                    stroke.strokeWidth = max(0.7f * s, unit * 0.05f)
                    canvas.drawRect(pcx - unit * 0.72f, my(1.1f), pcx + unit * 0.72f, my(0.9f), stroke)
                }
                "capacitor" -> {
                    if (part.params["pol"] == 1.0) {
                        val cr = RectF(pcx - unit * 0.72f, my(2.35f), pcx + unit * 0.72f, my(0.45f))
                        fill.color = Color.parseColor("#1F4FA8")
                        canvas.drawRect(cr, fill)
                        fill.color = Color.parseColor("#CBD5E1")
                        canvas.drawRect(cr.left, my(2.42f), cr.right, my(2.32f), fill)
                        fill.color = Color.parseColor("#D9DDE3")
                        canvas.drawRect(cr.right - unit * 0.24f, cr.top, cr.right, cr.bottom, fill)
                    } else {
                        val cr = RectF(pcx - unit * 0.62f, my(2.0f), pcx + unit * 0.62f, my(0.8f))
                        fill.color = Color.parseColor("#E08A2E")
                        canvas.drawOval(cr, fill)
                    }
                }
                "diode" -> {
                    val half = max(abs(bx - ax) * 0.28f, unit * 0.5f)
                    val dr = RectF(pcx - half, my(1.12f), pcx + half, my(0.48f))
                    fill.color = Color.parseColor("#17181B")
                    canvas.drawRoundRect(dr, dr.height() * 0.2f, dr.height() * 0.2f, fill)
                    fill.color = Color.parseColor("#CBD5E1")
                    canvas.drawRect(dr.right - dr.width() * 0.26f, dr.top, dr.right - dr.width() * 0.1f, dr.bottom, fill)
                }
                "inductor" -> {
                    fill.color = Color.parseColor("#334155")
                    canvas.drawRect(pcx - unit * 0.68f, my(2.05f), pcx + unit * 0.68f, my(0.6f), fill)
                    fill.color = Color.parseColor("#64748B")
                    canvas.drawRect(pcx - unit * 0.68f, my(2.15f), pcx + unit * 0.68f, my(1.98f), fill)
                }
                "npn", "reg_7805" -> {
                    val hw = if (part.type == "reg_7805") unit * 0.85f else unit * 0.68f
                    fill.color = Color.parseColor("#1A1B1E")
                    canvas.drawRect(pcx - hw, my(2.45f), pcx + hw, my(1.05f), fill)
                    if (part.type == "reg_7805") {
                        fill.color = Color.parseColor("#94A3B8")
                        canvas.drawRect(pcx - hw, my(2.95f), pcx + hw, my(2.45f), fill)
                    }
                }
                "bulb" -> {
                    fill.color = Color.parseColor("#FEF3C7")
                    canvas.drawCircle(pcx, my(1.6f), unit * 0.65f, fill)
                    stroke.color = Color.parseColor("#D97706")
                    stroke.strokeWidth = max(0.7f * s, unit * 0.05f)
                    canvas.drawCircle(pcx, my(1.6f), unit * 0.65f, stroke)
                }
                else -> {
                    fill.color = Color.parseColor("#1B1D21")
                    canvas.drawRect(pcx - unit * 0.85f, my(1.0f), pcx + unit * 0.85f, my(0.3f), fill)
                    fill.color = Color.parseColor("#CBD5E1")
                    canvas.drawRect(pcx - unit * 0.78f, my(1.08f), pcx + unit * 0.78f, my(0.98f), fill)
                    fill.color = Color.parseColor("#D32F2F")
                    canvas.drawRect(pcx - unit * 0.45f, my(1.62f), pcx + unit * 0.45f, my(1.08f), fill)
                }
            }
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // Legacy text summary helpers (kept for compatibility)
    // -------------------------------------------------------------------------

    fun exportSummaryPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>
    ) = runExport(context) {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            drawSummarySheet(page.canvas, pageW.toFloat(), pageH.toFloat(), title, subtitle, lines)
            doc.finishPage(page)
            val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use {
                doc.writeTo(it)
                it.flush()
            }
            shareFile(context, file, "application/pdf", title)
        } finally {
            doc.close()
        }
    }

    fun exportSummaryPng(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>,
        snapshot: Bitmap? = null
    ) = runExport(context) {
        val file = File(exportDir(context), "${safeName(title)}_${System.currentTimeMillis()}.png")
        if (snapshot != null) {
            FileOutputStream(file).use {
                snapshot.compress(Bitmap.CompressFormat.PNG, 95, it)
                it.flush()
            }
        } else {
            val width = 1080
            val height = 1440
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                drawSummarySheet(Canvas(bitmap), width.toFloat(), height.toFloat(), title, subtitle, lines)
                FileOutputStream(file).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
                    it.flush()
                }
            } finally {
                bitmap.recycle()
            }
        }
        shareFile(context, file, "image/png", title)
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
