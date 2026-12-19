# Guides & Other Resources — Supabase Content Migration Guide

This document preserves **all** verbatim editorial content that was previously hardcoded in the Android app (`GuidesScreen.kt`, `FreeResourcesLive.kt`, `HomeScreen.kt`) plus exact references to the full raw JSON source files preserved in `docs/migration_sources/`.

The app now loads **all** text for the `Other resources` section dynamically from Supabase (`public.free_resource_pages` and `public.free_resource_items`). Only structural university identity (IDs, official names, abbreviations, and bundled logo asset mappings in `UniversityLogos.kt`) stays in app code. New departments, tips, universities, stories, scholarships, and even custom pages can be added directly from Supabase or the Admin dashboard.

> **Important for the database agent:** Ensure public `SELECT` RLS allows reading rows with `published = true` across all slugs in both `public.free_resource_pages` and `public.free_resource_items`. Do **not** alter existing `success-stories` or `scholarships` rows when seeding the other slugs.

---

## Table Contract & Modular `meta` Shapes

### `public.free_resource_pages`
Used for section header titles, subtitles, and optional long-form intro markdown (`body_md`).

| Column | Type | Notes |
| --- | --- | --- |
| `slug` | `text` (unique) | `study-techniques`, `campus-life`, `universities`, `departments`, `scholarships`, `success-stories` (or any new custom slug) |
| `title` | `text` | Section display title (e.g. `Evidence-Based Study Techniques`) |
| `subtitle` | `text` | Short 1-line description shown on the Home section card and Guide header |
| `body_md` | `text` | Markdown intro/article (used for Scholarships article, Study Techniques intro, Campus Life intro, Universities intro paragraphs, etc.) |
| `meta` | `jsonb` | Optional: `{ "closing": "...", "tag": "...", "icon": "..." }` |
| `sort_order` | `int` | Display order (`10, 20, 30, ...`) |
| `published` | `boolean` | Must be `true` for students to see it |

### `public.free_resource_items`
Used for every individual card/guide/university/department/tip/story/scholarship row.

| `page_slug` | `kind` | Optional `meta` JSONB fields |
| --- | --- | --- |
| `success-stories` | `success_story` | `studentName`, `program`, `result`, `year`, `quote` |
| `scholarships` | `scholarship` | `provider` / `organization`, `amount` / `award`, `level` / `degree`, `country` / `location`, `eligibility`, `status` |
| `study-techniques` | `tip` | `sectionType` (`"intro"`, `"core"`, `"habit"`, `"avoid"`, `"note"`), `step` (e.g. `"01"`), `category`, `highlight`, `routine` (`string[]`), `trap` |
| `campus-life` | `general` | `sectionType` (`"section"`, `"checklist"`, `"note"`), `step` (e.g. `"01"`), `category`, `bullets` (`string[]`), `cards` (`{ "title": "...", "body": "..." }[]`) |
| `departments` | `department` | `departmentId`, `shortName`, `category`, `categoryLabel`, `categoryBlurb`, `durationYears`, `courses` (`string[]`), `careers` (`string[]`), `market`, `pros` (`string[]`), `cons` (`string[]`) |
| `universities` | `university` | `universityId`, `name`, `abbr`, `region`, `location`, `website`, `founded`, `campuses`, `climate`, `elevationM` (`int`), `distanceFromAddisKm` (`int`), `distanceNote`, `strengths` (`string[]`), `knownFor` (`string[]`), `whatToExpect` (`string[]`), `tips` (`string[]`), `studentFit` |

> Tip: For `universities`, any row whose `meta.universityId` matches an existing ID in `UniversityLogos.kt` automatically gets the bundled university crest logo. Any **brand-new** university added in Supabase works automatically with its `abbr` monogram tile.

---

## 1. Study Techniques (`page_slug = 'study-techniques'`, `kind = 'tip'`)

