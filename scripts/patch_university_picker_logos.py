#!/usr/bin/env python3
"""University picker with logos: Profile screen + Create Account (step 2).

What the student sees:
  - Profile > Academic Level & Institution > UNIVERSITY: every university in the list, each with its LOGO, a search box,
    and ONE extra row "Other university" that opens a text box to type the name by hand.
  - Create Account step 2 "About you": when the chosen academic level is a university level (above Grade 12), the same picker
    appears under the level cards (optional). Saved to profiles.school_name together with the other sign-up answers.

LOOK AND ONE NEW FIELD ONLY. The university names stay exactly the same strings as before (UNIVERSITY_OPTIONS is not touched).

Files:
  NEW   ui/guides/UniversityPickerField.kt      shared picker (uses UniversityLogoTile from UniversityLogos.kt)
  EDIT  ui/account/AccountScreen.kt             old private UniversityPicker/UniversityRow replaced by a 1-line wrapper
  EDIT  ui/auth/SignUpAboutStep.kt              + school / onSchool parameters, picker shown for university levels
  EDIT  ui/auth/NativeSignInScreen.kt           + schoolName state, passed to the step and to the writer
  EDIT  data/auth/SignUpProfileWriter.kt        + optional schoolName -> school_name

Safe by design: every anchor must match exactly once or NOTHING is written (all failures are listed together).
After the edit the number of { } and ( ) of every edited file must be unchanged. Re-run safe. Standard library only.
Needs UniversityLogos.kt (already on main). Independent of the Other Resources patches.
"""
import sys
from pathlib import Path

ROOT = Path("app/src/main/java/com/wisdomtower/academy")
NEWFILE = ROOT / "ui/guides/UniversityPickerField.kt"
ACCOUNT = ROOT / "ui/account/AccountScreen.kt"
ABOUT = ROOT / "ui/auth/SignUpAboutStep.kt"
SIGNIN = ROOT / "ui/auth/NativeSignInScreen.kt"
WRITER = ROOT / "data/auth/SignUpProfileWriter.kt"
MARK = "UniversityPickerField"

NEW_FILE = r'''package com.wisdomtower.academy.ui.guides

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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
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
'''

# edits: path -> list of (name, kind, a, b, c)
#   kind "replace": a = anchor (must occur once), b = replacement
#   kind "region":  a = start marker, b = end marker (both once, start before end), c = text that replaces start..end
EDITS = {ACCOUNT: [], ABOUT: [], SIGNIN: [], WRITER: []}


def replace(path, name, anchor, repl):
    EDITS[path].append((name, "replace", anchor, repl, None))


def region(path, name, start, end, repl):
    EDITS[path].append((name, "region", start, end, repl))


# ---------------------------------------------------------------- AccountScreen.kt

replace(ACCOUNT, "import picker",
        '''import com.wisdomtower.academy.ui.auth.NativeSignInScreen
''',
        '''import com.wisdomtower.academy.ui.auth.NativeSignInScreen
import com.wisdomtower.academy.ui.guides.UniversityPickerField
''')

region(ACCOUNT, "old picker -> wrapper",
       '''@Composable
private fun UniversityPicker(selected: String, onSelect: (String) -> Unit) {''',
       '''// ---------------------------------------------------------------------------
// iOS-like pill selectors''',
       '''@Composable
private fun UniversityPicker(selected: String, onSelect: (String) -> Unit) {
    // Logos, search and the "Other university" row live in ui/guides/UniversityPickerField.kt (shared with the sign-up).
    UniversityPickerField(selected = selected, options = UNIVERSITY_OPTIONS, onSelect = onSelect)
}

''')

# ---------------------------------------------------------------- SignUpAboutStep.kt

replace(ABOUT, "imports",
        '''import com.wisdomtower.academy.data.auth.AcademicLevels
''',
        '''import com.wisdomtower.academy.data.auth.AcademicLevels
import com.wisdomtower.academy.ui.account.UNIVERSITY_OPTIONS
import com.wisdomtower.academy.ui.guides.UniversityPickerField
''')

replace(ABOUT, "parameters",
        '''    onCustomLevel: (String) -> Unit,
    gap: Dp,
''',
        '''    onCustomLevel: (String) -> Unit,
    school: String = "",
    onSchool: (String) -> Unit = {},
    gap: Dp,
''')

replace(ABOUT, "university picker for university levels",
        '''                leadingIcon = Icons.Filled.School
            )
        }
        Spacer(modifier = Modifier.height(gap))
    }
}
''',
        '''                leadingIcon = Icons.Filled.School
            )
        }

        // Above Grade 12: the student can pick the university (with its logo) or type it with "Other university".
        if (level != null && AcademicLevels.isUniversityLevel(level)) {
            Spacer(modifier = Modifier.height(gap))
            StepLabel("UNIVERSITY (OPTIONAL)")
            Spacer(modifier = Modifier.height(6.dp))
            UniversityPickerField(selected = school, options = UNIVERSITY_OPTIONS, onSelect = onSchool)
        }
        Spacer(modifier = Modifier.height(gap))
    }
}
''')

