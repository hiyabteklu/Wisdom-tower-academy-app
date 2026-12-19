# PLAN (2026-12-19): ONE Appwrite bucket for everything. SUPABASE side (for the Claude/database agent)

> Repo is PUBLIC: no secrets, no student data. Read `docs/OWNER_RULE_PLAN_FIRST_PUSH_TO_MAIN.md` first. The app side is in `docs/PLAN_2026-12-19_BOOKS_SINGLE_BUCKET_APP.md` (another agent does it). Do NOT restart or invent a new approach; if you think this plan is wrong, write why under "Plan changes" at the bottom.

## Why this exists
Appwrite ended the free Education plan (it is now a 6-month plan) and the owner moved the organization to the Appwrite **Free** plan. Free allows **1 bucket per project, 2 GB storage, 5 GB bandwidth per month, 50 MB per file, projects pause after 1 week of inactivity**. The owner already deleted the old PUBLIC Books bucket (`6aa93732001b5373c639`) because it held big uncompressed free books. Only the PRIVATE bucket `paid-pdfs` (id `6ad71e3d00318c09972f`, project `6aa9363c000f7ad5ebf7`, endpoint `https://fra.cloud.appwrite.io/v1`) remains.

## Target architecture (owner decision)
- There is ONE bucket. Every PDF is private and is stored in Supabase as `storage_path = 'appwrite-paid:<FILE_ID>'`.
- What makes a PDF a "book" or a "life saver" is ONLY the column `learning_resources.hub` (`books` or `life-savers`), decided by where the admin uploads it in the admin dashboard. Not the bucket, not the prefix.
- Every PDF opens through the same path: app -> Edge Function `book-url` -> RPC `open_book_v2` (`content_guard.resource_visible`) -> 10-minute Appwrite token link. Same for Books and Life Savers.
- "Free" books are NOT a separate storage method. The owner makes a book free by UNLOCKING it with the existing lock/unlock system (the same way free-trial Life Savers work). A book the owner does not unlock stays paid.
- No public Appwrite files, no `read("any")`, no public view URL anywhere.

## State already done on 2026-12-19 (do not redo)
- Owner deleted the public Books bucket in the Appwrite console.
- Migration `bak_free_books_unpublish_20261219`: created `public.bak_free_books_20261219` (86 rows backup of every `hub='books'` row with `storage_path like 'appwrite:%'`).
- Those 86 rows (85 distinct file ids) were set `published = false`. Their Appwrite files no longer exist. They must NOT be converted to `appwrite-paid:` (nothing to point to). If the owner re-uploads a book, the row gets a NEW file id.
- Counts before the change: 118 `appwrite-paid:` rows in `life-savers`, 86 `appwrite:` rows in `books`.
- Owner says the Appwrite org is now on the Free plan. VERIFY in the console (Billing) before relying on it; one screenshot still showed Education as the current plan.

## Facts found in the live project (verified 2026-12-19)
- `public.learning_resources` columns: id, package_id, scope_path, hub, title, chapter, sort_order, content_type, storage_path, body_md, meta, published, created_at, updated_at, item_count, has_file, size_bytes, description. Checks: hub in (books, short-notes, videos, flashcards, question-banks, exams, life-savers); content_type in (pdf, markdown, video_url, quiz, exam, flashcard_deck). Trigger `lr_autofill_chapter`. Views `learning_resources_admin` and `learning_resources_public` also expose `storage_path`.
- No database function mentions Appwrite. The bucket ids live ONLY in Edge Functions (and in the app/website build config).
- `book-url` (version 6): hard-coded `PAID_BUCKET = 6ad71e3d00318c09972f`. It requires `storage_path` to start with `appwrite-paid:` and answers `not_paid_file` otherwise. It is generic (any hub). Gate RPCs: `open_book` (legacy clients), `open_book_v2` (clients that send `client_version`), `open_book_web` (web).
- `open_book_v2` returns: not_signed_in, update_required (compares with the newest published `app_versions.min_version_code`), device_not_active, not_found, ok, or locked (`package_required` or `coming_soon`). It uses `content_guard.resource_visible(package_id, scope_path, hub, chapter, id)` and `content_guard.effective_mode(...)`. This is why unlocking an individual book already works with no new code, provided the lock modes cover hub `books` (see slice B3).
- `paid-pdf-upload` (version 2): admin-only chunked upload (5 MB chunks). It has `PAID_BUCKET` and `BOOKS_BUCKET = 6aa93732001b5373c639` and an optional header `x-target: books` that sends the file to the (now deleted) public bucket with `read("any")`. Limits: 50 MB paid, 200 MB books. **This is currently broken for `x-target: books` uploads and must be fixed first.**

## Slices (do in order, one commit each, update this file in the same commit)

