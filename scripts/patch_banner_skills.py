#!/usr/bin/env python3
"""Plug assets/banner/skills.js into the banner engine. Run from the repo root."""
from pathlib import Path

FILE = Path("app/src/main/assets/banner/banner.html")
text = FILE.read_text(encoding="utf-8")
if 'src="skills.js"' in text:
    raise SystemExit(0)


def rep(old, new):
    global text
    if text.count(old) != 1:
        raise SystemExit(f"expected one match of {old!r}, found {text.count(old)}")
    text = text.replace(old, new)


rep("else{pos.remove();return}",
    "else if(window.wtSkills&&window.wtSkills[t]){window.wtSkills[t](box,it,{el:el,svg:svg,anim:anim,num:num,"
    "delay:delay,W:W,H:H,accent:accent,still:still})}\n else{pos.remove();return}")
rep(" var n={particles:28",
    " if(window.wtBg&&window.wtBg[b.type])window.wtBg[b.type](bg,c,{el:el,anim:anim,"
    "W:stage.clientWidth||320,H:stage.clientHeight||180});\n var n={particles:28")
rep("window.wtBanner=function", "window.wtReg={IN:IN,LOOP:LOOP,TRANS:TRANS};\nwindow.wtBanner=function")
rep("</body>", '<script src="skills.js"></script></body>')
FILE.write_text(text, encoding="utf-8")
print("Skill pack connected")
