package com.wisdomtower.academy.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.admin.ADMIN_CONTENT_TREE
import com.wisdomtower.academy.data.admin.AdminNavNode
import com.wisdomtower.academy.data.admin.LockItem
import com.wisdomtower.academy.data.admin.LocksRepository
import com.wisdomtower.academy.data.admin.packageLockKey
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.launch

/**
 * PACKAGE UNLOCK PANEL (owner order 2026-12-30): one switch per package, for promotional giveaways.
 *
 * Switch ON  = writes ONE row `package:<id>` = open. The whole package is free for every signed-in student.
 * Switch OFF = writes ONE row `package:<id>` = require_purchase (owned only).
 *
 * It NEVER touches chapter: or item: rows, so free-trial chapters and materials keep working in paid mode.
 * Same keys and same LocksRepository as LocksScreen, so nothing else changes and the student app reads it live.
 * Years of ECE are listed per semester because each semester is its own package id.
 *
 * STATUS: written, NOT compiled, NOT tested on a device.
 */

/** Every package of the admin tree that has its own package id (one entry per id), in tree order. */
private fun collectPackages(): List<AdminNavNode> {
    val seen = LinkedHashMap<String, AdminNavNode>()
    fun walk(n: AdminNavNode, depth: Int) {
        val id = n.packageId
        if (id != null && !seen.containsKey(id)) seen[id] = n
        // A package root is the first node that carries its id, children of it are not new packages.
        if (id == null) for (c in n.children) walk(c, depth + 1)
    }
    for (n in ADMIN_CONTENT_TREE) walk(n, 0)
    return seen.values.toList()
}

@Composable
internal fun PackageUnlockPanel(
    locks: List<LockItem>,
    onChanged: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val packages = remember { collectPackages() }
    val lockMap = remember(locks) { locks.associateBy { it.lockKey } }
    var expanded by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomCard)
            .border(1.dp, WisdomAccentEmerald.copy(alpha = 0.35f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Package unlock (giveaways)",
                    color = WisdomTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "One switch per package. ON = free for every signed-in student, OFF = owned only. " +
                        "Free-trial chapters and materials are not touched.",
                    color = WisdomMuted,
                    fontSize = 12.sp
                )
            }
            Text(
                text = if (expanded) "Hide" else "Show",
                color = WisdomAccentAmber,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (expanded) {
            for (pkg in packages) {
                val id = pkg.packageId ?: continue
                val key = packageLockKey(id)
                val mode = lockMap[key]?.mode
                val isOpen = mode == "open"
                val busy = busyId == id
                val rowShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(rowShape)
                        .background(if (isOpen) WisdomAccentEmerald.copy(alpha = 0.12f) else WisdomCard)
                        .border(
                            1.dp,
                            if (isOpen) WisdomAccentEmerald.copy(alpha = 0.5f) else WisdomBorderWhite,
                            rowShape
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pkg.label,
                            color = WisdomTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                busy -> "Saving..."
                                isOpen -> "Free for everyone now"
                                mode == "coming_soon" || mode == "locked" -> "Coming soon"
                                mode == "require_purchase" -> "Owned only"
                                else -> "Default rule (owned only)"
                            },
                            color = if (isOpen) WisdomAccentEmerald else WisdomMuted,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isOpen,
                        enabled = !busy,
                        onCheckedChange = { turnOn ->
                            scope.launch {
                                busyId = id
                                val outcome = LocksRepository.set(
                                    key,
                                    if (turnOn) "open" else "require_purchase",
                                    pkg.label
                                )
                                busyId = ""
                                onMessage(
                                    if (outcome.ok) {
                                        if (turnOn) "${pkg.label} is now free for everyone" else "${pkg.label} is owned only again"
                                    } else {
                                        outcome.message
                                    }
                                )
                                if (outcome.ok) onChanged()
                            }
                        }
                    )
                }
            }
            Text(
                text = "Changes reach students within about 30 seconds. A chapter or material that was set by hand " +
                    "below keeps its own setting, so check the package list if something stays locked.",
                color = WisdomMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
