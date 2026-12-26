/* Wisdom Tower lecture player. Plays a .wtl lesson over the open note with window.WTVoice.
 * Format: docs/lecture/VIDEO_LECTURE_PLAN.md. "#@" lines are commands that older app versions ignore. */
(function () {
  if (window.wtLectureInit) return;
  var cues = [], at = 0, playing = false, token = 0, rate = 1, silent = false, timer = 0;
  var lit = null, spot = null, marks = [], looping = false;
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
    s.textContent = "@keyframes wtrun{to{stroke-dashoffset:-100}}@keyframes wtdraw{from{stroke-dashoffset:100}to{stroke-dashoffset:0}}" +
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

  function show(q) {
    unlight();
    var want = norm(q), all = document.querySelectorAll("#note p,#note li,#note h1,#note h2,#note h3,#note h4,#note tr,#note blockquote,#note div");
    for (var i = 0; i < all.length; i++) {
      var t = norm(all[i].textContent);
      if (want && t.indexOf(want) >= 0 && (!lit || t.length < norm(lit.textContent).length)) lit = all[i];
    }
    if (!lit) return;
    spot = el("div", "position:fixed;z-index:15;pointer-events:none;border-radius:12px;box-shadow:0 0 0 200vmax rgba(2,6,16,.55),0 0 18px 3px rgba(34,211,238,.45)");
    spot.innerHTML = '<svg width="100%" height="100%" style="overflow:visible"><rect width="100%" height="100%" rx="12" fill="none" stroke="rgba(34,211,238,.3)" stroke-width="2"/>' +
      '<rect width="100%" height="100%" rx="12" fill="none" stroke="#a5f3fc" stroke-width="3" stroke-linecap="round" pathLength="100" stroke-dasharray="22 78" style="animation:wtrun 3s linear infinite"/></svg>';
    document.body.appendChild(spot);
    lit.style.scrollMarginTop = "70px";
    lit.scrollIntoView({ behavior: "smooth", block: "start" });
    loop();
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
    if (!range) return;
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
  function clearBoard() { board.innerHTML = ""; board.style.display = "none"; }
  function add(node) {
    board.style.display = "block";
    board.appendChild(node);
    board.scrollTop = board.scrollHeight;
  }
  function write(text, title) {
    var row = el("div", "padding:3px 6px");
    row.appendChild(el("span", "display:inline-block;position:relative;animation:wtwrite " + Math.min(2, .4 + text.length * .05) + "s linear;" +
      (title ? "font:700 14px Roboto,sans-serif;color:#67e8f9" : "font:italic 19px serif;color:#f8fafc"), text));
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
    clearTimeout(timer);
    if (window.WTVoice) window.WTVoice.stop();
  }
  function setPlaying(on) {
    playing = on;
    playBtn.textContent = on ? "Pause" : "Play";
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

  function build() {
    style();
    startBtn = button("\u25B6 Play lecture", function () { startBtn.style.display = "none"; bar.style.display = "block"; document.body.style.paddingBottom = "55vh"; silent = false; play(); }, true);
    startBtn.style.cssText += ";position:fixed;right:14px;bottom:16px;z-index:20";
    bar = el("div", "display:none;position:fixed;left:8px;right:8px;bottom:8px;z-index:20;padding:10px 12px;border-radius:18px;background:rgba(15,23,32,.97);border:1px solid rgba(56,189,248,.35);color:#e2e8f0;font:14px/1.45 Roboto,sans-serif");
    var track = el("div", "height:3px;border-radius:3px;background:rgba(255,255,255,.12);margin-bottom:6px");
    fill = el("div", "height:100%;width:0;border-radius:3px;background:#22d3ee;transition:width .4s");
    track.appendChild(fill);
    head = el("div", "font-weight:700;color:#67e8f9");
    board = el("div", "display:none;max-height:28vh;overflow:auto;margin-bottom:6px;border-radius:12px;background:#08111d;border:1px solid rgba(103,232,249,.18)");
    cap = el("div", "max-height:12vh;overflow:auto;margin-bottom:8px");
    choices = el("div", "display:flex;gap:6px;flex-wrap:wrap;margin-bottom:6px");
    var row = el("div", "display:flex;gap:6px;flex-wrap:wrap");
    var prev = button("\u21BA", back);
    playBtn = button("Pause", function () { if (playing) pause(); else play(); }, true);
    var speed = button("1x", function () { rate = rate >= 1.5 ? 0.75 : rate + 0.25; speed.textContent = rate + "x"; if (playing) run(); });
    var voice = button("Voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); });
    var close = button("Close", function () { pause(); at = 0; unlight(); clearBoard(); choices.innerHTML = ""; head.textContent = ""; document.body.style.paddingBottom = ""; bar.style.display = "none"; startBtn.style.display = ""; });
    [prev, playBtn, speed, voice, close].forEach(function (b) { row.appendChild(b); });
    [track, head, board, cap, choices, row].forEach(function (e) { bar.appendChild(e); });
    document.body.appendChild(startBtn); document.body.appendChild(bar);
    document.addEventListener("visibilitychange", function () { if (document.hidden && playing) pause(); });
  }

  window.wtLectureInit = function (src) {
    cues = parse(src);
    if (cues.length && !startBtn) build();
  };
})();
