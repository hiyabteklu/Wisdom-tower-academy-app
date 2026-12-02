package com.wisdomtower.academy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentOrange
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private const val PAGE_COUNT = 5

private data class IconNode(
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private data class UniSpotlight(
    val id: String,
    val abbr: String,
    val name: String,
    val accent: Color
)

private val featuredUniversities = listOf(
    UniSpotlight("aau", "AAU", "Addis Ababa University", WisdomAccentAmber),
    UniSpotlight("aastu", "AASTU", "Addis Ababa Science & Tech", WisdomCyan),
    UniSpotlight("astu-adama", "ASTU", "Adama Science & Tech", WisdomAccentViolet),
    UniSpotlight("bdu", "BDU", "Bahir Dar University", WisdomAccentSky),
    UniSpotlight("ju", "JU", "Jimma University", WisdomAccentEmerald),
    UniSpotlight("mu", "MU", "Mekelle University", WisdomAccentOrange),
    UniSpotlight("hwu", "HwU", "Hawassa University", WisdomAccentRose),
    UniSpotlight("uog", "UoG", "University of Gondar", WisdomAccentAmber),
    UniSpotlight("hru", "HRU", "Haramaya University", WisdomCyan),
    UniSpotlight("amu", "AMU", "Arba Minch University", WisdomAccentSky),
    UniSpotlight("dbu", "DBU", "Debre Berhan University", WisdomAccentViolet)
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onOpenAuth: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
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

    fun next() {
        if (page < PAGE_COUNT - 1) page++ else finishOnboarding(openAuth = false)
    }

    fun prev() {
        if (page > 0) page--
    }

    val isDark = AppThemeMode.isDark
    val bgTop = if (isDark) Color(0xFF050A14) else Color(0xFFF4F7FB)
    val bgMid = if (isDark) Color(0xFF070E1C) else Color(0xFFEEF3FA)
    val bgBottom = if (isDark) Color(0xFF0A1428) else Color(0xFFE6EEF8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
            .pointerInput(page) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            drag < -70f -> next()
                            drag > 70f -> prev()
                        }
                        drag = 0f
                    },
                    onHorizontalDrag = { _, delta ->
                        drag += delta
                    }
                )
            }
    ) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Clean top bar: Back button + Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page > 0) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(WisdomGlassFillStrong)
                            .border(BorderStroke(1.dp, WisdomBorderWhite), CircleShape)
                            .clickable(role = Role.Button, onClick = { prev() }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous",
                            tint = WisdomInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(38.dp))
                }

                if (page < PAGE_COUNT - 1) {
                    TextButton(onClick = { finishOnboarding(openAuth = false) }) {
                        Text(
                            text = "Skip",
                            fontFamily = PlusJakartaSansFontFamily,
                            color = WisdomMuted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // Horizontal-only page stage (zero vertical scrolling)
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState >= initialState) {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally(tween(180)) { -it / 2 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 2 } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally(tween(180)) { it / 2 } + fadeOut(tween(140)))
                    }
                },
                label = "onboardHorizontalStage",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                when (index) {
                    0 -> AllAcademicNeedsPage(animate = animate)
                    1 -> HighSchoolToUniversityPage(animate = animate)
                    2 -> SixLearningHubsPage(animate = animate)
                    3 -> UniversitiesVisualPage(animate = animate)
                    else -> ReadyToStartPage(animate = animate)
                }
            }

            // Horizontal pill indicators (tappable to jump to any page)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
            ) {
                for (i in 0 until PAGE_COUNT) {
                    val selected = i == page
                    val indicatorW by animateDpAsState(
                        targetValue = if (selected) 28.dp else 8.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "dotW"
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) WisdomCyan else WisdomInk.copy(alpha = 0.22f),
                        animationSpec = tween(160),
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(indicatorW)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                            .clickable { page = i }
                    )
                }
            }

            // Bottom action buttons
            if (page < PAGE_COUNT - 1) {
                Button(
                    onClick = { next() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WisdomCyan,
                        contentColor = Color(0xFF06101E)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = "Next",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Button(
                    onClick = { finishOnboarding(openAuth = false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WisdomCyan,
                        contentColor = Color(0xFF06101E)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = "Start Learning",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (onOpenAuth != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { finishOnboarding(openAuth = true) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = WisdomCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sign in / Create Account",
                            fontFamily = PlusJakartaSansFontFamily,
                            color = WisdomInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanPageTitle(title: String) {
    Text(
        text = title,
        fontFamily = OutfitFontFamily,
        color = WisdomInk,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .semantics { heading() }
    )
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 1: All Your Academic Needs in One (AI Tutor, Cover Page Maker, GPA Calculator, Study Timer, Planner, Notes)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun AllAcademicNeedsPage(animate: Boolean) {
    val tools = remember {
        listOf(
            IconNode("AI Tutor", Icons.Filled.Psychology, WisdomCyan),
            IconNode("Cover Page Maker", Icons.Filled.Description, WisdomAccentAmber),
            IconNode("GPA Calculator", Icons.Filled.Calculate, WisdomAccentEmerald),
            IconNode("Study Timer", Icons.Filled.Timer, WisdomAccentRose),
            IconNode("Study Planner", Icons.Filled.CalendarMonth, WisdomAccentViolet),
            IconNode("Short Notes", Icons.Filled.EditNote, WisdomAccentSky)
        )
    }

    // Fast entrance pop (~420ms total) + continuous lively orbit
    val popProgress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            popProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(420, easing = FastOutSlowInEasing)
            )
        } else {
            popProgress.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "toolsOrbit")
    val orbitDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "orbitDeg"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Big animated orbital hub of tools
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val radiusDp = minOf(maxWidth, maxHeight) * 0.37f
            val radiusPx = with(density) { radiusDp.toPx() }
            val cyan = WisdomCyan
            val violet = WisdomAccentViolet

            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(cyan.copy(alpha = 0.20f), violet.copy(alpha = 0.05f), Color.Transparent)
                    ),
                    radius = radiusPx * 1.15f * pulse,
                    center = c
                )
                drawCircle(
                    color = cyan.copy(alpha = 0.28f),
                    radius = radiusPx * popProgress.value,
                    center = c,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
                tools.forEachIndexed { index, tool ->
                    val itemScale = ((popProgress.value * tools.size - index * 0.5f).coerceIn(0f, 1f))
                    val angle = Math.toRadians(((if (animate) orbitDeg * 0.35f else 0f) + index * 60f - 90f).toDouble())
                    val x = c.x + (cos(angle) * radiusPx * itemScale).toFloat()
                    val y = c.y + (sin(angle) * radiusPx * itemScale).toFloat()
                    drawLine(
                        color = tool.accent.copy(alpha = 0.30f * itemScale),
                        start = c,
                        end = Offset(x, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }

            // Center emblem
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(WisdomGlassFillStrong)
                    .border(BorderStroke(2.dp, WisdomCyan.copy(alpha = 0.65f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BrandLoader(size = 70.dp, showCard = false)
            }

            // 6 orbiting tool badges
            tools.forEachIndexed { index, tool ->
                val itemPop = ((popProgress.value * 1.6f - index * 0.1f).coerceIn(0f, 1f))
                val angle = Math.toRadians(((if (animate) orbitDeg * 0.35f else 0f) + index * 60f - 90f).toDouble())
                val offsetX = with(density) { (cos(angle) * radiusPx * itemPop).toFloat().toDp() }
                val offsetY = with(density) { (sin(angle) * radiusPx * itemPop).toFloat().toDp() }

                Column(
                    modifier = Modifier
                        .offset(x = offsetX, y = offsetY)
                        .graphicsLayer {
                            scaleX = itemPop
                            scaleY = itemPop
                            alpha = itemPop
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(WisdomGlassFillStrong)
                            .border(BorderStroke(1.5.dp, tool.accent), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.label,
                            tint = tool.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(WisdomGlassFillStrong)
                            .border(BorderStroke(1.dp, tool.accent.copy(alpha = 0.55f)), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tool.label,
                            fontFamily = OutfitFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WisdomInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        CleanPageTitle("All Your Academic Needs\nin One Place")
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 2: From High School to University (Fast 550ms visual progression)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun HighSchoolToUniversityPage(animate: Boolean) {
    val stages = remember {
        listOf(
            Triple("Grades 9–12", Icons.AutoMirrored.Filled.MenuBook, WisdomAccentSky),
            Triple("EUEE & UAT", Icons.Filled.Quiz, WisdomCyan),
            Triple("Remedial & Freshman", Icons.Filled.School, WisdomAccentViolet),
            Triple("ECE Year 1–5", Icons.Filled.Calculate, WisdomAccentEmerald),
            Triple("Exit Exam & COC", Icons.Filled.EmojiEvents, WisdomAccentAmber)
        )
    }

    // Fast 520ms cascade so every stage lights up immediately
    val flowProgress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            flowProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        } else {
            flowProgress.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "journeyPulse")
    val activeIdxFloat by infinite.animateFloat(
        initialValue = 0f,
        targetValue = stages.size.toFloat(),
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "activeStagePulse"
    )
    val highlightedIndex = activeIdxFloat.toInt() % stages.size

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            stages.forEachIndexed { index, (label, icon, accent) ->
                val itemPop = ((flowProgress.value * 1.8f - index * 0.16f).coerceIn(0f, 1f))
                val isPulseActive = animate && highlightedIndex == index
                val scale by animateFloatAsState(
                    targetValue = if (isPulseActive) 1.03f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "stageScale"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .graphicsLayer {
                            alpha = itemPop
                            scaleX = scale
                            scaleY = scale
                            translationX = (1f - itemPop) * 36f
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing vertical node + connector
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val lineColor = accent.copy(alpha = 0.55f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            if (index > 0) {
                                drawLine(lineColor, Offset(cx, 0f), Offset(cx, cy), 2.5.dp.toPx())
                            }
                            if (index < stages.lastIndex) {
                                drawLine(lineColor, Offset(cx, cy), Offset(cx, size.height), 2.5.dp.toPx())
                            }
                            if (isPulseActive) {
                                drawCircle(accent.copy(alpha = 0.30f), 13.dp.toPx(), Offset(cx, cy))
                            }
                            drawCircle(accent, 6.dp.toPx(), Offset(cx, cy))
                        }
                    }

                    // Clean visual badge card: Icon + Stage name + Step pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accent.copy(alpha = if (isPulseActive) 0.26f else 0.14f),
                                        WisdomGlassFillStrong
                                    )
                                )
                            )
                            .border(
                                BorderStroke(
                                    if (isPulseActive) 1.6.dp else 1.dp,
                                    accent.copy(alpha = if (isPulseActive) 0.85f else 0.38f)
                                ),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = label,
                                fontFamily = OutfitFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WisdomInk
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "0${index + 1}",
                                fontFamily = OutfitFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        CleanPageTitle("From High School\nto University")
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 3: 6 Learning Hubs in Every Subject (Visual 2x3 Icon Grid)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun SixLearningHubsPage(animate: Boolean) {
    val hubs = remember {
        listOf(
            IconNode("Books", Icons.AutoMirrored.Filled.MenuBook, WisdomCyan),
            IconNode("Short Notes", Icons.Filled.EditNote, WisdomAccentAmber),
            IconNode("Flashcards", Icons.Filled.Style, WisdomAccentViolet),
            IconNode("Question Banks", Icons.Filled.Quiz, WisdomAccentEmerald),
            IconNode("Exams", Icons.Filled.Timer, WisdomAccentSky),
            IconNode("Life-Savers", Icons.Filled.Favorite, WisdomAccentRose)
        )
    }

    val pop = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            pop.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        } else {
            pop.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "hubBeat")
    val highlightFloat by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "hubIdx"
    )
    val activeHub = highlightFloat.toInt() % 6

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (col in 0 until 2) {
                        val idx = row * 2 + col
                        val hub = hubs[idx]
                        val itemPop = ((pop.value * 1.7f - idx * 0.11f).coerceIn(0f, 1f))
                        val isGlowing = animate && activeHub == idx
                        val cardScale by animateFloatAsState(
                            targetValue = if (isGlowing) 1.04f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "hubScale"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(96.dp)
                                .graphicsLayer {
                                    scaleX = itemPop * cardScale
                                    scaleY = itemPop * cardScale
                                    alpha = itemPop
                                }
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            hub.accent.copy(alpha = if (isGlowing) 0.28f else 0.14f),
                                            WisdomGlassFillStrong
                                        )
                                    )
                                )
                                .border(
                                    BorderStroke(
                                        if (isGlowing) 1.8.dp else 1.dp,
                                        hub.accent.copy(alpha = if (isGlowing) 0.90f else 0.40f)
                                    ),
                                    RoundedCornerShape(22.dp)
                                )
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(hub.accent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = hub.icon,
                                    contentDescription = hub.label,
                                    tint = hub.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = hub.label,
                                fontFamily = OutfitFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WisdomInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        CleanPageTitle("6 Learning Hubs\nin Every Subject")
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 4: 45+ Ethiopian Universities (Interactive Logo Constellation — Replaces the flat pyramid)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun UniversitiesVisualPage(animate: Boolean) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    var userTapped by remember { mutableStateOf(false) }

    // Fast auto-cycle every 1.1s so logos pop immediately until tapped
    LaunchedEffect(animate, userTapped) {
        if (animate && !userTapped) {
            while (true) {
                delay(1100)
                if (userTapped) break
                selectedIdx = (selectedIdx + 1) % featuredUniversities.size
            }
        }
    }

    val pop = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            pop.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        } else {
            pop.snapTo(1f)
        }
    }

    val activeUni = featuredUniversities[selectedIdx]

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Spotlight hero emblem badge (fast crossfade, zero dense text)
        AnimatedContent(
            targetState = activeUni,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            label = "uniHeroBadge"
        ) { uni ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(uni.accent.copy(alpha = 0.25f), WisdomGlassFillStrong)
                        )
                    )
                    .border(BorderStroke(1.5.dp, uni.accent.copy(alpha = 0.70f)), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UniversityLogoTile(
                    id = uni.id,
                    abbr = uni.abbr,
                    size = 64.dp,
                    ring = uni.accent
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uni.abbr,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = uni.accent
                    )
                    Text(
                        text = uni.name,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Clean 4x3 interactive logo wall (11 flagship logos + "45+ & Other" tile)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until 4) {
                        val idx = row * 4 + col
                        val itemPop = ((pop.value * 1.7f - idx * 0.08f).coerceIn(0f, 1f))
                        if (idx < featuredUniversities.size) {
                            val uni = featuredUniversities[idx]
                            val isSelected = idx == selectedIdx
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = itemPop
                                        scaleY = itemPop
                                        alpha = itemPop
                                    }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (isSelected) uni.accent.copy(alpha = 0.22f)
                                        else WisdomGlassFill
                                    )
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 1.6.dp else 1.dp,
                                            if (isSelected) uni.accent else WisdomBorderWhite
                                        ),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        userTapped = true
                                        selectedIdx = idx
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                UniversityLogoTile(
                                    id = uni.id,
                                    abbr = uni.abbr,
                                    size = 44.dp,
                                    ring = uni.accent
                                )
                                Text(
                                    text = uni.abbr,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) uni.accent else WisdomInk
                                )
                            }
                        } else {
                            // "+34 & Other" badge tile
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = itemPop
                                        scaleY = itemPop
                                        alpha = itemPop
                                    }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(WisdomCyan.copy(alpha = 0.14f))
                                    .border(BorderStroke(1.2.dp, WisdomCyan.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WisdomCyan.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Apartment,
                                        contentDescription = "Other universities",
                                        tint = WisdomCyan,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "+34 & Other",
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WisdomCyan,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        CleanPageTitle("45+ Ethiopian Universities\n& Campus Guides")
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 5: Compete, Practice Offline & Excel (Fast Animated Trophy & Launch Hub)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun ReadyToStartPage(animate: Boolean) {
    val badges = remember {
        listOf(
            IconNode("Offline Study", Icons.AutoMirrored.Filled.MenuBook, WisdomCyan),
            IconNode("Live Arenas", Icons.Filled.EmojiEvents, WisdomAccentAmber),
            IconNode("Scholarships", Icons.Filled.School, WisdomAccentViolet)
        )
    }

    val pop = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            pop.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        } else {
            pop.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "readyRings")
    val ringWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "ringWave"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Fast pulsing radar + brand emblem
        Box(
            modifier = Modifier
                .size(210.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    alpha = pop.value
                },
            contentAlignment = Alignment.Center
        ) {
            val cyan = WisdomCyan
            val amber = WisdomAccentAmber
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                for (i in 0..2) {
                    val ph = if (animate) (ringWave + i * 0.33f) % 1f else 0.3f + i * 0.25f
                    drawCircle(
                        color = cyan.copy(alpha = (1f - ph) * 0.45f),
                        radius = maxR * (0.45f + 0.55f * ph),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(amber.copy(alpha = 0.22f), cyan.copy(alpha = 0.10f), Color.Transparent)
                    ),
                    radius = maxR * 0.85f
                )
            }
            BrandSplashLoader(size = 152.dp)
        }

        // 3 clean visual icon tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            badges.forEachIndexed { idx, badge ->
                val itemPop = ((pop.value * 1.5f - idx * 0.12f).coerceIn(0f, 1f))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = itemPop
                            scaleY = itemPop
                            alpha = itemPop
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(badge.accent.copy(alpha = 0.20f), WisdomGlassFillStrong)
                            )
                        )
                        .border(BorderStroke(1.2.dp, badge.accent.copy(alpha = 0.55f)), RoundedCornerShape(20.dp))
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badge.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badge.icon,
                            contentDescription = badge.label,
                            tint = badge.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = badge.label,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        CleanPageTitle("There's a Better Way\nto Learn!")
    }
}

// ---------------------------------------------------------------------------------------------------------------
// First-run flag. Public API used by MainActivity (restored: the Dec 2 rewrite of this file dropped it).
// ---------------------------------------------------------------------------------------------------------------

fun hasCompletedOnboarding(context: android.content.Context): Boolean {
    return context.getSharedPreferences("wta_prefs", android.content.Context.MODE_PRIVATE)
        .getBoolean("onboarding_done", false)
}

fun setOnboardingCompleted(context: android.content.Context) {
    context.getSharedPreferences("wta_prefs", android.content.Context.MODE_PRIVATE)
        .edit()
        .putBoolean("onboarding_done", true)
        .apply()
}
