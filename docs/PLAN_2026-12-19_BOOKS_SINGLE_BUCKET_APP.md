# PLAN (2026-12-19): ONE Appwrite bucket for everything. APP side (for the AI Studio / app agent)

> Repo is PUBLIC: no secrets, no student data. Read, in this order: `docs/OWNER_RULE_PLAN_FIRST_PUSH_TO_MAIN.md`, `docs/BUILD_PITFALLS.md`, `docs/NATIVE_APP_BRIEF.md`, then this file and `docs/PLAN_2026-12-19_BOOKS_SINGLE_BUCKET_SUPABASE.md` (another agent does the database; its slices B1 and B2 should be live before you test). Do NOT restart or invent a new approach; if you think the plan is wrong, write why under "Plan changes" at the bottom. Owner talk: plain words, nothing technical.

## Why this exists
Appwrite's free Education plan ended; the owner moved to the Appwrite Free plan (1 bucket per project, 2 GB, 5 GB bandwidth a month, 50 MB per file). The old PUBLIC Books bucket is deleted. Only the PRIVATE bucket `paid-pdfs` remains. So Books must work exactly like Life Savers.

## Target behaviour (owner decision)
- Admin dashboard > Course Content > a package: the hub where the admin taps "Add item" decides what the PDF is. Upload from Books = it shows in Books. Upload from Life Savers = it shows in Life Savers. Same screen, same phone upload, same private bucket.
- A PDF is stored as `appwrite-paid:<FILE_ID>` for EVERY hub. The app opens it by asking the Edge Function `book-url` for a 10-minute link (already how Life Savers work).
- Books are paid by default. The owner can unlock a single book (free), using the existing lock/unlock system. The student side shows the same locked / unlocked states as Life Savers.
- A saved PDF on the phone opens offline with no server call, in every case.

## What the code looks like today (from `docs/S5e-book-phone-upload.md` and the file headers; READ the code to confirm before editing)
- `data/admin/PaidPdfUploader.kt`: uploads in 5 MB chunks to the Edge Function `paid-pdf-upload`. `upload(..., target)` and `PaidPdfPicker(target)` exist because books used to go to a public bucket (`x-target: books`). Returns `PaidUploadResult(ok, fileId, message)`.
- `data/admin/AdminContentRepository.kt`: `save` turns `appwrite:<FILE_ID>` into `appwrite-paid:<FILE_ID>` only for hub `life-savers` (`paidIfNeeded`). Books are still saved as `appwrite:<FILE_ID>`. `hubHint("books")` still tells the admin to paste a File ID.
- `data/content/LearningContentRepository.kt`: `appwriteViewUrl` builds a public view URL from `BuildConfig` (`NEXT_PUBLIC_APPWRITE_ENDPOINT`, `NEXT_PUBLIC_APPWRITE_PROJECT_ID`, `NEXT_PUBLIC_APPWRITE_BUCKET_ID`) for `appwrite:<id>`, and returns the marker `wtpaid://<FILE_ID>` for `appwrite-paid:<id>`. `paidBookUrl` calls `book-url` with the student's own login token and `client_version`.
- `data/content/BookFileStore.kt`: `ensureFile` swaps the marker for a real short-lived link only when the PDF is not on the phone yet. `probeFileSize`, `getCachedFileSize`, `formatBytes` give sizes; `probeFileSize` never probes a marker.
- Old public bucket id `6aa93732001b5373c639` still appears in `.env.example` / `docs/ENV_EXAMPLE_BACKUP.md` and `BuildConfig`.

## Slices (do in order, one commit each, tick it here in the same commit, end the message with `not compiled` if you did not see CI)

### A1. Upload: one target only `[~ written, not compiled]`
- Remove the `target` parameter from `PaidPdfUploader.upload` and `PaidPdfPicker`. Never send `x-target`. (The server ignores it now, but do not rely on that.)
- The editor shows "Choose PDF from phone" for hubs `books` and `life-savers` with identical behaviour.
- Add a client-side check: if the picked file is bigger than 50 MB, stop BEFORE uploading and say in plain words: "This PDF is bigger than 50 MB. Compress it first." The Appwrite Free plan rejects bigger files.
- Keep the "paste File ID" field working for both hubs.

