#!/usr/bin/env python3
"""ensureFile gained forceRefresh before onProgress: pass the callback by name. Run from the repo root."""
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/"
EDITS = {
    "data/content/OfflineDownloadManager.kt": (
        "BookFileStore.ensureFile(appContext, key, url, onProgress)",
        "BookFileStore.ensureFile(appContext, key, url, onProgress = onProgress)",
    ),
    "ui/study/HubItemListScreen.kt": (
        "BookFileStore.ensureFile(context, item.id, url, onProgress)",
        "BookFileStore.ensureFile(context, item.id, url, onProgress = onProgress)",
    ),
}
out = {}
for name, (old, new) in EDITS.items():
    text = Path(J + name).read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{name}: expected one match, found {text.count(old)}")
    out[name] = text.replace(old, new)
for name, text in out.items():
    Path(J + name).write_text(text, encoding="utf-8")
print("Fixed", len(out), "files")
