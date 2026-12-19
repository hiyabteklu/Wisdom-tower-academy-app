package com.wisdomtower.academy.ui.study

import android.content.Context
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.BookFileStore
import com.wisdomtower.academy.data.content.BookLockedException
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.LearningContentRepository
import com.wisdomtower.academy.data.content.OfflineDownloadManager
import com.wisdomtower.academy.data.content.LearningProgressRepository
import com.wisdomtower.academy.data.update.AppRelease
import com.wisdomtower.academy.data.update.UpdateCheckResult
import com.wisdomtower.academy.data.update.UpdateRepository
import com.wisdomtower.academy.ui.auth.SignInNavigator
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMessageCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.update.UpdatePrompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

private const val READER_PREFS = "pdf_reader_state"
private const val MAX_ZOOM = 3f

/**
 * Native book reader (plan step N4): downloads the PDF once (kept on the phone, so it opens offline later),
 * then draws the pages with Android's built-in `PdfRenderer`, one after the other, scrolling down.
 * Texts "Could not load this PDF." comes from the website's `HubContentView`.
 *
 * Last page (N4 part 2): when [resourceId] is given, the reader opens at the page the student reached last
 * (the copy kept on this phone first, so it also works offline; if there is none, the `last_page` saved in
 * `learning_progress` by another device or an earlier install), and saves the page, the percent read and the
 * reading seconds a few seconds after the page changes and when the reader closes (signed-in students only;
 * a signed-out student still gets the phone copy).
 *
 * Zoom (N4 part 3): pinch with two fingers to zoom from 1x to 3x, drag sideways to move across a zoomed page
 * (up and down is the normal scroll), double tap to zoom in to 2x or back to 1x. Pages are drawn at 1.5x the
 * screen width so a zoomed page stays reasonably sharp; at 3x it is softer (hypothesis, not tested).
 *
 * Zoom fix (2026-11-03): (1) the zoom now stays on the point the fingers pinch (or the point that was double
 * tapped), sideways AND up/down, instead of growing from the top-left and sliding the page downward.
 * (2) The zoomed page is now placed from the LEFT edge of the screen (a custom `layout` below). Before, the wide
 * page was centred by `requiredWidth`, but the sideways limits assumed it started at the left, so the left part
 * could never be reached while the right part could. Sideways limits are now exactly 0 (left edge of the page at
 * the left edge of the screen) down to -(screen width x (zoom - 1)) (right edge of the page at the right edge of
 * the screen).
 *
 * D6c (docs/DAY_MODE_PLAN.md, 2026-10-19): day mode. The grey box shown while a page is still drawing is a [WisdomInk] tint
 * (white 6 percent at night). The page itself stays white on purpose (it is the book), and the "Page n / m" pill keeps its
 * dark fill with white text in both modes because it sits on top of a white page.
 *
 * Owner request 2026-10-24: NO top row any more (back arrow + book title). The pages start right under the app bar and use
 * the whole height. Leaving is done with the phone Back button / gesture (handled by `StudyWorkspaceScreen`, it returns to the
 * list). [onBack] and [title] stay in the signature but are not drawn.
 *
 * STATUS: written, NOT compiled, NOT tested on a device.
 */
