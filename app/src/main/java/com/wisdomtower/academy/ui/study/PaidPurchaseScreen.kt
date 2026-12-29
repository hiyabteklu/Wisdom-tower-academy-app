package com.wisdomtower.academy.ui.study

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.wisdomtower.academy.data.content.OrderRepository
import com.wisdomtower.academy.data.content.OrderResult
import com.wisdomtower.academy.data.content.PaymentMethods
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCheckDraw
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlinx.coroutines.launch

private enum class PurchaseStep { Offer, Pay, Pending }

private val Gold: Color get() = if (AppThemeMode.isDark) Color(0xFFF5C451) else Color(0xFF8A6410)
private val GoldSoft: Color get() = if (AppThemeMode.isDark) Color(0xFFFFE7AE) else Color(0xFF6E4E08)
private val OnGold: Color get() = if (AppThemeMode.isDark) Color(0xFF1A1204) else Color.White
private val GoldButton: Brush
    get() = Brush.horizontalGradient(
        if (AppThemeMode.isDark) listOf(Color(0xFFFFE29A), Color(0xFFF5C451), Color(0xFFD99E2B))
        else listOf(Color(0xFFA87A16), Color(0xFF8A6410), Color(0xFF6E4E08))
    )

/** What one package is called on screen and what it covers. */
private class PackageInfo(val name: String, val covers: String, val term: String?)

private val ECE_ID = Regex("^ece-y([1-5])-sem-([12])$")

private fun packageInfo(packageId: String): PackageInfo {
    val ece = ECE_ID.matchEntire(packageId)
    if (ece != null) {
        val (year, sem) = ece.destructured
        // Year 3 sells its semesters separately; the other years are one full-year package.
        return if (year == "3") {
            PackageInfo("ECE Year 3 \u00B7 Semester $sem", "Everything for ECE Year 3, Semester $sem", null)
        } else {
            PackageInfo("ECE Year $year", "Everything for ECE Year $year", "Both semesters (full year)")
        }
    }
    val full = "Both semesters (full year)"
    return when {
        packageId.startsWith("grade-") -> {
            val grade = "Grade " + packageId.removePrefix("grade-")
            PackageInfo(grade, "Everything for $grade", full)
        }
        packageId == "freshman" -> PackageInfo("Freshman", "Everything for your Freshman year", full)
        packageId == "remedial" -> PackageInfo("Remedial", "Everything for the Remedial program", full)
        packageId == "uat" -> PackageInfo("UAT", "Your complete UAT preparation", null)
        packageId == "gat" -> PackageInfo("GAT", "Your complete GAT preparation", null)
        packageId == "coc" -> PackageInfo("COC", "Your complete COC preparation", null)
        packageId == "exit-exam" -> PackageInfo("Exit Exam", "Your complete Exit Exam preparation", null)
        else -> PaymentMethods.packageName(packageId).let { PackageInfo(it, "Everything in $it", null) }
    }
}

/** No counts of questions or game sets: they grow every day. */
private fun benefits(packageId: String, term: String?): List<Pair<ImageVector, String>> {
    val list = mutableListOf<Pair<ImageVector, String>>()
    if (term != null) list += Icons.Filled.CalendarMonth to term
    list += Icons.Filled.PlayCircle to "Detailed, quality animated videos"
    list += Icons.Filled.Description to "Short notes and Life Saver PDFs"
    list += Icons.Filled.Style to "Flashcards"
    list += Icons.Filled.Quiz to "Question bank"
    list += Icons.Filled.EditNote to "Exams"
    list += Icons.Filled.SportsEsports to "2 games"
    list += Icons.Filled.AutoAwesome to "AI tutor"
    list += Icons.Filled.Build to "10+ advanced productivity tools, free"
    if (packageId == "freshman") list += Icons.Filled.Check to "COC ያለ ተጨማሪ ክፍያ"
    if (packageId == "grade-12") list += Icons.Filled.Check to "EUEE ጥያቄዎች ያለ ተጨማሪ ክፍያ"
    return list
}

/**
 * Native purchase flow: Offer, Pay, Pending. With [itemTitle] it sells one Extras item instead of a package.
 * The top bar and the main button stay on screen; only the middle scrolls, so short phones keep every button.
 */
