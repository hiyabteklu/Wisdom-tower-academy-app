package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomExpandable
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim
import androidx.compose.ui.graphics.Color

/**
 * Single "More" bottom sheet combining everything that previously lived in the right drawer
 * and files menu: Rename, Save, Open, Share circuit file, Export PNG, Manuals, Display switches,
 * and a collapsed Simulation section.
 */
@Composable
fun LabMoreBottomSheet(
    circuitName: String,
    settings: LabSettings,
    onRename: (String) -> Unit,
    onSave: () -> Unit,
    onOpen: () -> Unit,
    onShareFile: () -> Unit,
    onExportPng: () -> Unit,
    onOpenManuals: () -> Unit,
    onUpdateSettings: (LabSettings) -> Unit,
    onClose: () -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(circuitName) { mutableStateOf(circuitName) }
    var simExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(LabColors.secondary.copy(alpha = 0.4f))
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "More",
                    color = LabColors.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = LabColors.body)
                }
            }

            SectionHeader("Circuit")
            MoreActionRow(Icons.Filled.Edit, "Rename") {
                renameDraft = circuitName
                showRenameDialog = true
            }
            MoreActionRow(Icons.Filled.Save, "Save") {
                onClose()
                onSave()
            }
            MoreActionRow(Icons.Filled.FolderOpen, "Open") {
                onClose()
                onOpen()
            }
            MoreActionRow(Icons.Filled.Share, "Share circuit file") {
                onClose()
                onShareFile()
            }
            MoreActionRow(Icons.Filled.Image, "Export picture (PNG)") {
                onClose()
                onExportPng()
            }
            MoreActionRow(Icons.AutoMirrored.Filled.MenuBook, "Manuals") {
                onClose()
                onOpenManuals()
            }

            Spacer(Modifier.height(12.dp))
            SectionHeader("Display")
            SwitchRow("Voltage colours", settings.showVoltages) {
                onUpdateSettings(settings.copy(showVoltages = it))
            }
            SwitchRow("Current dots", settings.showCurrentDots) {
                onUpdateSettings(settings.copy(showCurrentDots = it))
            }
            SwitchRow("Part labels", settings.showLabels) {
                onUpdateSettings(settings.copy(showLabels = it))
            }
            SwitchRow("Part values", settings.showValues) {
                onUpdateSettings(settings.copy(showValues = it))
            }
            SwitchRow("IEC symbols", settings.iecSymbols) {
                onUpdateSettings(settings.copy(iecSymbols = it))
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { simExpanded = !simExpanded }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Simulation",
                    color = LabColors.gold,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Icon(
                    imageVector = if (simExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = LabColors.gold
                )
            }

            WisdomExpandable(visible = simExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceRow(
                        label = "Integration",
                        options = listOf(
                            "Backward Euler" to (settings.integration == IntegrationMethod.BACKWARD_EULER),
                            "Trapezoidal" to (settings.integration == IntegrationMethod.TRAPEZOIDAL)
                        ),
                        onPick = { idx ->
                            val method = if (idx == 0) IntegrationMethod.BACKWARD_EULER else IntegrationMethod.TRAPEZOIDAL
                            onUpdateSettings(settings.copy(integration = method))
                        }
                    )
                    StepperRow(
                        label = "Time step",
                        valueText = formatEngineering(settings.timeStepSec, "s"),
                        onMinus = {
                            onUpdateSettings(settings.copy(timeStepSec = (settings.timeStepSec * 0.5).coerceAtLeast(1e-7)))
                        },
                        onPlus = {
                            onUpdateSettings(settings.copy(timeStepSec = (settings.timeStepSec * 2.0).coerceAtMost(0.01)))
                        }
                    )
                    StepperRow(
                        label = "Simulation speed",
                        valueText = "${formatEngineering(settings.simSpeed, "")}x",
                        onMinus = {
                            onUpdateSettings(settings.copy(simSpeed = (settings.simSpeed * 0.5).coerceAtLeast(0.1)))
                        },
                        onPlus = {
                            onUpdateSettings(settings.copy(simSpeed = (settings.simSpeed * 2.0).coerceAtMost(10.0)))
                        }
                    )
                    StepperRow(
                        label = "Current dot speed",
                        valueText = "${formatEngineering(settings.currentSpeed, "")}x",
                        onMinus = {
                            onUpdateSettings(settings.copy(currentSpeed = (settings.currentSpeed * 0.5).coerceAtLeast(0.25)))
                        },
                        onPlus = {
                            onUpdateSettings(settings.copy(currentSpeed = (settings.currentSpeed * 2.0).coerceAtMost(4.0)))
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename circuit", color = LabColors.title, fontFamily = OutfitFontFamily) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameDraft.isNotBlank()) onRename(renameDraft.trim())
                    showRenameDialog = false
                }) { Text("Save", color = LabColors.gold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = LabColors.secondary) }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = LabColors.gold,
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun MoreActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = LabColors.blue, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = LabColors.title,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = LabColors.body,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 14.sp
        )
        val isDark = AppThemeMode.isDark
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WisdomDarkOnCyan,
                checkedTrackColor = WisdomCyan,
                checkedBorderColor = WisdomCyan,
                uncheckedThumbColor = if (isDark) Color(0xFFB6C2D2) else Color(0xFF64748B),
                uncheckedTrackColor = if (isDark) Color(0x28FFFFFF) else Color(0x220B1B33),
                uncheckedBorderColor = WisdomGlassBorder
            )
        )
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<Pair<String, Boolean>>, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = LabColors.secondary, fontFamily = PlusJakartaSansFontFamily, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, (name, active) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) LabColors.blue.copy(alpha = 0.18f) else LabColors.boardSurface.copy(alpha = 0.5f))
                        .border(1.dp, if (active) LabColors.blue else WisdomGlassBorder, RoundedCornerShape(999.dp))
                        .clickable { onPick(idx) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        name,
                        color = if (active) LabColors.blue else LabColors.secondary,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(label: String, valueText: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = LabColors.body, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onMinus) { Text("Less", color = LabColors.blue, fontSize = 12.sp) }
            Text(valueText, color = LabColors.title, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onPlus) { Text("More", color = LabColors.blue, fontSize = 12.sp) }
        }
    }
}
