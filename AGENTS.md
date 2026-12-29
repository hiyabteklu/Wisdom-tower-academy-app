# Agents: start here

## HARD RULE: NEVER CREATE A BRANCH
- Never create a branch by any means: not with git, the GitHub API, a pull request, a script or a workflow (including "Apply pending patches", which creates one).
- Commit and push straight to `main`. Do not open pull requests or use old side branches.
- If something cannot be done on `main`, stop and tell the owner.
- This rule overrides any other doc in this repo.

## HARD RULE: NO BUTTON MAY EVER BE CUT OFF
- Every screen must work on a 320x560 dp phone with large text.
- Pin the main button below a `Modifier.weight(1f).verticalScroll(...)` body, or make the whole screen scroll.
- Inside a full-screen `Dialog`, never trust its insets: read `WindowInsets.systemBars` OUTSIDE the dialog (see PaidPurchaseScreen.kt).

- Wisdom Tower Academy: native Android app (Kotlin, Compose), built by GitHub Actions. Backend: Supabase.
- The live website is a separate repo (hiyabteklu/Wisdom-tower-academy).
- Production app, public repo: never break the build; never commit secrets, keys or student data.
- Live plan: docs/ECE_STATUS.md (ECE Years 1, 2, 4, 5; Year 3 is LOCKED). Other plans are parked.
- Live plan (ECE Virtual Lab): docs/LAB_LOOP.md. Read it first; it points into VIRTUAL_LAB_V3_PLAN.md only where needed.
- Live plan (UI/UX only, no behaviour change, KEEP the glass/transparent look): docs/UI_POLISH_PLAN.md. Read it, then only the spec section your slice names. Start with Phase D (docs/UI_POLISH_SPEC_DENSITY.md).
- Website snapshot removed. The live site is hiyabteklu/Wisdom-tower-academy; don't copy it here.

## Rules (owner is on a free tier)
- Read only the files the slice names (about 8 KB, max 4 reads before the first push). Never list the repo root, docs/ (~500 files) or scripts/. Never open MainActivity.kt (275 KB). search_code does not work here.
- Do ONE small slice. Commit and push after EACH slice.
- If budget may run out, stop and write 3 lines in HANDOFF.md: done / next / blocked.
- Files over 10 KB: don't resend, use a patch script (docs/EDITING_LARGE_FILES.md).
- Never touch .env* or any key file. HARD RULE: if .env.example is ever changed, blanked or removed, restore it from docs/ENV_EXAMPLE_BACKUP.md first, no matter what.
- Don't reformat beyond the slice. No new dependencies. Don't touch Year 3, payments, access rules, Supabase policies or releases.
- Never invent course names, ids or numbers; write UNSURE: in the log. Never claim something is tested without evidence.

## Index
- Live plan: docs/ECE_STATUS.md
- Virtual Lab: docs/LAB_LOOP.md (detail: docs/VIRTUAL_LAB_V3_PLAN.md)
- UI/UX polish: docs/UI_POLISH_PLAN.md (specs: docs/UI_POLISH_SPEC_DENSITY.md, docs/UI_POLISH_SPEC_FOUNDATION.md, docs/UI_POLISH_SPEC_SCREENS.md)
- Supabase work: docs/SUPABASE_NOTES.md
- Build, CI or signing changes: docs/HISTORY.md section 0 (rules 12, 13) first
- Release and app docs (only if the slice names them): docs/RELEASES.md, docs/PLAY_STORE_CHECKLIST.md, docs/NATIVE_APP_BRIEF.md, docs/ARCHITECTURE.md
