package com.wisdomtower.academy.ui.packages

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.provider.Settings
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wisdomtower.academy.BuildConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

private const val BANNER_ENGINE = 1
private const val PREFS = "wt_code_banner"

private val bannerHttp = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .build()

/** The published script, "" when switched off or unusable, null when the server could not be reached. */
private suspend fun fetchBanner(): String? = withContext(Dispatchers.IO) {
    runCatching {
        val key = BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim()
        val request = Request.Builder()
            .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') +
                "/rest/v1/home_banner?id=eq.1&select=script,enabled,min_engine")
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $key")
            .build()
        bannerHttp.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val row = JSONArray(response.body?.string().orEmpty()).optJSONObject(0)
            if (row == null || !row.optBoolean("enabled") || row.optInt("min_engine", 1) > BANNER_ENGINE) ""
            else row.optJSONObject("script")?.toString().orEmpty()
        }
    }.getOrNull()
}

/** Lets taps fall through to the card underneath. */
private class BannerWebView(context: Context) : WebView(context) {
    var ready = false
    var shown: String? = null

    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false

    fun play(script: String) {
        if (!ready || script == shown) return
        shown = script
        val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        evaluateJavascript("window.wtBanner(${JSONObject.quote(script)},$still)", null)
    }
}

/**
 * Silent script-driven banner drawn over the normal banner picture. Draws nothing until a script exists,
 * so the picture stays the fallback. The saved script plays at once; a newer one is fetched behind it.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodeBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var script by remember { mutableStateOf(prefs.getString("script", "").orEmpty()) }
    var view by remember { mutableStateOf<BannerWebView?>(null) }

    LaunchedEffect(Unit) {
        val fresh = fetchBanner() ?: return@LaunchedEffect
        prefs.edit().putString("script", fresh).apply()
        script = fresh
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, view) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) view?.onPause()
            if (event == Lifecycle.Event.ON_RESUME) view?.onResume()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    if (script.isBlank()) return
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BannerWebView(ctx).apply {
                // Without this the WebView's page has zero height and nothing is drawn.
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(web: WebView, url: String) {
                        ready = true
                        play(script)
                    }
                }
                loadUrl("file:///android_asset/banner/banner.html")
                view = this
            }
        },
        update = { it.play(script) },
        onRelease = { it.destroy() }
    )
}

/** Admin preview: plays an unpublished script with the same engine students see. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun CodeBannerPreview(script: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BannerWebView(ctx).apply {
                // Without this the WebView's page has zero height and nothing is drawn.
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(web: WebView, url: String) {
                        ready = true
                        play(script)
                    }
                }
                loadUrl("file:///android_asset/banner/banner.html")
            }
        },
        onRelease = { it.destroy() }
    )
}
