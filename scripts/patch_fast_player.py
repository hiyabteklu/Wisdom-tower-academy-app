import sys
base = "app/src/main/assets/notes/"
js = base + "lecture.js"
replay = base + "lecture/zz-replay.js"
pace = base + "lecture/zz-pace.js"

def sub(f, a, b, n=1):
    s = open(f).read()
    assert s.count(a) == n, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))

# state
sub(js, "var beats = [], at = 0, built = -1, playing = false, waiting = false, ended = false, following = true;",
    "var beats = [], at = 0, built = -1, playing = false, waiting = false, ended = false, following = true;\nvar lo = 0, hi = -1, held = null, sums = null, loader = null, loadTimer = 0, capTimer = 0;")
sub(js, "  beats = parse(src);\n  if (beats.length && !startBtn) {", "  beats = parse(src);\n  sums = null;\n  if (beats.length && !startBtn) {")

# build: beat number on the node, drawing can wait for the first sound
sub(js, 'function build(i, live) {\n  var b = beats[i];\n  if (!b.node) { b.node = lesson.appendChild(el("div", "beat")); }',
    'function build(i, live, hold) {\n  var b = beats[i];\n  if (!b.node) { b.node = lesson.appendChild(el("div", "beat")); b.node.dataset.i = i; }')
sub(js, """    list.forEach(function (c, j) {
      var item = { cue: c };
      item.timer = setTimeout(function () {
        pending.splice(pending.indexOf(item), 1);
        visual(c);
      }, 60 + j * step);
      pending.push(item);
    });
  }
  built = Math.max(built, i);
}""", """    var items = list.map(function (c, j) { return { cue: c, wait: 60 + j * step }; });
    if (hold) held = items; else schedule(items);
  }
  built = Math.max(built, i);
  if (i > hi) hi = i;
}
function schedule(items) {
  items.forEach(function (item) {
    item.timer = setTimeout(function () {
      pending.splice(pending.indexOf(item), 1);
      visual(item.cue);
    }, item.wait);
    pending.push(item);
  });
}
/* the drawing starts together with the first sound */
function startCues() {
  if (!held) return;
  var items = held;
  held = null;
  schedule(items);
}
/* the brand loader fills the empty screen while the voice gets ready (at most about 4.5 seconds) */
function busy(on) {
  clearTimeout(loadTimer);
  if (!loader) return;
  if (!on) return loader.classList.remove("on");
  loadTimer = setTimeout(function () { loader.classList.add("on"); }, 250);
}
function loaderHtml() {
  var t = "";
  for (var k = 0; k < 16; k++) {
    var a = k * Math.PI / 8, c = Math.cos(a), s = Math.sin(a);
    t += '<line class="' + (k % 2 ? "tb" : "ta") + '" x1="' + (55 + 34.7 * c).toFixed(1) + '" y1="' + (55 + 34.7 * s).toFixed(1) + '" x2="' + (55 + 43.9 * c).toFixed(1) + '" y2="' + (55 + 43.9 * s).toFixed(1) + '" stroke-width="3.5" stroke-linecap="round"/>';
  }
  return '<div class="box"><svg viewBox="0 0 110 110"><circle class="ta" cx="55" cy="55" r="34.7" fill="none" stroke-opacity=".3" stroke-width="1.5"/>' + t + '</svg>' +
    '<svg class="s2" viewBox="0 0 110 110"><circle class="tb" cx="55" cy="55" r="51" fill="none" stroke-width="3.5" stroke-linecap="round" stroke-dasharray="222.5 98"/></svg>' +
    '<svg class="s3" viewBox="0 0 110 110"><circle class="ta" cx="55" cy="55" r="30.6" fill="none" stroke-width="2.5" stroke-linecap="round" stroke-dasharray="106.8 85.5"/></svg></div>';
}
/* exact line lengths from the saved voice audio, so the time bar stays honest */
function measured() {
  try {
    if (!window.WTVoice || !window.WTVoice.durations) return;
    var d = JSON.parse(window.WTVoice.durations()), spoken = beats.filter(function (b) { return b.text; }), j = 0;
    if (!d.length || d.length !== spoken.length) return;
    beats.forEach(function (b, i) {
      if (!b.text) return;
      var s = d[j++];
      if (s > 0) b.dur = s + (beats[i + 1] && beats[i + 1].mark ? 0.9 : 0.6);
    });
    sums = null;
  } catch (e) {}
}""")
sub(js, "  if (apply) left.forEach(function (p) { visual(p.cue); });\n}",
    "  if (apply) left.forEach(function (p) { visual(p.cue); });\n  if (held) { var h = held; held = null; if (apply) h.forEach(function (p) { visual(p.cue); }); }\n}")