@Composable
internal fun PaidPurchaseScreen(
    packageId: String,
    price: Double,
    onClose: () -> Unit,
    itemTitle: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = packageInfo(packageId)
    val name = itemTitle ?: info.name
    val amount = if (price % 1.0 == 0.0) "%,d".format(price.toLong()) else "%,.2f".format(price)

    var step by remember { mutableStateOf(PurchaseStep.Offer) }
    var methodId by remember { mutableStateOf(PaymentMethods.all.first().id) }
    var transactionRef by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var copiedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(packageId) {
        if (OrderRepository.hasPending(packageId)) step = PurchaseStep.Pending
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) picked = uri
    }

    fun submit() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val result = OrderRepository.submit(context, packageId, price, methodId, transactionRef.trim(), picked)
            busy = false
            when (result) {
                is OrderResult.Success -> step = PurchaseStep.Pending
                is OrderResult.Failure -> error = result.message
            }
        }
    }

    // read outside the dialog: inside it the insets can be wrong and cut off the bottom button
    val bars = WindowInsets.systemBars.asPaddingValues()
    val top = maxOf(bars.calculateTopPadding(), 28.dp)
    val bottom = maxOf(bars.calculateBottomPadding(), 24.dp)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { w ->
                w.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
            }
        }
        val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            AtmosphereBackground(modifier = Modifier.fillMaxSize())
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(top = top, bottom = maxOf(bottom, keyboard))) {
                val compact = maxHeight < 700.dp
                val narrow = maxWidth < 340.dp
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step == PurchaseStep.Pay) {
                            IconButton(onClick = { step = PurchaseStep.Offer }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = WisdomInk)
                            }
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                        Row(
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (i in 0..2) {
                                Box(
                                    Modifier.weight(1f).height(4.dp).clip(CircleShape)
                                        .background(if (i <= step.ordinal) Gold else WisdomBorderWhite)
                                )
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Filled.Close, "Close", tint = WisdomInk)
                        }
                    }

                    key(step) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (step) {
                                PurchaseStep.Offer -> if (itemTitle != null) {
                                    ExclusiveOffer(itemTitle, "ETB $amount")
                                } else {
                                    Hero(info, amount, compact, narrow)
                                    GoldCard {
                                        for ((icon, text) in benefits(packageId, info.term)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(icon, null, tint = Gold, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(12.dp))
                                                Text(text, fontSize = 14.sp, color = WisdomInk, modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                PurchaseStep.Pay -> {
                                    Text(
                                        "To unlock $name",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = WisdomInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Price(amount, if (narrow) 32 else if (compact) 36 else 44)
                                    GoldCard {
                                        Instruction(1, "Send exactly ETB $amount to one account below.")
                                        Instruction(2, "Attach the screenshot or type the transaction ID.")
                                        Instruction(3, "Tap Submit. We approve it in a few minutes.")
                                    }
                                    for (method in PaymentMethods.all) {
                                        val selected = method.id == methodId
                                        val shape = RoundedCornerShape(18.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(shape)
                                                .background(WisdomGlassFill)
                                                .background(if (selected) Gold.copy(alpha = 0.10f) else Color.Transparent)
                                                .border(
                                                    if (selected) 2.dp else 1.dp,
                                                    if (selected) Gold else WisdomBorderWhite,
                                                    shape
                                                )
                                                .clickable { methodId = method.id }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BankLogo(method.logoAsset, method.shortLabel)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(method.shortLabel, fontSize = 12.sp, color = WisdomMuted)
                                                Text(method.accountValue, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = WisdomInk)
                                                Text(method.accountName, fontSize = 12.sp, color = WisdomMuted)
                                            }
                                            IconButton(onClick = {
                                                performWisdomHaptic(view, WisdomHaptic.Tick)
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("account", method.accountValue))
                                                methodId = method.id
                                                copiedId = method.id
                                            }) {
                                                Icon(
                                                    if (copiedId == method.id) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                                    "Copy account number",
                                                    tint = Gold
                                                )
                                            }
                                        }
                                    }
                                    AttachButton(attached = picked != null) { picker.launch("image/*") }
                                    OutlinedTextField(
                                        value = transactionRef,
                                        onValueChange = { transactionRef = it.take(60) },
                                        label = { Text("Or transaction ID") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = WisdomInk,
                                            unfocusedTextColor = WisdomInk,
                                            focusedBorderColor = Gold,
                                            unfocusedBorderColor = WisdomBorderWhite,
                                            cursorColor = Gold,
                                            focusedLabelColor = Gold,
                                            unfocusedLabelColor = WisdomMuted
                                        )
                                    )
                                    Text(PaymentMethods.INQUIRIES, fontSize = 12.sp, color = WisdomMuted, textAlign = TextAlign.Center)
                                    error?.let { Text(it, fontSize = 13.sp, color = WisdomAccentRose) }
                                }

                                PurchaseStep.Pending -> {
                                    Spacer(Modifier.height(if (compact) 20.dp else 56.dp))
                                    WisdomCheckDraw(color = Gold, size = 72.dp, strokeWidth = 4.dp)
                                    Text("Request received", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Gold)
                                    Text(
                                        "We will unlock $name after we approve your payment, usually in a few minutes.",
                                        fontSize = 15.sp,
                                        color = WisdomInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Price(amount, 32)
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        when (step) {
                            PurchaseStep.Offer -> GoldButtonBar("Unlock $name", true, false) { step = PurchaseStep.Pay }
                            PurchaseStep.Pay -> GoldButtonBar(
                                "Submit",
                                transactionRef.isNotBlank() || picked != null,
                                busy
                            ) { submit() }
                            PurchaseStep.Pending -> GoldButtonBar("Done", true, false, onClose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(info: PackageInfo, amount: String, compact: Boolean, narrow: Boolean) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomGlassFill)
            .background(Brush.verticalGradient(listOf(Gold.copy(alpha = 0.22f), Color.Transparent)))
            .border(1.5.dp, Brush.linearGradient(listOf(Gold, Gold.copy(alpha = 0.15f), Gold)), shape)
            .padding(horizontal = 16.dp, vertical = if (compact) 16.dp else 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.WorkspacePremium, null, tint = Gold, modifier = Modifier.size(if (compact) 36.dp else 52.dp))
        Text("PREMIUM ACCESS", fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.ExtraBold, color = Gold, textAlign = TextAlign.Center)
        Text(
            info.name,
            fontSize = if (compact) 24.sp else 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WisdomInk,
            textAlign = TextAlign.Center
        )
        Text(info.covers, fontSize = 13.sp, color = WisdomMuted, textAlign = TextAlign.Center)
        Price(amount, if (narrow) 34 else if (compact) 44 else 56)
    }
}

@Composable
private fun Price(amount: String, size: Int) {
    Row {
        Text(
            "ETB",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Gold,
            modifier = Modifier.alignByBaseline()
        )
        Spacer(Modifier.width(8.dp))
        Text(
            amount,
            fontSize = size.sp,
            lineHeight = (size + 6).sp,
            fontWeight = FontWeight.Black,
            color = GoldSoft,
            modifier = Modifier.alignByBaseline()
        )
    }
}

@Composable
private fun GoldCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomGlassFill)
            .border(1.dp, Gold.copy(alpha = 0.35f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
private fun Instruction(number: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(24.dp).clip(CircleShape).background(Gold),
            contentAlignment = Alignment.Center
        ) {
            Text(number.toString(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = OnGold)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 14.sp, color = WisdomInk, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AttachButton(attached: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Gold.copy(alpha = if (attached) 0.18f else 0.08f))
            .border(1.5.dp, Gold.copy(alpha = if (attached) 1f else 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (attached) Icons.Filled.CheckCircle else Icons.Filled.AttachFile, null, tint = Gold)
        Spacer(Modifier.width(10.dp))
        Text(
            if (attached) "Screenshot attached \u00B7 Change" else "Attach screenshot",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = WisdomInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun GoldButtonBar(text: String, enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(GoldButton, alpha = if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(color = OnGold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = OnGold, textAlign = TextAlign.Center)
        }
    }
}

/** The bank logo from `assets/images/banks/`; initials on white when the file is not packed. */
@Composable
private fun BankLogo(asset: String, label: String) {
    val context = LocalContext.current
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open(asset).use { stream ->
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
            }
        }.getOrNull()
    }
    Box(
        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = label, modifier = Modifier.fillMaxSize().padding(5.dp))
        } else {
            Text(label.take(2).uppercase(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF020617))
        }
    }
}