### Page row (`free_resource_pages`)
- **slug**: `study-techniques`
- **title**: `Evidence-Based Study Techniques`
- **subtitle**: `Methods that match how memory actually forms: active recall, spacing, practice testing, and interleaving.`
- **sort_order**: `20`
- **body_md**:
```markdown
Covering pages and highlighting lines can feel like work. Often it is only exposure. What tends to stick is what you can produce from memory without looking: a definition in your own words, a method you can choose under time pressure, a problem you solve from a blank page.

This guide walks through methods that match how memory actually forms. None of them require an innate gift. They require structured retrieval, honest feedback, and deliberate practice.
```

### Item 0 — Intro (`sectionType: "intro"`, `sort_order: 5`)
- **title**: `Why the usual routine disappoints`
- **subtitle**: `Passive exposure vs. active retrieval`
- **body_md**:
```markdown
Rereading a chapter until it feels familiar is calming. Watching a clear video is pleasant. Neither one forces your mind to generate the answer. On exam day the question is closed book, timed, and mixed with other topics. If your only practice was open book and smooth, the gap shows up late.

A better measure of a study session is simple: what can you produce from memory afterward? If the answer is thin, the session taught less than the hours suggest.
```
- **meta**: `{ "sectionType": "intro" }`

### Item 1 — Core 01 (`sectionType: "core"`, `sort_order: 10`)
- **title**: `Active Recall`
- **subtitle**: `Retrieval Practice`
- **body_md**: `Recognition is easy. You open the notes, see a formula, and think you know this. Closing the book and writing that formula from scratch is harder. That mental effort is useful: each time you retrieve something successfully, the synaptic path strengthens.`
- **meta**:
```json
{
  "sectionType": "core",
  "step": "01",
  "category": "Core Principle",
  "highlight": "Learning is not only what goes in. It is what you can pull back out without the page in front of you.",
  "routine": [
    "After a section, close everything and write what you remember.",
    "Explain a lecture out loud without looking at notes.",
    "Attempt a problem before you watch or read the solution."
  ],
  "trap": "Rereading until the text feels familiar, then stopping. Familiarity is passive recognition, not the ability to produce the answer on exam day."
}
```

### Item 2 — Core 02 (`sectionType: "core"`, `sort_order: 20`)
- **title**: `Spacing Your Review`
- **subtitle**: `Spaced Repetition`
- **body_md**: `Cramming an entire chapter in one evening can make you fluent for a few hours. A few days later, much of that fluency disappears. Spreading the same total study hours across several spaced intervals leaves substantially higher retention behind.`
- **meta**:
```json
{
  "sectionType": "core",
  "step": "02",
  "category": "Retention Rhythm",
  "highlight": "Memory naturally fades. Returning after deliberate intervals is how you convert short-term exposure into permanent recall.",
  "routine": [
    "Revisit important ideas days and weeks later, not only the night before.",
    "Spend ten minutes on last week's material before starting new work.",
    "Space formulas and definitions; let minor details wait until required."
  ],
  "trap": "Treating a single long night as done for a whole chapter. Short-term fluency during the study session is not the same as durable memory that survives until finals."
}
```

### Item 3 — Core 03 (`sectionType: "core"`, `sort_order: 30`)
- **title**: `Practice Testing`
- **subtitle**: `Self-Quizzing & Past Papers`
- **body_md**: `Waiting until you feel ready wastes the learning value of early mistakes. A low-stakes quiz or past paper reveals gaps while there is still time to correct them. After each attempt, rebuild the correct derivation in writing.`
- **meta**:
```json
{
  "sectionType": "core",
  "step": "03",
  "category": "Low-Stakes Testing",
  "highlight": "Tests are not merely for grading. When used early, self-quizzing is the fastest training mechanism.",
  "routine": [
    "Attempt practice questions before complete confidence arrives.",
    "Keep a brief error log: what you tried, what went wrong, what is correct.",
    "Time a test section occasionally so you adjust to actual exam pressure."
  ],
  "trap": "Checking the answer key immediately, feeling relieved, and moving on without independently re-solving the problem from scratch."
}
```

