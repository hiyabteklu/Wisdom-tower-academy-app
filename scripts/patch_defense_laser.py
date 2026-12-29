#!/usr/bin/env python3
"""Defense: a solid, unbroken laser from the player's ship to the locked answer."""
import sys
from pathlib import Path

P = Path("app/src/main/assets/games/sky_fx.js")
s = P.read_text(encoding="utf-8")
if "/* lock beam */" in s:
    print("already patched")
    sys.exit(0)

OLD_LOCK = ("if(state==='read'){if(lock>=0){const f=foe[lock];g.lineCap='round';g.strokeStyle='#22d3ee33';"
            "g.lineWidth=5;g.beginPath();g.moveTo(sx,sy-24);g.lineTo(f.x,f.y);g.stroke();g.strokeStyle='#a5f3fc';"
            "g.lineWidth=1.2;g.stroke();glow(f.x,f.y,13,'#22d3eeee');g.fillStyle='#fff';circle(f.x,f.y,2.5);g.fill()}else{")
NEW_LOCK = "if(state==='read'){if(lock>=0){}else{"
SHIP = "plane('challenger',sx,sy,7,-vx0/W*.55,.55);\n"
BEAM = (SHIP +
        "/* lock beam */\n"
        "if(state==='read'&&lock>=0){const f=foe[lock],ey=f.y+66*f.s;g.save();g.lineCap='round';"
        "[['#ef444455',12],['#ef4444',5],['#ffe4e6',1.8]].forEach(([c,w])=>{g.strokeStyle=c;g.lineWidth=w;"
        "g.beginPath();g.moveTo(sx,sy-24);g.lineTo(f.x,ey);g.stroke()});glow(f.x,ey,14,'#ef4444ee');g.restore()}\n")

for old in (OLD_LOCK, SHIP):
    if s.count(old) != 1:
        print(f"ERROR, nothing changed: found {s.count(old)}x: {old[:60]!r}")
        sys.exit(1)

P.write_text(s.replace(OLD_LOCK, NEW_LOCK).replace(SHIP, BEAM), encoding="utf-8")
print("patched", P)
