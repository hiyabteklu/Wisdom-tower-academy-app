package com.wisdomtower.academy.data.content

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** How many connections share one PDF. */
private const val STREAMS = 4

/** Attempts in a row that receive nothing before the download gives up. */
private const val MAX_EMPTY_ATTEMPTS = 8

/**
 * Keeps book PDFs on the phone so they open offline after the first download (plan step N4).
 * Files live in the app's private storage: `files/books/<key>.pdf`. FREE books need no login or secret: the
 * Appwrite file address from [LearningContentRepository.appwriteViewUrl] is public (role "Any" can read,
 * the website's own `/api/content/pdf` proxy reads the same address).
 *
 * F4b (2026-10-12): [delete] removes a saved book (used by "Remove saved" in the hub list).
 * T4 (2026-10-12): [probeFileSize], [getCachedFileSize], and [formatBytes] provide real book file sizes
 * (e.g. "12.4 MB") before downloading, with persistent offline caching in `wt_book_sizes` SharedPreferences.
 *
 * SECURITY S5b (2026-10-20): PAID PDFs (private Appwrite bucket) have no public address. For them
 * [LearningContentRepository.appwriteViewUrl] returns the marker `wtpaid://<FILE_ID>`; [ensureFile] swaps the marker for a
 * real short-lived address from [LearningContentRepository.paidBookUrl] (key = the resource id) only when the PDF is not
 * on the phone yet, so a saved paid PDF still opens offline with no server call. [probeFileSize] never probes a marker.
 * A refusal throws [BookLockedException] (an IllegalStateException).
 *
 * 2026-12-29 (download speed and weak networks): a PDF is fetched over [STREAMS] connections, each part resumes where
 * it stopped, and the download keeps retrying while data still arrives. A saved copy is deleted only when the server
 * clearly refuses it, never because the access check could not be completed.
 *
 * 2026-12-31 (never stuck): every server answer except 401, 403, 404 and 410 counts as temporary and is retried;
 * leftover pieces from another file size are removed before a download; a joined file with the wrong size throws
 * away its pieces so the next try starts clean instead of failing forever on the same bad piece.
 *
 * STATUS: NOT compiled and NOT tested on a device.
 */
object BookFileStore {
    // HTTP/1.1 gives each part its own connection; HTTP/2 would put them all on one
    private val http = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val probeHttp = http.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val sizeMemoryCache = ConcurrentHashMap<String, Long>()

    /** The signed address was refused; a paid PDF can ask for a new one. */
    private class LinkRefused(val code: Int) : Exception()

