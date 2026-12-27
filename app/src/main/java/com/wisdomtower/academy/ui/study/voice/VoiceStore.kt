package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import android.os.Build
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** Must match the Kotlin classes in com.k2fsa.sherpa.onnx and the publish workflow. */
private const val ENGINE_VERSION = "1.13.8"
// Public releases repo, so downloads keep working when the app repo is private.
private const val MANIFEST =
    "https://github.com/hiyabteklu/wisdom-tower-releases/releases/download/voices-kitten-test/voices.json"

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

    private var started = false
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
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
    }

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

    fun download(context: Context, voice: VoiceInfo) {
        if (job?.isActive == true) return
        val c = context.applicationContext
        val list = catalogue ?: return
        downloading = voice.id
        progress = 0f
        message = null
        job = scope.launch {
            try {
                val parts = buildList {
                    if (!engineReady(c)) add(list.engine to engineDir(c))
                    add(voice.pack to voiceDir(c, voice.id))
                }
                val need = parts.sumOf { it.first.size + it.first.installed } + 100L * 1024 * 1024
                if (root(c).usableSpace < need) {
                    message = "Not enough space. Free about ${need / 1_000_000} MB and try again."
                    return@launch
                }
                val total = parts.sumOf { it.first.size }.coerceAtLeast(1L)
                var before = 0L
                for ((pack, dir) in parts) {
                    install(c, pack, dir) { got -> progress = (before + got).toFloat() / total }
                    before += pack.size
                }
                refresh(c)
                choose(c, voice.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Download stopped. Tap Download to continue."
            } finally {
                downloading = null
            }
        }
    }

    fun cancel() {
        job?.cancel()
        downloading = null
    }

    fun delete(c: Context, id: String) {
        if (selected == id) choose(c, null) else NaturalVoice.unload()
        voiceDir(c, id).deleteRecursively()
        refresh(c)
        if (installed.isEmpty()) engineDir(c).deleteRecursively()
    }

    /** Resumable download, checksum, safe unzip, then one rename so a half install is never used. */
    private suspend fun install(c: Context, pack: Pack, dir: File, onBytes: (Long) -> Unit) {
        val part = File(root(c), "${dir.name}.zip.part")
        if (part.length() > pack.size) part.delete()
        if (part.length() < pack.size) {
            val request = Request.Builder().url(pack.url)
            if (part.length() > 0) request.addHeader("Range", "bytes=${part.length()}-")
            http.newCall(request.build()).execute().use { r ->
                check(r.isSuccessful)
                val resume = r.code == 206
                var got = if (resume) part.length() else 0L
                java.io.FileOutputStream(part, resume).use { out ->
                    val input = r.body!!.byteStream()
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        got += n
                        onBytes(got)
                    }
                }
            }
        }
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
