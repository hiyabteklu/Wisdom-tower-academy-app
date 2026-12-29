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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
    val owned: Boolean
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
                        owned = it.optBoolean("owned")
                    )
                }
        }
    }.getOrNull()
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                val shape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(WisdomGlassFill)
                        .border(1.dp, WisdomGlassBorder, shape)
                        .clickable { if (row.owned) onOpen(row) else buying = row }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        if (row.owned) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                        contentDescription = if (row.owned) "Open" else "Locked",
                        tint = if (row.owned) WisdomCyan else WisdomAccentAmber
                    )
                    Text(row.title, color = WisdomInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    val price = row.price
                    Text(
                        when {
                            price == null -> "Free"
                            row.owned -> "Owned"
                            else -> PackagePrices.format(price)
                        },
                        color = if (row.owned) WisdomCyan else WisdomAccentAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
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
