package com.wisdomtower.academy.data.content

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.wisdomtower.academy.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Cached remote Home welcome banner (picture or short looping video).
 * The bundled Academy picture is always the offline / default fallback.
 *
 * Egress protection:
 * - Metadata checks (`academy_home_banner`) are throttled to at most once every 30 minutes
 *   unless [force] is true or [invalidateCheckCooldown] was called (e.g. after admin publish).
 * - Each banner version (image or video) is downloaded at most once and played locally from disk.
 */
object HomeBannerRepository {
    const val BUNDLED_FALLBACK = "file:///android_asset/images/home/academy.jpg"
    const val MAX_IMAGE_BYTES = 500_000L
    const val MAX_VIDEO_BYTES = 5_000_000L

    private const val PREFS = "home_banner_cache"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val CHECK_COOLDOWN_MS = 30L * 60L * 1000L
    private const val SETTINGS_PATH = "academy_home_banner?select=image_url,version,is_default&id=eq.1&limit=1"
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mov", "m4v")

    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val mediaHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    /** Extracts a normalized lowercase file extension from a URL or file path, or "" if none. */
    fun extensionForPath(path: String): String {
        val clean = path.substringBefore('?').substringBefore('#')
        val segment = clean.substringAfterLast('/')
        val dot = segment.lastIndexOf('.')
        if (dot <= 0 || dot == segment.lastIndex) return ""
        return segment.substring(dot + 1).lowercase(Locale.US)
    }

    /** True when [path] points to a supported banner video extension (.mp4, .webm, .mov, .m4v). */
    fun isVideoPath(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return extensionForPath(path) in VIDEO_EXTENSIONS
    }

    /** True when a Coil/banner model (cached [File], remote [String] URL, or local [Uri]) is a video. */
    fun isVideo(source: Any?): Boolean = when (source) {
        is File -> isVideoPath(source.name)
        is String -> isVideoPath(source)
        is Uri -> isVideoPath(source.lastPathSegment ?: source.path)
        else -> false
    }

    /** Normalized video extension to store on disk for a remote video banner URL. */
    fun videoExtensionFor(url: String): String =
        extensionForPath(url).takeIf { it in VIDEO_EXTENSIONS } ?: "mp4"

    /** Clears the 30-minute metadata check cooldown so the next Home visit checks immediately. */
    fun invalidateCheckCooldown(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CHECK_MS)
            .apply()
    }

    /** Synchronous local-only lookup, so a cached banner (image or video) is ready on the first Home frame. */
    fun cachedOrFallback(context: Context): Any {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val name = prefs.getString("file_name", null) ?: return BUNDLED_FALLBACK
        val file = File(File(context.cacheDir, "home_banner"), name)
        return file.takeIf { it.isFile && it.length() > 0L } ?: BUNDLED_FALLBACK
    }

    /**
     * Checks one small settings row at most once per 30 minutes (unless [force] is true).
     * The media file (image or video) is downloaded only when its version changes, then played locally from disk.
     * A network or parse failure leaves the current cached / bundled banner untouched.
     */
    suspend fun refresh(
        context: Context,
        force: Boolean = false,
        onImageChanged: (Any) -> Unit
    ) = withContext(Dispatchers.IO) {
        val base = BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/')
        val anon = BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim()
        if (base.isBlank() || anon.isBlank()) return@withContext

        val contextApp = context.applicationContext
        val prefs = contextApp.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force) {
            val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
            if (lastCheck > 0L && now - lastCheck in 0L until CHECK_COOLDOWN_MS) {
                return@withContext
            }
        }

        val settingsRequest = Request.Builder()
            .url("$base/rest/v1/$SETTINGS_PATH")
            .addHeader("apikey", anon)
            .addHeader("Authorization", "Bearer $anon")
            .addHeader("Accept", "application/json")
            .get()
            .build()

        val row = try {
            http.newCall(settingsRequest).execute().use { response ->
                if (!response.isSuccessful) return@withContext
                val rows = JSONArray(response.body?.string().orEmpty())
                if (rows.length() == 0) return@withContext
                rows.getJSONObject(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext
        }

        prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

        val dir = File(contextApp.cacheDir, "home_banner").apply { mkdirs() }
        val isDefault = row.optBoolean("is_default", true)
        val mediaUrl = row.optString("image_url").takeIf { it.startsWith("https://") }
        if (isDefault || mediaUrl == null) {
            dir.listFiles()?.forEach { it.delete() }
            prefs.edit()
                .remove("version")
                .remove("file_name")
                .putLong(KEY_LAST_CHECK_MS, now)
                .apply()
            withContext(Dispatchers.Main) { onImageChanged(BUNDLED_FALLBACK) }
            return@withContext
        }

        val version = row.optLong("version", 0L)
        if (version <= 0L) return@withContext
        val cachedName = prefs.getString("file_name", null)
        val cachedFile = cachedName?.let { File(dir, it) }
        if (prefs.getLong("version", -1L) == version && cachedFile?.isFile == true && cachedFile.length() > 0L) {
            return@withContext
        }

        val isVideo = isVideoPath(mediaUrl)
        val ext = if (isVideo) videoExtensionFor(mediaUrl) else "jpg"
        val maxBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_IMAGE_BYTES
        val target = File(dir, "banner_$version.$ext")
        val part = File(dir, "banner_$version.part")

        try {
            val request = Request.Builder().url(mediaUrl).get().build()
            mediaHttp.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext
                val declaredLength = response.body?.contentLength() ?: -1L
                if (declaredLength > maxBytes) return@withContext
                val body = response.body ?: return@withContext
                var total = 0L
                val buffer = ByteArray(8192)
                body.byteStream().use { input ->
                    FileOutputStream(part).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) {
                                output.flush()
                                part.delete()
                                return@withContext
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }
            }
            if (!part.isFile || part.length() <= 0L || part.length() > maxBytes) {
                part.delete()
                return@withContext
            }
            val valid = if (isVideo) isValidVideoFile(part) else isValidImageFile(part)
            if (!valid) {
                part.delete()
                return@withContext
            }
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            prefs.edit()
                .putLong("version", version)
                .putString("file_name", target.name)
                .putLong(KEY_LAST_CHECK_MS, now)
                .apply()
            dir.listFiles()?.filter { it != target }?.forEach { it.delete() }
            withContext(Dispatchers.Main) { onImageChanged(target) }
        } catch (e: CancellationException) {
            part.delete()
            throw e
        } catch (e: Exception) {
            part.delete()
        }
    }

    private fun isValidImageFile(file: File): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    private fun isValidVideoFile(file: File): Boolean {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            hasVideo.equals("yes", ignoreCase = true) || (width > 0 && height > 0)
        } catch (_: Exception) {
            false
        } finally {
            runCatching { retriever.release() }
        }
    }
}
