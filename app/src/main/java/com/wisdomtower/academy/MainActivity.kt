package com.wisdomtower.academy

import com.wisdomtower.academy.ui.theme.WisdomPopupFill

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ServiceWorkerController
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.wisdomtower.academy.ui.lab.LabHost
import com.wisdomtower.academy.ui.lab.LabViewModel
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import com.wisdomtower.academy.fcm.AcademyFirebaseMessagingService
import com.wisdomtower.academy.fcm.FcmTokenRegistrar
import com.wisdomtower.academy.ui.account.AccountScreen
import com.wisdomtower.academy.ui.guides.GuidesScreen
import com.wisdomtower.academy.ui.home.HomeScreen
import com.wisdomtower.academy.ui.learning.LearningScreen
import com.wisdomtower.academy.ui.packages.PackagesScreen
import com.wisdomtower.academy.ui.packages.PackageDetailScreen
import com.wisdomtower.academy.ui.study.StudyWorkspaceScreen
import com.wisdomtower.academy.ui.study.contentScopePath
import com.wisdomtower.academy.ui.study.NativeTutorScreen
import com.wisdomtower.academy.ui.study.NativeCalculatorScreen
import com.wisdomtower.academy.ui.study.NativeTimerScreen
import com.wisdomtower.academy.ui.study.NativePlannerScreen
import com.wisdomtower.academy.ui.study.NativeNotebookScreen
import com.wisdomtower.academy.ui.study.NativeTargetsScreen
import com.wisdomtower.academy.ui.study.NativeStatusScreen
import com.wisdomtower.academy.ui.packages.NativePackage
import com.wisdomtower.academy.ui.packages.CATALOG_PACKAGES
import com.wisdomtower.academy.ui.settings.SettingsScreen
import com.wisdomtower.academy.ui.drawer.AboutScreen
import com.wisdomtower.academy.ui.competition.CompetitionsHubScreen
import com.wisdomtower.academy.ui.drawer.ContactScreen
import com.wisdomtower.academy.ui.drawer.FaqScreen
import com.wisdomtower.academy.ui.drawer.PrivacyScreen
import com.wisdomtower.academy.ui.drawer.TermsScreen
import com.wisdomtower.academy.ui.theme.WisdomNavy
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AppUiScale
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalUiScale
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCard
import com.wisdomtower.academy.ui.theme.WisdomCardBorder
import com.wisdomtower.academy.ui.theme.WisdomCardBorderSubtle
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomCyanDark
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import com.wisdomtower.academy.ui.theme.appBackdrop
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.unscaled
import com.wisdomtower.academy.ui.theme.WisdomTabLayer
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.ui.notifications.NotificationsScreen
import com.wisdomtower.academy.data.repository.AcademyRepository
import com.wisdomtower.academy.data.repository.NotificationRepository
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.wisdomtower.academy.data.update.UpdateRepository
import com.wisdomtower.academy.data.update.UpdateCheckResult
import com.wisdomtower.academy.data.update.AppRelease
import com.wisdomtower.academy.ui.update.UpdatePrompt
import com.wisdomtower.academy.ui.update.UpdateCheckBlocked
import kotlinx.coroutines.flow.first
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.PaddingValues
import android.webkit.SslErrorHandler
import android.net.http.SslError
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wisdomtower.academy.ui.theme.MyApplicationTheme
import com.wisdomtower.academy.ui.theme.WisdomPushLayer
import com.wisdomtower.academy.ui.theme.WisdomGrowLayer
import com.wisdomtower.academy.ui.theme.wisdomDialogEnter
import com.wisdomtower.academy.ui.theme.wisdomStaggerIn
import com.wisdomtower.academy.ui.theme.wisdomPressScale
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Unified native tokens mirroring the live website (wisdom.* palette)
// D4: day mode shell. These are GETTERS now (they were read once at class load and never followed the day / night
// switch). Night values are exactly the old literals; day values come from the Ivory & Navy tokens.
private fun dayNight(night: Color, day: Color): Color = if (AppThemeMode.isDark) night else day
private val ShellOverlayIvory = Color(0xEBF8F5EE) // day overlays (bars, nav, drawer, dialogs): 92 percent frosted ivory
private val BarBg: Color get() = WisdomNavy // night 060B15, same as before
private val Accent: Color get() = WisdomCyan // night 22E0FF, day deep teal-cyan
private val AccentDark: Color get() = WisdomCyanDark // night 00C4E6
private val CardSurface: Color get() = dayNight(Color(0x660C1424), WisdomCard) // night: the old glass-like card surface
private val CardBorder: Color get() = WisdomCardBorder // night 3322E0FF, same as before
private val CardBorderSubtle: Color get() = dayNight(Color(0x1F22E0FF), WisdomCardBorderSubtle) // hairline quiet divider
private val SurfaceColor: Color get() = CardSurface
private val Muted: Color get() = dayNight(Color(0xFF94A3B8), WisdomMuted)
private val TextPrimary: Color get() = dayNight(Color(0xFFF8FAFC), WisdomTextPrimary)
private val DarkOnCyan: Color get() = WisdomDarkOnCyan // night 070D17, day white on the teal pills
private val BarGlass: Color get() = dayNight(Color.White.copy(alpha = 0.04f), ShellOverlayIvory)
private val BarDivider: Color get() = dayNight(Color.White.copy(alpha = 0.08f), WisdomBorderWhite)

private const val OFFLINE_ASSET = "file:///android_asset/offline.html"
// Direct 200 URL (eliminates 308 redirect round-trip delay)
private const val SITE = "https://www.wisdom-tower-academy.live/"
private const val MIN_SPLASH_DISPLAY_MS = 1200L

private fun isSameSiteOrigin(urlA: String?, urlB: String?): Boolean {
    if (urlA.isNullOrBlank() || urlB.isNullOrBlank()) return false
    val hostA = try { Uri.parse(urlA).host?.lowercase() ?: "" } catch (_: Exception) { "" }
    val hostB = try { Uri.parse(urlB).host?.lowercase() ?: "" } catch (_: Exception) { "" }
    if (hostA.isEmpty() || hostB.isEmpty()) return false
    fun isWta(h: String) = h.contains("wisdom-tower-academy.live") || h.contains("wisdomtower.tech")
    return (hostA == hostB) || (isWta(hostA) && isWta(hostB))
}

private const val SOFT_NAV_JS =
    "(function(targetUrl){try{" +
        "if(!targetUrl||window.location.protocol==='file:')return 'fallback';" +
        "var cur=window.location.href;" +
        "if(cur===targetUrl)return 'noop';" +
        "var path=targetUrl;" +
        "try{" +
            "var curU=new URL(window.location.href);" +
            "var tgtU=new URL(targetUrl,window.location.origin);" +
            "path=tgtU.pathname+tgtU.search+tgtU.hash;" +
            "if((curU.pathname.replace(/\\/$/,'')||'/')===(tgtU.pathname.replace(/\\/$/,'')||'/')&&curU.search===tgtU.search){" +
                "return 'noop';" +
            "}" +
        "}catch(_){}" +
        "try{" +
            "window.dispatchEvent(new CustomEvent('wta-navigate',{detail:{path:path,url:targetUrl}}));" +
        "}catch(_){}" +
        "if(typeof window.__wtaNavigate==='function'){" +
            "try{var r=window.__wtaNavigate(path);if(r===true||r==='ok')return 'ok';}catch(_){}" +
        "}" +
        "if(window.next&&window.next.router&&typeof window.next.router.push==='function'){" +
            "try{window.next.router.push(path);return 'ok';}catch(_){}" +
        "}" +
        "try{" +
            "var existing=document.querySelector('a[href=\"'+path+'\"],a[href=\"'+targetUrl+'\"]');" +
            "if(existing){existing.click();return 'ok';}" +
        "}catch(_){}" +
        "return 'fallback';" +
    "}catch(e){return 'fallback';}})"

private const val CRITICAL_CHROME_STYLE =
    "<style id=\"wta-critical-hide\">" +
    "html,body{background-color:transparent!important;color-scheme:dark!important;}" +
    "header:not([data-ai-tutor-header]),header:not([data-ai-tutor-header]).fixed.top-0,header:not([data-ai-tutor-header])[data-site-header],.site-header,[data-site-header],[role=\"banner\"]:not([data-ai-tutor-header])," +
    "nav[aria-label=\"Main\"],nav.hidden.md\\:flex,.site-nav,.site-navigation,[data-site-nav]," +
    "body > footer,footer.site-footer,[data-site-footer],[role=\"contentinfo\"],footer:not([data-ai-tutor-root] footer)," +
    ".hide-on-app,.app-hidden,[data-hide-on-app],[data-hide-app],.web-only,[data-web-only]," +
    "#nprogress,.nprogress,#nprogress .bar,[data-nprogress],#nextjs-toploader,.nextjs-toploader," +
    "nextjs-portal,[data-nextjs-dialog-overlay],[data-nextjs-toast]," +
    "header:not([data-ai-tutor-header]) button[aria-label*=\"menu\" i],button[aria-label*=\"menu\" i],.mobile-menu,[data-mobile-menu]," +
    "nav[aria-label*=\"mobile\" i],[data-bottom-nav],.bottom-nav,nav.fixed.bottom-0," +
    "img.wta-img-broken,img:not([src]),img[src=\"\"]" +
    "{display:none!important;visibility:hidden!important;height:0!important;max-height:0!important;overflow:hidden!important;opacity:0!important;pointer-events:none!important;margin:0!important;padding:0!important;}" +
    "div:has(#wt-ai-tutor-input){bottom:0!important;}" +
    "[data-ai-tutor-root] footer,#wt-ai-tutor-input,[role=\"dialog\"] footer" +
    "{display:block!important;visibility:visible!important;height:auto!important;max-height:none!important;opacity:1!important;pointer-events:auto!important;}" +
    "</style>"

private const val EARLY_HIDE_CHROME_JS =
    "(function(){try{" +
        "if(window.location.protocol==='file:')return;" +
        "if(document.documentElement){" +
            "document.documentElement.classList.add('wta-native-app','wta-app-mode');" +
            "document.documentElement.setAttribute('data-wta-app','1');" +
            "document.documentElement.style.backgroundColor='transparent';" +
        "}" +
        "if(document.body){" +
            "document.body.classList.add('wta-native-app','wta-app-mode');" +
            "document.body.setAttribute('data-wta-app','1');" +
            "document.body.style.backgroundColor='transparent';" +
        "}" +
        "var id='wta-app-chrome';var s=document.getElementById(id);" +
        "if(!s){s=document.createElement('style');s.id=id;var head=document.head||document.documentElement;if(head){head.insertBefore(s,head.firstChild);}}" +
        "s.textContent='html,body{background-color:transparent!important;color-scheme:dark!important;}header:not([data-ai-tutor-header]),header:not([data-ai-tutor-header]).fixed.top-0,header:not([data-ai-tutor-header])[data-site-header],body > footer,footer.site-footer,[data-site-footer],.site-header,.site-footer,footer:not([data-ai-tutor-root] footer)," +
        "nav[aria-label=\"Main\"],nav.hidden.md\\\\:flex,.site-nav,.site-navigation,[data-site-nav],[role=\"banner\"]:not([data-ai-tutor-header]),[role=\"contentinfo\"]," +
        ".hide-on-app,.app-hidden,[data-hide-on-app],[data-hide-app],.web-only,[data-web-only]," +
        "#nprogress,.nprogress,#nprogress .bar,[data-nprogress],#nextjs-toploader,.nextjs-toploader," +
        "nextjs-portal,[data-nextjs-dialog-overlay],[data-nextjs-toast],header:not([data-ai-tutor-header]) button[aria-label*=\"menu\" i],button[aria-label*=\"menu\" i],.mobile-menu,[data-mobile-menu],nav[aria-label*=\"mobile\" i],[data-bottom-nav],.bottom-nav,nav.fixed.bottom-0,img.wta-img-broken,img:not([src]),img[src=\"\"]," +
        "template[data-dgst]+div,[data-dgst=\"BAILOUT_TO_CLIENT_SIDE_RENDERING\"]+div,body.wta-tool-overlay header:not([data-ai-tutor-header]),body.wta-tool-overlay footer:not([data-ai-tutor-root] footer),html.wta-tool-overlay header:not([data-ai-tutor-header]),html.wta-tool-overlay footer:not([data-ai-tutor-root] footer)" +
        "{display:none!important;visibility:hidden!important;height:0!important;max-height:0!important;overflow:hidden!important;opacity:0!important;pointer-events:none!important;margin:0!important;padding:0!important;}" +
        "div:has(#wt-ai-tutor-input){bottom:0!important;}" +
        "[data-ai-tutor-root] footer,#wt-ai-tutor-input,[role=\"dialog\"] footer" +
        "{display:block!important;visibility:visible!important;height:auto!important;max-height:none!important;opacity:1!important;pointer-events:auto!important;}';" +
    "}catch(e){}})();"

private const val DOCUMENT_START_HIDE_CHROME_JS = EARLY_HIDE_CHROME_JS

private const val NATIVE_CHROME_JS =
    "(function(){try{" +
        "if(window.location.protocol==='file:')return;" +
        "document.documentElement.classList.add('wta-native-app');" +
        "if(document.body){document.body.classList.add('wta-native-app');}" +
        "var id='wta-app-chrome';var s=document.getElementById(id);" +
        "if(!s){s=document.createElement('style');s.id=id;var head=document.head||document.documentElement;if(head){head.insertBefore(s,head.firstChild);}}" +
        "s.textContent='html,body{background-color:transparent!important;color-scheme:dark!important;}' +" +
        "'header:not([data-ai-tutor-header]),header:not([data-ai-tutor-header]).fixed.top-0,header:not([data-ai-tutor-header])[data-site-header],body > footer,footer.site-footer,[data-site-footer],.site-header,.site-footer,footer:not([data-ai-tutor-root] footer),' +" +
        "'nav[aria-label=\"Main\"],nav.hidden.md\\\\:flex,.site-nav,.site-navigation,[data-site-nav],[role=\"banner\"]:not([data-ai-tutor-header]),[role=\"contentinfo\"],' +" +
        "'.hide-on-app,.app-hidden,[data-hide-on-app],[data-hide-app],.web-only,[data-web-only],' +" +
        "'#nprogress,.nprogress,#nprogress .bar,[data-nprogress],#nextjs-toploader,.nextjs-toploader,' +" +
        "'nextjs-portal,[data-nextjs-dialog-overlay],[data-nextjs-toast],' +" +
        "'header:not([data-ai-tutor-header]) button[aria-label*=\"menu\" i],button[aria-label*=\"menu\" i],.mobile-menu,[data-mobile-menu],nav[aria-label*=\"mobile\" i],[data-bottom-nav],.bottom-nav,nav.fixed.bottom-0,' +" +
        "'img.wta-img-broken,img:not([src]),img[src=\"\"]' +" +
        "'{display:none!important;visibility:hidden!important;height:0!important;max-height:0!important;overflow:hidden!important;opacity:0!important;pointer-events:none!important;margin:0!important;padding:0!important;}' +" +
        "'div:has(#wt-ai-tutor-input){bottom:0!important;}' +" +
        "'[data-ai-tutor-root] footer,#wt-ai-tutor-input,[role=\"dialog\"] footer' +" +
        "'{display:block!important;visibility:visible!important;height:auto!important;max-height:none!important;opacity:1!important;pointer-events:auto!important;}';" +
        "var noCopyId='wta-disable-copy';var cs=document.getElementById(noCopyId);" +
        "if(!cs){cs=document.createElement('style');cs.id=noCopyId;document.head?document.head.appendChild(cs):document.documentElement.appendChild(cs);}" +
        "var p=(window.location.pathname||'').toLowerCase();" +
        "var isAuthOrLearning=p.indexOf('/login')!==-1||p.indexOf('/auth')!==-1||p.indexOf('/signin')!==-1||p.indexOf('/sign-in')!==-1||p.indexOf('/signup')!==-1||p.indexOf('/register')!==-1||p.indexOf('password')!==-1||p.indexOf('/account')!==-1||p.indexOf('/learning')!==-1||p.indexOf('/notes')!==-1||p.indexOf('/study')!==-1;" +
        "if(isAuthOrLearning){" +
            "cs.textContent='* { -webkit-user-select:text!important; user-select:text!important; -webkit-touch-callout:default!important; } input,textarea,[contenteditable=\"true\"],.note,.notes { -webkit-user-select:auto!important; user-select:auto!important; }';" +
        "}else{" +
            "cs.textContent=" +
            "'html,body,table,td,th,article,section,main{" +
            "-webkit-user-select:none;user-select:none;}" +
            "a,button,[role=\"button\"],.cursor-pointer,input,textarea,select,p,span,h1,h2,h3,h4,h5,h6{" +
            "-webkit-user-select:auto!important;user-select:auto!important;-webkit-touch-callout:default!important;" +
            "pointer-events:auto!important;touch-action:manipulation!important;-webkit-tap-highlight-color:rgba(0,229,255,0.2)!important;}" +
            "input,textarea,[contenteditable=\"true\"],.note,.notes,[data-notes]{-webkit-user-select:text!important;user-select:text!important;}';" +
        "}" +
        "function cleanSettingsUI(){" +
            "try{" +
                "var curPath=(window.location.pathname||'').toLowerCase();" +
                "if(curPath.indexOf('/settings')===-1)return;" +
                "var nodes=document.querySelectorAll('h1,h2,h3,h4,p,span,button');" +
                "for(var k=0;k<nodes.length;k++){" +
                    "var el=nodes[k];" +
                    "var t=(el.textContent||'').trim().toLowerCase();" +
                    "var isGameSound=t==='game sound'||t==='game sound effects'||t==='game audio volume'||t.indexOf('game sound')!==-1||t.indexOf('educational games and study challenges')!==-1;" +
                    "var isCloudSync=t==='offline data & cloud sync'||t.indexOf('offline data & cloud sync')!==-1||t.indexOf('total cached offline data')!==-1||t==='sync to cloud'||t.indexOf('sync to cloud')!==-1||t.indexOf('cloud synchronization')!==-1||t.indexOf('cached by the app')!==-1;" +
                    "if(isGameSound||isCloudSync){" +
                        "var card=el.closest?el.closest('.rounded-3xl, .rounded-2xl, section, article, div.border'):null;" +
                        "if(card&&card!==document.body&&card!==document.documentElement){" +
                            "card.style.setProperty('display','none','important');" +
                        "}" +
                    "}" +
                "}" +
            "}catch(_){}" +
        "}" +
        "cleanSettingsUI();" +
        "if(!window.__wta_settings_mo&&window.MutationObserver){" +
            "window.__wta_settings_mo=true;" +
            "var mo=new MutationObserver(function(){cleanSettingsUI();});" +
            "mo.observe(document.documentElement,{childList:true,subtree:true});" +
        "}" +
        "if(!window.__wta_settings_cleaner){" +
            "window.__wta_settings_cleaner=true;" +
            "setInterval(cleanSettingsUI,300);" +
        "}" +
        "if(!window.__wta_copy_handler){" +
            "window.__wta_copy_handler=true;" +
            "function isAllowedCopy(el){" +
                "var curP=(window.location.pathname||'').toLowerCase();" +
                "if(curP.indexOf('/login')!==-1||curP.indexOf('/auth')!==-1||curP.indexOf('/signin')!==-1||curP.indexOf('/signup')!==-1||curP.indexOf('/register')!==-1||curP.indexOf('password')!==-1||curP.indexOf('/account')!==-1||curP.indexOf('/learning')!==-1||curP.indexOf('/notes')!==-1||curP.indexOf('/study')!==-1) return true;" +
                "if(!el) return false;" +
                "if(el.tagName==='INPUT'||el.tagName==='TEXTAREA'||el.isContentEditable) return true;" +
                "if(el.closest && el.closest('input,textarea,[contenteditable=\"true\"],.note,.notes,[data-notes],.ql-editor,.DraftEditor-root,form')) return true;" +
                "return false;" +
            "}" +
            "document.addEventListener('copy',function(e){if(isAllowedCopy(e.target))return;e.preventDefault();if(e.clipboardData)e.clipboardData.setData('text/plain','');return false;},true);" +
            "document.addEventListener('cut',function(e){if(isAllowedCopy(e.target))return;e.preventDefault();return false;},true);" +
            "window.addEventListener('error',function(e){" +
                "var m=(e&&e.message)?e.message:'';" +
                "if(m.indexOf('Loading chunk')!==-1||m.indexOf('ChunkLoadError')!==-1){" +
                    "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.showOfflinePage==='function'){" +
                        "window.AndroidOfflineVault.showOfflinePage();" +
                    "}" +
                "}" +
            "});" +
            "window.addEventListener('unhandledrejection',function(e){" +
                "var r=e?(String(e.reason||'')):'';" +
                "if(r.indexOf('Loading chunk')!==-1||r.indexOf('ChunkLoadError')!==-1){" +
                    "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.showOfflinePage==='function'){" +
                        "window.AndroidOfflineVault.showOfflinePage();" +
                    "}" +
                "}" +
            "});" +
            "function checkRawErrors(){" +
                "try{" +
                    "var p=(window.location.pathname||'').toLowerCase();" +
                    "var h=(window.location.href||'').toLowerCase();" +
                    "if(p.indexOf('/offline')!==-1||h.indexOf('/offline')!==-1){" +
                        "if(navigator.onLine===false){" +
                            "if(document.documentElement)document.documentElement.style.display='none';" +
                            "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.showOfflinePage==='function'){" +
                                "window.AndroidOfflineVault.showOfflinePage();return;" +
                            "}else{location.replace('file:///android_asset/offline.html');return;}" +
                        "}" +
                    "}" +
                    "var text=(document.body&&document.body.innerText)?document.body.innerText:'';" +
                    "if(!text)text=(document.body&&document.body.textContent)?document.body.textContent:'';" +
                    "var isFatalError=text.indexOf('Loading chunk')!==-1||" +
                        "text.indexOf('ChunkLoadError')!==-1||" +
                        "text.indexOf('TEMPORARY DISPLAY ISSUE')!==-1||" +
                        "text.indexOf('Temporary Display Issue')!==-1||" +
                        "text.indexOf('Application error: a client-side exception')!==-1||" +
                        "text.indexOf('ERR_INTERNET_DISCONNECTED')!==-1||" +
                        "text.indexOf('ERR_CONNECTION_REFUSED')!==-1||" +
                        "text.indexOf('ERR_NAME_NOT_RESOLVED')!==-1;" +
                    "if(isFatalError&&navigator.onLine===false){" +
                        "if(document.documentElement)document.documentElement.style.display='none';" +
                        "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.showOfflinePage==='function'){" +
                            "window.AndroidOfflineVault.showOfflinePage();" +
                        "}else{location.replace('file:///android_asset/offline.html');}" +
                    "}" +
                "}catch(_){}" +
            "}" +
            "checkRawErrors();" +
            "if(!window.__wta_err_obs&&window.MutationObserver){" +
                "window.__wta_err_obs=new MutationObserver(checkRawErrors);" +
                "window.__wta_err_obs.observe(document.documentElement||document.body,{childList:true,subtree:true,characterData:true});" +
            "}" +
        "}" +
        "if(!window.__wta_route_monitor){" +
            "window.__wta_route_monitor=true;" +
            "window.addEventListener('popstate',function(){" +
                "cleanSettingsUI();" +
                "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.notifyLoadingFinished==='function'){" +
                    "window.AndroidOfflineVault.notifyLoadingFinished();" +
                "}" +
            "});" +
        "}" +
        "}catch(e){}})();"

