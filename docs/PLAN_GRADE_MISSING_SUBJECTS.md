# Plan: add the missing Grade 9-12 subjects

Owner request (2026-12-28): the new subjects must behave exactly like the existing ones (same card and thumbnail design, the six hubs, progress tracking, locks, games, admin). No difference.

Commit straight to `main`. Never create a branch. Add data only: no new screens, designs or dependencies.

## Subjects to add (11 entries)

| Grade | Add |
|---|---|
| 9 | English, Citizenship Education, IT |
| 10 | English, Citizenship Education, IT |
| 11 | English, IT, Agriculture |
| 12 | IT, Agriculture |

Fixed ids (they become `grade/<N>/<id>` in the database, so never rename them):

| id | Name | Cover file stem | Cover title |
|---|---|---|---|
| `english` | English | `g<N>-english` | ENGLISH |
| `citizenship-education` | Citizenship Education | `g<N>-citizenship` | CITIZENSHIP |
| `it` | IT | `g<N>-it` | IT |
| `agriculture` | Agriculture | `g<N>-agriculture` | AGRICULTURE |

Order: English first (as in Grade 12). Other new subjects go after the existing ones; in Grade 12 keep SAT last.

## Step 1: subject lists
File: `app/src/main/java/com/wisdomtower/academy/ui/packages/PackagesData.kt`

Add `NativeGradeSubject` rows to `GRADE_9_SUBJECTS` ... `GRADE_12_SUBJECTS`, same shape as their neighbours:
- path `/academy/grades/<N>/<id>`
- image `gradeImg("<N>", "<cover file stem>.jpg")` (the cover is drawn by code, add NO picture files)
- hints: English "Reading, grammar and writing"; Citizenship "Rights, duties and society"; IT "Computers, software and digital skills"; Agriculture "Crops, livestock and natural resources"

## Step 2: admin tree
File: `app/src/main/java/com/wisdomtower/academy/data/admin/AdminContentTree.kt`

Add the same ids and names to `GRADE_SUBJECTS`, same order. The six hubs attach automatically.

## Step 3: offline catalog
Files: `app/src/main/assets/data/catalog_snapshot.json` and `scripts/generate_catalog_snapshot.py`

Add the 11 entries, copying the shape of an existing grade subject. Fix `sortOrder` inside each grade. Do not regenerate the whole JSON if that changes unrelated entries.

## Step 4: check what reads the lists
These should pick the new subjects up automatically. Read and confirm, edit only if something is hardcoded:
- `ui/packages/PackageDetailScreen.kt` (subject cards, hubs)
- `data/content/MySubjectsStore.kt` and the progress tracker that uses it
- `ui/games/GameEnrollment.kt`
- `data/content/LearningContentRepository.kt`, `ResourceScopeIndex.kt` (content by scope path)
- `data/games/GameHubIndex.kt`: `readableName` would show `it` as "It". Make it show "IT".
- `data/content/ContentAccess.kt`: a grade package must unlock the new subjects like the old ones. Do not change access rules or Supabase; report if it does not.

## Done when
- [ ] Grade 9 and 10 show 10 cards, Grade 11 shows 10, Grade 12 shows 11 (including SAT)
- [ ] New covers look like the others, long titles not clipped
- [ ] Each new subject opens the six hubs (empty until content is uploaded)
- [ ] Progress / My Subjects and admin list the new subjects
- [ ] GitHub Actions build passes

## Not in this plan
Content upload, and the website repo (hiyabteklu/Wisdom-tower-academy) subject list.