@Composable
fun PdfReaderScreen(
    title: String,
    url: String?,
    cacheKey: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    resourceId: String? = null,
    sizeBytes: Long? = null
) {
    SecureContentCaptureProtection()
    val context = LocalContext.current
    val managerProgress by OfflineDownloadManager.progress.collectAsState()
    var progress by remember { mutableStateOf<Float?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var allowRetry by remember { mutableStateOf(false) }
    var lockedGate by remember { mutableStateOf<String?>(null) }
    var showSignIn by remember { mutableStateOf(false) }
    var updateRelease by remember { mutableStateOf<AppRelease?>(null) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(url, cacheKey, attempt) {
        error = null
        allowRetry = false
        lockedGate = null
        showSignIn = false
        updateRelease = null
        file = null
        progress = null
        if (url == null) {
            val savedOffline = withContext(Dispatchers.IO) { BookFileStore.getSavedFile(context, cacheKey) }
            if (savedOffline != null) {
                file = savedOffline
            } else {
                error = LearningContentRepository.BOOK_UNAVAILABLE_MESSAGE
            }
            return@LaunchedEffect
        }
        try {
            file = OfflineDownloadManager.ensureBookFile(context, cacheKey, url, knownSizeBytes = sizeBytes) { progress = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BookLockedException) {
            when (e.status) {
                "locked" -> lockedGate = e.gate ?: "package_required"
                "not_signed_in" -> showSignIn = true
                "update_required" -> {
                    val check = UpdateRepository.checkLatest(context)
                    if (check is UpdateCheckResult.Published) {
                        updateRelease = check.release
                    } else {
                        error = e.message ?: LearningContentRepository.UPDATE_REQUIRED_MESSAGE
                    }
                }
                "not_found", "not_paid_file" -> error = LearningContentRepository.BOOK_UNAVAILABLE_MESSAGE
                "device_not_active" -> error = e.message ?: "This account is registered on another device."
                else -> {
                    error = e.message ?: "Could not load this PDF."
                    allowRetry = true
                }
            }
        } catch (e: IOException) {
            error = "Check your internet connection and try again."
            allowRetry = true
        } catch (e: Exception) {
            error = "Could not load this PDF."
            allowRetry = true
        }
    }

    val pendingRelease = updateRelease
    if (pendingRelease != null) {
        UpdatePrompt(
            release = pendingRelease,
            onCheckAgain = {
                updateRelease = null
                attempt += 1
            }
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            val readyFile = file
            val failure = error
            val gate = lockedGate
            when {
                readyFile != null -> PdfPages(readyFile, resourceId, Modifier.fillMaxSize())

                gate != null -> {
                    if (gate == "coming_soon") {
                        HubGateDialog(
                            badge = ContentAccess.COMING_SOON_TITLE,
                            title = ContentAccess.COMING_SOON_TITLE,
                            hubName = title,
                            message = ContentAccess.COMING_SOON_BODY,
                            buttonText = ContentAccess.COMING_SOON_BUTTON,
                            onClose = onBack
                        )
                    } else {
                        HubGateDialog(
                            badge = null,
                            title = ContentAccess.PURCHASE_TITLE,
                            hubName = title,
                            message = ContentAccess.PURCHASE_BODY,
                            buttonText = ContentAccess.PURCHASE_BUTTON,
                            onClose = onBack
                        )
                    }
                }

                showSignIn -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    WisdomMessageCard(
                        title = "Sign in to open",
                        message = "Sign in or create a free account to open this material.",
                        showSignIn = true,
                        signInLabel = "Sign in",
                        onSignIn = {
                            onBack()
                            SignInNavigator.open?.invoke()
                        }
                    )
                }

                failure != null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = failure, fontSize = 13.sp, color = WisdomMuted)
                    if (allowRetry && url != null) {
                        Spacer(modifier = Modifier.size(14.dp))
                        Box(
                            modifier = Modifier.wisdomTouchFeel()
                                .clip(RoundedCornerShape(10.dp))
                                .background(WisdomCyan.copy(alpha = 0.12f))
                                .clickable { attempt += 1 }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(text = "Retry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = WisdomCyan)
                        }
                    }
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val p = managerProgress[cacheKey] ?: progress
                    DownloadGauge(
                        state = DownloadState.DOWNLOADING,
                        progress = p,
                        size = 36.dp,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when { p == null -> "Loading book\u2026"; p < 0f -> "Connecting..."; else -> "Downloading book\u2026 ${(p.coerceIn(0f, 1f) * 100).toInt()}%" },
                        fontSize = 13.sp,
                        color = WisdomMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPages(file: File, resourceId: String?, modifier: Modifier) {
    var renderer by remember(file) { mutableStateOf<PdfRenderer?>(null) }
    var failed by remember(file) { mutableStateOf(false) }
    val mutex = remember(file) { Mutex() }
    val cache = remember(file) {
        val kb = (Runtime.getRuntime().maxMemory() / 1024L / 6L).toInt().coerceAtLeast(16 * 1024)
        object : LruCache<Int, Bitmap>(kb) {
            override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    DisposableEffect(file) {
        var opened: PdfRenderer? = null
        var descriptor: ParcelFileDescriptor? = null
        try {
            descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            opened = PdfRenderer(descriptor)
            renderer = opened
        } catch (e: Exception) {
            failed = true
            runCatching { descriptor?.close() }
        }
        onDispose {
            renderer = null
            runCatching { opened?.close() }
            runCatching { descriptor?.close() }
            cache.evictAll()
        }
    }

    val ready = renderer
    if (failed) {
        Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            Text(text = "Could not load this PDF.", fontSize = 13.sp, color = WisdomMuted)
        }
        return
    }
    if (ready == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = WisdomCyan)
        }
        return
    }

    val pageCount = ready.pageCount
    val listState = rememberLazyListState()
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
    val density = LocalDensity.current
    val viewWidthPx = LocalContext.current.resources.displayMetrics.widthPixels.toFloat().coerceAtLeast(240f)
    // Pages are drawn 1.5x wider than the screen so that a zoomed page is still fairly sharp.
    val renderWidthPx = (viewWidthPx * 1.5f).toInt().coerceAtMost(1800)

    // --- Zoom (N4 part 3, focused zoom fix 2026-11-03) ---------------------------------------------------
    var zoom by remember(file) { mutableFloatStateOf(1f) }
    // panX = x of the LEFT edge of the zoomed page, in px. 0 = left edge at the left edge of the screen,
    // -(width x (zoom - 1)) = right edge of the page at the right edge of the screen.
    var panX by remember(file) { mutableFloatStateOf(0f) }
    // Real width of the reader area (the screen width is only used until it has been measured).
    var boxWidth by remember(file) { mutableFloatStateOf(0f) }

    /**
     * Zooms to [targetZoom] around [focal] (a point in the reader area, in px) and moves the page by [pan].
     * The content point under [focal] stays under [focal]: sideways through [panX], up/down by scrolling the
     * list. Up/down: all pages scale together, so the distance from the top of the first visible page to the
     * focal point scales by f; scroll by (offset + focalY) x (f - 1) to keep it still (6dp gaps ignored).
     */
    fun zoomAround(targetZoom: Float, focal: Offset, pan: Offset) {
        val old = zoom
        val new = targetZoom.coerceIn(1f, MAX_ZOOM)
        val f = new / old
        val w = if (boxWidth > 0f) boxWidth else viewWidthPx
        zoom = new
        panX = (focal.x - (focal.x - panX) * f + pan.x).coerceIn(-(w * (new - 1f)), 0f)
        val scrollForward = (listState.firstVisibleItemScrollOffset + focal.y) * (f - 1f) - pan.y
        if (scrollForward != 0f) {
            // dispatchRawDelta uses the finger direction (positive = content moves down), so forward is negative.
            listState.dispatchRawDelta(-scrollForward)
        }
    }

    // --- Last page + progress (N4 part 2) ---------------------------------------------------------------
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(READER_PREFS, Context.MODE_PRIVATE) }
    // false until the saved page has been restored, so the first screen (page 1) never overwrites it
    var restored by remember(file) { mutableStateOf(false) }
    val studyTimer = rememberActiveStudyTimer(file) // U3b: counts only while the book is in front
    val latestPage = rememberUpdatedState(currentPage)
    val latestRestored = rememberUpdatedState(restored)

    LaunchedEffect(file, pageCount) {
        val id = resourceId
        if (id != null) {
            val local = prefs.getInt("last_page_$id", 0)
            if (local in 2..pageCount) {
                listState.scrollToItem(local - 1)
            } else if (local == 0) {
                val remote = LearningProgressRepository.getLastPage(id)
                if (remote != null && remote in 2..pageCount &&
                    listState.firstVisibleItemIndex == 0 && !listState.isScrollInProgress
                ) {
                    listState.scrollToItem(remote - 1)
                }
            }
        }
        restored = true
    }

    LaunchedEffect(currentPage, restored) {
        val id = resourceId
        if (!restored || id == null) return@LaunchedEffect
        // Wait a moment: a quick fling over many pages is saved once, at the page where it stopped.
        delay(400)
        prefs.edit().putInt("last_page_$id", currentPage).apply()
        delay(2100)
        saveReading(id, currentPage, pageCount, studyTimer)
    }

    DisposableEffect(file, resourceId) {
        onDispose {
            val id = resourceId
            if (id != null && latestRestored.value) {
                val page = latestPage.value
                prefs.edit().putInt("last_page_$id", page).apply()
                // The screen is closing, so use a scope that is not cancelled with it.
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    saveReading(id, page, pageCount, studyTimer)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { boxWidth = it.width.toFloat() }
            // Double tap: 1x -> 2x (around the tapped point) -> 1x. Does not use up any other touch.
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (zoom > 1f) {
                            zoomAround(1f, tap, Offset.Zero)
                        } else {
                            zoomAround(2f, tap, Offset.Zero)
                        }
                    }
                )
            }
            // Two fingers: zoom around the pinch point + move. One finger: only sideways movement while zoomed,
            // never used up, so the list still scrolls up and down.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    studyTimer.touch() // U3c
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        studyTimer.touch() // U3c
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            if (centroid.isSpecified) {
                                zoomAround(zoom * zoomChange, centroid, pan)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (pressed == 1 && zoom > 1f) {
                            val pan = event.calculatePan()
                            val w = if (boxWidth > 0f) boxWidth else viewWidthPx
                            panX = (panX + pan.x).coerceIn(-(w * (zoom - 1f)), 0f)
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(count = pageCount, key = { it }) { index ->
                // The page is as wide as the screen times the zoom and is placed from the LEFT edge of the
                // screen, moved sideways by panX. (requiredWidth centred it, which cut off the left side.)
                PdfPageImage(
                    index = index,
                    renderer = ready,
                    mutex = mutex,
                    renderWidthPx = renderWidthPx,
                    cache = cache,
                    modifier = Modifier.layout { measurable, constraints ->
                        val viewW = constraints.maxWidth
                        val pageW = (viewW * zoom).roundToInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixedWidth(pageW))
                        layout(viewW, placeable.height) {
                            val limit = viewW * (zoom - 1f)
                            placeable.place(panX.coerceIn(-limit, 0f).roundToInt(), 0)
                        }
                    }
                )
            }
        }
        Text(
            text = "Page $currentPage / $pageCount",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x4D111B2E).copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Sends the reading state to `learning_progress`: page, percent (page / pages, the server keeps the higher
 * value) and the seconds since the last save (at most 10 minutes per save, so a phone left open does not
 * count as reading). Does nothing when the student is signed out.
 */
private suspend fun saveReading(resourceId: String, page: Int, pageCount: Int, timer: ActiveStudyTimer) {
    val slice = timer.takeSlice(600) // U3b + U3c: active seconds only (at most 10 minutes per save) and the focus part
    val seconds = slice.seconds
    val percent = (page * 100 / pageCount.coerceAtLeast(1)).coerceIn(0, 100)
    LearningProgressRepository.saveProgress(
        resourceId = resourceId,
        progressPct = percent,
        addSeconds = seconds,
        addFocusSeconds = slice.focusSeconds, // U3c
        lastPage = page
    )
}

@Composable
private fun PdfPageImage(
    index: Int,
    renderer: PdfRenderer,
    mutex: Mutex,
    renderWidthPx: Int,
    cache: LruCache<Int, Bitmap>,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = cache.get(index), index, renderer, renderWidthPx) {
        if (value == null) {
            val rendered = withContext(Dispatchers.IO) {
                mutex.withLock { renderPage(renderer, index, renderWidthPx) }
            }
            if (rendered != null) cache.put(index, rendered)
            value = rendered
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Page ${index + 1}",
            contentScale = ContentScale.FillWidth,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .aspectRatio(0.707f)
                .background(WisdomInk.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = WisdomCyan, modifier = Modifier.size(24.dp))
        }
    }
}

/** Draws one page, white background, [widthPx] wide. Returns null when the page cannot be drawn. */
private fun renderPage(renderer: PdfRenderer, index: Int, widthPx: Int): Bitmap? = try {
    val page = renderer.openPage(index)
    try {
        val height = (widthPx * page.height.toFloat() / page.width.toFloat()).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(widthPx, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bmp
    } finally {
        page.close()
    }
} catch (e: Exception) {
    null
}
