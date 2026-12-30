package com.wisdomtower.academy.ui.study

import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.BrandSplashLoader
import com.wisdomtower.academy.data.content.LearningProgressRepository
import com.wisdomtower.academy.data.content.LectureLesson
import com.wisdomtower.academy.data.content.LectureOfflineStore
import com.wisdomtower.academy.data.content.LectureOpenResult
import com.wisdomtower.academy.ui.study.voice.LectureMusic
import com.wisdomtower.academy.ui.study.voice.VoiceDialog
import com.wisdomtower.academy.ui.study.voice.VoiceGate
import com.wisdomtower.academy.ui.study.voice.VoiceGateScreen
import com.wisdomtower.academy.ui.study.voice.VoiceSheet
import com.wisdomtower.academy.ui.theme.AppBackdrop
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Fullscreen player for one scripted animated lesson (Videos hub).
 * The lesson runs on the SAME local page as the notes reader (`notes/index.html`), because the player needs that page's
 * maths renderer (KaTeX), text renderer (WTRich), styles and fonts. The app background shows through it.
 * There are no native buttons over it: the phone's Back leaves, and the player's own gear opens the settings.
 *
 * Watch time (owner 2026-12-30): the same ActiveStudyTimer as the readers counts only while this screen is in front
 * (not with the screen off or the app in the background). A lesson is watched, not touched, so the timer is nudged every
 * 30 seconds and the whole watched time counts as focus. Saved in small batches: one request about every 2 minutes and
 * one last save on leaving, through LearningProgressRepository (learning_progress plus the daily study log).
 * Progress percent is not known here, so 0 is sent and the stored higher value is kept.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerScreen(
    lesson: LectureLesson,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SecureContentCaptureProtection()
    val context = LocalContext.current
    var loadResult by remember(lesson.resourceId) { mutableStateOf<LectureOpenResult?>(null) }
    var retryToken by remember { mutableStateOf(0) }
    val webRef = remember { arrayOfNulls<WebView>(1) }
    var jsBundle by remember { mutableStateOf<String?>(null) }
    val timer = rememberActiveStudyTimer(lesson.resourceId)

    fun flushWatchTime() {
        val slice = timer.takeSlice(600)
        if (slice.seconds > 0) {
            val id = lesson.resourceId
            CoroutineScope(Dispatchers.IO).launch {
                LearningProgressRepository.saveProgress(
                    resourceId = id,
                    progressPct = 0,
                    addSeconds = slice.seconds,
                    addFocusSeconds = slice.seconds
                )
            }
        }
    }

    // Count only once the lesson is really playing; nudge the focus clock and save a small batch every 2 minutes.
    LaunchedEffect(lesson.resourceId, loadResult, jsBundle) {
        if (loadResult !is LectureOpenResult.Ok || jsBundle == null) return@LaunchedEffect
        var ticks = 0
        while (true) {
            delay(30_000)
            timer.touch()
            ticks += 1
            if (ticks % 4 == 0) flushWatchTime()
        }
    }

    BackHandler {
        if (VoiceSheet.open) {
            VoiceSheet.close()
        } else if (VoiceGate.open) {
            VoiceGate.open = false
        } else {
            webRef[0]?.evaluateJavascript("window.wtLectureClose&&window.wtLectureClose()", null)
            flushWatchTime()
            onBack()
        }
    }

    if (VoiceSheet.open) VoiceDialog()
    if (VoiceGate.open) VoiceGateScreen()

    DisposableEffect(Unit) {
        onDispose {
            flushWatchTime()
            VoiceSheet.close()
            VoiceGate.open = false
            LectureMusic.release()
        }
    }

    LaunchedEffect(lesson.resourceId, retryToken) {
        loadResult = null
        // Play saved offline copy instantly when downloaded; otherwise fetch via rpc/open_lecture.
        loadResult = LectureOfflineStore.fetchScript(
            context = context,
            lesson = lesson,
            preferOffline = LectureOfflineStore.isDownloaded(context, lesson.resourceId)
        )
    }

    LaunchedEffect(Unit) {
        if (jsBundle == null) {
            jsBundle = withContext(Dispatchers.IO) {
                val names = listOf(
                    "notes/lecture.js",
                    "notes/lecture-tour.js",
                    "notes/lecture-fx.js",
                    "notes/lecture-kits.js",
                    "notes/lecture-kits-more.js"
                ) + context.assets.list("notes/lecture")
                    .orEmpty()
                    .filter { it.endsWith(".js") }
                    .sorted()
                    .map { "notes/lecture/$it" }
                names.joinToString("\n;\n") { name ->
                    context.assets.open(name).bufferedReader().use { it.readText() }
                }
            }
        }
    }

    val current = loadResult
    val bundle = jsBundle

    Box(modifier = modifier.fillMaxSize()) {
        // The background chosen in Settings (black or transparent), as in the notes reader.
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        when {
            current == null || (current is LectureOpenResult.Ok && bundle == null) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BrandSplashLoader()
                        Text(
                            text = "Preparing video lesson\u2026",
                            color = WisdomMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            current is LectureOpenResult.Ok && bundle != null -> {
                val scriptLiteral = remember(current.script) { JSONObject.quote(current.script) }
                AndroidView(
                    modifier = Modifier.fillMaxSize().statusBarsPadding(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(AppBackdrop.webViewColor(ctx))
                            alpha = 0f
                            postDelayed({ alpha = 1f }, 4000)
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = true
                            settings.blockNetworkLoads = true
                            settings.domStorageEnabled = false
                            settings.mediaPlaybackRequiresUserGesture = false
                            attachLectureVoice(this)
                            setLecture(this, lesson.resourceId, current.script)
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                                    AppBackdrop.hidePageUntilReady(view)
                                }

                                override fun onPageFinished(view: WebView, url: String?) {
                                    AppBackdrop.clearPageBackground(view)
                                    view.evaluateJavascript(
                                        "(function(){\n" +
                                            "var n=document.getElementById('note');if(n){n.innerHTML='<span></span>';}\n" +
                                            bundle + "\n;" +
                                            "if(window.wtLectureInit){window.wtLectureInit($scriptLiteral);}\n" +
                                            "if(window.wtLecturePlay){window.wtLecturePlay();}\n" +
                                            "})();",
                                        null
                                    )
                                }

                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
                            }
                            webRef[0] = this
                            loadUrl("file:///android_asset/notes/index.html")
                        }
                    },
                    onRelease = { web ->
                        web.evaluateJavascript("window.wtLectureClose&&window.wtLectureClose()", null)
                        releaseLectureVoice(web)
                        if (webRef[0] === web) webRef[0] = null
                        web.destroy()
                    }
                )
            }

            current is LectureOpenResult.UpdateRequired -> {
                PlayerStatusCard(
                    title = "Update required",
                    message = "This video lesson needs a newer version of Wisdom Tower Academy" +
                        (current.minClientVersion?.let { " (v$it or newer)." } ?: "."),
                    buttonLabel = "Go back",
                    onAction = onBack
                )
            }

            current is LectureOpenResult.Denied -> {
                PlayerStatusCard(
                    title = "Access unavailable",
                    message = current.message,
                    buttonLabel = "Go back",
                    onAction = onBack
                )
            }

            current is LectureOpenResult.Offline -> {
                PlayerStatusCard(
                    title = "You are offline",
                    message = "Download this video lesson while online to watch it in airplane mode.",
                    buttonLabel = "Retry",
                    onAction = { retryToken += 1 }
                )
            }

            current is LectureOpenResult.Error -> {
                PlayerStatusCard(
                    title = "Could not play lesson",
                    message = current.message,
                    buttonLabel = "Retry",
                    onAction = { retryToken += 1 }
                )
            }
        }
    }
}

@Composable
private fun PlayerStatusCard(
    title: String,
    message: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(22.dp))
                .background(WisdomInk.copy(alpha = 0.06f))
                .border(BorderStroke(1.dp, WisdomBorderWhite), RoundedCornerShape(22.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = WisdomInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(message, color = WisdomMuted, fontSize = 13.5.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WisdomButtonEdge),
                colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton)
            ) {
                if (buttonLabel == "Retry") {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                }
                Text(buttonLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
