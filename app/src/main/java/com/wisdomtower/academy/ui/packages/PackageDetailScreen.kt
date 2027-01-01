package com.wisdomtower.academy.ui.packages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape

// Electrical & Computer Engineering (website-reference/src/data/special-packages.ts: name "Electrical & Computer
// Engineering", yearLabel "Year 3", semesters "Semester 1" / "Semester 2" with their own cover pictures).
private const val ECE_PACKAGE_NAME = "Electrical & Computer Engineering"
// Year 3 label (LOCKED). Years 1 and 2 take their label from EceTreeData.kt (E2, docs/ECE_STATUS.md).
private const val ECE_YEAR_LABEL = "Year 3"

// One course card on the ECE course list. Year 3 fills it from NativeSpecialCourse (picture + path unchanged);
// Years 1, 2, 4, 5 fill it from EceTreeCourse (image = a code cover from EceCourseCovers.kt, [code] is set).
private data class EceCourseCard(
    val title: String,
    val image: String?,
    val path: String,
    val code: String? = null
)

private data class EceSemesterEntry(
    val id: String,
    val label: String,
    val image: String,
    val courses: List<EceCourseCard>,
    val streams: List<EceTreeStream> = emptyList()
)

private fun List<NativeSpecialCourse>.toEceCards(): List<EceCourseCard> =
    map { EceCourseCard(it.title, it.assetImage, it.path) }

// ECE-FIX-C2: Year 3 semester covers go through the helper (ece-y3-sem-N.jpg first, old ece-sem-N.jpg fallback).
// Computed on demand (not a top-level val) so the asset listing is read when the screen is used, not at class load.
private fun eceYear3SemesterEntries(): List<EceSemesterEntry> = listOf(
    EceSemesterEntry("sem-1", "Semester 1", eceSemesterCover(3, 1), ECE_SEM1_COURSES.toEceCards()),
    EceSemesterEntry("sem-2", "Semester 2", eceSemesterCover(3, 2), ECE_SEM2_COURSES.toEceCards())
)

/** The Year 1 / 2 / 4 / 5 data for a package id like "ece-y1-sem-1"; null for Year 3 ("ece-y3-sem-N") and anything else. */
private fun eceTreeYearFor(pkgId: String): EceTreeYear? =
    ECE_TREE_YEARS.firstOrNull { pkgId.startsWith("ece-${it.id}-") }

private fun eceYearLabelFor(pkgId: String): String =
    eceTreeYearFor(pkgId)?.label ?: ECE_YEAR_LABEL

/** Semester cards for the year of this package. Year 3 (and any unknown ece id) returns the original Year 3 list. */
private fun eceSemesterEntriesFor(pkgId: String): List<EceSemesterEntry> {
    val treeYear = eceTreeYearFor(pkgId) ?: return eceYear3SemesterEntries()
    // Tree year ids look like "y1".."y5"; an unknown id keeps the Year 3 code-cover fallback.
    val yearNo = treeYear.id.removePrefix("y").toIntOrNull() ?: 3
    return treeYear.semesters.map { sem ->
        val semNo = if (sem.id == "sem-1") 1 else 2
        EceSemesterEntry(
            id = sem.id,
            label = sem.label,
            image = eceSemesterCover(yearNo, semNo),
            // CODE COVERS (2026-11-27): every course of Years 1, 2, 4, 5 gets a code cover, like the Year 3 cards.
            courses = sem.courses.map { EceCourseCard(it.title, eceCourseCover(it.id, it.title), it.path, it.code) },
            streams = sem.streams
        )
    }
}

/**
 * Package page (shared [OpenCard] cards in a TWO-column grid; headings from the website pages, see git history of
 * this file for the full wording notes: Freshman, Secondary Curriculum grades, Remedial, ECE semesters -> courses,
 * Entrance Questions streams -> subjects -> years).
 *
 * COMPACT HEADER (owner request 2026-10-22): no round back button and no big title block (it looked like a website
 * and wasted vertical space). The top of the page is ONE small muted line that names where the student is (the page
 * title of the current level only, no eyebrow, no duplicate texts). Going back = the phone back key / gesture:
 * [BackHandler] goes up one drill-down level first (ECE semester, Entrance subject / stream), then the app's own
 * back handling leaves the package. The "Subjects" label is gone too (the cards speak for themselves).
 * The unused parameters are kept so the caller in MainActivity.kt does not change.
 *
 * NO PRICES HERE (owner order 2026-10-23): the app stays clean. A price appears only in the "Package required"
 * pop-up when a locked chapter is tapped (Telegram build, `docs/TELEGRAM_PAID_BUILD_PLAN.md`).
 *
 * ECE-FIX-B (2026-11-23) made the courses of Years 1, 2, 4, 5 and the stream chooser narrow [EceCourseRow] rows.
 * REVERSED 2026-11-27 (owner request, with CODE COVERS): every ECE course and stream card, in every year, is the same
 * two-column [OpenCard] grid with a code cover ([eceCourseCover], [eceStreamCover]) as Year 3. [EceCourseRow] is no
 * longer used here (the file is kept, nothing was deleted).
 */