### Item 4 — Core 04 (`sectionType: "core"`, `sort_order: 40`)
- **title**: `Mixing Related Topics`
- **subtitle**: `Interleaved Practice`
- **body_md**: `Master a method in a focused block first. Once you understand the core mechanics, weave problems with neighboring chapters so selecting the appropriate tool under ambiguity becomes automatic.`
- **meta**:
```json
{
  "sectionType": "core",
  "step": "04",
  "category": "Discrimination Skill",
  "highlight": "Doing twenty identical problems feels comfortable. Real university exams shuffle types. Practice should reflect that reality.",
  "routine": [
    "After initial competence, mix problem types in a single drill session.",
    "Revise related chapters in alternating short bursts.",
    "Block practice initially; interleave once the formulas are recognizable."
  ],
  "trap": "Finishing a long run of identical exercises and never practicing selection among competing formulas, leaving you disoriented on exam day."
}
```

### Item 5 — Everyday Habits (`sectionType: "habit"`, `sort_order: 50`)
- **title**: `Everyday Habits That Support the Core Four`
- **subtitle**: `4 Core Habits`
- **body_md**: `These habits lower cognitive friction and keep your recall and testing schedule consistent.`
- **meta**:
```json
{
  "sectionType": "habit",
  "category": "Daily Routines",
  "cards": [
    {
      "title": "Blurting & Retrieval",
      "body": "Set a 10-minute timer. Write everything you recall about a topic on a blank page. Compare with your notes, fill the gaps, and retry tomorrow."
    },
    {
      "title": "Plain Language Teaching",
      "body": "If you cannot explain an idea in plain words without looking, your mental model is incomplete. Stalling highlights what requires another pass."
    },
    {
      "title": "Turn Notes into Cues",
      "body": "Full lecture notes are for initial orientation. For exam revision, shrink them into prompt questions and small diagrams you expand from memory."
    },
    {
      "title": "Protected Focus Blocks",
      "body": "Late nights that sacrifice sleep cost more than they yield. A 90-minute protected focus block beats four hours of distracted multitasking."
    }
  ]
}
```

### Item 6 — Common Traps (`sectionType: "avoid"`, `sort_order: 60`)
- **title**: `What to Drop Immediately`
- **subtitle**: `5 Habits to Avoid`
- **body_md**: `These common study habits feel reassuring but offer almost zero long-term retention:`
- **meta**:
```json
{
  "sectionType": "avoid",
  "category": "Common Traps",
  "bullets": [
    "Rereading highlighted pages repeatedly until they look familiar",
    "Watching video explanations without pausing to derive the solution yourself",
    "Copying notes from classmates without reconstructing the argument independently",
    "Cramming exclusively the night before and calling it an exam strategy",
    "Avoiding timed mock questions because they feel uncomfortable"
  ]
}
```

---

## 2. Campus Life (`page_slug = 'campus-life'`, `kind = 'general'`)

### Page row (`free_resource_pages`)
- **slug**: `campus-life`
- **title**: `Campus Life Field Guide`
- **subtitle**: `Practical advice on friendships, energy, classrooms, libraries, and navigating university.`
- **sort_order**: `30`
- **body_md**:
```markdown
Most of what decides your grades does not happen only at a desk with a highlighter. It happens in the hours between classes: who you sit with, how late you stay online, whether you recover after a hard week, and whether a weak lecture still leaves you with something you can revise.

This page is a practical guide to that side of university: friendships, pressure, classrooms, and the buildings and people around you. Nothing here is a personality test. It is ordinary advice that works when you apply it imperfectly but consistently.
```

