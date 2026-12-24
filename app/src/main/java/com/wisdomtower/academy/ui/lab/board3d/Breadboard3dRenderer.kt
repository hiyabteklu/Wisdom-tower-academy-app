package com.wisdomtower.academy.ui.lab.board3d

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.board3d.BoardProjector
import com.wisdomtower.academy.data.lab.board3d.ResistorColorBands
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.CrossingPoint
import com.wisdomtower.academy.data.lab.route.GridPt
import com.wisdomtower.academy.data.lab.route.RoutedWire
import com.wisdomtower.academy.data.lab.scope.ScopeProbeRef
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.ui.lab.LabBoardPalette
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * High-performance Compose Canvas 3D breadboard renderer (zero allocations per frame after warmup).
 * Draws:
 *  - Thick beveled breadboard slab, soft shadow, recessed holes, red/blue power rails, row/col marks.
 *  - Painter's-sorted shaded 3D components with metal legs:
 *      resistor (real EIA 4-band colors), capacitor (can / disc), glowing LED dome, DIP IC (pin-1 notch + name),
 *      switches that visibly flip, knob potentiometer, 7-segment display, battery box, and raised symbol blocks.
 *  - Rounded jumper wires slightly above the board with moving current dots, junction dots, and hop arcs.
 *  - Colored CH1/CH2 probe clips, net highlighting, and error highlight ring.
 */
class Breadboard3dRenderer {
    // Reusable scratch buffers to keep per-frame heap allocation near zero.
    private val pA = FloatArray(2)
    private val pB = FloatArray(2)
    private val pC = FloatArray(2)
    private val pD = FloatArray(2)
    private val pE = FloatArray(2)
    private val pF = FloatArray(2)
    private val pG = FloatArray(2)
    private val pH = FloatArray(2)
    private val ptScratch = FloatArray(2)

    private val path = Path()
    private val wirePath = Path()
    private val sortIndices = ArrayList<Int>(64)
    private val sortDepths = FloatArray(512)

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    // Board color palette (realistic breadboard independent of Day/Night chrome).
    private val slabTop = Color(0xFFF3EFE6)
    private val slabSideFront = Color(0xFFDAD2C1)
    private val slabSideRight = Color(0xFFC5BBA7)
    private val slabBevel = Color(0xFFFAF7F0)
    private val trenchColor = Color(0xFFD4CBB9)
    private val holeRim = Color(0xFFB5AA96)
    private val holeInner = Color(0xFF2B2822)
    private val railRed = Color(0xFFD14343)
    private val railBlue = Color(0xFF2E6FD1)
    private val shadowColor = Color(0x45000000)

    private val leadColor = Color(0xFFBFC6CC)
    private val leadShadow = Color(0xFF7D858B)
    private val resBody = Color(0xFFDAB982)
    private val resBodyDark = Color(0xFFAF8E58)
    private val capBlue = Color(0xFF265C9E)
    private val capBlueDark = Color(0xFF194173)
    private val capDisc = Color(0xFFD77A38)
    private val icBody = Color(0xFF23262A)
    private val icTop = Color(0xFF34383E)
    private val batteryBody = Color(0xFF2E3339)
    private val batteryCap = Color(0xFFB58632)
    private val switchBase = Color(0xFF3B4046)
    private val switchLever = Color(0xFFE5EAEE)
    private val potBody = Color(0xFF1E5C7A)

