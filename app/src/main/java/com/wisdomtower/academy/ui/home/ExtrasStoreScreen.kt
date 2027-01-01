package com.wisdomtower.academy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.LectureLesson
import com.wisdomtower.academy.data.content.LectureListResult
import com.wisdomtower.academy.data.content.LectureOfflineStore
import com.wisdomtower.academy.data.content.LectureRepository
import com.wisdomtower.academy.data.content.PackagePrices
import com.wisdomtower.academy.ui.study.DownloadGauge
import com.wisdomtower.academy.ui.study.DownloadState
import com.wisdomtower.academy.ui.study.PaidPurchaseScreen
import com.wisdomtower.academy.ui.study.SavedMark
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray

internal data class ExtraItem(
    val id: String,
    val title: String,
    val sizeBytes: Long,
    val price: Double?,
    val owned: Boolean,
    val description: String = ""
)

private val extrasHttp = OkHttpClient()

/** Null when the list could not be loaded (offline or signed out). */
private suspend fun fetchExtras(hub: String): List<ExtraItem>? = withContext(Dispatchers.IO) {
    runCatching {
        AuthStateManager.refreshIfNeeded()
        val token = AuthStateManager.currentUser.value?.accessToken ?: return@runCatching null
        val request = Request.Builder()
            .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/list_extras")
            .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
            .addHeader("Authorization", "Bearer $token")
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        extrasHttp.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val rows = JSONArray(response.body?.string().orEmpty())
            (0 until rows.length()).map { rows.getJSONObject(it) }
                .filter { it.optString("hub") == hub }
                .map {
                    ExtraItem(
                        id = it.getString("id"),
                        title = it.optString("title"),
                        sizeBytes = it.optLong("size_bytes"),
                        price = if (it.isNull("price_etb")) null else it.optDouble("price_etb"),
                        owned = it.optBoolean("owned"),
                        description = if (it.isNull("description")) "" else it.optString("description").trim()
                    )
                }
        }
    }.getOrNull()
}

private fun extraSizeLabel(bytes: Long): String? {
    if (bytes <= 0L) return null
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%d KB", (bytes / 1024L).coerceAtLeast(1L))
}

