import sys

PATH = "app/src/main/java/com/wisdomtower/academy/ui/lab/LabCanvas.kt"
OLD = "if (text.isNotEmpty() && cellPx >= 15f) {"
NEW = "if (text.isNotEmpty()) {"

with open(PATH, encoding="utf-8") as f:
    src = f.read()

if NEW in src and OLD not in src:
    print("Already patched.")
    sys.exit(0)

if src.count(OLD) != 1:
    print("Expected exactly one match, found", src.count(OLD))
    sys.exit(1)

with open(PATH, "w", encoding="utf-8") as f:
    f.write(src.replace(OLD, NEW))

print("Patched: labels and values now draw at every zoom level.")
