package com.wisdomtower.academy.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wisdomtower.academy.data.admin.AdminSupabase
import com.wisdomtower.academy.data.content.HomeBannerRepository
import com.wisdomtower.academy.ui.packages.BannerVideoPlayer
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.Locale

private const val HOME_BANNER_BUCKET = "academy-home-banners"
private const val MAX_BANNER_IMAGE_BYTES = 200_000

private sealed class PreparedBanner {
    abstract val bytes: ByteArray
    abstract val contentType: String
    abstract val extension: String

    class Image(
        val bitmap: Bitmap,
        override val bytes: ByteArray
    ) : PreparedBanner() {
        override val contentType: String = "image/jpeg"
        override val extension: String = "jpg"
    }

    class Video(
        val uri: Uri,
        override val bytes: ByteArray,
        override val contentType: String,
        override val extension: String,
        val durationMs: Long,
        val width: Int,
        val height: Int
    ) : PreparedBanner()
}

private sealed class VideoPrepareOutcome {
    class Ready(val banner: PreparedBanner.Video) : VideoPrepareOutcome()
    class Error(val message: String) : VideoPrepareOutcome()
}

@Composable
internal fun HomeBannerAdminScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var currentVersion by remember { mutableStateOf(1L) }
    var currentIsDefault by remember { mutableStateOf(true) }
    var updatedAt by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<PreparedBanner?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }
    var confirmPublish by remember { mutableStateOf(false) }
    var confirmDefault by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(BannerMode.PICTURE) }
    var scriptLive by remember { mutableStateOf(false) }
    LaunchedEffect(mode, reloadKey) { scriptLive = isScriptBannerOn() }

    LaunchedEffect(reloadKey) {
        loading = true
        val reply = AdminSupabase.get("academy_home_banner?select=image_url,version,is_default,updated_at&id=eq.1&limit=1")
        if (reply.ok) {
            runCatching {
                val rows = JSONArray(reply.body)
                if (rows.length() > 0) {
                    val row = rows.getJSONObject(0)
                    currentUrl = row.optString("image_url").takeIf { it.startsWith("https://") }
                    currentVersion = row.optLong("version", 1L).coerceAtLeast(1L)
                    currentIsDefault = row.optBoolean("is_default", true)
                    updatedAt = row.optString("updated_at")
                }
            }.onFailure { toast = "Could not read the banner settings" }
        } else {
            toast = reply.errorText()
        }
        loading = false
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                val prepared = withContext(Dispatchers.IO) { prepareBannerImage(context, uri) }
                selected = prepared
                toast = if (prepared == null) {
                    "Could not prepare that picture. Try another image."
                } else {
                    "Picture ready · ${prepared.bytes.size / 1024} KB · cropped to 16:9"
                }
                busy = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                when (val outcome = withContext(Dispatchers.IO) { prepareBannerVideo(context, uri) }) {
                    is VideoPrepareOutcome.Ready -> {
                        selected = outcome.banner
                        toast = "Video ready · ${formatSize(outcome.banner.bytes.size)} · ${formatDuration(outcome.banner.durationMs)}"
                    }
                    is VideoPrepareOutcome.Error -> {
                        toast = outcome.message
                    }
                }
                busy = false
            }
        }
    }

    fun publishSelected() {
        val prepared = selected ?: return
        scope.launch {
            busy = true
            val nextVersion = currentVersion + 1L
            val objectPath = "banner_$nextVersion.${prepared.extension}"
            val upload = AdminSupabase.uploadStorageObject(
                bucket = HOME_BANNER_BUCKET,
                objectPath = objectPath,
                bytes = prepared.bytes,
                contentType = prepared.contentType
            )
            if (!upload.ok) {
                toast = "Upload failed: ${upload.errorText()}"
                busy = false
                return@launch
            }
            val publicUrl = AdminSupabase.publicStorageUrl(HOME_BANNER_BUCKET, objectPath)
            val changedAt = Instant.now().toString()
            val body = JSONObject()
                .put("image_url", publicUrl)
                .put("version", nextVersion)
                .put("is_default", false)
                .put("updated_at", changedAt)
            val update = AdminSupabase.patch("academy_home_banner?id=eq.1", body.toString())
            val changed = if (update.ok) runCatching { JSONArray(update.body).length() }.getOrDefault(0) else 0
            if (changed > 0) {
                currentUrl = publicUrl
                currentVersion = nextVersion
                currentIsDefault = false
                updatedAt = changedAt
                selected = null
                HomeBannerRepository.invalidateCheckCooldown(context)
                val off = turnOffScriptBanner()
                toast = if (!off) "Saved, but the script banner is still on. Open Script and turn it off." else if (prepared is PreparedBanner.Video) "Video welcome banner published" else "Home banner published"
            } else {
                toast = if (update.ok) "The banner settings were not updated" else update.errorText()
            }
            busy = false
            reloadKey += 1
        }
    }

    fun restoreDefault() {
        scope.launch {
            busy = true
            val nextVersion = currentVersion + 1L
            val changedAt = Instant.now().toString()
            val body = JSONObject()
                .put("image_url", JSONObject.NULL)
                .put("version", nextVersion)
                .put("is_default", true)
                .put("updated_at", changedAt)
            val update = AdminSupabase.patch("academy_home_banner?id=eq.1", body.toString())
            val changed = if (update.ok) runCatching { JSONArray(update.body).length() }.getOrDefault(0) else 0
            if (changed > 0) {
                currentUrl = null
                currentVersion = nextVersion
                currentIsDefault = true
                updatedAt = changedAt
                selected = null
                HomeBannerRepository.invalidateCheckCooldown(context)
                toast = if (turnOffScriptBanner()) "Bundled default banner restored" else "Saved, but the script banner is still on. Open Script and turn it off."
            } else {
                toast = if (update.ok) "The banner settings were not updated" else update.errorText()
            }
            busy = false
            reloadKey += 1
        }
    }

    val liveIsVideo = !currentIsDefault && HomeBannerRepository.isVideo(currentUrl)

    Column(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Home Banner", color = WisdomTextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(
            text = if (currentIsDefault) {
                "Using the bundled Academy picture"
            } else {
                val kind = if (liveIsVideo) "Video" else "Picture"
                "$kind · Last changed: ${updatedAt.take(10).ifBlank { "Date unavailable" }} · Version $currentVersion"
            },
            color = WisdomMuted,
            fontSize = 12.sp
        )

        BannerModeTabs(mode, !busy) { mode = it; selected = null; toast = "" }
        if (mode == BannerMode.SCRIPT) {
            ScriptBannerPanel()
        } else {
        if (scriptLive) {
            Text("A script banner is live and covers this. Publishing here turns it off.", color = WisdomAccentAmber, fontSize = 12.sp)
        }
        Text(
            text = if (liveIsVideo) "LIVE BANNER (VIDEO)" else "LIVE BANNER",
            color = WisdomMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        if (liveIsVideo && currentUrl != null) {
            BannerVideoPlayer(
                videoSource = currentUrl!!,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
            )
        } else {
            AsyncImage(
                model = currentUrl ?: HomeBannerRepository.BUNDLED_FALLBACK,
                contentDescription = "Current Home welcome banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
            )
        }

        val preview = selected
        if (preview != null) {
            when (preview) {
                is PreparedBanner.Image -> {
                    Text("NEW PICTURE PREVIEW", color = WisdomMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Image(
                        bitmap = preview.bitmap.asImageBitmap(),
                        contentDescription = "Cropped banner preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                    )
                    Text(
                        "JPEG · ${preview.bytes.size / 1024} KB · 1280 × 720 crop",
                        color = WisdomMuted,
                        fontSize = 12.sp
                    )
                }
                is PreparedBanner.Video -> {
                    Text("NEW VIDEO PREVIEW", color = WisdomMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    BannerVideoPlayer(
                        videoSource = preview.uri,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                    )
                    Text(
                        "${preview.extension.uppercase(Locale.US)} · ${formatSize(preview.bytes.size)} · " +
                            "${formatDuration(preview.durationMs)} · ${preview.width} × ${preview.height} · loops muted on Home",
                        color = WisdomMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == BannerMode.PICTURE) AdminActionButton(
                label = "Pick picture",
                tone = WisdomAccentEmerald,
                filled = true,
                enabled = !busy && !loading,
                onClick = { imagePicker.launch("image/*") },
                modifier = Modifier.weight(1f)
            )
            if (mode == BannerMode.VIDEO) AdminActionButton(
                label = "Pick video",
                tone = WisdomCyan,
                filled = true,
                enabled = !busy && !loading,
                onClick = { videoPicker.launch("video/*") },
                modifier = Modifier.weight(1f)
            )
        }

        AdminActionButton(
            label = "Back to default",
            tone = WisdomAccentAmber,
            filled = false,
            enabled = !busy && !loading && (!currentIsDefault || scriptLive),
            onClick = { confirmDefault = true },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Pictures auto-crop to 16:9 (<= 200 KB). Videos must be MP4/WebM up to 5 MB and are cached once on each phone to save bandwidth.",
            color = WisdomMuted,
            fontSize = 11.sp
        )

        if (preview != null) {
            Button(
                onClick = { confirmPublish = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator()
                else Text(if (preview is PreparedBanner.Video) "Publish video banner" else "Publish banner")
            }
        }
        if (loading) CircularProgressIndicator()
        if (toast.isNotBlank()) Text(toast, color = WisdomMuted, fontSize = 12.sp)
        }
    }

    if (confirmPublish) {
        val isVideoSelected = selected is PreparedBanner.Video
        AlertDialog(
            onDismissRequest = { if (!busy) confirmPublish = false },
            title = { Text(if (isVideoSelected) "Publish this video?" else "Publish this picture?") },
            text = {
                Text(
                    if (isVideoSelected) {
                        "It will loop muted on the Home welcome card for students once their banner cache refreshes (downloaded once per device)."
                    } else {
                        "It will replace the welcome banner on Home for students after their banner cache refreshes."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmPublish = false; publishSelected() }, enabled = !busy) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPublish = false }, enabled = !busy) { Text("Cancel") }
            }
        )
    }
    if (confirmDefault) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmDefault = false },
            title = { Text("Restore the default banner?") },
            text = { Text("Students will see the bundled Academy welcome picture again.") },
            confirmButton = {
                TextButton(onClick = { confirmDefault = false; restoreDefault() }, enabled = !busy) { Text("Restore default") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDefault = false }, enabled = !busy) { Text("Cancel") }
            }
        )
    }
}

