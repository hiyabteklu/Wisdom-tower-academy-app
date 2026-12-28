package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject

/** Must match the Kotlin classes in com.k2fsa.sherpa.onnx and the publish workflow. */
private const val ENGINE_VERSION = "1.13.8"
// Public releases repo, so downloads keep working when the app repo is private.
private const val MANIFEST =
    "https://github.com/hiyabteklu/wisdom-tower-releases/releases/download/voices-v1/voices.json"
/** How many connections share one file. */
private const val STREAMS = 4

data class Pack(val url: String, val size: Long, val installed: Long, val sha256: String)
data class VoiceInfo(val id: String, val name: String, val description: String, val minRamMb: Int, val pack: Pack)
data class Catalogue(val engine: Pack, val voices: List<VoiceInfo>)

/** Downloads, checks and remembers the optional lecture voices. Nothing here is backed up to the cloud. */
object VoiceStore {
    var catalogue by mutableStateOf<Catalogue?>(null)
        private set
    var installed by mutableStateOf(emptySet<String>())
        private set
    var selected by mutableStateOf<String?>(null)
        private set
    var downloading by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf(0f)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var downloadedBytes by mutableStateOf(0L)
        private set
    var totalBytes by mutableStateOf(0L)
        private set
    var bytesPerSecond by mutableStateOf(0L)
        private set
    /** What the download is waiting for or doing, when it is not simply receiving. */
    var status by mutableStateOf<String?>(null)
        private set

    private var started = false
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // HTTP/1.1 gives each part its own connection; HTTP/2 would squeeze them all into one
    private val http = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val abi: String? =
        if (Build.SUPPORTED_ABIS.none { it.startsWith("arm") }) null
        else if (Process.is64Bit()) "arm64-v8a" else "armeabi-v7a"

    val supported: Boolean get() = abi != null

    private fun prefs(c: Context) = c.getSharedPreferences("lecture_voice", Context.MODE_PRIVATE)
    private fun root(c: Context) = File(c.noBackupFilesDir, "voices").apply { mkdirs() }
    fun engineDir(c: Context) = File(root(c), "engine-$ENGINE_VERSION-$abi")
    fun voiceDir(c: Context, id: String) = File(root(c), "voice-$id")
    fun engineReady(c: Context) = File(engineDir(c), ".ok").isFile
    private fun voiceReady(c: Context, id: String) = File(voiceDir(c, id), ".ok").isFile

    fun selectedReady(c: Context): Boolean {
        val id = selected ?: return false
        return supported && engineReady(c) && voiceReady(c, id)
    }

    fun init(c: Context) {
        if (started) return
        started = true
        refresh(c)
        val p = prefs(c)
        selected = p.getString("selected", null)
        // A native crash cannot be caught. If the last attempt never finished, go back to the phone voice.
        if (p.getBoolean("risky", false)) {
            choose(c, null)
            message = "The better voice did not work last time, so the phone voice is on."
        }
        // a download that was cut off (app closed, phone restarted) carries on
        if (p.contains("wanted")) VoiceDownloadService.start(c.applicationContext)
    }

    fun needsTour(c: Context) = !prefs(c).getBoolean("tour_done", false)

    fun tourDone(c: Context) {
        prefs(c).edit().putBoolean("tour_done", true).apply()
    }

    fun allowPhone(c: Context) {
        prefs(c).edit().putBoolean("phone_ok", true).apply()
    }

    /** True when Play should first offer Libri. */
    fun needsVoice(c: Context) = supported && !selectedReady(c) && downloading == null &&
        !prefs(c).getBoolean("phone_ok", false) && installed.none { it.contains("libri", ignoreCase = true) }

    fun setRisky(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("risky", on).commit()
    }

    fun choose(c: Context, id: String?) {
        selected = id
        message = null
        prefs(c).edit().putString("selected", id).putBoolean("risky", false).commit()
        NaturalVoice.unload()
    }

    private fun refresh(c: Context) {
        installed = root(c).listFiles().orEmpty()
            .filter { it.name.startsWith("voice-") && !it.name.contains('.') && File(it, ".ok").isFile }
            .map { it.name.removePrefix("voice-") }
            .toSet()
    }

