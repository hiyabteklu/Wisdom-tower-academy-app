/* Wisdom Tower lecture player: plays a .wtl lesson as a full-screen, scrollable animated video with window.WTVoice.
 * Commands: docs/PLAN_2026-12-26_LECTURE_V3.md. "#@" lines are commands that older app versions ignore.
 * The note is hidden while the lecture is open. The stage lives in a shadow root, so the app's glass script
 * (AppBackdrop) never walks or repaints it, and it is see-through, so the app's chosen background shows.
 * Scenes are never removed: the student can scroll back to the start while it plays or after it ends.
 * New content is brought to the middle of the screen. Controls appear only on touch (or when paused).
 * Speed rule for weak phones: no per-frame loop; animate only transform/opacity; off-screen drawings are paused. */
(function () {
if (window.wtLectureInit) return;
var beats = [], at = 0, built = -1, playing = false, waiting = false, ended = false, following = true;
var lo = 0, hi = -1, held = null, sums = null, loader = null, loadTimer = 0, capTimer = 0;
var peak = 0, token = 0, rate = 1, silent = false, sfx = true, began = 0, timer = 0, clock = 0, hideTimer = 0, frame = 0;
var quizEl = null, quizTick = 0, mid, wtListenMode = false, listenBtn;
var host, ui, stage, scroller, lesson, hud, top1, fill, knob, nowT, allT, playBtn, liveBtn, note1, startBtn, watcher;
var pending = [], audio = null, out = null, noise = null, box = null, variant = 0, dragging = false;
var scenes = window.wtArtScenes = {};
var INK = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac", "#c4b5fd", "#fdba74"];
var NAMES = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", red: "#f87171", violet: "#c4b5fd", orange: "#fdba74", white: "#e2e8f0", grey: "#94a3b8" };
var NOTE_FONT = "font-family:var(--wt-content-font-family,'WT Tinos',serif);font-style:var(--wt-content-font-style,italic);";

function el(tag, cls, text) {
  var e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text) e.textContent = text;
  return e;
}
function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;"); }
function rich(text) {
  try { return window.WTRich.render(text); } catch (e) { return esc(text); }
}

/* ---- the lesson as beats: one spoken line and the commands that come before it ---- */
/* the key sentence of a line, for lines a lesson gave no board text */
function keyPoint(text) {
  var best = text.split(/(?<=[.!?])\s+/).sort(function (a, b) { return b.length - a.length; })[0];
  return best.length > 80 ? best.slice(0, best.lastIndexOf(" ", 80)) + "\u2026" : best;
}
function parse(src) {
  var list = [], pre = [], section = "";
  function push(kind, text) {
    var b = { pre: pre, kind: kind, text: text, section: section, choices: [], mark: false };
    b.mark = pre.some(function (c) { return c.kind === "title"; });
    b.dur = text ? 0.9 + text.length / 14 : 1.5;
    if (kind === "say" && !pre.some(function (c) { return /^(write|tex|draw|art|pop|recap)$/.test(c.kind); })) pre.push({ kind: "write", text: "\u2022 " + keyPoint(text) });
    list.push(b);
    pre = [];
  }
  String(src).split("\n").forEach(function (raw) {
    var l = raw.trim(), m = l.match(/^(?:#@(\w+)|@(show|draw|ask))(?:\s+(.*))?$/);
    if (m) {
      var kind = m[1] || m[2], text = m[3] || "";
      if (kind === "ask") push("ask", text);
      else if (kind === "choice") { if (list.length) list[list.length - 1].choices = list[list.length - 1].choices.concat(text.split("|")); }
      else { if (kind === "section") section = text; pre.push({ kind: kind, text: text }); }
    } else if (l && l[0] !== "#") push("say", l);
  });
  if (pre.length) push("end", "");
  return list;
}

/* ---- short, punchy sounds, made in code ---- */
function initAudio() {
  try {
    if (!audio) {
      audio = new (window.AudioContext || window.webkitAudioContext)();
      var comp = audio.createDynamicsCompressor();
      out = audio.createGain();
      out.gain.value = 0.6;
      out.connect(comp); comp.connect(audio.destination);
      noise = audio.createBuffer(1, Math.floor(audio.sampleRate * 0.5), audio.sampleRate);
      var d = noise.getChannelData(0);
      for (var i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    }
    audio.resume();
  } catch (e) { audio = null; }
}
function env(g, t, len, vol, attack) {
  g.gain.setValueAtTime(0.001, t);
  g.gain.linearRampToValueAtTime(vol, t + (attack || 0.004));
  g.gain.exponentialRampToValueAtTime(0.001, t + len);
}
function hiss(delay, from, to, len, vol, type, attack, q) {
  var t = audio.currentTime + delay, s = audio.createBufferSource(), f = audio.createBiquadFilter(), g = audio.createGain();
  s.buffer = noise;
  f.type = type || "bandpass";
  if (q) f.Q.value = q;
  f.frequency.setValueAtTime(from, t);
  f.frequency.exponentialRampToValueAtTime(to, t + len);
  env(g, t, len, vol, attack);
  s.connect(f); f.connect(g); g.connect(out);
  s.start(t); s.stop(t + len);
}
function tone(delay, from, to, len, vol, wave) {
  var t = audio.currentTime + delay, o = audio.createOscillator(), g = audio.createGain();
  o.type = wave || "sine";
  o.frequency.setValueAtTime(from, t);
  o.frequency.exponentialRampToValueAtTime(to, t + len);
  env(g, t, len, vol);
  o.connect(g); g.connect(out);
  o.start(t); o.stop(t + len);
}
/* Dry, short, mostly noise: the owner picked each one by ear. A name that is not here ("thud", "urgent") is silent. */
var SOUNDS = {
  tick: function (d) { hiss(d, 2600, 2200, 0.012, 0.09, "bandpass", 0.001, 4); },
  click: function (d) { hiss(d, 1700, 1500, 0.016, 0.22, "bandpass", 0.002, 2.5); },
  pop: function (d) { hiss(d, 500, 1400, 0.05, 0.18, "bandpass", 0.02, 3); },
  whoosh: function (d) { hiss(d, 250, 1500, 0.24, 0.11, "lowpass", 0.13); },
  swipe: function (d) { hiss(d, 1400, 350, 0.16, 0.14, "lowpass", 0.05); },
  punch: function (d) { tone(d, 150, 55, 0.12, 0.36); hiss(d, 1600, 400, 0.035, 0.13, "lowpass"); },
  zap: function (d) { hiss(d, 1900, 1700, 0.014, 0.08, "bandpass", 0.001, 3); hiss(d + 0.055, 2600, 2300, 0.014, 0.07, "bandpass", 0.001, 3); },
  ding: function (d) { hiss(d, 1500, 1500, 0.014, 0.14, "bandpass", 0.002, 5); hiss(d + 0.07, 2100, 2100, 0.02, 0.14, "bandpass", 0.002, 8); },
  riser: function (d) { hiss(d, 180, 900, 0.3, 0.1, "lowpass", 0.25); },
  wrong: function (d) { hiss(d, 700, 300, 0.04, 0.22, "lowpass", 0.002); hiss(d + 0.1, 600, 250, 0.05, 0.18, "lowpass", 0.002); },
  win: function (d) { hiss(d, 1200, 1200, 0.02, 0.18, "bandpass", 0.002, 5); hiss(d + 0.09, 2000, 2000, 0.03, 0.24, "bandpass", 0.002, 6); },
  count: function (d) { hiss(d, 700, 600, 0.025, 0.3, "bandpass", 0.002, 3); }
};
function sound(name, delay) {
  if (!sfx || !audio || !SOUNDS[name]) return;
  try { SOUNDS[name](delay || 0); } catch (e) { sfx = false; }
}

/* ---- drawings made by code, so they work offline ---- */
function path(d, color, extra) {
  return '<path d="' + d + '" fill="none" stroke="' + (color || "#e2e8f0") + '" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" pathLength="100" stroke-dasharray="100" style="animation:wtdraw .9s ease-out both" ' + (extra || "") + '/>';
}
function label(x, y, t, color) { return '<text x="' + x + '" y="' + y + '" fill="' + (color || "#94a3b8") + '" font-size="11" font-weight="700">' + t + '</text>'; }
function svg(body, h) { return '<svg viewBox="0 0 300 ' + (h || 130) + '" width="100%" style="display:block;max-height:52vh;overflow:visible">' + body + '</svg>'; }
function runner(d, color, dur) { return '<circle r="4" fill="' + color + '"><animateMotion path="' + d + '" dur="' + (dur || 2) + 's" repeatCount="indefinite"/></circle>'; }
function part(x, y, name, cap) {
  var shape = cap ? path("M" + x + " " + y + "h13M" + (x + 13) + " " + (y - 8) + "v16M" + (x + 21) + " " + (y - 8) + "v16M" + (x + 21) + " " + y + "h13")
    : path("M" + x + " " + y + "l4 0 3-6 6 12 6-12 6 12 3-6 6 0");
  return shape + label(x + 10, y - 10, name, "#67e8f9");
}
function ground(x, y) { return path("M" + x + " " + y + "v8M" + (x - 8) + " " + (y + 8) + "h16M" + (x - 4) + " " + (y + 12) + "h8"); }
/* small signal pictures under a circuit: what goes in and what comes out */
function signal(x, kind, amp) {
  var y = 172;
  if (kind === "sine") return "M" + x + " " + y + "q14 " + -2 * amp + " 28 0q14 " + 2 * amp + " 28 0q14 " + -2 * amp + " 28 0q14 " + 2 * amp + " 28 0";
  if (kind === "flip") return signal(x, "sine", -amp);
  if (kind === "square") return "M" + x + " " + (y + amp) + "v" + -2 * amp + "h28v" + 2 * amp + "h28v" + -2 * amp + "h28v" + 2 * amp + "h28";
  if (kind === "triangle") return "M" + x + " " + (y - amp) + "l28 " + 2 * amp + " 28 " + -2 * amp + " 28 " + 2 * amp + " 28 " + -2 * amp;
  var d = "M" + x + " " + y;
  for (var i = 0; i < 4; i++) d += "v" + (i % 2 ? amp : -amp) + "q2 " + (i % 2 ? -amp : amp) + " 12 " + (i % 2 ? -amp : amp) + "h16";
  return d;
}
var SIGNALS = { follower: ["sine", 12, "sine", 12, "same size, same way up"], noninverting: ["sine", 7, "sine", 20, "bigger, same way up"],
  inverting: ["sine", 7, "flip", 20, "bigger and upside down"], summer: ["sine", 8, "flip", 20, "added, then flipped"],
  subtractor: ["sine", 7, "sine", 18, "only the difference grows"], integrator: ["square", 14, "triangle", 16, "square in, triangle out"],
  differentiator: ["square", 14, "spike", 18, "square in, spikes out"] };
function circuit(type) {
  var s = '<path d="M150 30L210 65L150 100Z" fill="#155e75" opacity=".55"/>' + path("M150 30L210 65L150 100Z", "#a5f3fc") + label(155, 52, "\u2212", "#fff") + label(155, 86, "+", "#fff") + path("M210 65H265") + label(268, 69, "Vo", "#fff");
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
  var w = SIGNALS[type];
  if (!w) return svg(s);
  var a = signal(14, w[0], w[1]), b = signal(174, w[2], w[3]);
  s += runner("M210 65H265", "#f9a8d4", 1.2) + path(a, "#fde047") + path(b, "#f9a8d4") + runner(a, "#fde047", 2.4) + runner(b, "#f9a8d4", 2.4) +
    label(14, 140, "IN", "#fde047") + label(174, 140, "OUT", "#f9a8d4") + path("M135 172H163M155 165L164 172L155 179", "#67e8f9") +
    '<text x="150" y="212" text-anchor="middle" fill="#67e8f9" font-size="13" font-weight="800">' + w[4] + '</text>';
  return svg(s, 218);
}
function curve(type) {
  var i, a = "", b = "";
  if (type === "transfer") {
    var t = "M20 108H142L158 22H280";
    return svg(path("M20 65H280M150 10V120", "#475569") + path(t, "#22d3ee") + runner(t, "#fde047", 2.5) + label(200, 18, "+Vsat") + label(30, 122, "\u2212Vsat") + label(262, 78, "Vd") + label(156, 14, "Vo"));
  }
  if (type === "bode") return svg(path("M40 10V110H285", "#475569") + path("M40 25H90L250 110", "#22d3ee") + runner("M40 25H90L250 110", "#fde047", 3) + label(4, 28, "10\u2075") + label(22, 112, "1") + label(78, 124, "10 Hz") + label(232, 124, "1 MHz") + label(170, 55, "\u221220 dB/decade"));
  for (i = 0; i <= 240; i += 4) a += (i ? "L" : "M") + (30 + i) + " " + (65 - 45 * Math.sin(i / 120 * Math.PI * 2));
  if (type === "slew") {
    var lim = "M30 65L60 35L120 95L180 35L240 95L270 65";
    return svg(path(a, "#64748b") + path(lim, "#f87171") + runner(a, "#e2e8f0", 3) + runner(lim, "#f87171", 3) + label(30, 14, "wanted sine") + label(170, 14, "slew limited", "#f87171"));
  }
  a = "M30 45H90V15H150V45H210V15H270V45";
  b = type === "spikes" ? "M30 95H89V72L97 95H149V118L157 95H209V72L217 95H269V118L272 110" : "M30 110L90 75L150 110L210 75L270 110";
  return svg(path(a, "#94a3b8") + path(b, "#22d3ee") + runner(a, "#e2e8f0", 3) + runner(b, "#fde047", 3) + label(2, 34, "in") + label(2, 98, "out"));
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
/* the free drawing kit, canvas 300x180, strokes appear one after another. Items split by ";":
 * line|arrow|flow x1 y1 x2 y2 [colour], rect x y w h [colour [label]], circle x y r [colour [label]],
 * curve x1 y1 cx cy x2 y2 [colour], wave x y width amp cycles [colour], res|cap x y [colour [name]], ground x y,
 * text x y [colour] words */
function sketch(spec) {
  var count = { line: 4, arrow: 4, flow: 4, rect: 4, circle: 3, curve: 6, wave: 5, res: 2, cap: 2, ground: 2, text: 2 };
  var body = "", n = 0;
  spec.split(";").forEach(function (item) {
    var w = item.trim().split(/\s+/), k = w.shift();
    if (!count[k]) return;
    var v = w.splice(0, count[k]).map(Number);
    if (v.length < count[k] || v.some(isNaN)) return;
    var c = NAMES[w[0]] ? NAMES[w.shift()] : "#e2e8f0", words = esc(w.join(" ")), delay = (n++ * 0.22).toFixed(2);
    var stroke = function (d) { return path(d, c).replace(".9s ease-out both", ".5s ease-out " + delay + "s both"); };
    var text = function (x, y, anchor) {
      return words ? '<text x="' + x + '" y="' + y + '" fill="' + c + '" font-size="12" font-weight="700" text-anchor="' + anchor + '" style="animation:wtin .3s ease-out ' + delay + 's both">' + words + '</text>' : "";
    };
    var x = v[0], y = v[1];
    if (k === "line") body += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3]);
    else if (k === "arrow") {
      var a = Math.atan2(v[3] - y, v[2] - x), tip = function (s) { return (v[2] - 9 * Math.cos(a + s)).toFixed(1) + " " + (v[3] - 9 * Math.sin(a + s)).toFixed(1); };
      body += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3] + "M" + tip(0.5) + "L" + v[2] + " " + v[3] + "L" + tip(-0.5));
    } else if (k === "flow") body += '<path class="live" d="M' + x + " " + y + "L" + v[2] + " " + v[3] + '" stroke="' + c + '" stroke-width="3" stroke-dasharray="8 6" fill="none"/>';
    else if (k === "rect") body += stroke("M" + x + " " + y + "h" + v[2] + "v" + v[3] + "h" + -v[2] + "Z") + text(x + v[2] / 2, y + v[3] / 2 + 4, "middle");
    else if (k === "circle") body += stroke("M" + (x - v[2]) + " " + y + "a" + v[2] + " " + v[2] + " 0 1 0 " + 2 * v[2] + " 0a" + v[2] + " " + v[2] + " 0 1 0 " + -2 * v[2] + " 0") + text(x, y + 4, "middle");
    else if (k === "curve") body += stroke("M" + x + " " + y + "Q" + v[2] + " " + v[3] + " " + v[4] + " " + v[5]);
    else if (k === "wave") {
      var d = "", steps = Math.min(400, Math.max(20, Math.round(v[4] * 24)));
      for (var i = 0; i <= steps; i++) d += (i ? "L" : "M") + (x + v[2] * i / steps).toFixed(1) + " " + (y - v[3] * Math.sin(i / steps * v[4] * 2 * Math.PI)).toFixed(1);
      body += stroke(d);
    } else if (k === "res") body += stroke("M" + x + " " + y + "l4 0 3-6 6 12 6-12 6 12 3-6 6 0") + text(x + 17, y - 10, "middle");
    else if (k === "cap") body += stroke("M" + x + " " + y + "h13M" + (x + 13) + " " + (y - 8) + "v16M" + (x + 21) + " " + (y - 8) + "v16M" + (x + 21) + " " + y + "h13") + text(x + 17, y - 12, "middle");
    else if (k === "ground") body += stroke("M" + x + " " + y + "v8M" + (x - 8) + " " + (y + 8) + "h16M" + (x - 4) + " " + (y + 12) + "h8");
    else body += text(x, y, "start");
  });
  return svg(body, 180);
}
/* "label | 1,4,9,16 | second label | 2,2,3" : line graph, the lines draw themselves */
function plot(p) {
  var lines = [], i;
  for (i = 0; i + 1 < p.length; i += 2) lines.push([p[i], p[i + 1].split(",").map(Number).filter(function (x) { return !isNaN(x); })]);
  var all = [0];
  lines.forEach(function (l) { all = all.concat(l[1]); });
  var lo = Math.min.apply(null, all), hi = Math.max.apply(null, all), span = hi - lo || 1;
  function y(v) { return 125 - (v - lo) / span * 105; }
  var s = path("M30 12V128M30 " + y(0) + "H290", "#475569") + label(2, 20, String(hi)) + label(2, 128, String(lo));
  lines.forEach(function (l, j) {
    var c = INK[j % INK.length], d = "";
    l[1].forEach(function (v, k) { d += (k ? "L" : "M") + (30 + k * 255 / Math.max(1, l[1].length - 1)).toFixed(1) + " " + y(v).toFixed(1); });
    s += path(d, c) + label(40 + j * 100, 142, esc(l[0]), c);
  });
  return svg(s, 146);
}
/* text drawings: parts are split by "|" */
function card(t, i, extra) {
  return '<span style="display:inline-block;padding:11px 14px;border-radius:14px;font:700 15px/1.3 Roboto,sans-serif;color:#06121f;text-align:center;background:' + INK[i % INK.length] +
    ';animation:wtbounce .55s cubic-bezier(.2,1.5,.4,1) ' + (i * 0.3) + 's both;' + (extra || "") + '">' + esc(t) + '</span>';
}
function wrap(body) { return '<div style="display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:8px">' + body + '</div>'; }
function arrow(i, a) { return '<b class="ink" style="font-size:20px;animation:wtin .3s ease-out ' + (i * 0.3) + 's both">' + (a || "\u279C") + '</b>'; }
function caption(t) { return t ? '<div class="soft" style="text-align:center;font:700 15px Roboto,sans-serif;margin-top:10px">' + esc(t) + '</div>' : ""; }
function flowCards(p) { return p.map(function (t, i) { return (i ? arrow(i) : "") + card(t, i); }).join(""); }
/* a story: big icons on round stages, one after another */
function story(p, saying) {
  return wrap(p.map(function (t, i) {
    var w = t.split(" "), icon = w.shift();
    return (i ? arrow(i) : "") + '<div style="width:86px;text-align:center;animation:wtbounce .6s cubic-bezier(.2,1.6,.4,1) ' + (i * 0.35) + 's both">' +
      '<div style="width:68px;height:68px;margin:0 auto 6px;border-radius:50%;border:3px solid ' + INK[i % INK.length] + ';font-size:36px;line-height:62px">' + esc(icon) + '</div>' +
      '<div class="ink" style="font:700 13px/1.3 Roboto,sans-serif">' + esc(w.join(" ")) + '</div></div>';
  }).join("")) + caption(saying);
}
function ticked(p) {
  return p.map(function (t, i) {
    t = t.trim();
    var bad = /^x\s+/.test(t), words = t.replace(/^(x|ok)\s+/, "");
    return '<div style="display:flex;gap:9px;justify-content:center;align-items:flex-start;margin:9px 0;animation:wtrise .45s cubic-bezier(.2,1.4,.4,1) ' + (i * 0.35) + 's both"><b style="color:' + (bad ? "#f87171" : "#86efac") + '">' +
      (bad ? "\u2716" : "\u2714") + '</b><span class="ink" style="' + NOTE_FONT + 'font-size:18px;line-height:1.4">' + rich(words) + '</span></div>';
  }).join("");
}
var kinds = {
  flow: function (p) { return wrap(flowCards(p)); },
  cycle: function (p) { return wrap(flowCards(p) + arrow(p.length, "\u21BB")); },
  /* "vs": two sides slide in from left and right: "Title: point; point | Title: point; point" */
  vs: function (p) {
    return '<div style="display:flex;gap:6px;align-items:stretch">' + p.map(function (t, i) {
      var s = t.split(":"), title = s.shift();
      return (i ? '<b style="align-self:center;color:#fde047;font:900 16px Roboto,sans-serif;animation:wtin .4s ease-out .4s both">VS</b>' : "") +
        '<div style="flex:1;border:2px solid ' + INK[i * 2 % INK.length] + ';border-radius:12px;padding:10px 8px;text-align:center;animation:' + (i ? "wtright" : "wtleft") + ' .45s cubic-bezier(.2,1.4,.4,1) ' + (i * 0.2) + 's both">' +
        '<div style="font:800 15px Roboto,sans-serif;color:' + INK[i * 2 % INK.length] + '">' + esc(title) + '</div>' +
        s.join(":").split(";").map(function (x, j) { return '<div class="ink" style="font:600 14px/1.35 Roboto,sans-serif;margin-top:6px;animation:wtin .3s ease-out ' + (0.6 + j * 0.35) + 's both">' + esc(x.trim()) + '</div>'; }).join("") + '</div>';
    }).join("") + '</div>';
  },
  /* "label=value | label=value": a bar race */
  bars: function (p) {
    var v = p.map(function (t) { var s = t.split("="); return [s[0].trim(), s[1] || "0", parseFloat(s[1]) || 0]; });
    var max = Math.max.apply(null, v.map(function (x) { return Math.abs(x[2]); })) || 1;
    return v.map(function (x, i) {
      return '<div class="ink" style="display:flex;align-items:center;gap:6px;margin:8px 0;font:700 12px Roboto,sans-serif"><span style="width:32%;text-align:right">' + esc(x[0]) + '</span><span style="flex:1"><span style="display:block;height:20px;border-radius:6px;width:' +
        Math.max(3, 100 * Math.abs(x[2]) / max) + '%;background:' + INK[i % INK.length] + ';transform-origin:left;animation:wtgrow .9s ease-out ' + (i * 0.3) + 's both"></span></span><span style="width:22%">' + esc(x[1]) + '</span></div>';
    }).join("");
  },
  big: function (p) {
    return '<div style="text-align:center"><div style="font:900 42px/1.15 Roboto,sans-serif;color:#fde047;animation:wtslam .45s ease-out both">' + esc(p[0]) + '</div>' + caption(p.slice(1).join(" ")) + '</div>';
  },
  eq: function (p) {
    return wrap(p.map(function (t, i) { return /^[=+\u2212\u00d7\u00f7]$/.test(t) ? arrow(i, t) : card(t, i, "font-size:18px;font-family:serif"); }).join(""));
  },
  /* "a ; b ; c | 1 ; 2 ; 3": rows split by "|", cells by ";", first row is the head */
  table: function (p) {
    return '<table class="ink" style="width:100%;border-collapse:collapse;text-align:center;font:600 14px/1.35 Roboto,sans-serif">' + p.map(function (row, i) {
      return '<tr style="animation:wtleft .35s ease-out ' + (i * 0.25) + 's both">' + row.split(";").map(function (c) {
        return '<td style="padding:8px 5px;border-bottom:1px solid rgba(148,163,184,.35);' + (i ? "" : "color:#67e8f9;font-weight:800") + '">' + rich(c.trim()) + '</td>';
      }).join("") + '</tr>';
    }).join("") + '</table>';
  },
  /* "good point | x bad point" */
  check: ticked,
  /* "label | 0..100" */
  gauge: function (p) {
    var v = Math.max(0, Math.min(100, parseFloat(p[1]) || 50));
    return svg(path("M70 112A80 80 0 0 1 230 112", "#475569", 'style="stroke-width:14"') + '<path d="M70 112A80 80 0 0 1 230 112" fill="none" stroke="#f472b6" stroke-width="14" pathLength="100" stroke-dasharray="' + v + ' 100"/>' +
      '<g style="transform-origin:150px 112px;transform:rotate(' + (v * 1.8 - 90) + 'deg)"><g style="transform-origin:150px 112px;animation:wtneedle 1.1s ease-out"><path d="M150 112V48" stroke="#fde047" stroke-width="4" stroke-linecap="round"/></g></g>' +
      '<circle cx="150" cy="112" r="7" fill="#e2e8f0"/><text x="150" y="128" text-anchor="middle" fill="#e2e8f0" font-size="12" font-weight="700">' + esc(p[0]) + '</text>');
  },
  /* 8-pin chip: "2,3 | the two inputs" */
  pins: function (p) {
    var on = (p[0] || "").split(","), names = ["null", "\u2212 in", "+ in", "\u2212V", "null", "out", "+V", "n.c."];
    var s = '<rect x="105" y="8" width="90" height="112" rx="8" fill="#1e293b" stroke="#94a3b8" stroke-width="2"/><path d="M140 8a10 10 0 0 0 20 0" fill="#475569"/><text x="150" y="70" text-anchor="middle" fill="#e2e8f0" font-size="16" font-weight="800">741</text>';
    for (var i = 0; i < 8; i++) {
      var left = i < 4, y = 26 + (left ? i : 7 - i) * 26, hot = on.indexOf(String(i + 1)) >= 0, x = left ? 89 : 195;
      s += '<rect x="' + x + '" y="' + (y - 7) + '" width="16" height="14" rx="2" fill="' + (hot ? "#fde047" : "#64748b") + '">' + (hot ? '<animate attributeName="opacity" values="1;.3;1" dur=".9s" repeatCount="indefinite"/>' : "") + '</rect>';
      if (hot) s += runner(left ? "M40 " + y + "H105" : "M195 " + y + "H260", "#fde047", 1.3);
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
    var a = wave(o.in, 1), b = wave(o.out, /invert/.test(p[0]) ? -1 : 1);
    return svg(path("M15 65H285M20 8V122", "#475569") + path(a, "#fde047") + path(b, "#f472b6") + runner(a, "#fde047", 3) + runner(b, "#f472b6", 3) +
      label(26, 14, "IN", "#fde047") + label(46, 14, "OUT", "#f472b6")) + caption(p[1]);
  }
};

/* ---- putting things on the screen ---- */
function add(node) {
  box.appendChild(node);
  follow(node);
  return node;
}
/* bring what is new to the middle of the screen; the whole beat if it fits */
function follow(node) {
  if (!following || !box || box.classList.contains("still")) return;
  var beat = box;
  cancelAnimationFrame(frame);
  frame = requestAnimationFrame(function () {
    if (!following || !node.isConnected) return;
    var v = scroller.getBoundingClientRect(), r = beat.getBoundingClientRect();
    if (r.height > v.height * 0.75) r = node.getBoundingClientRect();
    var top = scroller.scrollTop + r.top - v.top - Math.max(12, (v.height - r.height) / 2);
    scroller.scrollTo({ top: Math.max(0, top), behavior: "smooth" });
  });
}
function moving() { return !box.classList.contains("still"); }
/* each new thing enters its own way, with its own sound */
var ENTER = [["wtzoom", "pop"], ["wtrise", "whoosh"], ["wtflip", "swipe"], ["wtbounce", "pop"]];
function enter(node) {
  if (!moving()) return;
  var e = ENTER[variant++ % ENTER.length];
  node.style.animation = e[0] + " .55s cubic-bezier(.2,1.4,.4,1) both";
  sound(e[1]);
}
/* words jump in one after another; a formula counts as one word */
function reveal(root) {
  var walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT), list = [], n;
  while ((n = walk.nextNode())) if (n.data.trim() && !n.parentElement.closest(".katex")) list.push(n);
  list.forEach(function (t) {
    var f = document.createDocumentFragment();
    t.data.split(/(\s+)/).forEach(function (w) {
      if (w) f.appendChild(/\S/.test(w) ? el("span", "w", w) : document.createTextNode(w));
    });
    t.parentNode.replaceChild(f, t);
  });
  Array.prototype.forEach.call(root.querySelectorAll(".katex"), function (k) { k.classList.add("w"); });
  Array.prototype.forEach.call(root.querySelectorAll(".w"), function (w, i) { w.style.animationDelay = (i * 0.09).toFixed(2) + "s"; });
}
function write(text) {
  if (text.charAt(0) === "\u2022") text = text.slice(1).trim();
  var holder = el("div", "line");
  var mark = holder.appendChild(el("i", "dash"));
  mark.style.background = INK[box.childNodes.length % INK.length];
  var body = holder.appendChild(el("div", "wtline"));
  body.innerHTML = rich(text);
  if (moving()) reveal(body);
  add(holder);
  if (moving()) sound("click");
}
function tex(src) {
  var d = el("div", "tex wtline");
  try { d.innerHTML = window.katex.renderToString(src, { displayMode: true, throwOnError: false }); } catch (e) { d.textContent = src; }
  add(d);
  if (moving()) { d.style.animation = "wtzoom .5s cubic-bezier(.2,1.5,.4,1) both,wtglow 1.6s ease-out .4s"; sound("swipe"); sound("ding", 0.3); }
}
function title(t) {
  var d = el("div", "title");
  t.split(/\s+/).forEach(function (w, i) {
    var s = d.appendChild(el("span", "", w));
    if (moving()) s.style.animation = "wtslam .4s cubic-bezier(.2,1.5,.4,1) " + (i * 0.11) + "s both";
    d.appendChild(document.createTextNode(" "));
  });
  d.appendChild(el("i"));
  add(d);
  if (moving()) { sound("riser"); sound("thud", 0.24); }
}
/* key words punch in and the screen kicks */
function pop(t) {
  var d = add(el("div", "pop", t));
  if (!moving()) return;
  d.style.animation = "wtslam .42s cubic-bezier(.2,1.6,.4,1) both,wtpulse 1.1s ease-in-out .5s 2";
  box.style.animation = "none";
  void box.offsetWidth;
  box.style.animation = "wtshake .25s .2s";
  sound("punch", 0.12);
}
function emoji(t) {
  var d = add(el("div", "emoji", t));
  if (!moving()) return;
  d.style.animation = "wtbounce .7s cubic-bezier(.2,1.6,.4,1) both";
  sound("pop");
}
function watch(d) { if (watcher) watcher.observe(d); }
function picture(html) {
  var d = el("div", "pic");
  d.innerHTML = html;
  if (moving()) {
    /* the strokes are drawn one after another, like a hand drawing */
    Array.prototype.forEach.call(d.querySelectorAll("path[pathLength]"), function (p, i) {
      if (!parseFloat(p.style.animationDelay)) p.style.animationDelay = Math.min(2.4, i * 0.09).toFixed(2) + "s";
    });
  }
  add(d);
  watch(d);
  if (moving()) {
    enter(d);
    var strokes = Math.min(8, d.querySelectorAll("path[pathLength],table tr,div>span").length);
    for (var i = 1; i < strokes; i++) sound(d.querySelector("svg") ? "tick" : "click", 0.2 * i);
    if (d.querySelector(".live,animate,animateMotion")) sound("zap", 0.2);
  }
  return d;
}
/* circle by hand, underline or cross out an earlier line that holds these words */
function onBoard(q, how) {
  var all = lesson.querySelectorAll(".wtline");
  for (var i = all.length - 1; i >= 0; i--) {
    if (!q || all[i].textContent.toLowerCase().indexOf(q.toLowerCase()) < 0) continue;
    var t = all[i];
    if (how === "strike") t.style.textDecoration = "line-through 2px #f87171";
    else if (!t.querySelector(".hand")) {
      var s = el("div", "hand");
      s.innerHTML = '<svg viewBox="0 0 100 40" preserveAspectRatio="none" width="100%" height="100%">' +
        path(how === "underline" ? "M3 37Q40 33 97 36" : "M60 3C20 0 2 9 3 21C4 35 40 39 66 37C92 35 99 27 97 18C95 7 74 2 46 4", "#fde047") + '</svg>';
      t.appendChild(s);
      if (moving()) sound("swipe");
    }
    if (moving()) follow(t);
    return;
  }
}
/* camera move: push in on the last drawing */
function zoom() {
  var all = lesson.querySelectorAll(".pic,.tex"), d = all[all.length - 1];
  if (!d || !moving()) return;
  follow(d);
  d.style.animation = "none";
  void d.offsetWidth;
  d.style.animation = "wtfocus 1.8s ease-in-out";
  sound("riser");
}
function draw(spec) {
  var type = spec.split(" ")[0], rest = spec.slice(type.length).trim();
  var parts = rest.split("|").map(function (s) { return s.trim(); });
  if (type === "formula") return write(rest);
  if (type === "steps") return parts.forEach(function (s, i) { write("\u2022 " + (i + 1) + ". " + s); });
  if (type === "story") {
    var saying = parts.length > 1 && !/[^\x00-\u2000]/.test(parts[parts.length - 1]) ? parts.pop() : "";
    return picture(story(parts, saying));
  }
  if (kinds[type]) picture(kinds[type](parts));
  else if (type === "sketch") picture(sketch(rest));
  else if (type === "plot") picture(plot(parts));
  else if (type === "clipping") picture(clipping(rest));
  else if (type === "circuit") picture(circuit(rest));
  else if (/^(transfer|bode|slew|triangle|spikes)$/.test(type)) picture(curve(type));
}
function visual(c) {
  var k = c.kind, t = c.text;
  if (k === "question" && wtListenMode) return;
  if (k === "question") { add(el("div", "question", t)); choices(c.beat); if (moving()) { openQuiz(c.beat); sound("riser"); } }
  else if (k === "title") title(t);
  else if (k === "section") add(el("div", "section", t));
  else if (k === "write") write(t);
  else if (k === "tex") tex(t);
  else if (k === "pop") pop(t);
  else if (k === "emoji") emoji(t);
  else if (k === "recap") { var d = picture('<div class="recaphead">Quick recap</div>' + ticked(t.split("|"))); d.classList.add("recap"); if (moving()) sound("win"); }
  else if (k === "circle" || k === "strike" || k === "underline") onBoard(t, k);
  else if (k === "ring" || k === "mark") onBoard(t, "underline");
  else if (k === "zoom") zoom();
  else if (k === "sfx") { if (moving()) sound(t.trim()); }
  else if (k === "clear") add(el("hr"));
  else if (k === "draw") draw(t);
  else if (k === "art" && scenes[t]) picture(svg(scenes[t](), 160));
}
function choices(b) {
  var d = el("div", "choices"), answered = false, inline = [], correct = -1;
  b.choices.forEach(function (o, i) {
    o = o.trim();
    if (o[0] === "*") correct = i;
    var btn = d.appendChild(el("button", "", o.replace(/^\*/, "")));
    inline.push(btn);
    btn.onclick = function (e) { e.stopPropagation(); b.pick(i); };
  });
  /* i is -1 when the time ran out */
  b.pick = function (i) {
    if (answered) return;
    answered = true;
    var right = i >= 0 && i === correct;
    var live = quizEl && quizEl.beat === b;
    [inline, live ? quizEl.options : []].forEach(function (list) {
      list.forEach(function (btn, j) {
        if (j === correct) btn.classList.add("right");
        else if (j === i) btn.classList.add("bad");
      });
    });
    sound(right ? "win" : "wrong");
    if (live) verdict(right, i < 0);
    /* an old question the student scrolled back to does not move the lecture */
    if (beats[at] !== b || ended) return;
    halt();
    flush();
    waiting = true;
    setPlaying(false);
    tuck();
    timer = setTimeout(resume, right ? 1300 : 2400);
  };
  add(d);
}

/* ---- quiz time: the whole video area, a countdown on top and the question card under it ---- */
var PRAISE = ["Exactly!", "Perfect!", "Spot on!", "Well done!"], praised = 0;
function closeQuiz() {
  clearInterval(quizTick);
  if (quizEl) quizEl.remove();
  quizEl = null;
  if (stage) stage.classList.remove("asking");
}
function openQuiz(b) {
  if (quizEl && quizEl.beat === b) return;
  closeQuiz();
  var q = stage.appendChild(el("div", "qz"));
  quizEl = q;
  stage.classList.add("asking");
  q.beat = b;
  q.options = [];
  var body = q.appendChild(el("div", "qzin"));
  var gauge = body.appendChild(el("div", "gauge"));
  gauge.innerHTML = '<svg viewBox="0 0 120 120"><circle class="track" cx="60" cy="60" r="52"/><circle class="arc" cx="60" cy="60" r="52" pathLength="100"/></svg><b>10</b>';
  q.gauge = gauge;
  var card = body.appendChild(el("div", "card"));
  card.appendChild(el("div", "qztag", "Quick check"));
  card.appendChild(el("div", "qzq wtline")).innerHTML = rich(b.text);
  b.choices.forEach(function (o, i) {
    var btn = card.appendChild(el("button", "opt"));
    btn.appendChild(el("i", "", "ABCDEF".charAt(i)));
    btn.appendChild(el("span", "wtline")).innerHTML = rich(o.trim().replace(/^\*/, ""));
    btn.onclick = function (e) { e.stopPropagation(); if (b.pick) b.pick(i); };
    q.options.push(btn);
  });
  q.say = body.appendChild(el("div", "verdict"));
  q.go = body.appendChild(el("button", "go", "Skip"));
  q.go.onclick = function (e) { e.stopPropagation(); halt(); resume(); };
}
function countdown(b) {
  var q = quizEl, left = 10, arc = q.gauge.querySelector(".arc"), num = q.gauge.querySelector("b");
  clearInterval(quizTick);
  void arc.getBoundingClientRect();
  arc.style.strokeDashoffset = 10;
  quizTick = setInterval(function () {
    left--;
    num.textContent = left;
    num.style.animation = "none";
    void num.offsetWidth;
    num.style.animation = "wtcount .45s cubic-bezier(.2,1.5,.4,1)";
    arc.style.strokeDashoffset = Math.min(100, (11 - left) * 10);
    q.gauge.classList.toggle("hurry", left <= 3);
    sound(left === 0 ? "thud" : left <= 3 ? "urgent" : "count");
    if (left > 0) return;
    clearInterval(quizTick);
    if (b.choices.length && b.pick) b.pick(-1);
    else resume();
  }, 1000);
}
function verdict(right, late) {
  var q = quizEl;
  clearInterval(quizTick);
  q.gauge.className = "gauge done " + (right ? "yes" : "no");
  q.gauge.querySelector("b").textContent = right ? "\u2714" : late ? "0" : "\u2716";
  q.gauge.querySelector(".arc").style.strokeDashoffset = 0;
  q.say.textContent = right ? PRAISE[praised++ % PRAISE.length] : (late ? "Time's up." : "Not quite.") + " The green one is right.";
  q.say.className = "verdict " + (right ? "yes" : "no");
  q.go.textContent = "Continue";
}

/* ---- building beats; a built beat stays on the screen ---- */
function cancelPending(apply) {
  var left = pending;
  pending = [];
  left.forEach(function (p) { clearTimeout(p.timer); });
  if (apply) left.forEach(function (p) { visual(p.cue); });
  if (held) { var h = held; held = null; if (apply) h.forEach(function (p) { visual(p.cue); }); }
}
/* what is still waiting is put up at once */
function flush() {
  if (box) box.classList.add("still");
  cancelPending(true);
}
function build(i, live, hold) {
  var b = beats[i];
  if (!b.node) { b.node = lesson.appendChild(el("div", "beat")); b.node.dataset.i = i; }
  b.node.innerHTML = "";
  box = b.node;
  box.style.animation = "";
  box.className = live ? "beat" : "beat still";
  var list = b.pre.slice();
  if (b.kind === "ask") list.push({ kind: "question", text: b.text, beat: b });
  if (!live) list.forEach(visual);
  else {
    var step = Math.min(1800, b.dur * 700 / rate / Math.max(1, list.length));
    var items = list.map(function (c, j) { return { cue: c, wait: 60 + j * step }; });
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
  /* LOADER_DELAY: only a real wait shows the spinner */
  loader.classList.remove("on");
  loadTimer = setTimeout(function () { loader.classList.add("on"); }, 1500);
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
}
/* One screen at a time, like a video: only the current section is on the page (from its title, or the last KEEP beats).
 * A jump draws just that section, so minute 5 and minute 95 cost the same. Beats on the page are lo..hi, in order. */
var KEEP = 8;
function pageStart(i) {
  var s = i, j, acts = false, drawn = false;
  while (s > 0 && !beats[s].mark && i - s < KEEP) s--;
  for (j = s; j <= i; j++) beats[j].pre.forEach(function (c) {
    if (c.kind === "emoji" && c.text.indexOf("stage:") === 0) acts = true;
    else if (c.kind === "art" && /^stage-\d+$/.test(c.text)) drawn = true;
  });
  if (acts && !drawn && !beats[s].mark) {
    for (j = s - 1; j >= 0 && s - j <= 40; j--) {
      if (beats[j].mark || beats[j].pre.some(function (c) { return c.kind === "art" && /^stage-\d+$/.test(c.text); })) { s = j; break; }
    }
  }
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
}

/* ---- playing ---- */
function halt() {
  token++;
  clearTimeout(timer);
  clearTimeout(capTimer);
  busy(false);
  if (window.WTVoice) window.WTVoice.stop();
}
function say(t) { note1.textContent = t || ""; note1.style.display = t ? "block" : "none"; }
/* a new line must not wake the controls: only a touch does, or stopping */
function setPlaying(on) {
  playing = on;
  clearInterval(clock);
  if (on) clock = setInterval(progress, 250);
  icon();
  if (!on) wake();
  if (window.WTVoice) window.WTVoice.keepAwake(on);
}
function pause() {
  /* leaving during a question asks it again on return */
  if (quizEl) { closeQuiz(); if (waiting) { halt(); waiting = false; } }
  if (!playing) {
    if (waiting) { halt(); say("Press play to continue."); }
    return;
  }
  halt();
  flush();
  setPlaying(false);
}
function remember(i) {
  if (window.WTVoice && window.WTVoice.savePosition) window.WTVoice.savePosition(i);
}
function playAt(i, scroll) {
  halt();
  closeQuiz();
  flush();
  at = Math.max(0, Math.min(beats.length - 1, i));
  if (scroll) peak = 0;
  ended = false; waiting = false;
  var b = beats[at], fresh = !b.node, mine = "w" + (++token);
  ensure(at);
  var voiced = !!b.text && !silent && !!window.WTVoice;
  build(at, true, voiced);
  remember(at);
    if (scroll || fresh) {
    following = true;
    liveBtn.style.display = "none";
    if (scroll) scrollToBeat(b);
  }
  began = Date.now();
  setPlaying(true);
  progress();
  say(silent || !window.WTVoice ? "No voice on this phone. Tap Voice to set one up." : "");
  window.wtVoiceDone = function (id, ok) {
    if (id !== mine || mine !== "w" + token || !playing) return;
    if (!ok) { silent = true; playAt(at); return; }
    done(b);
  };
  if (!b.text) timer = setTimeout(function () { done(b); }, 1200);
  else if (silent || !window.WTVoice) timer = setTimeout(function () { done(b); }, b.dur * 1000 / rate);
  else {
    window.wtVoiceStart = function (id) {
      if (id !== mine || mine !== "w" + token) return;
      clearTimeout(capTimer);
      busy(false);
      began = Date.now();
      startCues();
    };
    busy(false);
    busy(true);
    capTimer = setTimeout(function () { if (mine === "w" + token) { busy(false); startCues(); } }, 4500);
    window.WTVoice.speak(mine, b.text, rate);
  }
}
function done(b) {
  var took = (Date.now() - began) / 1000 * rate;
  if (b.text && took > 0.4) { b.dur = took; sums = null; }
  if (b.kind === "ask" && wtListenMode) {
    if (at < beats.length - 1) return playAt(at + 1);
    return finish();
  }
  if (b.kind === "ask") {
    flush();
    waiting = true;
    setPlaying(false);
    say("");
    openQuiz(b);
    countdown(b);
    return;
  }
  if (at < beats.length - 1) return playAt(at + 1);
  finish();
}
/* go on after a question */
function resume() {
  closeQuiz();
  if (at < beats.length - 1) { playAt(at + 1, true); return tuck(); }
  waiting = false;
  finish();
}
function finish() {
  closeQuiz();
  flush();
  ended = true;
  remember(0);
  setPlaying(false);
  progress();
  say("End of lecture. Scroll up to read it all.");
  sound("win");
}
function toggle() {
  initAudio();
  sound("click");
  if (playing) pause();
  else if (ended) playAt(0, true);
  else if (waiting && at < beats.length - 1) playAt(at + 1, true);
  else playAt(at, !following);
}

/* ---- time: estimated from the text, corrected with each line that is heard ---- */
function starts() {
  if (!sums) { sums = [0]; for (var j = 0; j < beats.length; j++) sums.push(sums[j] + beats[j].dur); }
  return sums;
}
function total() { return starts()[beats.length]; }
function startOf(i) { return starts()[i]; }
function nowAt() {
  if (ended) return total();
  if (!playing) return startOf(at);
  /* slows down near the end of a long line, but never stands still */
  var d = beats[at].dur, t = (Date.now() - began) / 1000 * rate;
  if (t > d * 0.8) t = d * (1 - 0.2 * Math.exp(-(t - d * 0.8) / (d * 0.2)));
  return startOf(at) + t;
}
function beatAt(t) {
  var a = starts(), l = 0, h = beats.length - 1;
  while (l < h) { var m = (l + h) >> 1; if (t < a[m + 1]) h = m; else l = m + 1; }
  return l;
}
function stamp(t) {
  var s = Math.max(0, Math.round(t / rate));
  return Math.floor(s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
}
function progress(preview) {
  var all = total() || 1, t = typeof preview === "number" ? preview : nowAt();
  if (dragging && typeof preview !== "number") return;
  /* never steps backwards by itself */
  if (playing && typeof preview !== "number") t = peak = Math.max(t, peak);
  var f = Math.max(0, Math.min(1, t / all));
  fill.style.transform = "scaleX(" + f + ")";
  knob.style.left = (100 * f) + "%";
  nowT.textContent = stamp(t);
  allT.textContent = stamp(all);
}
/* jump to a beat; keeps playing or paused as it was */
function seek(i) {
  closeQuiz();
  var was = playing || ended;
  i = Math.max(0, Math.min(beats.length - 1, i));
  initAudio();
  if (window.WTVoice && window.WTVoice.jump) window.WTVoice.jump();
  sound("whoosh");
  peak = 0;
  if (was) return playAt(i, true);
  halt();
  flush();
  at = i;
  remember(i);
  ended = false; waiting = false;
  ensure(i);
  build(i, false);
    say("");
  following = true;
  liveBtn.style.display = "none";
  scrollToBeat(beats[i]);
  progress();
  wake();
}
function skip(seconds) {
  var i = beatAt(Math.max(0, nowAt() + seconds));
  if (seconds > 0 && i <= at) i = at + 1;
  if (seconds < 0 && i >= at && !ended) i = at - 1;
  seek(i);
}

/* ---- controls come with a touch and leave after 5 quiet seconds ---- */
function wake() {
  clearTimeout(hideTimer);
  hud.classList.remove("off");
  mid.classList.remove("off");
  top1.classList.remove("off");
  if (playing) hideTimer = setTimeout(hide, 5000);
}
function tuck() {
  clearTimeout(hideTimer);
  hud.classList.add("off");
  mid.classList.add("off");
  top1.classList.add("off");
}
function hide() {
  if (dragging || !playing) return;
  tuck();
}

var ICONS = {
  play: '<path d="M8 5v14l11-7z"/>',
  pause: '<path d="M7 5h4v14H7zM13 5h4v14h-4z"/>',
  replay: '<path d="M12 5V2L7 6l5 4V7a5.5 5.5 0 1 1-5.5 5.5h-2A7.5 7.5 0 1 0 12 5z"/>',
  back: '<path d="M12 5V2L7 6l5 4V7a6 6 0 1 1-6 6H4a8 8 0 1 0 8-8z"/><text x="12" y="16" text-anchor="middle" font-size="7.5" font-weight="800">15</text>',
  next: '<path d="M12 5V2l5 4-5 4V7a6 6 0 1 0 6 6h2a8 8 0 1 1-8-8z"/><text x="12" y="16" text-anchor="middle" font-size="7.5" font-weight="800">15</text>'
};
function svgIcon(name) { return '<svg viewBox="0 0 24 24" fill="currentColor">' + ICONS[name] + '</svg>'; }
function icon() {
  var name = playing ? "pause" : ended ? "replay" : "play";
  playBtn.innerHTML = svgIcon(name);
  playBtn.setAttribute("aria-label", name);
}

var CSS = ":host{all:initial}*{box-sizing:border-box}" +
  ".stage{--ink:#eef1f6;--soft:#aab5c2;--gold:#fde047;--cyan:#67e8f9;--dock:rgba(9,11,15,.93);--line:rgba(148,163,184,.28);position:absolute;inset:0;color:var(--ink);font:15px/1.5 Roboto,sans-serif;-webkit-tap-highlight-color:transparent;overflow:hidden}" +
  ".stage.day{--ink:#0b1b33;--soft:#4a5a70;--gold:#92400e;--cyan:#0369a1;--dock:rgba(250,248,242,.96);--line:rgba(11,27,51,.2)}" +
  ".scroll{position:absolute;inset:0;overflow:hidden;padding:0 14px}" +
  ".lesson{position:relative;max-width:720px;margin:0 auto;padding:30vh 0 55vh}" +
  ".beat{transition:opacity .35s}.beat.ahead{opacity:.32}.still,.still *{animation:none!important;transition:none!important}.still .live{animation:wtflow .7s linear infinite!important}" +
  ".off.pic *{animation-play-state:paused!important}.ink{color:var(--ink)}.soft{color:var(--soft)}.live{animation:wtflow .7s linear infinite}" +
  ".line,.tex,.question{color:var(--ink);" + NOTE_FONT + "}.line{text-align:center;margin:0 0 22px;font-size:22px;line-height:1.5}" +
  ".dash{display:block;width:34px;height:4px;border-radius:4px;margin:0 auto 9px;animation:wtgrow .5s ease-out both}" +
  ".wtline{min-width:0;position:relative;overflow-wrap:anywhere}.wtline p{margin:0}.wtline .katex-display{margin:5px 0}.wtline .katex-display>.katex{white-space:normal}" +
  ".w{display:inline-block;animation:wtword .45s cubic-bezier(.2,1.6,.4,1) both}" +
  ".hand{position:absolute;inset:-4px -6px;pointer-events:none}" +
  ".tex{font-size:19px;text-align:center;border:1px solid var(--line);border-radius:14px;padding:8px 6px;margin:6px 0 20px}" +
  ".title{margin:30px 0 22px;font:900 32px/1.2 Roboto,sans-serif;color:var(--gold);text-align:center}.title span{display:inline-block}" +
  ".title i{display:block;height:4px;width:96px;margin:10px auto 0;border-radius:4px;background:var(--cyan);animation:wtgrow .5s ease-out .25s both}" +
  ".section{margin:18px 0 8px;font:800 14px Roboto,sans-serif;color:var(--cyan);text-align:center}" +
  ".pop{margin:14px 0 22px;text-align:center;font:900 38px/1.15 Roboto,sans-serif;color:var(--gold);text-shadow:0 0 18px rgba(253,224,71,.35)}" +
  ".emoji{font-size:72px;line-height:1.1;text-align:center;margin:0 0 12px}" +
  ".pic{margin:8px 0 22px}.recap{border:2px solid var(--gold);border-radius:16px;padding:10px 14px;text-align:center}.recaphead{font:900 16px Roboto,sans-serif;color:var(--gold)}" +
  "hr{border:0;border-top:1px solid var(--line);margin:22px 25%}" +
  ".question{font-size:22px;text-align:center;margin:18px 0 12px}.choices{display:flex;flex-direction:column;gap:8px;margin-bottom:16px}" +
  ".choices button{font:600 15px Roboto,sans-serif;color:var(--ink);background:transparent;border:2px solid var(--line);border-radius:14px;padding:12px}" +
  ".choices button.right{background:#15803d;border-color:#15803d;color:#fff}.choices button.bad{background:#b91c1c;border-color:#b91c1c;color:#fff}" +
  ".qz{position:absolute;inset:0;z-index:10;overflow-y:auto;background:transparent;animation:wtqzin .25s ease-out both}" +
  ".qzin{min-height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:14px;padding:18px 16px;max-width:560px;margin:0 auto;color:#eef1f6}" +
  ".gauge{position:relative;width:104px;height:104px;flex:none;--g:#22d3ee}.gauge.hurry{--g:#f59e0b}.gauge.yes{--g:#4ade80}.gauge.no{--g:#f87171}" +
  ".gauge svg{width:100%;height:100%;transform:rotate(-90deg)}.gauge circle{fill:none;stroke-width:8}.gauge .track{stroke:rgba(148,163,184,.18)}" +
  ".gauge .arc{stroke:var(--g);stroke-linecap:round;stroke-dasharray:100;stroke-dashoffset:0;transition:stroke-dashoffset 1s linear,stroke .3s}" +
  ".gauge b{position:absolute;left:0;right:0;top:0;bottom:0;display:flex;align-items:center;justify-content:center;font:800 38px Roboto,sans-serif;color:var(--g)}" +
  ".card{width:100%;border-radius:24px;padding:18px 14px 14px;border:1px solid transparent;background:linear-gradient(rgba(255,255,255,.06),rgba(255,255,255,.03)) padding-box,linear-gradient(150deg,rgba(14,116,144,.9),rgba(14,116,144,.35) 45%,rgba(14,116,144,.12) 75%,rgba(14,116,144,.6)) border-box;box-shadow:inset 0 1px 0 rgba(255,255,255,.05)}" +
  ".qztag{width:max-content;margin:0 auto 12px;padding:3px 14px;border-radius:20px;font:700 12px Roboto,sans-serif;color:#0e7490;background:rgba(14,116,144,.16)}" +
  ".qzq{text-align:center;font-size:21px;line-height:1.45;margin-bottom:16px;" + NOTE_FONT + "}" +
  ".opt{display:flex;align-items:center;gap:12px;width:100%;text-align:left;margin-top:9px;padding:11px 12px;border-radius:16px;border:1px solid rgba(148,163,184,.22);background:rgba(255,255,255,.04);color:inherit;font:600 15px Roboto,sans-serif}" +
  ".opt i{flex:none;width:28px;height:28px;border-radius:9px;display:flex;align-items:center;justify-content:center;font:800 13px Roboto,sans-serif;font-style:normal;color:#22d3ee;background:rgba(14,116,144,.3)}" +
  ".opt:active{transform:scale(.98)}.opt.right{background:rgba(22,163,74,.28);border-color:#4ade80}.opt.right i{background:#16a34a;color:#fff}.opt.bad{background:rgba(220,38,38,.26);border-color:#f87171}.opt.bad i{background:#dc2626;color:#fff}" +
  ".verdict{min-height:30px;text-align:center;font:800 19px Roboto,sans-serif}.verdict.yes{color:#4ade80;animation:wtbounce .45s both}.verdict.no{color:#fca5a5;animation:wtin .3s both}" +
  ".go{border:0;border-radius:24px;padding:11px 34px;font:700 14px Roboto,sans-serif;background:#0e7490;color:#fff;box-shadow:0 2px 10px rgba(14,116,144,.4)}" +
  ".stage.asking .scroll,.stage.asking .hud,.stage.asking .mid,.stage.asking .top,.stage.asking .golive{visibility:hidden}.day .qzin{color:#0b1b33}.day .card{background:linear-gradient(rgba(255,255,255,.5),rgba(255,255,255,.5)) padding-box,linear-gradient(150deg,rgba(14,116,144,.8),rgba(14,116,144,.3) 50%,rgba(14,116,144,.5)) border-box;box-shadow:none}.day .qztag{color:#0e7490}.day .opt i{color:#0e7490}.day .verdict.yes{color:#15803d}.day .verdict.no{color:#b91c1c}" +
  "@keyframes wtqzin{from{opacity:0}}@keyframes wtcount{from{opacity:.2;transform:scale(1.5)}}" +
  "button{cursor:pointer}.top{position:absolute;right:0;top:0;padding:8px 10px;transition:opacity .35s}" +
  ".top.off{opacity:0;pointer-events:none}.top .chip{background:var(--dock)}" +
  ".chip{border:1px solid var(--line);background:transparent;color:var(--ink);border-radius:18px;min-width:52px;height:34px;padding:0 12px;font:700 13px Roboto,sans-serif}" +
  ".hud{position:absolute;left:0;right:0;bottom:0;padding:4px 14px 10px;padding-bottom:calc(10px + env(safe-area-inset-bottom,0px));transition:opacity .35s;text-shadow:0 0 6px var(--dock)}" +
  ".hud.off{opacity:0;pointer-events:none}.note{display:none;text-align:center;font:600 13px Roboto,sans-serif;color:var(--gold);padding:4px 0}" +
  ".bar{position:relative;height:28px;touch-action:none}.rail{position:absolute;left:0;right:0;top:11px;height:6px;border-radius:6px;background:var(--line);overflow:hidden}" +
  ".fill{height:100%;background:var(--cyan);transform-origin:left;transform:scaleX(0);transition:transform .25s linear}" +
  ".knob{position:absolute;top:6px;width:16px;height:16px;margin-left:-8px;border-radius:50%;background:var(--gold);transition:left .25s linear}" +
  ".times{display:flex;justify-content:space-between;font:600 11px Roboto,sans-serif;color:var(--soft);margin-top:-3px}" +
  ".mid{position:absolute;left:0;right:0;top:50%;margin-top:-38px;height:76px;display:flex;align-items:center;justify-content:center;gap:34px;pointer-events:none;transition:opacity .35s}" +
  ".mid button{pointer-events:auto}.mid.off{opacity:0}.mid.off button{pointer-events:none}.mid .round:not(.main){background:var(--dock);border-radius:50%}" +
  ".round{border:0;background:transparent;color:var(--ink);width:52px;height:52px;padding:10px;filter:drop-shadow(0 0 5px var(--dock))}.round svg{width:32px;height:32px;display:block}" +
  ".main{width:76px;height:76px;padding:0;border-radius:50%;background:#6d28d9;color:#fff;display:flex;align-items:center;justify-content:center}.main svg{width:36px;height:36px}.main:active,.round:active{transform:scale(.9)}" +
  ".golive{display:none!important;position:absolute;left:50%;bottom:96px;transform:translateX(-50%);white-space:nowrap;border:0;border-radius:20px;padding:9px 16px;background:#0e7490;color:#fff;font:700 13px Roboto,sans-serif}" +
  "@keyframes wtin{from{opacity:0;transform:translateY(12px) scale(.9)}to{opacity:1;transform:none}}" +
  "@keyframes wtword{from{opacity:0;transform:translateY(.8em) scale(1.4);color:#fde047}60%{color:#fde047}to{opacity:1;transform:none}}" +
  "@keyframes wtleft{from{opacity:0;transform:translateX(-60px)}to{opacity:1;transform:none}}" +
  "@keyframes wtright{from{opacity:0;transform:translateX(60px)}to{opacity:1;transform:none}}" +
  "@keyframes wtzoom{from{opacity:0;transform:scale(.4)}to{opacity:1;transform:none}}" +
  "@keyframes wtrise{from{opacity:0;transform:translateY(60px) rotate(3deg)}to{opacity:1;transform:none}}" +
  "@keyframes wtflip{from{opacity:0;transform:perspective(600px) rotateX(-85deg)}to{opacity:1;transform:none}}" +
  "@keyframes wtbounce{from{opacity:0;transform:translateY(-50px) scale(.6)}60%{opacity:1;transform:translateY(8px) scale(1.08)}to{opacity:1;transform:none}}" +
  "@keyframes wtpulse{50%{transform:scale(1.1)}}@keyframes wtglow{30%{box-shadow:0 0 24px var(--cyan);border-color:var(--cyan)}}" +
  "@keyframes wtslam{from{opacity:0;transform:scale(2.4) rotate(-6deg)}to{opacity:1;transform:none}}" +
  "@keyframes wtshake{20%{transform:translate(-6px,3px)}40%{transform:translate(5px,-3px)}60%{transform:translate(-3px,1px)}80%{transform:translate(2px,0)}}" +
  "@keyframes wtfocus{30%,70%{transform:scale(1.12)}}@keyframes wtflow{to{stroke-dashoffset:-14}}" +
  "@keyframes wtdraw{from{stroke-dashoffset:100}to{stroke-dashoffset:0}}" +
  "@keyframes wtgrow{from{transform:scaleX(0)}}@keyframes wtneedle{from{transform:rotate(-90deg)}}" +
  "@keyframes wtspin{to{transform:rotate(360deg)}}.wtload{--a:#e2e8f0;--b:#34d399;position:absolute;inset:0;z-index:5;display:flex;align-items:center;justify-content:center;visibility:hidden;opacity:0;pointer-events:none;transition:opacity .25s,visibility .25s}" +
  ".day .wtload{--a:#334155;--b:#059669}.wtload.on{visibility:visible;opacity:1}.wtload .box{position:relative;width:110px;height:110px}" +
  ".wtload svg{position:absolute;left:0;top:0;width:110px;height:110px;animation:wtspin 2.2s linear infinite}.wtload:not(.on) svg{animation-play-state:paused}" +
  ".wtload .s2{animation-duration:1.5s}.wtload .s3{animation-duration:1.8s;animation-direction:reverse}.wtload .ta{stroke:var(--a)}.wtload .tb{stroke:var(--b)}";

/* the drawings use light colours; by day they are swapped for dark ones */
var DAY = { "#e2e8f0": "#0b1b33", "#fff": "#0b1b33", "#f8fafc": "#0b1b33", "#cbd5e1": "#334155", "#94a3b8": "#475569", "#67e8f9": "#0369a1", "#22d3ee": "#0369a1", "#a5f3fc": "#0369a1",
  "#fde047": "#92400e", "#facc15": "#92400e", "#86efac": "#15803d", "#4ade80": "#15803d", "#f9a8d4": "#9d174d", "#f472b6": "#9d174d", "#c4b5fd": "#5b21b6", "#a78bfa": "#5b21b6" };
function dayCss() {
  return Object.keys(DAY).map(function (c) {
    return '.day .pic [stroke="' + c + '"],.day .hand [stroke="' + c + '"]{stroke:' + DAY[c] + '}.day .pic text[fill="' + c + '"]{fill:' + DAY[c] + '}.day .pic [style*="color:' + c + '"]{color:' + DAY[c] + '!important}';
  }).join("");
}

/* listen mode: the player closes, the lecture goes on as audio only (service + notification) */
function listenStart() {
  wtListenMode = true;
  closeQuiz();
  silent = false;
  host.style.display = "none";
  var root = document.getElementById("root");
  if (root) root.style.visibility = "";
  startBtn.style.display = "";
  startBtn.textContent = "\u25B6 Listening... tap to open";
  if (!playing) { if (ended) playAt(0, false); else playAt(at, false); }
  if (window.WTVoice && window.WTVoice.listenStart) window.WTVoice.listenStart(document.title || "Lecture", true);
}
function listenStop() {
  if (!wtListenMode) return;
  wtListenMode = false;
  pause();
  halt();
  if (window.WTVoice && window.WTVoice.listenStop) window.WTVoice.listenStop();
  startBtn.textContent = at > 0 ? "\u25B6 Resume lecture" : "\u25B6 Play lecture";
}
window.wtListenCommand = function (cmd) {
  if (cmd === "stop") return listenStop();
  if (cmd === "toggle") { if (playing) pause(); else toggle(); }
};
function close() {
  if (wtListenMode) return;
  pause();
  halt();
  host.style.display = "none";
  var root = document.getElementById("root");
  if (root) root.style.visibility = "";
  startBtn.style.display = "";
  startBtn.textContent = at > 0 ? "\u25B6 Resume lecture" : "\u25B6 Play lecture";
  if (window.WTVoice) {
    window.WTVoice.keepAwake(false);
    if (window.WTVoice.lectureOpen) window.WTVoice.lectureOpen(false);
  }
}
function open() {
  if (wtListenMode) { wtListenMode = false; if (window.WTVoice && window.WTVoice.listenStop) window.WTVoice.listenStop(); }
  if (window.WTVoice && window.WTVoice.needsVoice && window.WTVoice.needsVoice()) return window.WTVoice.askVoice();
  var root = document.getElementById("root");
  if (root) root.style.visibility = "hidden";
  startBtn.style.display = "none";
  host.style.display = "block";
  stage.classList.toggle("day", document.documentElement.classList.contains("wt-day"));
  silent = false;
  if (window.WTVoice && window.WTVoice.lectureOpen) window.WTVoice.lectureOpen(true);
  initAudio();
  measured();
  playAt(ended ? 0 : at, true);
  wake();
}

function button(cls, text, fn, label) {
  var b = el("button", cls, text);
  if (label) b.setAttribute("aria-label", label);
  b.onclick = function (e) { e.stopPropagation(); fn(b); wake(); };
  return b;
}
function build_ui() {
  startBtn = el("button", "", "\u25B6 Play lecture");
  startBtn.style.cssText = "position:fixed;right:14px;bottom:16px;z-index:20;border:0;border-radius:24px;padding:14px 20px;font:700 15px Roboto,sans-serif;color:#fff;background:#6d28d9;box-shadow:0 4px 16px rgba(0,0,0,.35)";
  startBtn.onclick = open;
  startBtn.id = "wtplay";
  window.wtLecturePlay = open;
  window.wtLectureClose = close;
  host = document.createElement("div");
  host.id = "wtlecture";
  host.style.cssText = "display:none;position:fixed;left:0;top:0;right:0;bottom:0;z-index:30";
  ui = host.attachShadow({ mode: "open" });
  ["katex/katex.min.css", "richtext.css"].forEach(function (href) {
    var l = el("link");
    l.rel = "stylesheet";
    l.href = href;
    ui.appendChild(l);
  });
  ui.appendChild(el("style", "", CSS + dayCss()));
  stage = ui.appendChild(el("div", "stage"));
  scroller = stage.appendChild(el("div", "scroll"));
  lesson = scroller.appendChild(el("div", "lesson"));
  loader = stage.appendChild(el("div", "wtload"));
  loader.innerHTML = loaderHtml();

  top1 = stage.appendChild(el("div", "top"));
listenBtn = top1.appendChild(button("chip", "\uD83D\uDD0A", function () { listenStart(); }, "Listen in background"));
top1.appendChild(button("chip", "Change voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); }));

liveBtn = stage.appendChild(button("golive", "", function () {
    following = true;
    liveBtn.style.display = "none";
    if (beats[at].node) scrollToBeat(beats[at]);
  }));

  hud = stage.appendChild(el("div", "hud"));
  hud.onclick = function () { wake(); };
  note1 = hud.appendChild(el("div", "note"));
  var bar = hud.appendChild(el("div", "bar"));
  var rail = bar.appendChild(el("div", "rail"));
  fill = rail.appendChild(el("div", "fill"));
    knob = bar.appendChild(el("div", "knob"));
  var times = hud.appendChild(el("div", "times"));
  nowT = times.appendChild(el("span"));
  allT = times.appendChild(el("span"));
  mid = stage.appendChild(el("div", "mid"));
  var row = mid;
  var back = row.appendChild(button("round", "", function () { skip(-15); }, "Back 15 seconds"));
  back.innerHTML = svgIcon("back");
  playBtn = row.appendChild(button("round main", "", toggle));
  var next = row.appendChild(button("round", "", function () { skip(15); }, "Forward 15 seconds"));
  next.innerHTML = svgIcon("next");
  
  /* tap or drag anywhere on the bar to jump there, back or ahead */
  var spot = 0;
  function point(e) {
    var r = bar.getBoundingClientRect();
    spot = Math.max(0, Math.min(1, (e.clientX - r.left) / r.width)) * total();
    progress(spot);
  }
  bar.addEventListener("pointerdown", function (e) { dragging = true; bar.setPointerCapture(e.pointerId); wake(); point(e); });
  bar.addEventListener("pointermove", function (e) { if (dragging) point(e); });
  bar.addEventListener("pointerup", function () { if (!dragging) return; dragging = false; seek(beatAt(spot)); wake(); });
  bar.addEventListener("pointercancel", function () { dragging = false; progress(); wake(); });

  /* a real scroll by the student stops the auto-scroll; a shaky tap does not */
  var downY = 0;
  function looking() {
    return; /* one screen, like a video: no looking around */
    if (!following) return;
    following = false;
    cancelAnimationFrame(frame);
    if (!ended) liveBtn.style.display = "block";
  }
  scroller.addEventListener("touchstart", function (e) { downY = e.touches[0].clientY; }, { passive: true });
  scroller.addEventListener("click", function () { if (hud.classList.contains("off")) wake(); else if (playing) hide(); });
  var sw = null;
  function swipeTime(dy, dt) {
    var fast = Math.min(3, 1 + Math.abs(dy) / Math.max(40, dt) * 1.2);
    return -dy * 0.4 * fast * rate;
  }
  scroller.addEventListener("touchstart", function (e) {
    if (e.touches.length !== 1 || quizEl) { sw = null; return; }
    sw = { y: e.touches[0].clientY, t: Date.now(), base: nowAt(), moved: false, to: 0 };
  }, { passive: true });
  scroller.addEventListener("touchmove", function (e) {
    if (!sw || e.touches.length !== 1) return;
    var dy = e.touches[0].clientY - sw.y;
    if (!sw.moved && Math.abs(dy) < 14) return;
    sw.moved = true;
    dragging = true;
    var all = total();
    sw.to = Math.max(0, Math.min(all - 0.01, sw.base + swipeTime(dy, Date.now() - sw.t)));
    wake();
    progress(sw.to);
    if (e.cancelable) e.preventDefault();
  }, { passive: false });
  function endSwipe(cancel) {
    if (!sw) return;
    var s = sw;
    sw = null;
    if (!s.moved) return;
    dragging = false;
    if (cancel) { progress(); return; }
    seek(beatAt(s.to));
    wake();
  }
  scroller.addEventListener("touchend", function () { endSwipe(false); }, { passive: true });
  scroller.addEventListener("touchcancel", function () { endSwipe(true); }, { passive: true });

  if (window.IntersectionObserver) watcher = new IntersectionObserver(function (seen) {
    seen.forEach(function (s) {
      s.target.classList.toggle("off", !s.isIntersecting);
      Array.prototype.forEach.call(s.target.querySelectorAll("svg"), function (v) {
        if (v.pauseAnimations) v[s.isIntersecting ? "unpauseAnimations" : "pauseAnimations"]();
      });
    });
  }, { root: scroller });

  document.body.append(startBtn, host);
  document.addEventListener("visibilitychange", function () { if (document.hidden && !wtListenMode) pause(); });
}

window.wtLectureInit = function (src) {
  beats = parse(src);
  sums = null;
  if (beats.length && !startBtn) {
    build_ui();
    var saved = window.WTVoice && window.WTVoice.position ? window.WTVoice.position() : 0;
    if (saved > 0 && saved < beats.length) {
      at = saved;
      startBtn.textContent = "\u25B6 Resume lecture";
    }
  }
};
})();

/* Colour illustrations, "#@art name" in a lesson. Canvas 300x160. */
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
/* a transistor: base on the left (flip = -1 for the right) */
function transistor(x, y, c, flip) {
  var f = flip || 1;
  return '<circle cx="' + x + '" cy="' + y + '" r="20" fill="#1e293b" stroke="' + c + '" stroke-width="2.5"/>' +
    line("M" + (x - 30 * f) + " " + y + "H" + (x - 6 * f) + "M" + (x - 6 * f) + " " + (y - 11) + "V" + (y + 11) + "M" + (x - 6 * f) + " " + (y - 4) + "L" + (x + 10 * f) + " " + (y - 16) + "M" + (x - 6 * f) + " " + (y + 4) + "L" + (x + 10 * f) + " " + (y + 16), c, 2.5);
}

Object.assign(scenes, {
  /* microphone, amplifier, loudspeaker */
  mic: function () {
    var mic = rect(20, 48, 26, 44, PU, 'rx="13"') + line("M14 74q0 30 19 30t19-30M33 104V122M20 122H46", WH, 3);
    var speaker = '<path d="M245 62H258L276 44V108L258 90H245Z" fill="' + PK + '"/>';
    var rings = [0, 1, 2].map(function (i) { return '<path d="M' + (281 + i * 8) + ' ' + (64 - i * 7) + 'q' + (8 + i * 2) + ' ' + (12 + i * 7) + ' 0 ' + (24 + i * 14) + '" fill="none" stroke="' + YE + '" stroke-width="3">' + anim("opacity", "0;1;0", 1 + i * 0.2) + '</path>'; }).join("");
    return mic + flowing(wave(52, 76, 5, 6, 10), YE, 2) + triangle(115) + flowing(wave(197, 76, 28, 3, 15), PK, 4) + speaker + rings +
      text(33, 142, "microphone", PU) + text(142, 80, "amp", "#ecfeff") + text(262, 142, "speaker", PK) + text(150, 18, "tiny signal in, loud sound out", YE, 13);
  },
  /* small signal in, big signal out, with power */
  amp: function () {
    var a = wave(10, 75, 7, 6, 15), b = wave(188, 75, 36, 4, 26);
    return flowing(a, YE) + run(a, YE, 2) + triangle(105) + flowing(b, PK, 4) + run(b, WH, 2) + line("M140 50V14M140 100V140", RD, 2) +
      text(160, 18, "+V", RD) + text(160, 146, "\u2212V", RD) + text(120, 66, "\u2212", WH, 16) + text(120, 98, "+", WH, 16) +
      text(55, 110, "tiny input", YE) + text(245, 135, "big output", PK);
  },
  /* the chip itself */
  chip: function () {
    var s = rect(95, 35, 110, 90, "#1e293b", 'stroke="' + CY + '" stroke-width="3"') + '<path d="M140 35a10 10 0 0 0 20 0Z" fill="#475569"/>' + text(150, 88, "741", WH, 26);
    for (var i = 0; i < 4; i++) {
      var y = 46 + i * 23;
      s += line("M70 " + y + "H95M205 " + y + "H230", "#94a3b8", 7) + run("M20 " + y + "H95", i % 2 ? CY : YE, 1.4, i * 0.2) + run("M205 " + y + "H280", i % 2 ? PK : GR, 1.4, i * 0.3);
    }
    return s + text(150, 150, "a whole amplifier in one small chip", CY);
  },
  /* differential pair: one current rises as the other falls */
  pair: function () {
    var load = function (x, c, v) { return rect(x - 9, 14, 18, 34, "none", 'stroke="' + c + '" stroke-width="2"') + line("M" + x + " 48V54", c, 2) + run("M" + x + " 4V66", c, v); };
    return line("M70 8H230", RD) + load(110, CY, 1) + load(190, PK, 2) + transistor(100, 76, CY, 1) + transistor(200, 76, PK, -1) +
      line("M110 92V112H190V92M150 112V140", WH, 2.5) + run("M150 112V145", YE, 1) + text(48, 70, "V1", YE, 14) + text(252, 70, "V2", YE, 14) +
      text(150, 75, "Q1   Q2", "#94a3b8") + text(208, 140, "shared tail", "#94a3b8") + text(150, 158, "they split one current", GR);
  },
  /* push pull output stage */
  pushpull: function () {
    var glow = function (y, c, values) { return '<circle cx="130" cy="' + y + '" r="26" fill="' + c + '" opacity="0">' + anim("opacity", values, 2) + '</circle>'; };
    return line("M80 10H200M80 150H200", RD) + glow(48, CY, ".45;0;.45") + glow(112, PK, "0;.45;0") + transistor(130, 48, CY, 1) + transistor(130, 112, PK, 1) +
      line("M140 10V32M140 64V96M140 128V150M140 80H225", WH, 2.5) + rect(225, 66, 34, 28, YE) + text(242, 84, "load", "#000") + run("M140 10V80H225", CY, 2) + run("M225 80H140V150", PK, 2, 1) +
      text(55, 45, "push", CY, 15) + text(55, 118, "pull", PK, 15) + line("M75 48H100M75 112H100M75 48V112M75 80H35", YE, 2) + text(30, 72, "in", YE);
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
    [[30, 30], [70, 120], [110, 25], [45, 95], [100, 115], [20, 60]].forEach(function (p, i) { noise += dot(p[0], p[1], 5, RD, anim("opacity", "1;.2;1", 0.6 + i * 0.15)); });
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
    return flowing(path, "#64748b") + triangle(85).replace("30L", "20L").replace("75L", "55L").replace("120Z", "90Z") + rect(145, 108, 50, 34, YE) + text(170, 130, "\u03b2", "#000", 16) +
      run("M20 55H250", GR, 2) + run("M250 55V125H85V75", PK, 2.5) + text(40, 40, "input", GR) + text(268, 45, "output", CY) + text(235, 145, "feedback", PK);
  },
  /* output hits the supply rails */
  rails: function () {
    var d = "M15 75Q45 -5 75 30H105Q135 140 165 120H195Q225 -5 255 30H285";
    return line("M10 30H290M10 120H290", RD, 2, flow) + line(d, CY, 4) + run(d, YE, 4) + text(150, 20, "+Vsat: cannot go higher", RD) + text(150, 140, "\u2212Vsat: cannot go lower", RD);
  },
  ideal: function () {
    return triangle(110) + text(140, 85, "\u221e", YE, 40) + text(55, 50, "Rin = \u221e", GR, 14) + text(55, 110, "I in = 0", GR, 14) + text(245, 50, "Ro = 0", PK, 14) + text(245, 110, "any speed", PK, 14) +
      flowing("M15 75H110", CY) + flowing("M190 75H285", CY);
  },
  /* summer as an audio mixer */
  mixer: function () {
    var s = "", c = [CY, PK, YE];
    c.forEach(function (col, i) {
      var y = 35 + i * 40;
      s += rect(15, y - 12, 34, 24, col) + text(32, y + 4, "V" + (i + 1), "#000") + flowing("M49 " + y + "C110 " + y + " 120 75 175 75", col) + run("M49 " + y + "C110 " + y + " 120 75 175 75", col, 1.6 + i * 0.3);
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
