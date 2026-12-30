#!/usr/bin/env python3
"""Shared subjects, Year 3: ece/sem-N/econ1011 reads freshman/economics.

ONE copy of the content lives under freshman/economics. Upload, edit and delete
done there (or in the admin under Year 3 economics) show in both places.
Ownership is unchanged: the server rule (migration
shared_economics_y3_owners_open_freshman_rows) lets Year 3 owners open the
shared rows; a freshman-only buyer still opens no Year 3 engineering course.

To share another Year 3 subject later: add ONE entry to ECE_Y3_SHARED below
(course id -> freshman slug) and add its freshman scope to the server list.

Run through the patch Action. Every anchor must match exactly once, otherwise
the script exits before writing. Safe to run twice.
"""
import sys
from pathlib import Path

REPO = Path("app/src/main/java/com/wisdomtower/academy/data/content/LearningContentRepository.kt")
MARK = "ECE_Y3_SHARED"

edits = [
    # 1. the table, right after the Year 1/2 alias table
    (
        '''        "gltr1012" to "global-trends"
    )
''',
        '''        "gltr1012" to "global-trends"
    )
    /** Year 3 courses that are the SAME subject as a freshman one: one shared copy of the content. */
    private val ECE_Y3_SHARED = mapOf("econ1011" to "economics")
    private fun sharedFreshman(scopePath: String): String? =
        ECE_SCOPE.matchEntire(scopePath)?.let { ECE_Y3_SHARED[it.groupValues[2]] }?.let { "freshman/$it" }
''',
    ),
    # 2. offline catalog rows
    (
        '''            ece != null -> {
                val other = if (ece.groupValues[1] == "sem-1") "sem-2" else "sem-1"
                setOf(scopePath, "ece/$other/${ece.groupValues[2]}")
            }
''',
        '''            sharedFreshman(scopePath) != null -> setOf(sharedFreshman(scopePath)!!)
            ece != null -> {
                val other = if (ece.groupValues[1] == "sem-1") "sem-2" else "sem-1"
                setOf(scopePath, "ece/$other/${ece.groupValues[2]}")
            }
''',
    ),
    # 3. the server filter used by list and hub counts
    (
        '''        return when {
            ece != null -> {
                val other = if (ece.groupValues[1] == "sem-1") "sem-2" else "sem-1"
                "in.(\\"$scopePath\\",\\"ece/$other/${ece.groupValues[2]}\\")"
            }
''',
        '''        return when {
            sharedFreshman(scopePath) != null -> "eq.${sharedFreshman(scopePath)}"
            ece != null -> {
                val other = if (ece.groupValues[1] == "sem-1") "sem-2" else "sem-1"
                "in.(\\"$scopePath\\",\\"ece/$other/${ece.groupValues[2]}\\")"
            }
''',
    ),
]

if __name__ == "__main__":
    if not REPO.exists():
        print(f"ERROR: {REPO} not found")
        sys.exit(1)
    src = REPO.read_text(encoding="utf-8")
    if MARK in src:
        print("already patched")
        sys.exit(0)
    for anchor, _ in edits:
        n = src.count(anchor)
        if n != 1:
            print(f"ERROR: anchor found {n} times:\n{anchor[:80]}")
            sys.exit(1)
    for anchor, repl in edits:
        src = src.replace(anchor, repl)
    REPO.write_text(src, encoding="utf-8")
    print("patched: LearningContentRepository.kt")
