package com.wisdomtower.academy.ui.games.common

import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import androidx.compose.foundation.background
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary

@Composable
fun GamePrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier.wisdomTouchFeel()
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(WisdomButtonFill, WisdomButtonFill))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF334155)))
                }
            )
            .border(1.dp, if (enabled) WisdomButtonEdge else Color.Transparent, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (enabled) WisdomOnButton else WisdomMuted,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun GameSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier.wisdomTouchFeel()
            .clip(shape)
            .border(1.dp, Color(0x33FFFFFF), shape)
            .background(Color(0x22000000))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = WisdomTextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun GamePowerUpChip(
    label: String,
    charges: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(20.dp)
    val active = enabled && charges > 0
    Box(
        modifier = modifier.wisdomTouchFeel()
            .clip(shape)
            .border(1.dp, if (active) WisdomCyan else Color(0x33FFFFFF), shape)
            .background(if (active) Color(0x3322E0FF) else Color(0x22000000))
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label ×$charges",
            color = if (active) WisdomTextPrimary else WisdomMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}