### Item 1 — Section 01 (`sectionType: "section"`, `sort_order: 10`)
- **title**: `Friends & Social Life`
- **subtitle**: `Keeping friends without losing the semester`
- **body_md**:
```markdown
University is where many people meet the friends they keep for years. That matters. What also matters is that endless availability-answering every message the moment it arrives, accepting every invitation because saying no feels rude-leaves almost no quiet stretch for real study.

You do not need to become cold. You need a simple pattern: some hours are for work, and during those hours you are allowed to be slow to reply. When you are free, be actually free. People respect clarity more than vague half-attention all day long.
```
- **meta**:
```json
{
  "sectionType": "section",
  "step": "01",
  "category": "Social Dynamics",
  "bullets": [
    "Block a few study hours where your phone is not the priority.",
    "Put social plans after those blocks when you can, not in the middle of them.",
    "A short, honest 'I am finishing this, talk later' is enough; you do not owe a speech."
  ],
  "cards": [
    {
      "title": "What \"everyone is doing\" really means",
      "body": "Peer pressure on campus rarely looks like orders. More often it is the quiet assumption that skipping class is normal, or that starting assignments the night before is standard. Decide your minimum standards in advance and study near peers who work diligently."
    },
    {
      "title": "Loneliness is not discipline",
      "body": "Cutting everyone off is not a healthy strategy. Most students thrive with one or two steady, reliable relationships rather than large superficial circles. Schedule meaningful connections like a weekly study walk or a short call home."
    }
  ]
}
```

### Item 2 — Section 02 (`sectionType: "section"`, `sort_order: 20`)
- **title**: `Energy & Pressure Management`
- **subtitle**: `Consistency & Recovery`
- **body_md**: ``
- **meta**:
```json
{
  "sectionType": "section",
  "step": "02",
  "category": "Mental Stamina",
  "cards": [
    {
      "title": "When motivation comes and goes",
      "body": "Some weeks you feel sharp; other weeks opening the textbook feels heavy. On low-energy days, shrink the scope: do a 15-minute recall review or one section of problems. Continuity beats boom-and-bust cramming."
    },
    {
      "title": "Noticing burnout early",
      "body": "Burnout builds quietly: you sleep but wake up exhausted, tasks feel numb, or irritability spikes. Cut study volume, simplify your commitments, and talk to someone early instead of pushing until complete collapse."
    },
    {
      "title": "Showing up routinely",
      "body": "Do not wait for inspirational moods. Anchor to simple physical triggers: the same desk, a consistent starting hour, and an easy first step. Reliable small steps get you across four or five undergraduate years."
    },
    {
      "title": "Rest that actually restores",
      "body": "Infinite phone scrolling leaves you depleted. Authentic restoration means uninterrupted sleep, sunlight, walking outdoors, screen-free meals, and genuine human conversations."
    }
  ]
}
```

### Item 3 — Section 03 (`sectionType: "section"`, `sort_order: 30`)
- **title**: `Lectures & Classroom Time`
- **subtitle**: `Active Listening & Recall`
- **body_md**: ``
- **meta**:
```json
{
  "sectionType": "section",
  "step": "03",
  "category": "Classroom Strategy",
  "cards": [
    {
      "title": "Where you sit and how you listen",
      "body": "Sitting in front where you clearly view the board reduces the cognitive strain of staying locked into complex derivations. The back rows invite distractions and lost hours."
    },
    {
      "title": "Attendance without perfectionism",
      "body": "You will occasionally miss class. What matters is never leaving a missed core concept unrepaired. Treat the day you missed as the deadline to copy notes and derive the examples."
    },
    {
      "title": "Phone silence and attention resets",
      "body": "Attention drifts for everyone. Silence notifications and mark the moment your focus strayed. Focus is a muscle you re-engage throughout the hour, not an all-or-nothing test."
    },
    {
      "title": "When the instruction feels dense",
      "body": "Not every professor explains concepts accessibly. Treat the lecture as an outline of what the university values, then verify concepts in textbooks or with classmates immediately after."
    },
    {
      "title": "The 15-Minute Same-Day Payoff",
      "body": "Immediately after a demanding lecture, write three core takeaways on a blank page from memory before checking your notes. This simple habit preserves weeks of preparation effort."
    }
  ]
}
```

### Item 4 — Section 04 (`sectionType: "section"`, `sort_order: 40`)
- **title**: `Places, Study Groups & Faculty`
- **subtitle**: `Libraries & Office Hours`
- **body_md**: ``
- **meta**:
```json
{
  "sectionType": "section",
  "step": "04",
  "category": "Campus Facilities",
  "cards": [
    {
      "title": "Use buildings on purpose",
      "body": "The university library is for deep concentration; dorms and cafeterias are for unwinding. Separating physical spaces prevents mental clutter."
    },
    {
      "title": "Group work discipline",
      "body": "Agree on milestones, dates, and ownership early. Never leave collective assignments for a frantic overnight rush the evening before submission."
    },
    {
      "title": "Approaching instructors",
      "body": "Bring precise problem statements to office hours early in the term. Instructors respect proactive curiosity much more than vague last-minute exam panicking."
    }
  ]
}
```