### B1. Fix `paid-pdf-upload` (do this FIRST, it is live-broken for books)
- Remove `BOOKS_BUCKET` and the whole `isBooks` branch. Always use `PAID_BUCKET`.
- Keep reading the `x-target` header but IGNORE it (older app builds still send `books`; they must now land in the private bucket instead of failing).
- Never add a `read("any")` permission. Paid files get no public permission.
- Set `MAX_TOTAL` to 50 MB for every upload (Appwrite Free file-size limit). Error message must tell the admin to compress the PDF.
- Keep: admin check with the caller's own token (`am_i_admin`), `%PDF-` header check, 5 MB chunk cap, the function can only write.
- Source of Edge Functions is NOT in git. After deploying, also save a copy of the final source in `docs/edge-functions/paid-pdf-upload.ts` and `docs/edge-functions/book-url.ts` (no secrets are in the source; keys come from `Deno.env`). This stops future agents from losing it.

### B2. Normalize every PDF path on write (so old app builds cannot create insecure rows)
- Add a `BEFORE INSERT OR UPDATE OF storage_path` trigger on `learning_resources`: if `storage_path like 'appwrite:%'` then rewrite to `'appwrite-paid:' || substr(storage_path, length('appwrite:')+1)`. Do NOT touch other prefixes.
- Do NOT rewrite the 86 old backup rows (unpublished, files gone). The trigger fires only on new writes. If the agent wants to be extra safe, exclude rows where `published = false and id in (select id from bak_free_books_20261219)`.
- Check that views `learning_resources_admin` and `learning_resources_public` still work after the trigger (run a select as admin and as a student role).

### B3. Make Books use exactly the same locks as Life Savers
- Read `docs/SESSION_2026-10-20_GRANULAR_LOCKS.md` and the `content_guard` schema (`resource_visible`, `effective_mode`). Confirm in SQL that a row with `hub='books'` can be locked, sold (`require_purchase`) and unlocked per item exactly like `hub='life-savers'`. If the lock tables only list hubs by name, add `books` the same way `life-savers` is handled. Do not invent new modes.
- Default for any NEW book must be the same default as a new Life Saver (paid / locked unless the owner unlocks). Check the default, do not assume.
- Prices stay inside the purchase popup only (`docs/OWNER_RULE_NO_PRICES_OUTSIDE_POPUP.md`).
- Write a short SQL test: one student without the package must get `locked/package_required` for a locked book and `ok` for an unlocked book; admin always gets `ok`.

### B4. Size column
- Old books got `size_bytes` by probing a public URL. That cannot work for private files. Make sure `size_bytes` and `has_file` are filled from what the admin upload reports (the app plan sends the picked file size). If `has_file` is generated from `storage_path`, leave it alone.
- Do not backfill with guesses. A null `size_bytes` is allowed (check allows null).

### B5. Verify the Appwrite side with the owner (needs the owner in the Appwrite console)
- Bucket `paid-pdfs`: file security ON, NO bucket-level read for `any` or `users`, max file size 50 MB or higher, `pdf` allowed. Tokens must work (`book-url` creates a file token).
- The Appwrite API key in the function secret `APPWRITE_PAID_TOKEN_KEY` needs scopes `files.read`/`files.write` and `tokens.write`; test one upload and one open after the plan change. If "Could not store the file" appears, the key or the plan is the cause (this exact error was seen on 2026-12-19 while the Education plan was ending).
- Check Appwrite Storage usage stays under 2 GB and bandwidth under 5 GB per month. The app saves every PDF on the phone after the first download, so bandwidth should stay small. If a student reopens the same PDF repeatedly and it is NOT cached, that is an app bug (see app plan A4).
- Free projects pause after 1 week of no use. The owner resumes it from the console. Do not build anything to hide this.

### B6. Old builds and the version gate
- Old app builds (before the app plan ships) will NOT show the new Books properly. Do NOT raise `app_versions.min_version_code` until the new app build is published and the owner confirms it works. Then raise it so the existing `update_required` answer forces the update.
- Books already saved on a phone keep opening offline in every version.

### B7. Website (low priority, owner rule 7)
- The website route `src/app/api/content/pdf/route.ts` and `src/lib/content.ts` (repo `Wisdom-tower-academy-web`) read the deleted public bucket directly. Website books will fail until that repo is changed to call `book-url` with `client_type: "web"` (RPC `open_book_web`). Leave it, just record it in OPEN_QUESTIONS.

## Live Supabase changes log (add one line per change, with migration name)
- 2026-12-19 `bak_free_books_unpublish_20261219`: backup table of the 86 free-book rows. Plus an UPDATE (no migration file) setting those rows `published=false`.

## Test checklist for the owner (plain words, to give after each slice)
1. Admin > Course Content > a package > Books > Add item > Choose PDF from phone > Save. It must upload with no error.
2. Open that book as a student who has NOT bought the package: it must say locked.
3. Unlock that one book. Open it as the same student: it must open, and then open again with the phone offline.
4. Same checks for a Life Saver.

## Plan changes
(none yet)
