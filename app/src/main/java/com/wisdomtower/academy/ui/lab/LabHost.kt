package com.wisdomtower.academy.ui.lab

import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wisdomtower.academy.data.auth.AcademicLevels
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.PackagePrices
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.ui.study.PaidPurchaseScreen
import com.wisdomtower.academy.ui.study.rememberPaidOfferForScope
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlinx.coroutines.launch

private const val LAB_EDIT_LOCKED_MESSAGE =
    "Enroll in any ECE package (Year 1-5) to build and edit circuits."

/**
 * The Virtual Lab as one screen: the board stays on screen and the library and
 * manuals slide up over it as drawers. Only the bench scope is full screen.
 */
@Composable
fun LabHost(
    vm: LabViewModel,
    activity: ComponentActivity,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val user by AuthStateManager.currentUser.collectAsState()
    val profile by AuthStateManager.currentProfile.collectAsState()
    val circuit by vm.circuit.collectAsState()
    val editLocked by vm.editLocked.collectAsState()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var page by rememberSaveable { mutableStateOf("board") }
    var prevPage by rememberSaveable { mutableStateOf("board") }
    var drawerPage by rememberSaveable { mutableStateOf("home") }
    var homeTab by rememberSaveable { mutableIntStateOf(2) }
    var docKind by rememberSaveable { mutableStateOf<String?>(null) }
    var docKey by rememberSaveable { mutableStateOf<String?>(null) }
    var purchaseScope by remember { mutableStateOf<String?>(null) }
    var showGames by rememberSaveable { mutableStateOf(false) }

    val isBenchScope = page == "bench_scope"
    LaunchedEffect(isBenchScope) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (isBenchScope) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(activity) {
        onDispose {
            vm.pause()
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())
        }
    }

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
    LaunchedEffect(user, purchaseScope) {
        vm.setCanEdit(ContentAccess.ownsAnyEce(user != null))
    }
    DisposableEffect(lifecycleOwner, user) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> scope.launch {
                    vm.setCanEdit(
                        ContentAccess.ownsAnyEce(AuthStateManager.currentUser.value != null)
                    )
                }
                Lifecycle.Event.ON_PAUSE -> vm.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openDoc(kind: String, key: String) {
        prevPage = page
        docKind = kind
        docKey = key
        drawerPage = "doc"
        page = "doc"
    }

    fun closeDoc() {
        page = if (prevPage == "home") "home" else "board"
        if (page == "home") drawerPage = "home"
    }

    fun tryExample(exId: String) {
        val example = LabExperiments.byId(exId)
        if (example != null) {
            vm.loadCircuit(example.build(), null, example)
            page = "board"
        }
    }

    BackHandler(enabled = true) {
        when {
            purchaseScope != null -> purchaseScope = null
            page == "bench_scope" -> page = "board"
            page == "doc" -> closeDoc()
            page == "home" -> page = "board"
            else -> {
                vm.pause()
                onExit()
            }
        }
    }

    Box(modifier = modifier) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        if (isBenchScope) {
            LabBenchScopeScreen(
                vm = vm,
                onExit = { page = "board" },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            com.wisdomtower.academy.ui.lab3.LabScreenSwitch(
                vm = vm,
                onExit = {
                    vm.pause()
                    onExit()
                },
                onOpenPartDoc = { partType -> openDoc("part", partType) },
                onOpenInstrumentDoc = { instId -> openDoc("instrument", instId) },
                onOpenExampleDoc = { example -> openDoc("example", example.id) },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isBenchScope && !showGames) {
            androidx.compose.material3.FilledTonalButton(
                onClick = {
                    vm.pause()
                    showGames = true
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) { Text("Games") }
        }
        if (showGames) {
            com.wisdomtower.academy.ui.labgames.LabGamesScreen(onBack = { showGames = false })
        }

        val drawerOpen = page == "home" || page == "doc"

        AnimatedVisibility(visible = drawerOpen, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .pointerInput(Unit) { detectTapGestures { page = "board" } }
            )
        }

        AnimatedVisibility(
            visible = drawerOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(WisdomPopupFill)
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                if (drawerPage == "doc") {
                    val kind = docKind
                    val key = docKey
                    val request = when {
                        kind == "part" && key != null ->
                            LabManualCatalog.component(key)?.let { LabDocRequest.Part(it) }
                        kind == "instrument" && key != null ->
                            LabManualCatalog.instrument(key)?.let { LabDocRequest.Instrument(it) }
                        kind == "example" && key != null ->
                            LabExperiments.byId(key)?.let { LabDocRequest.Example(it) }
                        else -> null
                    }
                    if (request != null) {
                        LabDocScreen(
                            request = request,
                            iecSymbols = circuit.settings.iecSymbols,
                            onTryExample = ::tryExample,
                            onBack = { closeDoc() }
                        )
                    }
                } else {
                    LabHome(
                        vm = vm,
                        onOpenBoard = { page = "board" },
                        onExit = { page = "board" },
                        initialTab = homeTab,
                        onOpenComponentManual = { entry -> openDoc("part", entry.partType) },
                        onOpenInstrumentManual = { instrument -> openDoc("instrument", instrument.id) },
                        onOpenExampleDoc = { example -> openDoc("example", example.id) }
                    )
                }
            }
        }

        if (editLocked) {
            val offerScope = eceOfferScope
            val offer = eceOffer
            AlertDialog(
                onDismissRequest = { vm.consumeEditLocked() },
                title = { Text("Editing locked", color = LabColors.title) },
                text = { Text(LAB_EDIT_LOCKED_MESSAGE, color = LabColors.body) },
                confirmButton = {
                    if (offerScope != null && offer != null) {
                        TextButton(onClick = {
                            vm.consumeEditLocked()
                            purchaseScope = offerScope
                        }) {
                            Text("Enroll", color = LabColors.gold)
                        }
                    } else {
                        TextButton(onClick = { vm.consumeEditLocked() }) {
                            Text("Close", color = LabColors.blue)
                        }
                    }
                },
                dismissButton = if (offerScope != null && offer != null) {
                    {
                        TextButton(onClick = { vm.consumeEditLocked() }) {
                            Text("Close", color = LabColors.secondary)
                        }
                    }
                } else null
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