### Item 5 — Weekly Checklist (`sectionType: "checklist"`, `sort_order: 50`)
- **title**: `A Simple Weekly Reflection Check`
- **subtitle**: `Self-Audit Guide`
- **body_md**: `You do not need to tick every box every week. Use this diagnostic when the term begins feeling noisy, unfocused, or overwhelming:`
- **meta**:
```json
{
  "sectionType": "checklist",
  "category": "Weekly Checklist",
  "bullets": [
    "At least one stretch of real focus away from group chats and open invitations",
    "One genuine conversation or check-in, not only reacting to notifications",
    "Same-day review after the hardest lecture you attended",
    "Studying at least once in a place chosen for the work, not only by habit",
    "An honest look at sleep, mood, and avoidance, reducing load when running empty",
    "For any group task, roles and dates written down before deadlines approach"
  ]
}
```

---

## 3. Scholarships (`page_slug = 'scholarships'`, `kind = 'scholarship'`)

Previously hardcoded in `FreeResourcesLive.kt` (`SCHOLARSHIP_DEFAULT_INTRO`) and `HomeScreen.kt`:

### Default page intro (`free_resource_pages.body_md` when admin has not replaced it)
```markdown
A scholarship can change what is possible for you: lower fees, covered materials, or a door open to a program abroad.

This page collects opportunities for Ethiopian students and the wider region: local awards, national schemes, and international programs that accept applicants from Africa. Every card tells you who it is for, what it covers, the deadline when we have it, and where to apply.

How to use this page
• Read the eligibility notes carefully: many awards are limited by grade, field, gender, or need.
• Start early. Strong applications need transcripts, recommendations, and a clear personal statement.
• Keep a simple tracker of deadlines, required documents, and status.
• Stick to official sites and verified partners.

We keep adding and updating listings. If you know a good scholarship that is missing, use Contact us and send the official link.
```

### Overview guidance cards (formerly hardcoded on HomeScreen.kt)
1. **01 · Overview** — `Why Scholarships Matter`: Lower fees, covered materials, and doors to national and international programs for Ethiopian students. (`Local & Global Awards`)
2. **02 · Curated Listings** — `What You Will Find Inside`: Who each award is for, what it covers, key deadlines, and direct links to official application portals. (`Undergraduate & Postgraduate`)
3. **03 · Application Strategy** — `How to Prepare Strong Applications`: Transcripts, recommendation letters, personal statements, and a clean deadline tracker. (`Application Checklist`)
4. **04 · Official Sources** — `Deadlines & Official Verification`: How to verify requirements on official partner sites and avoid common scholarship scams. (`Safety & Deadlines`)

### Footer disclaimer (previously in `GuidesScreen.kt`)
> Always verify deadlines and requirements on the official page. Requirements change. Treat this as a curated guide.

---

## 4. Success Stories (`page_slug = 'success-stories'`, `kind = 'success_story'`)

Live stories already come from Supabase. Only the placeholder promo cards below were previously hardcoded in `HomeScreen.kt` (now removed from code):
1. **Student Journeys** — `Real Student Milestones`: How Ethiopian students tackled EUEE, Freshman, and Engineering exams through disciplined habits.
2. **Exam Breakthroughs** — `From Past Papers to Top Scores`: Practical routines, active recall schedules, and focus strategies shared by top-performing peers.
3. **Campus Transitions** — `Thriving in First-Year University`: Adapting to university pacing, lab reports, and department selection with clarity and confidence.

---

## 5. Universities (`page_slug = 'universities'`, `kind = 'university'`)

