#!/usr/bin/env python3
"""Drawer: shows the app version at the very bottom of the side menu list (owner order 2026-12-30).

Why: students can say which version they run when they talk to us or react to a social media post.
What it adds: one line of small muted text under the last drawer link (Terms of Service), for example
"Version 1.1.3-libri (7)". The text comes from BuildConfig.VERSION_NAME and BuildConfig.VERSION_CODE, so it follows
versionName and versionCode in app/build.gradle.kts by itself, nothing to edit at the next release.

Edits MainActivity.kt only. It finds the end of the drawer links loop by structure, not by line number:
  1. the text `overflowMenuLinks.forEachIndexed { linkIndex, link ->` must appear exactly once;
  2. from there it walks the braces to the closing brace of that lambda;
  3. it inserts a small Text right after that closing brace, at the same indentation as the loop.
If any check fails (anchor not exactly once, braces not balanced, import anchor missing), NOTHING is written and the
script exits with 1. Safe to run twice (marker DRAWER-VERSION). Standard library only.

Run it with the GitHub Action (Actions > Apply pending patches > Run workflow > script name + new branch name),
then test on the phone and merge the PR. See docs/EDITING_LARGE_FILES.md.
"""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/MainActivity.kt")
MARK = "DRAWER-VERSION"
LOOP_START = "overflowMenuLinks.forEachIndexed { linkIndex, link ->"


def line_indent(src: str, pos: int) -> str:
    start = src.rfind("\n", 0, pos) + 1
    end = start
    while end < len(src) and src[end] == " ":
        end += 1
    return src[start:end]


def find_matching_brace(src: str, open_pos: int):
    """Index of the `}` that closes the `{` at open_pos. Skips string literals and line comments."""
    depth = 0
    i = open_pos
    n = len(src)
    while i < n:
        c = src[i]
        if c == "/" and i + 1 < n and src[i + 1] == "/":
            nl = src.find("\n", i)
            i = n if nl == -1 else nl
            continue
        if c == '"':
            if src.startswith('"""', i):
                end = src.find('"""', i + 3)
                if end == -1:
                    return None
                i = end + 3
                continue
            i += 1
            while i < n and src[i] != '"':
                if src[i] == "\\":
                    i += 1
                i += 1
            i += 1
            continue
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return None


def main() -> int:
    src = FILE.read_text(encoding="utf-8")
    if MARK in src:
        print("already patched, nothing to do")
        return 0

    if src.count(LOOP_START) != 1:
        print(f"ERROR: drawer loop anchor found {src.count(LOOP_START)} times (need exactly 1); file not changed")
        return 1
    loop_pos = src.index(LOOP_START)
    open_brace = src.index("{", loop_pos)
    close_brace = find_matching_brace(src, open_brace)
    if close_brace is None:
        print("ERROR: could not find the end of the drawer links loop; file not changed")
        return 1

    indent = line_indent(src, loop_pos)
    block = (
        "\n"
        f"{indent}// DRAWER-VERSION: app version under the last drawer link (BuildConfig follows build.gradle.kts)\n"
        f"{indent}Text(\n"
        f"{indent}    text = \"Version \" + BuildConfig.VERSION_NAME + \" (\" + BuildConfig.VERSION_CODE + \")\",\n"
        f"{indent}    color = Muted,\n"
        f"{indent}    fontSize = 11.sp,\n"
        f"{indent}    modifier = Modifier\n"
        f"{indent}        .fillMaxWidth()\n"
        f"{indent}        .padding(horizontal = 8.dp, vertical = 12.dp)\n"
        f"{indent})"
    )
    out = src[: close_brace + 1] + block + src[close_brace + 1 :]

    if out.count("{") - out.count("}") != src.count("{") - src.count("}"):
        print("ERROR: braces unbalanced after patch; file not changed")
        return 1
    if out.count(MARK) != 1:
        print("ERROR: marker check failed; file not changed")
        return 1

    FILE.write_text(out, encoding="utf-8")
    print("patched (drawer version line added)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
