package com.wisdomtower.academy.ui.games.defense

import android.annotation.SuppressLint
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameResultInput
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSaveOutcome
import com.wisdomtower.academy.data.games.GameSetData
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.WisdomDefenseTuning
import com.wisdomtower.academy.ui.games.common.GameAudio
import com.wisdomtower.academy.ui.games.common.GameFullScreenEffect
import com.wisdomtower.academy.ui.games.common.GameTheme
import org.json.JSONArray
import org.json.JSONObject

private data class SkyResult(val won: Boolean, val killed: Int, val hearts: Int, val bestCombo: Int)

private class SkyBridge(
    private val web: WebView,
    private val payload: String,
    private val onOver: (SkyResult) -> Unit,
    private val onExit: () -> Unit
) {
    @JavascriptInterface
    fun data(): String = payload

    /** Base64 of one bundled aircraft model, for the background flyers. */
    @JavascriptInterface
    fun glb(name: String): String = runCatching {
        val bytes = web.context.assets.open("question_games/war/$name.glb").use { it.readBytes() }
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }.getOrDefault("")

    @JavascriptInterface
    fun sfx(name: String) {
        web.post {
            GameAudio.play(if (name == "hit") GameAudio.Sfx.Hit else GameAudio.Sfx.HeartLost)
        }
    }

    /** The finished scene is on screen: fade it in. */
    @JavascriptInterface
    fun ready() {
        web.post { web.animate().alpha(1f).setDuration(350L) }
    }

    @JavascriptInterface
    fun over(won: Boolean, killed: Int, hearts: Int, bestCombo: Int) {
        web.post { onOver(SkyResult(won, killed, hearts, bestCombo)) }
    }

    @JavascriptInterface
    fun exit() {
        web.post { onExit() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WisdomDefenseScreen(
    set: GameSetData,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    level: GameLevel = GameLevel.MEDIUM,
    scopePath: String = ""
) {
    GameFullScreenEffect()
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    var currentLevel by remember(level) { mutableStateOf(level) }
    val tuning = remember(currentLevel) { WisdomDefenseTuning.forLevel(currentLevel) }
    val items = remember(set.id) { set.defenseItems.filter { it.choices.size == 4 && it.correct in 0..3 } }
    val reduceMotion = remember { GameTheme.reduceMotion(context) }
    var result by remember(set.id, attempt, currentLevel) { mutableStateOf<SkyResult?>(null) }
    var saveOutcome by remember(set.id, attempt, currentLevel) { mutableStateOf<GameSaveOutcome?>(null) }
    val canSave = scopePath.isNotBlank()

    LaunchedEffect(Unit) { GameAudio.init(context) }
    DisposableEffect(Unit) { onDispose { GameAudio.release() } }
    BackHandler(onBack = onExit)

    fun scoreOf(r: SkyResult): Int {
        val base = r.killed * 100 + (r.bestCombo - 1).coerceAtLeast(0) * 25 + (if (r.won) r.hearts * 50 else 0)
        return (base * tuning.scoreMultiplier).toInt().coerceIn(0, 100000)
    }

    LaunchedEffect(result) {
        val r = result ?: return@LaunchedEffect
        GameAudio.play(if (r.won) GameAudio.Sfx.Victory else GameAudio.Sfx.Defeat)
        if (canSave) {
            saveOutcome = GameResultsRepository.save(
                context,
                GameResultInput(
                    game = GameSetsRepository.GAME_DEFENSE,
                    scopePath = scopePath,
                    chapter = set.chapter,
                    level = currentLevel,
                    stars = if (r.won) r.hearts.coerceIn(1, 3) else 0,
                    score = scoreOf(r),
                    won = r.won
                )
            )
        }
    }

    Box(modifier.fillMaxSize().background(Color(0xFF0D1B33))) {
        val r = result
        if (items.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No questions in this set", color = Color.White, fontSize = 18.sp)
                Text("EXIT", color = Color.Cyan, fontSize = 18.sp, modifier = Modifier.clickable(onClick = onExit).padding(16.dp))
            }
        } else if (r != null) {
            val nextLevel = if (r.won) GameLevel.values().getOrNull(currentLevel.ordinal + 1) else null
            val goNext: (() -> Unit)? = if (nextLevel != null) {
                {
                    GameLevelPrefs.save(context, GameSetsRepository.GAME_DEFENSE, nextLevel)
                    currentLevel = nextLevel
                    attempt++
                }
            } else null
            DefenseResult(
                won = r.won,
                killed = r.killed,
                total = items.size,
                heartsLeft = if (r.won) r.hearts else 0,
                maxHearts = tuning.hearts,
                reduceMotion = reduceMotion,
                onRetry = { attempt++ },
                onDone = onExit,
                levelLabel = currentLevel.label,
                showSave = canSave,
                saveOutcome = saveOutcome,
                score = scoreOf(r),
                scoreMultiplier = tuning.scoreMultiplier,
                nextLevelLabel = nextLevel?.label,
                onNextLevel = goNext
            )
        } else {
            key(set.id, attempt, currentLevel) {
                val payload = remember {
                    val list = JSONArray()
                    items.forEach {
                        list.put(
                            JSONObject()
                                .put("q", it.question)
                                .put("c", JSONArray(it.choices))
                                .put("k", it.correct)
                        )
                    }
                    JSONObject()
                        .put("items", list)
                        .put("hearts", tuning.hearts)
                        .put("speed", tuning.speedScale.toDouble().coerceIn(0.6, 1.6))
                        .put("passes", when (currentLevel.ordinal) { 0 -> 99; 1 -> 2; else -> 1 })
                        .toString()
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().displayCutoutPadding(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            // keeps the mute choice, and lets the music start on its own
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            setBackgroundColor(android.graphics.Color.rgb(13, 27, 51))
                            // stays invisible until the finished scene has drawn, so the old scene never flashes
                            alpha = 0f
                            addJavascriptInterface(SkyBridge(this, payload, { result = it }, onExit), "Android")
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView, url: String?) {
                                    view.evaluateJavascript(
                                        "(function(){var s=document.createElement('script');s.src='sky_fx.js';s.onload=s.onerror=function(){setTimeout(function(){Android.ready()},250)};document.body.appendChild(s)})()",
                                        null
                                    )
                                }
                            }
                            loadUrl("file:///android_asset/games/sky_recall.html")
                            // safety net: never leave the screen hidden
                            postDelayed({ animate().alpha(1f).setDuration(350L) }, 4000L)
                        }
                    },
                    onRelease = { it.destroy() }
                )
            }
        }
    }
}
