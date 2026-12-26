package com.wisdomtower.academy.ui.lab3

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

@Composable
fun Lab3RoundButton(
    icon: ImageVector,
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(if (primary) 56.dp else 48.dp)
            .clip(CircleShape)
            .background(if (primary) Lab2Colors.gold else WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (primary) Lab2Colors.onGold else Lab2Colors.title,
            modifier = Modifier.size(24.dp)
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
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp).background(WisdomPopupFill),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Exit lab", tint = Lab2Colors.title)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Lab2Colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = status,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.sp,
                color = if (isError) Lab2Colors.error else Lab2Colors.gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onScope != null) {
            TextButton(onClick = onScope) { Text("Scope", color = Lab2Colors.gold, fontSize = 13.sp) }
        }
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(
                Icons.AutoMirrored.Filled.Undo,
                "Undo",
                tint = if (canUndo) Lab2Colors.title else Lab2Colors.secondary.copy(alpha = 0.4f)
            )
        }
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.MoreVert, "Menu", tint = Lab2Colors.title)
        }
    }
}
