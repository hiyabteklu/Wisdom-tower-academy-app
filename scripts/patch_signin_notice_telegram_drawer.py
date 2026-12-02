#!/usr/bin/env python3
"""Owner order 2026-12-03, two small edits, nothing else.

 1. NativeSignInScreen.kt: remove the small grey "Account security: this app registers a private installation ID and
    phone model to protect your account. Privacy Policy." line (and the 10 dp spacer above it) from the Sign in /
    Create Account card. The Terms of Service / Privacy Policy links stay on the Create Account checkbox.
 2. MainActivity.kt: add a "Join us on Telegram" button at the END of the side drawer, opening
    https://t.me/wisdom_tower_academy (a failed open shows a short toast, never a crash).

Safe to run twice (each edit skips itself when already applied). If an anchor is missing or not unique the script
changes NOTHING and exits 1. Standard library only.
"""
import re
import sys
from pathlib import Path

SIGNIN = Path("app/src/main/java/com/wisdomtower/academy/ui/auth/NativeSignInScreen.kt")
MAIN = Path("app/src/main/java/com/wisdomtower/academy/MainActivity.kt")

MARK_TG = "TELEGRAM-JOIN"
OLD_TEXT = "Account security: this app registers"

# 1. sign-in notice: spacer + TappableText( text = "Account security: ..." ... )
NOTICE_RE = re.compile(
    r'\n[ \t]*Spacer\(modifier = Modifier\.height\(10\.dp\)\)\n'
    r'[ \t]*TappableText\(\n'
    r'[ \t]*text = "Account security:[^\n]*\n'
    r'.*?\n[ \t]*\)\n',
    re.DOTALL,
)

# 2. drawer: the end of the SUPPORT & ABOUT rows loop
LOOP_END_RE = re.compile(
    r'(else -> handleGlobalNav\(link\.url\)\n'
    r'[ \t]*\}\n'
    r'[ \t]*\}\n'
    r'[ \t]*\)\n'
    r'[ \t]*\})'
)

TELEGRAM_BLOCK = '''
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
                            Spacer(modifier = Modifier.height(8.dp))'''


def main() -> int:
    signin_src = SIGNIN.read_text(encoding="utf-8")
    main_src = MAIN.read_text(encoding="utf-8")

    # check every anchor first
    do_signin = OLD_TEXT in signin_src
    if do_signin:
        n = len(NOTICE_RE.findall(signin_src))
        if n != 1:
            print(f"ERROR: sign-in notice anchor found {n} times (need 1); nothing changed")
            return 1
    do_tg = MARK_TG not in main_src
    if do_tg:
        n = len(LOOP_END_RE.findall(main_src))
        if n != 1:
            print(f"ERROR: drawer anchor found {n} times (need 1); nothing changed")
            return 1

    if do_signin:
        signin_src = NOTICE_RE.sub("\n", signin_src, count=1)
        SIGNIN.write_text(signin_src, encoding="utf-8")
        print("sign-in notice removed")
    else:
        print("sign-in notice already removed")

    if do_tg:
        main_src = LOOP_END_RE.sub(lambda m: m.group(1) + TELEGRAM_BLOCK, main_src, count=1)
        MAIN.write_text(main_src, encoding="utf-8")
        print("telegram button added")
    else:
        print("telegram button already added")
    return 0


sys.exit(main())