Full raw source (all 45 Ethiopian universities + intro + closing quote) is preserved untouched at:
- **`docs/migration_sources/universities.json`** (149 KB, 45 universities, 10 regions)
- Original structural name/logo index also remains in `app/src/main/assets/data/universities.json` and `UniversityLogos.kt`.

### Page row (`free_resource_pages`)
- **slug**: `universities`
- **title**: `Ethiopian Universities Directory`
- **subtitle**: `What it actually feels like to study at each one`
- **sort_order**: `40`
- **meta**: `{ "closing": "Read the one for your university, or the one you are hoping to be placed at. Then read it again in your first month there and see how much of it turns out to be true." }`
- **body_md**:
```markdown
Most people pick a university the way they pick a lottery ticket. They hear a name, feel a flicker of pride or fear, and let that flicker decide four years of their life.

That is backwards. A university is not a prize you win. It is a place you will wake up in, eat in, get sick in, fall behind in, and rebuild yourself in, semester after semester. The name on the certificate matters far less than whether the place fits the person who has to actually live inside it.

Rankings and Wikipedia facts will not tell you what you actually need to know. They will not tell you how strict the department is about attendance, whether the cafeteria food is something you can survive on for four years, how quickly the registrar fixes a mistake on your transcript, or how many of your classmates disappear after first semester because the GPA cutoff caught them. Those are the things that decide whether you finish strong or limp through.

So this is not a comparison of prestige. It is written the way someone who has actually been there, or who has listened closely to people who have, would tell a younger sibling before they leave home. Some of it is uncomfortable. All of it is honest.
```

### Importing all 45 universities
For each object `u` in `docs/migration_sources/universities.json` -> `universities[]`, insert one `free_resource_items` row:
- `page_slug = 'universities'`
- `kind = 'university'`
- `title = u.name`
- `subtitle = u.location`
- `body_md = u.studentFit`
- `external_url = u.website`
- `featured = u.featured`
- `published = true`
- `meta = { "universityId": u.id, "name": u.name, "abbr": u.abbr, "region": u.region, "location": u.location, "website": u.website, "founded": u.founded, "campuses": u.campuses, "climate": u.climate, "elevationM": u.elevationM, "distanceFromAddisKm": u.distanceFromAddisKm, "distanceNote": u.distanceNote, "strengths": u.strengths, "knownFor": u.knownFor, "whatToExpect": u.whatToExpect, "tips": u.tips, "studentFit": u.studentFit }`

---

## 6. Departments (`page_slug = 'departments'`, `kind = 'department'`)

Full raw source (all 9 categories + 26 departments) is preserved untouched at:
- **`docs/migration_sources/departments.json`** (49 KB, 9 categories, 26 departments)

### Page row (`free_resource_pages`)
- **slug**: `departments`
- **title**: `Department Field Guides`
- **subtitle**: `What competitive undergraduate fields actually demand: coursework, careers, market outlook, and trade-offs.`
- **sort_order**: `50`
- **body_md**: `What competitive undergraduate fields actually demand: real coursework, career roles, market demand in Ethiopia, and the trade-offs nobody puts on the official brochure.`

### Importing all 26 departments
For each object `d` in `docs/migration_sources/departments.json` -> `departments[]`, find its category `c` in `categories[]` where `c.id == d.category`, and insert one `free_resource_items` row:
- `page_slug = 'departments'`
- `kind = 'department'`
- `title = d.name`
- `subtitle = d.durationYears`
- `body_md = d.about`
- `published = true`
- `meta = { "departmentId": d.id, "shortName": d.shortName, "category": d.category, "categoryLabel": c.label, "categoryBlurb": c.blurb, "durationYears": d.durationYears, "courses": d.courses, "careers": d.careers, "market": d.market, "pros": d.pros, "cons": d.cons }`

### Fallback preview cards previously hardcoded in `HomeScreen.kt`
1. `Electrical & Computer Engineering` (Engineering & Tech · 5 Years · High Demand)
2. `Computer Science & Software` (Computing · 4–5 Years · Core Tech)
3. `Medicine & Health Sciences` (Health Sciences · 6+ Years · Clinical)
4. `Civil & Mechanical Engineering` (Engineering · 5 Years · Industry)
