package com.wisdomtower.academy.ui.lab3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/**
 * Scales once when enough signal is recorded, then only if a trace leaves the screen.
 * Returns the callback that stops this after the user pinches volts/div.
 */
@Composable
fun rememberLab3AutoScale(
    controller: Lab2SimController,
    circuitName: String,
    scope: Lab2ScopeState,
    tick: Long
): () -> Unit {
    val key = circuitName + scope.channels.filter { it.isConnected }
        .joinToString { "${it.index}:${it.partId}:${it.pin}" }
    var scaled by remember(key) { mutableStateOf(false) }
    var userScaled by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, tick) {
        if (!userScaled && lab3AutoScale(controller, force = !scaled)) scaled = true
    }
    return { userScaled = true }
}
