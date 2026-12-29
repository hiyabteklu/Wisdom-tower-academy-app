# Banner skill pack (`assets/banner/skills.js`)

Connected by `scripts/patch_banner_skills.py`. Base commands: `BANNER_SCRIPT.md`. Not yet tested on a phone.

## Items (all take x, y, at, accent)
| type | fields |
|---|---|
| sketch | d, vw, vh, w, stroke, draw (seconds), pen (true shows a pen tip) |
| symbol | name: book, bulb, rocket, cap, trophy, check, star, atom, chip; same drawing fields |
| underline, circled, curve | w, draw, pen |
| graph | values[], w |
| ring | value, text, w |
| checklist | items[], size |
| chat | messages[], w, size |
| timeline | steps[], w, size |
| stamp | text, size |

- **in:** drop, elastic, blur, glitch, swipe
- **loop:** heartbeat, wobble, blink, orbit
- **transition:** blinds, diamond, flip, blur
- **bg.type:** stars, rain, bubbles, rays
