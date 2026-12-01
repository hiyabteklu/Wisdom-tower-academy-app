#!/usr/bin/env python3
"""Revert ONE commit: 511f146 "feat(ui): redesign Other Resources screen to edge-to-edge".

Restores every file that commit touched to its exact state at the parent
commit 035e233 (merge of PR #123), and deletes what it added.
Files restored: .env.example, HANDOFF.md, ui/guides/GuidesScreen.kt
Files deleted: the two patch_resources_edge_to_edge*.py scripts and the plan doc it added.
(The stray scripts/__pycache__/*.pyc it deleted is junk bytecode and is not restored.)
Standard library only. Run it with the Apply pending patches Action.
"""
import subprocess
import sys
from pathlib import Path

GOOD = "035e233702247374eedb4782503982a13aeb0300"
RESTORE = [
    ".env.example",
    "HANDOFF.md",
    "app/src/main/java/com/wisdomtower/academy/ui/guides/GuidesScreen.kt",
]
DELETE = [
    "docs/PLAN_2026-11-30_RESOURCES_EDGE_TO_EDGE.md",
    "scripts/patch_resources_edge_to_edge.py",
    "scripts/patch_resources_edge_to_edge_slice1.py",
]


def sh(*args, **kw):
    return subprocess.run(args, check=True, capture_output=True, **kw)


# 1. get the good commit (the checkout is shallow, so fetch it by SHA)
try:
    sh("git", "fetch", "--depth=1", "origin", GOOD)
except subprocess.CalledProcessError:
    try:
        sh("git", "fetch", "--unshallow", "origin")
    except subprocess.CalledProcessError as e:
        print("ERROR: cannot fetch the good commit:", e.stderr.decode()[:500])
        sys.exit(1)

# 2. read every good file first, so nothing is written if one is missing
good = {}
for p in RESTORE:
    try:
        good[p] = sh("git", "show", f"{GOOD}:{p}").stdout
    except subprocess.CalledProcessError as e:
        print(f"ERROR: {p} not found at {GOOD[:7]}:", e.stderr.decode()[:300])
        sys.exit(1)

# 3. write them back, byte for byte
for p, data in good.items():
    Path(p).write_bytes(data)
    print("restored", p, len(data), "bytes")

# 4. delete what the bad commit added
for p in DELETE:
    f = Path(p)
    if f.exists():
        f.unlink()
        print("deleted", p)

# 5. prove it: the working files must hash to the good commit's blobs
bad = []
for p in RESTORE:
    now = sh("git", "hash-object", p).stdout.decode().strip()
    want = sh("git", "rev-parse", f"{GOOD}:{p}").stdout.decode().strip()
    if now != want:
        bad.append(p)
if bad:
    print("ERROR: mismatch after restore:", bad)
    sys.exit(1)
print("reverted OK: 3 files identical to", GOOD[:7])