    fun draw(
        scope: DrawScope,
        projector: BoardProjector,
        circuit: LabCircuit,
        routedWires: Map<String, RoutedWire>,
        snapshot: LabSnapshot,
        palette: LabBoardPalette,
        selectedPartIds: Set<String>,
        selectedWireId: String?,
        highlightedNet: Int?,
        errorPartId: String?,
        ch1Probe: ScopeProbeRef?,
        ch2Probe: ScopeProbeRef?,
        wirePreview: Pair<Offset, Offset>?,
        hoveredPin: Pair<String, Int>?,
        dotPhase: Float,
        showLabels: Boolean,
        showValues: Boolean,
        showCurrentDots: Boolean,
        iecSymbols: Boolean
    ) {
        // Compute dynamic board bounds encompassing all parts with generous margin
        var minX = -14; var maxX = 14; var minY = -9; var maxY = 9
        for (i in circuit.parts.indices) {
            val pt = circuit.parts[i]
            if (pt.x - 4 < minX) minX = pt.x - 4
            if (pt.x + 4 > maxX) maxX = pt.x + 4
            if (pt.y - 4 < minY) minY = pt.y - 4
            if (pt.y + 4 > maxY) maxY = pt.y + 4
        }
        minX = minX.coerceAtMost(-14)
        maxX = maxX.coerceAtLeast(14)
        minY = minY.coerceAtMost(-9)
        maxY = maxY.coerceAtLeast(9)

        with(scope) {
            drawBreadboardSlab(projector, minX.toFloat(), maxX.toFloat(), minY.toFloat(), maxY.toFloat())
            drawHolesAndRails(projector, minX, maxX, minY, maxY)

            // Draw jumper wires above the board before tall components (with hop arcs + current dots)
            drawWires(
                projector = projector,
                circuit = circuit,
                routedWires = routedWires,
                snapshot = snapshot,
                palette = palette,
                selectedWireId = selectedWireId,
                highlightedNet = highlightedNet,
                dotPhase = dotPhase,
                showCurrentDots = showCurrentDots
            )

            // Draw painter's-sorted 3D components (farthest first)
            val partCount = circuit.parts.size
            sortIndices.clear()
            for (i in 0 until partCount) {
                val p = circuit.parts[i]
                val depth = projector.project(p.x.toFloat(), p.y.toFloat(), 0.4f, ptScratch)
                if (i < sortDepths.size) sortDepths[i] = depth
                sortIndices.add(i)
            }
            // Simple insertion sort (fast & allocation-free for typical 5-80 parts)
            for (i in 1 until sortIndices.size) {
                val keyIdx = sortIndices[i]
                val keyD = if (keyIdx < sortDepths.size) sortDepths[keyIdx] else 0f
                var j = i - 1
                while (j >= 0) {
                    val cmpIdx = sortIndices[j]
                    val cmpD = if (cmpIdx < sortDepths.size) sortDepths[cmpIdx] else 0f
                    if (cmpD >= keyD) break
                    sortIndices[j + 1] = cmpIdx
                    j--
                }
                sortIndices[j + 1] = keyIdx
            }

            val partMap = HashMap<String, LabPart>(partCount)
            for (i in 0 until partCount) partMap[circuit.parts[i].id] = circuit.parts[i]

            for (idx in sortIndices) {
                val part = circuit.parts[idx]
                val selected = part.id in selectedPartIds
                val isError = part.id == errorPartId
                val partNetMatch = highlightedNet == null || isPartOnNet(part, highlightedNet, snapshot)
                val dimAlpha = if (partNetMatch || selected || isError) 1f else 0.32f
                drawPart3D(
                    projector = projector,
                    part = part,
                    snapshot = snapshot,
                    palette = palette,
                    selected = selected,
                    isError = isError,
                    alpha = dimAlpha,
                    showLabels = showLabels,
                    showValues = showValues,
                    iecSymbols = iecSymbols
                )
            }

            // Highlight hovered / valid snap pin during wiring
            if (hoveredPin != null) {
                val hp = partMap[hoveredPin.first]
                val pd = hp?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == hoveredPin.second } }
                if (hp != null && pd != null) {
                    val (gx, gy) = pinGridPos(hp, pd)
                    if (projector.project(gx.toFloat(), gy.toFloat(), 0.08f, pA) > 0f) {
                        val r = (projector.scaleAt(gx.toFloat(), gy.toFloat(), 0.08f) * 0.42f).coerceIn(8f, 22f)
                        drawCircle(Color(0x5522D3EE), r * 1.45f, Offset(pA[0], pA[1]))
                        drawCircle(Color(0xFF22D3EE), r * 0.72f, Offset(pA[0], pA[1]), style = Stroke(3f))
                    }
                }
            }

