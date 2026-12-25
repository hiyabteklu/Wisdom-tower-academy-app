package com.wisdomtower.academy.ui.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.ui.theme.MyApplicationTheme
import com.wisdomtower.academy.ui.theme.WisdomMuted

/**
 * Full-screen host for the ECE Virtual Lab inside the existing Wisdom Tower Academy app.
 *  - Edge-to-edge with transient immersive system bars (swipe to show).
 *  - Re-checks ECE ownership on entry and finishes immediately if not owned.
 *  - Preserves circuit state across rotation via [LabViewModel].
 */
class LabActivity : ComponentActivity() {
    private val labViewModel: LabViewModel by lazy {
        ViewModelProvider(this)[LabViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            MyApplicationTheme {
                val user by AuthStateManager.currentUser.collectAsState()
                var accessState by remember { mutableStateOf<Boolean?>(null) }
                var page by rememberSaveable { mutableStateOf("home") }

                LaunchedEffect(user) {
                    val allowed = ContentAccess.ownsAnyEce(user != null)
                    accessState = allowed
                    if (!allowed) finish()
                }

                when (accessState) {
                    true -> when (page) {
                        "more" -> LabScreen(
                            vm = labViewModel,
                            onExit = { page = "board" },
                            modifier = Modifier.fillMaxSize()
                        )
                        "board" -> LabCockpit(
                            vm = labViewModel,
                            onExit = {
                                labViewModel.pause()
                                page = "home"
                            },
                            onMore = { page = "more" },
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> LabHome(
                            vm = labViewModel,
                            onOpenBoard = { page = "board" },
                            onExit = { finish() }
                        )
                    }
                    false -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Package required", color = WisdomMuted, fontSize = 14.sp)
                    }
                    null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Opening lab...", color = WisdomMuted, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        labViewModel.pause()
        super.onPause()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