# ---------------------------------------------------------------- NativeSignInScreen.kt

replace(SIGNIN, "import AcademicLevels",
        '''import com.wisdomtower.academy.data.auth.AuthFailureKind
''',
        '''import com.wisdomtower.academy.data.auth.AcademicLevels
import com.wisdomtower.academy.data.auth.AuthFailureKind
''')

replace(SIGNIN, "schoolName state",
        '''    var customLevel by remember { mutableStateOf("") }
''',
        '''    var customLevel by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
''')

replace(SIGNIN, "onLevel clears the university when the level is not a university level",
        '''                            onLevel = { educationLevel = it },
''',
        '''                            onLevel = {
                                educationLevel = it
                                if (!AcademicLevels.isUniversityLevel(it)) schoolName = ""
                            },
''')

replace(SIGNIN, "pass school to the step",
        '''                            onCustomLevel = { customLevel = it },
''',
        '''                            onCustomLevel = { customLevel = it },
                            school = schoolName,
                            onSchool = { schoolName = it },
''')

replace(SIGNIN, "write school with the other answers",
        '''SignUpProfileWriter.write(result, chosenLevel, chosenGender, otherText.ifEmpty { null })''',
        '''SignUpProfileWriter.write(
                        result,
                        chosenLevel,
                        chosenGender,
                        otherText.ifEmpty { null },
                        schoolName.trim().takeIf { AcademicLevels.isUniversityLevel(chosenLevel) && it.isNotEmpty() }
                    )''')

# ---------------------------------------------------------------- SignUpProfileWriter.kt

replace(WRITER, "schoolName parameter",
        '''        customLevel: String?
    ): Boolean = withContext(Dispatchers.IO) {
''',
        '''        customLevel: String?,
        schoolName: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
''')

replace(WRITER, "school_name in the body",
        '''            if (educationLevel == "Other" && !customLevel.isNullOrBlank()) {
                body.put("custom_education_level", customLevel.trim().take(80))
            }
''',
        '''            if (educationLevel == "Other" && !customLevel.isNullOrBlank()) {
                body.put("custom_education_level", customLevel.trim().take(80))
            }
            if (!schoolName.isNullOrBlank()) {
                body.put("school_name", schoolName.trim().take(150))
            }
''')


# ---------------------------------------------------------------- engine

def balance(s):
    return (s.count("{") - s.count("}"), s.count("(") - s.count(")"))


def main():
    loaded = {}
    problems = []
    for path, edits in EDITS.items():
        if not path.exists():
            problems.append(f"{path}: file not found")
            continue
        raw = path.read_bytes().decode("utf-8")
        crlf = "\r\n" in raw
        src = raw.replace("\r\n", "\n")
        if path == ACCOUNT and MARK in src:
            print("already patched")
            return 0
        for name, kind, a, b, _ in edits:
            if kind == "replace":
                n = src.count(a)
                if n != 1:
                    problems.append(f"{path}: [{name}] anchor found {n} times (need exactly 1)")
            else:
                n1 = src.count(a)
                n2 = src.count(b)
                if n1 != 1 or n2 != 1:
                    problems.append(f"{path}: [{name}] markers found {n1} and {n2} times (need exactly 1 each)")
                elif src.index(a) > src.index(b):
                    problems.append(f"{path}: [{name}] end marker is before start marker")
        loaded[path] = (src, crlf)
    if NEWFILE.exists():
        problems.append(f"{NEWFILE}: already exists")
    if problems:
        print("NOTHING WRITTEN. Problems:")
        for line in problems:
            print(" -", line)
        return 1

    out = {}
    for path, (src, crlf) in loaded.items():
        new = src
        for name, kind, a, b, c in EDITS[path]:
            if kind == "replace":
                new = new.replace(a, b, 1)
            else:
                i = new.index(a)
                j = new.index(b)
                new = new[:i] + c + new[j:]
        if balance(new) != balance(src):
            print(f"NOTHING WRITTEN. Brace/paren balance changed in {path}: {balance(src)} -> {balance(new)}")
            return 1
        out[path] = new.replace("\n", "\r\n") if crlf else new

    if balance(NEW_FILE) != (0, 0):
        print("NOTHING WRITTEN. New file is not balanced:", balance(NEW_FILE))
        return 1

    for path, text in out.items():
        path.write_bytes(text.encode("utf-8"))
        print(f"patched {path} ({len(EDITS[path])} edits)")
    NEWFILE.write_text(NEW_FILE, encoding="utf-8")
    print(f"created {NEWFILE}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
