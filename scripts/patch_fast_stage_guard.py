js = "app/src/main/assets/notes/lecture.js"

def sub(f, a, b, n=1):
    s = open(f).read()
    assert s.count(a) == n, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))

# a #@stage drawing keeps being acted on by later #@do lines (stage.js reads them from the page),
# so when the page starts after the beat that drew it, that beat is kept
sub(js, """function pageStart(i) {
  var s = i;
  while (s > 0 && !beats[s].mark && i - s < KEEP) s--;
  return s;
}""", """function pageStart(i) {
  var s = i, j, acts = false, drawn = false;
  while (s > 0 && !beats[s].mark && i - s < KEEP) s--;
  for (j = s; j <= i; j++) beats[j].pre.forEach(function (c) {
    if (c.kind === "emoji" && c.text.indexOf("stage:") === 0) acts = true;
    else if (c.kind === "art" && /^stage-\\d+$/.test(c.text)) drawn = true;
  });
  if (acts && !drawn && !beats[s].mark) {
    for (j = s - 1; j >= 0 && s - j <= 40; j--) {
      if (beats[j].mark || beats[j].pre.some(function (c) { return c.kind === "art" && /^stage-\\d+$/.test(c.text); })) { s = j; break; }
    }
  }
  return s;
}""")
