package com.wisdomtower.academy

import android.annotation.SuppressLint
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomInk

// Onboarding pages added for the video lessons and the 3D lab simulator. Used by OnboardingV2 pager.

@Composable
private fun obEntrance(active: Boolean, animate: Boolean, ms: Int): Float {
    val a = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(active, animate) {
        if (!animate) a.snapTo(1f)
        else if (active) {
            a.snapTo(0f)
            a.animateTo(1f, tween(ms, easing = FastOutSlowInEasing))
        } else a.snapTo(0f)
    }
    return a.value
}

@Composable
private fun ObFrame(title: String, progress: Float, visual: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(WisdomCyan.copy(alpha = 0.14f * progress), androidx.compose.ui.graphics.Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.6f
                    ),
                    radius = size.minDimension * 0.6f,
                    center = center
                )
            }
            visual()
        }
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Black,
            color = WisdomInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 20.dp)
                .graphicsLayer {
                    alpha = progress
                    translationY = (1f - progress) * 24.dp.toPx()
                }
                .semantics { heading() }
        )
    }
}

// Video lessons: a player card with a pulsing play button, a filling progress bar and lesson rows sliding in.
@Composable
fun VideoLessonsPage(animate: Boolean, active: Boolean) {
    val p = obEntrance(active, animate, 1300)
    val infinite = rememberInfiniteTransition(label = "obVideo")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing)),
        label = "obPulse"
    )
    val ink = WisdomInk
    val shape = RoundedCornerShape(22.dp)
    ObFrame(title = "Video lessons.", progress = p) {
        Column(
            modifier = Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .graphicsLayer {
                        val s = 0.9f + 0.1f * p
                        scaleX = s
                        scaleY = s
                        alpha = p
                    }
                    .clip(shape)
                    .background(ink.copy(alpha = 0.07f))
                    .border(1.dp, WisdomCyan.copy(alpha = 0.4f), shape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = WisdomCyan.copy(alpha = (1f - pulse) * 0.4f),
                        radius = 36.dp.toPx() + 34.dp.toPx() * pulse,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Box(
                    modifier = Modifier.size(70.dp).clip(CircleShape).background(WisdomCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = WisdomDarkOnCyan, modifier = Modifier.size(40.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(14.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(ink.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.1f + 0.65f * p)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(WisdomCyan)
                    )
                }
            }
            listOf(0.85f, 0.62f, 0.74f).forEachIndexed { i, w ->
                val local = (p * 1.7f - 0.5f - i * 0.18f).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .graphicsLayer {
                            alpha = local
                            translationX = (1f - local) * 60.dp.toPx()
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(ink.copy(alpha = 0.06f))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(26.dp).clip(CircleShape).background(WisdomCyan.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = WisdomCyan, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(w)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ink.copy(alpha = 0.16f))
                        )
                    }
                }
            }
        }
    }
}

// 3D lab: real GLB parts from the simulator rotate inside a transparent web viewer, served from app assets.
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LabPage(animate: Boolean, active: Boolean) {
    val p = obEntrance(active, animate, 800)
    val context = LocalContext.current
    val loader = remember {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }
    ObFrame(title = "A real lab. In your pocket.", progress = p) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .graphicsLayer {
                    val s = 0.85f + 0.15f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                },
            contentAlignment = Alignment.Center
        ) {
            if (active) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            overScrollMode = View.OVER_SCROLL_NEVER
                            isVerticalScrollBarEnabled = false
                            isHorizontalScrollBarEnabled = false
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
                            }
                            loadUrl("https://appassets.androidplatform.net/assets/onboarding_lab.html")
                        }
                    },
                    onRelease = { it.destroy() }
                )
                // Transparent overlay so swipes go to the pager, not the web view.
                Box(modifier = Modifier.matchParentSize().pointerInput(Unit) {})
            }
        }
    }
}
