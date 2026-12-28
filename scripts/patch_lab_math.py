#!/usr/bin/env python3
"""Switch the lab manual reader to the native LaTeX renderer in LabMath.kt."""
import re
import sys
from pathlib import Path

DOC = Path("app/src/main/java/com/wisdomtower/academy/ui/lab/LabDocScreen.kt")
GRADLE = Path("app/build.gradle.kts")
RULES = Path("app/proguard-rules.pro")

doc = DOC.read_text(encoding="utf-8")
gradle = GRADLE.read_text(encoding="utf-8")
rules = RULES.read_text(encoding="utf-8")

if "LabRichText(" in doc:
    print("already patched")
    sys.exit(0)


def swap(src, old, new):
    if src.count(old) != 1:
        print(f"ERROR: '{old}' found {src.count(old)} times")
        sys.exit(1)
    return src.replace(old, new)


doc = swap(doc, "append(latexToReadable(input.substring(i + 1, end)))",
           "appendLabMath(input.substring(i + 1, end))")
doc = swap(doc, "NativeEquationCard(latex = block.latex, isDark = isDark)",
           "LabEquationCard(latex = block.latex, isDark = isDark)")
doc = swap(doc, "renderInlineLabMarkdown(latexToReadable(text), isDark)",
           "renderInlineLabMarkdown(if ('$' in text) text else latexToReadable(text), isDark)")
doc, n = re.subn(r"\bText\((\s*text = renderInlineLabMarkdown\()", r"LabRichText(\1", doc)
if n != 8:
    print(f"ERROR: expected 8 text blocks, found {n}")
    sys.exit(1)

anchor = '  implementation("androidx.webkit:webkit:1.12.1")\n'
gradle = swap(gradle, anchor, anchor + '  implementation("ru.noties:jlatexmath-android:0.2.0")\n')
rules += ("\n-keep class org.scilab.forge.jlatexmath.** { *; }\n"
          "-keep class ru.noties.jlatexmath.** { *; }\n")

DOC.write_text(doc, encoding="utf-8")
GRADLE.write_text(gradle, encoding="utf-8")
RULES.write_text(rules, encoding="utf-8")
print("patched")
