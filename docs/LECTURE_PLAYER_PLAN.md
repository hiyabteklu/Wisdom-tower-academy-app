# Lecture player: notes that teach, with the phone's voice

Goal: a "Play lecture" button on a note. No audio files, no paid API, no voice model in the APK.

## Pieces
- Supabase: table `lecture_lessons` (one lesson per note), read only through `rpc/open_lecture`, which uses the same checks as `open_resource_v2` (migration `add_lecture_lessons`).
- App: `LectureHost.kt` (phone TextToSpeech + lesson download/offline copy), `assets/notes/lecture.js` (button, highlight, drawings).
- Install: Actions > Apply pending patches > `patch_lecture_player.py`, branch `lecture-player`. Then build that branch, test, merge.

## Lesson format (.wtl)
```
# comment
@show text that appears in the note
A plain line is spoken aloud.
@draw clipping supply=12 rest=11 peak=3
@draw steps First | Second | Third
@draw formula VCE = VCC - IC RC
@ask A question; the lecture pauses here.
```
`@show` should quote plain words from one paragraph or bullet (not maths). One sentence per spoken line.

## Upload a lesson (SQL editor)
```sql
insert into public.lecture_lessons (resource_id, script)
values ('badc990c-b947-4dbe-8a64-9e4757afa625', $wtl$
...lesson text...
$wtl$)
on conflict (resource_id) do update set script = excluded.script, updated_at = now();
```
Trial note: Applied Electronics II, Chapter 3 (ECE Year 3 Semester 1).

## Test on Tecno / Infinix / Samsung
- [ ] Button shows only on the note that has a lesson
- [ ] Voice speaks; pause, speed, close work
- [ ] Highlight and drawing follow the voice
- [ ] Works offline after one online open
- [ ] Phone without an English voice falls back to captions
- [ ] Leaving the note or the app stops the voice

Status: written, NOT compiled, NOT tested.

## Later
More drawing types, lesson editor for admin, lessons for more chapters.