    suspend fun loadCatalogue(c: Context) = withContext(Dispatchers.IO) {
        val saved = File(root(c), "voices.json")
        try {
            http.newCall(Request.Builder().url(MANIFEST).build()).execute().use { r ->
                check(r.isSuccessful)
                val text = r.body!!.string()
                parse(text)
                saved.writeText(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // offline or not published yet: use the saved list if there is one
        }
        catalogue = runCatching { parse(saved.readText()) }.getOrNull()
    }

    private fun parse(text: String): Catalogue {
        val json = JSONObject(text)
        check(json.getString("sherpaVersion") == ENGINE_VERSION)
        fun pack(o: JSONObject) = Pack(
            o.getString("url"), o.getLong("sizeBytes"), o.getLong("installedBytes"), o.getString("sha256")
        )
        val list = json.getJSONArray("voices")
        val voices = (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            val id = o.getString("id")
            require(id.matches(Regex("[a-z0-9_-]+")))
            VoiceInfo(id, o.getString("name"), o.optString("description"), o.optInt("minRamMb"), pack(o))
        }
        return Catalogue(pack(json.getJSONObject("engines").getJSONObject(abi ?: "none")), voices)
    }

    /** Bytes still to download for this voice (the engine is included the first time). */
    fun downloadSize(c: Context, v: VoiceInfo): Long =
        v.pack.size + if (engineReady(c)) 0L else catalogue?.engine?.size ?: 0L

    fun download(context: Context, voice: VoiceInfo) = want(context, voice.id)

    /** Remembers the wish first, so it survives a closed app. "libri" works before the list has loaded. */
    fun want(context: Context, id: String) {
        val c = context.applicationContext
        prefs(c).edit().putString("wanted", id).apply()
        message = null
        resume(c)
        VoiceDownloadService.start(c)
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                c, "Downloading. Keep reading your notes, it finishes in the background.", Toast.LENGTH_LONG
            ).show()
        }
    }

    /** Starts or continues the wanted download and keeps trying until it is finished or cancelled. */
    @Synchronized
    fun resume(context: Context) {
        val c = context.applicationContext
        init(c)
        val wanted = prefs(c).getString("wanted", null) ?: return
        if (!supported || job?.isActive == true) return
        downloading = wanted
        progress = 0f
        downloadedBytes = 0L
        totalBytes = 0L
        bytesPerSecond = 0L
        status = "Connecting\u2026"
        val next = scope.launch(start = CoroutineStart.LAZY) {
            val me = currentCoroutineContext()[Job]
            var wait = 2_000L
            var badFiles = 0
            try {
                while (true) {
                    val had = downloadedBytes
                    try {
                        if (catalogue == null) loadCatalogue(c)
                        val list = catalogue ?: throw IOException("no list")
                        val voice = list.voices.firstOrNull { it.id == wanted }
                            ?: list.voices.firstOrNull { it.id.contains(wanted, true) || it.name.contains(wanted, true) }
                        if (voice == null) {
                            message = "This voice is not available right now."
                            break
                        }
                        downloading = voice.id
                        val parts = buildList {
                            if (!engineReady(c)) add(list.engine to engineDir(c))
                            if (!voiceReady(c, voice.id)) add(voice.pack to voiceDir(c, voice.id))
                        }
                        val have = parts.sumOf { p ->
                            root(c).listFiles().orEmpty()
                                .filter { it.name.startsWith("${p.second.name}.zip.part") }.sumOf { it.length() }
                        }
                        val need = parts.sumOf { it.first.size + it.first.installed } - have + 100L * 1024 * 1024
                        if (parts.isNotEmpty() && root(c).usableSpace < need) {
                            message = "Not enough space. Free about ${need / 1_000_000} MB and try again."
                            break
                        }
                        totalBytes = parts.sumOf { it.first.size }.coerceAtLeast(1L)
                        var before = 0L
                        var mark = System.currentTimeMillis()
                        var markBytes = -1L
                        for ((pack, dir) in parts) {
                            install(c, pack, dir) { got ->
                                status = if (got >= pack.size) "Installing\u2026" else null
                                downloadedBytes = before + got
                                progress = downloadedBytes.toFloat() / totalBytes
                                val now = System.currentTimeMillis()
                                if (markBytes < 0) {
                                    markBytes = downloadedBytes
                                    mark = now
                                } else if (now - mark >= 1000) {
                                    bytesPerSecond = (downloadedBytes - markBytes) * 1000 / (now - mark)
                                    markBytes = downloadedBytes
                                    mark = now
                                }
                            }
                            before += pack.size
                        }
                        refresh(c)
                        choose(c, voice.id)
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (e.message == "checksum" && ++badFiles >= 3) {
                            message = "The download keeps arriving damaged. Please try again later."
                            break
                        }
                        // anything received means the line works, so retry quickly
                        if (downloadedBytes > had) wait = 2_000L
                        bytesPerSecond = 0L
                        status = "Weak connection. Resuming by itself\u2026"
                        delay(wait)
                        wait = (wait * 2).coerceAtMost(30_000L)
                    }
                }
                prefs(c).edit().remove("wanted").apply()
            } finally {
                if (job === me) {
                    downloading = null
                    status = null
                }
            }
        }
        job = next
        next.start()
    }