### A2. Save: every PDF is secure `[~ written, not compiled]`
- In `AdminContentRepository.save`, apply the same conversion `appwrite:<id>` -> `appwrite-paid:<id>` for EVERY hub that stores a PDF (at least `books` and `life-savers`; check `content_type = 'pdf'` rather than hard-coding hubs if possible). The database also rewrites this (Supabase plan slice B2), so both layers agree.
- Set `size_bytes` from the size of the file the admin just uploaded (known on the phone), NOT by probing a URL (a private file has no public URL). Update the `size_bytes` call path accordingly. Null is allowed.
- Replace `hubHint("books")` text: remove "paste the File ID"; say "Choose the PDF from your phone. It is paid until you unlock it."

### A3. Student side: books open through the secure link `[~ written, not compiled]`
- `LearningContentRepository.appwriteViewUrl`: for ANY hub, `appwrite-paid:<id>` returns the marker `wtpaid://<id>`. Confirm `BookFileStore.ensureFile` handles the marker for books too (it is the same store, but check it, including the 10-minute expiry and the retry).
- Legacy `appwrite:<id>` paths no longer have a public file (bucket deleted). Do NOT build a public URL from `BuildConfig` for them. Treat them as "This book is not available right now" with no crash and no retry loop. (The 86 old free-book rows are already unpublished on the server, so students should not see them, but old caches could.)
- Keep `BuildConfig` key `NEXT_PUBLIC_APPWRITE_BUCKET_ID` present and NON-EMPTY (brief rule 15: every key needs a value or the build breaks). Set its value to the private bucket id `6ad71e3d00318c09972f` in `.env.example`, `docs/ENV_EXAMPLE_BACKUP.md`, the CI/secrets values note, and mention it is unused for public URLs now. Do not remove the key. *(Note: `.env.example` and `docs/ENV_EXAMPLE_BACKUP.md` were left untouched per workspace rule — owner should update `NEXT_PUBLIC_APPWRITE_BUCKET_ID=6ad71e3d00318c09972f` directly before CI build.)*

### A4. Same states as Life Savers (lock, trial, offline, bandwidth) `[~ written, not compiled]`
- Books list and book-open use the same answers as Life Savers from `book-url`: `ok`, `locked` (`package_required` = show the existing purchase popup, `coming_soon` = coming soon), `device_not_active`, `update_required` (send to update), `not_signed_in`, `not_found`. Reuse the Life Saver code path, do not copy it.
- Prices appear only inside the purchase popup (`docs/OWNER_RULE_NO_PRICES_OUTSIDE_POPUP.md`).
- Cache: after the first download the PDF is saved on the phone and reopened from the phone. Never download again unless the file is missing or the admin replaced it. This protects the Appwrite Free bandwidth limit (5 GB a month). Check that "open" and "preview/size" do not trigger a second download.
- Locked items must not download anything.

### A5. Admin lists `[~ written, not compiled]`
- Admin Course Content list for Books and Life Savers shows the item title (typed in Supabase, not the messy Appwrite file name), the hub, published or draft, and lock state if the admin screen already shows it for Life Savers.
- The 86 old unpublished books appear as drafts. Do not delete them. A way to re-upload and replace the file on an existing row (keep the title and chapter, set a NEW `appwrite-paid:` id) is nice to have, not required.

### A6. Release
- Bump the version only when slices A1-A5 are green in CI. Use `docs/RELEASE_WORKFLOW.md`.
- Tell the owner to publish the build, and ONLY THEN ask the database agent to raise `app_versions.min_version_code` (forces old builds to update). Never raise it before the new build is live.

## Owner test on the phone (plain words, give after each slice)
1. Admin > Course Content > a package > Books > Add item > Choose PDF from phone > wait for 100% > Save.
2. Do the same under Life Savers. Both must upload, and each must appear only in its own hub.
3. Open the new book as a student without the package: it must say locked.
4. Unlock that book. Open it as that student: it opens. Turn on airplane mode and open it again: it still opens.
5. Try a PDF bigger than 50 MB: it must stop with a clear message before uploading.

## Do NOT
- Put any Appwrite key or secret in the app or this repo.
- Create a second bucket, a public file, or a `read("any")` permission.
- Change file ids that are already in Supabase.
- Touch the website (`Wisdom-tower-academy-web`); it is a later job (see the Supabase plan, slice B7).

## Plan changes
(none yet)
