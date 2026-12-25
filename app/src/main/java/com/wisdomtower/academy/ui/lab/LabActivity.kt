package com.wisdomtower.academy.ui.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wisdomtower.academy.data.auth.AcademicLevels
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.PackagePrices
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.ui.study.PaidPurchaseScreen
import com.wisdomtower.academy.ui.study.rememberPaidOfferForScope
import com.wisdomtower.academy.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

private const val LAB_EDIT_LOCKED_MESSAGE =
    "Enroll in any ECE package (Year 1-5) to build and edit circuits."

/**
 * Full-screen host for the Virtual Lab inside Wisdom Tower Academy.
 * Opens directly on the live Board ([LabCockpit]) for every user (including signed-out users).
 * Editing requires any ECE package (Year 1-5, either semester) via [ContentAccess.ownsAnyEce].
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
                val profile by AuthStateManager.currentProfile.collectAsState()
                val circuit by labViewModel.circuit.collectAsState()
                val editLocked by labViewModel.editLocked.collectAsState()
                val scope = rememberCoroutineScope()
                val lifecycleOwner = LocalLifecycleOwner.current

                var page by rememberSaveable { mutableStateOf("board") }
                var homeTab by rememberSaveable { mutableStateOf(2) }
                var manualComponentType by rememberSaveable { mutableStateOf<String?>(null) }
                var manualInstrumentId by rememberSaveable { mutableStateOf<String?>(null) }
                var purchaseScope by remember { mutableStateOf<String?>(null) }

                val eceYear = remember(profile?.educationLevel) {
                    AcademicLevels.eceYearOf(profile?.educationLevel)
                }
                val eceOfferScope = remember(eceYear) {
                    when (eceYear) {
                        3 -> "ece/sem-1"
                        1, 2, 4, 5 -> "ece/y${eceYear}-sem-1"
                        else -> null
                    }
                }
                val eceOffer = rememberPaidOfferForScope(eceOfferScope)

                LaunchedEffect(Unit) {
                    PackagePrices.refresh()
                }

                // Check edit access immediately when user changes or after returning from checkout.
                LaunchedEffect(user, purchaseScope) {
                    labViewModel.setCanEdit(ContentAccess.ownsAnyEce(user != null))
                }

                DisposableEffect(lifecycleOwner, user) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            scope.launch {
                                labViewModel.setCanEdit(ContentAccess.ownsAnyEce(AuthStateManager.currentUser.value != null))
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                fun tryExample(exId: String) {
                    val ex = LabExperiments.byId(exId)
                    if (ex != null) {
                        labViewModel.loadCircuit(ex.build(), null, ex)
                        page = "board"
                    }
                }

                when (page) {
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
                    "home" -> LabHome(
                        vm = labViewModel,
                        onOpenBoard = { page = "board" },
                        onExit = { page = "board" },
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
                    else -> LabCockpit(
                        vm = labViewModel,
                        onExit = {
                            labViewModel.pause()
                            finish()
                        },
                        onOpenLibrary = {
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
                }

                if (editLocked) {
                    val offerScope = eceOfferScope
                    val offer = eceOffer
                    AlertDialog(
                        onDismissRequest = { labViewModel.consumeEditLocked() },
                        title = { Text("Editing locked") },
                        text = { Text(LAB_EDIT_LOCKED_MESSAGE) },
                        confirmButton = {
                            if (offerScope != null && offer != null) {
                                TextButton(onClick = {
                                    labViewModel.consumeEditLocked()
                                    purchaseScope = offerScope
                                }) {
                                    Text("Enroll")
                                }
                            } else {
                                TextButton(onClick = { labViewModel.consumeEditLocked() }) {
                                    Text("Close")
                                }
                            }
                        },
                        dismissButton = if (offerScope != null && offer != null) {
                            {
                                TextButton(onClick = { labViewModel.consumeEditLocked() }) {
                                    Text("Close")
                                }
                            }
                        } else {
                            null
                        }
                    )
                }

                val activeOfferScope = purchaseScope
                if (activeOfferScope != null) {
                    val offer = rememberPaidOfferForScope(activeOfferScope)
                    if (offer != null) {
                        PaidPurchaseScreen(
                            packageId = offer.packageId,
                            price = offer.price,
                            onClose = { purchaseScope = null }
                        )
                    } else {
                        LaunchedEffect(activeOfferScope) {
                            purchaseScope = null
                        }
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