private fun prepareBannerImage(context: Context, uri: Uri): PreparedBanner.Image? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 2560 && bounds.outHeight / (sample * 2) >= 1440) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val source = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

        val targetRatio = 16f / 9f
        val sourceRatio = source.width.toFloat() / source.height.toFloat()
        val cropWidth: Int
        val cropHeight: Int
        if (sourceRatio > targetRatio) {
            cropHeight = source.height
            cropWidth = (source.height * targetRatio).toInt().coerceAtLeast(1)
        } else {
            cropWidth = source.width
            cropHeight = (source.width / targetRatio).toInt().coerceAtLeast(1)
        }
        val cropped = Bitmap.createBitmap(
            source,
            ((source.width - cropWidth) / 2).coerceAtLeast(0),
            ((source.height - cropHeight) / 2).coerceAtLeast(0),
            cropWidth,
            cropHeight
        )
        var scaled = Bitmap.createScaledBitmap(cropped, 1280, 720, true)
        fun encode(bitmap: Bitmap, quality: Int): ByteArray {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            return output.toByteArray()
        }
        var quality = 90
        var bytes = encode(scaled, quality)
        while (bytes.size > MAX_BANNER_IMAGE_BYTES && quality > 35) {
            quality -= 5
            bytes = encode(scaled, quality)
        }
        if (bytes.size > MAX_BANNER_IMAGE_BYTES) {
            scaled = Bitmap.createScaledBitmap(scaled, 960, 540, true)
            quality = 82
            bytes = encode(scaled, quality)
            while (bytes.size > MAX_BANNER_IMAGE_BYTES && quality > 35) {
                quality -= 5
                bytes = encode(scaled, quality)
            }
        }
        if (bytes.size > MAX_BANNER_IMAGE_BYTES) null else PreparedBanner.Image(scaled, bytes)
    } catch (e: Exception) {
        null
    }
}

