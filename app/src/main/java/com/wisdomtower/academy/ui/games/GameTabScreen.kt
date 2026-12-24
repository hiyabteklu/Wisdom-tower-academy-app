package com.wisdomtower.academy.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.wisdomtower.academy.data.auth.AcademicLevels
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.HubGate
import com.wisdomtower.academy.data.content.PackagePrices
import com.wisdomtower.academy.data.games.GameAccess
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.ui.lab.LabActivity
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSetData
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.GameSetsResult
import com.wisdomtower.academy.ui.games.defense.WisdomDefenseScreen
import com.wisdomtower.academy.ui.games.match.MatchScreen
import com.wisdomtower.academy.ui.packages.NativePackage
import com.wisdomtower.academy.ui.study.PaidPurchaseScreen
import com.wisdomtower.academy.ui.study.rememberPaidOfferForScope
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.launch

/**
 * Game tab root (docs/GAMES_HUB_PLAN.md switchover).
 * Hosts [GameHubScreen]; Match and Wisdom Defense load sets and open their screens.
 *
 * 2026-10-22: the course list is now only the student's own packages (same rule as the My Learning tab,
 * see [enrolledGamePackages]), read from the signed-in profile, instead of the whole catalog.
 *
 * 2026-10-22 (slices G2, G3): both games go Play > [LevelPickerScreen] > game. The last level is remembered per game.
 *
 * 2026-10-22 (slices R2, R3 part 1): the subject path of the chapter being played ([gameScope]) goes to both game screens
 * so a finished game is saved (GameResultsRepository), the level picker shows the best result kept on this phone, and
 * results waiting from an offline game are sent when this tab opens.
 *
 * 2026-11-09 (docs/PLAN_2026-11-09_GAMES_OWNERSHIP.md, step A): package ownership. Right before a set is loaded the
 * chapter is checked with [GameAccess.gate] (same lock rows and ownership answer as the learning hubs). A chapter that
 * is not open shows "Package required" or "Coming soon" here and nothing is loaded. The hub list also shows the label
 * on the card and calls onLocked for a tap, so this check is the authoritative one and the list is only display.
 *
 * 2026-11-28 (A1, docs/PLAN_2026-11-28_SIGNUP_AND_GAMES_NAV.md): a student whose academic level has no games yet
 * (Exit Exam, COC, GAT, EUEE, UAT, Other, see [AcademicLevels.hasGames]) sees a "Coming soon" message instead of the hub.
 *
 * 2026-12-02 (owner): a locked game chapter (Package required) opens the SAME native purchase screen as the learning
 * hubs ([PaidPurchaseScreen]) for the package of that chapter's course ([purchaseScope]). Coming soon, the Play build
 * and a package without a dashboard price keep the old text message. NOT compiled, NOT tested on a device.
 */
