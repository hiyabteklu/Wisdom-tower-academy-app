#!/usr/bin/env python3
"""Slice S1 (docs/SPLASH_ONBOARDING_PLAN.md): redesign the splash.

1. Creates LaunchScreen.kt with the new minimal AcademyLaunchScreen (same name and signature).
2. Removes the old AcademyLaunchScreen (the last function) from BrandSplashLoader.kt.
BrandSplashLoader() itself is untouched. Both edits happen together or not at all.
"""
import sys
from pathlib import Path

BASE = Path("app/src/main/java/com/wisdomtower/academy")
OLD = BASE / "BrandSplashLoader.kt"
NEW = BASE / "LaunchScreen.kt"
CUT = "/**\n * Full-screen designed launch screen that stays up"
MARK = "SPLASH_S1_DONE"

KOTLIN = r'''package com.wisdomtower.academy

// SPLASH_S1_DONE (docs/SPLASH_ONBOARDING_PLAN.md). Minimal launch screen: flat background, spinner, one line, thin HUD.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted

/**
 * Full-screen launch screen shown from the system splash hand-off until the app is ready.
 * Flat background, the spinner, one line, and a thin "Setting up your workspace" HUD. Respects Day / Night and TalkBack.
 * Parameters are unchanged so the caller in MainActivity needs no edit.
 */
@Composable
fun AcademyLaunchScreen(
    modifier: Modifier = Modifier,
    statusLabel: String = "Setting up your workspace",
    progress: Float? = null,
    stageText: String? = null
) {
    val isDark = AppThemeMode.isDark
    val background = if (isDark) Color(0xFF060B14) else Color(0xFFF7F9FC)

    val transition = rememberInfiniteTransition(label = "launchScreen")
    val fallbackRamp by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "launchFallbackRamp"
    )

    val rawFraction = (progress ?: fallbackRamp).coerceIn(0.05f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "launchProgressFraction"
    )
    val percentInt = (animatedFraction * 100f).toInt().coerceIn(1, 100)
    val resolvedStage = stageText ?: when {
        percentInt < 28 -> "Verifying"
        percentInt < 56 -> "Indexing"
        percentInt < 86 -> "Syncing"
        else -> "Ready"
    }

    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .semantics { contentDescription = "Wisdom Tower Academy, loading $percentInt percent" }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        // Centre: spinner + one line
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            BrandSplashLoader(size = 120.dp)
            Text(
                text = "There's a better way to learn",
                fontFamily = OutfitFontFamily,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WisdomInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .graphicsLayer {
                        alpha = appear.value
                        translationY = (1f - appear.value) * 16.dp.toPx()
                    }
            )
        }

        // Bottom HUD: no card, thin line
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 32.dp, vertical = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk
                )
                Text(
                    text = "$percentInt%",
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = WisdomCyan
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(WisdomInk.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(WisdomCyan)
                )
            }
            Text(
                text = resolvedStage,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = WisdomMuted
            )
        }
    }
}
'''

old_src = OLD.read_text(encoding="utf-8").replace("\r\n", "\n")
if NEW.exists() and MARK in NEW.read_text(encoding="utf-8") and CUT not in old_src:
    print("already patched")
    sys.exit(0)
if old_src.count(CUT) != 1:
    print(f"ERROR: anchor found {old_src.count(CUT)} times")
    sys.exit(1)
if NEW.exists():
    print("ERROR: LaunchScreen.kt exists but the old function is still present; fix by hand")
    sys.exit(1)

cut_at = old_src.index(CUT)
OLD.write_text(old_src[:cut_at].rstrip() + "\n", encoding="utf-8")
NEW.write_text(KOTLIN, encoding="utf-8")
print("patched")
