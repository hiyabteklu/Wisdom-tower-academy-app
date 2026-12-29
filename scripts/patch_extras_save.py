#!/usr/bin/env python3
"""Extras admin: ask only for `id` back (no table-wide SELECT), and show the Appwrite File ID box."""

P = "app/src/main/java/com/wisdomtower/academy/ui/admin/ExtrasAdminScreen.kt"
s = open(P, encoding="utf-8").read()

def sub(old, new):
    global s
    assert s.count(old) == 1, f"expected once: {old!r} (found {s.count(old)})"
    s = s.replace(old, new)

sub('post("learning_resources", body.toString()', 'post("learning_resources?select=id", body.toString()')
sub('"learning_resources?id=eq.$id", JSONObject()', '"learning_resources?id=eq.$id&select=id", JSONObject()')
sub('"learning_resources?id=eq.${row.id}", JSONObject()', '"learning_resources?id=eq.${row.id}&select=id", JSONObject()')
sub('delete("learning_resources?id=eq.${target.id}")', 'delete("learning_resources?id=eq.${target.id}&select=id")')
sub("key(formKey) { PaidPdfPicker(onUploaded = { id, bytes -> fileId = id; size = bytes }) }",
    "key(formKey) { PaidPdfPicker(onUploaded = { id, bytes -> fileId = id; size = bytes }) }\n"
    "            AdminTextField(value = fileId, onValueChange = { fileId = it.trim(); size = null }, "
    "placeholder = \"Appwrite File ID\")")

open(P, "w", encoding="utf-8").write(s)
print("patched")
