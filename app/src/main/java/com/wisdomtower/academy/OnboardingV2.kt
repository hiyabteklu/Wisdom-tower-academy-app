package com.wisdomtower.academy

import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import androidx.compose.foundation.BorderStroke
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Splash + onboarding redesign (docs/SPLASH_ONBOARDING_PLAN.md, slices O1-O3, O4 first polish).
// Rules: one flat background, one accent (WisdomCyan, amber only as a single highlight), no body text,
// real finger-following pager, animation starts only when a page is the settled current page.
// Update: pages 2 (video lessons) and 3 (3D lab) live in OnboardingNewPages.kt.

private const val V2_PAGES = 7
private val V2_NIGHT = Color(0xFF070C16)
private val V2_DAY = Color(0xFFE9E5DC)

// "45+" and the flagship logos come from the previous onboarding code.
private val v2Unis = listOf(
    "aau" to "AAU",
    "aastu" to "AASTU",
    "astu-adama" to "ASTU",
    "bdu" to "BDU",
    "ju" to "JU",
    "mu" to "MU",
    "hwu" to "HwU",
    "uog" to "UoG",
    "hru" to "HRU",
    "amu" to "AMU",
    "dbu" to "DBU"
)

@Composable
private fun v2Bg(): Color = ObBrand.canvas // OB_BRAND_APPLIED

/**
 * 0..1 entrance progress. Plays when the page becomes the settled page; snaps to 1 with reduce-motion.
 * O4: a page that is no longer the settled page is reset to 0 (it is off-screen then), so swiping back to a page
 * never shows it fully drawn first and then collapsing to replay.
 */
@Composable
private fun rememberEntrance(active: Boolean, animate: Boolean, durationMs: Int): Float {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(active, animate) {
        if (!animate) {
            progress.snapTo(1f)
        } else if (active) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
        }
    }
    return progress.value
}

@Composable
private fun PageFrame(title: String, progress: Float, visual: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            visual()
        }
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            color = ObBrand.ink,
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

// 1. Study smarter: logo pops, 6 tool icons fly out and orbit.
@Composable
private fun StudySmarterPage(animate: Boolean, active: Boolean) {
    val p = rememberEntrance(active, animate, 650)
    val infinite = rememberInfiniteTransition(label = "v2orbit")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "v2spin"
    )
    val tools = remember {
        listOf(
            Icons.Filled.Psychology,
            Icons.Filled.Description,
            Icons.Filled.Calculate,
            Icons.Filled.Timer,
            Icons.Filled.CalendarMonth,
            Icons.Filled.EditNote
        )
    }
    val radiusPx = with(LocalDensity.current) { 128.dp.toPx() }
    PageFrame(title = "Study smarter.", progress = p) {
        Box(modifier = Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val s = 0.6f + 0.4f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
            ) {
                ObBrandMark(size = ObLogoSize, animate = animate)
            }
            tools.forEachIndexed { i, icon ->
                val local = (p * 1.5f - i * 0.08f).coerceIn(0f, 1f)
                val ang = Math.toRadians(i * 60.0 - 90.0 + (if (animate) spin * 0.35 else 0.0))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ObBrand.silver,
                    modifier = Modifier
                        .size(ObIconSize)
                        .graphicsLayer {
                            translationX = (cos(ang) * radiusPx * local).toFloat()
                            translationY = (sin(ang) * radiusPx * local).toFloat()
                            scaleX = local
                            scaleY = local
                            alpha = local
                        }
                )
            }
        }
    }
}

