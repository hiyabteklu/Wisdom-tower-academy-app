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
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.ui.theme.MyApplicationTheme
import com.wisdomtower.academy.ui.theme.WisdomMuted

/**
 * Full-screen host for the ECE Virtual Lab inside the existing Wisdom Tower Academy app.
 * Routes cleanly between Home (manuals, saved circuits, 18 examples), Board (LabCockpit),
 * full offline Manual pages, and More (LabScreen export/files).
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
                val circuit by labViewModel.circuit.collectAsState()
                var accessState by remember { mutableStateOf<Boolean?>(null) }
                var page by rememberSaveable { mutableStateOf("home") }
                var homeTab by rememberSaveable { mutableStateOf(2) }
                var manualComponentType by rememberSaveable { mutableStateOf<String?>(null) }
                var manualInstrumentId by rememberSaveable { mutableStateOf<String?>(null) }

                LaunchedEffect(user) {
                    val allowed = ContentAccess.ownsAnyEce(user != null)
                    accessState = allowed
                    if (!allowed) finish()
                }

                fun tryExample(exId: String) {
                    val ex = LabExperiments.byId(exId)
                    if (ex != null) {
                        labViewModel.loadCircuit(ex.build(), null, ex)
                        page = "board"
                    }
                }

                when (accessState) {
                    true -> when (page) {
                        "more" -> LabScreen(
                            vm = labViewModel,
                            onExit = { page = "board" },
                            modifier = Modifier.fillMaxSize()
                        )
                        "manual_comp" -> {
                            val entry = manualComponentType?.let { LabManualCatalog.component(it) }
                            if (entry != null) {
                                LabComponentManualScreen(
                                    entry = entry,
                                    iecSymbols = circuit.settings.iecSymbols,
                                    onTryExample = { tryExample(it) },
                                    onBack = { page = "home" }
                                )
                            } else {
                                page = "home"
                            }
                        }
                        "manual_inst" -> {
                            val inst = manualInstrumentId?.let { LabManualCatalog.instrument(it) }
                            if (inst != null) {
                                LabInstrumentManualScreen(
                                    manual = inst,
                                    onTryExample = { tryExample(it) },
                                    onBack = { page = "home" }
                                )
                            } else {
                                page = "home"
                            }
                        }
                        "board" -> LabCockpit(
                            vm = labViewModel,
                            onExit = {
                                labViewModel.pause()
                                page = "home"
                            },
                            onMore = { page = "more" },
                            onOpenManuals = {
                                labViewModel.pause()
                                homeTab = 1
                                page = "home"
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> LabHome(
                            vm = labViewModel,
                            onOpenBoard = { page = "board" },
                            onExit = { finish() },
                            initialTab = homeTab,
                            onOpenComponentManual = { entry ->
                                manualComponentType = entry.partType
                                manualInstrumentId = null
                                page = "manual_comp"
                            },
                            onOpenInstrumentManual = { inst ->
                                manualInstrumentId = inst.id
                                manualComponentType = null
                                page = "manual_inst"
                            }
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
