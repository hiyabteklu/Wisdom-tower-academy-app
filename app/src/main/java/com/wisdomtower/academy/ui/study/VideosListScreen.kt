package com.wisdomtower.academy.ui.study

import com.wisdomtower.academy.ui.theme.wisdomSwitchColors
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.BookFileStore
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.CourseLocks
import com.wisdomtower.academy.data.content.HubGate
import com.wisdomtower.academy.data.content.LectureLesson
import com.wisdomtower.academy.data.content.LectureListResult
import com.wisdomtower.academy.data.content.LectureOfflineStore
import com.wisdomtower.academy.data.content.LectureRepository
import com.wisdomtower.academy.data.content.SavedLectureMeta
import com.wisdomtower.academy.data.sync.RefreshCoordinator
import com.wisdomtower.academy.ui.study.voice.LectureMusic
import com.wisdomtower.academy.ui.study.voice.VoiceDialog
import com.wisdomtower.academy.ui.study.voice.VoiceSheet
import com.wisdomtower.academy.ui.study.voice.VoiceStore
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomEmptyState
import com.wisdomtower.academy.ui.theme.WisdomErrorState
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomMessageCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import com.wisdomtower.academy.ui.theme.WisdomSkeletonBox
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Videos hub list for one course: shows published scripted animated lessons from `public.list_lectures()`,
 * enforces paid-package locks using the existing `"books"` hub locks, supports search, offline downloads
 * with [DownloadGauge] (size first, real progress, cancel, retry, delete, outdated badge), and houses
 * Videos settings (voice model download, voice selection, and background music).
 */
