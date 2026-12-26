# Lecture figures (new commands)

Read with `LECTURE_CONTENT_MANUAL.md`. Code: `app/src/main/assets/notes/lecture-kits.js`. Needs an APK built from 2026-12-26 or later.

```
#@fig kit.type id=name options
#@+ item key=value key="value with spaces"
Spoken line.
#@step name focus part          (also: show, hide, reset)
```

A part starts hidden with `hidden=1`. Without `id=` on an item, parts are named by kind: curve1, root1, root2, point1, tangent1, area1, range1, node1.

| Type | Options | Items |
|---|---|---|
| graph.function | `x=-4..4`, `y=0..10` (optional) | `curve f="x^2-4" label=".." color=cyan`, `point x=2`, `point roots`, `tangent x=1`, `area from=0 to=2`; add `on=curve2` to use another curve |
| math.numberline | `x=-5..5`, `step=1` | `point x=2 label=two`, `range from=-3 to=1 label=..` |
| blocks.flow | | 2 to 9 `node a label="Flour" icon=🌾` |
| blocks.cycle | | 2 to 6 nodes |
| blocks.tree | | 2 to 12 nodes; `parent=a` on all but the top one |
| blocks.timeline | | 2 to 6 nodes; `date="1636"` |

Expressions: `+ - * / ^ ( )`, `x`, `pi`, `e`, sin, cos, tan, sqrt, abs, ln, log, exp. Put brackets after a function: `sin(2x)`.

A figure with a mistake is not shown. Check a lesson before publishing:

```
node scripts/lecture/check.mjs lesson.wtl
```

## Status, 2026-12-26

- Done: the types above, named-part steps, checker, quiz lines in "Prepare voice", version history (`lecture_lesson_versions`), Economics `@section` lines.
- Tested: drawings rendered from sample input outside the app, checker on sample input. **Not tested in the player or on a phone. APK build not confirmed.**
- Left in phase 0 and 1: browser preview, registry file, app version gating, redo Economics Ch 4 with figures.
- Left: all other kits in `PLAN_LECTURE_ENGINE.md`.