// 4. Grade 9 to graduation: a line draws across and 5 icons light up in order.
@Composable
private fun GraduationPage(animate: Boolean, active: Boolean) {
    val p = rememberEntrance(active, animate, 1500)
    val bg = v2Bg()
    val ink = ObBrand.ink
    val onAccent = ObBrand.onAccent
    val icons = remember {
        listOf(
            Icons.Filled.School,
            Icons.Filled.Quiz,
            Icons.AutoMirrored.Filled.MenuBook,
            Icons.Filled.Calculate,
            Icons.Filled.EmojiEvents
        )
    }
    PageFrame(title = "Grade 9 to graduation.", progress = p) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .height(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height / 2f
                val w = 4.dp.toPx()
                drawLine(ObBrand.hairline, Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)
                drawLine(ObBrand.accent, Offset(0f, y), Offset(size.width * p, y), w, StrokeCap.Round)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                icons.forEachIndexed { i, icon ->
                    val lit = ((p - i / 4f) * 8f).coerceIn(0f, 1f)
                    val litColor = if (i == icons.lastIndex) ObBrand.highlight else ObBrand.accent
                    Box(
                        modifier = Modifier
                            .size(ObBadgeSize)
                            .graphicsLayer {
                                val s = 0.85f + 0.15f * lit
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(lerp(bg, litColor, lit)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = lerp(ObBrand.muted, onAccent, lit),
                            modifier = Modifier.size(ObIconSize - 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// 5. Everything in one tap: 6 hub icons assemble into a ring and pulse once.
@Composable
private fun OneTapPage(animate: Boolean, active: Boolean) {
    val p = rememberEntrance(active, animate, 1100)
    val onAccent = ObBrand.onAccent
    val hubs = remember {
        listOf(
            Icons.AutoMirrored.Filled.MenuBook,
            Icons.Filled.EditNote,
            Icons.Filled.Style,
            Icons.Filled.Quiz,
            Icons.Filled.Timer,
            Icons.Filled.Favorite
        )
    }
    val radiusPx = with(LocalDensity.current) { 104.dp.toPx() }
    val e = FastOutSlowInEasing.transform((p / 0.75f).coerceIn(0f, 1f))
    val pulse = if (p > 0.75f) (sin(PI * ((p - 0.75f) / 0.25f)) * 0.14).toFloat() else 0f
    PageFrame(title = "Everything in one tap.", progress = p) {
        Box(modifier = Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = ObBrand.hairline.copy(alpha = 0.16f * e / 0.16f),
                    radius = radiusPx,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Box(
                modifier = Modifier
                    .size(ObBadgeSize + 8.dp)
                    .graphicsLayer {
                        scaleX = e + pulse
                        scaleY = e + pulse
                        alpha = e
                    }
                    .clip(CircleShape)
                    .background(ObBrand.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = onAccent,
                    modifier = Modifier.size(ObIconSize)
                )
            }
            hubs.forEachIndexed { i, icon ->
                val ang = Math.toRadians(i * 60.0 - 90.0 + (1f - e) * 140.0)
                val r = radiusPx * (1f + (1f - e) * 1.4f)
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ObBrand.silver,
                    modifier = Modifier
                        .size(ObIconSize)
                        .graphicsLayer {
                            translationX = (cos(ang) * r).toFloat()
                            translationY = (sin(ang) * r).toFloat()
                            alpha = e
                            scaleX = 1f + pulse
                            scaleY = 1f + pulse
                        }
                )
            }
        }
    }
}

@Composable
private fun LogoMarquee(
    items: List<Pair<String, String>>,
    reverse: Boolean,
    animate: Boolean,
    appear: Float
) {
    val tile = 64.dp
    val gap = 16.dp
    val setPx = with(LocalDensity.current) { ((tile + gap) * items.size).toPx() }
    val infinite = rememberInfiniteTransition(label = "v2marquee")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = setPx,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing)),
        label = "v2shift"
    )
    val tx = when {
        !animate -> 0f
        reverse -> shift - setPx
        else -> -shift
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(tile)
            .clipToBounds()
            .graphicsLayer { alpha = appear }
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .graphicsLayer { translationX = tx },
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) {
                items.forEach { (id, abbr) ->
                    UniversityLogoTile(id = id, abbr = abbr, size = tile, ring = ObBrand.hairline)
                }
            }
        }
    }
}

// 6. Your university: real logos scroll past, a big "45+" counts up. Not tappable.
@Composable
private fun UniversityPage(animate: Boolean, active: Boolean) {
    val p = rememberEntrance(active, animate, 1400)
    val count = (45 * p).toInt()
    PageFrame(title = "Your university.", progress = p) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "$count+",
                fontFamily = OutfitFontFamily,
                fontSize = 80.sp,
                lineHeight = 84.sp,
                fontWeight = FontWeight.Bold,
                color = ObBrand.accent,
                modifier = Modifier.graphicsLayer { alpha = (p * 3f).coerceAtMost(1f) }
            )
            LogoMarquee(items = v2Unis, reverse = false, animate = animate, appear = p)
            LogoMarquee(items = v2Unis.reversed(), reverse = true, animate = animate, appear = p)
        }
    }
}

