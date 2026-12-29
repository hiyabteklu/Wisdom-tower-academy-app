package com.wisdomtower.academy.ui.labgames

import com.wisdomtower.academy.ui.theme.wisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.lab3.Lab3InstrumentPreview
import com.wisdomtower.academy.ui.lab3.SCOPE_FACE_HEIGHT
import com.wisdomtower.academy.ui.lab3.SCOPE_FACE_WIDTH
import com.wisdomtower.academy.ui.packages.CodeCover
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder

private val SCREEN = Color(0xFF1C1F26)

/** First page of the Lab tab: two code-cover cards. */
@Composable
fun LabLanding(onOpenWorkspace: () -> Unit, onOpenGames: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LabCard("Lab workspace", onOpenWorkspace) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Empty art keeps the small top title; the real workspace scope sits under it.
                    CodeCover("LAB WORKSPACE") { }
                    val scopeHeight = maxHeight * 0.56f
                    Lab3InstrumentPreview(
                        "inst_scope",
                        Modifier.align(Alignment.TopCenter).offset(y = maxHeight * 0.25f)
                            .width(scopeHeight * (SCOPE_FACE_WIDTH.toFloat() / SCOPE_FACE_HEIGHT))
                    )
                }
            }
            LabCard("Circuit games", onOpenGames) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    CodeCover("CIRCUIT GAMES") { }
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                            .offset(y = maxHeight * 0.25f).height(maxHeight * 0.55f)
                    ) { SpinningParts() }
                }
            }
        }
    }
}

@Composable
private fun LabCard(label: String, onClick: () -> Unit, cover: @Composable () -> Unit) {
    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(SCREEN)) { cover() }
            Box(
                Modifier.fillMaxWidth().padding(12.dp).height(44.dp).wisdomButtonFill(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Open", color = WisdomOnButton, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // Sits above everything so a tap anywhere opens the card.
        Box(Modifier.matchParentSize().clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label })
    }
}
