#!/usr/bin/env python3
"""Lab workspace: sliding tab pill, one-step back, manuals and guides inside tabs, no second headers.
Run from the repo root."""
import sys
if "Lab3Place" in open("app/src/main/java/com/wisdomtower/academy/ui/lab3/Lab3Screen.kt", encoding="utf-8").read():
    sys.exit("Already applied.")
import re
J='app/src/main/java/com/wisdomtower/academy/ui/'
def edit(path, pairs):
    s=open(J+path).read()
    for a,b,*n in pairs:
        c=s.count(a); assert c==(n[0] if n else 1),(path,a,c); s=s.replace(a,b)
    open(J+path,'w').write(s)

d=J+'lab3/Lab3Dock.kt'
s=open(d).read()
a=s.index("/** The app's pill navigation"); b=s.index('/**\n * Full opaque screen for one dock')
s=s[:a]+'''/** The app's pill navigation for the lab: five tabs, and the pill slides to the open one. */
@Composable
fun Lab3Dock(selected: Int?, onSelect: (Int?) -> Unit) {
    val isDark = AppThemeMode.isDark
    val trackBacking = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
    val activeFill = WisdomCyan.copy(alpha = if (isDark) 0.20f else 0.14f)
    val activeBorder = WisdomCyan.copy(alpha = 0.65f)
    val current = selected?.plus(1) ?: 0
    val pos by animateFloatAsState(current.toFloat(), WisdomMotion.SettleSpring, label = "labPill")
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(56.dp)
            .background(trackBacking, CircleShape)
            .border(1.dp, WisdomGlassBorder, CircleShape)
            .padding(4.dp)
    ) {
        val at = pos.coerceIn(0f, (Tabs.size - 1).toFloat())
        // The open tab is 2.2 slots wide; widths move smoothly while the pill travels.
        val weights = List(Tabs.size) { 1f + 1.2f * (1f - abs(at - it)).coerceAtLeast(0f) }
        val unit = maxWidth / weights.sum()
        val first = at.toInt().coerceAtMost(Tabs.size - 2)
        val part = at - first
        val left = unit * (weights.take(first).sum() + part * weights[first])
        val width = unit * (weights[first] * (1f - part) + weights[first + 1] * part)
        Box(
            Modifier
                .offset(x = left)
                .width(width)
                .fillMaxHeight()
                .background(activeFill, CircleShape)
                .border(1.dp, activeBorder, CircleShape)
        )
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Tabs.forEachIndexed { i, (label, icon) ->
                val on = i == current
                Row(
                    Modifier
                        .weight(weights[i])
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onSelect(if (i == 0) null else i - 1) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, label, tint = if (on) WisdomCyan else Lab2Colors.secondary)
                    if (on) {
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = WisdomCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

'''+s[b:]
a=s.index('        Row(\n            Modifier.fillMaxWidth().padding(vertical = 8.dp),'); b=s.index('        if (tab == 2 && totalSelected')
s=s[:a]+s[b:]
def rep(x,y):
    global s
    assert s.count(x)==1,x; s=s.replace(x,y)
rep('''    iecSymbols: Boolean = false,
    onClose: () -> Unit = {},
''','''    iecSymbols: Boolean = false,
    listState: LazyListState,
''')
rep('''            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)''','''            .padding(horizontal = 16.dp)''')
rep('''        LazyColumn(
            Modifier.fillMaxSize(),
''','''        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
''')
rep('contentPadding = PaddingValues(bottom = 24.dp)','contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)')
for imp in ['import androidx.compose.material.icons.automirrored.filled.ArrowBack\n']: rep(imp,'')
rep('import androidx.compose.foundation.ExperimentalFoundationApi\n','''import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
''')
rep('import androidx.compose.foundation.lazy.LazyColumn\n','''import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
''')
rep('import com.wisdomtower.academy.ui.theme.WisdomGlassFill\n','''import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomMotion
''')
rep('import java.util.Locale\n','import java.util.Locale\nimport kotlin.math.abs\n')
open(d,'w').write(s)

