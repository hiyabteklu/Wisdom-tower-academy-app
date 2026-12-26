/* Wisdom Tower lecture player. Plays a .wtl lesson over the open note with window.WTVoice.
 * Commands: docs/PLAN_2026-12-26_LECTURE_V2.md. "#@" lines are commands that older app versions ignore.
 * Speed rule for weak phones: no per-frame loop and no full-screen shadows. Animate only transform/opacity. */
(function () {
  if (window.wtLectureInit) return;
  var cues = [], at = 0, playing = false, token = 0, rate = 1, silent = false, timer = 0, hideTimer = 0;
  var bar, cap, board, vis, notes, boardHead, choices, playBtn, startBtn, fill, track, head, row;
  var lit = null, boxes = [], sentence = null, pending = [], typing = [], typer = 0, audio = null, sfx = true, noise = null;
  var scenes = window.wtArtScenes = {};
  var INK = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac", "#c4b5fd", "#fdba74"];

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
  function norm(s) { return String(s).replace(/\s+/g, " ").toLowerCase(); }

  function style() {
    var s = el("style");
    s.textContent = "@keyframes wtin{0%{opacity:0;transform:translateY(10px) scale(.7)}70%{opacity:1;transform:scale(1.06)}100%{opacity:1;transform:none}}" +
      "@keyframes wtbob{50%{transform:translateY(-4px) rotate(8deg)}}" +
      "@keyframes wtdraw{from{stroke-dashoffset:100}to{stroke-dashoffset:0}}" +
      "@keyframes wtsweep{from{transform:scaleX(0)}to{transform:scaleX(1)}}" +
      "@keyframes wtgrow{from{transform:scaleX(0)}}@keyframes wtneedle{from{transform:rotate(-90deg)}}" +
      "@keyframes wtslam{0%{opacity:0;transform:scale(2.2) rotate(-8deg)}18%{opacity:1;transform:scale(.95) rotate(-3deg)}28%{transform:scale(1.05) rotate(-3deg)}85%{opacity:1}100%{opacity:0;transform:translateY(-30px) scale(.9) rotate(-3deg)}}" +
      "@keyframes wtfly{0%{opacity:0;transform:translateY(40px) scale(.3)}20%{opacity:1;transform:scale(1.2)}75%{opacity:1}100%{opacity:0;transform:translateY(-70px) rotate(20deg)}}";
    document.head.appendChild(s);
  }

  /* ---- highlighter: paragraph tint plus sentence marker, placed once in page coordinates ---- */
  var BLOCKS = "#note p,#note li,#note h1,#note h2,#note h3,#note h4,#note tr,#note blockquote";
  function unbox() { boxes.forEach(function (b) { b.remove(); }); boxes = []; }
  function box(r, css) {
    var e = el("div", "position:absolute;pointer-events:none;z-index:15;left:" + (r.left + window.scrollX) + "px;top:" + (r.top + window.scrollY) + "px;width:" + r.width + "px;height:" + r.height + "px;" + css);
    document.body.appendChild(e);
    boxes.push(e);
  }
  function paint() {
    unbox();
    if (!lit) return;
    var r = lit.getBoundingClientRect();
    box({ left: r.left - 7, top: r.top - 4, width: r.width + 11, height: r.height + 8 },
      "border-radius:10px;border-left:4px solid #2dd4bf;background:rgba(45,212,191," + (sentence ? ".06" : ".13") + ")");
    if (!sentence) return;
    var rects = sentence.getClientRects(), last = null;
    for (var i = 0; i < rects.length; i++) {
      var q = rects[i];
      if (q.width < 2 || (last && Math.abs(q.top - last.top) < 3 && q.left >= last.left && q.right <= last.right)) continue;
      last = q;
      box({ left: q.left - 2, top: q.top, width: q.width + 4, height: q.height },
        "border-radius:5px;background:rgba(167,139,250,.30);border-bottom:2px solid #c4b5fd;transform-origin:left;animation:wtsweep .25s ease-out");
    }
  }
  /* keep the topic in the upper half, above the board */
  function bring(r) {
    if (r.top < 8 || r.bottom > window.innerHeight * 0.46) window.scrollBy({ top: r.top - 24, behavior: "smooth" });
  }
  function light(block) {
    lit = block;
    sentence = null;
    paint();
    if (block) bring(block.getBoundingClientRect());
  }
  function show(q) {
    var want = norm(q), all = document.querySelectorAll(BLOCKS + ",#note div"), best = null;
    for (var i = 0; i < all.length; i++) {
      var t = norm(all[i].textContent);
      if (want && t.indexOf(want) >= 0 && (!best || t.length < norm(best.textContent).length)) best = all[i];
    }
    light(best);
  }
  /* "#@mark words": the whole sentence that holds those words */
  function mark(q) {
    var roots = [lit, document.getElementById("note")];
    for (var i = 0; i < roots.length; i++) {
      var range = roots[i] && find(roots[i], q);
      if (!range) continue;
      var node = range.startContainer.parentNode, block = node.closest("p,li,h1,h2,h3,h4,tr,blockquote") || lit;
      lit = block;
      sentence = (block && find(block, q, true)) || range;
      paint();
      bring(sentence.getBoundingClientRect());
      return;
    }
  }
  function find(root, q, whole) {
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
    var end = p + want.length - 1;
    if (whole) {
      var stop = /[.!?](?=\s|$)/g, m, from = 0, to = text.length - 1;
      while ((m = stop.exec(text))) {
        if (m.index < p) from = m.index + 1;
        else if (m.index >= end) { to = m.index; break; }
      }
      while (text[from] === " ") from++;
      p = from;
      end = to;
    }
    var r = document.createRange();
    r.setStart(map[p][0], map[p][1]);
    r.setEnd(map[end][0], map[end][1] + 1);
    return r;
  }

  /* ---- typing sound, made in code and very quiet ---- */
  function tick() {
    if (!sfx || !audio) return;
    try {
      if (!noise) {
        noise = audio.createBuffer(1, Math.floor(audio.sampleRate * .018), audio.sampleRate);
        var d = noise.getChannelData(0);
        for (var i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 4);
      }
      var s = audio.createBufferSource(), f = audio.createBiquadFilter(), g = audio.createGain();
      s.buffer = noise;
      f.type = "bandpass";
      f.frequency.value = 1800 + Math.random() * 900;
      g.gain.value = .07;
      s.connect(f); f.connect(g); g.connect(audio.destination);
      s.start();
    } catch (e) { sfx = false; }
  }

  /* ---- the blackboard ---- */
  function boardUp(on) {
    board.style.transform = on ? "none" : "translateY(120%)";
    board.style.visibility = on ? "visible" : "hidden";
  }
  function hasBoard() { return vis.childNodes.length > 0 || notes.childNodes.length > 0; }
  function clearBoard() { stopTyping(); vis.innerHTML = ""; vis.style.display = "none"; notes.innerHTML = ""; }
  function finishTyping() {
    typing.forEach(function (t) { t.node.textContent = t.text; });
    stopTyping();
    notes.scrollTop = notes.scrollHeight;
  }
  function stopTyping() { clearInterval(typer); typer = 0; typing = []; }
  function type() {
    var n = 0;
    typer = setInterval(function () {
      var t = typing[0];
      if (!t) return stopTyping();
      t.i += 2;
      t.node.textContent = Array.from(t.text).slice(0, t.i).join("");
      if (++n % 2 === 0) tick();
      if (t.node.textContent.length >= t.text.length) typing.shift();
      notes.scrollTop = notes.scrollHeight;
    }, 22);
  }
  function write(text, title, instant) {
    var bullet = text.charAt(0) === "\u2022";
    if (bullet) text = text.slice(1).trim();
    var line = el("div", title ? "font:800 17px Roboto,sans-serif;color:#fde047;margin:2px 0 5px;border-bottom:2px dashed rgba(253,224,71,.45);padding-bottom:3px"
      : bullet ? "display:flex;gap:7px;font:600 14.5px/1.35 Roboto,sans-serif;color:#f1f5f9;margin-bottom:5px"
        : "font:700 17px/1.4 serif;color:#a5f3fc;text-align:center;margin:3px 0 6px;letter-spacing:.3px");
    var span = el("span");
    if (bullet) line.appendChild(el("span", "color:" + INK[notes.childNodes.length % INK.length], "\u25C6"));
    line.appendChild(span);
    notes.appendChild(line);
    if (instant) span.textContent = text;
    else { typing.push({ node: span, text: text, i: 0 }); if (!typer) type(); }
    notes.scrollTop = notes.scrollHeight;
  }
  function onBoard(q, strike) {
    finishTyping();
    var spans = notes.querySelectorAll("span");
    for (var i = spans.length - 1; i >= 0; i--) {
      var t = spans[i].textContent, p = t.indexOf(q);
      if (p < 0) continue;
      var part = el("span", strike ? "text-decoration:line-through;text-decoration-color:#f87171;text-decoration-thickness:3px" : "outline:3px solid #fbbf24;outline-offset:2px;border-radius:40%;display:inline-block;animation:wtin .35s ease-out", q);
      spans[i].textContent = "";
      spans[i].append(t.slice(0, p), part, t.slice(p + q.length));
      return;
    }
  }
  function picture(html) {
    vis.style.display = "flex";
    vis.innerHTML = '<div style="width:100%;animation:wtin .3s ease-out">' + html + '</div>';
  }

  /* ---- drawings made by code, so they work offline ---- */
  function path(d, color, extra) {
    return '<path d="' + d + '" fill="none" stroke="' + (color || "#e2e8f0") + '" stroke-width="2" pathLength="100" stroke-dasharray="100" style="animation:wtdraw 1.4s ease-out" ' + (extra || "") + '/>';
  }
  function label(x, y, t, color) { return '<text x="' + x + '" y="' + y + '" fill="' + (color || "#94a3b8") + '" font-size="11">' + t + '</text>'; }
  function svg(body) { return '<svg viewBox="0 0 300 130" width="100%" style="max-height:19vh">' + body + '</svg>'; }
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
  function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;"); }
  function card(t, i, extra) {
    return '<span style="display:inline-block;padding:7px 10px;border-radius:12px;font:700 13px/1.3 Roboto,sans-serif;color:#06121f;text-align:center;background:' + INK[i % INK.length] +
      ';animation:wtin .3s ease-out ' + (i * .18) + 's both;' + (extra || "") + '">' + esc(t) + '</span>';
  }
  function wrap(body, gap) { return '<div style="display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:' + (gap || 6) + 'px">' + body + '</div>'; }
  function arrow(i, a) { return '<b style="color:#fff;font-size:18px;animation:wtin .3s ease-out ' + (i * .18) + 's both">' + (a || "\u279C") + '</b>'; }
  function caption(t) { return t ? '<div style="text-align:center;font:700 13px Roboto,sans-serif;color:#cbd5e1;margin-top:6px">' + esc(t) + '</div>' : ""; }
  var kinds = {
    flow: function (p) { return wrap(p.map(function (t, i) { return (i ? arrow(i) : "") + card(t, i); }).join("")); },
    cycle: function (p) { return wrap(p.map(function (t, i) { return (i ? arrow(i) : "") + card(t, i); }).join("") + arrow(p.length, "\uD83D\uDD01")); },
    /* emoji story: "🎤 voice | 📢 amplifier | 🔊 loud | caption" */
    story: function (p) {
      var say = p.length > 1 && !/[^\x00-\u2000]/.test(p[p.length - 1]) ? p.pop() : "";
      return wrap(p.map(function (t, i) {
        var s = t.split(" "), icon = s.shift();
        return (i ? arrow(i) : "") + '<div style="text-align:center;animation:wtin .35s ease-out ' + (i * .22) + 's both"><div style="font-size:36px;animation:wtbob ' + (.9 + i * .2) + 's ease-in-out infinite">' + icon +
          '</div><div style="font:700 12px Roboto,sans-serif;color:' + INK[i % INK.length] + '">' + esc(s.join(" ")) + '</div></div>';
      }).join(""), 9) + caption(say);
    },
    /* "Title: point; point | Title: point; point" */
    vs: function (p) {
      return '<div style="display:flex;gap:6px;align-items:stretch">' + p.map(function (t, i) {
        var s = t.split(":"), title = s.shift();
        return '<div style="flex:1;border:2px solid ' + INK[i * 2 % INK.length] + ';border-radius:12px;padding:6px;text-align:center;animation:wtin .3s ease-out ' + (i * .25) + 's both">' +
          '<div style="font:800 14px Roboto,sans-serif;color:' + INK[i * 2 % INK.length] + '">' + esc(title) + '</div>' +
          s.join(":").split(";").map(function (x) { return '<div style="font:600 12px/1.35 Roboto,sans-serif;color:#f1f5f9;margin-top:3px">' + esc(x.trim()) + '</div>'; }).join("") + '</div>';
      }).join("") + '</div>';
    },
    /* "label=value | label=value" */
    bars: function (p) {
      var v = p.map(function (t) { var s = t.split("="); return [s[0].trim(), s[1] || "0", parseFloat(s[1]) || 0]; });
      var max = Math.max.apply(null, v.map(function (x) { return x[2]; })) || 1;
      return v.map(function (x, i) {
        return '<div style="display:flex;align-items:center;gap:6px;margin:4px 0;font:700 12px Roboto,sans-serif;color:#f1f5f9"><span style="width:32%;text-align:right">' + esc(x[0]) + '</span><span style="flex:1"><span style="display:block;height:17px;border-radius:5px;width:' +
          Math.max(3, 100 * x[2] / max) + '%;background:' + INK[i % INK.length] + ';transform-origin:left;animation:wtgrow .6s ease-out ' + (i * .2) + 's both"></span></span><span style="width:22%">' + esc(x[1]) + '</span></div>';
      }).join("");
    },
    big: function (p) {
      return '<div style="text-align:center"><div style="font:900 40px/1.15 Roboto,sans-serif;color:#fde047;animation:wtin .45s ease-out">' + esc(p[0]) + '</div>' + caption(p.slice(1).join(" ")) + '</div>';
    },
    eq: function (p) {
      return wrap(p.map(function (t, i) { return /^[=+\u2212\u00d7\u00f7]$/.test(t) ? arrow(i, t) : card(t, i, "font-size:17px;font-family:serif"); }).join(""));
    },
    /* "label | 0..100" */
    gauge: function (p) {
      var v = Math.max(0, Math.min(100, parseFloat(p[1]) || 50));
      return svg(path("M70 112A80 80 0 0 1 230 112", "#475569", 'style="stroke-width:14"') + '<path d="M70 112A80 80 0 0 1 230 112" fill="none" stroke="#f472b6" stroke-width="14" pathLength="100" stroke-dasharray="' + v + ' 100"/>' +
        '<g style="transform-origin:150px 112px;transform:rotate(' + (v * 1.8 - 90) + 'deg)"><g style="transform-origin:150px 112px;animation:wtneedle .8s ease-out"><path d="M150 112V48" stroke="#fde047" stroke-width="4" stroke-linecap="round"/></g></g>' +
        '<circle cx="150" cy="112" r="7" fill="#fff"/><text x="150" y="128" text-anchor="middle" fill="#fff" font-size="13" font-weight="700">' + esc(p[0]) + '</text>');
    },
    /* 8-pin chip: "2,3 | the two inputs" */
    pins: function (p) {
      var on = (p[0] || "").split(","), names = ["null", "\u2212 in", "+ in", "\u2212V", "null", "out", "+V", "n.c."];
      var s = '<rect x="105" y="8" width="90" height="112" rx="8" fill="#1e293b" stroke="#94a3b8" stroke-width="2"/><path d="M140 8a10 10 0 0 0 20 0" fill="#475569"/>';
      for (var i = 0; i < 8; i++) {
        var left = i < 4, y = 26 + (left ? i : 7 - i) * 26, hot = on.indexOf(String(i + 1)) >= 0, x = left ? 89 : 195;
        s += '<rect x="' + x + '" y="' + (y - 7) + '" width="16" height="14" rx="2" fill="' + (hot ? "#fde047" : "#64748b") + '">' + (hot ? '<animate attributeName="opacity" values="1;.35;1" dur=".8s" repeatCount="indefinite"/>' : "") + '</rect>';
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
    if (type === "formula") return write(rest, false, instant);
    if (type === "steps") return parts.forEach(function (s, i) { write("\u2022 " + (i + 1) + ". " + s, false, instant); });
    if (kinds[type]) picture(kinds[type](parts));
    else if (type === "clipping") picture(clipping(rest));
    else if (type === "circuit") picture(circuit(rest));
    else if (/^(transfer|bode|slew|triangle|spikes)$/.test(type)) picture(curve(type));
  }

  /* ---- pop words and emoji bursts in the upper half ---- */
  function temp(css, text, ms) {
    var e = el("div", "position:fixed;pointer-events:none;z-index:26;" + css, text);
    document.body.appendChild(e);
    setTimeout(function () { e.remove(); }, ms);
  }
  function pop(t) {
    temp("left:5%;right:5%;top:30%;text-align:center;font:900 32px/1.15 Roboto,sans-serif;color:" + INK[Math.floor(Math.random() * INK.length)] +
      ";text-shadow:3px 3px 0 #0b1020,-2px -2px 0 #0b1020,2px -2px 0 #0b1020,-2px 2px 0 #0b1020;animation:wtslam 1.3s ease-out both", t, 1350);
  }
  function glyphs(t) {
    if (window.Intl && Intl.Segmenter) return Array.from(new Intl.Segmenter().segment(t), function (s) { return s.segment; }).filter(function (s) { return s.trim(); });
    return t.trim().split(/\s+/);
  }
  function burst(t) {
    var list = glyphs(t), n = Math.min(9, list.length * 3);
    for (var i = 0; i < n; i++) temp("left:" + (6 + (i * 83 / n) + Math.random() * 6) + "%;top:" + (12 + Math.random() * 30) + "%;font-size:" + (26 + Math.random() * 22) +
      "px;animation:wtfly 1.5s ease-out " + (i * .07) + "s both", list[i % list.length], 2300);
  }
  var EMOJI = [[/amplif/, "\uD83D\uDCE2"], [/gain/, "\uD83D\uDCC8"], [/input/, "\uD83D\uDCE5"], [/output/, "\uD83D\uDCE4"], [/volt/, "\u26A1"], [/current/, "\uD83D\uDD0C"],
    [/resist/, "\uD83D\uDEA7"], [/frequen|wave|sine/, "\uD83C\uDF0A"], [/feedback/, "\uD83D\uDD01"], [/noise/, "\uD83D\uDD0A"], [/temperature|warm|drift/, "\uD83C\uDF21\uFE0F"],
    [/speed|slew|fast/, "\uD83C\uDFCE\uFE0F"], [/error|offset/, "\uD83C\uDFAF"], [/supply|power/, "\uD83D\uDD0B"], [/limit|clip/, "\u26D4"], [/ideal|perfect|infinite/, "\u2728"],
    [/example|calculat/, "\uD83E\uDDEE"], [/remember|careful/, "\uD83E\uDDE0"]];

  /* ---- playing ---- */
  var BOARD = /^(write|draw|art|title|circle|strike)$/;
  function visual(c, instant) {
    var k = c.kind, t = c.text;
    if (k === "show") { clearBoard(); show(t); }
    else if (k === "mark" || k === "ring") mark(t);
    else if (k === "section") { head.textContent = t; boardHead.textContent = t; }
    else if (k === "title") { clearBoard(); write(t, true, instant); }
    else if (k === "write") write(t, false, instant);
    else if (k === "circle" || k === "strike") onBoard(t, k === "strike");
    else if (k === "clear") clearBoard();
    else if (k === "draw") draw(t, instant);
    else if (k === "art" && scenes[t]) picture('<svg viewBox="0 0 300 150" width="100%" style="max-height:22vh">' + scenes[t]() + '</svg>');
    else if (k === "pop" && !instant) pop(t);
    else if (k === "emoji" && !instant) burst(t);
  }
  function words(t) { return t.split(" ").length * 380 / rate; }
  /* the visual cues of one spoken line are spread across it, like cuts in a video */
  function schedule(list, line) {
    var urgent = /^(show|section|title|clear|mark|ring)$/;
    var later = list.filter(function (c) { return !urgent.test(c.kind); });
    list.forEach(function (c) { if (urgent.test(c.kind)) visual(c); });
    var up = list.some(function (c) { return BOARD.test(c.kind); }) || hasBoard();
    boardUp(up);
    if (!later.some(function (c) { return c.kind === "emoji" || c.kind === "pop"; })) {
      var low = line.toLowerCase();
      for (var i = 0; i < EMOJI.length; i++) if (EMOJI[i][0].test(low)) { later.push({ kind: "emoji", text: EMOJI[i][1] }); break; }
    }
    var step = Math.min(1700, words(line) * .8 / Math.max(1, later.length));
    later.forEach(function (c, i) {
      var item = { cue: c };
      item.timer = setTimeout(function () { pending.splice(pending.indexOf(item), 1); visual(c); }, 120 + i * step);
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
  function pause() { halt(); flush(true); setPlaying(false); }
  function play() { choices.innerHTML = ""; setPlaying(true); run(); }

  function run() {
    halt();
    flush(true);
    var list = [];
    while (at < cues.length && cues[at].kind !== "say" && cues[at].kind !== "ask") list.push(cues[at++]);
    fill.style.width = (100 * at / cues.length) + "%";
    if (at >= cues.length) { list.forEach(function (c) { visual(c, true); }); at = 0; lit = null; unbox(); boardUp(false); cap.textContent = "End of lecture \uD83C\uDF89"; burst("\uD83C\uDF89\uD83D\uDC4F\uD83C\uDF93"); setPlaying(false); return; }
    var c = cues[at], mine = "w" + (++token);
    cap.textContent = c.text;
    lift();
    schedule(list, c.text);
    window.wtVoiceDone = function (id, ok) {
      if (id !== mine || !playing) return;
      if (!ok) { silent = true; run(); return; }
      next(c);
    };
    if (silent || !window.WTVoice) {
      cap.textContent = "(No voice on this phone) " + c.text;
      timer = setTimeout(function () { next(c); }, 900 + words(c.text));
    } else window.WTVoice.speak(mine, c.text, rate);
  }
  function next(c) {
    at++;
    if (c.kind !== "ask") return run();
    pause();
    cap.textContent = "Your turn: " + c.text;
    pop("\uD83E\uDD14 Your turn!");
    while (cues[at] && cues[at].kind === "choice") cues[at++].text.split("|").forEach(function (o) {
      var right = o.trim()[0] === "*";
      var b = button(o.trim().replace(/^\*/, ""), function () {
        b.style.background = right ? "#15803d" : "#b91c1c";
        burst(right ? "\uD83C\uDF89\u2705" : "\uD83E\uDD14");
        if (right) cap.textContent = "Correct. Press Play to continue.";
      });
      choices.appendChild(b);
    });
    lift();
  }
  /* go back one spoken line and rebuild the screen as it was then */
  function back() {
    var i = at - 1;
    while (i > 0 && cues[i].kind !== "say") i--;
    var target = Math.max(0, i), from = target;
    while (from > 0 && cues[from].kind !== "show") from--;
    halt();
    flush(false);
    clearBoard();
    choices.innerHTML = "";
    for (var j = from; j < target; j++) if (cues[j].kind !== "say" && cues[j].kind !== "ask") visual(cues[j], true);
    at = target;
    while (at > 0 && cues[at - 1].kind !== "say" && cues[at - 1].kind !== "ask") at--;
    if (at < from) from = at;
    setPlaying(true);
    run();
  }

  /* the board sits on the player and together they take the lower half */
  function lift() {
    var h = bar.offsetHeight + 12;
    board.style.bottom = h + "px";
    board.style.height = Math.max(150, window.innerHeight * .5 - h) + "px";
  }
  /* controls fade out after 5 seconds of playing and come back on a tap */
  function hide() {
    [track, head, row].forEach(function (e) { e.style.display = "none"; });
    lift();
  }
  function wake() {
    clearTimeout(hideTimer);
    if (!row) return;
    track.style.display = "block";
    row.style.display = "flex";
    head.style.display = board.style.visibility === "visible" ? "none" : "block";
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
    bar = el("div", "display:none;position:fixed;left:6px;right:6px;bottom:6px;z-index:22;padding:8px 11px;border-radius:16px;background:#0f1720;border:1px solid rgba(167,139,250,.4);color:#e2e8f0;font:14px/1.4 Roboto,sans-serif");
    board = el("div", "position:fixed;left:4px;right:4px;bottom:100px;z-index:21;display:flex;flex-direction:column;box-sizing:border-box;border:7px solid #8b5a2b;border-bottom-width:11px;border-radius:14px;" +
      "background:linear-gradient(165deg,#14443a,#0c2b27);visibility:hidden;transform:translateY(120%);transition:transform .28s cubic-bezier(.2,.9,.3,1.1),visibility .28s");
    var top = el("div", "display:flex;justify-content:space-between;align-items:center;padding:4px 10px 0;font:800 12px Roboto,sans-serif;color:#99f6e4");
    boardHead = el("span");
    top.append(boardHead, el("span", "font-size:20px;animation:wtbob 1.2s ease-in-out infinite", "\uD83D\uDC68\u200D\uD83C\uDFEB"));
    vis = el("div", "display:none;flex:0 0 auto;max-height:64%;overflow:hidden;padding:2px 9px;align-items:center");
    notes = el("div", "flex:1;min-height:0;overflow:auto;padding:4px 11px 6px");
    board.append(top, vis, notes);
    track = el("div", "height:3px;border-radius:3px;background:rgba(255,255,255,.12);margin-bottom:5px");
    fill = el("div", "height:100%;width:0;border-radius:3px;background:#a78bfa");
    track.appendChild(fill);
    head = el("div", "font-weight:700;color:#c4b5fd");
    cap = el("div", "max-height:4.2em;overflow:auto;margin-bottom:6px");
    choices = el("div", "display:flex;gap:6px;flex-wrap:wrap;margin-bottom:6px");
    row = el("div", "display:flex;gap:4px;flex-wrap:wrap");
    var prev = button("\u21BA", back);
    playBtn = button("Pause", function () { if (playing) pause(); else play(); }, true);
    var speed = button("1x", function () { rate = rate >= 1.5 ? 0.75 : rate + 0.25; speed.textContent = rate + "x"; if (playing) run(); });
    var sound = button("\u2328\uFE0F\uD83D\uDD0A", function () { sfx = !sfx; sound.textContent = sfx ? "\u2328\uFE0F\uD83D\uDD0A" : "\u2328\uFE0F\uD83D\uDD07"; });
    var voice = button("Voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); });
    var close = button("Close", function () { pause(); at = 0; lit = null; unbox(); clearBoard(); boardUp(false); choices.innerHTML = ""; head.textContent = ""; document.body.style.paddingBottom = ""; bar.style.display = "none"; startBtn.style.display = ""; });
    [prev, playBtn, speed, sound, voice, close].forEach(function (b) { row.appendChild(b); });
    [track, head, cap, choices, row].forEach(function (e) { bar.appendChild(e); });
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
