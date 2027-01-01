package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.data.lab.view.GridBounds
import com.wisdomtower.academy.ui.lab.FuncGenWave
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Instrument design sizes in dp. One grid cell equals [BENCH_CELL_DP] of instrument. */
const val BENCH_CELL_DP = 24f
const val BENCH_WIDTH_DP = SCOPE_FACE_WIDTH / 2f
const val BENCH_SCOPE_HEIGHT_DP = SCOPE_FACE_HEIGHT / 2f
const val BENCH_HANDLE_DP = 48f

fun lab3Source(circuit: LabCircuit) = circuit.parts.firstOrNull { part ->
    part.type == "pulse_source" || FuncGenWave.entries.any { it.partType == part.type }
}

/** Where the instruments sit on the board, in grid cells, and how far each is enlarged. */
class Lab3BenchLayout {
    var scope by mutableStateOf(Offset.Zero)
    var generator by mutableStateOf(Offset.Zero)
    var meter by mutableStateOf(Offset.Zero)
    var meterZoom by mutableFloatStateOf(1f)
    /** Pins the meter tips touch; null while a tip hangs free. */
    var meterRed by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)
    var meterBlack by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)
    var meterRedSocket by mutableStateOf(com.wisdomtower.academy.ui.bread3d.MeterRedSocket.V_OHM)
    var meterFuseBlown by mutableStateOf(false)

    /** Pins the function generator red (signal) and black (ground) tips touch; null while parked. */
    var genSigPin by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)
    var genGndPin by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)
    var genAutoAttachedFor by mutableStateOf<String?>(null)
    var genPowerOn by mutableStateOf(false)
    var genFreq by androidx.compose.runtime.mutableDoubleStateOf(1000.0)
    var genAmp by androidx.compose.runtime.mutableDoubleStateOf(5.0)
    var genOffset by androidx.compose.runtime.mutableDoubleStateOf(0.0)
    var genDuty by androidx.compose.runtime.mutableDoubleStateOf(0.5)
    var genWave by mutableStateOf(FuncGenWave.SINE)
    /** Monotonically bumped when standalone generator params change so Lab3Screen refreshes the Simulator. */
    var genRevision by androidx.compose.runtime.mutableIntStateOf(0)

    fun zoomMeter(factor: Float) {
        val next = (meterZoom * factor).coerceIn(0.6f, 3f)
        meter -= Offset(METER_WIDTH_DP, METER_WIDTH_DP * 1279f / 885f + BENCH_HANDLE_DP) *
            ((next - meterZoom) / 2f / BENCH_CELL_DP)
        meterZoom = next
    }
    var generatorHeightDp by mutableFloatStateOf(320f)
    var scopeZoom by mutableFloatStateOf(1f)
    var generatorZoom by mutableFloatStateOf(1f)
    private var placedFor: String? = null
    var genDetached by mutableStateOf(false)
    private var order by mutableStateOf(listOf(0, 1, 2))
    fun raise(id: Int) { order = order - id + id }
    fun z(id: Int) = 0.1f * (order.indexOf(id) + 1)

    fun reset() {
        placedFor = null
        meterZoom = 1f
        meterRed = null
        meterBlack = null
        meterFuseBlown = false
        genDetached = false
        genSigPin = null
        genGndPin = null
        genAutoAttachedFor = null
        genPowerOn = false
        genRevision++
        scopeZoom = 1f
        generatorZoom = 1f
    }

    /** Resizes the scope about its own centre. */
    fun zoomScope(factor: Float) {
        val next = (scopeZoom * factor).coerceIn(0.6f, 3f)
        scope -= centreShift(next - scopeZoom, BENCH_SCOPE_HEIGHT_DP)
        scopeZoom = next
    }

    /** Resizes the generator about its own centre. */
    fun zoomGenerator(factor: Float) {
        val next = (generatorZoom * factor).coerceIn(0.6f, 3f)
        generator -= centreShift(next - generatorZoom, generatorHeightDp)
        generatorZoom = next
    }

    private fun centreShift(change: Float, heightDp: Float) =
        Offset(BENCH_WIDTH_DP, heightDp + BENCH_HANDLE_DP) * (change / 2f / BENCH_CELL_DP)

    /**
     * Puts the instruments above the circuit, once per circuit, stacked so each stays full size:
     * the function generator on top, the scope directly under it, and the multimeter at the
     * top right beside them. Nothing overlaps.
     */
    fun placeIfNeeded(target: GridBounds, circuit: LabCircuit) {
        if (placedFor == circuit.name) return
        placedFor = circuit.name
        val width = BENCH_WIDTH_DP / BENCH_CELL_DP
        val meterWidth = METER_WIDTH_DP / BENCH_CELL_DP
        val gap = 1f
        val genHeight = (generatorHeightDp + BENCH_HANDLE_DP) / BENCH_CELL_DP
        val scopeHeight = (BENCH_SCOPE_HEIGHT_DP + BENCH_HANDLE_DP) / BENCH_CELL_DP
        val meterHeight = (METER_WIDTH_DP * 1572f / 885f + BENCH_HANDLE_DP) / BENCH_CELL_DP
        val stackHeight = genHeight + gap + scopeHeight
        val height = max(stackHeight, meterHeight)
        val left = target.centerX - (width + meterWidth + gap) / 2f
        val top = target.minY - height - 6f
        generator = Offset(left, top)
        scope = Offset(left, top + genHeight + gap)
        meter = Offset(left + width + gap, top)
    }

    fun bounds(scopeShown: Boolean): GridBounds? {
        val width = BENCH_WIDTH_DP / BENCH_CELL_DP
        val boxes = mutableListOf<GridBounds>()
        if (scopeShown) {
            val h = (BENCH_SCOPE_HEIGHT_DP + BENCH_HANDLE_DP) / BENCH_CELL_DP
            boxes += GridBounds(scope.x, scope.y, scope.x + width * scopeZoom, scope.y + h * scopeZoom)
        }
        // meter, including its hanging probes
        boxes += GridBounds(meter.x, meter.y, meter.x + meterZoom * METER_WIDTH_DP / BENCH_CELL_DP,
            meter.y + meterZoom * (BENCH_HANDLE_DP + METER_WIDTH_DP * 1572f / 885f) / BENCH_CELL_DP)
        run {
            val h = (generatorHeightDp + BENCH_HANDLE_DP) / BENCH_CELL_DP
            boxes += GridBounds(
                generator.x, generator.y,
                generator.x + width * generatorZoom, generator.y + h * generatorZoom
            )
        }
        return boxes.reduceOrNull { a, b ->
            GridBounds(min(a.minX, b.minX), min(a.minY, b.minY), max(a.maxX, b.maxX), max(a.maxY, b.maxY))
        }
    }
}

