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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wisdomtower.academy.ui.account.UNIVERSITY_OPTIONS
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.guides.UniversityPickerField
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

private const val PAGE_COUNT = 4

private data class JourneyStage(
    val step: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val accent: Color
)

private data class ShowcaseUni(
    val id: String,
    val abbr: String,
    val name: String,
    val city: String,
    val highlight: String,
    val accent: Color
)

private data class OrbitToolItem(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private val showcaseUniversities: List<ShowcaseUni>
    get() = listOf(
        ShowcaseUni(
            id = "aau",
            abbr = "AAU",
            name = "Addis Ababa University",
            city = "Addis Ababa · Est. 1950",
            highlight = "Flagship 5Kilo Engineering, Medicine & Natural Sciences campuses.",
            accent = WisdomAccentAmber
        ),
        ShowcaseUni(
            id = "aastu",
            abbr = "AASTU",
            name = "Addis Ababa Science & Technology University",
            city = "Addis Ababa · Science & Tech",
            highlight = "Dedicated applied engineering, ECE, software & industrial research hubs.",
            accent = WisdomCyan
        ),
        ShowcaseUni(
            id = "astu-adama",
            abbr = "ASTU",
            name = "Adama Science & Technology University",
            city = "Adama · Center of Excellence",
            highlight = "Specialized science, electrical, computing & engineering schools.",
            accent = WisdomAccentViolet
        ),
        ShowcaseUni(
            id = "bdu",
            abbr = "BDU",
            name = "Bahir Dar University",
            city = "Bahir Dar · BiT Engineering",
            highlight = "Bahir Dar Institute of Technology, Poly campus & lakeside academic life.",
            accent = WisdomAccentSky
        ),
        ShowcaseUni(
            id = "ju",
            abbr = "JU",
            name = "Jimma University",
            city = "Jimma · Community-Based Education",
            highlight = "Renowned Institute of Technology (JiT), health sciences & research.",
            accent = WisdomAccentEmerald
        ),
        ShowcaseUni(
            id = "mu",
            abbr = "MU",
            name = "Mekelle University",
            city = "Mekelle · MIT & Endayesus",
            highlight = "Strong engineering, technology, dryland agriculture & law faculties.",
            accent = WisdomAccentOrange
        ),
        ShowcaseUni(
            id = "hwu",
            abbr = "HwU",
            name = "Hawassa University",
            city = "Hawassa · IoT & Main Campus",
            highlight = "Vibrant campus life, Institute of Technology & multidisciplinary programs.",
            accent = WisdomAccentRose
        ),
        ShowcaseUni(
            id = "uog",
            abbr = "UoG",
            name = "University of Gondar",
            city = "Gondar · Maraki & Atse Tewodros",
            highlight = "Historic medical college, engineering & comprehensive undergraduate streams.",
            accent = WisdomAccentAmber
        ),
        ShowcaseUni(
            id = "hru",
            abbr = "HRU",
            name = "Haramaya University",
            city = "Haramaya · HiT & Main Campus",
            highlight = "Pioneering research institution with strong technology and science streams.",
            accent = WisdomCyan
        ),
        ShowcaseUni(
            id = "amu",
            abbr = "AMU",
            name = "Arba Minch University",
            city = "Arba Minch · AMiT & Water Tech",
            highlight = "National leader in water technology, civil, electrical & computing fields.",
            accent = WisdomAccentSky
        ),
        ShowcaseUni(
            id = "dbu",
            abbr = "DBU",
            name = "Debre Berhan University",
            city = "Debre Berhan · Highland Campus",
            highlight = "Fast-growing engineering, computing & health sciences faculties.",
            accent = WisdomAccentViolet
        ),
        ShowcaseUni(
            id = "ddu",
            abbr = "DDU",
            name = "Dire Dawa University",
            city = "Dire Dawa · DDiT Technology",
            highlight = "Industrial and engineering focus in eastern Ethiopia's hub city.",
            accent = WisdomAccentEmerald
        )
    )

private val allShowcaseLogoPairs = listOf(
    "aau" to "AAU", "aastu" to "AASTU", "astu-adama" to "ASTU", "bdu" to "BDU",
    "ju" to "JU", "mu" to "MU", "hwu" to "HwU", "uog" to "UoG",
    "hru" to "HRU", "amu" to "AMU", "axu" to "AXU", "au" to "AU",
    "dbu" to "DBU", "dmu" to "DMU", "du" to "DU", "ddu" to "DDU",
    "wou" to "WOU", "wsu" to "WSU", "jgu" to "JGU", "mwu" to "MWU",
    "mtu" to "MTU", "su" to "SU", "kmu" to "KMU", "agu" to "AGU",
    "asu" to "ASU", "bhu" to "BHU", "dbtu" to "DBTU", "meu" to "MEU",
    "wcu" to "WCU", "wku" to "WKU", "wdu" to "WDU", "aru" to "ARU",
    "gmu" to "GMU", "obu" to "OBU", "slu" to "SLU", "dedu" to "DeDU",
    "dku" to "DKU", "bu" to "BU", "wru" to "WRU", "jnu" to "JNU",
    "kdu" to "KDU", "iu" to "IU", "ru" to "RU", "mkau" to "MkAU",
    "wu" to "WU"
)

private val innerOrbitTools: List<OrbitToolItem>
    get() = listOf(
        OrbitToolItem("AI Tutor", "Instant step-by-step explanations & problem solving", Icons.Filled.AutoAwesome, WisdomCyan),
        OrbitToolItem("Study Planner", "Smart weekly schedules, targets & exam countdowns", Icons.Filled.CalendarMonth, WisdomAccentViolet),
        OrbitToolItem("Short Notes", "High-yield summaries, formulas & active recall cues", Icons.Filled.EditNote, WisdomAccentAmber)
    )

private val outerOrbitTools: List<OrbitToolItem>
    get() = listOf(
        OrbitToolItem("Scholarships", "Verified local & international funding guides", Icons.Filled.School, WisdomAccentRose),
        OrbitToolItem("Universities", "45+ campus profiles, departments & student fit", Icons.Filled.Info, WisdomAccentSky),
        OrbitToolItem("Exam Banks", "Past EUEE, Freshman, ECE & Exit Exam questions", Icons.Filled.Calculate, WisdomAccentEmerald),
        OrbitToolItem("Books & Labs", "Offline PDFs, life-savers & flashcard decks", Icons.AutoMirrored.Filled.MenuBook, WisdomAccentOrange)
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
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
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
                            drag < -80f -> next()
                            drag > 80f -> prev()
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
            // Top bar: step badge on left, Back / Skip on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                contentDescription = "Previous page",
                                tint = WisdomInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(WisdomCyan.copy(alpha = 0.14f))
                            .border(BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.40f)), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "0${page + 1} / 0$PAGE_COUNT",
                            fontFamily = OutfitFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = WisdomCyan
                        )
                    }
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
                }
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState >= initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(280)))
                            .togetherWith(slideOutHorizontally { -it / 3 } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn(tween(280)))
                            .togetherWith(slideOutHorizontally { it / 3 } + fadeOut(tween(200)))
                    }
                },
                label = "onboardPage",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                when (index) {
                    0 -> WelcomePage(animate = animate)
                    1 -> JourneyPage(animate = animate)
                    2 -> UniversitiesShowcasePage(animate = animate)
                    else -> EcosystemOrbitPage(animate = animate)
                }
            }

            // Animated expanding pill page indicator
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp, bottom = 14.dp)
            ) {
                for (i in 0 until PAGE_COUNT) {
                    val selected = i == page
                    val indicatorW by animateDpAsState(
                        targetValue = if (selected) 28.dp else 8.dp,
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f),
                        label = "onboardDotW"
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) WisdomCyan else WisdomInk.copy(alpha = 0.22f),
                        animationSpec = tween(220),
                        label = "onboardDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(indicatorW)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }
            }

            // Bottom CTA Controls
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
                        text = "Continue",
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
                        text = "Start learning",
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
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onOpenAuth != null) {
                        OutlinedButton(
                            onClick = { finishOnboarding(openAuth = true) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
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
                                text = "Sign in / Join",
                                fontFamily = PlusJakartaSansFontFamily,
                                color = WisdomInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onFinished() },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WisdomBorderWhite),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Not now",
                            fontFamily = PlusJakartaSansFontFamily,
                            color = WisdomMuted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeaderBlock(
    eyebrow: String,
    title: String,
    subtitle: String,
    accent: Color = WisdomCyan
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .border(BorderStroke(1.dp, accent.copy(alpha = 0.42f)), CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = eyebrow.uppercase(),
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = accent
            )
        }
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            color = WisdomInk,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .semantics { heading() }
        )
        Text(
            text = subtitle,
            fontFamily = PlusJakartaSansFontFamily,
            color = WisdomMuted,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 1: Welcome Hero & Architectural Pillars
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun WelcomePage(animate: Boolean) {
    val transition = rememberInfiniteTransition(label = "welcomeRings")
    val ringPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "ringPhase"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "welcomeOrbitAngle"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Architectural Brand Emblem with precision radar rings
        Box(
            modifier = Modifier.size(216.dp),
            contentAlignment = Alignment.Center
        ) {
            val cyanColor = WisdomCyan
            val violetColor = WisdomAccentViolet
            val amberColor = WisdomAccentAmber
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(cyanColor.copy(alpha = 0.20f), violetColor.copy(alpha = 0.06f), Color.Transparent)
                    ),
                    radius = maxR
                )
                for (k in 0..2) {
                    val ph = if (animate) (ringPhase + k * 0.33f) % 1f else 0.35f + k * 0.25f
                    drawCircle(
                        color = cyanColor.copy(alpha = (1f - ph) * 0.42f),
                        radius = maxR * (0.42f + 0.56f * ph),
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                drawCircle(
                    color = violetColor.copy(alpha = 0.32f),
                    radius = maxR * 0.78f,
                    center = center,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
                val rad = Math.toRadians((if (animate) orbitAngle else 45f).toDouble())
                val dotR = maxR * 0.78f
                val dotX = center.x + (cos(rad) * dotR).toFloat()
                val dotY = center.y + (sin(rad) * dotR).toFloat()
                drawCircle(amberColor.copy(alpha = 0.35f), radius = 9.dp.toPx(), center = Offset(dotX, dotY))
                drawCircle(amberColor, radius = 4.dp.toPx(), center = Offset(dotX, dotY))
            }
            BrandLoader(size = 132.dp)
        }

        OnboardingHeaderBlock(
            eyebrow = "Ethiopia's Academic Excellence Platform",
            title = "Welcome to\nWisdom Tower Academy",
            subtitle = "Structured courses, offline books, exam banks, and interactive tools built for Ethiopian students."
        )

        // 3 Stand-out Feature Pillars
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomePillarCard(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = "6 Native Learning Hubs per Course",
                subtitle = "Books, Short Notes, Flashcards, Question Banks, Exams & Life-Savers.",
                accent = WisdomCyan
            )
            WelcomePillarCard(
                icon = Icons.Filled.Bolt,
                title = "Built for Offline & Low-Data Study",
                subtitle = "Save PDFs, notes, and past papers once and revise anywhere without interruption.",
                accent = WisdomAccentAmber
            )
            WelcomePillarCard(
                icon = Icons.Filled.EmojiEvents,
                title = "Live Competitions & Smart Analytics",
                subtitle = "Track your mastery, compete on national leaderboards, and stay exam-ready.",
                accent = WisdomAccentViolet
            )
        }
    }
}

