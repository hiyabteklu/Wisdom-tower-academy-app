#!/usr/bin/env python3
"""Add the Picture / Video / Script tabs to the Home Banner admin screen. Run from the repo root."""
from pathlib import Path

ROOT = Path("app/src/main/java/com/wisdomtower/academy/ui")
SCREEN = ROOT / "admin/HomeBannerAdminScreen.kt"
BANNER = ROOT / "packages/CodeBanner.kt"
PANEL = ROOT / "admin/ScriptBannerPanel.kt"

text = SCREEN.read_text(encoding="utf-8")


def rep(old, new):
    global text
    if text.count(old) != 1:
        raise SystemExit(f"expected one match of {old!r}, found {text.count(old)}")
    text = text.replace(old, new)


if "BannerModeTabs" not in text:
    state = "var confirmDefault by remember { mutableStateOf(false) }\n"
    rep(state, state +
        "    var mode by remember { mutableStateOf(BannerMode.PICTURE) }\n"
        "    var scriptLive by remember { mutableStateOf(false) }\n"
        "    LaunchedEffect(mode, reloadKey) { scriptLive = isScriptBannerOn() }\n")

    live = '        Text(\n            text = if (liveIsVideo) "LIVE BANNER (VIDEO)"'
    rep(live,
        '        BannerModeTabs(mode, !busy) { mode = it; selected = null; toast = "" }\n'
        '        if (mode == BannerMode.SCRIPT) {\n'
        '            ScriptBannerPanel()\n'
        '        } else {\n'
        '        if (scriptLive) {\n'
        '            Text("A script banner is live and covers this. Publishing here turns it off.", '
        'color = WisdomAccentAmber, fontSize = 12.sp)\n'
        '        }\n' + live)

    end = "if (toast.isNotBlank()) Text(toast, color = WisdomMuted, fontSize = 12.sp)\n"
    rep(end, end + "        }\n")

    for tab, label in (("PICTURE", "Pick picture"), ("VIDEO", "Pick video")):
        old = f'AdminActionButton(\n                label = "{label}"'
        rep(old, f"if (mode == BannerMode.{tab}) " + old)

    rep("enabled = !busy && !loading && !currentIsDefault,",
        "enabled = !busy && !loading && (!currentIsDefault || scriptLive),")

    stuck = '"Saved, but the script banner is still on. Open Script and turn it off."'
    done = 'if (prepared is PreparedBanner.Video) "Video welcome banner published" else "Home banner published"'
    rep("toast = " + done,
        f"val off = turnOffScriptBanner()\n                toast = if (!off) {stuck} else {done}")
    rep('toast = "Bundled default banner restored"',
        f'toast = if (turnOffScriptBanner()) "Bundled default banner restored" else {stuck}')
    SCREEN.write_text(text, encoding="utf-8")

PANEL.write_text(Path("scripts/files/ScriptBannerPanel.kt").read_text(encoding="utf-8"), encoding="utf-8")

banner = BANNER.read_text(encoding="utf-8")
if "fun CodeBannerPreview" not in banner:
    banner += '''
/** Admin preview: plays an unpublished script with the same engine students see. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun CodeBannerPreview(script: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BannerWebView(ctx).apply {
                setBackgroundColor(Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(web: WebView, url: String) {
                        ready = true
                        play(script)
                    }
                }
                loadUrl("file:///android_asset/banner/banner.html")
            }
        },
        onRelease = { it.destroy() }
    )
}
'''
    BANNER.write_text(banner, encoding="utf-8")
print("Script banner admin added")