// 7. Let's go: logo with a single calm pulse ring; the buttons live in the shell.
@Composable
private fun LetsGoPage(animate: Boolean, active: Boolean) {
    val p = rememberEntrance(active, animate, 600)
    val infinite = rememberInfiniteTransition(label = "v2ring")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing)),
        label = "v2wave"
    )
    PageFrame(title = "Let's go.", progress = p) {
        Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ph = if (animate) wave else 0.5f
                val maxR = size.minDimension / 2f
                drawCircle(
                    color = ObBrand.accent.copy(alpha = (1f - ph) * 0.5f * p),
                    radius = maxR * (0.5f + 0.5f * ph),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Box(
                modifier = Modifier.graphicsLayer {
                    val s = 0.6f + 0.4f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
            ) {
                ObBrandMark(size = ObLogoSize, animate = animate)
            }
        }
    }
}

@Composable
fun OnboardingV2(
    onFinished: () -> Unit,
    onOpenAuth: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { V2_PAGES })
    val animate = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }

    var pendingAuthAfterPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onFinished()
        if (pendingAuthAfterPermission) {
            pendingAuthAfterPermission = false
            onOpenAuth?.invoke()
        }
    }

    fun finishOnboarding(openAuth: Boolean = false) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingAuthAfterPermission = openAuth
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onFinished()
        if (openAuth) {
            onOpenAuth?.invoke()
        }
    }

    val bg = v2Bg()
    val isLast = pagerState.currentPage == V2_PAGES - 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: only Skip (needed for the notification-permission flow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLast) {
                    TextButton(onClick = { finishOnboarding(openAuth = false) }) {
                        Text(
                            text = "Skip",
                            fontFamily = PlusJakartaSansFontFamily,
                            color = ObBrand.muted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                val active = pagerState.settledPage == index
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val off = abs((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction)
                            alpha = (1f - off * 0.7f).coerceIn(0f, 1f)
                            val s = 1f - off.coerceAtMost(1f) * 0.07f
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    when (index) {
                        0 -> StudySmarterPage(animate = animate, active = active)
                        1 -> VideoLessonsPage(animate = animate, active = active)
                        2 -> LabPage(animate = animate, active = active)
                        3 -> GraduationPage(animate = animate, active = active)
                        4 -> OneTapPage(animate = animate, active = active)
                        5 -> UniversityPage(animate = animate, active = active)
                        else -> LetsGoPage(animate = animate, active = active)
                    }
                }
            }

            // Dots: display only
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            ) {
                repeat(V2_PAGES) { i ->
                    val selected = pagerState.currentPage == i
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 24.dp else 7.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "v2dotW"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) ObBrand.accent else ObBrand.muted.copy(alpha = 0.35f),
                        animationSpec = tween(160),
                        label = "v2dotC"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(dotWidth)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            // Bottom: one main button, plus a small "Sign in" link on the last page
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = {
                        if (isLast) {
                            finishOnboarding(openAuth = false)
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ObBrand.accent, contentColor = ObBrand.onAccent),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = if (isLast) "Start Learning" else "Next",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier.height(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLast && onOpenAuth != null) {
                        TextButton(onClick = { finishOnboarding(openAuth = true) }) {
                            Text(
                                text = "Sign in",
                                fontFamily = PlusJakartaSansFontFamily,
                                color = ObBrand.muted,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