private const val AI_TUTOR_CHROME_JS =
    "(function(){try{" +
        "if(window.location.protocol==='file:')return;" +
        "window.__wtaOverlay=true;" +
        "document.documentElement.classList.add('wta-native-app');" +
        "document.documentElement.classList.add('wta-tool-overlay');" +
        "document.documentElement.classList.add('wta-standalone-tool');" +
        "if(document.body){" +
            "document.body.classList.add('wta-native-app');" +
            "document.body.classList.add('wta-tool-overlay');" +
            "document.body.classList.add('wta-standalone-tool');" +
        "}" +
        "try{sessionStorage.setItem('wta-native-app','1');localStorage.setItem('wta-native-app','1');}catch(_){}" +
        "var styleId='wta-ai-tutor-style';" +
        "var st=document.getElementById(styleId);" +
        "if(!st){" +
            "st=document.createElement('style');" +
            "st.id=styleId;" +
            "(document.head||document.documentElement).appendChild(st);" +
        "}" +
        "st.textContent=" +
            "'[data-ai-tutor-header],header[data-ai-tutor-header],.ai-tutor-header,[data-tool-header],header:not([data-ai-tutor-header]),header.fixed.top-0,header[data-site-header],.site-header,[data-site-header],[role=\"banner\"],header button[aria-label*=\"menu\" i]{display:none!important;visibility:hidden!important;height:0!important;max-height:0!important;overflow:hidden!important;margin:0!important;padding:0!important;pointer-events:none!important;opacity:0!important;}' +" +
            "'body > footer,footer.site-footer,[data-site-footer],[role=\"contentinfo\"],.site-footer,footer:not([data-ai-tutor-root] footer){display:none!important;visibility:hidden!important;height:0!important;max-height:0!important;overflow:hidden!important;margin:0!important;padding:0!important;pointer-events:none!important;opacity:0!important;}' +" +
            "'template[data-dgst]+div,[data-dgst=\"BAILOUT_TO_CLIENT_SIDE_RENDERING\"]+div,.wta-route-loader,[data-wta-spinner],[data-nextjs-loading]{display:none!important;visibility:hidden!important;height:0!important;}' +" +
            "'body.wta-tool-overlay header,html.wta-tool-overlay header,body.wta-tool-overlay [data-ai-tutor-header],html.wta-tool-overlay [data-ai-tutor-header]{display:none!important;visibility:hidden!important;height:0!important;overflow:hidden!important;}' +" +
            "'body.wta-tool-overlay footer:not([data-ai-tutor-root] footer),html.wta-tool-overlay footer:not([data-ai-tutor-root] footer){display:none!important;}' +" +
            "'div[data-ai-tutor-root]{display:flex!important;visibility:visible!important;}' +" +
            "'[data-ai-tutor-root] footer{display:block!important;visibility:visible!important;height:auto!important;max-height:none!important;opacity:1!important;pointer-events:auto!important;}' +" +
            "'#wt-ai-tutor-input{font-size:16px!important;color:#FFFFFF!important;caret-color:#00E5FF!important;background-color:#060B17!important;visibility:visible!important;opacity:1!important;}';" +
        "function syncAiTutorChrome(){" +
            "try{" +
                "var nodes=document.querySelectorAll('template[data-dgst]+div,h2,p,.wta-route-loader');" +
                "for(var k=0;k<nodes.length;k++){" +
                    "var el=nodes[k];" +
                    "var txt=(el.textContent||'').trim();" +
                    "if(txt.indexOf('Loading Learning Suite')!==-1||txt.indexOf('Opening your Wisdom Tower study')!==-1){" +
                        "var c=el.closest?el.closest('.relative,div'):null;" +
                        "if(c&&c!==document.body&&c!==document.documentElement){c.style.setProperty('display','none','important');}" +
                    "}" +
                "}" +
                "var inputEl=document.getElementById('wt-ai-tutor-input');" +
                "if(inputEl&&!inputEl.__wta_kb_bound){" +
                    "inputEl.__wta_kb_bound=true;" +
                    "function keepVisible(){" +
                        "requestAnimationFrame(function(){" +
                            "try{inputEl.scrollIntoView({block:'nearest',behavior:'smooth'});}catch(_){}" +
                        "});" +
                    "}" +
                    "inputEl.addEventListener('focus',function(){keepVisible();setTimeout(keepVisible,150);setTimeout(keepVisible,350);});" +
                    "inputEl.addEventListener('input',keepVisible);" +
                    "if(window.visualViewport){window.visualViewport.addEventListener('resize',keepVisible);}" +
                "}" +
                "var closeBtns=document.querySelectorAll('button[aria-label*=\"close\" i],button:has(svg.lucide-x)');" +
                "for(var c=0;c<closeBtns.length;c++){" +
                    "var cb=closeBtns[c];" +
                    "if(!cb.__wta_close_bound){" +
                        "cb.__wta_close_bound=true;" +
                        "cb.addEventListener('click',function(e){" +
                            "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.returnToStudyPage==='function'){" +
                                "e.preventDefault();e.stopPropagation();" +
                                "window.AndroidOfflineVault.returnToStudyPage();" +
                            "}else if(window.AndroidBridge&&typeof window.AndroidBridge.closeOverlay==='function'){" +
                                "e.preventDefault();e.stopPropagation();" +
                                "window.AndroidBridge.closeOverlay();" +
                            "}else if(window.Android&&typeof window.Android.closeOverlay==='function'){" +
                                "e.preventDefault();e.stopPropagation();" +
                                "window.Android.closeOverlay();" +
                            "}" +
                        "},true);" +
                    "}" +
                "}" +
            "}catch(_){}" +
        "}" +
        "syncAiTutorChrome();" +
        "if(!window.__wta_tutor_mo&&window.MutationObserver){" +
            "window.__wta_tutor_mo=true;" +
            "var tmo=new MutationObserver(syncAiTutorChrome);" +
            "tmo.observe(document.documentElement||document.body,{childList:true,subtree:true});" +
        "}" +
        "if(!window.__wta_tutor_timer){" +
            "window.__wta_tutor_timer=setInterval(syncAiTutorChrome,300);" +
        "}" +
        "if(!window.__wta_close_ev_listener){" +
            "window.__wta_close_ev_listener=true;" +
            "window.addEventListener('wta-close-tool',function(){" +
                "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.returnToStudyPage==='function'){" +
                    "window.AndroidOfflineVault.returnToStudyPage();" +
                "}else if(window.AndroidBridge&&typeof window.AndroidBridge.closeOverlay==='function'){" +
                    "window.AndroidBridge.closeOverlay();" +
                "}else if(window.Android&&typeof window.Android.closeOverlay==='function'){" +
                    "window.Android.closeOverlay();" +
                "}" +
            "});" +
        "}" +
    "}catch(e){}})();"

private const val PRECACHE_AND_UNBLOCK_JS =
    "(function(){try{" +
        "function unblockImgs(){" +
            "var imgs=document.querySelectorAll('img');" +
            "for(var i=0;i<imgs.length;i++){" +
                "var img=imgs[i];" +
                "if(img.getAttribute('loading')==='lazy'){img.removeAttribute('loading');}" +
                "if(img.getAttribute('fetchpriority')==='low'){img.removeAttribute('fetchpriority');}" +
                "img.setAttribute('decoding','async');" +
            "}" +
        "}" +
        "unblockImgs();" +
        "if(!window.__wta_img_observer&&window.MutationObserver){" +
            "window.__wta_img_observer=new MutationObserver(function(){unblockImgs();});" +
            "window.__wta_img_observer.observe(document.body||document.documentElement,{childList:true,subtree:true});" +
        "}" +
        "if('serviceWorker' in navigator&&navigator.serviceWorker.controller){" +
            "var links=document.querySelectorAll('a[href^=\"/\"],a[href*=\"wisdom-tower-academy.live\"]');" +
            "var urls=[];" +
            "for(var j=0;j<Math.min(links.length,15);j++){" +
                "var h=links[j].href;" +
                "if(h&&!h.includes('#')&&!h.includes('logout')&&urls.indexOf(h)===-1)urls.push(h);" +
            "}" +
            "if(urls.length>0){" +
                "navigator.serviceWorker.controller.postMessage({type:'PRECACHE_URLS',urls:urls});" +
            "}" +
        "}" +
    "}catch(e){}})();"

private const val BOOK_PAGE_HELPERS_JS =
    "(function(){try{" +
        "if(!window.__wta_route_hook){" +
            "window.__wta_route_hook=true;" +
            "function syncRoute(){" +
                "try{" +
                    "var p=window.location.pathname||'';" +
                    "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.onRouteChanged==='function'){" +
                        "window.AndroidOfflineVault.onRouteChanged(p);" +
                    "}" +
                "}catch(e){}" +
            "}" +
            "var _ps=history.pushState;" +
            "history.pushState=function(){" +
                "var ret=_ps.apply(this,arguments);" +
                "syncRoute();" +
                "return ret;" +
            "};" +
            "var _rs=history.replaceState;" +
            "history.replaceState=function(){" +
                "var ret=_rs.apply(this,arguments);" +
                "syncRoute();" +
                "return ret;" +
            "};" +
            "window.addEventListener('popstate',syncRoute);" +
            "syncRoute();" +
        "}" +
        "if(!window.__wta_download_click_hook){" +
            "window.__wta_download_click_hook=true;" +
            "var _wta_download_in_flight=false;" +
            "document.addEventListener('click',function(e){" +
                "try{" +
                    "var t=e.target;" +
                    "var btn=t.closest?t.closest('button'):null;" +
                    "if(!btn)return;" +
                    "var bt=(btn.textContent||'').trim();" +
                    "if(bt.indexOf('Download')===-1)return;" +
                    "var u=window.__wta_current_pdf_url||'';" +
                    "if(!u){" +
                        "var links=document.querySelectorAll('a[href*=\".pdf\"],a[href*=\"/api/content/pdf\"],button[data-url],a[href*=\"/pdf\"]');" +
                        "for(var i=0;i<links.length;i++){" +
                            "var h=links[i].getAttribute('href')||links[i].getAttribute('data-url')||'';" +
                            "if(h){u=h;break;}" +
                        "}" +
                    "}" +
                    "var isCached=false;" +
                    "if(u&&window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.isPdfCached==='function'){" +
                        "isCached=window.AndroidOfflineVault.isPdfCached(u);" +
                    "}" +
                    "if(isCached){" +
                        "e.preventDefault();" +
                        "e.stopPropagation();" +
                        "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.openCachedPdf==='function'){" +
                            "window.AndroidOfflineVault.openCachedPdf(u);" +
                        "}else if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.markDownloadStarted==='function'){" +
                            "window.AndroidOfflineVault.markDownloadStarted(u);" +
                        "}" +
                        "return;" +
                    "}" +
                    "if(_wta_download_in_flight)return;" +
                    "_wta_download_in_flight=true;" +
                    "setTimeout(function(){_wta_download_in_flight=false;},8000);" +
                    "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.markDownloadStarted==='function'){" +
                        "window.AndroidOfflineVault.markDownloadStarted(u);" +
                    "}" +
                "}catch(err){}" +
            "},true);" +
        "}" +
    "}catch(e){}})();"

private const val DETECT_AND_RECOVER_JS =
    "(function(){try{" +
        "if(window.location.protocol==='file:')return;" +
        "function repairImage(img){" +
            "try{" +
                "if(!img||img.__wta_repaired)return;" +
                "var src=img.getAttribute('src')||'';" +
                "if(!src||src.indexOf('data:')===0||src.indexOf('blob:')===0)return;" +
                "img.__wta_repaired=true;" +
                "img.classList.add('wta-img-broken');" +
                "img.style.setProperty('visibility','hidden','important');" +
                "img.style.setProperty('opacity','0','important');" +
                "if(img.parentElement){img.parentElement.classList.add('wta-img-fallback');}" +
            "}catch(_){}" +
        "}" +
        "if(!window.__wta_err_bound){" +
            "window.__wta_err_bound=true;" +
            "window.addEventListener('error',function(e){" +
                "var t=e.target;" +
                "if(t&&t.tagName==='IMG'){" +
                    "repairImage(t);" +
                "}" +
            "},true);" +
        "}" +
    "}catch(e){}})();"

private const val STUDY_TIMER_BRIDGE_JS =
    "(function(){try{" +
        "function checkFocusTimer(){" +
            "try{" +
                "var raw=localStorage.getItem('wt_focus_timer_v1');" +
                "if(!raw){" +
                    "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.syncStudyTimer==='function'){" +
                        "window.AndroidOfflineVault.syncStudyTimer(false,0,0,'');" +
                    "}else if(window.AndroidBridge&&typeof window.AndroidBridge.syncStudyTimer==='function'){" +
                        "window.AndroidBridge.syncStudyTimer(false,0,0,'');" +
                    "}" +
                    "return;" +
                "}" +
                "var s=JSON.parse(raw);" +
                "var now=Date.now();" +
                "var isRunning=Boolean(s.running&&s.endAt&&s.endAt>now);" +
                "var rem=isRunning?Math.max(0,Math.ceil((s.endAt-now)/1000)):0;" +
                "var tot=s.totalSec||1500;" +
                "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.syncStudyTimer==='function'){" +
                    "window.AndroidOfflineVault.syncStudyTimer(isRunning,rem,tot,'Study Timer');" +
                "}else if(window.AndroidBridge&&typeof window.AndroidBridge.syncStudyTimer==='function'){" +
                    "window.AndroidBridge.syncStudyTimer(isRunning,rem,tot,'Study Timer');" +
                "}" +
            "}catch(_){}" +
        "}" +
        "window.__wta_checkFocusTimer=checkFocusTimer;" +
        "if(window.__wta_timer_bridge_hooked){try{window.__wta_checkFocusTimer();}catch(_){}return;}" +
        "window.__wta_timer_bridge_hooked=true;" +
        "window.addEventListener('wt-focus-timer',checkFocusTimer);" +
        "window.addEventListener('storage',function(e){if(e.key==='wt_focus_timer_v1')checkFocusTimer();});" +
        "window.addEventListener('wta-study-timer-control',function(e){" +
            "try{" +
                "var act=(e.detail&&e.detail.action)?e.detail.action:'';" +
                "var raw=localStorage.getItem('wt_focus_timer_v1');" +
                "var s=raw?JSON.parse(raw):null;" +
                "if(!s)return;" +
                "var now=Date.now();" +
                "if(act==='pause'){" +
                    "var left=(s.running&&s.endAt)?Math.max(0,Math.ceil((s.endAt-now)/1000)):(s.leftWhenPaused||0);" +
                    "s.running=false;s.endAt=null;s.leftWhenPaused=left;" +
                    "localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));" +
                    "window.dispatchEvent(new CustomEvent('wt-focus-timer'));" +
                "}else if(act==='resume'){" +
                    "var left=(s.leftWhenPaused&&s.leftWhenPaused>0)?s.leftWhenPaused:(s.totalSec||1500);" +
                    "s.running=true;s.endAt=now+(left*1000);" +
                    "localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));" +
                    "window.dispatchEvent(new CustomEvent('wt-focus-timer'));" +
                "}else if(act==='stop'||act==='close'){" +
                    "s.running=false;s.endAt=null;s.leftWhenPaused=s.totalSec||1500;" +
                    "localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));" +
                    "window.dispatchEvent(new CustomEvent('wt-focus-timer'));" +
                "}" +
            "}catch(_){}" +
        "});" +
        "setInterval(checkFocusTimer,1000);" +
        "checkFocusTimer();" +
    "}catch(e){}})();"

private const val AUTH_BRIDGE_JS =
    "(function(){try{" +
        "function syncAuth(){" +
            "try{" +
                "var raw=localStorage.getItem('wt-academy-auth-v1');" +
                "if(window.AndroidOfflineVault&&typeof window.AndroidOfflineVault.syncAuthSession==='function'){" +
                    "window.AndroidOfflineVault.syncAuthSession(raw||'');" +
                "}else if(window.AndroidBridge&&typeof window.AndroidBridge.syncAuthSession==='function'){" +
                    "window.AndroidBridge.syncAuthSession(raw||'');" +
                "}" +
            "}catch(_){}" +
        "}" +
        "syncAuth();" +
        "if(!window.__wta_auth_bridge_bound){" +
            "window.__wta_auth_bridge_bound=true;" +
            "window.addEventListener('storage',function(e){if(e.key==='wt-academy-auth-v1'||e.key===null)syncAuth();});" +
            "window.addEventListener('wta-auth-change',syncAuth);" +
            "setInterval(syncAuth,2000);" +
        "}" +
    "}catch(e){}})();"

private enum class UpdateGateState { Checking, Ready, Mandatory, Unavailable }

class MainActivity : ComponentActivity() {

    private val pendingNotificationUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        extractNotificationUrl(intent)
        val splash = installSplashScreen()
        var keepSplash = true
        splash.setKeepOnScreenCondition { keepSplash }
        // M7-motion: the system splash fades and grows a little into the app instead of vanishing in one frame
        splash.setOnExitAnimationListener(object : androidx.core.splashscreen.SplashScreen.OnExitAnimationListener {
            override fun onSplashScreenExit(splashScreenViewProvider: androidx.core.splashscreen.SplashScreenViewProvider) {
                splashScreenViewProvider.view.animate()
                    .alpha(0f)
                    .scaleX(1.06f)
                    .scaleY(1.06f)
                    .setDuration(260L)
                    .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction { splashScreenViewProvider.remove() }
                    .start()
            }
        })
        super.onCreate(savedInstanceState)
        AppUiScale.init(this)
        AuthStateManager.init(this)
        NotificationRepository.init(this) // P15-native-notifications
        NotificationRepository.refreshNotifications()
        AcademyRepository.refreshCatalog()
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        // Sensitive student screens apply FLAG_SECURE only while they are visible.
        // Admin export renders a fresh image from authorized result data; it does not capture the app window.
        enableEdgeToEdge()
        val navy = AndroidColor.parseColor("#060B15")
        @Suppress("DEPRECATION")
        window.statusBarColor = navy
        @Suppress("DEPRECATION")
        window.navigationBarColor = AndroidColor.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.navigationBarDividerColor = AndroidColor.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = false
        setContent {
            MyApplicationTheme {
                // The app remains behind this gate until release metadata is checked.
                val updateContext = LocalContext.current
                val updateLifecycleOwner = LocalLifecycleOwner.current
                var updateRelease by remember { mutableStateOf<AppRelease?>(null) }
                var updateGateState by remember { mutableStateOf(UpdateGateState.Checking) }
                var gateOpenEarly by remember { mutableStateOf(false) }
                var lastUpdateCheckAt by remember { mutableStateOf(0L) }
                var updateCheckRunning by remember { mutableStateOf(false) }

                val checkUpdate: suspend (Boolean) -> Unit = { force ->
                    val now = System.currentTimeMillis()
                    if (!updateCheckRunning && (force || now - lastUpdateCheckAt >= 60L * 60L * 1000L)) {
                        updateCheckRunning = true
                        lastUpdateCheckAt = now
                        val wasAlreadyReady = updateGateState == UpdateGateState.Ready || gateOpenEarly
                        if (!wasAlreadyReady) updateGateState = UpdateGateState.Checking
                        try {
                            when (val result = UpdateRepository.checkLatest(updateContext)) {
                                is UpdateCheckResult.Published -> {
                                    val release = result.release
                                    if (release.isForced) {
                                        updateRelease = release
                                        updateGateState = UpdateGateState.Mandatory
                                    } else {
                                        updateRelease = null
                                        updateGateState = UpdateGateState.Ready
                                    }
                                }
                                UpdateCheckResult.NoPublishedRelease -> {
                                    updateRelease = null
                                    updateGateState = UpdateGateState.Ready
                                }
                                UpdateCheckResult.Unavailable -> {
                                    updateRelease = null
                                    updateGateState = if (wasAlreadyReady) {
                                        UpdateGateState.Ready
                                    } else {
                                        UpdateGateState.Unavailable
                                    }
                                }
                            }
                        } finally {
                            updateCheckRunning = false
                        }
                    }
                }

                // Release the Android system splash as soon as the first Compose gate frame
                // has been drawn. MainScreen's onReady callback is not reached while the
                // mandatory-update/checking screens are shown.
                // Silent check: keep the system splash up to 1.5 s while the check runs. If it is slow,
                // open the app anyway (fail open); a later forced-update result still shows the prompt.
                LaunchedEffect(Unit) {
                    launch { checkUpdate(true) }
                    kotlinx.coroutines.withTimeoutOrNull(1500L) {
                        androidx.compose.runtime.snapshotFlow { updateGateState }
                            .first { it != UpdateGateState.Checking }
                    }
                    if (updateGateState == UpdateGateState.Checking) gateOpenEarly = true
                    androidx.compose.runtime.withFrameNanos { }
                    keepSplash = false
                }
                androidx.compose.runtime.DisposableEffect(updateLifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            updateLifecycleOwner.lifecycleScope.launch {
                                checkUpdate(
                                    updateRelease != null || updateGateState == UpdateGateState.Unavailable
                                )
                            }
                        }
                    }
                    updateLifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { updateLifecycleOwner.lifecycle.removeObserver(observer) }
                }

