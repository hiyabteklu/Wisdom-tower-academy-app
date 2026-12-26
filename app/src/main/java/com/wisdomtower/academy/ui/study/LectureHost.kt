package com.wisdomtower.academy.ui.study

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.core.content.ContextCompat
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.ui.study.voice.LectureAudio
import com.wisdomtower.academy.ui.study.voice.LectureMusic
import com.wisdomtower.academy.ui.study.voice.NaturalVoice
import com.wisdomtower.academy.ui.study.voice.VoiceDialog
import com.wisdomtower.academy.ui.study.voice.VoiceSheet
import com.wisdomtower.academy.ui.study.voice.VoiceStore
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** True while the full-screen lecture is open, so the floating button does not cover it. */
private var lectureShowing by mutableStateOf(false)

/** The lecture voice offered to the note page as `window.WTVoice`: downloaded voice if chosen, else the phone's. */
class LectureVoice(private val web: WebView) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var state = 0 // 0 starting, 1 ready, -1 no usable voice
    private var pending: Triple<String, String, Float>? = null
    private var current: String? = null

    init {
        VoiceStore.init(web.context.applicationContext)
    }

    @JavascriptInterface
    fun speak(id: String, text: String, rate: Float) {
        main.post {
            current = id
            val context = web.context.applicationContext
            NaturalVoice.stop()
            if (NaturalVoice.usable(context)) {
                pending = null
                tts?.stop()
                NaturalVoice.speak(context, text, rate) { ok ->
                    main.post {
                        if (current == id) {
                            if (ok) {
                                done(id, true)
                            } else {
                                Toast.makeText(context, "Using the phone voice", Toast.LENGTH_SHORT).show()
                                phoneSpeak(id, text, rate)
                            }
                        }
                    }
                }
            } else {
                phoneSpeak(id, text, rate)
            }
        }
    }

    private fun phoneSpeak(id: String, text: String, rate: Float) {
        when {
            tts == null -> { pending = Triple(id, text, rate); start() }
            state == 0 -> pending = Triple(id, text, rate)
            state < 0 -> done(id, false)
            else -> say(id, text, rate)
        }
    }

    @JavascriptInterface
    fun stop() {
        main.post {
            current = null
            pending = null
            NaturalVoice.stop()
            tts?.stop()
        }
    }

    @JavascriptInterface
    fun keepAwake(on: Boolean) {
        main.post {
            web.keepScreenOn = on
            // the player calls this on every play and pause, so the music follows the lecture
            LectureMusic.play(web.context.applicationContext, on)
        }
    }

    @JavascriptInterface
    fun lectureOpen(on: Boolean) {
        main.post { lectureShowing = on }
    }

    /** The player's "Voice" button. The name is kept so lecture.js does not change. */
    @JavascriptInterface
    fun openVoiceSettings() {
        main.post {
            VoiceSheet.phoneSettings = { openPhoneSettings() }
            VoiceSheet.open = true
        }
    }

    private fun openPhoneSettings() {
        runCatching {
            web.context.startActivity(
                Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        // start again next time, so a newly chosen voice is used
        release()
    }

    private fun start() {
        state = 0
        tts = TextToSpeech(web.context.applicationContext) { status ->
            main.post {
                val engine = tts ?: return@post
                val ok = status == TextToSpeech.SUCCESS && engine.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
                state = if (ok) 1 else -1
                if (ok) {
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String) {}
                        override fun onDone(utteranceId: String) { main.post { done(utteranceId, true) } }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String) { main.post { done(utteranceId, false) } }
                    })
                }
                pending?.let { (id, text, rate) -> if (ok) say(id, text, rate) else done(id, false) }
                pending = null
            }
        }
    }

    private fun say(id: String, text: String, rate: Float) {
        val engine = tts ?: return
        engine.setSpeechRate(rate)
        if (engine.speak(text.take(3900), TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) done(id, false)
    }

    private fun done(id: String, ok: Boolean) {
        web.evaluateJavascript("window.wtVoiceDone&&window.wtVoiceDone(${JSONObject.quote(id)},$ok);", null)
    }

    fun release() {
        current = null
        pending = null
        LectureMusic.release()
        NaturalVoice.stop()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

private val voices = WeakHashMap<WebView, LectureVoice>()

/** Must run before loadUrl, otherwise the page does not see the interface. */
fun attachLectureVoice(web: WebView) {
    val voice = LectureVoice(web)
    voices[web] = voice
    web.addJavascriptInterface(voice, "WTVoice")
}

fun releaseLectureVoice(web: WebView) {
    lectureShowing = false
    web.removeJavascriptInterface("WTVoice")
    voices.remove(web)?.release()
}

private val lectureHttp = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

/** The lesson text of one note, through the checked door `rpc/open_lecture`. Saved copy only when offline. */
private suspend fun fetchLecture(context: Context, id: String): String? = withContext(Dispatchers.IO) {
    val saved = File(File(context.filesDir, "lectures").apply { mkdirs() }, "$id.wtl")
    fun cached() = if (saved.isFile) saved.readText() else null
    try {
        AuthStateManager.refreshIfNeeded()
        val token = AuthStateManager.currentUser.value?.accessToken
        if (token.isNullOrBlank()) return@withContext null
        val body = JSONObject().put("p_id", id).put("p_client_version", BuildConfig.VERSION_CODE)
            .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val key = BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim()
        val request = Request.Builder()
            .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/open_lecture")
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()
        lectureHttp.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val answer = JSONObject(resp.body?.string().orEmpty())
            if (answer.optString("status") == "ok") {
                answer.optString("script").also { saved.writeText(it) }
            } else {
                saved.delete()
                null
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        cached()
    } catch (e: Exception) {
        null
    }
}

/** The floating "Prepare voice" button with its progress. */
@Composable
private fun PrepareVoiceChip(resourceId: String, script: String) {
    val context = LocalContext.current
    val lines = remember(script) { LectureAudio.lines(script) }
    val running = LectureAudio.runningId
    val saved by produceState(0, lines, running, LectureAudio.done, VoiceSheet.open) {
        value = withContext(Dispatchers.IO) {
            VoiceStore.init(context.applicationContext)
            val voice = VoiceStore.selected ?: return@withContext 0
            lines.count { LectureAudio.file(context, voice, it).isFile }
        }
    }
    // the service starts even if notifications are refused; the button still shows the progress
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        LectureAudio.start(context, resourceId)
    }
    val label = when {
        running == resourceId -> "Preparing ${LectureAudio.done}/${LectureAudio.total} · Stop"
        running != null -> "Preparing another lesson…"
        lines.isNotEmpty() && saved == lines.size -> "Voice ready ✓"
        else -> "Prepare voice $saved/${lines.size}"
    }
    Popup(alignment = Alignment.TopEnd, offset = IntOffset(-24, 24)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xEE1B1F27),
            modifier = Modifier.clickable {
                when {
                    running == resourceId -> LectureAudio.cancel(context)
                    running != null -> Unit
                    !VoiceStore.selectedReady(context) -> {
                        Toast.makeText(context, "Download and choose a voice first", Toast.LENGTH_LONG).show()
                        VoiceSheet.phoneSettings = {}
                        VoiceSheet.open = true
                    }
                    saved == lines.size -> Toast.makeText(context, "Press Play lecture", Toast.LENGTH_SHORT).show()
                    Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED -> ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else -> LectureAudio.start(context, resourceId)
                }
            }
        ) {
            Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

/** Adds the lecture button to the open note, only when a lesson exists for it. */
@Composable
fun LectureHost(resourceId: String, webRef: Array<WebView?>, pageReady: Boolean) {
    val context = LocalContext.current
    var lesson by remember(resourceId) { mutableStateOf<String?>(null) }
    if (!lectureShowing) lesson?.let { PrepareVoiceChip(resourceId, it) }
    if (VoiceSheet.open) VoiceDialog()
    DisposableEffect(Unit) { onDispose { VoiceSheet.open = false; lectureShowing = false; LectureMusic.release() } }
    LaunchedEffect(resourceId, pageReady) {
        if (!pageReady) return@LaunchedEffect
        val script = fetchLecture(context, resourceId) ?: return@LaunchedEffect
        lesson = script
        val js = withContext(Dispatchers.IO) {
            (listOf("notes/lecture.js", "notes/lecture-fx.js", "notes/lecture-kits.js", "notes/lecture-kits-more.js") + context.assets.list("notes/lecture").orEmpty().filter { it.endsWith(".js") }.sorted().map { "notes/lecture/$it" }).joinToString("\n;\n") { name ->
                context.assets.open(name).bufferedReader().use { it.readText() }
            }
        }
        var done = false
        var tries = 0
        while (!done && tries++ < 30) {
            webRef[0]?.evaluateJavascript(
                "(function(){var n=document.getElementById('note');if(!n||!n.childElementCount)return false;\n" +
                    js + "\n;window.wtLectureInit(${JSONObject.quote(script)});return true})()"
            ) { if (it == "true") done = true }
            delay(500L)
        }
    }
}