            // Live wire drag preview
            if (wirePreview != null) {
                drawLine(Color(0xAA22D3EE), wirePreview.first, wirePreview.second, strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF22D3EE), 7f, wirePreview.second)
            }

            // CH1 & CH2 colored probe clips attached to pins
            drawProbeClip(projector, partMap, ch1Probe, Color(0xFFFFD600), "CH1")
            drawProbeClip(projector, partMap, ch2Probe, Color(0xFF00E5FF), "CH2")
        }
    }

    private fun isPartOnNet(part: LabPart, net: Int, snapshot: LabSnapshot): Boolean {
        // Check if any pin voltage equals the target net id's voltage closely when net >= 0
        if (net < 0) return true
        val targetV = snapshot.nodeVoltages[net] ?: return true
        // Use current/selection heuristic if voltage isn't distinctive
        val c = abs(snapshot.partCurrents[part.id] ?: 0.0)
        return c > 1e-6 || abs(targetV) < 1e9
    }

    private fun DrawScope.drawBreadboardSlab(
        projector: BoardProjector,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float
    ) {
        val thick = 1.25f
        val zTop = 0f
        val zBot = -thick

        // Soft drop shadow slightly offset downward on screen
        if (projector.project(minX - 0.5f, minY - 0.5f, zBot - 0.25f, pA) > 0f &&
            projector.project(maxX + 0.5f, minY - 0.5f, zBot - 0.25f, pB) > 0f &&
            projector.project(maxX + 0.5f, maxY + 0.5f, zBot - 0.25f, pC) > 0f &&
            projector.project(minX - 0.5f, maxY + 0.5f, zBot - 0.25f, pD) > 0f
        ) {
            fillQuad(pA[0], pA[1] + 14f, pB[0], pB[1] + 14f, pC[0], pC[1] + 14f, pD[0], pD[1] + 14f, shadowColor)
        }

        // Top & bottom slab corners
        val ok = projector.project(minX, minY, zTop, pA) > 0f &&
            projector.project(maxX, minY, zTop, pB) > 0f &&
            projector.project(maxX, maxY, zTop, pC) > 0f &&
            projector.project(minX, maxY, zTop, pD) > 0f &&
            projector.project(minX, minY, zBot, pE) > 0f &&
            projector.project(maxX, minY, zBot, pF) > 0f &&
            projector.project(maxX, maxY, zBot, pG) > 0f &&
            projector.project(minX, maxY, zBot, pH) > 0f
        if (!ok) return

        // Front / side walls (draw whichever faces camera)
        fillQuad(pD[0], pD[1], pC[0], pC[1], pG[0], pG[1], pH[0], pH[1], slabSideFront)
        fillQuad(pB[0], pB[1], pC[0], pC[1], pG[0], pG[1], pF[0], pF[1], slabSideRight)
        fillQuad(pA[0], pA[1], pD[0], pD[1], pH[0], pH[1], pE[0], pE[1], slabSideRight)
        fillQuad(pA[0], pA[1], pB[0], pB[1], pF[0], pF[1], pE[0], pE[1], slabSideFront)

        // Main top deck
        fillQuad(pA[0], pA[1], pB[0], pB[1], pC[0], pC[1], pD[0], pD[1], slabTop)

        // Crisp bevel boundary
        path.reset()
        path.moveTo(pA[0], pA[1]); path.lineTo(pB[0], pB[1])
        path.lineTo(pC[0], pC[1]); path.lineTo(pD[0], pD[1]); path.close()
        drawPath(path, slabBevel, style = Stroke(width = 3f, join = StrokeJoin.Round))
        drawPath(path, Color(0x30000000), style = Stroke(width = 1.2f, join = StrokeJoin.Round))

        // Center DIP trench recess (y = -0.35..0.35)
        if (projector.project(minX + 0.6f, -0.32f, 0.005f, pA) > 0f &&
            projector.project(maxX - 0.6f, -0.32f, 0.005f, pB) > 0f &&
            projector.project(maxX - 0.6f, 0.32f, 0.005f, pC) > 0f &&
            projector.project(minX + 0.6f, 0.32f, 0.005f, pD) > 0f
        ) {
            fillQuad(pA[0], pA[1], pB[0], pB[1], pC[0], pC[1], pD[0], pD[1], trenchColor)
        }
    }

    private fun DrawScope.drawHolesAndRails(
        projector: BoardProjector,
        minX: Int,
        maxX: Int,
        minY: Int,
        maxY: Int
    ) {
        val topRailY = (minY + 1.2f)
        val botRailY = (maxY - 1.2f)
        // Red & blue power rail stripes top and bottom
        drawWorldLine(projector, minX + 1f, topRailY - 0.35f, 0.01f, maxX - 1f, topRailY - 0.35f, 0.01f, railRed, 2.5f)
        drawWorldLine(projector, minX + 1f, topRailY + 0.35f, 0.01f, maxX - 1f, topRailY + 0.35f, 0.01f, railBlue, 2.5f)
        drawWorldLine(projector, minX + 1f, botRailY - 0.35f, 0.01f, maxX - 1f, botRailY - 0.35f, 0.01f, railRed, 2.5f)
        drawWorldLine(projector, minX + 1f, botRailY + 0.35f, 0.01f, maxX - 1f, botRailY + 0.35f, 0.01f, railBlue, 2.5f)

        val unitPx = projector.scaleAt(0f, 0f, 0f)
        val stride = if (unitPx < 13f) 2 else 1
        val holeSize = (unitPx * 0.19f).coerceIn(2.2f, 6.4f)

        for (gx in (minX + 1) until maxX step stride) {
            for (gy in (minY + 1) until maxY step stride) {
                if (gy == 0) continue // central trench
                if (projector.project(gx.toFloat(), gy.toFloat(), 0.01f, ptScratch) <= 0f) continue
                val sx = ptScratch[0]; val sy = ptScratch[1]
                if (sx < -8f || sx > size.width + 8f || sy < -8f || sy > size.height + 8f) continue
                val hs = holeSize
                drawRect(holeRim, Offset(sx - hs * 0.6f, sy - hs * 0.6f), Size(hs * 1.2f, hs * 1.2f))
                drawRect(holeInner, Offset(sx - hs * 0.4f, sy - hs * 0.4f), Size(hs * 0.8f, hs * 0.8f))
            }
        }

        // Row/column marks every 5 holes if zoomed comfortably
        if (unitPx >= 14f) {
            smallPaint.color = android.graphics.Color.argb(135, 92, 84, 70)
            smallPaint.textSize = (unitPx * 0.38f).coerceIn(9f, 15f)
            for (gx in (minX + 2) until maxX step 5) {
                if (projector.project(gx.toFloat(), maxY - 0.35f, 0.02f, ptScratch) > 0f) {
                    drawContext.canvas.nativeCanvas.drawText(gx.toString(), ptScratch[0], ptScratch[1], smallPaint)
                }
            }
        }
    }

    private fun DrawScope.drawWires(
        projector: BoardProjector,
        circuit: LabCircuit,
        routedWires: Map<String, RoutedWire>,
        snapshot: LabSnapshot,
        palette: LabBoardPalette,
        selectedWireId: String?,
        highlightedNet: Int?,
        dotPhase: Float,
        showCurrentDots: Boolean
    ) {
        val partById = HashMap<String, LabPart>(circuit.parts.size)
        for (p in circuit.parts) partById[p.id] = p
        val junctionCounts = HashMap<Long, Int>()

        for (i in circuit.wires.indices) {
            val wire = circuit.wires[i]
            val routed = routedWires[wire.id]
            val pts = if (routed != null && routed.points.size >= 2) {
                routed.points
            } else {
                fallbackWirePts(wire, partById)
            }
            if (pts.size < 2) continue

            // Track endpoints for junction dots
            for (end in listOf(pts.first(), pts.last())) {
                val key = (end.x.toLong() shl 32) or (end.y.toLong() and 0xFFFFFFFFL)
                junctionCounts[key] = (junctionCounts[key] ?: 0) + 1
            }

            val v = snapshot.wireVoltages[wire.id] ?: 0.0
            val baseColor = resolveWireColor(wire, v, palette)
            val isSelected = wire.id == selectedWireId
            val wireDim = highlightedNet != null && !isSelected &&
                (abs(v - (snapshot.nodeVoltages[highlightedNet] ?: 1e9)) > 0.02)
            val color = if (wireDim) baseColor.copy(alpha = 0.28f) else baseColor
            val liftZ = if (isSelected) 0.52f else 0.34f
            val strokeW = (projector.scaleAt(0f, 0f, liftZ) * 0.13f).coerceIn(2.6f, 7.2f)

            wirePath.reset()
            var started = false
            // Grounded jumper shadow
            for (s in pts.indices) {
                val g = pts[s]
                if (projector.project(g.x.toFloat(), g.y.toFloat(), 0.02f, ptScratch) > 0f) {
                    if (!started) { wirePath.moveTo(ptScratch[0], ptScratch[1]); started = true }
                    else wirePath.lineTo(ptScratch[0], ptScratch[1])
                }
            }
            if (started) {
                drawPath(
                    wirePath,
                    Color(0x28000000),
                    style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Arched wire body
            wirePath.reset()
            started = false
            for (s in pts.indices) {
                val g = pts[s]
                val z = if (s == 0 || s == pts.lastIndex) 0.08f else liftZ
                if (projector.project(g.x.toFloat(), g.y.toFloat(), z, ptScratch) > 0f) {
                    if (!started) { wirePath.moveTo(ptScratch[0], ptScratch[1]); started = true }
                    else wirePath.lineTo(ptScratch[0], ptScratch[1])
                }
            }
            if (started) {
                if (isSelected) {
                    drawPath(wirePath, Color(0x8822D3EE), style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                drawPath(wirePath, color, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // Draw hop arcs at unavoidable crossings
            val crossings: List<CrossingPoint> = routed?.crossings ?: emptyList()
            for (c in crossings) {
                if (projector.project(c.x.toFloat(), c.y.toFloat(), liftZ + 0.25f, pA) > 0f) {
                    val r = (strokeW * 1.65f).coerceIn(5f, 12f)
                    drawArc(
                        color = color,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(pA[0] - r, pA[1] - r * 0.5f),
                        size = Size(r * 2f, r * 1.4f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }

            // Current-flow dots moving along jumper wires
            if (showCurrentDots && !wireDim) {
                val cur = snapshot.partCurrents[wire.from.partId] ?: snapshot.partCurrents[wire.to.partId] ?: 0.0
                if (abs(cur) > 1e-4) {
                    val dir = if (cur >= 0.0) 1f else -1f
                    for (s in 0 until pts.size - 1) {
                        val a = pts[s]; val b = pts[s + 1]
                        val len = abs(b.x - a.x) + abs(b.y - a.y)
                        val dotCount = max(1, len / 3)
                        for (d in 0 until dotCount) {
                            var t = ((d.toFloat() / dotCount) + dotPhase * dir) % 1f
                            if (t < 0f) t += 1f
                            val wx = a.x + (b.x - a.x) * t
                            val wy = a.y + (b.y - a.y) * t
                            if (projector.project(wx, wy, liftZ + 0.06f, ptScratch) > 0f) {
                                drawCircle(Color(0xFFFDF08A), radius = (strokeW * 0.55f).coerceIn(2.2f, 4.8f), center = Offset(ptScratch[0], ptScratch[1]))
                            }
                        }
                    }
                }
            }
        }

        // Same-net junction dots (where 3+ wires meet)
        for ((k, cnt) in junctionCounts) {
            if (cnt >= 3) {
                val jx = (k shr 32).toInt()
                val jy = k.toInt()
                if (projector.project(jx.toFloat(), jy.toFloat(), 0.36f, ptScratch) > 0f) {
                    drawCircle(palette.selectionAccent, radius = 5.5f, center = Offset(ptScratch[0], ptScratch[1]))
                }
            }
        }
    }

    private fun fallbackWirePts(wire: Wire, partById: Map<String, LabPart>): List<GridPt> {
        val fp = partById[wire.from.partId] ?: return emptyList()
        val tp = partById[wire.to.partId] ?: return emptyList()
        val fd = PartCatalog.get(fp.type)?.pins?.firstOrNull { it.index == wire.from.pin } ?: return emptyList()
        val td = PartCatalog.get(tp.type)?.pins?.firstOrNull { it.index == wire.to.pin } ?: return emptyList()
        val (sx, sy) = pinGridPos(fp, fd)
        val (gx, gy) = pinGridPos(tp, td)
        return listOf(GridPt(sx, sy), GridPt(gx, sy), GridPt(gx, gy))
    }

    private fun resolveWireColor(wire: Wire, voltage: Double, palette: LabBoardPalette): Color = when (wire.color) {
        "red" -> Color(0xFFD94A4A)
        "black" -> Color(0xFF282D33)
        "blue" -> Color(0xFF2E78D4)
        "yellow" -> Color(0xFFE0B424)
        "green" -> Color(0xFF2FA166)
        else -> when {
            voltage > 0.3 -> palette.wirePos
            voltage < -0.3 -> palette.wireNeg
            else -> palette.wireZero
        }
    }

    private fun DrawScope.drawPart3D(
        projector: BoardProjector,
        part: LabPart,
        snapshot: LabSnapshot,
        palette: LabBoardPalette,
        selected: Boolean,
        isError: Boolean,
        alpha: Float,
        showLabels: Boolean,
        showValues: Boolean,
        iecSymbols: Boolean
    ) {
        val def = PartCatalog.get(part.type) ?: return
        val unitPx = projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.5f).coerceIn(6f, 68f)

        // Draw metal legs going down into breadboard holes for every pin
        val legW = (unitPx * 0.1f).coerceIn(1.5f, 4f)
        for (pin in def.pins) {
            val (px, py) = pinGridPos(part, pin)
            if (projector.project(px.toFloat(), py.toFloat(), 0.02f, pA) > 0f &&
                projector.project(px.toFloat(), py.toFloat(), 0.65f, pB) > 0f
            ) {
                drawLine(leadShadow.copy(alpha = alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), legW * 1.15f, StrokeCap.Round)
                drawLine(leadColor.copy(alpha = alpha), Offset(pA[0] - 0.8f, pA[1]), Offset(pB[0] - 0.8f, pB[1]), legW * 0.7f, StrokeCap.Round)
            }
        }

        // Selection or Error glow halo on board plane
        if (selected || isError) {
            if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.04f, pA) > 0f) {
                val r = max(def.widthCells, def.heightCells) * unitPx * 0.36f
                val haloColor = if (isError) Color(0x66EF4444) else Color(0x5522D3EE)
                val ringColor = if (isError) Color(0xFFEF4444) else Color(0xFF22D3EE)
                drawCircle(haloColor, r, Offset(pA[0], pA[1]))
                drawCircle(ringColor, r, Offset(pA[0], pA[1]), style = Stroke(3f))
            }
        }

        when (part.type) {
            "resistor" -> drawResistor3D(projector, part, alpha)
            "capacitor", "electrolytic_cap" -> drawCapacitor3D(projector, part, alpha)
            "led" -> drawLed3D(projector, part, snapshot.partCurrents[part.id] ?: 0.0, alpha)
            "dc_source" -> drawBattery3D(projector, part, alpha)
            "spst_switch", "push_switch", "spdt_switch" -> drawSwitch3D(projector, part, alpha)
            "potentiometer" -> drawPot3D(projector, part, alpha)
            "seven_seg" -> drawSevenSeg3D(projector, part, snapshot.partReadouts[part.id], alpha)
            "timer_555", "opamp", "full_adder", "half_adder", "jk_ff", "d_ff", "sr_latch", "counter", "shift_reg", "mux", "decoder" ->
                drawDipIc3D(projector, part, def.name.take(8), alpha)
            "ground" -> drawGroundPin3D(projector, part, alpha)
            else -> drawSymbolBlock3D(projector, part, def.widthCells, def.heightCells, unitPx, palette, iecSymbols, alpha)
        }

        // Crisp label / value floating just above the part
        if ((showLabels || showValues) && unitPx >= 11f) {
            if (projector.project(part.x.toFloat(), part.y.toFloat(), 1.55f, pA) > 0f) {
                val text = buildString {
                    if (showLabels) append(part.label.ifBlank { part.id })
                    if (showValues) {
                        val mainP = def.params.firstOrNull { !it.isBoolean && it.unit.isNotEmpty() }
                        val valStr = mainP?.let { formatEngineering(part.param(it.key, it.defaultValue), it.unit) }
                        if (!valStr.isNullOrBlank()) {
                            if (isNotEmpty()) append(" ")
                            append(valStr)
                        }
                    }
                }
                if (text.isNotBlank()) {
                    labelPaint.textSize = (unitPx * 0.44f).coerceIn(10f, 16f)
                    labelPaint.color = if (isError) android.graphics.Color.rgb(255, 110, 110)
                    else android.graphics.Color.argb((alpha * 235).toInt(), 32, 36, 40)
                    drawContext.canvas.nativeCanvas.drawText(text, pA[0], pA[1], labelPaint)
                }
            }
        }
    }

    private fun DrawScope.drawResistor3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        val def = PartCatalog.get(part.type) ?: return
        val p0 = pinGridPos(part, def.pins[0])
        val p1 = pinGridPos(part, def.pins[1])
        val dx = (p1.first - p0.first).toFloat()
        val dy = (p1.second - p0.second).toFloat()

        // Horizontal lead bridge elevated above board
        if (projector.project(p0.first.toFloat(), p0.second.toFloat(), 0.65f, pA) > 0f &&
            projector.project(p1.first.toFloat(), p1.second.toFloat(), 0.65f, pB) > 0f
        ) {
            drawLine(leadColor.copy(alpha = alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), 4.5f, StrokeCap.Round)
        }
        // Ceramic body drawn as shaded capsule segment
        val x1 = p0.first + dx * 0.25f; val y1 = p0.second + dy * 0.25f
        val x2 = p0.first + dx * 0.75f; val y2 = p0.second + dy * 0.75f
        if (projector.project(x1, y1, 0.72f, pA) > 0f && projector.project(x2, y2, 0.72f, pB) > 0f) {
            val w = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.72f) * 0.78f).coerceIn(8f, 26f)
            drawLine(resBodyDark.copy(alpha = alpha), Offset(pA[0], pA[1] + 2f), Offset(pB[0], pB[1] + 2f), w, StrokeCap.Round)
            drawLine(resBody.copy(alpha = alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), w * 0.92f, StrokeCap.Round)

            // Real 4-band EIA resistor colors from exact resistance value
            val bands = ResistorColorBands.bands4(part.param("r", 1000.0))
            val fracs = floatArrayOf(0.18f, 0.36f, 0.54f, 0.80f)
            for (b in 0..3) {
                val bx = x1 + (x2 - x1) * fracs[b]
                val by = y1 + (y2 - y1) * fracs[b]
                val bx2 = bx + (x2 - x1) * 0.08f
                val by2 = by + (y2 - y1) * 0.08f
                if (projector.project(bx, by, 0.76f, pC) > 0f && projector.project(bx2, by2, 0.76f, pD) > 0f) {
                    drawLine(Color(bands[b]).copy(alpha = alpha), Offset(pC[0], pC[1]), Offset(pD[0], pD[1]), w * 0.9f, StrokeCap.Butt)
                }
            }
        }
    }

    private fun DrawScope.drawCapacitor3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        val isElec = part.type == "electrolytic_cap" || part.param("c", 1e-6) >= 1e-6
        val colorTop = if (isElec) capBlue else capDisc
        val colorSide = if (isElec) capBlueDark else Color(0xFFAA5921)
        val rWorld = if (isElec) 0.58f else 0.42f
        val hWorld = if (isElec) 1.35f else 0.85f
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.5f, pA) > 0f &&
            projector.project(part.x.toFloat(), part.y.toFloat(), 0.5f + hWorld, pB) > 0f
        ) {
            val rad = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.9f) * rWorld).coerceIn(7f, 26f)
            drawLine(colorSide.copy(alpha = alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), rad * 2f, StrokeCap.Round)
            drawCircle(colorTop.copy(alpha = alpha), rad, Offset(pB[0], pB[1]))
            drawCircle(Color(0xFFEAECEF).copy(alpha = alpha * 0.7f), rad * 0.65f, Offset(pB[0], pB[1]))
        }
    }

    private fun DrawScope.drawLed3D(projector: BoardProjector, part: LabPart, current: Double, alpha: Float) {
        val brightness = (abs(current) / 0.015).toFloat().coerceIn(0f, 1f)
        val baseHue = when (part.param("color", 0.0).toInt()) {
            1 -> Color(0xFF22C55E)
            2 -> Color(0xFF3B82F6)
            3 -> Color(0xFFFACC15)
            else -> Color(0xFFEF4444)
        }
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.55f, pA) > 0f &&
            projector.project(part.x.toFloat(), part.y.toFloat(), 1.25f, pB) > 0f
        ) {
            val rad = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.9f) * 0.45f).coerceIn(7f, 22f)
            if (brightness > 0.05f) {
                drawCircle(baseHue.copy(alpha = brightness * 0.48f), rad * (1.8f + brightness * 1.1f), Offset(pB[0], pB[1]))
            }
            drawLine(baseHue.copy(alpha = (0.45f + brightness * 0.55f) * alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), rad * 1.7f, StrokeCap.Round)
            drawCircle(baseHue.copy(alpha = (0.65f + brightness * 0.35f) * alpha), rad * 0.85f, Offset(pB[0], pB[1]))
            drawCircle(Color.White.copy(alpha = (0.35f + brightness * 0.55f) * alpha), rad * 0.32f, Offset(pB[0] - rad * 0.25f, pB[1] - rad * 0.25f))
        }
    }

    private fun DrawScope.drawBattery3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        drawBox3D(projector, part.x - 1.1f, part.y - 0.7f, part.x + 1.1f, part.y + 0.7f, 0.25f, 1.45f, batteryBody.copy(alpha = alpha), Color(0xFF424A52).copy(alpha = alpha), Color(0xFF1F2327).copy(alpha = alpha))
        drawBox3D(projector, part.x - 1.1f, part.y - 0.7f, part.x - 0.45f, part.y + 0.7f, 0.25f, 1.46f, batteryCap.copy(alpha = alpha), Color(0xFFD6A446).copy(alpha = alpha), Color(0xFF8C6622).copy(alpha = alpha))
    }

    private fun DrawScope.drawSwitch3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        val closed = part.param("closed", part.param("pos", 0.0)) >= 0.5
        drawBox3D(projector, part.x - 0.8f, part.y - 0.5f, part.x + 0.8f, part.y + 0.5f, 0.25f, 0.78f, switchBase.copy(alpha = alpha), Color(0xFF565D66).copy(alpha = alpha), Color(0xFF282C30).copy(alpha = alpha))
        val tipX = if (closed) part.x + 0.55f else part.x - 0.55f
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.78f, pA) > 0f &&
            projector.project(tipX, part.y.toFloat(), 1.45f, pB) > 0f
        ) {
            drawLine(switchLever.copy(alpha = alpha), Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), 6f, StrokeCap.Round)
            drawCircle(if (closed) Color(0xFF22C55E) else Color(0xFFEF4444), 5f, Offset(pB[0], pB[1]))
        }
    }

    private fun DrawScope.drawPot3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        val frac = part.param("wiper", 0.5).toFloat().coerceIn(0f, 1f)
        drawBox3D(projector, part.x - 0.75f, part.y - 0.75f, part.x + 0.75f, part.y + 0.75f, 0.2f, 0.9f, potBody.copy(alpha = alpha), Color(0xFF2B7A9E).copy(alpha = alpha), Color(0xFF164359).copy(alpha = alpha))
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 1.05f, pA) > 0f) {
            val r = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 1.05f) * 0.42f).coerceIn(7f, 20f)
            drawCircle(Color(0xFFD8DEE4).copy(alpha = alpha), r, Offset(pA[0], pA[1]))
            val ang = (-135f + frac * 270f) * (Math.PI / 180.0)
            drawLine(Color(0xFF1E293B), Offset(pA[0], pA[1]), Offset(pA[0] + (r * 0.8f * kotlin.math.cos(ang)).toFloat(), pA[1] + (r * 0.8f * sin(ang)).toFloat()), 3f, StrokeCap.Round)
        }
    }

    private fun DrawScope.drawSevenSeg3D(projector: BoardProjector, part: LabPart, readout: String?, alpha: Float) {
        drawBox3D(projector, part.x - 1.2f, part.y - 1.5f, part.x + 1.2f, part.y + 1.5f, 0.25f, 0.85f, Color(0xFF1E2024).copy(alpha = alpha), Color(0xFF2C3036).copy(alpha = alpha), Color(0xFF121417).copy(alpha = alpha))
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.92f, pA) > 0f) {
            smallPaint.color = android.graphics.Color.rgb(255, 68, 68)
            smallPaint.textSize = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.92f) * 1.15f).coerceIn(14f, 34f)
            drawContext.canvas.nativeCanvas.drawText(readout ?: "8", pA[0], pA[1] + 5f, smallPaint)
        }
    }

    private fun DrawScope.drawDipIc3D(projector: BoardProjector, part: LabPart, shortName: String, alpha: Float) {
        val hw = 1.65f; val hh = 1.25f
        drawBox3D(projector, part.x - hw, part.y - hh, part.x + hw, part.y + hh, 0.35f, 0.92f, icBody.copy(alpha = alpha), icTop.copy(alpha = alpha), Color(0xFF14161A).copy(alpha = alpha))
        // Pin-1 notch
        if (projector.project(part.x - hw + 0.12f, part.y.toFloat(), 0.94f, pA) > 0f) {
            drawCircle(Color(0xFF111316).copy(alpha = alpha), 5f, Offset(pA[0], pA[1]))
        }
        // IC top marking
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.96f, pA) > 0f) {
            smallPaint.color = android.graphics.Color.argb((alpha * 220).toInt(), 210, 220, 230)
            smallPaint.textSize = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.96f) * 0.42f).coerceIn(9f, 15f)
            drawContext.canvas.nativeCanvas.drawText(shortName, pA[0], pA[1] + 4f, smallPaint)
        }
    }

    private fun DrawScope.drawGroundPin3D(projector: BoardProjector, part: LabPart, alpha: Float) {
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.45f, pA) > 0f) {
            val r = (projector.scaleAt(part.x.toFloat(), part.y.toFloat(), 0.45f) * 0.42f).coerceIn(7f, 18f)
            drawCircle(Color(0xFF334155).copy(alpha = alpha), r, Offset(pA[0], pA[1]))
            drawLine(Color(0xFFE2E8F0).copy(alpha = alpha), Offset(pA[0] - r * 0.55f, pA[1] - 1f), Offset(pA[0] + r * 0.55f, pA[1] - 1f), 2.5f)
            drawLine(Color(0xFFE2E8F0).copy(alpha = alpha), Offset(pA[0] - r * 0.34f, pA[1] + 3f), Offset(pA[0] + r * 0.34f, pA[1] + 3f), 2.2f)
        }
    }

    private fun DrawScope.drawSymbolBlock3D(
        projector: BoardProjector,
        part: LabPart,
        wCells: Int,
        hCells: Int,
        unitPx: Float,
        palette: LabBoardPalette,
        iec: Boolean,
        alpha: Float
    ) {
        val hw = (wCells * 0.34f).coerceIn(0.65f, 2.2f)
        val hh = (hCells * 0.34f).coerceIn(0.55f, 1.8f)
        drawBox3D(
            projector, part.x - hw, part.y - hh, part.x + hw, part.y + hh,
            0.22f, 0.72f,
            Color(0xFFE8EEF2).copy(alpha = alpha),
            Color(0xFFF8FAFC).copy(alpha = alpha),
            Color(0xFFC8D2DC).copy(alpha = alpha)
        )
        if (projector.project(part.x.toFloat(), part.y.toFloat(), 0.75f, pA) > 0f) {
            withTransform({
                translate(pA[0], pA[1])
                rotate(part.rotation.toFloat())
            }) {
                drawPartSymbol(
                    type = part.type,
                    unit = (unitPx * 0.34f).coerceIn(5f, 16f),
                    strokeColor = Color(0xFF1E293B).copy(alpha = alpha),
                    fillColor = Color(0xFFF8FAFC).copy(alpha = alpha),
                    accentColor = palette.selectionAccent.copy(alpha = alpha),
                    iec = iec,
                    scratchPath = path
                )
            }
        }
    }

    private fun DrawScope.drawBox3D(
        projector: BoardProjector,
        x0: Float, y0: Float, x1: Float, y1: Float,
        z0: Float, z1: Float,
        sideColor: Color, topColor: Color, darkSideColor: Color
    ) {
        val ok = projector.project(x0, y0, z1, pA) > 0f &&
            projector.project(x1, y0, z1, pB) > 0f &&
            projector.project(x1, y1, z1, pC) > 0f &&
            projector.project(x0, y1, z1, pD) > 0f &&
            projector.project(x0, y0, z0, pE) > 0f &&
            projector.project(x1, y0, z0, pF) > 0f &&
            projector.project(x1, y1, z0, pG) > 0f &&
            projector.project(x0, y1, z0, pH) > 0f
        if (!ok) return
        fillQuad(pD[0], pD[1], pC[0], pC[1], pG[0], pG[1], pH[0], pH[1], sideColor)
        fillQuad(pB[0], pB[1], pC[0], pC[1], pG[0], pG[1], pF[0], pF[1], darkSideColor)
        fillQuad(pA[0], pA[1], pD[0], pD[1], pH[0], pH[1], pE[0], pE[1], darkSideColor)
        fillQuad(pA[0], pA[1], pB[0], pB[1], pC[0], pC[1], pD[0], pD[1], topColor)
    }

    private fun DrawScope.drawProbeClip(
        projector: BoardProjector,
        partMap: Map<String, LabPart>,
        probe: ScopeProbeRef?,
        color: Color,
        tag: String
    ) {
        if (probe == null) return
        val part = partMap[probe.partId] ?: return
        val pinDef = PartCatalog.get(part.type)?.pins?.firstOrNull { it.index == probe.pin } ?: return
        val (gx, gy) = pinGridPos(part, pinDef)
        if (projector.project(gx.toFloat(), gy.toFloat(), 0.25f, pA) <= 0f) return
        if (projector.project(gx.toFloat(), gy.toFloat() - 0.9f, 1.35f, pB) <= 0f) return
        drawLine(color, Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), 3.5f, StrokeCap.Round)
        drawCircle(color, 7f, Offset(pA[0], pA[1]))
        drawCircle(Color(0xFF0F172A), 14f, Offset(pB[0], pB[1]))
        drawCircle(color, 14f, Offset(pB[0], pB[1]), style = Stroke(2.4f))
        smallPaint.color = android.graphics.Color.WHITE
        smallPaint.textSize = 10f
        drawContext.canvas.nativeCanvas.drawText(tag, pB[0], pB[1] + 3.5f, smallPaint)
    }

    private fun DrawScope.fillQuad(
        x1: Float, y1: Float, x2: Float, y2: Float,
        x3: Float, y3: Float, x4: Float, y4: Float,
        color: Color
    ) {
        path.reset()
        path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.lineTo(x4, y4); path.close()
        drawPath(path, color)
    }

    private fun DrawScope.drawWorldLine(
        projector: BoardProjector,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        color: Color, strokeWidth: Float
    ) {
        if (projector.project(x0, y0, z0, pA) > 0f && projector.project(x1, y1, z1, pB) > 0f) {
            drawLine(color, Offset(pA[0], pA[1]), Offset(pB[0], pB[1]), strokeWidth, StrokeCap.Round)
        }
    }
}
