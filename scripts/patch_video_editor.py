from pathlib import Path

BASE = Path("app/src/main/java/com/wisdomtower/academy")
SCREEN = BASE / "ui/admin/CourseContentScreen.kt"
EXTRAS = BASE / "ui/admin/ExtrasAdminScreen.kt"
REPO = BASE / "data/admin/AdminContentRepository.kt"
files = {p: p.read_text(encoding="utf-8") for p in (SCREEN, EXTRAS, REPO)}


def swap(path, old, new):
    count = files[path].count(old)
    if count != 1:
        raise SystemExit(f"{path.name}: expected 1 match, found {count}: {old[:60]!r}")
    files[path] = files[path].replace(old, new)


# Course packages
swap(SCREEN, "        if (editTarget != null) {\n            ContentEditor(", '''        if (editTarget != null && hubId == "books" && (editTarget.id.isEmpty() || editTarget.contentType != "pdf")) {
            VideoLessonEditor(
                resourceId = editTarget.id,
                initialTitle = editTarget.title,
                packageId = editTarget.packageId,
                scopePath = editTarget.scopePath,
                hub = editTarget.hub,
                chapter = editTarget.chapter,
                sortOrder = editTarget.sortOrder,
                onBack = { editing = null },
                onSaved = { toast = it; editing = null; reloadKey += 1 }
            )
        } else if (editTarget != null) {
            ContentEditor(''')
swap(SCREEN, "val outcome = AdminContentRepository.delete(item.id)", '''val outcome = if (hubId == "books" && item.hub == "short-notes") {
                AdminContentRepository.deleteLesson(item.id)
            } else {
                AdminContentRepository.delete(item.id)
            }''')

# Videos folder also lists lessons attached to short notes
swap(REPO, '"Choose the PDF from your phone. It is paid until you unlock it."\n        "life-savers" ->',
     '"Tap Add item and paste the lesson script."\n        "life-savers" ->')
swap(REPO, "        return AdminContentResult.Success(items)\n    }", '''        if (hub == "books") {
            val lessons = AdminSupabase.get("lecture_lessons?select=resource_id,published")
            if (!lessons.ok) return failure(lessons)
            val live = runCatching {
                val a = JSONArray(lessons.body)
                (0 until a.length()).associate {
                    val o = a.getJSONObject(it)
                    o.getString("resource_id") to o.getBoolean("published")
                }
            }.getOrNull() ?: return AdminContentResult.Failure("Unexpected reply from the server")
            if (live.isNotEmpty()) {
                val notes = AdminSupabase.get(
                    "learning_resources_admin?select=*&order=sort_order.asc&hub=eq.short-notes&id=in.(" +
                        live.keys.joinToString(",") + ")&scope_path=" + scopeFilter(scopePath)
                )
                if (!notes.ok) return failure(notes)
                items = items + parse(notes.body).orEmpty().map { it.copy(published = live[it.id] == true) }
            }
        }
        return AdminContentResult.Success(items)
    }

    /** Removes only the video. The note it is attached to stays. */
    suspend fun deleteLesson(itemId: String): GrantOutcome {
        val reply = AdminSupabase.delete("lecture_lessons?resource_id=eq." + Uri.encode(itemId))
        return if (reply.ok) GrantOutcome(true, "Video removed") else GrantOutcome(false, reply.errorText())
    }''')

# Extras
swap(EXTRAS, "    BackHandler { if (!busy) onBack() }\n", '''    var lesson by remember { mutableStateOf<Pair<String, String>?>(null) }
    val open = lesson
    if (open != null) {
        VideoLessonEditor(
            resourceId = open.first, initialTitle = open.second,
            packageId = "extras", scopePath = "extras", hub = "videos", chapter = null, sortOrder = 0,
            onBack = { lesson = null },
            onSaved = { message = it; lesson = null },
            modifier = modifier
        )
        return
    }

    BackHandler { if (!busy) onBack() }
''')
swap(EXTRAS, '        AdminTextField(value = title, onValueChange = { title = it }, placeholder = "Title")\n',
     '''        if (video) {
            AdminActionButton("New video lesson", WisdomAccentEmerald, true, !busy, { lesson = "" to "" }, Modifier.fillMaxWidth())
        } else {
        AdminTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
''')
swap(EXTRAS, "            modifier = Modifier.fillMaxWidth()\n        )\n        if (message.isNotBlank())",
     "            modifier = Modifier.fillMaxWidth()\n        )\n        }\n        if (message.isNotBlank())")
swap(EXTRAS, '                    AdminActionButton(if (row.published) "Hide" else "Show",',
     '''                    if (row.hub == "videos") {
                        AdminActionButton("Edit", WisdomCyan, false, !busy, { lesson = row.id to row.title }, Modifier.weight(1f))
                    } else AdminActionButton(if (row.published) "Hide" else "Show",''')

# Write only after every match succeeded
for path, text in files.items():
    path.write_text(text, encoding="utf-8")
print("Video lesson editor wired in")
