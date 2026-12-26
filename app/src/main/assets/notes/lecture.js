/* Wisdom Tower lecture player. Plays a .wtl lesson over the open note with window.WTVoice.
 * Commands: docs/PLAN_2026-12-26_LECTURE_V2.md, plus "#@tex <LaTeX>". "#@" lines are commands that older app versions ignore.
 * Screen: the board holds the lower half all lecture and does the teaching (bullets, maths, drawings). The note above
 * only shows where we are (glowing box). Big emojis fly over the note. Nothing dims the screen. No captions.
 * Speed rule for weak phones: no per-frame loop; animate only transform/opacity. */
(function () {
  if (window.wtLectureInit) return;
  var cues = [], at = 0, playing = false, token = 0, rate = 1, silent = false, timer = 0, hideTimer = 0;
  var bar, status, board, notes, boardHead, choices, playBtn, startBtn, fill, track, row;
  var lit = null, boxes = [], pending = [], typing = [], typer = 0, audio = null, sfx = true, noise = null;
  var quiet = 1, face = null, count = 0;
  var scenes = window.wtArtScenes = {};
  var INK = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac", "#c4b5fd", "#fdba74"];
  var NOTE_FONT = "font-family:var(--wt-content-font-family,'WT Tinos',serif);font-style:var(--wt-content-font-style,italic);";

  function el(tag, css, text) {
    var e = document.createElement(tag);
    e.style.cssText = css || "";
    if (text) e.textContent = text;
    return e;
  }
  function button(label, fn, main) {
    var b = el("button", "border:0;border-radius:12px;padding:8px 9px;font:600 13px Roboto,sans-serif;color:#fff;background:" + (main ? "#6d28d9" : "rgba(255,255,255,.1)"), label);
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
  function norm(s) { return String(s).replace(/\s+/g, " ").trim().toLowerCase(); }
  function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;"); }

  function style() {
    var s = el("style");
    s.textContent = "@keyframes wtin{from{opacity:0;transform:translateY(12px) scale(.9)}to{opacity:1;transform:none}}" +
      "@keyframes wtleft{from{opacity:0;transform:translateX(-60px)}to{opacity:1;transform:none}}" +
      "@keyframes wtright{from{opacity:0;transform:translateX(60px)}to{opacity:1;transform:none}}" +
      "@keyframes wtdraw{from{stroke-dashoffset:100}to{stroke-dashoffset:0}}" +
      "@keyframes wtgrow{from{transform:scaleX(0)}}@keyframes wtneedle{from{transform:rotate(-90deg)}}" +
      "@keyframes wtglow{50%{opacity:.55}}" +
      "@keyframes wte0{0%{opacity:0;transform:translateX(-45vw) rotate(-50deg) scale(.4)}18%{opacity:1;transform:translateX(12px) scale(1.2)}28%,78%{opacity:1;transform:none}100%{opacity:0;transform:translateY(-50px) scale(.8)}}" +
      "@keyframes wte1{0%{opacity:0;transform:translateX(45vw) rotate(50deg) scale(.4)}18%{opacity:1;transform:translateX(-12px) scale(1.2)}28%,78%{opacity:1;transform:none}100%{opacity:0;transform:translateY(-50px) scale(.8)}}" +
      "@keyframes wte2{0%{opacity:0;transform:translateY(-22vh) scale(.6)}18%{opacity:1;transform:translateY(16px) scale(1.15,.85)}28%,78%{opacity:1;transform:none}100%{opacity:0;transform:scale(1.7)}}" +
      "@keyframes wte3{0%{opacity:0;transform:scale(.1) rotate(180deg)}18%{opacity:1;transform:scale(1.35) rotate(-10deg)}28%,78%{opacity:1;transform:none}100%{opacity:0;transform:translateX(60px) rotate(30deg)}}" +
      ".wtline p{margin:0}.wtline .katex-display{margin:4px 0}.wtline .katex-display>.katex{white-space:normal}";
    document.head.appendChild(s);
  }

  /* ---- where we are: a glowing box round the paragraph ---- */
  var BLOCKS = "#note p,#note li,#note h1,#note h2,#note h3,#note h4,#note tr,#note blockquote";
  function unbox() { boxes.forEach(function (b) { b.remove(); }); boxes = []; }
  function paint() {
    unbox();
    if (!lit) return;
    var r = lit.getBoundingClientRect();
    var e = el("div", "position:absolute;pointer-events:none;z-index:15;box-sizing:border-box;border:2px solid #fbbf24;border-radius:12px;background:rgba(251,191,36,.09);box-shadow:0 0 16px 3px rgba(251,191,36,.55);animation:wtglow 1.8s ease-in-out infinite;left:" +
      (r.left + window.scrollX - 8) + "px;top:" + (r.top + window.scrollY - 6) + "px;width:" + (r.width + 16) + "px;height:" + (r.height + 12) + "px");
    document.body.appendChild(e);
    boxes.push(e);
  }
  /* the note scrolls with the voice and stays in the upper half */
  function bring(r) {
    if (r.top < 30 || r.bottom > window.innerHeight * 0.47) window.scrollBy({ top: r.top - 56, behavior: "smooth" });
  }
  /* note text without formulas (KaTeX repeats every formula in hidden text, which breaks matching) */
  function textMap(root) {
    var walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT), text = "", map = [], n;
    while ((n = walk.nextNode())) {
      if (n.parentElement.closest(".katex")) continue;
      for (var i = 0; i < n.data.length; i++) {
        var ch = /\s/.test(n.data[i]) ? " " : n.data[i].toLowerCase();
        if (ch === " " && text.slice(-1) === " ") continue;
        text += ch;
        map.push([n, i]);
      }
    }
    return { text: text, map: map };
  }
  function show(q) {
    var want = norm(q), all = document.querySelectorAll(BLOCKS + ",#note div"), best = null, size = 1e9;
    for (var i = 0; i < all.length; i++) {
      var t = textMap(all[i]).text;
      if (want && t.indexOf(want) >= 0 && t.length < size) { best = all[i]; size = t.length; }
    }
    if (!best) return;
    lit = best;
    paint();
    bring(best.getBoundingClientRect());
  }
  function mark(q) {
    var roots = [lit, document.getElementById("note")], want = norm(q);
    for (var i = 0; i < roots.length; i++) {
      if (!roots[i] || !want) continue;
      var m = textMap(roots[i]), p = m.text.indexOf(want);
      if (p < 0) continue;
      var from = m.map[p], to = m.map[p + want.length - 1], range = document.createRange();
      range.setStart(from[0], from[1]);
      range.setEnd(to[0], to[1] + 1);
      lit = from[0].parentElement.closest("p,li,h1,h2,h3,h4,tr,blockquote") || lit;
      paint();
      bring(range.getBoundingClientRect());
      return;
    }
  }

  /* ---- soft sounds, made in code ---- */
  function burstNoise(freq, to, len, vol) {
    if (!noise) {
      noise = audio.createBuffer(1, Math.floor(audio.sampleRate * .4), audio.sampleRate);
      var d = noise.getChannelData(0);
      for (var i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    }
    var t = audio.currentTime, s = audio.createBufferSource(), f = audio.createBiquadFilter(), g = audio.createGain();
    s.buffer = noise;
    f.type = "bandpass";
    f.frequency.setValueAtTime(freq, t);
    f.frequency.exponentialRampToValueAtTime(to, t + len);
    g.gain.setValueAtTime(.001, t);
    g.gain.linearRampToValueAtTime(vol, t + len * .35);
    g.gain.exponentialRampToValueAtTime(.001, t + len);
    s.connect(f); f.connect(g); g.connect(audio.destination);
    s.start(t); s.stop(t + len);
  }
  function tone(freq, to, delay, len, vol) {
    var t = audio.currentTime + delay, o = audio.createOscillator(), g = audio.createGain();
    o.frequency.setValueAtTime(freq, t);
    o.frequency.exponentialRampToValueAtTime(to, t + len);
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(.001, t + len);
    o.connect(g); g.connect(audio.destination);
    o.start(t); o.stop(t + len);
  }
  function sound(kind) {
    if (!sfx || !audio) return;
    try {
      if (kind === "key") burstNoise(2200, 1800, .025, .05);
      else if (kind === "whoosh") burstNoise(400, 2400, .32, .06);
      else if (kind === "pop") tone(420, 760, 0, .09, .045);
      else { tone(660, 660, 0, .25, .03); tone(990, 990, .09, .3, .025); }
    } catch (e) { sfx = false; }
  }

  /* ---- big emojis over the note ---- */
  function emoji(t) {
    if (face) face.remove();
    var n = count++ % 4;
    face = el("div", "position:fixed;pointer-events:none;z-index:26;font-size:92px;line-height:1;top:" + (10 + (count % 3) * 8) + "vh;" +
      (count % 2 ? "right:6%;" : "left:6%;") + "animation:wte" + n + " 2.6s ease-out both", t);
    document.body.appendChild(face);
    var mine = face;
    setTimeout(function () { mine.remove(); }, 2700);
    sound("whoosh");
  }
  var FEEL = [[/trap|careful|fail/, "\uD83D\uDE2C"], [/surprise|wow|giant|enormous|very big/, "\uD83E\uDD2F"], [/never|can ?not|no!/, "\uD83D\uDE45"], [/why/, "\uD83E\uDD14"],
    [/nothing|zero!/, "\uD83D\uDE36"], [/problem|damaged|wrong|distortion/, "\uD83D\uDE30"], [/easy|simple|clever/, "\uD83D\uDE0E"], [/magic|superhero|beautiful/, "\uD83E\uDD29"],
    [/excellent|correct|done|well/, "\uD83E\uDD73"], [/noise|loud/, "\uD83D\uDE49"], [/warm|hot/, "\uD83E\uDD75"], [/speed|fast/, "\uD83C\uDFCE\uFE0F"], [/remember|memor/, "\uD83E\uDDE0"],
    [/twins|same/, "\uD83D\uDC6F"], [/dream|perfect|ideal/, "\uD83D\uDE07"], [/funny|joke/, "\uD83D\uDE02"], [/really|but /, "\uD83E\uDD28"], [/look|watch|see /, "\uD83D\uDC40"],
    [/hello|friends/, "\uD83D\uDC4B"], [/\?/, "\u2753"]];
  function feel(text) {
    var low = text.toLowerCase();
    for (var i = 0; i < FEEL.length; i++) if (FEEL[i][0].test(low)) return FEEL[i][1];
    return "";
  }

  /* ---- the board ---- */
  function boardUp(on) {
    board.style.transform = on ? "none" : "translateY(120%)";
    board.style.visibility = on ? "visible" : "hidden";
  }
  function clearBoard() { stopTyping(); notes.innerHTML = ""; }
  function down() { notes.scrollTop = notes.scrollHeight; }
  function add(node) {
    notes.appendChild(node);
    while (notes.childNodes.length > 14) notes.removeChild(notes.firstChild);
    down();
  }
  function finishTyping() {
    typing.forEach(function (t) { t(true); });
    stopTyping();
    down();
  }
  function stopTyping() { clearInterval(typer); typer = 0; typing = []; }
  /* reveals a rendered line: text letter by letter, a formula in one piece */
  function typist(root) {
    var walk = document.createTreeWalker(root, NodeFilter.SHOW_ALL), parts = [], n;
    while ((n = walk.nextNode())) {
      if (n.nodeType === 1 && n.classList.contains("katex")) { n.style.visibility = "hidden"; parts.push({ math: n }); }
      else if (n.nodeType === 3 && !n.parentElement.closest(".katex") && n.data.trim()) { parts.push({ node: n, all: n.data, i: 0 }); n.data = ""; }
    }
    return function (all) {
      while (parts.length) {
        var p = parts[0];
        if (p.math) { p.math.style.visibility = ""; parts.shift(); }
        else { p.i = all ? p.all.length : p.i + 2; p.node.data = p.all.slice(0, p.i); if (p.i >= p.all.length) parts.shift(); }
        if (!all) break;
      }
      return !parts.length;
    };
  }
  function type() {
    var n = 0;
    typer = setInterval(function () {
      if (!typing.length) return stopTyping();
      if (typing[0](false)) typing.shift();
      if (++n % 3 === 0) sound("key");
      down();
    }, 22);
  }
  function rich(text) {
    try { return window.WTRich.render(text); } catch (e) { return esc(text); }
  }
  function line(html, css, instant, marker) {
    var holder = el("div", "display:flex;gap:8px;margin-bottom:8px;color:#eef1f6;" + NOTE_FONT + css + (instant ? "" : ";animation:wtleft .3s ease-out"));
    var body = el("div", "flex:1;min-width:0");
    body.className = "wtline";
    body.innerHTML = html;
    if (marker) holder.appendChild(el("span", "color:" + INK[notes.childNodes.length % INK.length], "\u25C6"));
    holder.appendChild(body);
    add(holder);
    if (!instant) { typing.push(typist(body)); if (!typer) type(); }
  }
  function write(text, instant) {
    var bullet = text.charAt(0) === "\u2022";
    if (bullet) text = text.slice(1).trim();
    line(rich(text), bullet ? "font-size:17px;line-height:1.45" : "font-size:18px;text-align:center", instant, bullet);
  }
  function tex(src, instant) {
    var html;
    try { html = window.katex.renderToString(src, { displayMode: true, throwOnError: false }); } catch (e) { html = esc(src); }
    line(html, "font-size:17px;text-align:center;border:1px solid rgba(207,214,224,.3);border-radius:10px;padding:4px", instant);
    if (!instant) sound("chime");
  }
  function heading(t) {
    add(el("div", "font:800 18px Roboto,sans-serif;color:#fde047;margin:2px 0 9px;animation:wtright .35s ease-out", t));
  }
  function onBoard(q, strike) {
    finishTyping();
    var lines = notes.querySelectorAll(".wtline");
    for (var i = lines.length - 1; i >= 0; i--) {
      if (lines[i].textContent.indexOf(q) < 0) continue;
      lines[i].style.cssText += strike ? ";text-decoration:line-through #f87171" : ";outline:2px solid #fbbf24;border-radius:8px";
      return;
    }
  }
  function picture(html, instant) {
    var d = el("div", "margin:4px 0 10px;padding:6px;border-radius:12px;background:rgba(255,255,255,.04)" + (instant ? "" : ";animation:wtin .35s ease-out"));
    d.innerHTML = html;
    add(d);
    if (!instant) sound("pop");
  }

  /* ---- drawings made by code, so they work offline ---- */
  function path(d, color, extra) {
    return '<path d="' + d + '" fill="none" stroke="' + (color || "#e2e8f0") + '" stroke-width="2" pathLength="100" stroke-dasharray="100" style="animation:wtdraw 1.6s ease-out" ' + (extra || "") + '/>';
  }
  function label(x, y, t, color) { return '<text x="' + x + '" y="' + y + '" fill="' + (color || "#94a3b8") + '" font-size="11">' + t + '</text>'; }
  function svg(body) { return '<svg viewBox="0 0 300 130" width="100%" style="display:block;max-height:24vh">' + body + '</svg>'; }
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
  /* text drawings: parts are split by "|" */
  function card(t, i, extra) {
    return '<span style="display:inline-block;padding:8px 11px;border-radius:12px;font:700 14px/1.3 Roboto,sans-serif;color:#06121f;text-align:center;background:' + INK[i % INK.length] +
      ';animation:' + (i % 2 ? "wtright" : "wtleft") + ' .4s ease-out ' + (i * .3) + 's both;' + (extra || "") + '">' + esc(t) + '</span>';
  }
  function wrap(body) { return '<div style="display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:7px">' + body + '</div>'; }
  function arrow(i, a) { return '<b style="color:#fff;font-size:18px;animation:wtin .3s ease-out ' + (i * .3) + 's both">' + (a || "\u279C") + '</b>'; }
  function caption(t) { return t ? '<div style="text-align:center;font:700 14px Roboto,sans-serif;color:#cbd5e1;margin-top:8px">' + esc(t) + '</div>' : ""; }
  function flowCards(p) { return p.map(function (t, i) { return (i ? arrow(i) : "") + card(t, i); }).join(""); }
  var kinds = {
    flow: function (p) { return wrap(flowCards(p)); },
    cycle: function (p) { return wrap(flowCards(p) + arrow(p.length, "\u21BB")); },
    /* "vs": two sides slide in from left and right: "Title: point; point | Title: point; point" */
    vs: function (p) {
      return '<div style="display:flex;gap:6px;align-items:stretch">' + p.map(function (t, i) {
        var s = t.split(":"), title = s.shift();
        return (i ? '<b style="align-self:center;color:#fde047;font:900 16px Roboto,sans-serif;animation:wtin .4s ease-out .5s both">VS</b>' : "") +
          '<div style="flex:1;border:2px solid ' + INK[i * 2 % INK.length] + ';border-radius:12px;padding:7px;text-align:center;animation:' + (i ? "wtright" : "wtleft") + ' .45s ease-out ' + (i * .25) + 's both">' +
          '<div style="font:800 15px Roboto,sans-serif;color:' + INK[i * 2 % INK.length] + '">' + esc(title) + '</div>' +
          s.join(":").split(";").map(function (x, j) { return '<div style="font:600 13px/1.35 Roboto,sans-serif;color:#f1f5f9;margin-top:4px;animation:wtin .3s ease-out ' + (.7 + j * .4) + 's both">' + esc(x.trim()) + '</div>'; }).join("") + '</div>';
      }).join("") + '</div>';
    },
    /* "label=value | label=value" */
    bars: function (p) {
      var v = p.map(function (t) { var s = t.split("="); return [s[0].trim(), s[1] || "0", parseFloat(s[1]) || 0]; });
      var max = Math.max.apply(null, v.map(function (x) { return Math.abs(x[2]); })) || 1;
      return v.map(function (x, i) {
        return '<div style="display:flex;align-items:center;gap:6px;margin:5px 0;font:700 12px Roboto,sans-serif;color:#f1f5f9"><span style="width:32%;text-align:right">' + esc(x[0]) + '</span><span style="flex:1"><span style="display:block;height:18px;border-radius:5px;width:' +
          Math.max(3, 100 * Math.abs(x[2]) / max) + '%;background:' + INK[i % INK.length] + ';transform-origin:left;animation:wtgrow .9s ease-out ' + (i * .35) + 's both"></span></span><span style="width:22%">' + esc(x[1]) + '</span></div>';
      }).join("");
    },
    big: function (p) {
      return '<div style="text-align:center"><div style="font:900 36px/1.15 Roboto,sans-serif;color:#fde047;animation:wtin .5s ease-out">' + esc(p[0]) + '</div>' + caption(p.slice(1).join(" ")) + '</div>';
    },
    eq: function (p) {
      return wrap(p.map(function (t, i) { return /^[=+\u2212\u00d7\u00f7]$/.test(t) ? arrow(i, t) : card(t, i, "font-size:17px;font-family:serif"); }).join(""));
    },
    /* "label | 0..100" */
    gauge: function (p) {
      var v = Math.max(0, Math.min(100, parseFloat(p[1]) || 50));
      return svg(path("M70 112A80 80 0 0 1 230 112", "#475569", 'style="stroke-width:14"') + '<path d="M70 112A80 80 0 0 1 230 112" fill="none" stroke="#f472b6" stroke-width="14" pathLength="100" stroke-dasharray="' + v + ' 100"/>' +
        '<g style="transform-origin:150px 112px;transform:rotate(' + (v * 1.8 - 90) + 'deg)"><g style="transform-origin:150px 112px;animation:wtneedle 1.2s ease-out"><path d="M150 112V48" stroke="#fde047" stroke-width="4" stroke-linecap="round"/></g></g>' +
        '<circle cx="150" cy="112" r="7" fill="#fff"/><text x="150" y="128" text-anchor="middle" fill="#fff" font-size="12" font-weight="700">' + esc(p[0]) + '</text>');
    },
    /* 8-pin chip: "2,3 | the two inputs" */
    pins: function (p) {
      var on = (p[0] || "").split(","), names = ["null", "\u2212 in", "+ in", "\u2212V", "null", "out", "+V", "n.c."];
      var s = '<rect x="105" y="8" width="90" height="112" rx="8" fill="#1e293b" stroke="#94a3b8" stroke-width="2"/><path d="M140 8a10 10 0 0 0 20 0" fill="#475569"/>';
      for (var i = 0; i < 8; i++) {
        var left = i < 4, y = 26 + (left ? i : 7 - i) * 26, hot = on.indexOf(String(i + 1)) >= 0, x = left ? 89 : 195;
        s += '<rect x="' + x + '" y="' + (y - 7) + '" width="16" height="14" rx="2" fill="' + (hot ? "#fde047" : "#64748b") + '">' + (hot ? '<animate attributeName="opacity" values="1;.3;1" dur=".9s" repeatCount="indefinite"/>' : "") + '</rect>';
        s += '<text x="' + (left ? 84 : 216) + '" y="' + (y + 4) + '" text-anchor="' + (left ? "end" : "start") + '" fill="' + (hot ? "#fde047" : "#cbd5e1") + '" font-size="12" font-weight="700">' + (left ? names[i] + "  " + (i + 1) : (i + 1) + "  " + names[i]) + '</text>';
      }
      return svg(s) + caption(p[1]);
    },
    /* oscilloscope: "in=10 out=40 invert clip=30 | caption" */
    scope: function (p) {
      var o = { in: 10, out: 40 };
      p[0].replace(/(\w+)=(\d+)/g, function (m, k, n) { o[k] = Number(n); });
      function wave(a, sign) {
        var d = "";
        for (var i = 0; i <= 100; i++) {
          var y = sign * a * Math.sin(i / 25 * Math.PI);
          if (o.clip) y = Math.max(-o.clip, Math.min(o.clip, y));
          d += (i ? "L" : "M") + (20 + i * 2.6) + " " + (65 - y);
        }
        return d;
      }
      return svg(path("M15 65H285M20 8V122", "#475569") + path(wave(o.in, 1), "#fde047") + path(wave(o.out, /invert/.test(p[0]) ? -1 : 1), "#f472b6") +
        label(26, 14, "IN", "#fde047") + label(46, 14, "OUT", "#f472b6")) + caption(p[1]);
    }
  };
  function draw(spec, instant) {
    var type = spec.split(" ")[0], rest = spec.slice(type.length).trim();
    var parts = rest.split("|").map(function (s) { return s.trim(); });
    if (type === "formula") return write(rest, instant);
    if (type === "steps") return parts.forEach(function (s, i) { write("\u2022 " + (i + 1) + ". " + s, instant); });
    if (type === "story") {
      /* the emojis fly over the note; the board keeps the words */
      var say = parts.length > 1 && !/[^\x00-\u2000]/.test(parts[parts.length - 1]) ? parts.pop() : "";
      if (!instant) emoji(parts[0].split(" ")[0]);
      return picture(wrap(flowCards(parts.map(function (t) { return t.split(" ").slice(1).join(" "); }))) + caption(say), instant);
    }
    if (kinds[type]) picture(kinds[type](parts), instant);
    else if (type === "clipping") picture(clipping(rest), instant);
    else if (type === "circuit") picture(circuit(rest), instant);
    else if (/^(transfer|bode|slew|triangle|spikes)$/.test(type)) picture(curve(type), instant);
  }

  /* ---- playing ---- */
  function visual(c, instant) {
    var k = c.kind, t = c.text;
    if (k === "show") show(t);
    else if (k === "mark" || k === "ring") mark(t);
    else if (k === "section") boardHead.textContent = t;
    else if (k === "title") { clearBoard(); heading(t); }
    else if (k === "write") write(t, instant);
    else if (k === "tex") tex(t, instant);
    else if (k === "circle" || k === "strike") onBoard(t, k === "strike");
    else if (k === "clear") clearBoard();
    else if (k === "draw") draw(t, instant);
    else if (k === "art" && scenes[t]) picture('<svg viewBox="0 0 300 150" width="100%" style="display:block;max-height:24vh">' + scenes[t]() + '</svg>', instant);
    else if (k === "emoji" && !instant) emoji(t);
  }
  function words(t) { return t.split(" ").length * 380 / rate; }
  /* the key sentence of a line, for lines a lesson gave no board text */
  function keyPoint(text) {
    var best = text.split(/(?<=[.!?])\s+/).sort(function (a, b) { return b.length - a.length; })[0];
    return best.length > 80 ? best.slice(0, best.lastIndexOf(" ", 80)) + "\u2026" : best;
  }
  function schedule(list, text) {
    var urgent = /^(show|section|title|clear|mark|ring)$/;
    list.forEach(function (c) { if (urgent.test(c.kind)) visual(c); });
    var later = list.filter(function (c) { return !urgent.test(c.kind); });
    if (!later.some(function (c) { return /^(write|tex|draw|art)$/.test(c.kind); })) later.push({ kind: "write", text: "\u2022 " + keyPoint(text) });
    quiet++;
    var mood = feel(text);
    if (mood && quiet > 1 && !later.some(function (c) { return c.kind === "emoji" || /^story /.test(c.text); })) { later.push({ kind: "emoji", text: mood }); quiet = 0; }
    var step = Math.min(1500, words(text) * .6 / Math.max(1, later.length));
    later.forEach(function (c, i) {
      var item = { cue: c };
      item.timer = setTimeout(function () { pending.splice(pending.indexOf(item), 1); visual(c); }, 100 + i * step);
      pending.push(item);
    });
  }
  /* the voice moved on: put what is left on the board at once */
  function flush(apply) {
    var left = pending;
    pending = [];
    left.forEach(function (p) { clearTimeout(p.timer); if (apply) visual(p.cue, true); });
    if (apply) finishTyping();
  }
  function halt() {
    token++;
    clearTimeout(timer);
    if (window.WTVoice) window.WTVoice.stop();
  }
  function setPlaying(on) {
    playing = on;
    playBtn.textContent = on ? "Pause" : "Play";
    wake();
    if (window.WTVoice) window.WTVoice.keepAwake(on);
  }
  function say(t) { status.textContent = t || ""; status.style.display = t ? "block" : "none"; lift(); }
  function pause() { halt(); flush(true); setPlaying(false); }
  function play() { choices.innerHTML = ""; boardUp(true); setPlaying(true); run(); }

  function run() {
    halt();
    flush(true);
    var list = [];
    while (at < cues.length && cues[at].kind !== "say" && cues[at].kind !== "ask") list.push(cues[at++]);
    fill.style.width = (100 * at / cues.length) + "%";
    if (at >= cues.length) { list.forEach(function (c) { visual(c, true); }); at = 0; say("End of lecture"); emoji("\uD83C\uDF89"); setPlaying(false); return; }
    var c = cues[at], mine = "w" + (++token);
    say(silent || !window.WTVoice ? "No voice on this phone. Tap Voice to set one up." : "");
    schedule(list, c.text);
    window.wtVoiceDone = function (id, ok) {
      if (id !== mine || !playing) return;
      if (!ok) { silent = true; run(); return; }
      next(c);
    };
    if (silent || !window.WTVoice) timer = setTimeout(function () { next(c); }, 900 + words(c.text));
    else window.WTVoice.speak(mine, c.text, rate);
  }
  function next(c) {
    at++;
    if (c.kind !== "ask") return run();
    pause();
    say("Your turn: " + c.text);
    emoji("\uD83E\uDD14");
    while (cues[at] && cues[at].kind === "choice") cues[at++].text.split("|").forEach(function (o) {
      var right = o.trim()[0] === "*";
      var b = button(o.trim().replace(/^\*/, ""), function () {
        b.style.background = right ? "#15803d" : "#b91c1c";
        emoji(right ? "\uD83E\uDD73" : "\uD83D\uDE05");
        if (right) say("Correct. Press Play to continue.");
      });
      choices.appendChild(b);
    });
    lift();
  }
  /* go back one spoken line and rebuild the board as it was then */
  function back() {
    var i = at - 1;
    while (i > 0 && cues[i].kind !== "say") i--;
    var target = Math.max(0, i), from = target;
    while (from > 0 && cues[from].kind !== "title") from--;
    halt();
    flush(false);
    clearBoard();
    choices.innerHTML = "";
    for (var j = from; j < target; j++) if (cues[j].kind !== "say" && cues[j].kind !== "ask") visual(cues[j], true);
    at = target;
    while (at > 0 && cues[at - 1].kind !== "say" && cues[at - 1].kind !== "ask") at--;
    boardUp(true);
    setPlaying(true);
    run();
  }

  /* the board sits on the player and together they take the lower half */
  function lift() {
    var h = bar.offsetHeight + 10;
    board.style.bottom = h + "px";
    board.style.height = Math.max(180, window.innerHeight * .5 - h) + "px";
  }
  /* controls fade out after a few seconds of playing and come back on a tap */
  function hide() {
    [track, row].forEach(function (e) { e.style.display = "none"; });
    lift();
  }
  function wake() {
    clearTimeout(hideTimer);
    if (!row) return;
    track.style.display = "block";
    row.style.display = "flex";
    lift();
    if (playing) hideTimer = setTimeout(hide, 4000);
  }

  function build() {
    style();
    startBtn = button("\u25B6 Play lecture", function () {
      startBtn.style.display = "none"; bar.style.display = "block"; document.body.style.paddingBottom = "60vh"; silent = false;
      try { audio = audio || new (window.AudioContext || window.webkitAudioContext)(); audio.resume(); } catch (e) { audio = null; }
      play();
    }, true);
    startBtn.style.cssText += ";position:fixed;right:14px;bottom:16px;z-index:20";
    bar = el("div", "display:none;position:fixed;left:6px;right:6px;bottom:4px;z-index:22;padding:6px 10px;border-radius:14px;background:#0f1720;border:1px solid rgba(167,139,250,.4);color:#e2e8f0;font:14px/1.4 Roboto,sans-serif");
    board = el("div", "position:fixed;left:4px;right:4px;bottom:100px;z-index:21;display:flex;flex-direction:column;box-sizing:border-box;border:2px solid #b8c0cc;border-radius:16px;" +
      "background:linear-gradient(160deg,#30343c,#101216 45%,#0b0c0f 75%,#22262d);visibility:hidden;transform:translateY(120%);transition:transform .25s ease-out,visibility .25s");
    boardHead = el("div", "padding:6px 12px 4px;font:800 13px Roboto,sans-serif;color:#cfd6e0;border-bottom:1px solid rgba(207,214,224,.25)");
    notes = el("div", "flex:1;min-height:0;overflow:auto;padding:8px 12px");
    board.append(boardHead, notes);
    track = el("div", "height:3px;border-radius:3px;background:rgba(255,255,255,.12);margin-bottom:5px");
    fill = el("div", "height:100%;width:0;border-radius:3px;background:#a78bfa");
    track.appendChild(fill);
    status = el("div", "display:none;margin-bottom:6px");
    choices = el("div", "display:flex;gap:6px;flex-wrap:wrap");
    row = el("div", "display:flex;gap:4px;flex-wrap:wrap");
    var prev = button("\u21BA", back);
    playBtn = button("Pause", function () { if (playing) pause(); else play(); }, true);
    var speed = button("1x", function () { rate = rate >= 1.5 ? 0.75 : rate + 0.25; speed.textContent = rate + "x"; if (playing) run(); });
    var mute = button("SFX on", function () { sfx = !sfx; mute.textContent = sfx ? "SFX on" : "SFX off"; });
    var voice = button("Voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); });
    var close = button("Close", function () { pause(); at = 0; lit = null; unbox(); clearBoard(); boardUp(false); choices.innerHTML = ""; say(""); document.body.style.paddingBottom = ""; bar.style.display = "none"; startBtn.style.display = ""; });
    [prev, playBtn, speed, mute, voice, close].forEach(function (b) { row.appendChild(b); });
    [track, status, choices, row].forEach(function (e) { bar.appendChild(e); });
    document.body.append(startBtn, board, bar);
    document.addEventListener("click", wake);
    window.addEventListener("resize", function () { paint(); if (bar.style.display !== "none") lift(); });
    document.addEventListener("visibilitychange", function () { if (document.hidden && playing) pause(); });
  }

  window.wtLectureInit = function (src) {
    cues = parse(src);
    if (cues.length && !startBtn) build();
  };
})();

/* Colour illustrations, "#@art name" in a lesson. */
(function () {
  if (window.wtArtReady || !window.wtArtScenes) return;
  window.wtArtReady = true;
  var scenes = window.wtArtScenes;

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

  Object.assign(scenes, {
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
  });

})();