S='lab3/Lab3Screen.kt'
edit(S,[
('''private const val VIRTUAL_FGEN_ID = "__lab3_fgen__"
''','''private const val VIRTUAL_FGEN_ID = "__lab3_fgen__"

/** One step in the workspace: a dock tab (null = the board) and the manual or guide open on it. */
private data class Lab3Place(val tab: Int? = null, val docKind: String? = null, val docKey: String? = null)
'''),
('''    var dockTab by remember { mutableStateOf<Int?>(null) }
''','''    var place by remember { mutableStateOf(Lab3Place()) }
    val trail = remember { mutableStateListOf<Lab3Place>() }
    val dockTab = place.tab
    val listStates = remember { List(4) { LazyListState() } }
    fun go(next: Lab3Place) {
        if (next == place) return
        trail.add(place)
        if (trail.size > 30) trail.removeAt(0)
        place = next
    }
    fun goBack() {
        place = if (trail.isEmpty()) Lab3Place() else trail.removeAt(trail.lastIndex)
    }
    fun openDoc(tab: Int, kind: String, key: String) = go(Lab3Place(tab, kind, key))
'''),
('''    BackHandler(enabled = showLibrary || showScopeSheet || dockTab != null || editor.selectedPartIds.isNotEmpty()) {''',
 '''    BackHandler(
        enabled = showLibrary || showScopeSheet || place != Lab3Place() || trail.isNotEmpty() ||
            editor.selectedPartIds.isNotEmpty()
    ) {'''),
('''            dockTab != null -> dockTab = null
            else -> editor.clearMultiSelect()''','''            dockTab == null && editor.selectedPartIds.isNotEmpty() -> editor.clearMultiSelect()
            else -> goBack()'''),
('''        replaceMode = false
        dockTab = null
    }''','''        replaceMode = false
        go(Lab3Place())
    }'''),
('''            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().then(''','''            Box(Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.fillMaxSize().clipToBounds().then('''),
('''                        onReplace = {''','''                        onReplace = {'''),
('''                        Lab3RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Exit lab") {
                            controller.pause()
                            onExit()
                        }''','''                        Lab3RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Back") {
                            if (trail.isNotEmpty()) {
                                goBack()
                            } else {
                                controller.pause()
                                onExit()
                            }
                        }'''),
('''                        onOpenPartDoc = onOpenPartDoc,
                        onReplace''','''                        onOpenPartDoc = { openDoc(2, "part", it) },
                        onReplace'''),
])
s=open(J+S).read()
a=s.index('            // Tapping the open section again returns to the board.'); b=s.index('        if (showScopeSheet && sim.scopeState.visible) {')
s=s[:a]+'''
            // Tabs, manuals and guides fill the space above the dock, so the dock stays in reach.
            val request = place.docKey?.let { key ->
                when (place.docKind) {
                    "part" -> LabManualCatalog.component(key)?.let { LabDocRequest.Part(it) }
                    "instrument" -> LabManualCatalog.instrument(key)?.let { LabDocRequest.Instrument(it) }
                    "example" -> LabExperiments.byId(key)?.let { LabDocRequest.Example(it) }
                    else -> null
                }
            }
            if (request != null) {
                LabDocScreen(
                    request = request,
                    iecSymbols = circuit.settings.iecSymbols,
                    onTryExample = { id -> LabExperiments.byId(id)?.let(::loadExperiment) },
                    onBack = ::goBack,
                    embedded = true
                )
            } else dockTab?.let { tab ->
                Lab3DockSheet(
                    tab = tab,
                    iecSymbols = circuit.settings.iecSymbols,
                    listState = listStates[tab],
                    onInstrument = { openDoc(0, "instrument", it) },
                    onExample = ::loadExperiment,
                    onGuide = { openDoc(1, "example", it.id) },
                    onComponent = { openDoc(2, "part", it) },
                    onImportComponents = { types ->
                        val (cx, cy) = viewport.centerGridCell()
                        vm.addPartsBatch(types, cx, cy, viewport::findNearestFreeSpot)
                        go(Lab3Place())
                    },
                    onSaved = { file ->
                        LabStore.load(context, file.fileName)?.let {
                            editor.cancelAll()
                            vm.loadCircuit(it, file.fileName, null)
                            go(Lab3Place())
                        }
                    }
                )
            }
            }
            Lab3Dock(dockTab) { go(Lab3Place(it)) }
        }
'''+s[b:]
def rep(x,y,n=1):
    global s
    assert s.count(x)==n,(x,s.count(x)); s=s.replace(x,y)
rep('''                onOpenPartDoc = onOpenPartDoc,
                onOpenInstrumentDoc = onOpenInstrumentDoc,
                onOpenExampleDoc = onOpenExampleDoc,
                onClose = {''','''                onOpenPartDoc = { openDoc(2, "part", it) },
                onOpenInstrumentDoc = { openDoc(0, "instrument", it) },
                onOpenExampleDoc = { openDoc(1, "example", it.id) },
                onClose = {''')
rep('import androidx.compose.foundation.layout.statusBarsPadding\n','''import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
''')
rep('import androidx.compose.runtime.mutableIntStateOf\n','''import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
''')
rep('import com.wisdomtower.academy.data.lab.PartCatalog\n','''import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
''')
rep('import com.wisdomtower.academy.ui.lab.LabExperiment\n','''import com.wisdomtower.academy.ui.lab.LabDocRequest
import com.wisdomtower.academy.ui.lab.LabDocScreen
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
''')
open(J+S,'w').write(s)

D='lab/LabDocScreen.kt'
s=open(J+D).read()
rep('''    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }''','''    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Shown inside a workspace tab: no top bar and no system insets, the lab dock stays below. */
    embedded: Boolean = false
) {
    BackHandler { onBack() }''')
rep('''            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {''','''            .then(
                if (embedded) Modifier
                else Modifier.windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)
            )
    ) {''')
rep('''        // Native top bar with sharp circuit symbol (no scaling distortion)
        Row(''','''        // Native top bar with sharp circuit symbol (no scaling distortion)
        if (!embedded) Row(''')
open(J+D,'w').write(s)

edit('lab2/Lab2LibraryDrawer.kt',[('''        // Header + close button
        Row(''','''        // Only replace mode needs a title; system back closes the library.
        if (replaceMode) Row(''')])