@Composable
fun GameTabScreen(
    packageList: List<NativePackage>,
    onSelectPackage: (NativePackage) -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_PARAMETER")
    val unusedSelect = onSelectPackage

    val profile by AuthStateManager.currentProfile.collectAsState()
    val currentUser by AuthStateManager.currentUser.collectAsState()
    val signedIn = currentUser != null
    val enrolledPackages = remember(packageList, profile?.educationLevel) {
        enrolledGamePackages(profile?.educationLevel, packageList)
    }
    val comingSoon = !AcademicLevels.hasGames(profile?.educationLevel)
    val eceYearForOffer = remember(enrolledPackages) {
        val re = Regex("^ece-y([1-5])-sem-[12]$")
        enrolledPackages.firstNotNullOfOrNull { re.find(it.id)?.groupValues?.get(1)?.toIntOrNull() }
    }
    val labOfferScope = remember(eceYearForOffer) {
        when (eceYearForOffer) {
            3 -> "ece/sem-1"
            1, 2, 4, 5 -> "ece/y${eceYearForOffer}-sem-1"
            else -> null
        }
    }

    var pendingMatch by remember { mutableStateOf<GameSetData?>(null) }
    var activeMatch by remember { mutableStateOf<GameSetData?>(null) }
    var matchLevel by remember { mutableStateOf(GameLevel.MEDIUM) }
    var pendingDefense by remember { mutableStateOf<GameSetData?>(null) }
    var activeDefense by remember { mutableStateOf<GameSetData?>(null) }
    var defenseLevel by remember { mutableStateOf(GameLevel.MEDIUM) }
    // Subject path of the chapter being played (the same path the set was loaded with).
    var gameScope by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Subject path of a locked chapter or Virtual Lab the student tapped: shows the purchase screen of its package.
    var purchaseScope by remember { mutableStateOf<String?>(null) }
    var labAllowed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { GameLaunch.kind = null }
    // Send results that were waiting from an offline game (does nothing when signed out or nothing waits).
    LaunchedEffect(Unit) { GameResultsRepository.flushPending(context) }
    // Dashboard prices, needed by the purchase screen.
    LaunchedEffect(Unit) { PackagePrices.refresh() }
    // Re-check ECE Virtual Lab ownership whenever sign-in changes or a purchase dialog closes.
    LaunchedEffect(signedIn, purchaseScope) {
        labAllowed = ContentAccess.ownsAnyEce(signedIn)
    }

    BackHandler(
        enabled = pendingMatch != null || activeMatch != null ||
            pendingDefense != null || activeDefense != null || error != null
    ) {
        pendingMatch = null
        activeMatch = null
        pendingDefense = null
        activeDefense = null
        error = null
        loading = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            activeMatch != null -> {
                MatchScreen(
                    set = activeMatch!!,
                    onExit = { activeMatch = null },
                    modifier = Modifier.fillMaxSize(),
                    level = matchLevel,
                    scopePath = gameScope
                )
            }
            activeDefense != null -> {
                WisdomDefenseScreen(
                    set = activeDefense!!,
                    onExit = { activeDefense = null },
                    modifier = Modifier.fillMaxSize(),
                    level = defenseLevel,
                    scopePath = gameScope
                )
            }
            pendingMatch != null -> {
                val pending = pendingMatch!!
                val initialLevel = remember(pending) {
                    GameLevelPrefs.last(context, GameSetsRepository.GAME_MATCH)
                }
                LevelPickerScreen(
                    gameTitle = "Match",
                    initial = initialLevel,
                    describe = { matchLevelLine(it) },
                    onPick = { picked ->
                        GameLevelPrefs.save(context, GameSetsRepository.GAME_MATCH, picked)
                        matchLevel = picked
                        activeMatch = pending
                        pendingMatch = null
                    },
                    onBack = { pendingMatch = null },
                    modifier = Modifier.fillMaxSize(),
                    bestFor = { lvl ->
                        GameResultsRepository.localBest(
                            context, GameSetsRepository.GAME_MATCH, gameScope, pending.chapter, lvl
                        )
                    }
                )
            }
            pendingDefense != null -> {
                val pending = pendingDefense!!
                val initialLevel = remember(pending) {
                    GameLevelPrefs.last(context, GameSetsRepository.GAME_DEFENSE)
                }
                LevelPickerScreen(
                    gameTitle = "Wisdom Defense",
                    initial = initialLevel,
                    describe = { defenseLevelLine(it) },
                    onPick = { picked ->
                        GameLevelPrefs.save(context, GameSetsRepository.GAME_DEFENSE, picked)
                        defenseLevel = picked
                        activeDefense = pending
                        pendingDefense = null
                    },
                    onBack = { pendingDefense = null },
                    modifier = Modifier.fillMaxSize(),
                    bestFor = { lvl ->
                        GameResultsRepository.localBest(
                            context, GameSetsRepository.GAME_DEFENSE, gameScope, pending.chapter, lvl
                        )
                    }
                )
            }
            loading -> {
                AtmosphereBackground(modifier = Modifier.fillMaxSize())
                CircularProgressIndicator(
                    color = WisdomCyan,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            error != null -> {
                AtmosphereBackground(modifier = Modifier.fillMaxSize())
                Text(
                    text = error ?: "",
                    color = WisdomMuted,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }
            comingSoon -> {
                AtmosphereBackground(modifier = Modifier.fillMaxSize())
                Text(
                    text = "Games are coming soon for your level.",
                    color = WisdomMuted,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }
            else -> {
                GameHubScreen(
                    packageList = enrolledPackages,
                    modifier = Modifier.fillMaxSize(),
                    labLocked = !labAllowed,
                    onOpenLab = {
                        scope.launch {
                            val allowed = ContentAccess.ownsAnyEce(AuthStateManager.currentUser.value != null)
                            labAllowed = allowed
                            if (allowed) {
                                context.startActivity(Intent(context, LabActivity::class.java))
                            } else if (labOfferScope != null) {
                                purchaseScope = labOfferScope
                            } else {
                                error = GameAccess.message(HubGate.PackageRequired)
                            }
                        }
                    },
                    onLocked = { gate, lockedScope ->
                        if (gate == HubGate.PackageRequired) purchaseScope = lockedScope
                        else error = GameAccess.message(gate)
                    },
                    onPlay = { game, scopePath, chapter ->
                        if (game != GameSetsRepository.GAME_MATCH && game != GameSetsRepository.GAME_DEFENSE) {
                            error = "Unknown game."
                            return@GameHubScreen
                        }
                        loading = true
                        error = null
                        gameScope = scopePath
                        scope.launch {
                            // Authoritative ownership check: nothing is loaded for a chapter that is not open.
                            val gate = GameAccess.gate(scopePath, chapter)
                            if (gate != HubGate.Open) {
                                if (gate == HubGate.PackageRequired) purchaseScope = scopePath
                                else error = GameAccess.message(gate)
                                loading = false
                                return@launch
                            }
                            when (val result = GameSetsRepository.loadSet(
                                context, scopePath, chapter, game
                            )) {
                                is GameSetsResult.Success -> {
                                    val set = result.value
                                    when (game) {
                                        GameSetsRepository.GAME_MATCH -> {
                                            if (set == null || set.matchPairs.isEmpty()) {
                                                error = "No Match set for this chapter yet."
                                            } else {
                                                pendingMatch = set
                                            }
                                        }
                                        GameSetsRepository.GAME_DEFENSE -> {
                                            if (set == null || set.defenseItems.isEmpty()) {
                                                error = "No Defense set for this chapter yet."
                                            } else {
                                                pendingDefense = set
                                            }
                                        }
                                    }
                                    loading = false
                                }
                                is GameSetsResult.Failure -> {
                                    error = result.message
                                    loading = false
                                }
                            }
                        }
                    }
                )
            }
        }

        // The purchase screen of the package that owns the locked chapter (same screen as the learning hubs).
        val offerScope = purchaseScope
        if (offerScope != null) {
            val offer = rememberPaidOfferForScope(offerScope)
            if (offer != null) {
                PaidPurchaseScreen(
                    packageId = offer.packageId,
                    price = offer.price,
                    onClose = { purchaseScope = null }
                )
            } else {
                // Play build or no dashboard price: keep the old text message.
                LaunchedEffect(offerScope) {
                    error = GameAccess.message(HubGate.PackageRequired)
                    purchaseScope = null
                }
            }
        }
    }
}

object GameLaunch {
    var kind by mutableStateOf<String?>(null)
}
