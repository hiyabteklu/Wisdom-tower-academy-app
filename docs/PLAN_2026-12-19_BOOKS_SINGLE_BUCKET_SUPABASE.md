# PLAN (2026-12-19): ONE Appwrite bucket for everything. SUPABASE side (for the Claude/database agent)

> Repo is PUBLIC: no secrets, no student data. Read `docs/OWNER_RULE_PLAN_FIRST_PUSH_TO_MAIN.md` first. The app side is in `docs/PLAN_2026-12-19_BOOKS_SINGLE_BUCKET_APP.md` (another agent does it). Do NOT restart or invent a new approach; if you think this plan is wrong, write why under "Plan changes" at the bottom.

## STATUS (updated 2026-12-19): B1, B2, B3, B4 DONE and live. B5 needs the owner. B6 waits for the new app build. B7 recorded in OPEN_QUESTIONS.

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
- `paid-pdf-upload` (was version 2, now version 3): admin-only chunked upload (5 MB chunks).

## Slices (do in order, one commit each, update this file in the same commit)

### B1. Fix `paid-pdf-upload` - DONE 2026-12-19 (Edge Function version 3)
- Removed `BOOKS_BUCKET` and the `isBooks` branch. Always uses `PAID_BUCKET`.
- `x-target` header is still allowed by CORS and read by nobody: older app builds that send `books` now land in the private bucket instead of failing.
- No `read("any")` permission anywhere. Paid files get no public permission.
- `MAX_TOTAL` is 50 MB for every upload. Error text tells the admin to compress the PDF.
- Kept: admin check with the caller's own token (`am_i_admin`), `%PDF-` header check, 5 MB chunk cap, write-only.
- Source saved in git: `docs/edge-functions/paid-pdf-upload.ts` and `docs/edge-functions/book-url.ts` (no secrets; keys come from `Deno.env`). `book-url` was NOT changed (already generic).

### B2. Normalize every PDF path on write - DONE 2026-12-19
- Trigger `lr_normalize_pdf_path` (BEFORE INSERT OR UPDATE OF storage_path) on `learning_resources`: `appwrite:<id>` becomes `appwrite-paid:<id>`. Other prefixes untouched. The 86 old backup rows (unpublished, in `bak_free_books_20261219`) are skipped.
- Tested in a rolled-back transaction: insert and update both rewrite the path; an old backup row keeps its `appwrite:` path. The public and admin views still answer under the signed-in student role.

### B3. Make Books use exactly the same locks as Life Savers - DONE 2026-12-19 (no code change needed)
- `content_guard.effective_mode` / `resource_visible` do not look at the hub name for the decision; they use the keys `item:<id>`, `chapter:...`, `hub:...`, `scope:...`, `package:<id>`. The default comes from the PACKAGE lock: 19 packages are `require_purchase`, so a new book (like a new Life Saver) is paid unless the owner unlocks that item (an `item:<id>` lock row with mode `open`) or its chapter. `system:enforce` is on.
- Test result (student without the package): locked book = `locked/package_required`, locked life saver = `locked/package_required`, unlocked book = `ok`, unlocked life saver = `ok`. Admin gets `ok` for a locked book. SQL kept in `docs/sql/books_single_bucket_2026-12-19.sql`. The test ran in a transaction that was rolled back, nothing was left behind.
- Prices stay inside the purchase popup only (`docs/OWNER_RULE_NO_PRICES_OUTSIDE_POPUP.md`). Nothing about prices was touched.

### B4. Size column - DONE 2026-12-19 (no change needed on the database side)
- `has_file` is a generated column (`storage_path IS NOT NULL`): left alone. `size_bytes` is a plain nullable column and nothing in the database probes URLs. The app plan (A-slices) must send the picked file size when it saves the row. No backfill, no guesses.

### B5. Verify the Appwrite side with the owner (NEEDS THE OWNER in the Appwrite console)
- Bucket `paid-pdfs`: file security ON, NO bucket-level read for `any` or `users`, max file size 50 MB or higher, `pdf` allowed. Tokens must work (`book-url` creates a file token).
- The Appwrite API key in the function secret `APPWRITE_PAID_TOKEN_KEY` needs scopes `files.read`/`files.write` and `tokens.write`; test one upload and one open after the plan change. If "Could not store the file" appears, the key or the plan is the cause (this exact error was seen on 2026-12-19 while the Education plan was ending).
- Check Appwrite Storage usage stays under 2 GB and bandwidth under 5 GB per month. The app saves every PDF on the phone after the first download, so bandwidth should stay small. If a student reopens the same PDF repeatedly and it is NOT cached, that is an app bug (see app plan A4).
- Free projects pause after 1 week of no use. The owner resumes it from the console. Do not build anything to hide this.

### B6. Old builds and the version gate (WAITING for the new app build)
- Old app builds (before the app plan ships) will NOT show the new Books properly. Do NOT raise `app_versions.min_version_code` until the new app build is published and the owner confirms it works. Then raise it so the existing `update_required` answer forces the update.
- Books already saved on a phone keep opening offline in every version.

### B7. Website (low priority, owner rule 7) - RECORDED
- Recorded in `docs/OPEN_QUESTIONS.md`. The website route `src/app/api/content/pdf/route.ts` and `src/lib/content.ts` (repo `Wisdom-tower-academy-web`) still read the deleted public bucket. Leave it.

## Live Supabase changes log (add one line per change, with migration name)
- 2026-12-19 `bak_free_books_unpublish_20261219`: backup table of the 86 free-book rows. Plus an UPDATE (no migration file) setting those rows `published=false`.
- 2026-12-19 Edge Function `paid-pdf-upload` version 3 (B1): one private bucket, 50 MB cap, `x-target` ignored, no public permission. Source in `docs/edge-functions/`.
- 2026-12-19 `lr_normalize_pdf_path_20261219` (B2): trigger on `learning_resources` that turns `appwrite:<id>` into `appwrite-paid:<id>` on new writes (skips the 86 old backup rows).
- B3 and B4: no database change.

## Test checklist for the owner (plain words, to give after each slice)
1. Admin > Course Content > a package > Books > Add item > Choose PDF from phone > Save. It must upload with no error. (Needs the new app build for the book size to be saved; an old build also uploads, into the private bucket.)
2. Open that book as a student who has NOT bought the package: it must say locked.
3. Unlock that one book. Open it as the same student: it must open, and then open again with the phone offline.
4. Same checks for a Life Saver.

## Plan changes
(none)
