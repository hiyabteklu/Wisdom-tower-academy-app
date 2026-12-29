#!/usr/bin/env python3
"""Show the code banner over the home welcome card picture. Run from the repo root."""
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/packages/OpenCard.kt")
text = FILE.read_text(encoding="utf-8")
OLD = """                            .aspectRatio(photoAspect)
                            .background(WisdomDark)
                    ) {
"""
NEW = OLD + """                        if (heroMode) {
                            CodeBanner(modifier = Modifier.matchParentSize().zIndex(1f))
                        }
"""
if "CodeBanner(" in text:
    raise SystemExit(0)
if text.count(OLD) != 1:
    raise SystemExit(f"expected one match, found {text.count(OLD)}")
text = text.replace(OLD, NEW).replace(
    "import androidx.compose.ui.unit.sp\n",
    "import androidx.compose.ui.unit.sp\nimport androidx.compose.ui.zIndex\n",
)
FILE.write_text(text, encoding="utf-8")
print("Banner wired into the home card")
