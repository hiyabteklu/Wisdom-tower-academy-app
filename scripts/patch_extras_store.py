#!/usr/bin/env python3
"""Sell single Extras PDFs and video lessons. Run from the repo root."""
from pathlib import Path

UI = Path("app/src/main/java/com/wisdomtower/academy/ui")


def edit(path, pairs):
    text = path.read_text(encoding="utf-8")
    for old, new in pairs:
        if text.count(old) != 1:
            raise SystemExit(f"{path.name}: expected one match of {old!r}, found {text.count(old)}")
        text = text.replace(old, new)
    path.write_text(text, encoding="utf-8")


for name, folder in (("ExtrasStoreScreen.kt", "home"), ("ExtrasAdminScreen.kt", "admin")):
    source = Path("scripts/files") / name
    (UI / folder / name).write_text(source.read_text(encoding="utf-8"), encoding="utf-8")

hub = UI / "home/ExtrasHubScreen.kt"
if "ExtrasStoreScreen" not in hub.read_text(encoding="utf-8"):
    text = hub.read_text(encoding="utf-8")
    start = text.index("        ExtrasView.Books -> HubItemListScreen(")
    end = text.index("        is ExtrasView.Pdf -> PdfReaderScreen(")
    lists = '''        ExtrasView.Books -> ExtrasStoreScreen(
            hub = "books",
            title = "Books",
            onBack = { view = ExtrasView.Hub },
            onOpen = { view = ExtrasView.Pdf(it) },
            modifier = modifier
        )

        ExtrasView.Videos -> ExtrasStoreScreen(
            hub = "videos",
            title = "Videos",
            onBack = { view = ExtrasView.Hub },
            onOpen = { item ->
                view = ExtrasView.VideoPlayer(
                    LectureLesson(item.id, "extras", EXTRAS_SCOPE, null, 0, item.title, item.sizeBytes, 0, null)
                )
            },
            modifier = modifier
        )

'''
    hub.write_text(text[:start] + lists + text[end:], encoding="utf-8")
    edit(hub, [
        ("data class Pdf(val item: LearningResource)", "data class Pdf(val item: ExtraItem)"),
        ("LearningContentRepository.appwriteViewUrl(shown.item.storagePath)",
         'LearningContentRepository.appwriteViewUrl("appwrite-paid:")'),
        ("import com.wisdomtower.academy.data.content.LearningResource\n", ""),
        ("import com.wisdomtower.academy.ui.study.HubItemListScreen\n", ""),
        ("import com.wisdomtower.academy.ui.study.VideosListScreen\n", ""),
    ])

buy = UI / "study/PaidPurchaseScreen.kt"
if "itemTitle" not in buy.read_text(encoding="utf-8"):
    edit(buy, [
        ("internal fun PaidPurchaseScreen(packageId: String, price: Double, onClose: () -> Unit) {",
         "internal fun PaidPurchaseScreen(\n    packageId: String,\n    price: Double,\n    onClose: () -> Unit,\n    itemTitle: String? = null\n) {"),
        ("val packageName = PaymentMethods.packageName(packageId)",
         "val packageName = itemTitle ?: PaymentMethods.packageName(packageId)"),
        # Items get the premium card instead of the package header, price card and benefits.
        ("Spacer(modifier = Modifier.height(6.dp))\n",
         "if (itemTitle != null) {\n"
         "                                    ExclusiveOffer(packageName, priceText)\n"
         "                                } else {\n"
         "                                Spacer(modifier = Modifier.height(6.dp))\n"),
        ("// How it works (the three real steps",
         "}\n                                // How it works (the three real steps"),
        ('Text(text = "PAY", fontSize = 11.sp,',
         'Text(text = if (itemTitle == null) "PAY" else "EXCLUSIVE CONTENT", fontSize = 11.sp,'),
        ('PurchaseButton(text = "Pay", enabled = true)',
         'PurchaseButton(text = if (itemTitle == null) "Pay" else "Unlock for $priceText", enabled = true)'),
    ])

admin = UI / "admin/CourseContentScreen.kt"
if "ExtrasAdminScreen" not in admin.read_text(encoding="utf-8"):
    edit(admin, [
        ("    var pathKey by rememberSaveable { mutableStateOf(\"\") }\n",
         "    var showExtras by rememberSaveable { mutableStateOf(false) }\n"
         "    if (showExtras) {\n"
         "        ExtrasAdminScreen(onBack = { showExtras = false }, modifier = modifier)\n"
         "        return\n"
         "    }\n"
         "    var pathKey by rememberSaveable { mutableStateOf(\"\") }\n"),
        ("                if (!isHub) {\n                    items(folderRows",
         "                if (node == null) {\n"
         "                    item(key = \"extrasSale\") {\n"
         "                        AdminActionButton(\n"
         "                            label = \"Extras \\u00B7 sell single PDFs and videos\",\n"
         "                            tone = WisdomCyan,\n"
         "                            filled = true,\n"
         "                            enabled = true,\n"
         "                            onClick = { showExtras = true },\n"
         "                            modifier = Modifier.fillMaxWidth()\n"
         "                        )\n"
         "                    }\n"
         "                }\n"
         "                if (!isHub) {\n                    items(folderRows"),
    ])
print("Extras store added")
