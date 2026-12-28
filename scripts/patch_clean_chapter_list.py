#!/usr/bin/env python3
"""Replace the winding chapter map (Defense and Match) with clean brand cards."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/games/GameHubScreen.kt")
START = "/** Matches the active bottom-nav capsule pill look"
MARK = "ChapterCardList v1"

NEW = r'''// ChapterCardList v1
@Composable
private fun BrandCapsuleTag(label: String, showStar: Boolean) {
    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(WisdomGlassFillQuiet)
            .border(1.dp, WisdomGlassBorder, PILL_SHAPE)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showStar) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = WisdomCyan, modifier = Modifier.size(14.dp))
        }
        Text(label, color = WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, color = WisdomMuted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun MapSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) {
            WisdomSkeletonBox(Modifier.fillMaxWidth().height(116.dp), RoundedCornerShape(18.dp))
        }
    }
}

@Composable
private fun ChapterPathRow(
    index: Int,
    total: Int,
    chapterNumber: Int,
    title: String,
    isOpen: Boolean,
    isAvailable: Boolean,
    isCompleted: Boolean,
    prevCompleted: Boolean,
    isCurrent: Boolean,
    onlySingleGame: Boolean,
    entries: List<ChapterGameEntry>,
    onNodeClick: () -> Unit,
    onEntryClick: (ChapterGameEntry) -> Unit,
    onEntryDownload: (ChapterGameEntry) -> Unit
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(18.dp)
    val single = if (onlySingleGame) entries.firstOrNull() else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(shape)
            .background(WisdomGlassFillQuiet)
            .border(1.dp, if (isCurrent) WisdomCyan else WisdomGlassBorder, shape)
            .clickable(enabled = isAvailable, role = Role.Button) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onNodeClick()
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) WisdomCyan else WisdomGlassFillStrong),
                contentAlignment = Alignment.Center
            ) {
                val tint = if (isCurrent) WisdomDarkOnCyan else WisdomInk
                if (!isAvailable) {
                    Icon(Icons.Filled.Schedule, contentDescription = "Coming soon", tint = tint, modifier = Modifier.size(20.dp))
                } else if (!isOpen) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = tint, modifier = Modifier.size(20.dp))
                } else {
                    Text("$chapterNumber", color = tint, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isCurrent) "CHAPTER $chapterNumber \u00B7 NEXT" else "CHAPTER $chapterNumber",
                    color = WisdomMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    title,
                    color = WisdomInk,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val best = single?.best
            if (best != null) {
                Row {
                    repeat(3) { s ->
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s < best.stars) WisdomCyan else WisdomMuted.copy(alpha = 0.30f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(single.level.label, color = WisdomMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            if (single != null) {
                val state = single.downloadState
                if (state != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .wisdomPressClickable(onClick = { onEntryDownload(single) }),
                        contentAlignment = Alignment.Center
                    ) {
                        DownloadGauge(
                            state = state,
                            progress = null,
                            size = 18.dp,
                            strokeWidth = 2.dp,
                            color = WisdomCyan,
                            downloadedColor = WisdomCyan,
                            failedColor = WisdomAccentRose,
                            trackColor = WisdomGlassBorder
                        )
                    }
                }
                BrandActionPill(
                    label = single.lockedLabel ?: if (single.available) "Play" else "Coming soon",
                    isOpen = single.available && single.lockedLabel == null,
                    isLocked = single.available && single.lockedLabel != null,
                    enabled = single.available,
                    onClick = { onEntryClick(single) }
                )
            } else {
                entries.forEach { entry ->
                    BrandActionPill(
                        label = entry.lockedLabel ?: if (entry.available) entry.label else "Soon",
                        isOpen = entry.available && entry.lockedLabel == null,
                        isLocked = entry.available && entry.lockedLabel != null,
                        enabled = entry.available,
                        downloadState = entry.downloadState,
                        onDownloadClick = { onEntryDownload(entry) },
                        onClick = { onEntryClick(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandActionPill(
    label: String,
    isOpen: Boolean,
    isLocked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    downloadState: DownloadState? = null,
    onDownloadClick: (() -> Unit)? = null
) {
    val view = LocalView.current
    val tint = if (isOpen) WisdomDarkOnCyan else WisdomMuted
    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(if (isOpen) WisdomCyan else WisdomGlassFillStrong)
            .clickable(enabled = enabled, role = Role.Button) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isOpen) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        } else if (isLocked) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (downloadState != null && onDownloadClick != null) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .wisdomPressClickable(onClick = onDownloadClick),
                contentAlignment = Alignment.Center
            ) {
                DownloadGauge(
                    state = downloadState,
                    progress = null,
                    size = 14.dp,
                    strokeWidth = 1.8.dp,
                    color = tint,
                    downloadedColor = tint,
                    failedColor = WisdomAccentRose,
                    trackColor = WisdomGlassBorder
                )
            }
        }
    }
}
'''

src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched"); sys.exit(0)
if src.count(START) != 1:
    print(f"ERROR: anchor found {src.count(START)} times"); sys.exit(1)
FILE.write_text(src[:src.index(START)] + NEW, encoding="utf-8")
print("patched")