    fun cancel(c: Context) {
        prefs(c).edit().remove("wanted").apply()
        job?.cancel()
        job = null
        downloading = null
        status = null
    }

    fun delete(c: Context, id: String) {
        if (selected == id) choose(c, null) else NaturalVoice.unload()
        voiceDir(c, id).deleteRecursively()
        refresh(c)
        if (installed.isEmpty()) engineDir(c).deleteRecursively()
    }

    /** Downloads in several parts at once. Each part carries on from where it stopped. */
    private suspend fun fetch(pack: Pack, part: File, onBytes: (Long) -> Unit) {
        if (part.length() == pack.size) return
        part.delete()
        val pieces = (0 until STREAMS).map { File("${part.path}$it") }
        val got = AtomicLong(0)
        val report = Any()
        coroutineScope {
            pieces.forEachIndexed { i, piece ->
                val start = pack.size * i / STREAMS
                val length = pack.size * (i + 1) / STREAMS - start
                if (piece.length() > length) piece.delete()
                got.addAndGet(piece.length())
                launch(Dispatchers.IO) {
                    val done = piece.length()
                    if (done == length) return@launch
                    val request = Request.Builder().url(pack.url)
                        .addHeader("Range", "bytes=${start + done}-${start + length - 1}")
                    http.newCall(request.build()).execute().use { r ->
                        if (r.code != 206) throw IOException("no part")
                        java.io.FileOutputStream(piece, true).use { out ->
                            val input = r.body!!.byteStream()
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val n = input.read(buffer)
                                if (n < 0) break
                                out.write(buffer, 0, n)
                                val total = got.addAndGet(n.toLong())
                                synchronized(report) { onBytes(total) }
                            }
                        }
                    }
                    if (piece.length() < length) throw IOException("cut off")
                }
            }
        }
        part.outputStream().use { out -> pieces.forEach { p -> p.inputStream().use { it.copyTo(out) } } }
        pieces.forEach { it.delete() }
    }

    /** Resumable download, checksum, safe unzip, then one rename so a half install is never used. */
    private suspend fun install(c: Context, pack: Pack, dir: File, onBytes: (Long) -> Unit) {
        val part = File(root(c), "${dir.name}.zip.part")
        fetch(pack, part, onBytes)
        if (part.length() != pack.size) throw IOException("cut off")
        onBytes(pack.size)
        val digest = MessageDigest.getInstance("SHA-256")
        part.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        if (!digest.digest().joinToString("") { "%02x".format(it) }.equals(pack.sha256, ignoreCase = true)) {
            part.delete()
            error("checksum")
        }
        val tmp = File(root(c), "${dir.name}.tmp")
        tmp.deleteRecursively()
        tmp.mkdirs()
        val inside = tmp.canonicalPath + File.separator
        ZipInputStream(part.inputStream().buffered()).use { zip ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = zip.nextEntry ?: break
                val out = File(tmp, entry.name)
                check(out.canonicalPath.startsWith(inside)) { "bad path" }
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().use { zip.copyTo(it) }
                    if (out.name.endsWith(".so")) out.setReadOnly()
                }
            }
        }
        File(tmp, ".ok").writeText("ok")
        dir.deleteRecursively()
        check(tmp.renameTo(dir))
        part.delete()
    }
}
