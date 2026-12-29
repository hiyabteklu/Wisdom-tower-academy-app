package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/** All oscilloscope settings, in one bottom sheet. */
@Composable
fun Lab3ScopeSheet(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    onUserScaled: () -> Unit,
    onClose: () -> Unit
) {
    val isDark = AppThemeMode.isDark
    val sheetBg = if (isDark) Color(0xF50E1726) else Color(0xF5F8F5EE)
    val rowBg = if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Box(Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose))
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val sheetMaxH = minOf(440.dp, (maxHeight * 0.65f).coerceAtLeast(220.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxH)
                .clip(sheetShape)
                .background(sheetBg)
                .border(1.dp, WisdomGlassBorder, sheetShape)
                .pointerInput(Unit) { }
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Oscilloscope Settings",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WisdomInk
            )
            for (ch in state.channels.filter { it.isConnected }) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(rowBg)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "CH${ch.index + 1}",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Lab3TraceColors[ch.index],
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp)
                    )
                    Lab3SheetButton("−") {
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(ch.index, -1) }
                    }
                    Text(
                        "${formatEngineering(ch.voltDiv, "V")}/div",
                        color = WisdomInk,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Lab3SheetButton("+") {
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(ch.index, 1) }
                    }
                    Lab3SheetButton(ch.coupling.name) { controller.mutateScope { cycleCoupling(ch.index) } }
                    Lab3SheetButton(if (ch.inverted) "Inverted" else "Invert", active = ch.inverted) {
                        controller.mutateScope { toggleInvert(ch.index) }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowBg)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Time", color = WisdomInk, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Lab3SheetButton("−") { controller.mutateScope { stepTimeDiv(-1) } }
                Text("${formatEngineering(state.timeDivSec, "s")}/div", color = WisdomInk, fontSize = 12.sp)
                Lab3SheetButton("+") { controller.mutateScope { stepTimeDiv(1) } }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowBg)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Trigger", color = WisdomInk, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Lab3SheetButton(state.triggerMode.name) { controller.mutateScope { cycleTriggerMode() } }
                Lab3SheetButton(state.triggerEdge.name) { controller.mutateScope { toggleTriggerEdge() } }
            }
            Spacer(Modifier.height(2.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Lab3SheetButton(
                    if (state.showCrosshair) "Crosshair on" else "Crosshair off",
                    active = state.showCrosshair
                ) {
                    controller.mutateScope { toggleCrosshair() }
                }
                Lab3SheetButton("Auto scale", active = true) {
                    onUserScaled()
                    lab3AutoScale(controller, force = true)
                }
                Lab3SheetButton("Close", subtle = true, onClick = onClose)
            }
        }
    }
}

@Composable
private fun Lab3SheetButton(
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    subtle: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = AppThemeMode.isDark
    val fill = when {
        active -> WisdomCyan.copy(alpha = if (isDark) 0.22f else 0.14f)
        subtle -> if (isDark) Color(0x14FFFFFF) else Color(0x100B1B33)
        else -> if (isDark) Color(0x1FFFFFFF) else Color(0x140B1B33)
    }
    val border = if (active) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder
    val textColor = when {
        active -> WisdomCyan
        subtle -> WisdomMuted
        else -> WisdomInk
    }
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(fill)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}
