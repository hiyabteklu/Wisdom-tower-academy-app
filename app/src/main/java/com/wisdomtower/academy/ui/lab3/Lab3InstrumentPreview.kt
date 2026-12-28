package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.bread3d.MultimeterFace

/**
 * Renders a static, non-interactive picture of the exact workspace instrument face
 * for manuals, dock cards, and descriptions. Returns true if a preview exists for [instrumentId].
 */
fun hasInstrumentPreview(instrumentId: String): Boolean = when (instrumentId) {
    "inst_scope", "inst_sine_reading", "inst_fgen", "inst_dmm" -> true
    else -> false
}

@Composable
fun Lab3InstrumentPreview(
    instrumentId: String,
    modifier: Modifier = Modifier
) {
    val (nativeW, nativeH) = when (instrumentId) {
        "inst_scope", "inst_sine_reading" -> (SCOPE_FACE_WIDTH / 2f) to (SCOPE_FACE_HEIGHT / 2f)
        "inst_fgen" -> (GEN_FACE_WIDTH / 2f) to (GEN_FACE_HEIGHT / 2f + 58f)
        "inst_dmm" -> METER_WIDTH_DP to (METER_WIDTH_DP * 1279f / 885f)
        else -> return
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth().clipToBounds()) {
        val maxW = maxWidth.value
        val scale = (maxW / nativeW).coerceIn(0.1f, 1.0f)
        val scaledH = (nativeH * scale).dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(scaledH)
                .pointerInput(Unit) { /* swallow all touches: strictly static picture */ },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .wrapContentSize(Alignment.Center, unbounded = true)
                    .requiredSize(nativeW.dp, nativeH.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin.Center
                    }
            ) {
                when (instrumentId) {
                    "inst_scope", "inst_sine_reading" -> Lab3ScopeStatic()
                    "inst_fgen" -> Lab3GeneratorStatic()
                    "inst_dmm" -> MultimeterFace(
                        reading = "5.000",
                        interactive = false,
                        modifier = Modifier.requiredSize(nativeW.dp, nativeH.dp)
                    )
                }
            }
        }
    }
}