@Composable
fun VideosListScreen(
    scopePath: String,
    courseTitle: String,
    locks: CourseLocks?,
    onBack: () -> Unit,
    onPlayLesson: (LectureLesson) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loggedIn by AuthStateManager.isLoggedIn.collectAsState()

    var result by remember(scopePath) { mutableStateOf<LectureListResult?>(null) }
    var reload by remember { mutableStateOf(0) }
    var updating by remember(scopePath) { mutableStateOf(false) }
    var pullRefreshing by remember { mutableStateOf(false) }
    var offlineNotice by remember(scopePath) { mutableStateOf(false) }
    var searchQuery by remember(scopePath) { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf<LectureLesson?>(null) }
    var lockedPopup by remember { mutableStateOf<Pair<HubGate, String>?>(null) }

    val progressMap by LectureOfflineStore.progress.collectAsState()
    val failedSet by LectureOfflineStore.failed.collectAsState()
    val savedMap by LectureOfflineStore.saved.collectAsState()

    fun lockOf(lesson: LectureLesson): HubGate? =
        locks?.itemGate("books", lesson.chapter, lesson.resourceId)?.takeIf { it != HubGate.Open }

    LaunchedEffect(Unit) {
        VoiceStore.init(context)
        LectureOfflineStore.refreshSaved(context)
    }

    LaunchedEffect(scopePath, loggedIn, reload) {
        if (!loggedIn) {
            pullRefreshing = false
            return@LaunchedEffect
        }
        val savedList = LectureRepository.listSavedForScope(context, scopePath)
        if (savedList != null && result !is LectureListResult.Success) {
            result = LectureListResult.Success(savedList, fromCache = true)
        } else if (result !is LectureListResult.Success) {
            result = null
        }
        val hint = launch {
            delay(1500L)
            updating = true
        }
        try {
            if (!RefreshCoordinator.isOnline(context)) {
                offlineNotice = true
                if (result == null && savedList != null) {
                    result = LectureListResult.Success(savedList, fromCache = true)
                } else if (result == null) {
                    result = LectureListResult.Failure("You appear to be offline. Connect once to load videos.")
                }
            } else {
                val fresh = LectureRepository.listForScope(context, scopePath)
                if (fresh is LectureListResult.Success) {
                    offlineNotice = false
                    val current = result
                    if (current !is LectureListResult.Success || current.items != fresh.items) {
                        result = fresh
                    }
                } else if (result !is LectureListResult.Success) {
                    result = fresh
                } else {
                    offlineNotice = true
                }
            }
        } finally {
            hint.cancel()
            updating = false
            pullRefreshing = false
        }
    }

    if (VoiceSheet.open) VoiceDialog()
    if (showSettings) {
        VideosSettingsDialog(onDismiss = { showSettings = false })
    }

    confirmRemove?.let { lesson ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            containerColor = WisdomPopupFill,
            title = { Text("Remove offline copy?", color = WisdomInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove \"${lesson.title}\" from this device? You can download it again anytime.",
                    color = WisdomMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = null
                        scope.launch { LectureOfflineStore.delete(context, lesson.resourceId) }
                    }
                ) { Text("Remove", color = WisdomCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) { Text("Cancel", color = WisdomMuted) }
            }
        )
    }

    lockedPopup?.let { (gate, title) ->
        if (gate == HubGate.ComingSoon) {
            HubGateDialog(
                badge = ContentAccess.COMING_SOON_TITLE,
                title = ContentAccess.COMING_SOON_TITLE,
                hubName = title,
                message = ContentAccess.COMING_SOON_BODY,
                buttonText = ContentAccess.COMING_SOON_BUTTON,
                onClose = { lockedPopup = null }
            )
        } else {
            HubGateDialog(
                badge = null,
                title = ContentAccess.PURCHASE_TITLE,
                hubName = title,
                message = ContentAccess.PURCHASE_BODY,
                buttonText = ContentAccess.PURCHASE_BUTTON,
                onClose = { lockedPopup = null }
            )
        }
    }

    val metrics = LocalWisdomGridMetrics.current
    Box(modifier = modifier.fillMaxSize().imePadding()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        WisdomPullToRefresh(
            isRefreshing = pullRefreshing,
            onRefresh = {
                if (loggedIn) {
                    pullRefreshing = true
                    reload += 1
                }
            },
            enabled = loggedIn,
            offlineNotice = offlineNotice,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = metrics.sideMargin, end = metrics.sideMargin, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
            ) {
                item(key = "videos_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (updating && result is LectureListResult.Success) "Videos \u00B7 Updating\u2026" else "Videos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = WisdomMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Video voice and player settings",
                                tint = WisdomInk
                            )
                        }
                    }
                }

                val current = result
                if (loggedIn && current is LectureListResult.Success && current.items.isNotEmpty()) {
                    item(key = "videos_search") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = { Text("Search videos or chapter\u2026", color = WisdomMuted, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = WisdomMuted, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = WisdomMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WisdomCyan.copy(alpha = 0.65f),
                                unfocusedBorderColor = WisdomBorderWhite,
                                focusedTextColor = WisdomInk,
                                unfocusedTextColor = WisdomInk,
                                cursorColor = WisdomCyan
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                when {
                    !loggedIn -> item(key = "videos_signin") {
                        WisdomMessageCard(
                            title = "Sign in to watch videos",
                            message = "Sign in to access animated video lessons for your packages.",
                            showSignIn = true
                        )
                    }

                    current == null -> item(key = "videos_loading") {
                        Column(verticalArrangement = Arrangement.spacedBy(metrics.gridGap)) {
                            repeat(3) {
                                WisdomSkeletonBox(
                                    modifier = Modifier.fillMaxWidth().height(84.dp),
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }
                        }
                    }

                    current is LectureListResult.Failure -> item(key = "videos_failure") {
                        WisdomErrorState(
                            message = current.message,
                            onRetry = { reload += 1 }
                        )
                    }

                    current is LectureListResult.Success && current.items.isEmpty() -> item(key = "videos_empty") {
                        WisdomEmptyState(
                            icon = Icons.Default.Videocam,
                            title = "Videos coming soon",
                            subtitle = "Animated video lessons for this course are on the way."
                        )
                    }

                    current is LectureListResult.Success -> {
                        val query = searchQuery.trim().lowercase()
                        val visible = if (query.isEmpty()) current.items else current.items.filter { lesson ->
                            lesson.title.lowercase().contains(query) ||
                                (lesson.chapter?.let { "chapter $it".contains(query) || it.toString() == query } == true)
                        }
                        if (visible.isEmpty()) {
                            item(key = "videos_no_match") {
                                WisdomEmptyState(
                                    icon = Icons.Default.Search,
                                    title = "No matching videos",
                                    subtitle = "Try another keyword or chapter number."
                                )
                            }
                        } else {
                            items(visible, key = { it.resourceId }) { lesson ->
                                val savedMeta = savedMap[lesson.resourceId]
                                val rowLock = lockOf(lesson)
                                val activeProgress = progressMap[lesson.resourceId]
                                val hasFailed = lesson.resourceId in failedSet
                                val outdated = savedMeta != null && !offlineNotice && LectureRepository.isLectureOutdated(savedMeta.updatedAt, lesson.updatedAt)
                                val needsUpdate = LectureRepository.needsAppUpdate(lesson.minClientVersion, BuildConfig.VERSION_CODE)

                                VideoLessonRow(
                                    lesson = lesson,
                                    savedMeta = savedMeta,
                                    outdated = outdated,
                                    needsAppUpdate = needsUpdate,
                                    progress = activeProgress,
                                    hasFailed = hasFailed,
                                    lockedGate = rowLock,
                                    onDownloadClick = {
                                        when {
                                            rowLock != null -> lockedPopup = rowLock to lesson.title
                                            activeProgress != null -> LectureOfflineStore.cancel(lesson.resourceId)
                                            savedMeta != null && outdated -> LectureOfflineStore.startDownload(context, lesson)
                                            else -> LectureOfflineStore.startDownload(context, lesson)
                                        }
                                    },
                                    onRemoveClick = {
                                        if (rowLock == null && savedMeta != null) confirmRemove = lesson
                                    },
                                    onPlayClick = {
                                        when {
                                            rowLock != null -> lockedPopup = rowLock to lesson.title
                                            outdated -> LectureOfflineStore.startDownload(context, lesson)
                                            else -> onPlayLesson(lesson)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoLessonRow(
    lesson: LectureLesson,
    savedMeta: SavedLectureMeta?,
    outdated: Boolean,
    needsAppUpdate: Boolean,
    progress: Float?,
    hasFailed: Boolean,
    lockedGate: HubGate?,
    onDownloadClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val pillShape = RoundedCornerShape(999.dp)
    val gaugeState = when {
        progress != null -> DownloadState.DOWNLOADING
        hasFailed -> DownloadState.FAILED
        savedMeta != null && !outdated -> DownloadState.DOWNLOADED
        else -> DownloadState.IDLE
    }
    val sizeBytes = lesson.sizeBytes.takeIf { it > 0L } ?: savedMeta?.sizeBytes?.takeIf { it > 0L }
    val sizeText = sizeBytes?.let { BookFileStore.formatBytes(it) }
    val statusText = listOfNotNull(
        lesson.chapter?.let { "Chapter $it" },
        sizeText,
        when {
            lockedGate == HubGate.ComingSoon -> "Coming soon"
            lockedGate == HubGate.PackageRequired -> "Package required"
            needsAppUpdate -> "Update app to play"
            progress != null -> "Tap gauge to cancel"
            outdated -> if (hasFailed) "Update failed \u00B7 previous copy kept" else "Update available"
            else -> null
        }
    ).joinToString(" \u00B7 ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomInk.copy(alpha = 0.045f))
            .border(BorderStroke(1.dp, WisdomBorderWhite), shape)
            .clickable(onClick = onPlayClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (lockedGate != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(WisdomInk.copy(alpha = 0.08f))
                    .border(BorderStroke(1.dp, WisdomBorderWhite), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = WisdomMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = lesson.title,
                color = WisdomInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (statusText.isNotEmpty()) {
                Text(
                    text = statusText,
                    color = if (outdated && lockedGate == null) WisdomAccentAmber else WisdomMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (lockedGate == null) {
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDownloadClick),
                    contentAlignment = Alignment.Center
                ) {
                    DownloadGauge(
                        state = gaugeState,
                        progress = progress,
                        size = 28.dp,
                        strokeWidth = 2.5.dp
                    )
                }
            } else if (savedMeta != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (outdated) {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(WisdomAccentAmber.copy(alpha = 0.14f))
                                .border(1.dp, WisdomAccentAmber.copy(alpha = 0.48f), pillShape)
                                .clickable(onClick = onDownloadClick)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Update",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WisdomAccentAmber,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(WisdomButtonFill)
                                .border(1.dp, WisdomButtonEdge, pillShape)
                                .clickable(onClick = onPlayClick)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Open",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WisdomOnButton,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(WisdomAccentRose.copy(alpha = 0.14f))
                            .border(1.dp, WisdomAccentRose.copy(alpha = 0.48f), CircleShape)
                            .clickable(onClick = onRemoveClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove download",
                            tint = WisdomAccentRose,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDownloadClick),
                    contentAlignment = Alignment.Center
                ) {
                    DownloadGauge(
                        state = gaugeState,
                        progress = null,
                        size = 28.dp,
                        strokeWidth = 2.5.dp
                    )
                }
            }
        }
    }
}

/** Videos hub settings dialog: voice selection & model download, and background music. */
@Composable
fun VideosSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    var musicOn by remember { mutableStateOf(LectureMusic.enabled(context)) }
    val selectedVoiceLabel = remember(VoiceSheet.open, VoiceStore.selected) {
        if (VoiceStore.selected != null) "Libri (downloaded voice)" else "Phone voice"
    }
    val shape = RoundedCornerShape(22.dp)
    val rowShape = RoundedCornerShape(14.dp)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomPopupFill)
                .border(BorderStroke(1.dp, WisdomBorderWhite), shape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Video Settings",
                color = WisdomInk,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Voice and background music for animated lessons.",
                color = WisdomMuted,
                fontSize = 12.5.sp
            )

            // Voice & model download (reuses the existing VoiceDialog & VoiceStore)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(WisdomInk.copy(alpha = 0.04f))
                    .border(BorderStroke(1.dp, WisdomBorderWhite), rowShape)
                    .clickable {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        VoiceSheet.phoneSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        VoiceSheet.open = true
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = WisdomCyan, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice & Model Download", color = WisdomInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(selectedVoiceLabel, color = WisdomMuted, fontSize = 12.sp)
                }
                Text("Change", color = WisdomCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }

            // Background music toggle (moved from Settings; keeps exact same saved preference key)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(WisdomInk.copy(alpha = 0.04f))
                    .border(BorderStroke(1.dp, WisdomBorderWhite), rowShape)
                    .toggleable(value = musicOn, role = Role.Switch) {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        musicOn = it
                        LectureMusic.setEnabled(context, it)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Background Music", color = WisdomInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Soft music while a video lesson plays", color = WisdomMuted, fontSize = 12.sp)
                }
                Switch(checked = musicOn, onCheckedChange = null, colors = wisdomSwitchColors())
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = WisdomCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
