package com.wisdomtower.academy.ui.guides

// Shared university picker (Profile screen and Create Account step 2): every university with its logo, a search box,
// and one "Other university" row that opens a text box for a university that is not in the list.
// The saved value is still a plain name string (profiles.school_name), exactly as before.
// STATUS: written, NOT compiled, NOT tested on a device.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import com.wisdomtower.academy.ui.theme.wisdomPressClickable

/** Longest hand-typed university name. */
private const val MANUAL_MAX = 120

/**
 * universities.json ids in the SAME ORDER as UNIVERSITY_OPTIONS (ui/account/AccountScreen.kt, 45 names, same order as the
 * university guide). The logo of the n-th name is the logo of the n-th id. If the list ever changes size, no logo is shown
 * (the school icon appears instead) rather than a wrong one.
 */
private val PICKER_LOGO_IDS = listOf(
    "aau", "aastu", "astu-adama", "ju", "mu", "hru", "bdu", "uog", "hwu", "amu",
    "axu", "au", "dbu", "dmu", "du", "ddu", "wou", "wsu", "jgu", "mwu",
    "mtu", "su", "kmu", "agu", "asu", "bhu", "dbtu", "meu", "wcu", "wku",
    "wdu", "aru", "gmu", "obu", "slu", "dedu", "dku", "bu", "wru", "jnu",
    "kdu", "iu", "ru", "mkau", "wu"
)

private fun logoIdFor(name: String, options: List<String>): String? {
    if (options.size != PICKER_LOGO_IDS.size) return null
    val i = options.indexOf(name)
    return if (i >= 0) PICKER_LOGO_IDS[i] else null
}

private val PickerText: Color
    get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0) else WisdomTextPrimary

@Composable
private fun pickerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = WisdomCyan,
    unfocusedBorderColor = WisdomBorderWhite,
    focusedContainerColor = WisdomInk.copy(alpha = 0.06f),
    unfocusedContainerColor = WisdomInk.copy(alpha = 0.06f),
    focusedTextColor = WisdomInk,
    unfocusedTextColor = WisdomInk,
    focusedLabelColor = WisdomCyan,
    unfocusedLabelColor = WisdomMuted,
    cursorColor = WisdomCyan
)

/** The logo tile of a listed university, or a round school icon for "no university yet" and "Other". */
@Composable
private fun PickerLogo(name: String, options: List<String>, size: Dp) {
    val id = logoIdFor(name, options)
    if (id != null) {
        UniversityLogoTile(id = id, abbr = name, size = size, ring = WisdomCyan.copy(alpha = 0.5f))
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(WisdomInk.copy(alpha = 0.08f))
                .border(BorderStroke(1.dp, WisdomBorderWhite), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.School, contentDescription = null, tint = WisdomMuted, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/**
 * A field that opens a searchable list of [options] (every university, each with its logo) and, as the last row,
 * "Other university" which shows a text box. [selected] is the saved name (a listed name, a hand-typed name, or empty).
 * [onSelect] is called with the listed name, or with the typed text while the student types.
 */
@Composable
fun UniversityPickerField(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // A saved name that is not in the list was typed by hand: open the text box straight away.
    var manual by remember { mutableStateOf(selected.isNotBlank() && selected !in options) }
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(250),
        label = "uni_picker_chevron"
    )
    val shape = RoundedCornerShape(14.dp)
    val filtered = remember(query, options) {
        val q = query.trim()
        if (q.isEmpty()) options else options.filter { it.contains(q, ignoreCase = true) }
    }
    val inList = selected in options

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomInk.copy(alpha = 0.06f))
                .border(BorderStroke(1.dp, if (expanded) WisdomCyan else WisdomBorderWhite), shape)
                .semantics(mergeDescendants = true) {
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                }
                .wisdomPressClickable(role = Role.DropdownList, onClick = { expanded = !expanded })
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PickerLogo(name = if (inList) selected else "", options = options, size = 36.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = when {
                    inList -> selected
                    manual -> "Other university (type it below)"
                    else -> "Select your university"
                },
                fontSize = 13.sp,
                fontWeight = if (inList || manual) FontWeight.SemiBold else FontWeight.Normal,
                color = if (inList || manual) WisdomInk else WisdomMuted,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = WisdomMuted,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevron }
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search universities", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = shape,
                    colors = pickerFieldColors()
                )
                val maxDropdownHeight = minOf(
                    340.dp,
                    (LocalConfiguration.current.screenHeightDp * 0.42f).dp.coerceAtLeast(160.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxDropdownHeight)
                        .clip(shape)
                        .background(WisdomInk.copy(alpha = 0.04f))
                        .border(BorderStroke(1.dp, WisdomBorderWhite), shape)
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        filtered.forEach { name ->
                            PickerRow(
                                name = name,
                                label = name,
                                options = options,
                                isSelected = !manual && name == selected,
                                isOther = false,
                                onClick = {
                                    manual = false
                                    onSelect(name)
                                    query = ""
                                    expanded = false
                                }
                            )
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                text = "No university matches your search",
                                fontSize = 12.sp,
                                color = WisdomMuted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        PickerRow(
                            name = "",
                            label = "Other university (type it yourself)",
                            options = options,
                            isSelected = manual,
                            isOther = true,
                            onClick = {
                                if (!manual) {
                                    manual = true
                                    onSelect("")
                                }
                                query = ""
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        if (manual) {
            OutlinedTextField(
                value = selected,
                onValueChange = { onSelect(it.take(MANUAL_MAX)) },
                label = { Text("University name", fontSize = 11.sp) },
                placeholder = { Text("Type your university's full name", fontSize = 11.sp, color = WisdomMuted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = shape,
                colors = pickerFieldColors()
            )
        }
    }
}

@Composable
private fun PickerRow(
    name: String,
    label: String,
    options: List<String>,
    isSelected: Boolean,
    isOther: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { this.selected = isSelected }
            .wisdomPressClickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PickerLogo(name = name, options = options, size = 40.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected || isOther) WisdomCyan else PickerText,
            maxLines = 2,
            modifier = Modifier.weight(1f)
        )
        if (isOther) {
            Icon(Icons.Filled.Edit, contentDescription = null, tint = WisdomCyan, modifier = Modifier.size(16.dp))
        } else if (isSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = WisdomCyan, modifier = Modifier.size(16.dp))
        }
    }
}