@Composable
private fun WelcomePillarCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.16f), WisdomGlassFill)
                )
            )
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.42f)), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.20f))
                .border(BorderStroke(1.dp, accent.copy(alpha = 0.50f)), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WisdomInk
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = WisdomMuted
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 2: The Complete Academic Journey (Elevated Architectural Timeline)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun JourneyPage(animate: Boolean) {
    val stages = listOf(
        JourneyStage("01", "Grades 9–12", "Secondary curriculum textbooks, notes & unit quizzes", "HIGH SCHOOL", WisdomAccentSky),
        JourneyStage("02", "EUEE & UAT", "National entrance past papers by year & stream", "ENTRANCE", WisdomCyan),
        JourneyStage("03", "Remedial & Freshman", "First-year common courses & GPA calculator", "FOUNDATION", WisdomAccentViolet),
        JourneyStage("04", "University & ECE", "Year 1–5 semester courses & engineering streams", "DEGREE", WisdomAccentEmerald),
        JourneyStage("05", "Exit Exam, COC & GAT", "National graduation & competency preparation", "MASTERY", WisdomAccentAmber)
    )

    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            delay(220)
            progress.animateTo(1f, tween(2400, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    val n = stages.size
    val g = progress.value * (n - 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        OnboardingHeaderBlock(
            eyebrow = "Continuous Academic Pathway",
            title = "Every Stage of Your Journey",
            subtitle = "From high school foundations through university engineering streams and national exit exams.",
            accent = WisdomAccentViolet
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stages.forEachIndexed { i, stage ->
                val lit = ((g - i) * 3.5f + 1f).coerceIn(0f, 1f)
                val above = if (i == 0) 0f else (g - (i - 1)).coerceIn(0f, 1f)
                val below = if (i == n - 1) 0f else (g - i).coerceIn(0f, 1f)
                JourneyStageCardRow(
                    stage = stage,
                    lit = lit,
                    above = above,
                    below = below,
                    isFirst = i == 0,
                    isLast = i == n - 1
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Specialty tracks footer banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(WisdomAccentAmber.copy(alpha = 0.12f))
                .border(BorderStroke(1.dp, WisdomAccentAmber.copy(alpha = 0.45f)), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = WisdomAccentAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Includes Special Tracks:",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ECE Y1–Y5", "UAT", "COC", "GAT").forEach { chip ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(WisdomAccentAmber.copy(alpha = 0.20f))
                            .border(BorderStroke(1.dp, WisdomAccentAmber.copy(alpha = 0.55f)), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = chip,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WisdomAccentAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JourneyStageCardRow(
    stage: JourneyStage,
    lit: Float,
    above: Float,
    below: Float,
    isFirst: Boolean,
    isLast: Boolean
) {
    val trackColor = WisdomInk.copy(alpha = 0.15f)
    val accent = stage.accent
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val w = 2.5.dp.toPx()
            if (!isFirst) drawLine(trackColor, Offset(cx, 0f), Offset(cx, cy), w)
            if (!isLast) drawLine(trackColor, Offset(cx, cy), Offset(cx, size.height), w)

            val upper = (above * 2f - 1f).coerceIn(0f, 1f)
            val lower = (below * 2f).coerceIn(0f, 1f)
            if (!isFirst && upper > 0f) {
                drawLine(accent, Offset(cx, 0f), Offset(cx, cy * upper), w)
            }
            if (!isLast && lower > 0f) {
                val endY = cy + (size.height - cy) * lower
                drawLine(accent, Offset(cx, cy), Offset(cx, endY), w)
            }

            if (lit > 0f) {
                drawCircle(
                    accent.copy(alpha = 0.25f * lit),
                    13.dp.toPx() * (0.65f + 0.35f * lit),
                    Offset(cx, cy)
                )
                drawCircle(accent, 6.5.dp.toPx(), Offset(cx, cy))
            } else {
                drawCircle(trackColor, 5.dp.toPx(), Offset(cx, cy))
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = 0.25f + 0.75f * lit
                    translationX = (1f - lit) * 20f
                }
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.18f * lit),
                            WisdomGlassFill
                        )
                    )
                )
                .border(
                    BorderStroke(1.dp, accent.copy(alpha = 0.18f + 0.35f * lit)),
                    shape
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stage.step,
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = accent
                    )
                    Text(
                        text = stage.title,
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stage.subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    color = WisdomMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, accent.copy(alpha = 0.42f)), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stage.tag,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    color = accent
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 3: Redesigned Ethiopian Universities Showcase (Replaces the flat pyramid)
// ---------------------------------------------------------------------------------------------------------------

/**
 * Replaces the old flat 9-row triangle pyramid of 30dp squares with an interactive, high-contrast
 * Ethiopian Universities Spotlight & Showcase:
 *  - Featured Spotlight Card at the top showing the selected university's real [UniversityLogoTile] emblem,
 *    full name, location/founded badge, and academic highlight.
 *  - Interactive Bento Grid of featured Ethiopian universities (tap any card to spotlight it, or let it auto-cycle).
 *  - Full 45+ Ethiopian Universities logo ribbon + interactive "Find your university (or Other)" preview modal/card
 *    powered by the shared [UniversityPickerField] so students can see every university logo and the "Other university" option.
 */
@Composable
private fun UniversitiesShowcasePage(animate: Boolean) {
    val universities = showcaseUniversities
    var selectedIndex by remember { mutableIntStateOf(0) }
    var userInteracted by remember { mutableStateOf(false) }
    var previewSchool by remember { mutableStateOf("") }
    var showPickerPreview by remember { mutableStateOf(false) }

    // Gently cycle the spotlighted university until the student taps one
    LaunchedEffect(animate, userInteracted) {
        if (animate && !userInteracted) {
            while (true) {
                delay(2800)
                if (userInteracted) break
                selectedIndex = (selectedIndex + 1) % universities.size
            }
        }
    }

    val activeUni = universities[selectedIndex.coerceIn(0, universities.lastIndex)]
    val accent = activeUni.accent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        OnboardingHeaderBlock(
            eyebrow = "45+ Public Universities & Custom Campuses",
            title = "Every Ethiopian University,\nConnected",
            subtitle = "Explore in-depth campus guides, logos, academic strengths, and department profiles across all regions.",
            accent = WisdomAccentAmber
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Hero Spotlight Card for the active university
        val spotlightShape = RoundedCornerShape(22.dp)
        AnimatedContent(
            targetState = activeUni,
            transitionSpec = {
                fadeIn(tween(260)) togetherWith fadeOut(tween(180))
            },
            label = "uniSpotlight"
        ) { uni ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(spotlightShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                uni.accent.copy(alpha = 0.24f),
                                WisdomAccentViolet.copy(alpha = 0.10f),
                                WisdomGlassFillStrong
                            )
                        )
                    )
                    .border(BorderStroke(1.5.dp, uni.accent.copy(alpha = 0.55f)), spotlightShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UniversityLogoTile(
                        id = uni.id,
                        abbr = uni.abbr,
                        size = 64.dp,
                        ring = uni.accent
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(uni.accent.copy(alpha = 0.20f))
                                    .border(BorderStroke(1.dp, uni.accent.copy(alpha = 0.55f)), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = uni.abbr,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = uni.accent
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = uni.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = uni.city,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WisdomMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = uni.name,
                            fontFamily = OutfitFontFamily,
                            fontSize = 17.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WisdomInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = uni.highlight,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp,
                    color = WisdomInk.copy(alpha = 0.88f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Interactive 3x4 Bento Grid of Featured Universities (tap any emblem card to spotlight)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "TAP A CAMPUS TO SPOTLIGHT · 45+ LOGOS & OTHER",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = WisdomMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            universities.chunked(4).forEach { rowUnis ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowUnis.forEach { uni ->
                        val isSelected = uni.id == activeUni.id
                        val cardShape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(cardShape)
                                .background(
                                    if (isSelected) uni.accent.copy(alpha = 0.22f)
                                    else WisdomGlassFill
                                )
                                .border(
                                    BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) uni.accent else WisdomBorderWhite
                                    ),
                                    cardShape
                                )
                                .clickable(role = Role.Button) {
                                    userInteracted = true
                                    selectedIndex = universities.indexOfFirst { it.id == uni.id }.coerceAtLeast(0)
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            UniversityLogoTile(
                                id = uni.id,
                                abbr = uni.abbr,
                                size = 40.dp,
                                ring = if (isSelected) uni.accent else WisdomBorderWhite,
                                corner = 12.dp
                            )
                            Text(
                                text = uni.abbr,
                                fontFamily = OutfitFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (isSelected) uni.accent else WisdomInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Scrollable 45-University Emblem Strip + "Other University" support badge / interactive picker preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(WisdomGlassFill)
                .border(BorderStroke(1.dp, WisdomBorderWhite), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allShowcaseLogoPairs.forEach { (id, abbr) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clickable(role = Role.Button) {
                            userInteracted = true
                            val idx = universities.indexOfFirst { it.id == id }
                            if (idx >= 0) selectedIndex = idx
                        }
                    ) {
                        UniversityLogoTile(
                            id = id,
                            abbr = abbr,
                            size = 34.dp,
                            ring = accent.copy(alpha = 0.5f),
                            corner = 10.dp
                        )
                        Text(
                            text = abbr,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = WisdomMuted
                        )
                    }
                }
                // "+ Other" tile at the end of the strip
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.clickable(role = Role.Button) {
                        userInteracted = true
                        showPickerPreview = !showPickerPreview
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(WisdomCyan.copy(alpha = 0.18f))
                            .border(BorderStroke(1.dp, WisdomCyan), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Other university",
                            tint = WisdomCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Other",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomCyan
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WisdomCyan.copy(alpha = 0.10f))
                    .border(BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) {
                        userInteracted = true
                        showPickerPreview = !showPickerPreview
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apartment,
                        contentDescription = null,
                        tint = WisdomCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (previewSchool.isNotBlank()) "Selected: $previewSchool"
                        else "Preview university picker (45 logos + Other)",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (showPickerPreview) "Hide" else "Try it",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WisdomCyan
                )
            }

            if (showPickerPreview) {
                UniversityPickerField(
                    selected = previewSchool,
                    options = UNIVERSITY_OPTIONS,
                    onSelect = { previewSchool = it }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Screen 4: Everything in One Place (Interactive Orbital Command Center + Detail Spotlight)
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun EcosystemOrbitPage(animate: Boolean) {
    val entry = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) entry.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) else entry.snapTo(1f)
    }
    val transition = rememberInfiniteTransition(label = "orbit")
    val innerPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "innerPhase"
    )
    val outerPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(36000, easing = LinearEasing)),
        label = "outerPhase"
    )

    val allTools = innerOrbitTools + outerOrbitTools
    var selectedToolLabel by remember { mutableStateOf(allTools.first().label) }
    val selectedTool = allTools.firstOrNull { it.label == selectedToolLabel } ?: allTools.first()

    val innerRadius = 74.dp
    val outerRadius = 118.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        OnboardingHeaderBlock(
            eyebrow = "Complete Study Suite",
            title = "Everything in One Place",
            subtitle = "Tap any orbiting tool below to preview how Wisdom Tower powers your daily study workflow.",
            accent = WisdomCyan
        )

        Box(
            modifier = Modifier.size(276.dp),
            contentAlignment = Alignment.Center
        ) {
            val cyan = WisdomCyan
            val violet = WisdomAccentViolet
            Canvas(modifier = Modifier.fillMaxSize()) {
                val e = entry.value
                val sw = 1.3.dp.toPx()
                drawCircle(
                    color = cyan.copy(alpha = 0.24f * e),
                    radius = innerRadius.toPx() * e,
                    center = center,
                    style = Stroke(width = sw)
                )
                drawCircle(
                    color = violet.copy(alpha = 0.20f * e),
                    radius = outerRadius.toPx() * e,
                    center = center,
                    style = Stroke(
                        width = sw,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(selectedTool.accent.copy(alpha = 0.32f), Color.Transparent)
                        ),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(BorderStroke(1.5.dp, WisdomCyan.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
            ) {
                BrandLogo(size = 68.dp)
            }

            innerOrbitTools.forEachIndexed { i, tool ->
                val base = i * (360f / innerOrbitTools.size) - 90f
                OrbitToolNode(
                    tool = tool,
                    isSelected = tool.label == selectedTool.label,
                    radius = innerRadius,
                    angleDeg = { base + (if (animate) innerPhase else 0f) * 360f },
                    entry = { entry.value },
                    onClick = { selectedToolLabel = tool.label }
                )
            }
            outerOrbitTools.forEachIndexed { i, tool ->
                val base = i * (360f / outerOrbitTools.size) - 45f
                OrbitToolNode(
                    tool = tool,
                    isSelected = tool.label == selectedTool.label,
                    radius = outerRadius,
                    angleDeg = { base - (if (animate) outerPhase else 0f) * 360f },
                    entry = { entry.value },
                    onClick = { selectedToolLabel = tool.label }
                )
            }
        }

        // Spotlight Card for the selected tool + quick-select pills
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val cardShape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(selectedTool.accent.copy(alpha = 0.22f), WisdomGlassFillStrong)
                        )
                    )
                    .border(BorderStroke(1.5.dp, selectedTool.accent.copy(alpha = 0.55f)), cardShape)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(selectedTool.accent.copy(alpha = 0.22f))
                        .border(BorderStroke(1.dp, selectedTool.accent.copy(alpha = 0.55f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = selectedTool.icon,
                        contentDescription = null,
                        tint = selectedTool.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = selectedTool.label,
                        fontFamily = OutfitFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk
                    )
                    Text(
                        text = selectedTool.subtitle,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = WisdomMuted
                    )
                }
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = selectedTool.accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTools.forEach { tool ->
                    val active = tool.label == selectedTool.label
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) tool.accent.copy(alpha = 0.22f) else WisdomGlassFill)
                            .border(
                                BorderStroke(1.dp, if (active) tool.accent else WisdomBorderWhite),
                                CircleShape
                            )
                            .clickable(role = Role.Button) { selectedToolLabel = tool.label }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = if (active) tool.accent else WisdomMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tool.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) tool.accent else WisdomInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitToolNode(
    tool: OrbitToolItem,
    isSelected: Boolean,
    radius: Dp,
    angleDeg: () -> Float,
    entry: () -> Float,
    onClick: () -> Unit
) {
    val radiusPx = with(LocalDensity.current) { radius.toPx() }
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "orbitNodeScale"
    )
    val nodeBg = if (AppThemeMode.isDark) Color(0xE60C1526) else Color(0xF2FFFFFF)

    Box(
        modifier = Modifier
            .graphicsLayer {
                val a = Math.toRadians(angleDeg().toDouble())
                val e = entry()
                translationX = (cos(a) * radiusPx * e).toFloat()
                translationY = (sin(a) * radiusPx * e).toFloat()
                alpha = e
                scaleX = scale
                scaleY = scale
            }
            .size(46.dp)
            .clip(CircleShape)
            .background(nodeBg)
            .border(
                BorderStroke(
                    if (isSelected) 2.dp else 1.2.dp,
                    if (isSelected) tool.accent else tool.accent.copy(alpha = 0.55f)
                ),
                CircleShape
            )
            .semantics { contentDescription = tool.label }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = tool.accent,
            modifier = Modifier.size(22.dp)
        )
    }
}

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
