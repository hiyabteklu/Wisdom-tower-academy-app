#!/usr/bin/env python3
"""Tutor welcome: brand loading GIF fades into the logo, typed example text, sparkle icons removed."""
import re
import sys
from pathlib import Path

FILE = Path("app/src/main/assets/notes/tutor.html")
src = FILE.read_text(encoding="utf-8")
if 'id="typed"' in src:
    print("already patched"); sys.exit(0)

ORB = re.compile(r'<div class="orb" aria-hidden="true">.*?</div>')
SPARK = r"\u2726 "
CSS_AT = "  #welcome h3 {"
P_END = "Ethiopian exam problem.</p>\n"
JS_AT = 'window.addEventListener("scroll", updateJump'

for name, n in (("orb", len(ORB.findall(src))), ("spark", src.count(SPARK)), ("css", src.count(CSS_AT)),
                ("text", src.count(P_END)), ("js", src.count(JS_AT))):
    if n != 1:
        print(f"ERROR: anchor {name} found {n} times"); sys.exit(1)

LOGO = ('<div class="mark" aria-hidden="true"><img class="load" alt="" src="../brand/animation.gif">'
        '<img class="logo" alt="" src="../brand/logo.png"></div>')

CSS = """  .mark { position: relative; width: 72px; height: 72px; margin: 0 auto 16px; }
  .mark img { position: absolute; inset: 0; width: 100%; height: 100%; border-radius: 20px; }
  .mark .load { object-fit: contain; animation: bye .6s ease 2.2s forwards; }
  .mark .logo { object-fit: cover; opacity: 0; animation: hi .7s ease 2.4s forwards; }
  @keyframes bye { to { opacity: 0; transform: scale(.7); } }
  @keyframes hi { from { opacity: 0; transform: scale(.85); } to { opacity: 1; transform: none; } }
  .type { min-height: 22px; margin-top: 12px; text-align: center; font-size: 14px; font-weight: 600; color: var(--cy); }
  .type::after { content: ""; display: inline-block; width: 2px; height: 1em; margin-left: 3px; vertical-align: -2px; background: var(--cy); animation: blink 1s steps(1) infinite; }
  @keyframes blink { 50% { opacity: 0; } }
  @media (prefers-reduced-motion: reduce) { .mark .load { display: none; } .mark .logo { opacity: 1; animation: none; } .type::after { animation: none; } }
"""

JS = """/* typed example questions on the welcome screen */
(function () {
  var el = document.getElementById("typed");
  var lines = ["Explain photosynthesis simply", "Solve a quadratic step by step", "Why does ice float on water?", "Quiz me on Newton's Laws"];
  if (window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches) { el.textContent = lines[0]; return; }
  var i = 0, n = 0, back = false;
  (function tick() {
    var wait = 400;
    if (document.getElementById("welcome").style.display !== "none") {
      n += back ? -1 : 1;
      el.textContent = lines[i].slice(0, n);
      wait = back ? 28 : 55;
      if (!back && n >= lines[i].length) { back = true; wait = 1600; }
      else if (back && n <= 0) { back = false; i = (i + 1) % lines.length; wait = 350; }
    }
    setTimeout(tick, wait);
  })();
})();

"""

src = ORB.sub(lambda m: LOGO, src)
src = src.replace(SPARK, "")
src = src.replace(CSS_AT, CSS + CSS_AT)
src = src.replace(P_END, P_END + '    <div class="type" aria-hidden="true"><span id="typed"></span></div>\n')
src = src.replace(JS_AT, JS + JS_AT)
FILE.write_text(src, encoding="utf-8")
print("patched")
