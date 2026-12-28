package com.wisdomtower.academy.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.LearningContentRepository
import com.wisdomtower.academy.data.content.LearningResource
import com.wisdomtower.academy.data.content.LectureLesson
import com.wisdomtower.academy.ui.packages.CodeCover
import com.wisdomtower.academy.ui.study.HubItemListScreen
import com.wisdomtower.academy.ui.study.PdfReaderScreen
import com.wisdomtower.academy.ui.study.VideoPlayerScreen
import com.wisdomtower.academy.ui.study.VideosListScreen
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.PressableCard
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.wisdomCardShadow
import com.wisdomtower.academy.ui.theme.wisdomScreenEntrance

private const val EXTRAS_SCOPE = "extras"

private sealed interface ExtrasView {
    data object Hub : ExtrasView
    data object Books : ExtrasView
    data object Videos : ExtrasView
    data class Pdf(val item: LearningResource) : ExtrasView
    data class VideoPlayer(val lesson: LectureLesson) : ExtrasView
}

/**
 * Extras hub opened from the big EXTRAS card in Home's Other Resources section.
 * Shows two side-by-side cards (Books for PDFs, Videos for scripted video lessons)
 * reusing the exact existing PDF and video list/player screens.
 */
@Composable
internal fun ExtrasHubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var view by remember { mutableStateOf<ExtrasView>(ExtrasView.Hub) }

    BackHandler {
        view = when (view) {
            ExtrasView.Hub -> {
                onBack()
                ExtrasView.Hub
            }
            ExtrasView.Books, ExtrasView.Videos -> ExtrasView.Hub
            is ExtrasView.Pdf -> ExtrasView.Books
            is ExtrasView.VideoPlayer -> ExtrasView.Videos
        }
    }

    when (val shown = view) {
        ExtrasView.Hub -> ExtrasHubChooser(
            onBack = onBack,
            onOpenBooks = { view = ExtrasView.Books },
            onOpenVideos = { view = ExtrasView.Videos },
            modifier = modifier
        )

        ExtrasView.Books -> HubItemListScreen(
            scopePath = EXTRAS_SCOPE,
            hubId = "books",
            hubName = "Books",
            courseTitle = "Extras",
            onBack = { view = ExtrasView.Hub },
            onOpenItem = { item ->
                if (item.contentType == "pdf") {
                    view = ExtrasView.Pdf(item)
                }
            },
            modifier = modifier,
            locks = null
        )

        ExtrasView.Videos -> VideosListScreen(
            scopePath = EXTRAS_SCOPE,
            courseTitle = "Extras",
            locks = null,
            onBack = { view = ExtrasView.Hub },
            onPlayLesson = { lesson -> view = ExtrasView.VideoPlayer(lesson) },
            modifier = modifier
        )

        is ExtrasView.Pdf -> PdfReaderScreen(
            title = shown.item.title,
            url = LearningContentRepository.appwriteViewUrl(shown.item.storagePath),
            cacheKey = shown.item.id,
            onBack = { view = ExtrasView.Books },
            modifier = modifier,
            resourceId = shown.item.id,
            sizeBytes = shown.item.sizeBytes
        )

        is ExtrasView.VideoPlayer -> VideoPlayerScreen(
            lesson = shown.lesson,
            onBack = { view = ExtrasView.Videos },
            modifier = modifier
        )
    }
}

@Composable
private fun ExtrasHubChooser(
    onBack: () -> Unit,
    onOpenBooks: () -> Unit,
    onOpenVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalWisdomGridMetrics.current
    val isDark = AppThemeMode.isDark
    val pillShape = RoundedCornerShape(999.dp)

    Box(modifier = modifier.fillMaxSize().wisdomScreenEntrance()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = metrics.sideMargin, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(pillShape)
                    .background(WisdomGlassFill)
                    .border(BorderStroke(1.dp, WisdomGlassBorder), pillShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = WisdomCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Back",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomInk
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "EXTRAS",
                fontFamily = OutfitFontFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                color = WisdomInk
            )
            Text(
                text = "Bonus PDF books and video lessons",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = WisdomMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.gridGap)
            ) {
                ExtrasOptionCard(
                    coverLabel = "BOOKS\u0000references",
                    subtitle = "PDF books",
                    actionLabel = "Open",
                    onClick = onOpenBooks,
                    modifier = Modifier.weight(1f),
                    isDark = isDark
                )
                ExtrasOptionCard(
                    coverLabel = "VIDEOS\u0000videos",
                    subtitle = "Video lessons",
                    actionLabel = "Watch",
                    onClick = onOpenVideos,
                    modifier = Modifier.weight(1f),
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun ExtrasOptionCard(
    coverLabel: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val metrics = LocalWisdomGridMetrics.current
    val shape = RoundedCornerShape(metrics.cardCornerRadius)
    val pillShape = RoundedCornerShape(999.dp)

    PressableCard(
        onClick = onClick,
        modifier = modifier.wisdomCardShadow(shape),
        shape = shape,
        pressScaleTarget = 0.97f,
        rippleColor = if (isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
    ) { pressed ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .border(
                    BorderStroke(
                        1.dp,
                        if (pressed) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder
                    ),
                    shape
                )
        ) {
            CodeCover(
                label = coverLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pillShape)
                        .background(WisdomCyan.copy(alpha = if (isDark) 0.18f else 0.12f))
                        .border(BorderStroke(1.dp, WisdomCyan.copy(alpha = 0.60f)), pillShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = actionLabel,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomCyan
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = WisdomCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
