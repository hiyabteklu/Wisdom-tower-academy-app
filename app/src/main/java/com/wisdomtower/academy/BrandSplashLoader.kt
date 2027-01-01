package com.wisdomtower.academy

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Brand loader: the animated logo (animation.gif), straight on the page. */
@Composable
fun BrandSplashLoader(modifier: Modifier = Modifier, size: Dp = 110.dp) {
    WisdomTowerGifLoader(modifier = modifier, size = size)
}
