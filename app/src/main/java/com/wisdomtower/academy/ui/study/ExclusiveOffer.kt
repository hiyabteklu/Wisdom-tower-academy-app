package com.wisdomtower.academy.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted

/** Premium offer card for a single Extras item, with the price set by the admin. */
@Composable
internal fun ExclusiveOffer(title: String, priceText: String) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(WisdomAccentAmber.copy(alpha = 0.22f), WisdomGlassFill, WisdomGlassFill)
                )
            )
            .border(
                1.5.dp,
                Brush.linearGradient(
                    listOf(
                        WisdomAccentAmber,
                        WisdomAccentAmber.copy(alpha = 0.15f),
                        WisdomAccentAmber.copy(alpha = 0.7f)
                    )
                ),
                shape
            )
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(WisdomAccentAmber.copy(alpha = 0.16f))
                .border(1.dp, WisdomAccentAmber.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Star, null, tint = WisdomAccentAmber, modifier = Modifier.size(36.dp))
        }
        Text(
            text = "EXCLUSIVE CONTENT",
            fontSize = 12.sp,
            letterSpacing = 3.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WisdomAccentAmber,
            textAlign = TextAlign.Center
        )
        Text(
            text = title,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WisdomInk,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(2.dp)
                .background(WisdomAccentAmber.copy(alpha = 0.6f))
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = priceText,
                fontSize = if (maxWidth < 260.dp) 32.sp else 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WisdomInk,
                textAlign = TextAlign.Center,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Text(
            text = "Unlocks this item only",
            fontSize = 13.sp,
            color = WisdomMuted,
            textAlign = TextAlign.Center
        )
    }
}