# one screen at a time
sub(js, """/* everything before beat i is on the screen; what comes after stays, faded */
function ensure(i) {
  for (var j = built + 1; j < i; j++) build(j, false);
  beats.forEach(function (b, j) { if (b.node) b.node.classList.toggle("ahead", j > i); });
}
function scrollToBeat(b) {
  scroller.scrollTo({ top: Math.max(0, b.node.offsetTop - scroller.clientHeight * 0.25), behavior: "smooth" });
}""", """/* One screen at a time, like a video: only the current section is on the page (from its title, or the last KEEP beats).
 * A jump draws just that section, so minute 5 and minute 95 cost the same. Beats on the page are lo..hi, in order. */
var KEEP = 8;
function pageStart(i) {
  var s = i;
  while (s > 0 && !beats[s].mark && i - s < KEEP) s--;
  return s;
}
function drop(from, to) {
  for (var j = from; j <= to; j++) {
    var n = beats[j].node;
    if (n) { n.remove(); beats[j].node = null; }
  }
}
function ensure(i) {
  var s = pageStart(i), j;
  if (hi >= lo) {
    if (hi > i) { drop(lo, hi); hi = lo - 1; }
    else if (hi === i) { drop(i, i); hi = i - 1; }
  }
  if (hi >= lo && lo > s) { drop(lo, hi); hi = lo - 1; }
  else if (hi >= lo && lo < s) {
    var last = Math.min(hi, s - 1), keep = beats[s] && beats[s].node, y0 = keep ? keep.getBoundingClientRect().top : 0;
    drop(lo, last);
    if (keep) scroller.scrollTop += keep.getBoundingClientRect().top - y0;
    lo = last + 1;
    if (hi < lo) hi = lo - 1;
  }
  if (hi < lo) { lo = s; hi = s - 1; scroller.scrollTop = 0; }
  for (j = hi + 1; j < i; j++) build(j, false);
}
function scrollToBeat(b) {
  if (b.node) scroller.scrollTo({ top: Math.max(0, b.node.offsetTop - scroller.clientHeight * 0.25), behavior: "auto" });
}""")

# playing
sub(js, "  clearTimeout(timer);\n  if (window.WTVoice) window.WTVoice.stop();\n}", "  clearTimeout(timer);\n  clearTimeout(capTimer);\n  busy(false);\n  if (window.WTVoice) window.WTVoice.stop();\n}")
sub(js, "  ensure(at);\n  build(at, true);\n", "  ensure(at);\n  var voiced = !!b.text && !silent && !!window.WTVoice;\n  build(at, true, voiced);\n")
sub(js, "  else window.WTVoice.speak(mine, b.text, rate);\n}", """  else {
    window.wtVoiceStart = function (id) {
      if (id !== mine || mine !== "w" + token) return;
      clearTimeout(capTimer);
      busy(false);
      began = Date.now();
      startCues();
    };
    busy(true);
    capTimer = setTimeout(function () { if (mine === "w" + token) { busy(false); startCues(); } }, 4500);
    window.WTVoice.speak(mine, b.text, rate);
  }
}""")
sub(js, "  if (b.text && took > 0.4) b.dur = took;", "  if (b.text && took > 0.4) { b.dur = took; sums = null; }")