    /** Same file-name rule for [ensureFile] and [delete]. */
    private fun safeName(key: String): String = key.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100)

    /** Every unfinished file of one book (joined file and parts), never the finished PDF. */
    private fun unfinished(dir: File, safe: String): List<File> =
        dir.listFiles().orEmpty().filter { it.name.startsWith("$safe.") && it.name != "$safe.pdf" }

    /** Removes the saved PDF (and an unfinished download) of [key] from the phone. Never throws. */
    fun delete(context: Context, key: String) {
        val dir = File(context.filesDir, "books")
        val safe = safeName(key)
        runCatching { File(dir, "$safe.pdf").delete() }
        runCatching { unfinished(dir, safe).forEach { it.delete() } }
        sizeMemoryCache.remove(key)
        runCatching {
            context.getSharedPreferences("wt_book_sizes", Context.MODE_PRIVATE)
                .edit()
                .remove(key)
                .apply()
        }
    }

    /** Returns the saved local PDF file if it exists and is non-empty, or null. Never makes a network call. */
    fun getSavedFile(context: Context, key: String): File? {
        val dir = File(context.filesDir, "books")
        val safe = safeName(key)
        val file = File(dir, "$safe.pdf")
        return if (file.exists() && file.length() > 0L) file else null
    }

    /** Returns the byte size of the downloaded local PDF file, or null if not downloaded. */
    fun getSavedFileSize(context: Context, key: String): Long? = getSavedFile(context, key)?.length()

    /** Returns cached file size if known (from memory, disk, or prefs), or null. Never makes a network call. */
    fun getCachedFileSize(context: Context, key: String): Long? {
        sizeMemoryCache[key]?.let { return it }
        getSavedFileSize(context, key)?.let {
            sizeMemoryCache[key] = it
            return it
        }
        val prefs = context.getSharedPreferences("wt_book_sizes", Context.MODE_PRIVATE)
        val saved = prefs.getLong(key, -1L)
        if (saved > 0L) {
            sizeMemoryCache[key] = saved
            return saved
        }
        return null
    }

    /** Saves a known file size into memory and persistent preferences. */
    fun saveCachedSize(context: Context, key: String, sizeBytes: Long) {
        if (sizeBytes <= 0L) return
        sizeMemoryCache[key] = sizeBytes
        context.getSharedPreferences("wt_book_sizes", Context.MODE_PRIVATE)
            .edit()
            .putLong(key, sizeBytes)
            .apply()
    }

    /**
     * Probes the file size of [url] without downloading the whole file.
     * Checks local cache first; if not found, performs a lightweight HEAD / Range probe.
     * Result is cached locally so subsequent calls are instant and offline-ready.
     * A paid-file marker address (`wtpaid://`, security slice S5b) is never probed (it has no public address): null.
     */
    suspend fun probeFileSize(context: Context, key: String, url: String): Long? = withContext(Dispatchers.IO) {
        getCachedFileSize(context, key)?.let { return@withContext it }
        if (url.startsWith(LearningContentRepository.PAID_URL_PREFIX)) return@withContext null

        // 1) Lightweight HEAD probe
        try {
            val reqHead = Request.Builder().url(url).head().build()
            probeHttp.newCall(reqHead).execute().use { resp ->
                if (resp.isSuccessful) {
                    val cl = resp.header("Content-Length")?.toLongOrNull()
                    if (cl != null && cl > 0L) {
                        saveCachedSize(context, key, cl)
                        return@withContext cl
                    }
                }
            }
        } catch (e: Exception) {}

        // 2) Range GET probe (first two bytes)
        try {
            val reqRange = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-1")
                .get()
                .build()
            probeHttp.newCall(reqRange).execute().use { resp ->
                val cr = resp.header("Content-Range")
                val total = cr?.substringAfterLast('/')?.toLongOrNull()
                if (total != null && total > 0L) {
                    saveCachedSize(context, key, total)
                    return@withContext total
                }
                val cl = resp.header("Content-Length")?.toLongOrNull()
                if (cl != null && cl > 2L) {
                    saveCachedSize(context, key, cl)
                    return@withContext cl
                }
            }
        } catch (e: Exception) {}

        null
    }

    /** Formats a byte count into clean "XX.X MB" or "XX.X KB". Returns empty string if <= 0. */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.1f KB", kb)
        }
    }

    /**
     * Returns the local file for [key], downloading [url] first when it is not on the phone yet.
     * [onProgress] gets 0..1 while the size is known. Throws `java.io.IOException` for network trouble and
     * `IllegalStateException` for any other problem (file missing, file is not a PDF).
     * S5b: when [url] is the paid-file marker (`wtpaid://`), the real address is asked from
     * [LearningContentRepository.paidBookUrl] with [key] as the resource id, only after the saved-file check, so a saved
     * paid PDF opens offline. A refused paid file throws [BookLockedException] (an IllegalStateException).
     */
    suspend fun ensureFile(
        context: Context,
        key: String,
        url: String,
        forceRefresh: Boolean = false,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "books").apply { mkdirs() }
        val safe = safeName(key)
        val target = File(dir, "$safe.pdf")
        val isPaid = url.startsWith(LearningContentRepository.PAID_URL_PREFIX)
        if (!forceRefresh && target.exists() && target.length() > 0L) {
            if (isPaid) {
                val access = LearningContentRepository.checkPaidBookAccess(context, key)
                // "error" means the check could not be completed: keep the saved copy and open it
                if (access is LearningContentRepository.PaidBookAccessCheck.Denied && access.status != "error") {
                    if (access.status in setOf("locked", "not_found", "device_not_active")) delete(context, key)
                    throw BookLockedException(
                        access.message,
                        status = access.status,
                        gate = access.gate,
                        minVersionCode = access.minVersionCode
                    )
                }
            }
            saveCachedSize(context, key, target.length())
            return@withContext target
        }

        val part = File(dir, "$safe.part")
        var realUrl: String? = if (isPaid) null else url
        var emptyAttempts = 0
        var bytesAtLastNewLink = -1L
        fun savedBytes() = unfinished(dir, safe).sumOf { it.length() }
        while (true) {
            val before = savedBytes()
            try {
                val address = realUrl ?: LearningContentRepository.paidBookUrl(key).also { realUrl = it }
                fetchPdf(address, dir, safe, part, onProgress)
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: LinkRefused) {
                // the signed address lasts about 10 minutes; ask again as long as the download is moving
                val now = savedBytes()
                if (!isPaid || now <= bytesAtLastNewLink) throw IllegalStateException("HTTP ${e.code}")
                bytesAtLastNewLink = now
                realUrl = null
            } catch (e: IOException) {
                emptyAttempts = if (savedBytes() > before) 1 else emptyAttempts + 1
                if (emptyAttempts >= MAX_EMPTY_ATTEMPTS) throw e
                delay((1000L shl (emptyAttempts - 1)).coerceAtMost(10_000L))
            }
        }

        val header = part.inputStream().use { input ->
            val bytes = ByteArray(5)
            val n = input.read(bytes)
            if (n > 0) String(bytes, 0, n) else ""
        }
        if (!header.startsWith("%PDF")) {
            unfinished(dir, safe).forEach { it.delete() }
            throw IOException("Not a PDF yet, will retry clean")
        }
        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
        unfinished(dir, safe).forEach { it.delete() }
        saveCachedSize(context, key, target.length())
        onProgress(1f)
        target
    }

    private fun rangeRequest(url: String, from: Long, to: Long): Request =
        Request.Builder().url(url).header("Range", "bytes=$from-$to").get().build()

    private fun checkStatus(resp: Response) {
        val code = resp.code
        if (code == 401 || code == 403) throw LinkRefused(code)
        // only a missing file is final; every other bad answer is treated as temporary and retried
        if (code == 404 || code == 410) throw IllegalStateException("HTTP $code")
        if (!resp.isSuccessful) throw IOException("Temporary server response: HTTP $code")
    }

    private suspend fun copy(input: InputStream, out: FileOutputStream, onRead: (Int) -> Unit) {
        val buffer = ByteArray(64 * 1024)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            onRead(read)
        }
    }

    /** Fills [part] with the whole file. Uses several connections when the server supports ranges. */
    private suspend fun fetchPdf(url: String, dir: File, safe: String, part: File, onProgress: (Float) -> Unit) {
        var rangeTotal: Long? = null
        http.newCall(rangeRequest(url, 0L, 1L)).execute().use { resp ->
            checkStatus(resp)
            val body = resp.body ?: throw IOException("Empty answer")
            if (resp.code == 206) {
                rangeTotal = resp.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                    ?: throw IOException("No file size")
            } else {
                // no range support: this answer is the whole file, read it as one stream
                val length = body.contentLength()
                var done = 0L
                body.byteStream().use { input ->
                    FileOutputStream(part).use { out ->
                        copy(input, out) { n ->
                            done += n
                            if (length > 0L) onProgress((done.toFloat() / length).coerceIn(0f, 1f))
                        }
                    }
                }
                if (length > 0L && part.length() != length) {
                    part.delete()
                    throw IOException("Cut off")
                }
            }
        }
        val total = rangeTotal ?: return

        val streams = if (total < 512L * 1024) 1 else STREAMS
        val pieces = (0 until streams).map { File(dir, "$safe.$total.p$it") }
        // leftovers from an earlier file size (or an older download) can never be joined: remove them
        unfinished(dir, safe)
            .filter { it.name != part.name && it !in pieces }
            .forEach { it.delete() }
        val got = AtomicLong(0)
        val lock = Any()
        var lastPct = -1
        fun report() = synchronized(lock) {
            val pct = (got.get() * 100 / total).toInt().coerceIn(0, 100)
            if (pct != lastPct) {
                lastPct = pct
                onProgress(pct / 100f)
            }
        }

        coroutineScope {
            pieces.forEachIndexed { i, piece ->
                val start = total * i / streams
                val length = total * (i + 1) / streams - start
                if (piece.length() > length) piece.delete()
                // some servers refuse a one byte range, so step back one byte
                if (length > 1L && piece.length() == length - 1L) {
                    RandomAccessFile(piece, "rw").use { it.setLength((length - 2L).coerceAtLeast(0L)) }
                }
                got.addAndGet(piece.length())
                report()
                launch(Dispatchers.IO) {
                    val done = piece.length()
                    if (done == length) return@launch
                    val from = start + done
                    http.newCall(rangeRequest(url, from, start + length - 1L)).execute().use { resp ->
                        checkStatus(resp)
                        if (resp.code != 206 || !resp.header("Content-Range").orEmpty().startsWith("bytes $from-")) {
                            throw IOException("Invalid resume range")
                        }
                        val body = resp.body ?: throw IOException("Empty answer")
                        body.byteStream().use { input ->
                            FileOutputStream(piece, true).use { out ->
                                copy(input, out) { n ->
                                    got.addAndGet(n.toLong())
                                    report()
                                }
                            }
                        }
                    }
                    if (piece.length() != length) {
                        if (piece.length() > length) piece.delete()
                        throw IOException("Cut off")
                    }
                }
            }
        }

        FileOutputStream(part).use { out ->
            pieces.forEach { piece -> piece.inputStream().use { it.copyTo(out) } }
        }
        if (part.length() != total) {
            // a bad piece would fail the same way forever: throw everything away so the next try starts clean
            pieces.forEach { it.delete() }
            part.delete()
            throw IOException("Cut off")
        }
        pieces.forEach { it.delete() }
    }
}
