package com.wisdomtower.academy.ui.lab3

import com.wisdomtower.academy.ui.theme.WisdomBarFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomOnButton

@Composable
fun Lab3RoundButton(
    icon: ImageVector,
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = AppThemeMode.isDark
    val backing = WisdomBarFill
    val fill = if (primary) WisdomButtonFill else backing
    val stroke = if (primary) WisdomButtonEdge else WisdomGlassBorder
    val iconTint = if (primary) WisdomOnButton else WisdomInk
    Box(
        modifier = Modifier
            .size(if (primary) 54.dp else 46.dp)
            .clip(CircleShape)
            .background(backing)
            .background(fill)
            .border(1.dp, stroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun Lab3TopBar(
    name: String,
    status: String,
    isError: Boolean,
    canUndo: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onMenu: () -> Unit,
    onScope: (() -> Unit)? = null
) {
    val isDark = AppThemeMode.isDark
    val barBg = WisdomBarFill
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(barBg)
            .border(0.5.dp, WisdomGlassBorder),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Exit lab", tint = WisdomInk)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = WisdomInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = status,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.sp,
                color = if (isError) Lab2Colors.error else WisdomCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onScope != null) {
            Text(
                text = "Scope",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = WisdomCyan,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WisdomCyan.copy(alpha = if (isDark) 0.18f else 0.12f))
                    .border(1.dp, WisdomCyan.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onScope)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(
                Icons.AutoMirrored.Filled.Undo,
                "Undo",
                tint = if (canUndo) WisdomInk else Lab2Colors.secondary.copy(alpha = 0.4f)
            )
        }
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.MoreVert, "Menu", tint = WisdomInk)
        }
    }
}