# time: prefix sums, binary search
sub(js, """function total() { return beats.reduce(function (s, b) { return s + b.dur; }, 0); }
function startOf(i) { var s = 0; for (var j = 0; j < i; j++) s += beats[j].dur; return s; }""", """function starts() {
  if (!sums) { sums = [0]; for (var j = 0; j < beats.length; j++) sums.push(sums[j] + beats[j].dur); }
  return sums;
}
function total() { return starts()[beats.length]; }
function startOf(i) { return starts()[i]; }""")
sub(js, """function beatAt(t) {
  var s = 0;
  for (var i = 0; i < beats.length; i++) { s += beats[i].dur; if (t < s) return i; }
  return beats.length - 1;
}""", """function beatAt(t) {
  var a = starts(), l = 0, h = beats.length - 1;
  while (l < h) { var m = (l + h) >> 1; if (t < a[m + 1]) h = m; else l = m + 1; }
  return l;
}""")
sub(js, '  initAudio();\n  sound("whoosh");\n  peak = 0;\n  if (was) return playAt(i, true);',
    '  initAudio();\n  if (window.WTVoice && window.WTVoice.jump) window.WTVoice.jump();\n  sound("whoosh");\n  peak = 0;\n  if (was) return playAt(i, true);')
sub(js, "  initAudio();\n    playAt(ended ? 0 : at, true);", "  initAudio();\n  measured();\n  playAt(ended ? 0 : at, true);")

# no scrolling around: the screen only follows the playback
sub(js, "overflow-y:auto;overflow-x:hidden;overscroll-behavior:contain;padding:0 14px}", "overflow:hidden;padding:0 14px}")
sub(js, "  function looking() {\n    if (!following) return;", "  function looking() {\n    return; /* one screen, like a video: no looking around */\n    if (!following) return;")
sub(js, '  lesson = scroller.appendChild(el("div", "lesson"));\n',
    '  lesson = scroller.appendChild(el("div", "lesson"));\n  loader = stage.appendChild(el("div", "wtload"));\n  loader.innerHTML = loaderHtml();\n')
sub(js, '@keyframes wtneedle{from{transform:rotate(-90deg)}}";', '@keyframes wtneedle{from{transform:rotate(-90deg)}}" +\n' +
    '  "@keyframes wtspin{to{transform:rotate(360deg)}}.wtload{--a:#e2e8f0;--b:#34d399;position:absolute;inset:0;z-index:5;display:flex;align-items:center;justify-content:center;visibility:hidden;opacity:0;pointer-events:none;transition:opacity .25s,visibility .25s}" +\n' +
    '  ".day .wtload{--a:#334155;--b:#059669}.wtload.on{visibility:visible;opacity:1}.wtload .box{position:relative;width:110px;height:110px}" +\n' +
    '  ".wtload svg{position:absolute;left:0;top:0;width:110px;height:110px;animation:wtspin 2.2s linear infinite}.wtload:not(.on) svg{animation-play-state:paused}" +\n' +
    '  ".wtload .s2{animation-duration:1.5s}.wtload .s3{animation-duration:1.8s;animation-direction:reverse}.wtload .ta{stroke:var(--a)}.wtload .tb{stroke:var(--b)}";')

# no global watcher, and the pause before a title reads the beat number
sub(replay, '    if (root.MutationObserver) new MutationObserver(sweep).observe(lesson, { childList: true, subtree: true, attributes: true, attributeFilter: ["class", "style"] });\n', "")
sub(pace, '    var now = host.shadowRoot.querySelectorAll(".lesson > .beat:not(.ahead)").length - 1;',
    '    var kids = host.shadowRoot.querySelectorAll(".lesson > .beat"), last = kids[kids.length - 1];\n    var now = last && last.dataset.i !== undefined ? Number(last.dataset.i) : kids.length - 1;')