@Composable
fun PackageDetailScreen(
    pkg: NativePackage,
    onBack: () -> Unit,
    onOpenSubjectWorkspace: (title: String, subtitle: String, path: String) -> Unit,
    onStartLearning: (String) -> Unit,
    onUnlock: (String) -> Unit,
    isLoggedIn: Boolean = false,
    backEnabled: Boolean = true, // BACKFIX-S7
    modifier: Modifier = Modifier
) {
    val toastContext = androidx.compose.ui.platform.LocalContext.current
    val isFreshman = pkg.id == "freshman"
    val isEce = pkg.id.startsWith("ece")
    val isGrade = pkg.group == "grades"
    val isRemedial = pkg.id == "remedial"
    val isEntrance = pkg.id == ENTRANCE_PACKAGE_ID
    val isUat = pkg.id == "uat"
    val isCoc = pkg.id == "coc"
    val hasSubjectList = isFreshman || isEce || isGrade || isRemedial || isEntrance

    val yearKey = remember(pkg.id) {
        if (isEce) eceTreeYearFor(pkg.id)?.id ?: "y3" else pkg.id
    }

    // Entrance Questions drill-down state (stream -> subject), keyed by pkg.id so state never leaks across packages
    var streamId by rememberSaveable(pkg.id) { mutableStateOf<String?>(null) }
    var subjectId by rememberSaveable(pkg.id) { mutableStateOf<String?>(null) }
    val stream = if (isEntrance) ENTRANCE_STREAMS.firstOrNull { it.id == streamId } else null
    val subject = stream?.subjects?.firstOrNull { it.id == subjectId }

    // ECE drill-down state (semester cards -> stream chooser -> courses), keyed by pkg.id and yearKey so state never leaks
    var eceSemesterId by rememberSaveable(pkg.id, yearKey) { mutableStateOf<String?>(null) }
    var eceStreamId by rememberSaveable(pkg.id, yearKey) { mutableStateOf<String?>(null) }
    val eceYearLabel = if (isEce) eceYearLabelFor(pkg.id) else ECE_YEAR_LABEL
    val eceSemesters = if (isEce) eceSemesterEntriesFor(pkg.id) else emptyList()
    val eceSemester = if (isEce) eceSemesters.firstOrNull { it.id == eceSemesterId } else null
    val eceStream = eceSemester?.streams?.firstOrNull { it.id == eceStreamId }

    val goBack: () -> Unit = {
        when {
            subject != null -> subjectId = null
            stream != null -> {
                subjectId = null
                streamId = null
            }
            eceStream != null -> eceStreamId = null
            eceSemester != null -> {
                eceStreamId = null
                eceSemesterId = null
            }
            else -> onBack()
        }
    }
    BackHandler(
        enabled = backEnabled && (
            subject != null ||
                stream != null ||
                eceStream != null ||
                eceSemester != null
            )
    ) { goBack() } // BACKFIX-S7

    // ONE small line: where am I (current level only)
    val pageTitle: String = when {
        isFreshman -> "Freshman courses"
        isGrade -> "Grade ${pkg.id.removePrefix("grade-")}"
        isEce && eceStream != null -> "${eceStream.label} · ${eceSemester?.label.orEmpty()} · $eceYearLabel"
        isEce && eceSemester != null -> "${eceSemester.label} \u00B7 $eceYearLabel"
        isEce -> "$ECE_PACKAGE_NAME \u00B7 $eceYearLabel"
        isEntrance && subject != null -> subject.name
        isUat -> "University Admission Test"
        isCoc -> "Certificate of Competency"
        isEntrance && stream != null -> stream.label
        isEntrance -> "Entrance Questions"
        else -> pkg.name
    }

    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val slidePx = with(LocalDensity.current) { 28.dp.roundToPx() }
    val drillDepth = when {
        isEce && eceStream != null -> 2
        isEce && eceSemester != null -> 1
        isEntrance && subject != null -> 2
        isEntrance && stream != null -> 1
        else -> 0
    }
    val drillStateKey = "${pkg.id}|${eceSemesterId.orEmpty()}|${eceStreamId.orEmpty()}|${streamId.orEmpty()}|${subjectId.orEmpty()}|$drillDepth"

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        AnimatedContent(
            targetState = drillStateKey to drillDepth,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val forward = targetState.second >= initialState.second
                    (slideInHorizontally(tween(220, delayMillis = 90, easing = WisdomMotion.EnterEasing)) {
                        if (forward) slidePx else -slidePx
                    } + fadeIn(tween(220, delayMillis = 90, easing = WisdomMotion.EnterEasing))) togetherWith
                        fadeOut(tween(90, easing = WisdomMotion.ExitEasing))
                }
            },
            label = "packageDrillTransition",
            modifier = Modifier.fillMaxSize()
        ) { (shownKey, _) ->
            // This layer draws the level it was created for, also while it fades out.
            val parts = shownKey.split("|")
            val eceSemester = eceSemesters.firstOrNull { it.id == parts[1] }
            val eceStream = eceSemester?.streams?.firstOrNull { it.id == parts[2] }
            val stream = if (isEntrance) ENTRANCE_STREAMS.firstOrNull { it.id == parts[3] } else null
            val subject = stream?.subjects?.firstOrNull { it.id == parts[4] }
            val heading = remember { pageTitle }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = metrics.sideMargin, end = metrics.sideMargin, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
            ) {
                item(key = "page_heading") {
                    Text(
                        text = heading,
                        fontSize = metrics.semesterTitleSp,
                        fontWeight = FontWeight.SemiBold,
                        color = WisdomMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

            if (isFreshman) {
                item(key = "gpa_calculator") {
                    GpaCalculatorCard()
                }
            }

            // ── Freshman: all subjects (the website has no stream/semester filters) ──
            if (isFreshman) {
                item(key = "subjects_label") { SubjectsLabel() }
                openGrid("freshman", FRESHMAN_SUBJECTS) { subject ->
                    OpenCard(subject.name, subject.assetImage) {
                        onOpenSubjectWorkspace(subject.name, "Freshman Program · Subject", subject.path)
                    }
                }
            }

            // ── ECE: first the semester cover cards, then the courses of the chosen semester (Year 1 to 5) ──
            // Every level below is the same two-column OpenCard grid with a code cover, in every year (2026-11-27).
            if (isEce) {
                if (eceSemester == null) {
                    openGrid("ece_semesters", eceSemesters) { sem ->
                        OpenCard(sem.label, sem.image) {
                            eceStreamId = null
                            eceSemesterId = sem.id
                        }
                    }
                } else if (eceSemester.streams.isNotEmpty() && eceStream == null) {
                    // Stream chooser (Year 4 Semester 2, Year 5): one cover card per stream
                    openGrid("ece_streams_${eceSemester.id}", eceSemester.streams) { st ->
                        OpenCard(st.label, eceStreamCover(st.label)) { eceStreamId = st.id }
                    }
                } else if (eceStream != null) {
                    openGrid("ece_sc_${eceSemester.id}_${eceStream.id}", eceStream.courses) { course ->
                        OpenCard(course.title, eceCourseCover(course.id, course.title)) {
                            if (course.id == "eceg5271") {
                                android.widget.Toast.makeText(toastContext, "Under development", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                onOpenSubjectWorkspace(
                                    course.title,
                                    "ECE $eceYearLabel · ${eceSemester.label} · ${eceStream.label}",
                                    course.path
                                )
                            }
                        }
                    }
                } else {
                    // Courses of the chosen semester; each course cover is drawn from its id.
                    openGrid("ece_courses_${eceSemester.id}", eceSemester.courses) { course ->
                        OpenCard(course.title, course.image) {
                            onOpenSubjectWorkspace(
                                course.title,
                                "ECE $eceYearLabel · ${eceSemester.label}",
                                course.path
                            )
                        }
                    }
                }
            }

            // ── Grades 9–12 (subject covers drawn from grade and subject ids) ──
            if (isGrade) {
                val gradeSubjects = when (pkg.id) {
                    "grade-9" -> GRADE_9_SUBJECTS
                    "grade-10" -> GRADE_10_SUBJECTS
                    "grade-11" -> GRADE_11_SUBJECTS
                    "grade-12" -> GRADE_12_SUBJECTS
                    else -> emptyList()
                }
                item(key = "subjects_label") { SubjectsLabel() }
                openGrid("grade", gradeSubjects) { gSubject ->
                    OpenCard(gSubject.name, gSubject.image) {
                        onOpenSubjectWorkspace(
                            "${gSubject.name} (Grade ${gSubject.grade})",
                            "Grade ${gSubject.grade} Curriculum",
                            gSubject.path
                        )
                    }
                }
            }

            // ── Entrance Questions: streams -> subjects -> years ──
            if (isEntrance) {
                if (stream == null) {
                    openGrid("entrance_streams", ENTRANCE_STREAMS) { s ->
                        OpenCard(s.label, s.image) {
                            subjectId = null
                            streamId = s.id
                        }
                    }
                } else if (subject == null) {
                    openGrid("entrance_subjects", stream.subjects) { sub ->
                        OpenCard(sub.name, sub.image) { subjectId = sub.id }
                    }
                } else {
                    item(key = "entrance_years_label") { SubjectsLabel("Exam year") }
                    openGrid("entrance_years", ENTRANCE_YEARS) { year ->
                        OpenCard(year, entranceYearCover(year)) {
                            onOpenSubjectWorkspace(
                                "${subject.name} $year",
                                "Entrance Questions · ${stream.label}",
                                entranceYearPath(stream.id, subject.id, year)
                            )
                        }
                    }
                }
            }

            // ── Remedial ──
            if (isRemedial) {
                item(key = "subjects_label") { SubjectsLabel() }
                openGrid("remedial", REMEDIAL_SUBJECTS) { subject ->
                    OpenCard(subject.name, subject.assetImage) {
                        onOpenSubjectWorkspace(subject.name, "Remedial Program", subject.path)
                    }
                }
            }

            // UAT has four purpose-built hubs, matching website-reference/docs/UAT-HUBS.md.
            // Hub artwork is generated from each card id by CodeCover.
            if (isUat) {
                item(key = "uat_facts") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("100 questions", "150 minutes", "Computer-based").forEach { fact ->
                            Text(
                                text = fact,
                                color = WisdomInk,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).background(WisdomAccentEmerald.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                item(key = "uat_hubs_label") { SubjectsLabel("Learning Hubs") }
                val uatHubs = listOf(
                    Triple("Tips", codeCoverUri("uat-hubs/tips"), "/academy/uat/tips"),
                    Triple("Revision Notes", codeCoverUri("uat-hubs/revision-notes"), "/academy/uat/revision-notes"),
                    Triple("Previous Exams", codeCoverUri("uat-hubs/previous-exams"), "/academy/uat/previous-exams"),
                    Triple("Resources", codeCoverUri("uat-hubs/resources"), "/academy/uat/resources")
                )
                openGrid("uat_hubs", uatHubs) { hub ->
                    OpenCard(hub.first, hub.second) {
                        onOpenSubjectWorkspace(hub.first, "UAT Learning Hub", hub.third)
                    }
                }
            }

            // COC offers Natural and Social streams, each opening straight into its two native hubs (Question Banks, Life Savers).
            if (isCoc) {
                item(key = "coc_stream_label") { SubjectsLabel("Choose your stream") }
                val cocStreams = listOf(
                    Triple("Natural Science", codeCoverUri("coc/natural"), "/academy/coc/natural"),
                    Triple("Social Science", codeCoverUri("coc/social"), "/academy/coc/social")
                )
                openGrid("coc_streams", cocStreams) { stream ->
                    OpenCard(stream.first, stream.second) {
                        onOpenSubjectWorkspace(stream.first, "Certificate of Competency", stream.third)
                    }
                }
            }

            // Other packages that still use the generic one-card landing.
            if (!hasSubjectList && !isUat && !isCoc) {
                openGrid("package", listOf(pkg)) { p ->
                    OpenCard(p.name, p.assetImage) {
                        onOpenSubjectWorkspace(p.name, "Academy Package", p.path)
                    }
                }
            }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}

/** Section label. The default "Subjects" label is no longer drawn (compact header, 2026-10-22). */
@Composable
private fun SubjectsLabel(text: String = "Subjects") {
    if (text == "Subjects") return
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = WisdomMuted,
        letterSpacing = 1.5.sp
    )
}
