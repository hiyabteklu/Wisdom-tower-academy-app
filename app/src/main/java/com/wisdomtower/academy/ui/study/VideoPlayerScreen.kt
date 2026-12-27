package com.wisdomtower.academy.ui.study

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.BrandSplashLoader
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Fullscreen player for one scripted animated lesson (Videos hub).
 * The lesson runs on the SAME local page as the notes reader (`notes/index.html`), because the player needs that page's
 * maths renderer (KaTeX), text renderer (WTRich), styles and fonts. The app background shows through it.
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
    var showSettings by remember { mutableStateOf(false) }
    val webRef = remember { arrayOfNulls<WebView>(1) }
    var jsBundle by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (showSettings) {
            showSettings = false
        } else if (VoiceSheet.open) {
            VoiceSheet.open = false
        } else if (VoiceGate.open) {
            VoiceGate.open = false
        } else {
            webRef[0]?.evaluateJavascript("window.wtLectureClose&&window.wtLectureClose()", null)
            onBack()
        }
    }

    if (VoiceSheet.open) VoiceDialog()
    if (VoiceGate.open) VoiceGateScreen()
    if (showSettings) {
        VideosSettingsDialog(onDismiss = { showSettings = false })
    }

    DisposableEffect(Unit) {
        onDispose {
            VoiceSheet.open = false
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

        // Top-LEFT, because the lesson page has its own "Change voice" button at the top right.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    webRef[0]?.evaluateJavascript("window.wtLectureClose&&window.wtLectureClose()", null)
                    onBack()
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close video",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { showSettings = true },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Video settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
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
                colors = ButtonDefaults.buttonColors(containerColor = WisdomCyan, contentColor = WisdomDarkOnCyan)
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
