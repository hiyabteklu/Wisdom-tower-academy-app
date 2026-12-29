package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomBarFill
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder

/**
 * Floating workspace controls:
 * - Play/Pause/Reset (bottom-left) and Fit/Add (bottom-right)
 * - One clean, aligned component action bar that avoids covering the selected part
 *   (Value, Probe, Rotate, Info, Copy, Replace, Delete — showing only what applies).
 * - Multi-select bar (count, Copy, Delete, Close) when parts are long-pressed.
 */
@Composable
fun BoxScope.Lab3Actions(
    vm: LabViewModel,
    controller: Lab2SimController,
    editor: Lab3Editor,
    viewport: BoardViewport,
    cameraTick: Int,
    running: Boolean,
    onValue: (String) -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onReplace: () -> Unit,
    onFit: () -> Unit,
    onAdd: () -> Unit
) {
    val circuit by vm.circuit.collectAsState()
    val partId by vm.selectedPartId.collectAsState()
    val wireId by vm.selectedWireId.collectAsState()
    val pin by vm.selectedPin.collectAsState()
    val multi = editor.selectedPartIds
    val part = circuit.parts.firstOrNull { it.id == partId && it.type != NodeBuilder.JUNCTION_TYPE }
    val def = part?.let { PartCatalog.get(it.type) }
    val hasEditableValue = def?.primaryParamKey != null
    val wiring = editor.wireStart != null
    val canDelete = partId != null || wireId != null || editor.isJoint(pin)

    // Decide whether the floating bar goes at top or bottom so it never covers the selected part.
    val placeAtTop = run {
        if (cameraTick < 0) false
        val targetPart = when {
            multi.isNotEmpty() -> circuit.parts.firstOrNull { it.id in multi }
            part != null -> part
            else -> null
        }
        val sy = targetPart?.let { viewport.gridToScreenY(it.y.toFloat()) } ?: 0f
        viewport.viewHeightPx > 1f && sy > viewport.viewHeightPx * 0.52f
    }

    val barAlignment = if (placeAtTop) Alignment.TopCenter else Alignment.BottomCenter
    val barModifier = if (placeAtTop) {
        Modifier.align(barAlignment).padding(top = 64.dp, start = 12.dp, end = 12.dp)
    } else {
        Modifier.align(barAlignment).navigationBarsPadding().padding(bottom = 82.dp, start = 12.dp, end = 12.dp)
    }

    if (multi.isNotEmpty()) {
        ActionBarContainer(barModifier) {
            Text(
                text = "${multi.size} selected",
                color = Lab2Colors.gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            BarButton(Icons.Default.ContentCopy, "Copy") { editor.copySelected() }
            BarButton(Icons.Default.Delete, "Delete", tint = Lab2Colors.error) { editor.delete() }
            BarButton(Icons.Default.Close, "Done") { editor.clearMultiSelect() }
        }
    } else if (wiring || partId != null || wireId != null || pin != null) {
        ActionBarContainer(barModifier) {
            if (wiring) BarButton(Icons.Default.Close, "Cancel") { editor.cancelAll() }
            if (part != null && hasEditableValue) BarButton(Icons.Default.Tune, "Value") { onValue(part.id) }
            BarButton(Icons.Default.Timeline, "Probe") { editor.probeSelection() }
            if (part != null) {
                BarButton(Icons.Default.RotateRight, "Rotate") { vm.rotateSelected() }
                BarButton(Icons.Default.Info, "Info") { onOpenPartDoc(part.type) }
                BarButton(Icons.Default.ContentCopy, "Copy") { editor.copySelected() }
                BarButton(Icons.Default.SwapHoriz, "Replace", onClick = onReplace)
            }
            if (canDelete) BarButton(Icons.Default.Delete, "Delete", tint = Lab2Colors.error) { editor.delete() }
        }
    }

    // Bottom corner controls
    Row(
        Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Lab3RoundButton(
            icon = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
            label = if (running) "Pause" else "Play",
            primary = true
        ) { controller.toggleRun() }
        Lab3RoundButton(Icons.Default.Refresh, "Reset") { controller.reset() }
    }
    Row(
        Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Lab3RoundButton(Icons.Default.CenterFocusStrong, "Fit", onClick = onFit)
        Lab3RoundButton(Icons.Default.Add, "Add", primary = true, onClick = onAdd)
    }
}

@Composable
private fun ActionBarContainer(
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    val trackBacking = WisdomBarFill
    Row(
        modifier = modifier
            .clip(shape)
            .background(trackBacking)
            .border(1.dp, WisdomGlassBorder, shape)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun BarButton(
    icon: ImageVector,
    label: String,
    tint: Color = Lab2Colors.title,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .size(width = 48.dp, height = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