/** One list of Extras items. Each item is free or sold on its own. Videos can be saved for offline use. */
@Composable
internal fun ExtrasStoreScreen(
    hub: String,
    title: String,
    onBack: () -> Unit,
    onOpen: (ExtraItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var items by remember(hub) { mutableStateOf<List<ExtraItem>?>(null) }
    var loading by remember(hub) { mutableStateOf(true) }
    var reload by remember { mutableIntStateOf(0) }
    var buying by remember { mutableStateOf<ExtraItem?>(null) }
    var lessons by remember(hub) { mutableStateOf<Map<String, LectureLesson>>(emptyMap()) }
    var removing by remember { mutableStateOf<ExtraItem?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVideo = hub == "videos"
    val progressMap by LectureOfflineStore.progress.collectAsState()
    val failedSet by LectureOfflineStore.failed.collectAsState()
    val savedMap by LectureOfflineStore.saved.collectAsState()

    LaunchedEffect(hub, reload) {
        loading = true
        val fresh = fetchExtras(hub)
        if (isVideo) {
            LectureOfflineStore.refreshSaved(context)
            val catalog = (LectureRepository.listForScope(context, "extras") as? LectureListResult.Success)
                ?.items.orEmpty()
            lessons = catalog.associateBy { it.resourceId }
            // Offline: still show the videos already saved on this phone.
            items = fresh ?: catalog
                .filter { it.resourceId in LectureOfflineStore.saved.value }
                .map { ExtraItem(it.resourceId, it.title, it.sizeBytes, null, true) }
                .ifEmpty { null }
        } else {
            items = fresh
        }
        loading = false
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload += 1
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = WisdomInk)
                    }
                    Text(title, color = WisdomInk, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
            }
            val list = items
            if (list.isNullOrEmpty()) {
                item {
                    Text(
                        when {
                            loading -> "Loading\u2026"
                            list == null -> "Could not load. Sign in and check your connection."
                            else -> "Nothing here yet."
                        },
                        color = WisdomMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { reload += 1 }.padding(16.dp)
                    )
                }
            }
            items(list.orEmpty(), key = { it.id }) { row ->
                val shape = RoundedCornerShape(18.dp)
                val accent = if (row.owned) WisdomCyan else WisdomAccentAmber
                val lesson = if (isVideo && row.owned) lessons[row.id] else null
                val savedMeta = if (lesson != null) savedMap[row.id] else null
                val progress = if (lesson != null) progressMap[row.id] else null
                val outdated = lesson != null && savedMeta != null &&
                    LectureRepository.isLectureOutdated(savedMeta.updatedAt, lesson.updatedAt)
                val actionLabel = when {
                    !row.owned -> "Unlock"
                    outdated -> "Update"
                    isVideo -> "Watch"
                    else -> "Read"
                }
                val leadIcon = when {
                    !row.owned -> Icons.Filled.Lock
                    isVideo -> Icons.Filled.PlayArrow
                    else -> Icons.AutoMirrored.Filled.MenuBook
                }
                val price = row.price
                val priceText = when {
                    outdated -> "Update available"
                    savedMeta != null -> "Saved on phone"
                    price == null -> "Free"
                    row.owned -> "Owned"
                    else -> PackagePrices.format(price)
                }
                val onMain: () -> Unit = {
                    when {
                        !row.owned -> buying = row
                        outdated && lesson != null -> LectureOfflineStore.startDownload(context, lesson)
                        else -> onOpen(row)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp)
                        .clip(shape)
                        .background(WisdomGlassFill)
                        .border(1.dp, WisdomGlassBorder, shape)
                        .clickable { onMain() }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                leadIcon,
                                contentDescription = if (row.owned) "Open" else "Locked",
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                row.title,
                                color = WisdomInk,
                                fontSize = 16.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (row.description.isNotBlank()) {
                                Text(
                                    row.description,
                                    color = WisdomMuted,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val sizeText = extraSizeLabel(lesson?.sizeBytes ?: row.sizeBytes)
                        Text(
                            text = if (sizeText != null) "$priceText  \u00B7  $sizeText" else priceText,
                            color = if (outdated) WisdomAccentAmber else accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (lesson != null) {
                            if (progress == null && savedMeta != null) {
                                SavedMark(
                                    outdated = outdated,
                                    onUpdate = { LectureOfflineStore.startDownload(context, lesson) },
                                    onRemove = { removing = row }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (progress != null) LectureOfflineStore.cancel(row.id)
                                            else LectureOfflineStore.startDownload(context, lesson)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    DownloadGauge(
                                        state = when {
                                            progress != null -> DownloadState.DOWNLOADING
                                            row.id in failedSet -> DownloadState.FAILED
                                            else -> DownloadState.IDLE
                                        },
                                        progress = progress,
                                        size = 28.dp,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(actionLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    removing?.let { row ->
        AlertDialog(
            onDismissRequest = { removing = null },
            containerColor = WisdomPopupFill,
            title = { Text("Remove offline copy?", color = WisdomInk, fontWeight = FontWeight.Bold) },
            text = { Text("You can download it again anytime.", color = WisdomMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        removing = null
                        scope.launch { LectureOfflineStore.delete(context, row.id) }
                    }
                ) { Text("Remove", color = WisdomCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text("Cancel", color = WisdomMuted) }
            }
        )
    }

    val target = buying
    val targetPrice = target?.price
    if (target != null && targetPrice != null) {
        PaidPurchaseScreen(
            packageId = "item:" + target.id,
            price = targetPrice,
            onClose = { buying = null; reload += 1 },
            itemTitle = target.title
        )
    }
}
