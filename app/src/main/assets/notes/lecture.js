/* Wisdom Tower lecture player. Plays a .wtl lesson over the open note with window.WTVoice.
 * Format: docs/lecture/VIDEO_LECTURE_PLAN.md. "#@" lines are commands that older app versions ignore. */
(function () {
  if (window.wtLectureInit) return;
  var cues = [], at = 0, playing = false, token = 0, rate = 1, silent = false, timer = 0;
  var lit = null, spot = null, marks = [], looping = false;
  var anchor = null, stage, chips, row, track, timers = [], hideTimer = 0, batch = 0, boardAge = 0;
  var bar, cap, board, choices, playBtn, startBtn, fill, head;

  function el(tag, css, text) {
    var e = document.createElement(tag);
    e.style.cssText = css || "";
    if (text) e.textContent = text;
    return e;
  }
  function button(label, fn, main) {
    var b = el("button", "border:0;border-radius:12px;padding:10px 12px;font:600 14px Roboto,sans-serif;color:#fff;background:" + (main ? "#0e7490" : "rgba(255,255,255,.1)"), label);
    b.onclick = fn;
    return b;
  }
  function parse(src) {
    return String(src).split("\n").map(function (l) { return l.trim(); }).map(function (l) {
      var m = l.match(/^(?:#@(\w+)|@(show|draw|ask))(?:\s+(.*))?$/);
      if (m) return { kind: m[1] || m[2], text: m[3] || "" };
      return !l || l[0] === "#" ? null : { kind: "say", text: l };
    }).filter(Boolean);
  }
  function norm(s) { return String(s).replace(/\s+/g, " ").toLowerCase(); }

  function style() {
    var s = el("style");
    s.textContent = "@keyframes wtin{0%{opacity:0;transform:translateY(14px) scale(.6)}70%{opacity:1;transform:scale(1.08)}100%{opacity:1;transform:none}}" +
      "@keyframes wtbreathe{50%{background-color:rgba(34,211,238,.14)}}@keyframes wtfloat{50%{transform:translateY(-7px) rotate(6deg)}}" +
      "@keyframes wtdraw{from{stroke-dashoffset:100}to{stroke-dashoffset:0}}" +
      "@keyframes wtwrite{from{-webkit-clip-path:inset(0 100% 0 0);clip-path:inset(0 100% 0 0)}to{-webkit-clip-path:inset(0 -8% 0 0);clip-path:inset(0 -8% 0 0)}}" +
      "@keyframes wtsweep{from{transform:scaleX(0)}to{transform:scaleX(1)}}";
    document.head.appendChild(s);
  }

  /* ---- spotlight and marks: drawn on top of the note, the note itself is never changed ---- */
  function place(e, r, pad) {
    e.style.left = r.left - pad + "px";
    e.style.top = r.top - pad + "px";
    e.style.width = r.width + pad * 2 + "px";
    e.style.height = r.height + pad * 2 + "px";
  }
  function follow() {
    if (!lit && !marks.length) { looping = false; return; }
    if (lit && spot) place(spot, lit.getBoundingClientRect(), 6);
    marks.forEach(function (m) {
      var rects = m.range.getClientRects();
      if (m.ring) { place(m.els[0], m.range.getBoundingClientRect(), 7); return; }
      for (var i = 0; i < m.els.length; i++) if (rects[i]) place(m.els[i], rects[i], 1);
    });
    requestAnimationFrame(follow);
  }
  function loop() { if (!looping) { looping = true; requestAnimationFrame(follow); } }
  function unmark() {
    marks.forEach(function (m) { m.els.forEach(function (e) { e.remove(); }); });
    marks = [];
  }
  function unlight() {
    unmark();
    if (spot) spot.remove();
    spot = lit = null;
  }

  var BLOCKS = "#note p,#note li,#note h1,#note h2,#note h3,#note h4,#note tr,#note blockquote";
  /* a calm highlight: light tint and a side bar, the rest only slightly dimmed */
  function focus(e) {
    if (!e) return;
    if (!spot) {
      spot = el("div", "position:fixed;z-index:15;pointer-events:none;border-radius:10px;border-left:4px solid #22d3ee;background-color:rgba(34,211,238,.06);" +
        "box-shadow:0 0 0 200vmax rgba(2,6,16,.3);animation:wtbreathe 2.4s ease-in-out infinite;transition:opacity .5s");
      document.body.appendChild(spot);
    }
    spot.style.opacity = "1";
    if (lit === e) return;
    lit = e;
    var r = e.getBoundingClientRect();
    if (r.top < 60 || r.bottom > window.innerHeight * 0.45) {
      e.style.scrollMarginTop = "80px";
      e.scrollIntoView({ behavior: "smooth", block: "start" });
    }
    loop();
  }
  function show(q) {
    unlight();
    var want = norm(q), all = document.querySelectorAll(BLOCKS + ",#note div"), best = null;
    for (var i = 0; i < all.length; i++) {
      var t = norm(all[i].textContent);
      if (want && t.indexOf(want) >= 0 && (!best || t.length < norm(best.textContent).length)) best = all[i];
    }
    anchor = best;
    focus(best);
  }

  /* ---- follow the voice: mark each thing as it is said, and let old marks go ---- */
  var SKIP = " this that with from have they them then than what when will your into over only also about there their which these those just like called here well very some more most much many make makes made gives give does ";
  var EMOJI = [[/amplif/, "\ud83d\udce2"], [/gain/, "\ud83d\udcc8"], [/input/, "\ud83d\udce5"], [/output/, "\ud83d\udce4"], [/voltage|volt/, "\u26a1"], [/current|amp/, "\ud83d\udd0c"],
    [/resist/, "\ud83d\udea7"], [/capacit/, "\ud83d\udd0b"], [/transistor|chip|silicon/, "\ud83d\udd32"], [/frequen|hertz|wave|sine/, "\ud83c\udf0a"], [/feedback|loop/, "\ud83d\udd01"],
    [/noise/, "\ud83d\udd0a"], [/temperature|warm|drift/, "\ud83c\udf21\ufe0f"], [/speed|slew|fast/, "\ud83c\udfce\ufe0f"], [/offset|error/, "\ud83c\udfaf"], [/supply|power/, "\ud83d\udd0b"],
    [/ground|zero/, "0\ufe0f\u20e3"], [/saturat|limit|clip/, "\u26d4"], [/ideal|perfect|infinite/, "\u2728"], [/sum|adds|plus/, "\u2795"], [/subtract|difference|minus/, "\u2796"],
    [/integra/, "\ud83e\udea3"], [/differentiat|spike/, "\ud83d\udccc"], [/sensor/, "\ud83c\udf9b\ufe0f"], [/audio|micro|mixer/, "\ud83c\udfa4"], [/example|numbers|calculat/, "\ud83e\uddee"],
    [/remember|careful|mind/, "\ud83e\udde0"], [/pin/, "\ud83d\udccd"], [/stage/, "\ud83e\ude9c"]];
  function stopTimers() { timers.forEach(clearTimeout); timers = []; }
  function float(e, x, y) {
    var d = el("div", "position:fixed;z-index:24;pointer-events:none;font-size:34px;left:" + x + "px;top:" + y + "px;animation:wtin .5s ease-out,wtfloat 1.1s ease-in-out .5s infinite;transition:opacity .4s", e);
    document.body.appendChild(d);
    setTimeout(function () { d.style.opacity = "0"; setTimeout(function () { d.remove(); }, 400); }, 2200);
  }
  function near(range, text) {
    for (var i = 0; i < EMOJI.length; i++) if (EMOJI[i][0].test(text)) {
      var r = range ? range.getBoundingClientRect() : { right: window.innerWidth - 60, top: window.innerHeight * 0.3 };
      return float(EMOJI[i][1], Math.max(8, Math.min(window.innerWidth - 48, r.right - 4)), r.top - 34 < 60 ? (r.bottom || r.top) + 2 : r.top - 34);
    }
  }
  function hits(text) {
    var all = [].slice.call(document.querySelectorAll(BLOCKS)), from = Math.max(0, all.indexOf(anchor)), scope = all.slice(from, from + 8);
    var here = Math.max(0, scope.indexOf(lit)), seen = {}, out = [], m, re = /[A-Za-z]{4,}/g;
    while ((m = re.exec(text))) {
      var w = m[0].toLowerCase();
      if (seen[w] || SKIP.indexOf(" " + w + " ") >= 0) continue;
      seen[w] = 1;
      for (var k = 0; k < scope.length; k++) {
        var i = (here + k) % scope.length, range = find(scope[i], w);
        if (!range) continue;
        here = i;
        out.push({ at: m.index / text.length, block: scope[i], range: range, word: m[0] });
        break;
      }
    }
    return out;
  }
  function narrate(text) {
    stopTimers();
    chips.innerHTML = "";
    var list = hits(text), length = text.split(" ").length * 370 / rate, last = -1000, n = 0, emoji = false;
    if (spot && !list.length) spot.style.opacity = ".35";
    list.forEach(function (h) {
      var when = Math.max(h.at * length, last + 900);
      if (n >= 6 || when > length) return;
      last = when;
      n++;
      timers.push(setTimeout(function () {
        focus(h.block);
        while (marks.length > 1) marks.shift().els.forEach(function (e) { e.remove(); });
        highlight(h.range, false);
        if (board.style.display === "none") {
          var c = el("span", "padding:5px 11px;border-radius:20px;font:700 14px Roboto,sans-serif;color:#06121f;animation:wtin .45s ease-out;background:" + ["#67e8f9", "#fde047", "#f9a8d4", "#86efac"][chips.children.length % 4], h.word);
          chips.appendChild(c);
        }
        if (!emoji) { emoji = true; near(h.range, h.word.toLowerCase()); }
      }, when));
    });
    if (!list.length) timers.push(setTimeout(function () { near(null, text.toLowerCase()); }, 700));
  }

  function find(root, q) {
    var walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT), text = "", map = [], n;
    while ((n = walk.nextNode())) {
      for (var i = 0; i < n.data.length; i++) {
        var ch = /\s/.test(n.data[i]) ? " " : n.data[i].toLowerCase();
        if (ch === " " && text.slice(-1) === " ") continue;
        text += ch;
        map.push([n, i]);
      }
    }
    var want = norm(q), p = want ? text.indexOf(want) : -1;
    if (p < 0) return null;
    var r = document.createRange(), end = map[p + want.length - 1];
    r.setStart(map[p][0], map[p][1]);
    r.setEnd(end[0], end[1] + 1);
    return r;
  }
  function mark(q, ring) {
    var range = (lit && find(lit, q)) || find(document.getElementById("note"), q);
    if (range) highlight(range, ring);
  }
  function highlight(range, ring) {
    var els = [], n = ring ? 1 : range.getClientRects().length;
    for (var i = 0; i < n; i++) {
      var e = el("div", "position:fixed;z-index:16;pointer-events:none;" + (ring ? "" : "background:rgba(250,204,21,.35);border-radius:4px;transform-origin:left;animation:wtsweep .8s ease-out"));
      if (ring) e.innerHTML = ringSvg();
      document.body.appendChild(e);
      els.push(e);
    }
    marks.push({ range: range, els: els, ring: ring });
    loop();
  }
  function ringSvg() {
    return '<svg width="100%" height="100%" style="overflow:visible"><ellipse cx="50%" cy="50%" rx="52%" ry="60%" fill="none" stroke="#fbbf24" stroke-width="2.5" pathLength="100" stroke-dasharray="100" style="animation:wtdraw .9s ease-out"/></svg>';
  }

  /* ---- smart board ---- */
  function clearBoard() { board.innerHTML = ""; board.style.display = "none"; batch = 0; boardAge = 0; }
  function add(node) {
    board.style.display = "block";
    boardAge = 0;
    chips.innerHTML = "";
    board.appendChild(node);
    board.scrollTop = board.scrollHeight;
  }
  function write(text, title) {
    var bullet = text.charAt(0) === "\u2022", delay = batch++ * 0.9;
    var row = el("div", "padding:3px 10px");
    row.appendChild(el("span", "display:inline-block;position:relative;animation:wtwrite " + Math.min(1.2, .3 + text.length * .025) + "s linear " + delay + "s both;" +
      (title ? "font:700 16px Roboto,sans-serif;color:#67e8f9" : bullet ? "font:600 15px Roboto,sans-serif;color:#fde68a" : "font:italic 20px serif;color:#f8fafc"), text));
    add(row);
  }
  function onBoard(q, strike) {
    var spans = board.querySelectorAll("span");
    for (var i = spans.length - 1; i >= 0; i--) {
      var t = spans[i].textContent, p = t.indexOf(q);
      if (p < 0) continue;
      var part = el("span", "position:relative;display:inline-block" + (strike ? ";text-decoration:line-through;text-decoration-color:#f87171" : ""), q);
      if (!strike) {
        var o = el("span", "position:absolute;left:-6px;right:-6px;top:-1px;bottom:-1px");
        o.innerHTML = ringSvg();
        part.appendChild(o);
      }
      spans[i].textContent = "";
      spans[i].style.animation = "none";
      spans[i].append(t.slice(0, p), part, t.slice(p + q.length));
      return;
    }
  }

  /* ---- drawings made by code, so they work offline ---- */
  function path(d, color, extra) {
    return '<path d="' + d + '" fill="none" stroke="' + (color || "#e2e8f0") + '" stroke-width="2" pathLength="100" stroke-dasharray="100" style="animation:wtdraw 1.4s ease-out" ' + (extra || "") + '/>';
  }
  function label(x, y, t, color) { return '<text x="' + x + '" y="' + y + '" fill="' + (color || "#94a3b8") + '" font-size="11">' + t + '</text>'; }
  function svg(body) { return '<svg viewBox="0 0 300 130" width="100%" style="max-height:24vh">' + body + '</svg>'; }
  function part(x, y, name, cap) {
    var shape = cap ? path("M" + x + " " + y + "h13M" + (x + 13) + " " + (y - 8) + "v16M" + (x + 21) + " " + (y - 8) + "v16M" + (x + 21) + " " + y + "h13")
      : path("M" + x + " " + y + "l4 0 3-6 6 12 6-12 6 12 3-6 6 0");
    return shape + label(x + 10, y - 10, name, "#67e8f9");
  }
  function ground(x, y) { return path("M" + x + " " + y + "v8M" + (x - 8) + " " + (y + 8) + "h16M" + (x - 4) + " " + (y + 12) + "h8"); }
  function circuit(type) {
    var s = path("M150 30L210 65L150 100Z", "#a5f3fc") + label(155, 52, "\u2212", "#fff") + label(155, 86, "+", "#fff") + path("M210 65H265") + label(266, 69, "Vo", "#fff");
    var feedback = function (name, cap) { return path("M120 48V16H155") + part(155, 16, name, cap) + path("M189 16H240V65"); };
    if (type === "follower") s += path("M40 82H150M150 48H120V16H240V65") + label(20, 86, "Vin", "#fff");
    else if (type === "noninverting") s += path("M40 82H150M120 48H150") + label(20, 86, "Vin", "#fff") + feedback("RF") + part(70, 48, "R1") + path("M104 48H120") + path("M70 48H55") + ground(55, 48);
    else {
      s += path("M120 48H150");
      if (type === "summer") {
        [["V1", 24], ["V2", 48], ["V3", 72]].forEach(function (v) { s += label(20, v[1] + 4, v[0], "#fff") + path("M40 " + v[1] + "H60") + part(60, v[1], "R") + path("M94 " + v[1] + "L120 48"); });
        s += feedback("RF");
      } else {
        s += label(20, 52, type === "subtractor" ? "Va" : "Vin", "#fff") + path("M40 48H70") + part(70, 48, type === "differentiator" ? "C" : type === "subtractor" ? "R1" : "R", type === "differentiator") + path("M104 48H120") +
          feedback(type === "integrator" ? "C" : type === "differentiator" ? "R" : "RF", type === "integrator");
      }
      if (type === "subtractor") s += label(20, 86, "Vb", "#fff") + path("M40 82H70") + part(70, 82, "R2") + path("M104 82H150M130 82V92") + part(96, 104, "R3") + path("M130 92V104M96 104H85") + ground(85, 104);
      else s += path("M150 82H130V98") + ground(130, 98);
    }
    return svg(s);
  }
  function curve(type) {
    var i, a = "", b = "";
    if (type === "transfer") return svg(path("M20 65H280M150 10V120", "#475569") + path("M20 108H142L158 22H280", "#22d3ee") + label(200, 18, "+Vsat") + label(30, 122, "\u2212Vsat") + label(262, 78, "Vd") + label(156, 14, "Vo"));
    if (type === "bode") return svg(path("M40 10V110H285", "#475569") + path("M40 25H90L250 110", "#22d3ee") + label(4, 28, "10\u2075") + label(22, 112, "1") + label(78, 124, "10 Hz") + label(232, 124, "1 MHz") + label(170, 55, "\u221220 dB/decade"));
    for (i = 0; i <= 240; i += 4) a += (i ? "L" : "M") + (30 + i) + " " + (65 - 45 * Math.sin(i / 120 * Math.PI * 2));
    if (type === "slew") return svg(path(a, "#64748b") + path("M30 65L60 35L120 95L180 35L240 95L270 65", "#f87171") + label(30, 14, "wanted sine") + label(170, 14, "slew limited", "#f87171"));
    a = "M30 45H90V15H150V45H210V15H270V45";
    b = type === "spikes" ? "M30 95H89V72L97 95H149V118L157 95H209V72L217 95H269V118L272 110" : "M30 110L90 75L150 110L210 75L270 110";
    return svg(path(a, "#94a3b8") + path(b, "#22d3ee") + label(2, 34, "in") + label(2, 98, "out"));
  }
  function clipping(spec) {
    var v = { supply: 12, rest: 6, peak: 3 };
    spec.replace(/(\w+)=([\d.]+)/g, function (m, k, n) { v[k] = Number(n); });
    function y(x) { return 115 - (x / (v.supply || 1)) * 95; }
    var real = "", wanted = "";
    for (var i = 0; i <= 120; i++) {
      var w = v.rest + v.peak * Math.sin(i / 120 * Math.PI * 4), px = 10 + i * 2.2;
      wanted += (i ? "L" : "M") + px + " " + y(w);
      real += (i ? "L" : "M") + px + " " + y(Math.max(0, Math.min(v.supply, w)));
    }
    return svg(path(wanted, "#64748b") + path(real, "#22d3ee") + label(276, y(v.supply) + 4, v.supply + " V", "#f87171") + label(276, y(0), "0 V"));
  }
  function draw(spec) {
    var type = spec.split(" ")[0], rest = spec.slice(type.length).trim(), d = el("div");
    if (type === "formula") return write(rest);
    if (type === "steps") return rest.split("|").forEach(function (s, i) { write((i + 1) + ". " + s.trim()); });
    if (type === "clipping") d.innerHTML = clipping(rest);
    else if (type === "circuit") d.innerHTML = circuit(rest);
    else if (/^(transfer|bode|slew|triangle|spikes)$/.test(type)) d.innerHTML = curve(type);
    else return;
    add(d);
  }

  /* ---- playing ---- */
  function visual(c) {
    var k = c.kind, t = c.text;
    if (k === "show") { clearBoard(); show(t); }
    else if (k === "mark" || k === "ring") mark(t, k === "ring");
    else if (k === "section") head.textContent = t;
    else if (k === "title") { clearBoard(); write(t, true); }
    else if (k === "write") write(t);
    else if (k === "circle" || k === "strike") onBoard(t, k === "strike");
    else if (k === "clear") clearBoard();
    else if (k === "draw") draw(t);
  }
  function halt() {
    token++;
    stopTimers();
    clearTimeout(timer);
    if (window.WTVoice) window.WTVoice.stop();
  }
  function setPlaying(on) {
    playing = on;
    playBtn.textContent = on ? "Pause" : "Play";
    wake();
    if (window.WTVoice) window.WTVoice.keepAwake(on);
  }
  function pause() { halt(); setPlaying(false); }
  function play() { choices.innerHTML = ""; setPlaying(true); run(); }

  function run() {
    halt();
    while (at < cues.length && cues[at].kind !== "say" && cues[at].kind !== "ask") visual(cues[at++]);
    fill.style.width = (100 * at / cues.length) + "%";
    if (at >= cues.length) { at = 0; unlight(); cap.textContent = "End of lecture"; setPlaying(false); return; }
    var c = cues[at], mine = "w" + (++token);
    cap.textContent = c.text;
    if (boardAge++ >= 3) clearBoard();
    batch = 0;
    lift();
    narrate(c.text);
    window.wtVoiceDone = function (id, ok) {
      if (id !== mine || !playing) return;
      if (!ok) { silent = true; run(); return; }
      next(c);
    };
    if (silent || !window.WTVoice) {
      cap.textContent = "(No voice on this phone) " + c.text;
      timer = setTimeout(function () { next(c); }, 1200 + c.text.split(" ").length * 380 / rate);
    } else window.WTVoice.speak(mine, c.text, rate);
  }
  function next(c) {
    at++;
    if (c.kind !== "ask") return run();
    pause();
    cap.textContent = "Your turn: " + c.text;
    while (cues[at] && cues[at].kind === "choice") cues[at++].text.split("|").forEach(function (o) {
      var right = o.trim()[0] === "*";
      var b = button(o.trim().replace(/^\*/, ""), function () {
        b.style.background = right ? "#15803d" : "#b91c1c";
        if (right) cap.textContent = "Correct. Press Play to continue.";
      });
      choices.appendChild(b);
    });
  }
  /* go back one spoken line and rebuild the screen as it was then */
  function back() {
    var i = at - 1;
    while (i > 0 && cues[i].kind !== "say") i--;
    var target = Math.max(0, i), from = target;
    while (from > 0 && cues[from].kind !== "show") from--;
    halt();
    unlight();
    clearBoard();
    choices.innerHTML = "";
    for (var j = from; j < target; j++) if (cues[j].kind !== "say" && cues[j].kind !== "ask") visual(cues[j]);
    at = target;
    setPlaying(true);
    run();
  }

  /* the board and drawings float just above the player */
  function lift() { stage.style.bottom = (bar.offsetHeight + 14) + "px"; }
  /* controls fade out after 5 seconds of playing and come back on a tap */
  function hide() {
    [track, head, row].forEach(function (e) { e.style.opacity = "0"; });
    hideTimer = setTimeout(function () {
      [track, head, row].forEach(function (e) { e.style.display = "none"; });
      bar.style.background = "rgba(15,23,32,.78)";
      lift();
    }, 450);
  }
  function wake() {
    clearTimeout(hideTimer);
    if (!row) return;
    track.style.display = head.style.display = "block";
    row.style.display = "flex";
    [track, head, row].forEach(function (e) { e.style.opacity = "1"; });
    bar.style.background = "rgba(15,23,32,.97)";
    lift();
    if (playing) hideTimer = setTimeout(hide, 5000);
  }

  function build() {
    style();
    startBtn = button("\u25B6 Play lecture", function () { startBtn.style.display = "none"; bar.style.display = "block"; stage.style.display = "block"; document.body.style.paddingBottom = "55vh"; silent = false; play(); }, true);
    startBtn.style.cssText += ";position:fixed;right:14px;bottom:16px;z-index:20";
    bar = el("div", "display:none;position:fixed;left:8px;right:8px;bottom:8px;z-index:20;padding:10px 12px;border-radius:18px;background:rgba(15,23,32,.97);border:1px solid rgba(56,189,248,.35);color:#e2e8f0;font:14px/1.45 Roboto,sans-serif");
    track = el("div", "transition:opacity .4s;height:3px;border-radius:3px;background:rgba(255,255,255,.12);margin-bottom:6px");
    fill = el("div", "height:100%;width:0;border-radius:3px;background:#22d3ee;transition:width .4s");
    track.appendChild(fill);
    head = el("div", "transition:opacity .4s;font-weight:700;color:#67e8f9");
    board = el("div", "display:none;max-height:26vh;overflow:hidden;padding:6px 0;margin-bottom:6px;border-radius:14px;background:rgba(6,14,28,.93);border:1px solid rgba(103,232,249,.3);animation:wtin .35s ease-out");
    stage = window.wtStage = el("div", "position:fixed;left:10px;right:10px;bottom:150px;z-index:19;pointer-events:none;transition:bottom .3s");
    chips = el("div", "display:flex;gap:6px;flex-wrap:wrap;justify-content:center;margin-bottom:6px");
    stage.appendChild(chips);
    stage.appendChild(board);
    cap = el("div", "max-height:12vh;overflow:auto;margin-bottom:8px");
    choices = el("div", "display:flex;gap:6px;flex-wrap:wrap;margin-bottom:6px");
    row = el("div", "display:flex;gap:6px;flex-wrap:wrap;transition:opacity .4s");
    var prev = button("\u21BA", back);
    playBtn = button("Pause", function () { if (playing) pause(); else play(); }, true);
    var speed = button("1x", function () { rate = rate >= 1.5 ? 0.75 : rate + 0.25; speed.textContent = rate + "x"; if (playing) run(); });
    var voice = button("Voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); });
    var close = button("Close", function () { pause(); at = 0; unlight(); clearBoard(); chips.innerHTML = ""; stage.style.display = "none"; choices.innerHTML = ""; head.textContent = ""; document.body.style.paddingBottom = ""; bar.style.display = "none"; startBtn.style.display = ""; });
    [prev, playBtn, speed, voice, close].forEach(function (b) { row.appendChild(b); });
    [track, head, cap, choices, row].forEach(function (e) { bar.appendChild(e); });
    document.body.appendChild(startBtn); document.body.appendChild(stage); document.body.appendChild(bar);
    document.addEventListener("click", wake);
    document.addEventListener("visibilitychange", function () { if (document.hidden && playing) pause(); });
  }

  window.wtLectureInit = function (src) {
    cues = parse(src);
    if (cues.length && !startBtn) build();
  };
})();

/* Colour illustrations for the lecture player, drawn by code so they work offline.
 * A lesson line "#@art name" shows that scene from the next spoken line until the next @show.
 * It follows the player's caption, so lecture.js itself needs no change. */
(function () {
  if (window.wtArtReady || !window.wtLectureInit) return;
  window.wtArtReady = true;

  var CY = "#22d3ee", YE = "#facc15", PK = "#f472b6", GR = "#4ade80", RD = "#f87171", PU = "#a78bfa", WH = "#f8fafc";

  function rect(x, y, w, h, fill, extra) { return '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h + '" rx="6" fill="' + fill + '" ' + (extra || "") + '/>'; }
  function dot(x, y, r, fill, extra) { return '<circle cx="' + x + '" cy="' + y + '" r="' + r + '" fill="' + fill + '">' + (extra || "") + '</circle>'; }
  function line(d, c, w, extra) { return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 3) + '" stroke-linecap="round" ' + (extra || "") + '/>'; }
  function text(x, y, t, c, size) { return '<text x="' + x + '" y="' + y + '" text-anchor="middle" font-family="sans-serif" font-weight="700" font-size="' + (size || 12) + '" fill="' + (c || WH) + '">' + t + '</text>'; }
  function anim(attr, values, dur) { return '<animate attributeName="' + attr + '" values="' + values + '" dur="' + dur + 's" repeatCount="indefinite"/>'; }
  function turn(values, dur, body) { return '<g>' + body + '<animateTransform attributeName="transform" type="rotate" values="' + values + '" dur="' + dur + 's" repeatCount="indefinite"/></g>'; }
  function run(d, c, dur, begin) { return '<circle r="5" fill="' + c + '"><animateMotion path="' + d + '" dur="' + dur + 's" begin="' + (begin || 0) + 's" repeatCount="indefinite"/></circle>'; }
  function wave(x, y, a, n, step) {
    var d = "M" + x + " " + y;
    for (var i = 0; i < n; i++) d += "q" + step / 2 + " " + (i % 2 ? a : -a) * 2 + " " + step + " 0";
    return d;
  }
  var flow = 'stroke-dasharray="8 6"';
  function flowing(d, c, w) { return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 3) + '" ' + flow + '>' + anim("stroke-dashoffset", "28;0", 1) + '</path>'; }
  function triangle(x) { return '<path d="M' + x + ' 30L' + (x + 80) + ' 75L' + x + ' 120Z" fill="#155e75" stroke="' + CY + '" stroke-width="3"/>'; }

  var scenes = {
    /* small signal in, big signal out */
    amp: function () {
      return flowing(wave(10, 75, 7, 6, 15), YE) + triangle(105) + flowing(wave(190, 75, 36, 4, 26), PK, 4) +
        text(55, 110, "tiny input", YE) + text(245, 135, "big output", PK) + text(132, 80, "op amp");
    },
    /* two equal weights: nothing moves. Unequal: it tips */
    balance: function () {
      var beam = line("M70 55H230", WH, 5) + line("M70 55V80M230 55V80", PU, 2) + rect(48, 80, 44, 26, CY) + rect(208, 80, 44, 26, PK) + text(70, 98, "V1", "#000") + text(230, 98, "V2", "#000");
      return '<path d="M150 55L130 125H170Z" fill="#475569"/>' + turn("0 150 55;0 150 55;-12 150 55;0 150 55;12 150 55;0 150 55", 8, beam) + text(150, 20, "only the DIFFERENCE moves the output", YE);
    },
    stages: function () {
      var names = ["Input", "Middle", "Shift", "Output"], c = [CY, PU, YE, GR], s = line("M10 75H290", "#475569");
      names.forEach(function (n, i) { s += rect(18 + i * 70, 52, 56, 46, c[i]) + text(46 + i * 70, 80, n, "#000"); });
      return s + run("M10 75H290", WH, 3) + run("M10 75H290", WH, 3, 1.5) + text(150, 25, "the signal passes four stages");
    },
    /* DC level climbing like stairs */
    stairs: function () {
      var s = line("M20 125H75V100H145V75H215V50H285", YE, 4);
      return s + run("M25 119H75V94H145V69H215V44H280", PK, 4) + text(46, 142, "stage 1") + text(110, 118, "stage 2") + text(180, 93, "stage 3") + text(90, 30, "DC level creeps up", PK);
    },
    /* friend's voice kept, market noise removed */
    market: function () {
      var noise = "";
      [[30, 30], [70, 120], [110, 25], [45, 95], [100, 115], [20, 60]].forEach(function (p, i) { noise += dot(p[0], p[1], 5, RD, anim("opacity", "1;.2;1", .6 + i * .15)); });
      return noise + flowing(wave(30, 72, 12, 6, 16), GR, 4) + rect(132, 45, 50, 55, PU) + text(157, 77, "CMRR") + flowing(wave(188, 72, 26, 6, 16), GR, 5) +
        text(65, 145, "voice + noise", RD) + text(235, 145, "voice only", GR);
    },
    /* negative feedback: drifting and correcting, like a bicycle */
    bicycle: function () {
      var wheel = function (x) { return '<circle cx="' + x + '" cy="105" r="24" fill="none" stroke="' + WH + '" stroke-width="3"/>' + turn("0 " + x + " 105;360 " + x + " 105", 1.2, line("M" + (x - 22) + " 105h44M" + x + " 83v44", "#64748b", 2)); };
      var bike = wheel(115) + wheel(195) + line("M115 105L140 75H180L195 105M140 75L155 105H115M180 75L155 105M180 75L175 60H190", CY, 4) + line("M140 75L150 42L175 62", PK, 5) + dot(153, 30, 10, YE);
      return turn("0 155 130;7 155 130;0 155 130;-7 155 130;0 155 130", 3, bike) + line("M20 131H290", "#475569") + text(75, 30, "drift", RD) + text(245, 30, "correct", GR);
    },
    loop: function () {
      var path = "M20 55H250V125H85V75";
      return flowing(path, "#64748b") + triangle(85).replace("30L", "20L").replace("75L", "55L").replace("120Z", "90Z") + rect(145, 108, 50, 34, YE) + text(170, 130, "β", "#000", 16) +
        run("M20 55H250", GR, 2) + run("M250 55V125H85V75", PK, 2.5) + text(40, 40, "input", GR) + text(268, 45, "output", CY) + text(235, 145, "feedback", PK);
    },
    /* output hits the supply rails */
    rails: function () {
      var d = "M15 75Q45 -5 75 30H105Q135 140 165 120H195Q225 -5 255 30H285";
      return line("M10 30H290M10 120H290", RD, 2, flow) + line(d, CY, 4) + run(d, YE, 4) + text(150, 20, "+Vsat: cannot go higher", RD) + text(150, 140, "−Vsat: cannot go lower", RD);
    },
    ideal: function () {
      return triangle(110) + text(140, 85, "∞", YE, 40) + text(55, 50, "Rin = ∞", GR, 14) + text(55, 110, "I in = 0", GR, 14) + text(245, 50, "Ro = 0", PK, 14) + text(245, 110, "any speed", PK, 14) +
        flowing("M15 75H110", CY) + flowing("M190 75H285", CY);
    },
    /* summer as an audio mixer */
    mixer: function () {
      var s = "", c = [CY, PK, YE];
      c.forEach(function (col, i) {
        var y = 35 + i * 40;
        s += rect(15, y - 12, 34, 24, col) + text(32, y + 4, "V" + (i + 1), "#000") + flowing("M49 " + y + "C110 " + y + " 120 75 175 75", col) + run("M49 " + y + "C110 " + y + " 120 75 175 75", col, 1.6 + i * .3);
      });
      return s + dot(185, 75, 16, GR) + text(185, 81, "+", "#000", 20) + flowing(wave(203, 75, 24, 4, 20), GR, 4) + text(245, 130, "one mixed output", GR);
    },
    /* integrator as a filling tank */
    tank: function () {
      var water = '<rect x="111" width="78" fill="' + CY + '" opacity=".8">' + anim("y", "128;38;128", 7) + anim("height", "2;92;2", 7) + '</rect>';
      return water + line("M108 32V132H192V32", WH, 4) + flowing("M40 20H130V40", YE, 6) + text(55, 40, "current in", YE) + text(245, 70, "stored", CY) + text(245, 87, "charge =", CY) + text(245, 104, "output", CY);
    },
    /* differentiator: only changes make a spike */
    edges: function () {
      var a = "M15 55H60V20H130V55H200V20H285", b = "M15 110H59L62 138L68 110H129L132 82L138 110H199L202 138L208 110H285";
      return line(a, PU) + line(b, PK) + run(a, WH, 4) + run(b, YE, 4) + text(262, 42, "input", PU) + text(262, 100, "output", PK);
    }
  };

  var lines = {}, pops = {}, panel = null, popped = "";
  function read(src) {
    var art = "", emoji = "";
    lines = {};
    pops = {};
    String(src).split("\n").forEach(function (raw) {
      var l = raw.trim(), m = l.match(/^#@art\s+(\w+)/), e = l.match(/^#@emoji\s+(.+)/);
      if (m) art = m[1];
      else if (e) emoji = e[1];
      else if (/^@show\b/.test(l)) art = "";
      else if (l && l[0] !== "#" && l[0] !== "@") { lines[l] = art; if (emoji) pops[l] = emoji; emoji = ""; }
    });
  }
  /* a big emoji that floats up and fades, once per line */
  function pop(e) {
    var d = document.createElement("div");
    d.textContent = e;
    d.style.cssText = "position:fixed;left:0;right:0;top:40%;z-index:25;pointer-events:none;text-align:center;font-size:64px;opacity:0";
    document.body.appendChild(d);
    if (!d.animate) return d.remove();
    d.animate([
      { opacity: 0, transform: "translateY(40px) scale(.4)" },
      { opacity: 1, transform: "translateY(0) scale(1.15)", offset: .2 },
      { opacity: 1, transform: "translateY(-6px) scale(1)", offset: .75 },
      { opacity: 0, transform: "translateY(-60px) scale(.9)" }
    ], { duration: 2200, easing: "ease-out" }).onfinish = function () { d.remove(); };
  }
  var shown = "";
  function follow(el) {
    var said = el.textContent.replace(/^\(No voice on this phone\) /, "");
    var name = said === "End of lecture" ? "" : lines[said];
    if (name === undefined) return;
    if (said !== popped) {
      popped = said;
      if (said === "End of lecture") pop("\uD83C\uDF89");
      else if (pops[said]) pop(pops[said]);
    }
    if (!panel) {
      panel = document.createElement("div");
      panel.style.cssText = "display:none;height:19vh;margin-bottom:6px;animation:wtin .4s ease-out;border-radius:12px;background:linear-gradient(160deg,#0b1b33,#1e1038);border:1px solid rgba(167,139,250,.35)";
      window.wtStage.insertBefore(panel, window.wtStage.firstChild);
    }
    if (name === shown) return;
    shown = name;
    panel.style.display = scenes[name] ? "block" : "none";
    panel.innerHTML = scenes[name] ? '<svg viewBox="0 0 300 150" width="100%" height="100%">' + scenes[name]() + '</svg>' : "";
  }

  var init = window.wtLectureInit;
  window.wtLectureInit = function (src) {
    read(src);
    init(src);
    new MutationObserver(function (changes) {
      changes.forEach(function (c) {
        if (c.target.nodeType === 1 && c.type === "childList" && lines[c.target.textContent.replace(/^\(No voice on this phone\) /, "")] !== undefined) follow(c.target);
        else if (c.target.nodeType === 1 && c.target.textContent === "End of lecture") follow(c.target);
      });
    }).observe(document.body, { childList: true, subtree: true });
  };
  window.wtArtScenes = scenes;
})();
