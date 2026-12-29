# Writing a home banner ad

The banner is one row in Supabase: `home_banner` (id = 1). Edit `script` in the Table editor to publish. Set `enabled` to false to go back to the picture. Users get it on the next app open.

## Status (2026-12-29)
Built: table + RLS + sample row, engine (`assets/banner/banner.html`), view (`ui/packages/CodeBanner.kt`), wiring (`scripts/patch_code_banner.py`).
Not built: paste/preview/publish in the admin screen, images. **Not yet compiled or seen on a phone.**

## Shape
```json
{"v":1,"scenes":[{"seconds":4,"transition":"fade","bg":{"type":"aurora","colors":["#050914","#22d3ee","#d946ef"]},
  "items":[{"type":"text","text":"Hello","x":50,"y":50,"size":14,"in":"pop","at":0.5,"loop":"pulse"}]}]}
```
`x`,`y`: centre, % of frame. `size`: % of frame height. `w`,`h`: %. `at`: start in seconds.

- **transition:** cut, fade, push, wipe, circle, zoom
- **bg.type:** solid, gradient, shift, grid, particles, aurora, waves, spotlight
- **in:** fade, slide-up, slide-down, slide-left, slide-right, zoom, pop, bounce, spring, rotate, flip, wipe. Text also: typewriter, letters, words
- **out + until:** any `in` name, played backwards at `until` seconds
- **loop + period:** pulse, shake, float, glow, spin, swing
- **path + travel:** `[[x,y],[x,y]]` moves the item over `travel` seconds
- **style (text):** neon, glow, highlight, gradient

## Items
| type | own fields |
|---|---|
| text, formula | text, style, color, accent |
| button, card, badge, icon, ribbon | text, accent, angle (ribbon) |
| price | old, text |
| counter | from, to, prefix, suffix, duration |
| countdown | from |
| grid | cells[], cols, w |
| shape | shape (circle, triangle, rect), w, h |
| line, arrow, wave, circuit | w, accent; wave shape: sine, square, triangle |
| path | d (SVG path), vw, vh, stroke |
| laptop, phone | lines[], w |
| progress | value, w |
| bars | values[], w, h |
| pie | value, h |
| confetti, logo | none |

Limits: 30 items per scene, script about 20 KB.