                when (updateGateState) {
                    UpdateGateState.Checking -> if (gateOpenEarly) {
                        MainScreen(
                            onReady = { keepSplash = false },
                            initialNotificationUrl = pendingNotificationUrl.value,
                            onNotificationUrlConsumed = { pendingNotificationUrl.value = null }
                        )
                    } else {
                        AcademyLaunchScreen()
                    }
                    UpdateGateState.Unavailable -> UpdateCheckBlocked(
                        onRetry = {
                            updateLifecycleOwner.lifecycleScope.launch { checkUpdate(true) }
                        }
                    )
                    UpdateGateState.Mandatory -> {
                        val release = updateRelease
                        if (release == null) {
                            UpdateCheckBlocked(
                                onRetry = {
                                    updateLifecycleOwner.lifecycleScope.launch { checkUpdate(true) }
                                }
                            )
                        } else {
                            UpdatePrompt(
                                release = release,
                                onCheckAgain = {
                                    updateLifecycleOwner.lifecycleScope.launch { checkUpdate(true) }
                                }
                            )
                        }
                    }
                    UpdateGateState.Ready -> MainScreen(
                        onReady = { keepSplash = false },
                        initialNotificationUrl = pendingNotificationUrl.value,
                        onNotificationUrlConsumed = { pendingNotificationUrl.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationUrl(intent)
    }

    private fun extractNotificationUrl(intent: Intent?) {
        val target = intent?.getStringExtra(AcademyFirebaseMessagingService.EXTRA_TARGET_URL)
            ?: intent?.getStringExtra("url")
            ?: intent?.getStringExtra("link")
            ?: intent?.getStringExtra("path")
            ?: intent?.dataString
        if (!target.isNullOrBlank()) {
            pendingNotificationUrl.value = FcmTokenRegistrar.resolveTargetUrl(target)
        }
    }

    override fun onResume() {
        super.onResume()
        // Sensitive student screens apply FLAG_SECURE only while they are visible.
        // Admin export renders a fresh image from authorized result data; it does not capture the app window.
    }
}

sealed class BottomNavItem(val title: String, val icon: ImageVector, val url: String) {
    object Home : BottomNavItem("Home", Icons.Filled.Home, "https://www.wisdom-tower-academy.live/")
    object Learning : BottomNavItem("Learning", Icons.AutoMirrored.Filled.MenuBook, "https://www.wisdom-tower-academy.live/learning")
    object Packages : BottomNavItem("Lab", Icons.Filled.Lightbulb, "https://www.wisdom-tower-academy.live/packages")
    object Account : BottomNavItem("Profile", Icons.Filled.Person, "https://www.wisdom-tower-academy.live/account")
    object Settings : BottomNavItem("Settings", Icons.Filled.Settings, "https://www.wisdom-tower-academy.live/settings")
}

private data class MenuLink(
    val label: String,
    val url: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
)

private val overflowMenuLinks = listOf(
    MenuLink("About Academy", "https://www.wisdom-tower-academy.live/about", Icons.Filled.Info),
    MenuLink("Contact & Support", "https://www.wisdom-tower-academy.live/contact", Icons.Outlined.Email),
    MenuLink("FAQ", "https://www.wisdom-tower-academy.live/academy/faq", Icons.AutoMirrored.Outlined.HelpOutline),
    MenuLink("Privacy Policy", "https://www.wisdom-tower-academy.live/privacy", Icons.Outlined.PrivacyTip),
    MenuLink("Terms of Service", "https://www.wisdom-tower-academy.live/terms", Icons.Outlined.Policy)
)

private fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        @Suppress("DEPRECATION")
        val info = cm.activeNetworkInfo
        return info != null && info.isConnected
    } catch (_: Exception) {}
    return false
}

/**
 * Maps a site URL / path to the corresponding bottom nav tab index with 100% precision.
 * Tab 0: Home
 * Tab 1: Learning (/learning, /academy, courses, subjects, books)
 * Tab 2: Packages (/packages, /cart, /checkout, /orders)
 * Tab 3: Account (/account, /login, /signup, /auth, etc.)
 * Tab 4: Settings (/settings)
 * /notifications: preserves currentTab (Architecture rule #6)
 */
private fun tabIndexForUrl(url: String?, currentTab: Int): Int {
    if (url.isNullOrBlank() || url.startsWith("file://")) return currentTab
    val clean = url.trim()
    val path = try {
        val uri = Uri.parse(clean)
        uri.path?.removeSuffix("/")?.lowercase() ?: ""
    } catch (_: Exception) {
        clean.substringBefore("?").substringBefore("#").removeSuffix("/").lowercase()
    }

    if (path.contains("notifications") || clean.contains("/notifications")) {
        return currentTab
    }

    // Tab 4: Settings
    if (path == "/settings" || path.startsWith("/settings/")) {
        return 4
    }

    // Tab 1: Learning
    if (path == "/learning" || path.startsWith("/learning/") ||
        path == "/academy" || path.startsWith("/academy/") ||
        path.contains("learning") || path.contains("academy")
    ) {
        return 1
    }

    // Tab 2: Packages
    if (path == "/packages" || path.startsWith("/packages/") ||
        path == "/cart" || path.startsWith("/cart/") ||
        path == "/orders" || path.startsWith("/orders/") ||
        path.startsWith("/checkout") || path.contains("/checkout/")
    ) {
        return 2
    }

    // Tab 3: Account
    if (path == "/account" || path.startsWith("/account/") ||
        path == "/login" || path.startsWith("/login/") ||
        path == "/signup" || path.startsWith("/signup/") ||
        path == "/register" || path.startsWith("/register/") ||
        path == "/logout" || path.startsWith("/logout/") ||
        path.startsWith("/auth") || path.contains("forgot-password") || path.contains("reset-password")
    ) {
        return 3
    }

    // Tab 0: Home
    if (path.isEmpty() || path == "/" || path == "/home" ||
        path == "/about" || path == "/contact" || path == "/faq" ||
        path == "/privacy" || path == "/terms" ||
        clean == "https://www.wisdom-tower-academy.live" ||
        clean == "https://www.wisdom-tower-academy.live/" ||
        clean == "https://wisdom-tower-academy.live" ||
        clean == "https://wisdom-tower-academy.live/"
    ) {
        return 0
    }

    return currentTab
}

