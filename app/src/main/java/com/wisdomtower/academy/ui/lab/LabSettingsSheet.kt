package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/**
 * Right-sliding (~65% width) Settings drawer matching `docs/VIRTUAL_LAB_UI.md`.
 * Top: circuit name + rename pencil. Middle: working switches & speeds. Bottom: wide Actions menu.
 */
@Composable
fun LabSettingsSheet(
    settings: LabSettings,
    onUpdate: (LabSettings) -> Unit,
    onClose: () -> Unit,
    circuitName: String = "Untitled circuit",
    onRename: ((String) -> Unit)? = null,
    onJumpScope: (() -> Unit)? = null,
    onJumpCircuit: (() -> Unit)? = null,
    onJumpFit: (() -> Unit)? = null,
    onOpenManuals: (() -> Unit)? = null,
    onOpenMore: (() -> Unit)? = null
) {
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(circuitName) { mutableStateOf(circuitName) }
    var showActions by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .fillMaxHeight()
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder)
                .clickable(enabled = false) {}
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        circuitName,
                        color = WisdomInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRename != null) {
                        TextButton(onClick = {
                            renameText = circuitName
                            showRename = true
                        }) {
                            Text("\u270E", color = WisdomCyan, fontSize = 16.sp)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(WisdomGlassBorder))
                Spacer(Modifier.height(6.dp))

                SettingSwitch("Show voltage", settings.showVoltages) { onUpdate(settings.copy(showVoltages = it)) }
                SettingSwitch("Show current dots", settings.showCurrentDots) { onUpdate(settings.copy(showCurrentDots = it)) }
                SettingSwitch("Show labels", settings.showLabels) { onUpdate(settings.copy(showLabels = it)) }
                SettingSwitch("Show values", settings.showValues) { onUpdate(settings.copy(showValues = it)) }
                SettingSwitch("IEC symbols", settings.iecSymbols) { onUpdate(settings.copy(iecSymbols = it)) }

                Spacer(Modifier.height(10.dp))
                Text("Integration", color = WisdomMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsChip("Euler", settings.integration == IntegrationMethod.BACKWARD_EULER) {
                        onUpdate(settings.copy(integration = IntegrationMethod.BACKWARD_EULER))
                    }
                    SettingsChip("Trap", settings.integration == IntegrationMethod.TRAPEZOIDAL) {
                        onUpdate(settings.copy(integration = IntegrationMethod.TRAPEZOIDAL))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Time step: ${formatEngineering(settings.timeStepSec, "s")}", color = WisdomInk, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    listOf(1e-6 to "1\u00B5s", 5e-6 to "5\u00B5s", 2e-5 to "20\u00B5s", 2e-4 to "200\u00B5s").forEach { (dt, label) ->
                        SettingsChip(label, kotlin.math.abs(settings.timeStepSec - dt) < dt * 0.25) {
                            onUpdate(settings.copy(timeStepSec = dt))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Sim speed: ${"%.1f".format(settings.simSpeed)}x", color = WisdomInk, fontSize = 13.sp)
                Slider(
                    value = settings.simSpeed.toFloat().coerceIn(0.1f, 5f),
                    onValueChange = { onUpdate(settings.copy(simSpeed = it.toDouble())) },
                    valueRange = 0.1f..5f
                )

                Text("Current speed: ${"%.1f".format(settings.currentSpeed)}x", color = WisdomInk, fontSize = 13.sp)
                Slider(
                    value = settings.currentSpeed.toFloat().coerceIn(0.25f, 4f),
                    onValueChange = { onUpdate(settings.copy(currentSpeed = it.toDouble())) },
                    valueRange = 0.25f..4f
                )
            }

            Spacer(Modifier.height(8.dp))
            if (showActions) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WisdomGlassFillStrong)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onJumpScope != null) ActionTile("Scope", Modifier.weight(1f)) { onJumpScope(); onClose() }
                        if (onJumpCircuit != null) ActionTile("Circuit", Modifier.weight(1f)) { onJumpCircuit(); onClose() }
                        if (onJumpFit != null) ActionTile("Fit", Modifier.weight(1f)) { onJumpFit(); onClose() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onOpenManuals != null) ActionTile("Manuals", Modifier.weight(1f)) { onOpenManuals(); onClose() }
                        if (onOpenMore != null) ActionTile("Files / Export", Modifier.weight(1f)) { onOpenMore(); onClose() }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(WisdomCyan.copy(alpha = 0.18f))
                    .border(1.dp, WisdomCyan, RoundedCornerShape(14.dp))
                    .clickable { showActions = !showActions },
                contentAlignment = Alignment.Center
            ) {
                Text(if (showActions) "Hide Actions" else "Actions", color = WisdomCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }

    if (showRename && onRename != null) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename circuit") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    onRename(renameText)
                    showRename = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ActionTile(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = WisdomInk, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.2f) else WisdomGlassFillStrong)
            .border(1.dp, if (active) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) WisdomCyan else WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
