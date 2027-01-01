package com.wisdomtower.academy.ui.study

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.ui.study.voice.LectureAudio
import com.wisdomtower.academy.ui.study.voice.LectureMusic
import com.wisdomtower.academy.ui.study.voice.ListenBridge
import com.wisdomtower.academy.ui.study.voice.ListenService
import com.wisdomtower.academy.ui.study.voice.NaturalVoice
import com.wisdomtower.academy.ui.study.voice.Speakable
import com.wisdomtower.academy.ui.study.voice.VoiceDialog
import com.wisdomtower.academy.ui.study.voice.VoiceGate
import com.wisdomtower.academy.ui.study.voice.VoiceGateScreen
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

    /** The open lesson, for "Prepare audio". */
    @Volatile
    var lectureId: String? = null

    init {
        VoiceStore.init(web.context.applicationContext)
    }

    /** True when the natural voice has not been downloaded, so the player points at its settings button. */
    @JavascriptInterface
    fun wantsBetterVoice(): Boolean = VoiceStore.supported && VoiceStore.downloading == null &&
        VoiceStore.installed.none { it.contains("libri", ignoreCase = true) }

    @JavascriptInterface
    fun speak(id: String, text: String, rate: Float) {
        main.post {
            current = id
            val context = web.context.applicationContext
            NaturalVoice.stop()
            if (NaturalVoice.usable(context)) {
                pending = null
                tts?.stop()
                NaturalVoice.speak(context, text, rate, onStart = { main.post { if (current == id) started(id) } }) { ok ->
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

    private fun positions() = web.context.applicationContext.getSharedPreferences("lecture_position", Context.MODE_PRIVATE)

    /** The line of the open lesson where the student stopped, 0 for the start. */
    @JavascriptInterface
    fun position(): Int = lectureId?.let { positions().getInt(it, 0) } ?: 0

    @JavascriptInterface
    fun savePosition(line: Int) {
        lectureId?.let { positions().edit().putInt(it, line).apply() }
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

    /** The student jumped: lines still being made in the background stop at the next sentence. */
    @JavascriptInterface
    fun jump() {
        NaturalVoice.jump()
    }

    /** Seconds of each spoken line of the open lesson as saved on this phone, -1 where a line is not saved yet. */
    @JavascriptInterface
    fun durations(): String = runCatching {
        val c = web.context.applicationContext
        val id = lectureId ?: return@runCatching "[]"
        val voice = VoiceStore.selected
        if (voice == null || !NaturalVoice.usable(c)) return@runCatching "[]"
        val file = File(File(c.filesDir, "lectures"), "$id.wtl")
        if (!file.isFile) return@runCatching "[]"
        val out = StringBuilder("[")
        LectureAudio.lines(file.readText()).forEachIndexed { i, line ->
            if (i > 0) out.append(',')
            out.append(NaturalVoice.seconds(LectureAudio.file(c, voice, line)))
        }
        out.append(']').toString()
    }.getOrDefault("[]")

    @JavascriptInterface
    fun keepAwake(on: Boolean) {
        main.post {
            web.keepScreenOn = on
            // the player calls this on every play and pause, so the music follows the lecture
            LectureMusic.play(web.context.applicationContext, on)
        }
    }

    /** Listen mode: keep the lecture going as audio only, with a notification (foreground service). */
    @JavascriptInterface
    fun listenStart(title: String, playing: Boolean) {
        main.post {
            val c = web.context.applicationContext
            ListenBridge.onCommand = { cmd ->
                main.post { web.evaluateJavascript("window.wtListenCommand&&window.wtListenCommand('$cmd')", null) }
            }
            ListenService.start(c, title, playing)
        }
    }

    @JavascriptInterface
    fun listenStop() {
        main.post {
            ListenBridge.onCommand = null
            ListenService.stop(web.context.applicationContext)
        }
    }

    @JavascriptInterface
    fun needsTour(): Boolean = VoiceStore.needsTour(web.context.applicationContext)

    @JavascriptInterface
    fun tourDone() = VoiceStore.tourDone(web.context.applicationContext)

    @JavascriptInterface
    fun needsVoice(): Boolean = VoiceStore.needsVoice(web.context.applicationContext)

    @JavascriptInterface
    fun askVoice() {
        main.post {
            VoiceGate.listen = { web.evaluateJavascript("window.wtLecturePlay&&window.wtLecturePlay()", null) }
            VoiceGate.open = true
        }
    }

    @JavascriptInterface
    fun lectureOpen(on: Boolean) {
        main.post { lectureShowing = on; if (on) NaturalVoice.warm(web.context.applicationContext) }
    }

    /** The player's settings button. The name is kept so lecture.js does not change. */
    @JavascriptInterface
    fun openVoiceSettings() {
        main.post {
            VoiceSheet.phoneSettings = { openPhoneSettings() }
            VoiceSheet.lectureId = lectureId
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
                        override fun onStart(utteranceId: String) { main.post { started(utteranceId) } }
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
        if (engine.speak(Speakable.clean(text).take(3900), TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) done(id, false)
    }

    /** Tells the player the first sound has begun, so the drawing starts with it. */
    private fun started(id: String) {
        web.evaluateJavascript("window.wtVoiceStart&&window.wtVoiceStart(${JSONObject.quote(id)});", null)
    }

    private fun done(id: String, ok: Boolean) {
        web.evaluateJavascript("window.wtVoiceDone&&window.wtVoiceDone(${JSONObject.quote(id)},$ok);", null)
    }

    fun release() {
        current = null
        pending = null
        ListenBridge.onCommand = null
        ListenService.stop(web.context.applicationContext)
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

/** Tells the voice which lesson is open and keeps its text where "Prepare audio" reads it. */
fun setLecture(web: WebView, id: String, script: String) {
    runCatching { File(File(web.context.filesDir, "lectures").apply { mkdirs() }, "$id.wtl").writeText(script) }
    voices[web]?.lectureId = id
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

/** Adds the lecture button to the open note, only when a lesson exists for it. */
@Composable
fun LectureHost(resourceId: String, webRef: Array<WebView?>, pageReady: Boolean) {
    val context = LocalContext.current
    // the player has no close button: the phone's Back closes it
    BackHandler(enabled = lectureShowing) {
        webRef[0]?.evaluateJavascript("window.wtLectureClose&&window.wtLectureClose()", null)
    }
    if (VoiceSheet.open) VoiceDialog()
    if (VoiceGate.open) VoiceGateScreen()
    DisposableEffect(Unit) {
        onDispose { VoiceSheet.close(); VoiceGate.open = false; lectureShowing = false; LectureMusic.release() }
    }
    LaunchedEffect(resourceId, pageReady) {
        if (!pageReady) return@LaunchedEffect
        val script = fetchLecture(context, resourceId) ?: return@LaunchedEffect
        webRef[0]?.let { voices[it]?.lectureId = resourceId }
        val js = withContext(Dispatchers.IO) {
            (listOf("notes/lecture.js", "notes/lecture-tour.js", "notes/lecture-fx.js", "notes/lecture-kits.js", "notes/lecture-kits-more.js") + context.assets.list("notes/lecture").orEmpty().filter { it.endsWith(".js") }.sorted().map { "notes/lecture/$it" }).joinToString("\n;\n") { name ->
                context.assets.open(name).bufferedReader().use { it.readText() }
            }
        }
        var done = false
        var tries = 0
        while (!done && tries++ < 30) {
            webRef[0]?.evaluateJavascript(
                "(function(){var n=document.getElementById('note');if(!n||!n.childElementCount)return false;\n" +
                    js + "\n;window.wtLectureInit(${JSONObject.quote(script)});window.wtTourShow&&window.wtTourShow();return true})()"
            ) { if (it == "true") done = true }
            delay(500L)
        }
    }
}