private fun prepareBannerVideo(context: Context, uri: Uri): VideoPrepareOutcome {
    val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
    val (contentType, extension) = when {
        mime.contains("webm") -> "video/webm" to "webm"
        mime.contains("quicktime") || mime.endsWith("/mov") -> "video/quicktime" to "mov"
        mime.contains("m4v") -> "video/x-m4v" to "m4v"
        mime.isBlank() || mime.startsWith("video/") -> "video/mp4" to "mp4"
        else -> return VideoPrepareOutcome.Error("Please choose an MP4 or WebM video file.")
    }

    val bytes = try {
        val input = context.contentResolver.openInputStream(uri)
            ?: return VideoPrepareOutcome.Error("Could not open that video file.")
        input.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > HomeBannerRepository.MAX_VIDEO_BYTES) {
                    return VideoPrepareOutcome.Error("Video is over 5 MB. Trim or compress it to 5 MB or less to save bandwidth.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    } catch (_: Exception) {
        return VideoPrepareOutcome.Error("Could not read that video file. Try another one.")
    }

    if (bytes.isEmpty()) {
        return VideoPrepareOutcome.Error("That video file is empty.")
    }

    val retriever = MediaMetadataRetriever()
    val width: Int
    val height: Int
    val durationMs: Long
    try {
        retriever.setDataSource(context, uri)
        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
        if (!hasVideo.equals("yes", ignoreCase = true) && (width <= 0 || height <= 0)) {
            return VideoPrepareOutcome.Error("That file does not contain a readable video track.")
        }
    } catch (_: Exception) {
        return VideoPrepareOutcome.Error("Unsupported video format. Please choose a standard MP4 or WebM clip.")
    } finally {
        runCatching { retriever.release() }
    }

    return VideoPrepareOutcome.Ready(
        PreparedBanner.Video(
            uri = uri,
            bytes = bytes,
            contentType = contentType,
            extension = extension,
            durationMs = durationMs,
            width = width,
            height = height
        )
    )
}

private fun formatSize(bytes: Int): String = if (bytes >= 1024 * 1024) {
    String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
} else {
    "${(bytes / 1024).coerceAtLeast(1)} KB"
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "short clip"
    val totalSeconds = ((durationMs + 500L) / 1000L).coerceAtLeast(1L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return if (mins > 0L) String.format(Locale.US, "%d:%02d", mins, secs) else "${secs}s"
}
