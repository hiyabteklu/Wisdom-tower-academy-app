package com.wisdomtower.academy.ui.lab3

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2SpeedPresets
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted

/** Top bar menu: speed, display toggles, save, share. */
@Composable
fun Lab3Menu(
    vm: LabViewModel,
    controller: Lab2SimController,
    speed: Double,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val circuit by vm.circuit.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()
    val settings = circuit.settings
    val isDark = AppThemeMode.isDark
    val surface = if (isDark) Color(0xF50E1726) else Color(0xF5F8F5EE)
    val rowSurface = if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
    val shape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth(0.90f)
                .clip(shape)
                .background(surface)
                .border(1.dp, WisdomGlassBorder, shape)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Simulation Settings",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = WisdomInk,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowSurface)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Speed",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    color = WisdomInk,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                StepperCircle("−") { controller.stepSimSpeed(-1) }
                Text(
                    Lab2SpeedPresets.format(speed),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = WisdomCyan,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                StepperCircle("+") { controller.stepSimSpeed(1) }
            }
            Lab3Toggle("Current dots", settings.showCurrentDots, rowSurface) {
                vm.updateSettings(settings.copy(showCurrentDots = it))
            }
            Lab3Toggle("Labels", settings.showLabels, rowSurface) {
                vm.updateSettings(settings.copy(showLabels = it))
            }
            Lab3Toggle("Values", settings.showValues, rowSurface) {
                vm.updateSettings(settings.copy(showValues = it))
            }
            Lab3Toggle("IEC symbols", settings.iecSymbols, rowSurface) {
                vm.updateSettings(settings.copy(iecSymbols = it))
            }
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuCapsuleButton("Save", primary = true, modifier = Modifier.weight(1f)) {
                    val saved = LabStore.save(context, circuit, currentFileName)
                    vm.markSaved(saved, circuit.name)
                    onClose()
                }
                MenuCapsuleButton("Share", primary = false, modifier = Modifier.weight(1f)) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, circuit.name)
                        putExtra(Intent.EXTRA_TEXT, LabJsonCodec.encode(circuit))
                    }
                    context.startActivity(Intent.createChooser(send, "Share circuit"))
                    onClose()
                }
                MenuCapsuleButton("Close", primary = false, subtle = true, modifier = Modifier.weight(1f), onClick = onClose)
            }
        }
    }
}

@Composable
private fun StepperCircle(symbol: String, onClick: () -> Unit) {
    val isDark = AppThemeMode.isDark
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(WisdomCyan.copy(alpha = if (isDark) 0.16f else 0.12f))
            .border(1.dp, WisdomCyan.copy(alpha = 0.50f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = WisdomCyan,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MenuCapsuleButton(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    subtle: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = AppThemeMode.isDark
    val fill = when {
        primary -> WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.15f)
        subtle -> if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
        else -> if (isDark) Color(0x1FFFFFFF) else Color(0x140B1B33)
    }
    val stroke = when {
        primary -> WisdomCyan.copy(alpha = 0.65f)
        else -> WisdomGlassBorder
    }
    val textColor = when {
        primary -> WisdomCyan
        subtle -> WisdomMuted
        else -> WisdomInk
    }
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(fill)
            .border(1.dp, stroke, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun Lab3Toggle(label: String, checked: Boolean, rowSurface: Color, onToggle: (Boolean) -> Unit) {
    val isDark = AppThemeMode.isDark
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowSurface)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            color = WisdomInk,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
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