private val mainHandler = Handler(Looper.getMainLooper())

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MainScreen(
    onReady: () -> Unit = {},
    initialNotificationUrl: String? = null,
    onNotificationUrlConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Learning,
        BottomNavItem.Packages,
        BottomNavItem.Account,
        BottomNavItem.Settings
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            FcmTokenRegistrar.checkAndRegisterToken(context)
        }
    }

    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var labOpen by rememberSaveable { mutableStateOf(false) }
    var selectedPackage by remember { mutableStateOf<NativePackage?>(null) }
    // TAB-HIGHLIGHT-2026-10-23: the tab a package page was opened from (0 Home, 1 Learning; tab 2 opens Lab)
    var packageOriginTab by remember { mutableIntStateOf(0) }
    fun markPackageOrigin() {
        if (selectedPackage == null && selectedIndex != 2) packageOriginTab = selectedIndex
    }
    fun leavePackage() {
        selectedPackage = null
        selectedIndex = if (packageOriginTab == 2) 0 else packageOriginTab
        packageOriginTab = 0
    }
    var activeWorkspace by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var activeStudyUrl by remember { mutableStateOf<String?>(null) }
    var activeGuideSlug by remember { mutableStateOf<String?>(null) }
    var activeDrawerScreen by remember { mutableStateOf<String?>(null) }
    var activeStudyTool by remember { mutableStateOf<String?>(null) }
    var showNotifications by remember { mutableStateOf(false) } // P15-native-notifications
    var adminConsoleUrl by remember { mutableStateOf<String?>(null) } // ADMIN-host
    var notificationOpenId by remember { mutableStateOf<String?>(null) } // R6-notif-open
    var showCompetitions by remember { mutableStateOf(false) } // C4-competitions-trophy
    var webView: WebView? by remember { mutableStateOf(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    val currentUser by AuthStateManager.currentUser.collectAsState()
    val currentProfile by AuthStateManager.currentProfile.collectAsState()
    val isLoggedIn by AuthStateManager.isLoggedIn.collectAsState()
    val catalogPackages by AcademyRepository.packages.collectAsState()
    val unreadNotifCount by NotificationRepository.unreadCount.collectAsState()

    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTutor) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTutor = false
        activeStudyTool = "tutor"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingCalculator) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingCalculator = false
        activeStudyTool = "calculator"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTimer) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTimer = false
        activeStudyTool = "timer"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingPlanner) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingPlanner = false
        activeStudyTool = "planner"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingNotebook) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingNotebook = false
        activeStudyTool = "notes"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTargets) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingTargets = false
        activeStudyTool = "targets"
    }
    if (com.wisdomtower.academy.ui.study.NativeToolRequests.pendingStatus) {
        com.wisdomtower.academy.ui.study.NativeToolRequests.pendingStatus = false
        activeStudyTool = "status"
    }

    LaunchedEffect(isLoggedIn, currentUser?.id) {
        NotificationRepository.refreshNotifications(currentUser?.id, currentUser?.email)
    }

    // Instant cold-start and process-death network validation
    val isInitiallyOnline = isOnline(context)
    var lastTargetUrl by remember { mutableStateOf(initialNotificationUrl?.takeIf { it.isNotBlank() } ?: SITE) }

    // Loading states for zero blank screen and lively navigation feedback
    var isInitialLoading by remember { mutableStateOf(true) }
    var minSplashElapsed by remember { mutableStateOf(false) }
    var pageRendered by remember { mutableStateOf(false) }
    var webProgress by remember { mutableIntStateOf(0) }
    var isNavigating by remember { mutableStateOf(false) }
    var navigationStatusText by remember { mutableStateOf("Loading…") }
    var navigationStartTime by remember { mutableLongStateOf(0L) }
    var navShowRunnable by remember { mutableStateOf<Runnable?>(null) }
    var navTimeoutRunnable by remember { mutableStateOf<Runnable?>(null) }

    fun startNavigationLoading(delayMs: Long = 0L) {
        navShowRunnable?.let { mainHandler.removeCallbacks(it) }
        navTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        navigationStartTime = System.currentTimeMillis()
        if (delayMs > 0L) {
            val showRunnable = Runnable { isNavigating = true }
            navShowRunnable = showRunnable
            mainHandler.postDelayed(showRunnable, delayMs)
        } else {
            isNavigating = true
        }
        val timeout = Runnable { isNavigating = false }
        navTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, 4000L)
    }

    fun stopNavigationLoading(forceImmediate: Boolean = false) {
        navShowRunnable?.let { mainHandler.removeCallbacks(it) }
        navShowRunnable = null
        navTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        navTimeoutRunnable = null
        if (forceImmediate) {
            isNavigating = false
        } else {
            val elapsed = System.currentTimeMillis() - navigationStartTime
            val remainingMin = (260L - elapsed).coerceAtLeast(80L)
            mainHandler.postDelayed({
                isNavigating = false
            }, remainingMin)
        }
    }

    var showTimerControlDialog by remember { mutableStateOf(false) }
    var studyPageReturnUrl by remember { mutableStateOf("") }
    var previousTimerRunning by remember { mutableStateOf(false) }
    var lastOnlineUrl by remember { mutableStateOf(SITE) }
    var pendingClearHistory by remember { mutableStateOf(false) }

    var activeToolOverlayUrl by remember { mutableStateOf<String?>(null) }
    var activeToolOverlayTitle by remember { mutableStateOf("Study Tool") }
    var activeToolOverlayLoading by remember { mutableStateOf(false) }
    var toolOverlayWebView by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedOverlayUrl by remember { mutableStateOf<String?>(null) }

    val openToolOverlay: (String, String) -> Unit = { rawUrl, title ->
        menuExpanded = false
        activeToolOverlayTitle = title
        activeToolOverlayLoading = true
        var finalUrl = rawUrl.trim()
        if (!finalUrl.contains("overlay=")) {
            finalUrl = if (finalUrl.contains("?")) "$finalUrl&overlay=1" else "$finalUrl?overlay=1"
        }
        if (!finalUrl.contains("app=")) {
            finalUrl = if (finalUrl.contains("?")) "$finalUrl&app=1" else "$finalUrl?app=1"
        }
        activeToolOverlayUrl = finalUrl
    }

    val closeToolOverlay: () -> Unit = {
        activeToolOverlayUrl = null
        lastLoadedOverlayUrl = null
        activeToolOverlayLoading = false
        toolOverlayWebView?.stopLoading()
    }

    val resetOverlays: () -> Unit = {
        activeStudyTool = null
        activeWorkspace = null
        selectedPackage = null
        activeStudyUrl = null
        activeGuideSlug = null
        activeDrawerScreen = null
        showNotifications = false // P15-native-notifications
        notificationOpenId = null // R6-notif-open
        showCompetitions = false // C4-competitions-trophy
        adminConsoleUrl = null // ADMIN-host
        closeToolOverlay()
        menuExpanded = false
    }

    var pendingNavRunnable by remember { mutableStateOf<Runnable?>(null) }
    var softNavFallbackRunnable by remember { mutableStateOf<Runnable?>(null) }

    fun handleOnPageReady(path: String?) {
        softNavFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        softNavFallbackRunnable = null

        stopNavigationLoading(forceImmediate = true)
        pageRendered = true
        if (minSplashElapsed) {
            isInitialLoading = false
        }

        val cleanPath = path?.trim().orEmpty()
        val fullUrl = if (cleanPath.startsWith("http://") || cleanPath.startsWith("https://")) {
            cleanPath
        } else {
            val p = if (cleanPath.startsWith("/")) cleanPath else "/$cleanPath"
            SITE.trimEnd('/') + p
        }

        if (!cleanPath.contains("offline.html") && !cleanPath.startsWith("file://")) {
            lastOnlineUrl = fullUrl
            lastTargetUrl = fullUrl
            if (activeStudyUrl != null) {
                selectedIndex = tabIndexForUrl(fullUrl, selectedIndex)
            }
        }

        val wv = webView ?: return
        wv.evaluateJavascript(NATIVE_CHROME_JS, null)
        wv.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
        wv.evaluateJavascript(PRECACHE_AND_UNBLOCK_JS, null)
        wv.evaluateJavascript(BOOK_PAGE_HELPERS_JS, null)
        wv.evaluateJavascript(STUDY_TIMER_BRIDGE_JS, null)
        wv.evaluateJavascript(DETECT_AND_RECOVER_JS, null)
    }

    fun showOffline(wv: WebView, force: Boolean = false) {
        if (!force && isOnline(context)) {
            // Absolute safety check: Never show offline page during normal online browsing
            return
        }
        val cur = wv.url.orEmpty()
        // If already showing offline asset, DO NOT reload it in an infinite loop!
        if (cur.contains("offline.html") || cur.startsWith("file:///android_asset/")) {
            if (minSplashElapsed) {
                isInitialLoading = false
            }
            stopNavigationLoading()
            return
        }

        if (cur.isNotBlank() && !cur.startsWith("file://") && !cur.contains("offline.html")) {
            lastOnlineUrl = cur
        }
        mainHandler.post {
            if (!force && isOnline(context)) return@post
            try {
                wv.stopLoading()
            } catch (_: Exception) {}
            wv.loadUrl(OFFLINE_ASSET)
        }
        mainHandler.postDelayed({
            if (minSplashElapsed) {
                isInitialLoading = false
            }
            stopNavigationLoading()
        }, 550L)
    }

    fun navigateTo(url: String, tabIndex: Int? = null, resetHistory: Boolean = false) {
        pendingNavRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingNavRunnable = null
        softNavFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        softNavFallbackRunnable = null

        val targetUrl = url.trim()
        // R6-notif-open: a link ending in /notifications opens the native notifications screen (reader when ?open=<id>)
        val notifUri = try {
            Uri.parse(targetUrl)
        } catch (_: Exception) {
            null
        }
        if (notifUri != null && notifUri.path.orEmpty().trimEnd('/').lowercase().endsWith("/notifications")) {
            resetOverlays()
            notificationOpenId = notifUri.getQueryParameter("open")
            showNotifications = true
            menuExpanded = false
            return
        }
        // C8-push-trophy: a push or notification link ending in /competitions opens the native trophy screen
        val competitionsPath = try {
            Uri.parse(targetUrl).path.orEmpty().trimEnd('/').lowercase()
        } catch (_: Exception) {
            ""
        }
        if (competitionsPath.endsWith("/competitions")) {
            resetOverlays()
            showCompetitions = true
            menuExpanded = false
            return
        }
        // U1 Option A: study tools open as a global overlay without changing tabs or clearing workspace
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=tutor")) {
            activeStudyTool = "tutor"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=calc")) {
            activeStudyTool = "calculator"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=time")) {
            activeStudyTool = "timer"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=plan")) {
            activeStudyTool = "planner"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=note")) {
            activeStudyTool = "notes"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && (targetUrl.contains("tool=goal") || targetUrl.contains("tool=target"))) {
            activeStudyTool = "targets"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && (targetUrl.contains("tool=analytic") || targetUrl.contains("tool=status"))) {
            activeStudyTool = "status"
            menuExpanded = false
            return
        }
        if (targetUrl.contains("/learning") && targetUrl.contains("tool=")) {
            val toolTitle = when {
                targetUrl.contains("tool=tutor") -> "AI Tutor"
                targetUrl.contains("tool=calc") -> "Scientific Calculator"
                targetUrl.contains("tool=note") -> "Study Notebook"
                targetUrl.contains("tool=time") -> "Study Timer"
                targetUrl.contains("tool=plan") -> "Study Planner"
                targetUrl.contains("tool=status") || targetUrl.contains("tool=analytics") -> "Progress Tracker & Analytics"
                targetUrl.contains("tool=goals") -> "Study Goals & Targets"
                targetUrl.contains("tool=courses") -> "Curriculum Manager"
                else -> "Study Tool"
            }
            openToolOverlay(targetUrl, toolTitle)
            return
        }
        // P14-native-login-nav: sign-in and sign-up are native now (Account tab), not the website pop-up
        if (targetUrl.contains("/login") || targetUrl.contains("/signin") ||
            targetUrl.contains("/signup") || targetUrl.contains("/register")
        ) {
            resetOverlays()
            selectedIndex = 3
            return
        }
        // ADMIN-entry: the website admin console opens in the in-app overlay (the page and its API re-check admin rights)
        if (notifUri != null && notifUri.path.orEmpty().trimEnd('/').lowercase().endsWith("/admin")) {
            // ADMIN-host: the admin page is hosted by AdminConsoleScreen between the bars, not by the tool overlay
            adminConsoleUrl = if (targetUrl.startsWith("http")) targetUrl else "https://www.wisdom-tower-academy.live" + (if (targetUrl.startsWith("/")) "" else "/") + targetUrl
            return
        }
        if (targetUrl.contains("/checkout")) {
            openToolOverlay(targetUrl, "Package Checkout")
            return
        }
        if (targetUrl.contains("/orders") || targetUrl.contains("/cart")) {
            openToolOverlay(targetUrl, "Order History & Verification")
            return
        }
        val wv = webView

        if (tabIndex != null) {
            selectedIndex = tabIndex
        } else {
            selectedIndex = tabIndexForUrl(targetUrl, selectedIndex)
        }
        if (resetHistory) pendingClearHistory = true

        if (!targetUrl.startsWith("file://") && !targetUrl.contains("offline.html")) {
            lastTargetUrl = targetUrl
        }

        if (!targetUrl.contains("tool=")) {
            studyPageReturnUrl = ""
        }

        val targetTitle = when {
            tabIndex != null && tabIndex in items.indices -> items[tabIndex].title
            else -> {
                val idx = tabIndexForUrl(targetUrl, selectedIndex)
                if (idx in items.indices) items[idx].title else "Wisdom Tower Academy"
            }
        }
        navigationStatusText = "Opening $targetTitle…"

        if (wv == null) {
            val r = Runnable { stopNavigationLoading(forceImmediate = true) }
            pendingNavRunnable = r
            mainHandler.postDelayed(r, 600L)
            return
        }

        val online = isOnline(context)

        // For tool URLs: remember previous study return URL if not already on a tool
        if (targetUrl.contains("tool=")) {
            val currentUrl = wv.url.orEmpty().trim()
            if (!currentUrl.contains("tool=") && currentUrl.isNotBlank() && !currentUrl.startsWith("file://") && !currentUrl.contains("offline.html")) {
                studyPageReturnUrl = currentUrl
            }
        }

        val currentWvUrl = wv.url.orEmpty().trim()
        val isCurrentlyOnSite = currentWvUrl.startsWith("https://") &&
            !currentWvUrl.contains("offline.html") &&
            isSameSiteOrigin(currentWvUrl, targetUrl)
        val isPdf = OfflineVault.isPdfUrl(targetUrl) || targetUrl.lowercase().endsWith(".pdf")
        val canSoftNav = !resetHistory && online && isCurrentlyOnSite && !isPdf &&
            !targetUrl.startsWith("file://") && !targetUrl.contains("offline.html")

        if (canSoftNav) {
            // Debounced loader: only show circular loader if navigation exceeds 400ms
            startNavigationLoading(delayMs = 400L)

            val jsCode = "($SOFT_NAV_JS)(${JSONObject.quote(targetUrl)})"
            wv.evaluateJavascript(jsCode) { rawRes ->
                val res = rawRes?.trim()?.removeSurrounding("\"")
                mainHandler.post {
                    when (res) {
                        "noop" -> {
                            stopNavigationLoading(forceImmediate = true)
                        }
                        "ok" -> {
                            val fallback = Runnable {
                                val currentPath = try { Uri.parse(wv.url.orEmpty()).path?.removeSuffix("/") ?: "" } catch (_: Exception) { "" }
                                val targetPath = try { Uri.parse(targetUrl).path?.removeSuffix("/") ?: "" } catch (_: Exception) { "" }
                                if (currentPath != targetPath) {
                                    startNavigationLoading(delayMs = 0L)
                                    wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    wv.loadUrl(targetUrl)
                                }
                            }
                            softNavFallbackRunnable = fallback
                            mainHandler.postDelayed(fallback, 1500L)
                        }
                        else -> {
                            startNavigationLoading(delayMs = 0L)
                            wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                            wv.loadUrl(targetUrl)
                        }
                    }
                }
            }
        } else {
            startNavigationLoading(delayMs = 0L)
            wv.evaluateJavascript(EARLY_HIDE_CHROME_JS, null)

            if (online) {
                wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                wv.loadUrl(targetUrl)
            } else {
                if (WebCacheVault.has(context, targetUrl)) {
                    wv.settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                    wv.loadUrl(targetUrl)
                } else {
                    showOffline(wv, force = true)
                }
            }
        }
    }

    // MP3-player style Study Timer state
    var isTimerRunning by remember { mutableStateOf(false) }
    var isTimerPaused by remember { mutableStateOf(false) }
    var timerRemainingSeconds by remember { mutableIntStateOf(0) }
    var timerTotalSeconds by remember { mutableIntStateOf(0) }
    var timerTitle by remember { mutableStateOf("Study Timer") }
    var isTimerDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning && !previousTimerRunning) {
            Toast.makeText(context, "Focus session started — we'll notify you when it wraps up.", Toast.LENGTH_SHORT).show()
        }
        previousTimerRunning = isTimerRunning
    }

    LaunchedEffect(isTimerRunning, timerRemainingSeconds) {
        if (isTimerRunning && timerRemainingSeconds > 0 && !com.wisdomtower.academy.ui.study.NativeFocusTimer.running) {
            delay(1000L)
            timerRemainingSeconds = (timerRemainingSeconds - 1).coerceAtLeast(0)
            if (timerRemainingSeconds == 0) {
                isTimerRunning = false
                isTimerPaused = false
                AcademyNotificationManager.notifyStudyTimerCompleted(context)
                Toast.makeText(context, AcademyNotificationManager.TIMER_REWARDING_MESSAGES.random(), Toast.LENGTH_LONG).show()
            }
        }
    }

    // Native Focus Timer (P9): ticked here so it keeps counting on every screen, the top-bar indicator follows it,
    // and the "session finished" notification is sent once when it reaches zero (NativeFocusTimer = ui/study).
    val nativeTimer = com.wisdomtower.academy.ui.study.NativeFocusTimer
    val completionsAtEnter = remember { nativeTimer.completions }
    var nativeMirrorOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { nativeTimer.init(context) }
    LaunchedEffect(nativeTimer.running) {
        while (nativeTimer.running) {
            nativeTimer.tick()
            delay(250L)
        }
    }
    LaunchedEffect(nativeTimer.running, nativeTimer.seconds, nativeTimer.totalSec) {
        val secs = nativeTimer.seconds
        val total = nativeTimer.totalSec
        if (nativeTimer.running) {
            nativeMirrorOn = true
            isTimerRunning = true
            isTimerPaused = false
            timerRemainingSeconds = secs
            timerTotalSeconds = total
            isTimerDismissed = false
        } else if (secs in 1 until total) {
            nativeMirrorOn = true
            isTimerRunning = false
            isTimerPaused = true
            timerRemainingSeconds = secs
            timerTotalSeconds = total
            isTimerDismissed = false
        } else if (nativeMirrorOn) {
            nativeMirrorOn = false
            isTimerRunning = false
            isTimerPaused = false
            timerRemainingSeconds = 0
        }
    }
    LaunchedEffect(nativeTimer.completions) {
        if (nativeTimer.completions > completionsAtEnter) {
            AcademyNotificationManager.notifyStudyTimerCompleted(context)
            Toast.makeText(context, AcademyNotificationManager.TIMER_REWARDING_MESSAGES.random(), Toast.LENGTH_LONG).show()
        }
    }

    var lastResumeRefreshAt by remember { mutableLongStateOf(0L) }
    var showOnboarding by remember { mutableStateOf(!hasCompletedOnboarding(context)) }
    var showExitDialog by remember { mutableStateOf(false) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    val stopStudyTimerWithEndFlow: () -> Unit = {
        val wasActive = isTimerRunning || isTimerPaused || timerRemainingSeconds > 0
        com.wisdomtower.academy.ui.study.NativeFocusTimer.reset()
        isTimerRunning = false
        isTimerPaused = false
        timerRemainingSeconds = 0
        isTimerDismissed = true
        showTimerControlDialog = false

        val js = "(function(){try{" +
            "window.dispatchEvent(new CustomEvent('wta-study-timer-control',{detail:{action:'stop'}}));" +
            "var raw=localStorage.getItem('wt_focus_timer_v1');" +
            "if(raw){var s=JSON.parse(raw);s.running=false;s.endAt=null;s.leftWhenPaused=s.totalSec||1500;localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));window.dispatchEvent(new CustomEvent('wt-focus-timer'));}" +
            "}catch(e){}})();"
        webView?.evaluateJavascript(js, null)

        if (wasActive) {
            val rewardingMsg = AcademyNotificationManager.TIMER_REWARDING_MESSAGES.random()
            Toast.makeText(context, rewardingMsg, Toast.LENGTH_LONG).show()
            AcademyNotificationManager.notifyStudyTimerCompleted(context)
        }
    }

    LaunchedEffect(initialNotificationUrl) {
        if (!initialNotificationUrl.isNullOrBlank()) {
            navigateTo(initialNotificationUrl, null)
            onNotificationUrlConsumed()
        }
    }

    // Immediate cold-start / process-death check for offline
    LaunchedEffect(Unit) {
        FcmTokenRegistrar.checkAndRegisterToken(context)
        // O3: start-up cover. The cover is composed in the first composition; wait for one frame, then release the
        // system splash, so the first frame the student sees already has the cover over the bars.
        androidx.compose.runtime.withFrameNanos { }
        onReady()
        delay(MIN_SPLASH_DISPLAY_MS)
        minSplashElapsed = true
        if (!isOnline(context)) {
            if (!WebCacheVault.hasAnyPage(context)) {
                webView?.let { showOffline(it, force = true) }
            }
            delay(200L)
            isInitialLoading = false
        } else {
            val startWait = System.currentTimeMillis()
            while (!pageRendered && (System.currentTimeMillis() - startWait) < 3_000L) {
                delay(100L)
            }
            isInitialLoading = false
        }
    }

    // Hard fail-safe timeouts: loader states can NEVER stay visible or block touches
    LaunchedEffect(isInitialLoading) {
        if (isInitialLoading) {
            delay(3500L)
            isInitialLoading = false
            minSplashElapsed = true
        }
    }

    LaunchedEffect(isNavigating) {
        if (isNavigating) {
            delay(3500L)
            isNavigating = false
        }
    }

    // Active network monitoring for instant auto-recovery and offline enforcement
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                mainHandler.postDelayed({
                    webView?.let { wv ->
                        if (isOnline(context)) {
                            wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                            val curUrl = wv.url.orEmpty()
                            if (curUrl.contains("offline.html") || curUrl.startsWith("file://")) {
                                val target = lastTargetUrl.ifBlank { SITE }
                                navigationStatusText = "Connecting…"
                                startNavigationLoading()
                                wv.loadUrl(target)
                            }
                        }
                    }
                }, 300L)
            }
            override fun onLost(network: android.net.Network) {
                mainHandler.post {
                    webView?.settings?.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                }
            }
        }
        val request = android.net.NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm?.registerNetworkCallback(request, callback)
        } catch (_: Exception) {}
        onDispose {
            try {
                cm?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val wv = webView ?: return@LifecycleEventObserver
                    wv.onResume()
                    wv.resumeTimers()
                    val online = isOnline(context)
                    wv.settings.cacheMode = if (online) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                    if (online) {
                        val current = wv.url.orEmpty()
                        if (current.contains("offline.html") || current.startsWith("file://")) {
                            wv.loadUrl(lastTargetUrl.ifBlank { SITE })
                        } else {
                            wv.evaluateJavascript("(function(){return window.location.pathname||'';})();") { rawPath ->
                                val p = rawPath?.trim('"')?.trim() ?: ""
                                if (activeStudyUrl != null && p.isNotBlank() && p != "null") {
                                    selectedIndex = tabIndexForUrl(p, selectedIndex)
                                }
                            }
                            val currentUrl = wv.url
                            if (currentUrl != null && !currentUrl.startsWith("file://")) {
                                val now = System.currentTimeMillis()
                                if (now - lastResumeRefreshAt >= 5000L) {
                                    lastResumeRefreshAt = now
                                    wv.evaluateJavascript(
                                        "(function(){try{window.dispatchEvent(new CustomEvent('wta-refresh',{detail:{source:'app-resume'}}));}catch(e){}})();",
                                        null
                                    )
                                }
                            }
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val wv = webView ?: return@LifecycleEventObserver
                    wv.onPause()
                    wv.pauseTimers()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activity = context as? ComponentActivity
    BackHandler {
        if (labOpen) {
            labOpen = false
            return@BackHandler
        }
        if (showTimerControlDialog) {
            showTimerControlDialog = false
            return@BackHandler
        }
        if (menuExpanded) {
            menuExpanded = false
            return@BackHandler
        }
        if (activeStudyTool != null) {
            activeStudyTool = null
            return@BackHandler
        }
        val twv = toolOverlayWebView
        if (activeToolOverlayUrl != null && twv != null && twv.canGoBack()) {
            val list = twv.copyBackForwardList()
            if (list.currentIndex > 0) {
                twv.goBack()
                return@BackHandler
            }
        }
        val swv = webView
        if (activeStudyUrl != null && swv != null && swv.canGoBack()) {
            val list = swv.copyBackForwardList()
            if (list.currentIndex > 0) {
                swv.goBack()
                return@BackHandler
            }
        }
        if (activeToolOverlayUrl != null) {
            closeToolOverlay()
            return@BackHandler
        }
        // T1: Drawer screens (About, Contact, FAQ, etc.) close before the active workspace
        if (activeDrawerScreen != null) {
            activeDrawerScreen = null
            return@BackHandler
        }
        if (activeWorkspace != null) {
            activeWorkspace = null
            return@BackHandler
        }
        if (selectedPackage != null) {
            leavePackage()
            return@BackHandler
        }
        if (activeStudyUrl != null) {
            activeStudyUrl = null
            return@BackHandler
        }
        if (activeGuideSlug != null) {
            activeGuideSlug = null
            return@BackHandler
        }
        if (showCompetitions) { // C4-competitions-trophy
            showCompetitions = false
            return@BackHandler
        }
        if (showNotifications) { // P15-native-notifications
            showNotifications = false
            return@BackHandler
        }
        if (showOnboarding) return@BackHandler
        if (showExitDialog) {
            showExitDialog = false
            return@BackHandler
        }
        val triggerDoubleTapExit: () -> Unit = {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastBackPressTime < 2000L) {
                activity?.finish()
            } else {
                lastBackPressTime = currentTime
                Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
            }
        }

        val wv = webView
        val currentUrl = wv?.url ?: ""
        if (wv == null || currentUrl.isBlank() || currentUrl.startsWith("file://") || currentUrl.contains("offline.html")) {
            if (selectedIndex != 0) {
                navigateTo(StructuralNav.SITE_HOME, tabIndex = 0)
                return@BackHandler
            }
            triggerDoubleTapExit()
            return@BackHandler
        }

        // Structural back JS bridge. If "ok" -> handled by site; else app structural back
        wv.evaluateJavascript(StructuralNav.STRUCTURAL_BACK_JS) { rawResult ->
            val res = rawResult?.trim('"')?.trim() ?: ""
            if (res == "ok") {
                return@evaluateJavascript
            }
            mainHandler.post {
                val activeUrl = wv.url ?: currentUrl
                val activeTab = tabIndexForUrl(activeUrl, selectedIndex)
                val isToolUrl = activeUrl.contains("tool=")

                // 1) Prefer normal WebView history so device Back returns to the previous page
                // (e.g. question bank -> tool -> Back -> question bank). Do not clear the whole stack to Home.
                val list = wv.copyBackForwardList()
                val currIdx = list.currentIndex
                if (currIdx > 0 && wv.canGoBack()) {
                    val prevItem = list.getItemAtIndex(currIdx - 1)
                    val prevUrl = prevItem.url.orEmpty()
                    if (prevUrl.isNotBlank() && !prevUrl.startsWith("file://") && !prevUrl.contains("offline.html")) {
                        wv.goBack()
                        return@post
                    }
                }

                // 2) If on a tool URL without web history, restore the remembered study return URL
                if (isToolUrl && studyPageReturnUrl.isNotBlank() && studyPageReturnUrl != activeUrl) {
                    val returnUrl = studyPageReturnUrl
                    studyPageReturnUrl = ""
                    navigateTo(returnUrl, tabIndex = tabIndexForUrl(returnUrl, 1))
                    return@post
                }

                // 3) If no previous history step, use structural parent hierarchy
                val parentUrl = StructuralNav.getParentStructuralUrl(activeUrl)
                if (parentUrl != null) {
                    navigateTo(parentUrl, tabIndex = activeTab)
                } else {
                    if (isToolUrl) {
                        // Never clear stack to Home from a tool page; fall back to learning hub
                        navigateTo(StructuralNav.SITE_LEARNING, tabIndex = 1)
                    } else if (activeTab != 0 || selectedIndex != 0) {
                        navigateTo(StructuralNav.SITE_HOME, tabIndex = 0)
                    } else {
                        triggerDoubleTapExit()
                    }
                }
            }
        }
    }

    fun openOrDownloadPdf(wv: WebView, ctx: Context, url: String) {
        val cleanUrl = url.trim()
        val local = OfflineVault.localFileFor(ctx, cleanUrl)
        if (local != null && local.exists() && local.length() > 0) {
            mainHandler.post {
                Toast.makeText(ctx, "Already downloaded — opening", Toast.LENGTH_SHORT).show()
            }
            wv.loadUrl(OfflineVault.fileUrl(local))
            return
        }
        if (!isOnline(ctx)) {
            mainHandler.post {
                Toast.makeText(ctx, "Book not available offline yet. Open it once while online.", Toast.LENGTH_LONG).show()
            }
            return
        }
        mainHandler.post {
            Toast.makeText(ctx, "Saving for offline use", Toast.LENGTH_SHORT).show()
        }
        OfflineVault.downloadUserInitiated(ctx, cleanUrl) { file ->
            mainHandler.post {
                if (file != null && file.exists() && file.length() > 0) {
                    OfflineVault.cachePdfSize(ctx, cleanUrl, file.length())
                    Toast.makeText(ctx, "Saved offline", Toast.LENGTH_SHORT).show()
                    wv.loadUrl(OfflineVault.fileUrl(file))
                } else {
                    wv.loadUrl(cleanUrl)
                }
            }
        }
    }

    if (showOnboarding) {
        OnboardingScreen(
            onFinished = {
                setOnboardingCompleted(context)
                showOnboarding = false
                // O3: start-up cover again until the first page renders (fail-safe 3.5 s applies again)
                isInitialLoading = true
                requestNotificationPermission()
            },
            onOpenAuth = {
                selectedIndex = 3
            }
        )
        return
    }

    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0

    // Unified Global Navigation Router (Guarantees zero 404s, routes directly to native screens)
    val handleGlobalNav: (String) -> Unit = { targetPathOrUrl ->
        val clean = targetPathOrUrl.trim()
        val pathPart = if (clean.startsWith("http")) {
            try { Uri.parse(clean).path ?: clean } catch (_: Exception) { clean }
        } else clean

        resetOverlays()

        if (pathPart.trimEnd('/').lowercase().endsWith("/competitions")) { // C8-push-trophy
            showCompetitions = true
        } else if (pathPart == "/about" || pathPart.endsWith("/about")) {
            activeDrawerScreen = "about"
        } else if (pathPart == "/contact" || pathPart.endsWith("/contact")) {
            activeDrawerScreen = "contact"
        } else if (pathPart.contains("/faq")) {
            activeDrawerScreen = "faq"
        } else if (pathPart == "/privacy" || pathPart.endsWith("/privacy")) {
            activeDrawerScreen = "privacy"
        } else if (pathPart == "/terms" || pathPart.endsWith("/terms")) {
            activeDrawerScreen = "terms"
        } else if (pathPart.contains("/academy/success-stories") || pathPart == "/success-stories") {
            activeGuideSlug = "success-stories"
        } else if (pathPart.contains("/academy/study-techniques") || pathPart == "/study-techniques") {
            activeGuideSlug = "study-techniques"
        } else if (pathPart.contains("/academy/campus-life") || pathPart == "/campus-life") {
            activeGuideSlug = "campus-life"
        } else if (pathPart.contains("/academy/universities") || pathPart == "/universities") {
            activeGuideSlug = "universities"
        } else if (pathPart.contains("/academy/departments") || pathPart == "/departments") {
            activeGuideSlug = "departments"
        } else if (pathPart.contains("/academy/scholarships") || pathPart == "/scholarships") {
            activeGuideSlug = "scholarships"
        } else {
            val cleanEcePath = pathPart.trimEnd('/')
            val eceYearMatch = Regex("^/academy/special-packages/electrical-computer-engineering/(?:y([1-5])(?:-(sem-[12]))?|(sem-[12]))$", RegexOption.IGNORE_CASE)
                .matchEntire(cleanEcePath)
            val canonicalEcePkgId = eceYearMatch?.let { m ->
                val yr = m.groupValues[1].ifBlank { "3" }
                "ece-y$yr-sem-1"
            }
            val matchedPkg = catalogPackages.find {
                it.path.equals(pathPart, ignoreCase = true) ||
                (canonicalEcePkgId != null && it.id.equals(canonicalEcePkgId, ignoreCase = true)) ||
                (cleanEcePath.equals("/academy/special-packages/electrical-computer-engineering", ignoreCase = true) && it.id == "ece-y3-sem-1") ||
                it.id.equals(pathPart.removePrefix("/academy/"), ignoreCase = true) ||
                it.id.equals(pathPart.removePrefix("/packages/"), ignoreCase = true)
            }
            if (matchedPkg != null) {
                markPackageOrigin()
                selectedPackage = matchedPkg
                selectedIndex = 0
            } else if (pathPart == "/academy" || pathPart == "/packages") {
                selectedPackage = null
                selectedIndex = 0
            } else if (pathPart == "/learning" || pathPart == "/my-learning") {
                activeStudyUrl = null
                selectedIndex = 1
            } else if (pathPart.startsWith("/login") || pathPart.startsWith("/signin") ||
                       pathPart.startsWith("/signup") || pathPart.startsWith("/register") ||
                       pathPart == "login" || pathPart == "signin" ||
                       pathPart == "signup" || pathPart == "register") {
                // P14-native-login-router: native sign-in lives in the Account tab (overlays were reset above)
                selectedIndex = 3
            } else if (pathPart == "/account") {
                selectedIndex = 3
            } else if (pathPart == "/settings") {
                selectedIndex = 4
            } else {
                val fullUrl = if (targetPathOrUrl.startsWith("http")) targetPathOrUrl else "https://www.wisdom-tower-academy.live$targetPathOrUrl"
                // P13-native-hub-routing: a course hub link opens the native hub list, not the website page
                val hubPathClean = pathPart.substringBefore('?').substringBefore('#').trimEnd('/')
                val hubLast = hubPathClean.substringAfterLast('/')
                if (hubLast in setOf("books", "life-savers", "short-notes", "flashcards", "question-banks", "exams") &&
                    contentScopePath(hubPathClean) != null
                ) {
                    val slug = hubPathClean.substringBeforeLast('/').substringAfterLast('/')
                    val courseTitle = slug.split('-').filter { it.isNotEmpty() }
                        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                    activeWorkspace = Triple(courseTitle, "Academy", hubPathClean)
                } else if (fullUrl.contains("/books") || fullUrl.contains("/short-notes") || fullUrl.contains("/flashcards") || fullUrl.contains("/question-banks") || fullUrl.contains("/exams") || fullUrl.contains("/life-savers")) {
                    activeStudyUrl = fullUrl
                    navigateTo(fullUrl, 1)
                } else {
                    val targetTab = tabIndexForUrl(fullUrl, selectedIndex)
                    if (targetTab == 1) {
                        activeStudyUrl = fullUrl
                    }
                    navigateTo(fullUrl, targetTab)
                }
            }
        }
    }

    // C4-competitions-trophy: the hard-refresh logic that used to live in the top-bar button (unchanged), now shared with the drawer row
    fun performHardRefresh() {
        // S12-P3: a native screen covers the WebView, so refresh the native data
        if (!(selectedIndex == 1 && activeStudyUrl != null)) {
            NotificationRepository.refreshNotifications(currentUser?.id, currentUser?.email)
            AcademyRepository.refreshCatalog()
            Toast.makeText(context, "Refreshing…", Toast.LENGTH_SHORT).show()
            return
        }
        val wv = webView
        val currentUrl = wv?.url.orEmpty()
        if (wv != null) {
            navigationStatusText = "Refreshing…"
            startNavigationLoading()
            webProgress = 15
            val online = isOnline(context)
            val isOfflineAsset = currentUrl.contains("offline.html") || currentUrl.startsWith("file://")
            val target = if (isOfflineAsset) lastTargetUrl.ifBlank { SITE } else currentUrl.ifBlank { lastTargetUrl.ifBlank { SITE } }

            if (online) {
                wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                if (isOfflineAsset) {
                    wv.loadUrl(target)
                } else {
                    wv.evaluateJavascript(StructuralNav.HARD_REFRESH_JS) {
                        Handler(Looper.getMainLooper()).post {
                            wv.reload()
                        }
                    }
                }
            } else {
                if (WebCacheVault.has(context, target)) {
                    wv.settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                    wv.loadUrl(target)
                } else {
                    showOffline(wv, force = true)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appBackdrop()
    ) {
        com.wisdomtower.academy.ui.theme.AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!labOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BarGlass)
                ) {
                    // Phase D4: Compact top bar (7.0% W, full title never truncates, Tick haptics)
                    val topBarMetrics = LocalWisdomGridMetrics.current
                    val topBarBtnHit = minOf(maxOf(topBarMetrics.topBarHeight, 44.dp), unscaled(48.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = topBarMetrics.topBarHeight)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (activeStudyUrl != null) {
                            IconButton(
                                onClick = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    val wv = webView
                                    if (wv != null && wv.canGoBack()) {
                                        val list = wv.copyBackForwardList()
                                        if (list.currentIndex > 0) {
                                            wv.goBack()
                                            return@IconButton
                                        }
                                    }
                                    activeStudyUrl = null
                                },
                                modifier = Modifier.size(topBarBtnHit).wisdomPressScale()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Learning Suite",
                                    tint = Accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    menuExpanded = true
                                },
                                modifier = Modifier.size(topBarBtnHit).wisdomPressScale()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Menu",
                                    tint = Accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Center: Brand Logo and full Title on one line (never truncated)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                            ) {
                                BrandLogo(size = 30.dp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Crossfade(
                                targetState = activeStudyUrl != null,
                                animationSpec = tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
                                label = "topBarTitle"
                            ) { inStudy ->
                                val titleText = if (inStudy) "Study Workspace" else "Wisdom Tower Academy"
                                var titleFontSp by remember(titleText) { mutableStateOf(15f) }
                                Text(
                                    text = titleText,
                                    color = WisdomInk,
                                    fontSize = titleFontSp.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    onTextLayout = { result ->
                                        if (result.didOverflowWidth && titleFontSp > 11.5f) {
                                            titleFontSp = (titleFontSp - 0.75f).coerceAtLeast(11.5f)
                                        }
                                    }
                                )
                            }
                        }

                        // Right: Timer indicator + Trophy + Notifications
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isTimerActive = (isTimerRunning || (isTimerPaused && timerRemainingSeconds > 0)) && !isTimerDismissed
                            AnimatedVisibility(
                                visible = isTimerActive,
                                enter = fadeIn(tween(WisdomMotion.QuickMs)) + scaleIn(initialScale = 0.9f),
                                exit = fadeOut(tween(WisdomMotion.QuickMs)) + scaleOut(targetScale = 0.9f)
                            ) {
                                val mins = timerRemainingSeconds / 60
                                val secs = timerRemainingSeconds % 60
                                val formatted = String.format("%02d:%02d", mins, secs)

                                Surface(
                                    color = if (isTimerRunning) dayNight(Color(0x2422E0FF), Accent.copy(alpha = 0.14f)) else dayNight(Color(0x24F59E0B), WisdomAccentAmber.copy(alpha = 0.14f)),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (isTimerRunning) Accent.copy(alpha = 0.6f) else dayNight(Color(0x66F59E0B), WisdomAccentAmber.copy(alpha = 0.5f))),
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                            performWisdomHaptic(view, WisdomHaptic.Tick)
                                            showTimerControlDialog = true
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Timer,
                                            contentDescription = "Study Timer",
                                            tint = if (isTimerRunning) Accent else WisdomAccentAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = formatted,
                                            color = WisdomInk,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    resetOverlays()
                                    showCompetitions = true
                                },
                                modifier = Modifier.size(topBarBtnHit).wisdomPressScale()
                            ) {
                                com.wisdomtower.academy.ui.competition.CompetitionTrophyIcon(
                                    tint = Accent,
                                    refreshKey = showCompetitions
                                )
                            }

                            IconButton(
                                onClick = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    requestNotificationPermission()
                                    resetOverlays()
                                    showNotifications = true
                                },
                                modifier = Modifier.size(topBarBtnHit).wisdomPressScale()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Notifications",
                                        tint = Accent,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    val reduceMotion = LocalReduceMotion.current
                                    val bellDotScale by animateFloatAsState(
                                        targetValue = if (unreadNotifCount > 0) 1f else 0f,
                                        animationSpec = if (reduceMotion) snap() else WisdomMotion.IconPopSpring,
                                        label = "bellDotScale"
                                    )
                                    if (bellDotScale > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .align(Alignment.TopEnd)
                                                .graphicsLayer {
                                                    scaleX = bellDotScale
                                                    scaleY = bellDotScale
                                                    alpha = bellDotScale.coerceIn(0f, 1f)
                                                }
                                                .background(Color(0xFFEF4444), CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(BarDivider)
                    )
                }
                }
            },
            bottomBar = {
                if (!labOpen && !isKeyboardVisible && !com.wisdomtower.academy.ui.games.common.GameFullScreen.active) {
                    AliveBottomNav(
                        items = items,
                        selectedIndex = selectedIndex,
                        reselectable = selectedPackage != null,
                        onItemSelected = { index, _ ->
                            if (index == 2) {
                                labOpen = true
                            } else {
                                packageOriginTab = 0
                                resetOverlays()
                                stopNavigationLoading(forceImmediate = true)
                                selectedIndex = index
                            }
                        }
                    )
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
            ) {
                // Main Web View (Phase D1 textZoom sync + Phase P2-D page-color bg & 150 ms reveal)
                val activeWebZoom = (LocalUiScale.current.factor * 100f).roundToInt().coerceIn(50, 150)
                val activeWebBgArgb = AppBackground.selected.base.toArgb()
                val webReduceMotion = LocalReduceMotion.current
                val webRevealAlpha by animateFloatAsState(
                    targetValue = if (pageRendered) 1f else 0f,
                    animationSpec = if (webReduceMotion) snap() else tween(150, easing = WisdomMotion.EnterEasing),
                    label = "mainWebViewReveal"
                )
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(activeWebBgArgb)
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isLongClickable = true
                            setOnLongClickListener {
                                val hit = hitTestResult
                                val isEditText = hit?.type == WebView.HitTestResult.EDIT_TEXT_TYPE
                                val currentUrl = url?.lowercase().orEmpty()
                                val isAllowedPage = currentUrl.contains("/login") || currentUrl.contains("/auth") ||
                                                    currentUrl.contains("/signin") || currentUrl.contains("/signup") ||
                                                    currentUrl.contains("/register") || currentUrl.contains("/learning") ||
                                                    currentUrl.contains("/notes") || currentUrl.contains("/study") ||
                                                    currentUrl.contains("/account")
                                if (isEditText || isAllowedPage) {
                                    false
                                } else {
                                    true
                                }
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                @Suppress("DEPRECATION")
                                databaseEnabled = true
                                loadsImagesAutomatically = true
                                blockNetworkImage = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = true
                                allowContentAccess = true

                                // Ultra-smooth rendering and fast hydration
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                offscreenPreRaster = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                                textZoom = activeWebZoom
                                userAgentString = "${settings.userAgentString} WisdomTowerApp wta-native"
                            }
                            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                                try {
                                    WebViewCompat.addDocumentStartJavaScript(
                                        this,
                                        DOCUMENT_START_HIDE_CHROME_JS,
                                        setOf("https://www.wisdom-tower-academy.live", "https://wisdom-tower-academy.live")
                                    )
                                } catch (_: Exception) {}
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                try {
                                    val swController = ServiceWorkerController.getInstance()
                                    val swSettings = swController.serviceWorkerWebSettings
                                    swSettings.cacheMode = WebSettings.LOAD_DEFAULT
                                    swSettings.allowContentAccess = true
                                    swSettings.allowFileAccess = true
                                    swSettings.blockNetworkLoads = false
                                } catch (_: Exception) {}
                            }
                            val prefs = ctx.getSharedPreferences("wta_web_cache_prefs", Context.MODE_PRIVATE)
                            if (!prefs.getBoolean("wta_vault_v4_sanitized", false)) {
                                try {
                                    clearCache(false)
                                    prefs.edit().putBoolean("wta_vault_v4_sanitized", true).apply()
                                } catch (_: Exception) {}
                            }
                            if (isOnline(ctx)) {
                                WebCacheVault.precacheHubsAsync(ctx)
                            }
                            val cookieMgr = CookieManager.getInstance()
                            cookieMgr.setAcceptCookie(true)
                            cookieMgr.setAcceptThirdPartyCookies(this, true)

                            val startedDownloads = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

                            val mainBridge = object {
                                @JavascriptInterface
                                fun onPageReady(path: String?) {
                                    mainHandler.post {
                                        handleOnPageReady(path)
                                    }
                                }

                                @JavascriptInterface
                                fun isPdfCached(url: String?): Boolean {
                                    if (url.isNullOrBlank()) return false
                                    return OfflineVault.has(ctx, url)
                                }

                                @JavascriptInterface
                                fun getPdfSize(url: String?): Long {
                                    if (url.isNullOrBlank()) return 0L
                                    val clean = OfflineVault.normalizeUrl(url)
                                    val known = OfflineVault.getPdfSize(ctx, clean)
                                    if (known > 0L) return known
                                    val knownOrig = OfflineVault.getPdfSize(ctx, url)
                                    if (knownOrig > 0L) return knownOrig
                                    val probed = OfflineVault.probeSizeOnline(ctx, clean)
                                    if (probed > 0L) return probed
                                    return 0L
                                }

                                @JavascriptInterface
                                fun getPdfSizeByTitle(title: String?): Long {
                                    if (title.isNullOrBlank()) return 0L
                                    return OfflineVault.getPdfSizeByTitle(title)
                                }

                                @JavascriptInterface
                                fun markDownloadStarted(url: String?) {
                                    if (!url.isNullOrBlank()) {
                                        startedDownloads.add(url.trim())
                                        startedDownloads.add(OfflineVault.normalizeUrl(url))
                                    }
                                }

                                @JavascriptInterface
                                fun isDownloadStarted(url: String?): Boolean {
                                    if (url.isNullOrBlank()) return false
                                    return startedDownloads.contains(url.trim()) ||
                                           startedDownloads.contains(OfflineVault.normalizeUrl(url))
                                }

                                @JavascriptInterface
                                fun getDownloadProgress(url: String?): String {
                                    val clean = url?.trim().orEmpty()
                                    val p = if (clean.isNotBlank()) {
                                        OfflineVault.getDownloadProgress(clean)
                                            ?: OfflineVault.getDownloadProgress(OfflineVault.normalizeUrl(clean))
                                            ?: OfflineVault.getActiveProgressAny()
                                    } else {
                                        OfflineVault.getActiveProgressAny()
                                    } ?: return "{\"loaded\":0,\"total\":0}"
                                    return "{\"loaded\":${p.loaded},\"total\":${p.total}}"
                                }

                                @JavascriptInterface
                                fun onRouteChanged(path: String?) {
                                    if (!path.isNullOrBlank()) {
                                        mainHandler.post {
                                            if (activeStudyUrl != null) {
                                                selectedIndex = tabIndexForUrl(path, selectedIndex)
                                            }
                                            mainHandler.postDelayed({
                                                stopNavigationLoading()
                                            }, 100L)
                                        }
                                        val lower = path.lowercase()
                                        if (lower.contains("login") || lower.contains("account") || lower.contains("dashboard") || lower.contains("learning")) {
                                            FcmTokenRegistrar.checkAndRegisterToken(ctx)
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onUserLogin(userId: String? = null) {
                                    FcmTokenRegistrar.checkAndRegisterToken(ctx)
                                }

                                @JavascriptInterface
                                fun getOfflinePdfUrl(url: String?): String {
                                    if (url.isNullOrBlank()) return ""
                                    val f = OfflineVault.localFileFor(ctx, url) ?: return ""
                                    return OfflineVault.fileUrl(f)
                                }

                                @JavascriptInterface
                                fun openCachedPdf(url: String?) {
                                    if (url.isNullOrBlank()) return
                                    mainHandler.post {
                                        openOrDownloadPdf(this@apply, ctx, url)
                                    }
                                }

                                @JavascriptInterface
                                fun showToast(message: String?) {
                                    if (message.isNullOrBlank()) return
                                    mainHandler.post {
                                        Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
                                    }
                                }

                                @JavascriptInterface
                                fun notifyLoadingStarted(msg: String?) {
                                    mainHandler.post {
                                        if (!msg.isNullOrBlank()) {
                                            navigationStatusText = msg
                                        }
                                        startNavigationLoading(0L)
                                    }
                                }

                                @JavascriptInterface
                                fun notifyLoadingFinished() {
                                    mainHandler.post {
                                        stopNavigationLoading()
                                    }
                                }

                                @JavascriptInterface
                                fun reloadLastOnlinePage() {
                                    mainHandler.post {
                                        navigationStatusText = "Connecting…"
                                        startNavigationLoading(0L)
                                        webProgress = 25
                                        val wv = webView ?: return@post
                                        val online = isOnline(context)
                                        val target = lastTargetUrl.ifBlank { SITE }
                                        if (online) {
                                            wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                                            try {
                                                wv.stopLoading()
                                            } catch (_: Exception) {}
                                            wv.loadUrl(target)
                                        } else {
                                            if (WebCacheVault.has(context, target)) {
                                                wv.settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                                                try {
                                                    wv.stopLoading()
                                                } catch (_: Exception) {}
                                                wv.loadUrl(target)
                                            } else {
                                                mainHandler.postDelayed({
                                                    stopNavigationLoading()
                                                    wv.evaluateJavascript("if(typeof onRetryFailed==='function')onRetryFailed();", null)
                                                }, 800L)
                                            }
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun openOfflineUrl(url: String?) {
                                    if (url.isNullOrBlank()) return
                                    mainHandler.post {
                                        webView?.let { wv ->
                                            lastTargetUrl = url
                                            val online = isOnline(context)
                                            wv.settings.cacheMode = if (online) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                                            try {
                                                wv.stopLoading()
                                            } catch (_: Exception) {}
                                            wv.loadUrl(url)
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun showOfflinePage() {
                                    mainHandler.post {
                                        val wv = webView ?: return@post
                                        val cur = wv.url.orEmpty()
                                        if (cur.contains("offline.html") || cur.startsWith("file://")) return@post
                                        if (isOnline(context)) return@post
                                        showOffline(wv, force = false)
                                    }
                                }

                                @JavascriptInterface
                                fun syncStudyTimer(isRunning: Boolean, secondsLeft: Int, totalSeconds: Int, title: String?) {
                                    mainHandler.post {
                                        if (com.wisdomtower.academy.ui.study.NativeFocusTimer.isActive()) return@post
                                        val wasRunning = isTimerRunning
                                        isTimerRunning = isRunning
                                        if (isRunning) {
                                            if (!wasRunning) {
                                                Toast.makeText(context, "Focus session started — we'll notify you when it wraps up.", Toast.LENGTH_SHORT).show()
                                            }
                                            isTimerPaused = false
                                            timerRemainingSeconds = secondsLeft.coerceAtLeast(0)
                                            isTimerDismissed = false
                                        } else {
                                            if (wasRunning && secondsLeft == 0 && totalSeconds > 0) {
                                                AcademyNotificationManager.notifyStudyTimerCompleted(ctx)
                                            }
                                            if (secondsLeft > 0 && !isTimerDismissed) {
                                                isTimerPaused = true
                                                timerRemainingSeconds = secondsLeft
                                            } else {
                                                isTimerPaused = false
                                                timerRemainingSeconds = 0
                                            }
                                        }
                                        timerTotalSeconds = totalSeconds.coerceAtLeast(0)
                                        if (!title.isNullOrBlank()) {
                                            timerTitle = title
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun notifyPlannerTask(taskName: String?, dueTime: String?, studentName: String?) {
                                    if (!taskName.isNullOrBlank()) {
                                        mainHandler.post {
                                            AcademyNotificationManager.notifyPlannerTaskDue(ctx, taskName, dueTime, studentName)
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun notifyDailyStudyGoal() {
                                    mainHandler.post {
                                        AcademyNotificationManager.notifyDailyGoalNudge(ctx)
                                    }
                                }

                                @JavascriptInterface
                                fun openNotificationSettings() {
                                    mainHandler.post {
                                        selectedIndex = 4 // Settings tab: notification switches live there now
                                    }
                                }

                                @JavascriptInterface
                                fun isStudyTimerActive(): Boolean {
                                    return (isTimerRunning || (isTimerPaused && timerRemainingSeconds > 0)) && !isTimerDismissed
                                }

                                @JavascriptInterface
                                fun syncAuthSession(sessionJson: String?) {
                                    mainHandler.post {
                                        AuthStateManager.syncAuthSession(sessionJson)
                                    }
                                }

                                @JavascriptInterface
                                fun returnToStudyPage() {
                                    mainHandler.post {
                                        if (activeToolOverlayUrl != null) {
                                            closeToolOverlay()
                                            return@post
                                        }
                                        if (studyPageReturnUrl.isNotBlank()) {
                                            val returnUrl = studyPageReturnUrl
                                            studyPageReturnUrl = ""
                                            navigateTo(returnUrl, tabIndex = tabIndexForUrl(returnUrl, 1))
                                        } else {
                                            navigateTo(StructuralNav.SITE_LEARNING, tabIndex = 1)
                                        }
                                    }
                                }
                            }
                            addJavascriptInterface(mainBridge, "AndroidOfflineVault")
                            addJavascriptInterface(mainBridge, "AndroidBridge")
                            addJavascriptInterface(mainBridge, "Android")
                            addJavascriptInterface(mainBridge, "WisdomTower")

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    webProgress = newProgress
                                    // V9 cover until paint: a web page keeps the loader until onPageCommitVisible (first drawn frame);
                                    // only the offline asset page is released by progress.
                                    if (newProgress >= 85 && view?.url.orEmpty().startsWith("file://")) {
                                        stopNavigationLoading()
                                    }
                                    if (newProgress >= 60) {
                                        pageRendered = true
                                        if (minSplashElapsed) {
                                            isInitialLoading = false
                                        }
                                    }
                                }

                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    val msg = consoleMessage?.message().orEmpty()
                                    val line = consoleMessage?.lineNumber() ?: 0
                                    val src = consoleMessage?.sourceId().orEmpty()
                                    android.util.Log.d("WTA_JS", "[$src:$line] $msg")
                                    return true
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    val wv = view ?: return
                                    if (url != null && (url.startsWith("chrome-error://") || url.startsWith("about:neterror") || url.contains("chromewebdata"))) {
                                        try {
                                            wv.stopLoading()
                                        } catch (_: Exception) {}
                                        showOffline(wv)
                                        return
                                    }
                                    wv.settings.cacheMode = if (isOnline(ctx)) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                                    if (url != null && !url.startsWith("file://")) {
                                        AuthStateManager.injectSessionIntoWebView(wv)
                                        // Early hide-chrome CSS injection at onPageStarted (before first paint)
                                        wv.evaluateJavascript(EARLY_HIDE_CHROME_JS, null)

                                        val newIdx = tabIndexForUrl(url, selectedIndex)
                                        if (activeStudyUrl != null) {
                                            val targetIdx = tabIndexForUrl(lastTargetUrl, selectedIndex)
                                            if (!isNavigating || newIdx == targetIdx) {
                                                selectedIndex = newIdx
                                            }
                                        }
                                        if (!isInitialLoading) {
                                            val title = if (newIdx in items.indices) items[newIdx].title else "Wisdom Tower Academy"
                                            navigationStatusText = "Opening $title…"
                                            startNavigationLoading()
                                        }
                                    }
                                    if (url != null && url.startsWith("file:///android_asset/")) {
                                        if (minSplashElapsed) {
                                            isInitialLoading = false
                                        }
                                    }
                                }

                                override fun onPageCommitVisible(view: WebView?, url: String?) {
                                    val u = url.orEmpty()
                                    if (!u.startsWith("file://") && (u.contains("wisdom-tower-academy.live/offline") || u.endsWith("/offline"))) {
                                        view?.let { showOffline(it, force = true) }
                                        return
                                    }
                                    if (activeStudyUrl != null && u.isNotBlank() && !u.startsWith("file://")) {
                                        val newIdx = tabIndexForUrl(u, selectedIndex)
                                        val targetIdx = tabIndexForUrl(lastTargetUrl, selectedIndex)
                                        if (!isNavigating || newIdx == targetIdx) {
                                            selectedIndex = newIdx
                                        }
                                    }
                                    pageRendered = true
                                    if (minSplashElapsed) {
                                        isInitialLoading = false
                                    }
                                    stopNavigationLoading()
                                    if (!u.startsWith("file://")) {
                                        view?.evaluateJavascript(NATIVE_CHROME_JS, null)
                                        view?.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                        view?.evaluateJavascript(PRECACHE_AND_UNBLOCK_JS, null)
                                        view?.evaluateJavascript(BOOK_PAGE_HELPERS_JS, null)
                                        view?.evaluateJavascript(STUDY_TIMER_BRIDGE_JS, null)
                                        view?.evaluateJavascript(DETECT_AND_RECOVER_JS, null)
                                        view?.evaluateJavascript(AUTH_BRIDGE_JS, null)
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val wv = view ?: return
                                    val curUrl = url ?: wv.url
                                    val u = curUrl.orEmpty()
                                    if (!u.startsWith("file://") && (u.contains("wisdom-tower-academy.live/offline") || u.endsWith("/offline"))) {
                                        showOffline(wv, force = true)
                                        return
                                    }
                                    if (u.isNotBlank() && !u.startsWith("file://") && !u.contains("offline.html")) {
                                        if (activeStudyUrl != null) {
                                            val newIdx = tabIndexForUrl(u, selectedIndex)
                                            val targetIdx = tabIndexForUrl(lastTargetUrl, selectedIndex)
                                            if (!isNavigating || newIdx == targetIdx) {
                                                selectedIndex = newIdx
                                            }
                                        }
                                        lastOnlineUrl = u
                                        lastTargetUrl = u

                                        // Persist rendered HTML into WebCacheVault for 100% offline availability
                                        if (isOnline(ctx)) {
                                            wv.evaluateJavascript("(function(){return document.documentElement ? document.documentElement.outerHTML : '';})();") { htmlJson ->
                                                if (!htmlJson.isNullOrBlank() && htmlJson != "\"\"" && htmlJson != "null") {
                                                    // O4: main-thread relief. Parsing the whole page text and writing it to disk now run on the vault's own threads.
                                                    WebCacheVault.io.execute {
                                                    try {
                                                        val rawHtml = org.json.JSONTokener(htmlJson).nextValue() as? String ?: ""
                                                        val saveUrl = curUrl ?: u
                                                        if (rawHtml.length > 500 &&
                                                            saveUrl.isNotBlank() &&
                                                            !WebCacheVault.isDynamicListOrDataApi(saveUrl) &&
                                                            !WebCacheVault.isDegradedOrEmptyHtml(rawHtml) &&
                                                            (rawHtml.contains("<html") || rawHtml.contains("<body") || rawHtml.contains("<!DOCTYPE"))
                                                        ) {
                                                            WebCacheVault.saveHtmlPage(ctx, saveUrl, rawHtml)
                                                        }
                                                    } catch (_: Exception) {}
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    pageRendered = true
                                    if (minSplashElapsed) {
                                        isInitialLoading = false
                                    }
                                    stopNavigationLoading()
                                    if (!u.startsWith("file://")) {
                                        AuthStateManager.injectSessionIntoWebView(wv)
                                        wv.evaluateJavascript(NATIVE_CHROME_JS, null)
                                        wv.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                        wv.evaluateJavascript(PRECACHE_AND_UNBLOCK_JS, null)
                                        wv.evaluateJavascript(BOOK_PAGE_HELPERS_JS, null)
                                        wv.evaluateJavascript(STUDY_TIMER_BRIDGE_JS, null)
                                        wv.evaluateJavascript(DETECT_AND_RECOVER_JS, null)
                                        wv.evaluateJavascript(AUTH_BRIDGE_JS, null)
                                        mainHandler.postDelayed({
                                            val cur = wv.url ?: ""
                                            // O4: main-thread relief. Skip this second round when the page changed in the meantime.
                                            if (!cur.startsWith("file://") && cur.substringBefore('#') == u.substringBefore('#')) {
                                                wv.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                                wv.evaluateJavascript(DETECT_AND_RECOVER_JS, null)
                                                wv.evaluateJavascript(BOOK_PAGE_HELPERS_JS, null)
                                                wv.evaluateJavascript(STUDY_TIMER_BRIDGE_JS, null)
                                            }
                                        }, 800L)
                                    }
                                    if (pendingClearHistory) {
                                        pendingClearHistory = false
                                        wv.clearHistory()
                                    }
                                }

                                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    if (activeStudyUrl != null && url != null && !url.startsWith("file://")) {
                                        selectedIndex = tabIndexForUrl(url, selectedIndex)
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    if (request?.isForMainFrame != true) return
                                    val wv = view ?: return
                                    val statusCode = errorResponse?.statusCode ?: 0
                                    val failedUrl = request.url?.toString().orEmpty()
                                    if (failedUrl.startsWith("file:///android_asset/")) return

                                    if (statusCode in listOf(404, 500, 502, 503, 504)) {
                                        if (!isOnline(context) && !WebCacheVault.has(context, failedUrl)) {
                                            try {
                                                wv.stopLoading()
                                            } catch (_: Exception) {}
                                            showOffline(wv, force = true)
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame != true) return
                                    val wv = view ?: return
                                    val failedUrl = request.url?.toString().orEmpty()
                                    if (failedUrl.startsWith("file:///android_asset/")) return
                                    if (!isOnline(context) && !WebCacheVault.has(context, failedUrl)) {
                                        try {
                                            wv.stopLoading()
                                        } catch (_: Exception) {}
                                        showOffline(wv, force = true)
                                    }
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onReceivedError(
                                    view: WebView?,
                                    errorCode: Int,
                                    description: String?,
                                    failingUrl: String?
                                ) {
                                    val wv = view ?: return
                                    val failedUrl = failingUrl.orEmpty()
                                    if (failedUrl.startsWith("file:///android_asset/")) return
                                    if (!isOnline(context) && !WebCacheVault.has(context, failedUrl)) {
                                        try {
                                            wv.stopLoading()
                                        } catch (_: Exception) {}
                                        showOffline(wv, force = true)
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    handler?.cancel()
                                    val wv = view ?: return
                                    if (!isOnline(context)) {
                                        showOffline(wv, force = true)
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    val wv = view ?: return true
                                    try {
                                        (wv.parent as? ViewGroup)?.removeView(wv)
                                        wv.destroy()
                                    } catch (_: Exception) {}
                                    mainHandler.post {
                                        val targetUrl = lastOnlineUrl.ifBlank { SITE }
                                        webView?.loadUrl(targetUrl)
                                    }
                                    return true
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val req = request ?: return null
                                    val u = req.url?.toString() ?: return null
                                    val method = req.method?.uppercase() ?: "GET"
                                    val isGet = method == "GET"
                                    val isHead = method == "HEAD"

                                    val cleanLower = u.lowercase()
                                    if (isGet && (cleanLower.contains("animation.gif") || cleanLower.contains("brand/animation.gif"))) {
                                        try {
                                            val stream = ctx.assets.open("brand/animation.gif")
                                            val headers = mapOf(
                                                "Access-Control-Allow-Origin" to "*",
                                                "Cache-Control" to "public, max-age=31536000"
                                            )
                                            return WebResourceResponse("image/gif", null, 200, "OK", headers, stream)
                                        } catch (_: Exception) {
                                            val bytes = BrandBytes.gif(ctx)
                                            if (bytes.isNotEmpty()) {
                                                return WebResourceResponse("image/gif", null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), java.io.ByteArrayInputStream(bytes))
                                            }
                                        }
                                    }
                                    if (isGet && (cleanLower.contains("logo.png") || cleanLower.contains("brand/logo.png"))) {
                                        try {
                                            val stream = ctx.assets.open("brand/logo.png")
                                            val headers = mapOf(
                                                "Access-Control-Allow-Origin" to "*",
                                                "Cache-Control" to "public, max-age=31536000"
                                            )
                                            return WebResourceResponse("image/png", null, 200, "OK", headers, stream)
                                        } catch (_: Exception) {
                                            val bytes = BrandBytes.logo(ctx)
                                            if (bytes.isNotEmpty()) {
                                                return WebResourceResponse("image/png", null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), java.io.ByteArrayInputStream(bytes))
                                            }
                                        }
                                    }

                                    if ((isGet || isHead) && (u.contains("/api/content/pdf") || OfflineVault.isPdfUrl(u))) {
                                        val rangeHeader = req.requestHeaders?.entries?.firstOrNull { it.key.equals("Range", ignoreCase = true) }?.value
                                        val isRangeProbe = rangeHeader != null && rangeHeader.matches(Regex("""bytes=\s*0-\s*[01]"""))
                                        val isExplicitDownload = startedDownloads.contains(u.trim())
                                        val isProbe = isHead || isRangeProbe

                                        // 1. Lightweight Size Probes: Answer ONLY from local/catalog/memory, NEVER download body or save to vault
                                        if (isProbe) {
                                            val local = OfflineVault.localFileFor(ctx, u)
                                            var size = if (local != null && local.exists() && local.length() > 0L) {
                                                local.length()
                                            } else {
                                                OfflineVault.getPdfSize(ctx, u)
                                            }
                                            if (size <= 0L) {
                                                size = OfflineVault.getPdfSize(ctx, OfflineVault.normalizeUrl(u))
                                            }
                                            if (size <= 0L) {
                                                size = OfflineVault.probeSizeOnline(ctx, u)
                                            }
                                            val headers = HashMap<String, String>().apply {
                                                put("Access-Control-Allow-Origin", "*")
                                                put("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
                                                put("Access-Control-Allow-Headers", "*")
                                                put("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges, Content-Type")
                                                put("Content-Type", "application/pdf")
                                                put("Accept-Ranges", "bytes")
                                                if (size > 0L) {
                                                    put("Content-Length", if (isHead) size.toString() else "1")
                                                    put("Content-Range", "bytes 0-0/$size")
                                                }
                                                put("Cache-Control", "public, max-age=300")
                                            }
                                            val status = if (size > 0L) (if (isHead) 200 else 206) else 200
                                            val statusText = if (size > 0L && !isHead) "Partial Content" else "OK"
                                            return WebResourceResponse(
                                                "application/pdf",
                                                "binary",
                                                status,
                                                statusText,
                                                headers,
                                                ByteArrayInputStream(if (size > 0L && !isHead) ByteArray(1) else ByteArray(0))
                                            )
                                        }

                                        // 2. Full Download/View (User explicitly clicked Download & open):
                                        val local = OfflineVault.localFileFor(ctx, u)
                                        if (local != null && local.exists() && local.length() > 0L) {
                                            if (isExplicitDownload) {
                                                mainHandler.post {
                                                    Toast.makeText(ctx, "Already downloaded — opening", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            return try {
                                                val headers = HashMap<String, String>().apply {
                                                    put("Access-Control-Allow-Origin", "*")
                                                    put("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
                                                    put("Access-Control-Allow-Headers", "*")
                                                    put("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges, Content-Type")
                                                    put("Content-Type", "application/pdf")
                                                    put("Content-Length", local.length().toString())
                                                    put("Accept-Ranges", "bytes")
                                                    put("Cache-Control", "public, max-age=31536000, immutable")
                                                }
                                                WebResourceResponse("application/pdf", "binary", 200, "OK", headers, FileInputStream(local))
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        if (isOnline(ctx)) {
                                            return try {
                                                val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                                                    requestMethod = "GET"
                                                    connectTimeout = 30_000
                                                    readTimeout = 60_000
                                                    instanceFollowRedirects = true
                                                    setRequestProperty("User-Agent", "WisdomTowerApp/1.0")
                                                    val cookies = CookieManager.getInstance().getCookie(u)
                                                    if (!cookies.isNullOrBlank()) {
                                                        setRequestProperty("Cookie", cookies)
                                                    }
                                                    req.requestHeaders?.forEach { (k, v) ->
                                                        if (!k.equals("Cookie", ignoreCase = true) &&
                                                            !k.equals("User-Agent", ignoreCase = true)) {
                                                            setRequestProperty(k, v)
                                                        }
                                                    }
                                                }
                                                conn.connect()
                                                val code = conn.responseCode
                                                if (code in 200..299) {
                                                    val totalLen = conn.contentLengthLong
                                                    val mime = conn.contentType ?: "application/pdf"
                                                    var totalToUse = if (totalLen > 0L) totalLen else OfflineVault.getPdfSize(ctx, u)
                                                    if (totalToUse <= 0L) {
                                                        totalToUse = OfflineVault.getPdfSize(ctx, OfflineVault.normalizeUrl(u))
                                                    }
                                                    if (totalToUse <= 0L) {
                                                        totalToUse = OfflineVault.probeSizeOnline(ctx, u)
                                                    }
                                                    val headers = HashMap<String, String>().apply {
                                                        put("Access-Control-Allow-Origin", "*")
                                                        put("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
                                                        put("Access-Control-Allow-Headers", "*")
                                                        put("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges, Content-Type")
                                                        put("Content-Type", mime)
                                                        if (totalToUse > 0L) {
                                                            put("Content-Length", totalToUse.toString())
                                                        } else if (totalLen > 0L) {
                                                            put("Content-Length", totalLen.toString())
                                                        }
                                                        put("Accept-Ranges", "bytes")
                                                        put("Cache-Control", "public, max-age=31536000, immutable")
                                                    }
                                                    val stream = if (isExplicitDownload || u.contains("/api/content/pdf") || OfflineVault.isPdfUrl(u)) {
                                                        val targetFile = OfflineVault.targetFileFor(ctx, u)
                                                        CachingInputStream(conn.inputStream, targetFile, u, totalToUse) { savedFile ->
                                                            OfflineVault.remember(ctx, u, savedFile.name)
                                                            OfflineVault.cachePdfSize(ctx, u, savedFile.length())
                                                        }
                                                    } else {
                                                        conn.inputStream
                                                    }
                                                    WebResourceResponse(mime, "binary", 200, "OK", headers, stream)
                                                } else {
                                                    conn.disconnect()
                                                    null
                                                }
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                    }

                                    // Intercept any attempt to load /offline or site's offline fallback
                                    if (cleanLower.endsWith("/offline") || cleanLower.contains("/offline")) {
                                        try {
                                            val stream = ctx.assets.open("offline.html")
                                            val headers = mapOf(
                                                "Content-Type" to "text/html; charset=utf-8",
                                                "Cache-Control" to "no-cache, no-store, must-revalidate"
                                            )
                                            return WebResourceResponse("text/html", "utf-8", 200, "OK", headers, stream)
                                        } catch (_: Exception) {}
                                    }

                                    // Local brand asset interception (instant 0ms, works 100% offline and online)
                                    if (cleanLower.endsWith("/animation.gif") || cleanLower.contains("animation.gif") || cleanLower.contains("/brand/animation.gif")) {
                                        try {
                                            val stream = ctx.assets.open("brand/animation.gif")
                                            val headers = mapOf(
                                                "Content-Type" to "image/gif",
                                                "Cache-Control" to "public, max-age=31536000, immutable",
                                                "Access-Control-Allow-Origin" to "*"
                                            )
                                            return WebResourceResponse("image/gif", null, 200, "OK", headers, stream)
                                        } catch (_: Exception) {}
                                    }

                                    if (cleanLower.endsWith("/logo.png") || cleanLower.contains("logo.png") || cleanLower.contains("/brand/logo.png")) {
                                        try {
                                            val stream = ctx.assets.open("brand/logo.png")
                                            val headers = mapOf(
                                                "Content-Type" to "image/png",
                                                "Cache-Control" to "public, max-age=31536000, immutable",
                                                "Access-Control-Allow-Origin" to "*"
                                            )
                                            return WebResourceResponse("image/png", null, 200, "OK", headers, stream)
                                        } catch (_: Exception) {}
                                    }

                                    // 2. WebCacheVault handling
                                    val online = isOnline(ctx)

                                    if (!online) {
                                        if (OfflineVault.isPdfUrl(u)) {
                                            val local = OfflineVault.localFileFor(ctx, u)
                                            if (local != null && local.exists() && local.length() > 0L) {
                                                val headers = mapOf(
                                                    "Access-Control-Allow-Origin" to "*",
                                                    "Content-Type" to "application/pdf"
                                                )
                                                return WebResourceResponse("application/pdf", "binary", 200, "OK", headers, FileInputStream(local))
                                            }
                                        }

                                        // Return from WebCacheVault if cached offline
                                        if (WebCacheVault.has(ctx, u)) {
                                            val cached = WebCacheVault.getCachedResponse(ctx, u)
                                            if (cached != null) return cached
                                        }

                                        // Fallback for non-cached images offline: return transparent 1x1 PNG to avoid broken document icons
                                        if (cleanLower.endsWith(".png") || cleanLower.endsWith(".jpg") ||
                                            cleanLower.endsWith(".jpeg") || cleanLower.endsWith(".webp") ||
                                            cleanLower.endsWith(".svg") || cleanLower.endsWith(".gif") ||
                                            cleanLower.contains("/_next/image")
                                        ) {
                                            return WebResourceResponse("image/png", null, 200, "OK", emptyMap(), ByteArrayInputStream(WebCacheVault.EMPTY_PNG))
                                        }

                                        // If main frame requested while offline and NOT in WebCacheVault:
                                        // Return offline.html asset stream directly so Chromium never shows chrome error
                                        if (req.isForMainFrame) {
                                            try {
                                                val stream = ctx.assets.open("offline.html")
                                                val headers = mapOf(
                                                    "Content-Type" to "text/html; charset=utf-8",
                                                    "Cache-Control" to "no-cache, no-store, must-revalidate"
                                                )
                                                return WebResourceResponse("text/html", "utf-8", 200, "OK", headers, stream)
                                            } catch (_: Exception) {}
                                        }

                                        return null
                                    }

                                    // Online: serve cached subresources if available for maximum speed (never for dynamic list/data APIs)
                                    if (isGet && !req.isForMainFrame && !WebCacheVault.isDynamicListOrDataApi(u) && WebCacheVault.has(ctx, u)) {
                                        val cached = WebCacheVault.getCachedResponse(ctx, u)
                                        if (cached != null) return cached
                                    }

                                    // Online: precache assets in background
                                    if (isGet && WebCacheVault.isCacheable(u) && !WebCacheVault.has(ctx, u)) {
                                        val isImg = cleanLower.endsWith(".png") || cleanLower.endsWith(".jpg") ||
                                            cleanLower.endsWith(".jpeg") || cleanLower.endsWith(".webp") ||
                                            cleanLower.endsWith(".svg") || cleanLower.endsWith(".gif") ||
                                            cleanLower.contains("/_next/image")
                                        if (isImg) {
                                            try {
                                                val fetched = WebCacheVault.fetchAndCache(ctx, req)
                                                if (fetched != null) return fetched
                                            } catch (_: Exception) {}
                                        } else {
                                            WebCacheVault.cacheUrlAsync(ctx, u)
                                        }
                                    }

                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val u = request?.url?.toString() ?: return false
                                    val wv = view ?: return false
                                    if (u.startsWith("chrome-error://") || u.startsWith("about:neterror") || u.contains("chromewebdata") || u.contains("/offline")) {
                                        showOffline(wv, force = true)
                                        return true
                                    }
                                    if (u.contains("/my-learning")) {
                                        navigateTo("https://www.wisdom-tower-academy.live/learning", 1)
                                        return true
                                    }
                                    // U1 Option A: study tools open as a global overlay without changing tabs or clearing workspace
                                    if (u.contains("/learning") && u.contains("tool=tutor")) {
                                        activeStudyTool = "tutor"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && u.contains("tool=calc")) {
                                        activeStudyTool = "calculator"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && u.contains("tool=time")) {
                                        activeStudyTool = "timer"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && u.contains("tool=plan")) {
                                        activeStudyTool = "planner"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && u.contains("tool=note")) {
                                        activeStudyTool = "notes"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && (u.contains("tool=goal") || u.contains("tool=target"))) {
                                        activeStudyTool = "targets"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && (u.contains("tool=analytic") || u.contains("tool=status"))) {
                                        activeStudyTool = "status"
                                        menuExpanded = false
                                        return true
                                    }
                                    if (u.contains("/learning") && u.contains("tool=")) {
                                        val toolTitle = when {
                                            u.contains("tool=tutor") -> "AI Tutor"
                                            u.contains("tool=calc") -> "Scientific Calculator"
                                            u.contains("tool=note") -> "Study Notebook"
                                            u.contains("tool=time") -> "Study Timer"
                                            u.contains("tool=plan") -> "Study Planner"
                                            else -> "Study Tool"
                                        }
                                        openToolOverlay(u, toolTitle)
                                        return true
                                    }
                                    if (OfflineVault.isPdfUrl(u) || u.endsWith(".pdf", ignoreCase = true) || u.contains("/pdf")) {
                                        view?.let { openOrDownloadPdf(it, ctx, u) }
                                        return true
                                    }
                                    val host = request.url?.host?.lowercase() ?: ""
                                    val isInternal = host.contains("wisdom-tower-academy.live") ||
                                        host.contains("wisdomtower.tech")
                                    if (!isInternal && !u.startsWith("file://") &&
                                        (u.startsWith("http://") || u.startsWith("https://") ||
                                         u.startsWith("tg:") || u.startsWith("tel:") || u.startsWith("mailto:"))
                                    ) {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                                        } catch (_: Exception) { }
                                        return true
                                    }
                                    return false
                                }
                            }

                            setDownloadListener(DownloadListener { url, _, _, _, _ ->
                                openOrDownloadPdf(this, ctx, url)
                            })

                            val target = lastTargetUrl.ifBlank { SITE }
                            if (isOnline(ctx)) {
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                loadUrl(target)
                            } else {
                                settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                                if (WebCacheVault.has(ctx, target) || WebCacheVault.hasAnyPage(ctx)) {
                                    loadUrl(target)
                                } else {
                                    showOffline(this, force = true)
                                }
                            }
                            webView = this
                        }
                    },
                    update = { wv ->
                        wv.setBackgroundColor(activeWebBgArgb)
                        if (wv.settings.textZoom != activeWebZoom) {
                            wv.settings.textZoom = activeWebZoom
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = webRevealAlpha }
                )

                // V2 push depth: recede all native tabs beneath full-screen overlays.
                val hasNativePush = activeWorkspace != null ||
                    selectedPackage != null ||
                    activeGuideSlug != null ||
                    showCompetitions ||
                    activeDrawerScreen != null ||
                    showNotifications ||
                    activeToolOverlayUrl != null ||
                    adminConsoleUrl != null

                // Native Home Screen (Phase A2 / B)
                WisdomTabLayer(tab = 0, selectedIndex = selectedIndex, recede = hasNativePush) {
                    HomeScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(10f),
                        isLoggedIn = isLoggedIn,
                        userName = currentProfile?.fullName ?: currentUser?.fullName,
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Learning Landing Shell (Phase A4 / B)
                WisdomTabLayer(tab = 1, selectedIndex = selectedIndex, active = activeStudyUrl == null, recede = hasNativePush) {
                    LearningScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(10f),
                        isLoggedIn = isLoggedIn,
                        userProfile = currentProfile,
                        packageList = catalogPackages,
                        onOpenTool = { toolUrl ->
                            navigateTo("https://www.wisdom-tower-academy.live$toolUrl")
                        },
                        onOpenHub = { hubPath ->
                            val matchedPkg = catalogPackages.find { it.path == hubPath || hubPath.startsWith(it.path) }
                            if (matchedPkg != null) {
                                activeWorkspace = Triple(matchedPkg.name, "Enrolled Course", hubPath)
                            } else {
                                val fullUrl = if (hubPath.startsWith("http")) hubPath else "https://www.wisdom-tower-academy.live$hubPath"
                                activeStudyUrl = fullUrl
                                navigateTo(fullUrl, 1)
                            }
                        },
                        onSelectCourse = { pkg ->
                            markPackageOrigin()
                            selectedPackage = pkg
                            selectedIndex = 0
                        },
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Package Detail Screen (opened from Home, Learning, or deep links; tab 2 now opens Lab)
                val currentPkg = selectedPackage
                WisdomGrowLayer(item = currentPkg, zIndexValue = 12f) { shownPkg -> // V5b shrink
                    PackageDetailScreen(
                        pkg = shownPkg,
                        onBack = { leavePackage() },
                        onOpenSubjectWorkspace = { title, subtitle, path ->
                            activeWorkspace = Triple(title, subtitle, path)
                        },
                        onStartLearning = { studyPath ->
                            val fullUrl = if (studyPath.startsWith("http")) studyPath else "https://www.wisdom-tower-academy.live$studyPath"
                            if (fullUrl.contains("tool=")) {
                                navigateTo(fullUrl)
                            } else {
                                activeWorkspace = Triple(shownPkg.name, "Academy Package", studyPath)
                            }
                        },
                        onUnlock = { checkoutPath ->
                            val fullUrl = if (checkoutPath.startsWith("http")) checkoutPath else "https://www.wisdom-tower-academy.live$checkoutPath"
                            openToolOverlay(fullUrl, "Package Checkout")
                        },
                        isLoggedIn = isLoggedIn,
                        backEnabled = activeWorkspace == null && currentPkg != null, // BACKFIX-S7
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(12f)
                    )
                }

                // UX-CONSISTENCY-2026-10-17: every "Sign in to ..." pill opens the Account tab (native sign-in)
                androidx.compose.runtime.SideEffect {
                    com.wisdomtower.academy.ui.auth.SignInNavigator.open = { handleGlobalNav("/login") }
                }

                // Native Study Workspace (6 Learning Hubs Depth)
                var workspaceHasInnerSubView by remember { mutableStateOf(false) }
                LaunchedEffect(activeWorkspace) {
                    if (activeWorkspace == null) workspaceHasInnerSubView = false
                }
                WisdomPushLayer(
                    item = activeWorkspace,
                    zIndexValue = 18f,
                    onBack = if (workspaceHasInnerSubView) null else ({ activeWorkspace = null })
                ) { currentWs ->
                    StudyWorkspaceScreen(
                        title = currentWs.first,
                        scopeSubtitle = currentWs.second,
                        basePath = currentWs.third,
                        onBack = { activeWorkspace = null },
                        onOpenHub = { _, hubUrl ->
                            // S12-P1: close the overlays, otherwise the hub loads UNDER the workspace
                            activeWorkspace = null
                            selectedPackage = null
                            activeStudyUrl = hubUrl
                            navigateTo(hubUrl, 1)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(18f),
                        onSubViewActiveChanged = { hasInner -> workspaceHasInnerSubView = hasInner }
                    )
                }

                // Native Account Command Center Shell (Phase A5 / B)
                WisdomTabLayer(tab = 3, selectedIndex = selectedIndex, recede = hasNativePush) {
                    AccountScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(10f),
                        isLoggedIn = isLoggedIn,
                        userName = currentProfile?.fullName ?: currentUser?.fullName,
                        userEmail = currentProfile?.email ?: currentUser?.email,
                        userProfile = currentProfile,
                        onSignOut = {
                            AuthStateManager.signOut(webView)
                        },
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Preferences & Settings Shell (Phase A5)
                WisdomTabLayer(tab = 4, selectedIndex = selectedIndex, recede = hasNativePush) {
                    SettingsScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(10f),
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Guides & Static Resources (Phase A6)
                WisdomPushLayer(item = activeGuideSlug, zIndexValue = 15f, onBack = { activeGuideSlug = null }) { guideSlugNow ->
                    GuidesScreen(
                        initialSlug = guideSlugNow,
                        onBack = { activeGuideSlug = null },
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(15f)
                    )
                }

                // C4-competitions-trophy: native competitions screen (trophy)
                WisdomPushLayer(item = if (showCompetitions) true else null, zIndexValue = 17f, onBack = { showCompetitions = false }) { _ ->
                    CompetitionsHubScreen(
                        onBack = { showCompetitions = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(17f)
                    )
                }

                // ADMIN-host: Admin Console in its own WebView, between the top bar and the bottom navigation
                val adminUrlNow = adminConsoleUrl
                if (adminUrlNow != null) {
                    com.wisdomtower.academy.ui.admin.AdminConsoleScreen(
                        url = adminUrlNow,
                        onClose = { adminConsoleUrl = null },
                        onLeaveToApp = { link ->
                            adminConsoleUrl = null
                            navigateTo(link)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(18f)
                    )
                }

                // P15-native-notifications: native notifications screen (bell)
                // M7-motion: opens and closes with the shared push layer; the item is the open id ("" = list) so the screen keeps its content while it slides out
                WisdomPushLayer(item = if (showNotifications) (notificationOpenId ?: "") else null, zIndexValue = 17f, onBack = { showNotifications = false; notificationOpenId = null }) { openIdNow ->
                    NotificationsScreen(
                        onBack = { showNotifications = false; notificationOpenId = null }, // R6-notif-open
                        openId = openIdNow.ifEmpty { null },
                        onOpenUrl = handleGlobalNav,
                        onSignIn = {
                            resetOverlays()
                            selectedIndex = 3
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(17f)
                    )
                }

                // Native Drawer Screens (About, Contact, FAQ, Privacy, Terms)
                // U1 Option A: raised to zIndex 25f so they open above StudyWorkspaceScreen (18f)
                if (activeDrawerScreen != null) {
                    BackHandler(enabled = true) { activeDrawerScreen = null }
                }
                // M11-drawer-push: shared push / pop layer; the item is the open drawer screen so it keeps its content while it slides out
                WisdomPushLayer(item = activeDrawerScreen, zIndexValue = 25f, onBack = { activeDrawerScreen = null }) { drawerScreenNow ->
                    when (drawerScreenNow) {
                        "about" -> AboutScreen(
                            onBack = { activeDrawerScreen = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(25f)
                        )
                        "contact" -> ContactScreen(
                            onBack = { activeDrawerScreen = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(25f)
                        )
                        "faq" -> FaqScreen(
                            onBack = { activeDrawerScreen = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(25f)
                        )
                        "privacy" -> PrivacyScreen(
                            onBack = { activeDrawerScreen = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(25f)
                        )
                        "terms" -> TermsScreen(
                            onBack = { activeDrawerScreen = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(25f)
                        )
                    }
                }

                // Native Global Study Tools Overlays (U1 Option A: accessible from any screen at zIndex 120f)
                // T1: tool overlay and drawer screens have local BackHandler
                val currentTool = activeStudyTool
                if (currentTool != null) {
                    BackHandler(enabled = true) { activeStudyTool = null }
                    // V8 tool sheet: spring arrival and drag-down to close (ui/theme/WisdomToolSheet.kt)
                    com.wisdomtower.academy.ui.theme.WisdomToolSheet(
                        sheetKey = currentTool,
                        onDismiss = { activeStudyTool = null }
                    ) {
                    when (currentTool) {
                        "tutor" -> NativeTutorScreen(
                            onBack = { activeStudyTool = null },
                            courseContext = activeWorkspace?.first,
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "calculator" -> NativeCalculatorScreen(
                            onBack = { activeStudyTool = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "timer" -> NativeTimerScreen(
                            onBack = { activeStudyTool = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "planner" -> NativePlannerScreen(
                            onBack = { activeStudyTool = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "notes" -> NativeNotebookScreen(
                            onBack = { activeStudyTool = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "targets" -> NativeTargetsScreen(
                            onBack = { activeStudyTool = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                        "status" -> NativeStatusScreen(
                            onBack = { activeStudyTool = null },
                            isLoggedIn = isLoggedIn,
                            studentName = currentProfile?.fullName ?: currentUser?.fullName,
                            educationLevel = currentProfile?.educationLevel,
                            stream = currentProfile?.stream,
                            dailyGoalMinutes = currentProfile?.dailyStudyGoalMinutes?.takeIf { it > 0 } ?: 45,
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(120f)
                        )
                    }
                    }
                }

                // Restored & Fixed Custom Animated Loader Overlay:
                // - Transparent background only (solid BarBg only on initial cold splash)
                // - NO text at all (no titles, no captions)
                // - NO percent (no 20%, 80%, etc.)
                // - NO card, NO panel, NO dim box
                // - ONE continuous stable animation (same 110.dp scale, same center, zero size jumps)
                val isLoaderVisible = (isInitialLoading || isNavigating) && (!minSplashElapsed || (selectedIndex == 1 && activeStudyUrl != null))
                AnimatedVisibility(
                    visible = isLoaderVisible,
                    enter = fadeIn(tween(140, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(200, easing = FastOutSlowInEasing)),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(95f)
                ) {
                    // BG-LOADING: the start-up loader draws the chosen app background, not a solid navy fill
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isInitialLoading) Modifier.appBackdrop() else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        CustomCenteredLoader()
                    }
                }
            }
        }

        // Study Tool Overlay Layer (Phase 2 P2-E: scale 0.96 -> 1 + fade 280 ms enter, 180 ms exit)
        val overlayReduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = activeToolOverlayUrl != null,
            enter = if (overlayReduceMotion) {
                fadeIn(snap())
            } else {
                scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)
                ) + fadeIn(tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing))
            },
            exit = if (overlayReduceMotion) {
                fadeOut(snap())
            } else {
                scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)
                ) + fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing))
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(130f)
        ) {
            BackHandler(enabled = activeToolOverlayUrl != null) {
                val twv = toolOverlayWebView
                if (twv != null && twv.canGoBack()) {
                    val list = twv.copyBackForwardList()
                    val currIdx = list.currentIndex
                    if (currIdx > 0) {
                        twv.goBack()
                        return@BackHandler
                    }
                }
                closeToolOverlay()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .appBackdrop()
                    .imePadding()
            ) {
                // Dedicated Thin Native Header Bar with Back / Title / Done button
                Surface(
                    color = dayNight(Color(0xFF070D18), ShellOverlayIvory),
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    closeToolOverlay()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close tool overlay",
                                    tint = Accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = activeToolOverlayTitle,
                                color = WisdomInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        // Explicit Red "Close" Button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(dayNight(Color(0x26EF4444), WisdomAccentRose.copy(alpha = 0.10f)))
                                .border(BorderStroke(1.dp, dayNight(Color(0x66EF4444), WisdomAccentRose.copy(alpha = 0.40f))), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    closeToolOverlay()
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Close",
                                color = dayNight(Color(0xFFF87171), WisdomAccentRose),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CardBorderSubtle)
                )

                // Tool Overlay WebView
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .appBackdrop()
                ) {
                    activeToolOverlayUrl?.let { toolUrl ->
                        val overlayZoom = (LocalUiScale.current.factor * 100f).roundToInt().coerceIn(50, 150)
                        val overlayBgArgb = AppBackground.selected.base.toArgb()
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    setBackgroundColor(overlayBgArgb)
                                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        databaseEnabled = true
                                        setSupportZoom(true)
                                        builtInZoomControls = true
                                        displayZoomControls = false
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        mediaPlaybackRequiresUserGesture = false
                                        textZoom = overlayZoom
                                        cacheMode = if (isOnline(ctx)) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                                        userAgentString = "${settings.userAgentString} WisdomTowerApp wta-native"
                                    }
                                    try {
                                        CookieManager.getInstance().setAcceptCookie(true)
                                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    } catch (_: Exception) {}
                                    var overlayShowingOffline = false

                                    fun loadToolTarget(wv: WebView, urlToLoad: String) {
                                        val online = isOnline(ctx)
                                        wv.settings.cacheMode = if (online) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                                        if (online) {
                                            overlayShowingOffline = false
                                            activeToolOverlayLoading = true
                                            lastLoadedOverlayUrl = urlToLoad
                                            wv.loadUrl(urlToLoad)
                                        } else {
                                            try {
                                                wv.stopLoading()
                                            } catch (_: Exception) {}
                                            overlayShowingOffline = true
                                            activeToolOverlayLoading = false
                                            wv.loadUrl(OFFLINE_ASSET)
                                        }
                                    }

                                    val overlayBridge = object {
                                        @JavascriptInterface
                                        fun reloadLastOnlinePage() {
                                            mainHandler.post {
                                                val wv = toolOverlayWebView ?: return@post
                                                val online = isOnline(ctx)
                                                if (online) {
                                                    overlayShowingOffline = false
                                                    activeToolOverlayLoading = true
                                                    val urlToLoad = activeToolOverlayUrl ?: toolUrl
                                                    wv.settings.cacheMode = WebSettings.LOAD_DEFAULT
                                                    try {
                                                        wv.stopLoading()
                                                    } catch (_: Exception) {}
                                                    lastLoadedOverlayUrl = urlToLoad
                                                    wv.loadUrl(urlToLoad)
                                                } else {
                                                    mainHandler.postDelayed({
                                                        wv.evaluateJavascript("if(typeof onRetryFailed==='function')onRetryFailed();", null)
                                                    }, 700L)
                                                }
                                            }
                                        }
                                        @JavascriptInterface
                                        fun syncAuthSession(sessionJson: String?) {
                                            mainHandler.post {
                                                AuthStateManager.syncAuthSession(sessionJson)
                                                if (!sessionJson.isNullOrBlank() && sessionJson != "null" && sessionJson.length > 20) {
                                                    val curUrl = toolOverlayWebView?.url.orEmpty()
                                                    val overlayTarget = activeToolOverlayUrl.orEmpty()
                                                    val isAuth = curUrl.contains("/login") || curUrl.contains("/signup") ||
                                                                 curUrl.contains("/signin") || curUrl.contains("/register") ||
                                                                 overlayTarget.contains("/login") || overlayTarget.contains("/signup") ||
                                                                 overlayTarget.contains("/signin") || overlayTarget.contains("/register")
                                                    if (isAuth) {
                                                        val uId = AuthStateManager.currentUser.value?.id
                                                        val tok = AuthStateManager.currentUser.value?.accessToken
                                                        if (AuthStateManager.shouldNotifyAuthSuccess(uId, tok)) {
                                                            Toast.makeText(ctx, "Signed in successfully — Welcome back!", Toast.LENGTH_SHORT).show()
                                                        }
                                                        closeToolOverlay()
                                                    }
                                                }
                                            }
                                        }
                                        @JavascriptInterface
                                        fun returnToStudyPage() {
                                            mainHandler.post { closeToolOverlay() }
                                        }
                                        @JavascriptInterface
                                        fun closeOverlay() {
                                            mainHandler.post { closeToolOverlay() }
                                        }
                                        @JavascriptInterface
                                        fun closeTool() {
                                            mainHandler.post { closeToolOverlay() }
                                        }
                                        @JavascriptInterface
                                        fun dismissOverlay() {
                                            mainHandler.post { closeToolOverlay() }
                                        }
                                        @JavascriptInterface
                                        fun onClose() {
                                            mainHandler.post { closeToolOverlay() }
                                        }
                                        @JavascriptInterface
                                        fun isOverlay(): Boolean = true
                                        @JavascriptInterface
                                        fun isNativeApp(): Boolean = true
                                    }
                                    addJavascriptInterface(overlayBridge, "AndroidOfflineVault")
                                    addJavascriptInterface(overlayBridge, "AndroidBridge")
                                    addJavascriptInterface(overlayBridge, "Android")
                                    addJavascriptInterface(overlayBridge, "WisdomTower")
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            val currentUrl = view?.url.orEmpty()
                                            val isOfflinePage = currentUrl.contains("offline.html") || currentUrl.startsWith("file://")
                                            if (newProgress >= 70 && !isOfflinePage) {
                                                view?.evaluateJavascript("document.documentElement.classList.add('wta-native-app');document.documentElement.classList.add('wta-tool-overlay');", null)
                                                view?.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                                view?.evaluateJavascript(AUTH_BRIDGE_JS, null)
                                            }
                                            // V9 cover until paint: the overlay loader waits for onPageCommitVisible; progress releases only the offline page
                                            if (newProgress >= 85 && isOfflinePage) {
                                                activeToolOverlayLoading = false
                                            }
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                            val cur = url.orEmpty()
                                            val isOfflinePage = cur.contains("offline.html") || cur.startsWith("file://")
                                            if (!isOfflinePage) {
                                                overlayShowingOffline = false
                                                activeToolOverlayLoading = true
                                                AuthStateManager.injectSessionIntoWebView(view)
                                                view?.evaluateJavascript("document.documentElement.classList.add('wta-native-app');document.documentElement.classList.add('wta-tool-overlay');", null)
                                                view?.evaluateJavascript(EARLY_HIDE_CHROME_JS, null)
                                                view?.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                                view?.evaluateJavascript(AUTH_BRIDGE_JS, null)
                                            } else {
                                                overlayShowingOffline = true
                                                activeToolOverlayLoading = false
                                            }
                                        }

                                        override fun onPageCommitVisible(view: WebView?, url: String?) {
                                            // V9 cover until paint: the first frame of the page is on screen, remove the loader
                                            activeToolOverlayLoading = false
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            val cur = url.orEmpty()
                                            val isOfflinePage = cur.contains("offline.html") || cur.startsWith("file://")
                                            activeToolOverlayLoading = false
                                            if (!isOfflinePage) {
                                                overlayShowingOffline = false
                                                AuthStateManager.injectSessionIntoWebView(view)
                                                view?.evaluateJavascript("document.documentElement.classList.add('wta-native-app');document.documentElement.classList.add('wta-tool-overlay');", null)
                                                view?.evaluateJavascript(EARLY_HIDE_CHROME_JS, null)
                                                view?.evaluateJavascript(NATIVE_CHROME_JS, null)
                                                view?.evaluateJavascript(AI_TUTOR_CHROME_JS, null)
                                                view?.evaluateJavascript(PRECACHE_AND_UNBLOCK_JS, null)
                                                view?.evaluateJavascript(AUTH_BRIDGE_JS, null)
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame != true) return
                                            val wv = view ?: return
                                            val failedUrl = request.url?.toString().orEmpty()
                                            if (failedUrl.startsWith("file:///android_asset/")) return
                                            mainHandler.post {
                                                try {
                                                    wv.stopLoading()
                                                } catch (_: Exception) {}
                                                overlayShowingOffline = true
                                                activeToolOverlayLoading = false
                                                wv.loadUrl(OFFLINE_ASSET)
                                            }
                                        }

                                        @Deprecated("Deprecated in Java")
                                        override fun onReceivedError(
                                            view: WebView?,
                                            errorCode: Int,
                                            description: String?,
                                            failingUrl: String?
                                        ) {
                                            val wv = view ?: return
                                            val failedUrl = failingUrl.orEmpty()
                                            if (failedUrl.startsWith("file:///android_asset/")) return
                                            mainHandler.post {
                                                try {
                                                    wv.stopLoading()
                                                } catch (_: Exception) {}
                                                overlayShowingOffline = true
                                                activeToolOverlayLoading = false
                                                wv.loadUrl(OFFLINE_ASSET)
                                            }
                                        }

                                        override fun shouldInterceptRequest(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): WebResourceResponse? {
                                            val req = request ?: return null
                                            val u = req.url?.toString() ?: return null
                                            val isGet = (req.method?.uppercase() ?: "GET") == "GET"
                                            val cleanLower = u.lowercase()
                                            if (isGet && (cleanLower.contains("animation.gif") || cleanLower.contains("brand/animation.gif"))) {
                                                try {
                                                    val stream = ctx.assets.open("brand/animation.gif")
                                                    val headers = mapOf(
                                                        "Access-Control-Allow-Origin" to "*",
                                                        "Cache-Control" to "public, max-age=31536000"
                                                    )
                                                    return WebResourceResponse("image/gif", null, 200, "OK", headers, stream)
                                                } catch (_: Exception) {
                                                    val bytes = BrandBytes.gif(ctx)
                                                    if (bytes.isNotEmpty()) {
                                                        return WebResourceResponse("image/gif", null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(bytes))
                                                    }
                                                }
                                            }
                                            if (isGet && (cleanLower.contains("logo.png") || cleanLower.contains("brand/logo.png"))) {
                                                try {
                                                    val stream = ctx.assets.open("brand/logo.png")
                                                    val headers = mapOf(
                                                        "Access-Control-Allow-Origin" to "*",
                                                        "Cache-Control" to "public, max-age=31536000"
                                                    )
                                                    return WebResourceResponse("image/png", null, 200, "OK", headers, stream)
                                                } catch (_: Exception) {
                                                    val bytes = BrandBytes.logo(ctx)
                                                    if (bytes.isNotEmpty()) {
                                                        return WebResourceResponse("image/png", null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(bytes))
                                                    }
                                                }
                                            }
                                            return super.shouldInterceptRequest(view, request)
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val u = request?.url?.toString() ?: return false
                                            val host = request.url?.host?.lowercase() ?: ""
                                            val isInternal = host.contains("wisdom-tower-academy.live") || host.contains("wisdomtower.tech")
                                            if (isInternal && !u.contains("tool=")) {
                                                closeToolOverlay()
                                                navigateTo(u)
                                                return true
                                            }
                                            if (!isInternal && !u.startsWith("file://")) {
                                                try {
                                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                                                } catch (_: Exception) {}
                                                return true
                                            }
                                            return false
                                        }
                                    }
                                    toolOverlayWebView = this
                                    loadToolTarget(this, toolUrl)
                                }
                            },
                            update = { wv ->
                                wv.setBackgroundColor(overlayBgArgb)
                                if (wv.settings.textZoom != overlayZoom) {
                                    wv.settings.textZoom = overlayZoom
                                }
                                if (lastLoadedOverlayUrl != toolUrl) {
                                    val online = isOnline(wv.context)
                                    wv.settings.cacheMode = if (online) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                                    if (online) {
                                        activeToolOverlayLoading = true
                                        lastLoadedOverlayUrl = toolUrl
                                        wv.loadUrl(toolUrl)
                                    } else {
                                        try {
                                            wv.stopLoading()
                                        } catch (_: Exception) {}
                                        activeToolOverlayLoading = false
                                        wv.loadUrl(OFFLINE_ASSET)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (activeToolOverlayLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop(),
                            contentAlignment = Alignment.Center
                        ) {
                            CustomCenteredLoader()
                        }
                    }
                }
            }
        }

        // Native Glass Side Menu (Phase 3 P3-I: Glass1 card radius 24, top-left scale 0.96+fade 280 ms / 180 ms)
        val drawerReduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = menuExpanded,
            enter = if (drawerReduceMotion) fadeIn(snap()) else fadeIn(tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)),
            exit = if (drawerReduceMotion) fadeOut(snap()) else fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)),
            modifier = Modifier.zIndex(150f)
        ) {
            BackHandler(enabled = menuExpanded) { menuExpanded = false }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.40f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { menuExpanded = false }
            ) {
                val drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(270.dp)
                        .animateEnterExit(
                            enter = if (drawerReduceMotion) fadeIn(snap()) else scaleIn(
                                initialScale = 0.96f,
                                transformOrigin = TransformOrigin(0f, 0f),
                                animationSpec = tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)
                            ) + fadeIn(tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)),
                            exit = if (drawerReduceMotion) fadeOut(snap()) else scaleOut(
                                targetScale = 0.96f,
                                transformOrigin = TransformOrigin(0f, 0f),
                                animationSpec = tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)
                            ) + fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing))
                        )
                        .clip(drawerShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(dayNight(Color(0xD9152238), ShellOverlayIvory), dayNight(Color(0xD90D1829), Color(0xEBF4F0E6)))
                            )
                        )
                        .border(
                            BorderStroke(1.dp, dayNight(Color.White.copy(alpha = 0.14f), WisdomBorderWhite)),
                            drawerShape
                        )
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* prevent close when clicking drawer content */ }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp)
                    ) {
                        // Top of menu: Brand ONLY (No subtitles, no extra tags)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                                ) {
                                    BrandLogo(size = 30.dp)
                                }
                                Text(
                                    text = "Wisdom Tower",
                                    color = WisdomInk,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    menuExpanded = false
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close menu",
                                    tint = Muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(CardBorderSubtle)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Compact, tight item rows with less wasted width & height
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Section: TOOLS (Navigates WebView to website Learning tools)
                            Text(
                                text = "TOOLS",
                                color = Accent.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )

                            DrawerCompactRow(
                                icon = Icons.Filled.AutoAwesome,
                                label = "AI Tutor",
                                index = 0,
                                onClick = {
                                    menuExpanded = false
                                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=tutor")
                                }
                            )

                            DrawerCompactRow(
                                icon = Icons.Filled.Calculate,
                                label = "Calculator",
                                index = 1,
                                onClick = {
                                    menuExpanded = false
                                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=calculator")
                                }
                            )

                            DrawerCompactRow(
                                icon = Icons.Filled.EditNote,
                                label = "Notebook",
                                index = 2,
                                onClick = {
                                    menuExpanded = false
                                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=notes")
                                }
                            )

                            DrawerCompactRow(
                                icon = Icons.Filled.Timer,
                                label = "Timer",
                                index = 3,
                                onClick = {
                                    menuExpanded = false
                                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=timer")
                                }
                            )

                            DrawerCompactRow(
                                icon = Icons.Filled.CalendarMonth,
                                label = "Planner",
                                index = 4,
                                onClick = {
                                    menuExpanded = false
                                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=planner")
                                }
                            )

                            // DRAWER-CLEAN: Refresh row removed from the drawer
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(CardBorderSubtle)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "SUPPORT & ABOUT",
                                color = Accent.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )

                            overflowMenuLinks.forEachIndexed { linkIndex, link ->
                                DrawerCompactRow(
                                    icon = link.icon,
                                    label = link.label,
                                    index = 5 + linkIndex,
                                    onClick = {
                                        menuExpanded = false
                                        when (link.label) {
                                            "About Academy" -> activeDrawerScreen = "about"
                                            "Contact & Support" -> activeDrawerScreen = "contact"
                                            "FAQ" -> activeDrawerScreen = "faq"
                                            "Privacy Policy" -> activeDrawerScreen = "privacy"
                                            "Terms of Service" -> activeDrawerScreen = "terms"
                                            else -> handleGlobalNav(link.url)
                                        }
                                    }
                                )
                            }
                            // TELEGRAM-JOIN (owner order 2026-12-03): "Join us on Telegram" button at the end of the drawer
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Accent.copy(alpha = 0.16f))
                                    .border(BorderStroke(1.dp, Accent.copy(alpha = 0.55f)), RoundedCornerShape(14.dp))
                                    .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        menuExpanded = false
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/wisdom_tower_academy")))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Could not open Telegram.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = Accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Join us on Telegram",
                                    color = Accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                    }
                }
            }
        }

        if (showTimerControlDialog) {
            TimerControlDialog(
                remainingSeconds = timerRemainingSeconds,
                isRunning = isTimerRunning,
                isPaused = isTimerPaused,
                onTogglePlayPause = {
                    if (com.wisdomtower.academy.ui.study.NativeFocusTimer.isActive()) {
                        com.wisdomtower.academy.ui.study.NativeFocusTimer.togglePlayPause()
                    } else if (isTimerRunning) {
                        isTimerRunning = false
                        isTimerPaused = true
                        val js = "(function(){try{" +
                            "window.dispatchEvent(new CustomEvent('wta-study-timer-control',{detail:{action:'pause'}}));" +
                            "var raw=localStorage.getItem('wt_focus_timer_v1');" +
                            "if(raw){var s=JSON.parse(raw);s.running=false;s.endAt=null;s.leftWhenPaused=$timerRemainingSeconds;localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));window.dispatchEvent(new CustomEvent('wt-focus-timer'));}" +
                            "}catch(e){}})();"
                        webView?.evaluateJavascript(js, null)
                    } else {
                        isTimerRunning = true
                        isTimerPaused = false
                        val js = "(function(){try{" +
                            "window.dispatchEvent(new CustomEvent('wta-study-timer-control',{detail:{action:'resume'}}));" +
                            "var raw=localStorage.getItem('wt_focus_timer_v1');" +
                            "if(raw){var s=JSON.parse(raw);s.running=true;s.endAt=Date.now()+($timerRemainingSeconds*1000);localStorage.setItem('wt_focus_timer_v1',JSON.stringify(s));window.dispatchEvent(new CustomEvent('wt-focus-timer'));}" +
                            "}catch(e){}})();"
                        webView?.evaluateJavascript(js, null)
                    }
                },
                onStop = stopStudyTimerWithEndFlow,
                onOpenLearning = {
                    showTimerControlDialog = false
                    navigateTo("https://www.wisdom-tower-academy.live/learning?tool=timer")
                },
                onDismiss = { showTimerControlDialog = false }
            )
        }

        if (showExitDialog) {
            ExitGuiltDialog(
                onStay = { showExitDialog = false },
                onExit = {
                    showExitDialog = false
                    activity?.finish()
                }
            )
        }

        // O3: start-up cover (marker: O3: start-up cover). Full screen, above the top bar, the bottom nav and every overlay.
        // Draws the chosen app background, a big loader, and swallows ALL touches so nothing underneath can be tapped
        // or scrolled while the app starts. Ends when isInitialLoading ends (first page rendered, or the 3.5 s
        // fail-safe), then fades out in 220 ms. No enter animation: it must be there from the first frame.
        var startupTickFraction by remember { mutableStateOf(0.28f) }
        LaunchedEffect(isInitialLoading) {
            if (isInitialLoading) {
                val steps = listOf(0.34f, 0.48f, 0.62f, 0.76f, 0.88f, 0.96f)
                for (step in steps) {
                    delay(260L)
                    if (step > startupTickFraction) startupTickFraction = step
                }
            } else {
                startupTickFraction = 1f
            }
        }
        val liveLaunchProgress = when {
            !isInitialLoading || (pageRendered && minSplashElapsed) -> 1f
            pageRendered -> maxOf(startupTickFraction, 0.94f)
            webProgress > 0 -> maxOf(startupTickFraction, 0.30f + (webProgress.coerceIn(0, 100) / 100f) * 0.64f)
            else -> startupTickFraction
        }
        AnimatedVisibility(
            visible = isInitialLoading,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = fadeOut(tween(420, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1000f)
        ) {
            AcademyLaunchScreen(
                statusLabel = if (isInitiallyOnline) "Preparing your academic workspace…" else "Loading offline academic vault…",
                progress = liveLaunchProgress
            )
        }

        val labMotionReduced = LocalReduceMotion.current
        AnimatedVisibility(
            visible = labOpen,
            enter = if (labMotionReduced) {
                fadeIn(snap())
            } else {
                slideInHorizontally(
                    initialOffsetX = { it / 12 },
                    animationSpec = tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)
                ) + fadeIn(tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing))
            },
            exit = if (labMotionReduced) {
                fadeOut(snap())
            } else {
                slideOutHorizontally(
                    targetOffsetX = { it / 12 },
                    animationSpec = tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)
                ) + fadeOut(tween(WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing))
            },
            modifier = Modifier.fillMaxSize().zIndex(200f)
        ) {
            val labOwner = activity
            if (labOwner != null) {
                val labVm = remember(labOwner) {
                    ViewModelProvider(labOwner)[LabViewModel::class.java]
                }
                LabHost(
                    vm = labVm,
                    activity = labOwner,
                    onExit = { labOpen = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}


/**
 * Advanced, high-tech bottom navigation bar.
 * Clean, precise icon + typography tinting, ZERO clutter dots.
 * Icons are strictly contained within their capsule bounds with non-bouncy micro-press damping.
 * Background blends 100% seamlessly into the mobile screen bottom edge with NO gap and NO color difference.
 */
/**
 * Segmented Pill Bottom Navigation matching the Account page toggle language:
 * [ Academic Analytics & Progress ]  [ Inquiries & Support ]
 * - Shared dark capsule track: rounded-full ends, dark surface, quiet 1px border.
 * - Selected active tab: solid cyan/teal pill (stadium / 999.dp capsule),
 *   crisp #22E0FF cyan border, deep rich teal background, cyan icon & bold label.
 * - Unselected tabs: completely unboxed, quiet muted slate icon & label.
 * - Selection animation: smooth physics-based spring slide across the shared track.
 */
// FloatingPillNav v2
private val NavTrackTop = Color(0xFF101C30)
private val NavTrackBottom: Color get() = CardSurface

/** Extra width (in tab units) the selected tab gets so its label fits. 1.35 = same as v1 (2.35 : 1). */
private const val NAV_EXTRA_WEIGHT = 1.35f

/** Width weight of tab [i] while the selected position is [pos] (fractional). 1 + extra at the centre, 1 far away. */
private fun navTabWeight(i: Int, pos: Float): Float =
    1f + NAV_EXTRA_WEIGHT * (1f - kotlin.math.abs(pos - i)).coerceAtLeast(0f)

/**
 * Phase D4 + Phase 2 (P2-A): Floating glass pill bottom navigation bar.
 * - Height: 7.0% W (compact pill), inset 3.4% W from each side.
 * - Selected tab: cyan-outlined pill with icon + full label (never truncated); unselected: icon only.
 * - Spring slide uses WisdomMotion.SettleSpring, icon tint morphs in 180 ms, Tick haptic on tap.
 * - Respects LocalReduceMotion.
 */
@Composable
private fun AliveBottomNav(
    items: List<BottomNavItem>,
    selectedIndex: Int,
    onItemSelected: (Int, BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
    reselectable: Boolean = false,
) {
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val metrics = LocalWisdomGridMetrics.current
    val lastIndex = (items.size - 1).coerceAtLeast(0)
    val pos = remember { androidx.compose.animation.core.Animatable(selectedIndex.coerceIn(0, lastIndex).toFloat()) }
    LaunchedEffect(selectedIndex, reduceMotion) {
        val target = selectedIndex.coerceIn(0, lastIndex).toFloat()
        if (reduceMotion) {
            pos.snapTo(target)
        } else {
            pos.animateTo(target, WisdomMotion.SettleSpring)
        }
    }

    val trackShape = RoundedCornerShape(999.dp)
    val barHeight = metrics.bottomBarHeight
    val sideInset = metrics.bottomBarSideInset
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = sideInset, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(trackShape)
                .background(dayNight(Color.White.copy(alpha = 0.10f), ShellOverlayIvory))
                .border(
                    1.dp,
                    dayNight(Color.White.copy(alpha = 0.14f), WisdomBorderWhite),
                    trackShape
                )
        ) {
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    // child 0: the selection pill
                    Box(
                        modifier = Modifier
                            .clip(trackShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Accent.copy(alpha = 0.26f), Accent.copy(alpha = 0.12f))
                                )
                            )
                            .border(BorderStroke(1.dp, Accent.copy(alpha = 0.65f)), trackShape)
                    )
                    // children 1..n: the tabs
                    items.forEachIndexed { index, item ->
                        val selected = selectedIndex == index
                        val interactionSource = remember(index) { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed && !reduceMotion) 0.96f else 1.0f,
                            animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
                            label = "tabItemScale"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) Accent else Muted,
                            animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs, easing = WisdomMotion.MoveFadeEasing),
                            label = "tabTint"
                        )
                        Box(
                            modifier = Modifier
                                .clip(trackShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = androidx.compose.ui.semantics.Role.Tab
                                ) {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    if (index != selectedIndex || reselectable) onItemSelected(index, item)
                                }
                                .semantics { this.selected = selected },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .clipToBounds()
                                        .layout { measurable, _ ->
                                            val placeable = measurable.measure(Constraints())
                                            val near = (1f - kotlin.math.abs(pos.value.coerceIn(0f, lastIndex.toFloat()) - index))
                                                .coerceAtLeast(0f)
                                            val w = (placeable.width * near).roundToInt()
                                            layout(w, placeable.height) { placeable.placeRelative(0, 0) }
                                        }
                                        .graphicsLayer {
                                            val near = (1f - kotlin.math.abs(pos.value.coerceIn(0f, lastIndex.toFloat()) - index))
                                                .coerceAtLeast(0f)
                                            alpha = ((near - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                        }
                                ) {
                                    Text(
                                        text = item.title,
                                        color = tint,
                                        fontSize = 12.sp.atLeastPhysicalSp(11f),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.clearAndSetSemantics { }.padding(start = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { measurables, constraints ->
                val n = measurables.size - 1
                val insetPx = 4.dp.roundToPx()
                val trackW = constraints.maxWidth
                val trackH = constraints.maxHeight
                val pillHeightPx = (trackH - insetPx * 2).coerceAtLeast(28.dp.roundToPx())
                if (n <= 0) return@Layout layout(trackW, trackH) {}
                val innerPx = (trackW - insetPx * 2).coerceAtLeast(0)

                val p = pos.value.coerceIn(0f, (n - 1).coerceAtLeast(0).toFloat())
                // Slightly wider active slot (1.55 extra weight) so "Learning" and "Settings" never clip
                val weights = FloatArray(n) { i ->
                    1f + 1.55f * (1f - kotlin.math.abs(p - i)).coerceAtLeast(0f)
                }
                val total = weights.sum().coerceAtLeast(0.001f)
                val unit = innerPx / total

                val edges = IntArray(n + 1)
                var cum = 0f
                for (i in 0 until n) {
                    edges[i] = insetPx + (unit * cum).roundToInt()
                    cum += weights[i]
                }
                edges[n] = insetPx + innerPx

                val a = kotlin.math.floor(p).toInt().coerceIn(0, (n - 2).coerceAtLeast(0))
                val t = p - a
                val nextW = if (a + 1 < n) weights[a + 1] else weights[a]
                var before = 0f
                for (j in 0 until a) before += weights[j]
                val pillLeft = insetPx + (unit * (before + t * weights[a])).roundToInt()
                val pillWidth = (unit * (weights[a] * (1f - t) + nextW * t)).roundToInt().coerceAtLeast(0)

                val pill = measurables[0].measure(Constraints.fixed(pillWidth, pillHeightPx))
                val tabs = (0 until n).map { i ->
                    measurables[i + 1].measure(Constraints.fixed((edges[i + 1] - edges[i]).coerceAtLeast(0), trackH))
                }
                layout(trackW, trackH) {
                    pill.placeRelative(pillLeft, (trackH - pillHeightPx) / 2)
                    tabs.forEachIndexed { i, tab -> tab.placeRelative(edges[i], 0) }
                }
            }
        }
    }
}

/**
 * Universal high-speed centered circular animated loader.
 * Futuristic cybernetic aesthetic:
 * 1. Fast dual opposite-direction spinning neon rings (cyan & violet/indigo).
 * 2. Radial outward thick gear ticks / cog teeth rotating fast between the two circles.
 * 3. Subtle frosted card background with ambient glow (compact for page loads/navigation, full-screen for splash).
 */
/**
 * Restored and Fixed Custom Animated Loader:
 * - Brand animated logo in center (BrandLoader, showCard = false)
 * - Opposite-direction high-speed neon rings (cyan & violet/indigo)
 * - Radial outward thick gear ticks / cog teeth rotating continuously
 * - Pure transparent background: NO card, NO panel, NO dim box
 * - NO text at all (no "Loading…", no titles, no captions)
 * - NO percent (no 20%, 80%, etc.)
 * - Constant single scale (110.dp) and constant center (no size jumps, no glitches)
 */
@Composable
private fun CustomCenteredLoader(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(110.dp),
        contentAlignment = Alignment.Center
    ) {
        FuturisticGearRings(
            size = 110.dp,
            brandSize = 64.dp,
            numTicks = 16,
            tickInnerRatio = 0.68f,
            tickOuterRatio = 0.88f,
            tickWidth = 3.dp
        )
    }
}

/**
 * High-speed dual orbital neon rings with outward thick gear ticks / teeth rotating between them.
 */
@Composable
private fun FuturisticGearRings(
    size: Dp,
    brandSize: Dp,
    numTicks: Int,
    tickInnerRatio: Float,
    tickOuterRatio: Float,
    tickWidth: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // D7b: day colours for the loader (marker: D7b: day colours for the loader). Night keeps the old neon literals.
        val isDark = AppThemeMode.isDark
        val transition = rememberInfiniteTransition(label = "futuristicGear")
        val fastSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fastSpin"
        )
        val gearSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gearSpin"
        )
        val counterSpin by transition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "counterSpin"
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerOffset = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.width / 2f - 3.dp.toPx()
            val innerRadius = outerRadius * 0.62f
            val rGearInner = outerRadius * tickInnerRatio
            val rGearOuter = outerRadius * tickOuterRatio
            val tickPx = tickWidth.toPx()

            // 1. Futuristic Gear base track circle
            drawCircle(
                color = if (isDark) Color(0x3300E5FF) else Color(0x330B7285),
                radius = rGearInner,
                center = centerOffset,
                style = Stroke(width = 1.dp.toPx())
            )

            // 2. Outward thick gear teeth / ticks spinning fast
            for (i in 0 until numTicks) {
                val tickAngle = gearSpin + (i * 360f / numTicks)
                val rad = Math.toRadians(tickAngle.toDouble())
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                val p1 = Offset(centerOffset.x + rGearInner * cos, centerOffset.y + rGearInner * sin)
                val p2 = Offset(centerOffset.x + rGearOuter * cos, centerOffset.y + rGearOuter * sin)
                val tickColor = if (i % 2 == 0) {
                    if (isDark) Color(0xFF00E5FF) else Color(0xFF0B7285)
                } else {
                    if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
                }
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = tickPx,
                    cap = StrokeCap.Round
                )
            }

            // 3. Outer Neon Cyan Arc spinning fast (clockwise)
            drawArc(
                brush = Brush.sweepGradient(
                    if (isDark) {
                        listOf(
                            Color(0x0000E5FF),
                            Color(0x5500E5FF),
                            Color(0xFF00E5FF),
                            Color(0xFF38BDF8)
                        )
                    } else {
                        listOf(
                            Color(0x000B7285),
                            Color(0x550B7285),
                            Color(0xFF0B7285),
                            Color(0xFF0369A1)
                        )
                    }
                ),
                startAngle = fastSpin,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - outerRadius, centerOffset.y - outerRadius),
                size = androidx.compose.ui.geometry.Size(outerRadius * 2, outerRadius * 2),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // 4. Inner Neon Violet Arc spinning fast in opposite direction (counter-clockwise)
            drawArc(
                brush = Brush.sweepGradient(
                    if (isDark) {
                        listOf(
                            Color(0x00818CF8),
                            Color(0x55818CF8),
                            Color(0xFF818CF8),
                            Color(0xFF00E5FF)
                        )
                    } else {
                        listOf(
                            Color(0x004338CA),
                            Color(0x554338CA),
                            Color(0xFF4338CA),
                            Color(0xFF0B7285)
                        )
                    }
                ),
                startAngle = counterSpin,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - innerRadius, centerOffset.y - innerRadius),
                size = androidx.compose.ui.geometry.Size(innerRadius * 2, innerRadius * 2),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Brand animated GIF in center
        BrandLoader(size = brandSize, showCard = false)
    }
}


@Composable
private fun DrawerCompactRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    index: Int = 0
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val metrics = LocalWisdomGridMetrics.current

    Row(
        modifier = Modifier
            .wisdomStaggerIn(index)
            .fillMaxWidth()
            .heightIn(min = metrics.compactRowMinHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isPressed) dayNight(Color(0x2222E0FF), Accent.copy(alpha = 0.14f)) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Accent.copy(alpha = 0.2f)),
                role = androidx.compose.ui.semantics.Role.Button
            ) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(dayNight(Color(0x1F22E0FF), Accent.copy(alpha = 0.12f))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                color = dayNight(Color(0xFFF1F5F9), WisdomTextPrimary),
                fontSize = 13.5.sp.atLeastPhysicalSp(12f),
                fontWeight = FontWeight.Medium
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = Muted.copy(alpha = 0.45f),
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
private fun TimerControlDialog(
    remainingSeconds: Int,
    isRunning: Boolean,
    isPaused: Boolean,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onOpenLearning: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = String.format("%02d:%02d", mins, secs)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = WisdomPopupFill,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CardBorder),
            shadowElevation = 24.dp,
            modifier = Modifier
                .wisdomDialogEnter()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Focus Session",
                        color = WisdomInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = formatted,
                    color = Accent,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = if (isRunning) "Focus mode active — we'll notify you on completion" else "Session paused",
                    color = Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTogglePlayPause,
                        colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) dayNight(Color(0x3322E0FF), Accent.copy(alpha = 0.20f)) else Accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = if (isRunning) Accent else dayNight(Color(0xFF04101A), WisdomDarkOnCyan),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "Pause" else "Resume",
                            color = if (isRunning) Accent else dayNight(Color(0xFF04101A), WisdomDarkOnCyan),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = onStop,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x26EF4444)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Text(
                            text = "Stop",
                            color = dayNight(Color(0xFFEF4444), WisdomAccentRose),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(onClick = onOpenLearning) {
                    Text(
                        text = "Open in Study Hub",
                        color = Accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
