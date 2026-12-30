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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.PackagePrices
import com.wisdomtower.academy.ui.study.PaidPurchaseScreen
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.Dispatchers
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

/** One list of Extras items. Each item is free or sold on its own. */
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

    LaunchedEffect(hub, reload) {
        loading = true
        items = fetchExtras(hub)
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
                val isVideo = hub == "videos"
                val actionLabel = when {
                    !row.owned -> "Unlock"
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
                    price == null -> "Free"
                    row.owned -> "Owned"
                    else -> PackagePrices.format(price)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp)
                        .clip(shape)
                        .background(WisdomGlassFill)
                        .border(1.dp, WisdomGlassBorder, shape)
                        .clickable { if (row.owned) onOpen(row) else buying = row }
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
                        val sizeText = extraSizeLabel(row.sizeBytes)
                        Text(
                            text = if (sizeText != null) "$priceText  \u00B7  $sizeText" else priceText,
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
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