/**
 * One instrument on the board: follows pan and zoom, moved by its top grip, resized by pinching it.
 *
 * POSITION RULE (do not change): the layout box is sized from the instrument alone, never from its
 * screen position. The old version sized the box as "board origin to far edge", so when an
 * instrument went off the top or left of the screen that size collapsed and Compose clamped the
 * body against the screen edge, while the probe leads (drawn from true grid coordinates) kept
 * moving. Bodies and leads then separated and overlapped. Now the body is placed at the origin of
 * its own box and moved to (x, y) with a graphics-layer translation, which may be negative and is
 * never clamped. The box is also positioned with an offset that ignores the parent size, so it
 * can sit anywhere, including outside the screen.
 *
 * SIZE RULE (do not change): the size reported to the parent must stay inside the parent's
 * constraints. If a zoomed instrument reports a box wider or taller than the screen, Compose
 * centres it on the space allowed, which shifts the body away from its leads and the plugs leave
 * their sockets. For the same reason nothing may scale or lift the body on its own (for example
 * while it is held), because the leads are drawn from the grid position and zoom only.
 *
 * The touch area still matches the scaled body: the layer scale and translation move the hit area
 * with it.
 */
@Composable
fun Lab3Instrument(
    viewport: BoardViewport,
    cameraTick: Int,
    position: Offset,
    zoom: Float,
    onZoom: (Float) -> Unit,
    onMove: (Offset) -> Unit,
    onMoveEnd: () -> Unit,
    onHeightDp: (Float) -> Unit = {},
    widthDp: Float = BENCH_WIDTH_DP,
    modifier: Modifier = Modifier,
    onFront: () -> Unit = {},
    content: @Composable () -> Unit
) {
    if (cameraTick < 0) return
    val density = LocalDensity.current.density
    val cellPx = BENCH_CELL_DP * density
    val scale = viewport.cellPx / cellPx * zoom
    // True screen position of the instrument's top-left corner. May be negative or beyond the screen.
    val x = viewport.gridToScreenX(position.x)
    val y = viewport.gridToScreenY(position.y)
    val move by rememberUpdatedState(onMove)
    val moveEnd by rememberUpdatedState(onMoveEnd)
    val pinch by rememberUpdatedState(onZoom)
    // A drag is measured in the instrument's own pixels, so its zoom counts.
    val currentZoom by rememberUpdatedState(zoom)
    var held by remember { mutableStateOf(false) }
    val front by rememberUpdatedState(onFront)
    Column(
        modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints())
                val scaledW = max(1, (placeable.width * scale).roundToInt())
                val scaledH = max(1, (placeable.height * scale).roundToInt())
                // Never report more than the parent allows, or Compose re-centres the body.
                layout(constraints.constrainWidth(scaledW), constraints.constrainHeight(scaledH)) {
                    // Place at the box origin and move with a layer translation, which is never clamped.
                    placeable.placeWithLayer(0, 0) {
                        scaleX = scale
                        scaleY = scale
                        translationX = x
                        translationY = y
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
            .requiredWidth(widthDp.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    front()
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .height(BENCH_HANDLE_DP.dp)
                .requiredWidth(minOf(300f, widthDp).dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { held = true },
                        onDragEnd = { held = false; moveEnd() },
                        onDragCancel = { held = false; moveEnd() }
                    ) { change, drag ->
                        change.consume()
                        move(drag * (currentZoom / cellPx))
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val metal = Brush.verticalGradient(listOf(Color(0xFFD9DCE0), Color(0xFF8A9098)))
                // Two posts bolted to the top of the case.
                for (x in listOf(w * 0.07f, w * 0.87f)) {
                    drawRoundRect(metal, Offset(x, h * 0.30f), Size(w * 0.06f, h * 0.70f), CornerRadius(5.dp.toPx()))
                    drawRoundRect(Color(0xFF4A4F57), Offset(x - w * 0.015f, h * 0.84f),
                        Size(w * 0.09f, h * 0.16f), CornerRadius(3.dp.toPx()))
                }
                // Rubber grip.
                val grip = if (held) listOf(Color(0xFF59616D), Color(0xFF2C313A))
                else listOf(Color(0xFF454B55), Color(0xFF17191E))
                drawRoundRect(Brush.verticalGradient(grip, startY = 0f, endY = h * 0.62f),
                    Offset(w * 0.04f, 0f), Size(w * 0.92f, h * 0.62f), CornerRadius(h * 0.31f))
                drawLine(Color(0x55FFFFFF), Offset(w * 0.12f, h * 0.09f), Offset(w * 0.88f, h * 0.09f), 2.dp.toPx())
                for (i in 0..4) {
                    for (x in listOf(w * (0.17f + i * 0.028f), w * (0.72f + i * 0.028f))) {
                        drawLine(Color(0x88000000), Offset(x, h * 0.15f), Offset(x, h * 0.48f), 3.dp.toPx())
                    }
                }
            }
            Box(Modifier.height((BENCH_HANDLE_DP * 0.62f).dp), contentAlignment = Alignment.Center) {
                Text("MOVE", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }
        }
        Box(
            Modifier
                .onSizeChanged { onHeightDp(it.height / density) }
        ) { content() }
    }
}
