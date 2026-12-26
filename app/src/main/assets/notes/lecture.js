/* Wisdom Tower lecture player. Plays a .wtl lesson over the open note with the phone's voice (window.WTVoice).
 * Plain line = spoken. @show text | @draw clipping supply=12 rest=11 peak=3 | @draw steps A | B | C |
 * @draw formula text | @ask question | # comment */
(function () {
  if (window.wtLectureInit) return;
  var cues = [], at = 0, playing = false, token = 0, rate = 1, silent = false, timer = 0, lit = null;
  var bar, cap, board, playBtn, startBtn;

  function el(tag, css, text) {
    var e = document.createElement(tag);
    e.style.cssText = css;
    if (text) e.textContent = text;
    return e;
  }
  function button(label, fn, main) {
    var b = el("button", "border:0;border-radius:12px;padding:11px 14px;font:600 14px Roboto,sans-serif;color:#fff;background:" + (main ? "#0e7490" : "rgba(255,255,255,.1)"), label);
    b.onclick = fn;
    return b;
  }
  function parse(src) {
    return String(src).split("\n").map(function (l) { return l.trim(); }).filter(function (l) { return l && l[0] !== "#"; }).map(function (l) {
      var m = l.match(/^@(show|draw|ask)\s+(.*)$/);
      return m ? { kind: m[1], text: m[2] } : { kind: "say", text: l };
    });
  }
  function norm(s) { return String(s).replace(/\s+/g, " ").toLowerCase(); }

  function show(q) {
    if (lit) { lit.style.background = ""; lit.style.boxShadow = ""; lit = null; }
    var want = norm(q), all = document.querySelectorAll("#note p,#note li,#note h1,#note h2,#note h3,#note h4,#note tr,#note blockquote,#note div");
    for (var i = 0; i < all.length; i++) {
      var t = norm(all[i].textContent);
      if (t.indexOf(want) >= 0 && (!lit || t.length < norm(lit.textContent).length)) lit = all[i];
    }
    if (!lit) return;
    lit.style.background = "rgba(56,189,248,.18)";
    lit.style.boxShadow = "0 0 0 4px rgba(56,189,248,.5)";
    lit.scrollIntoView({ behavior: "smooth", block: "center" });
  }

  function clipping(spec) {
    var v = { supply: 12, rest: 6, peak: 3 };
    spec.replace(/(\w+)=([\d.]+)/g, function (m, k, n) { v[k] = Number(n); });
    function y(x) { return 120 - (x / (v.supply || 1)) * 100; }
    var real = "", wanted = "";
    for (var i = 0; i <= 120; i++) {
      var w = v.rest + v.peak * Math.sin(i / 120 * Math.PI * 4), px = 10 + i * 2.5;
      wanted += px + "," + y(w) + " ";
      real += px + "," + y(Math.max(0, Math.min(v.supply, w))) + " ";
    }
    function line(at, color, label) {
      return '<line x1="10" x2="310" y1="' + y(at) + '" y2="' + y(at) + '" stroke="' + color + '" stroke-dasharray="4 4"/><text x="312" y="' + (y(at) + 3) + '" fill="' + color + '" font-size="10">' + label + '</text>';
    }
    return '<svg viewBox="0 -20 350 160" width="100%">' + line(v.supply, "#f87171", v.supply + " V") + line(v.rest, "#94a3b8", v.rest + " V") + line(0, "#64748b", "0 V") +
      '<polyline fill="none" stroke="#64748b" stroke-dasharray="2 3" points="' + wanted + '"/><polyline fill="none" stroke="#22d3ee" stroke-width="2.5" points="' + real + '"/></svg>';
  }

  function draw(spec) {
    var type = spec.split(" ")[0], rest = spec.slice(type.length).trim();
    board.innerHTML = "";
    board.style.display = "block";
    if (type === "clipping") board.innerHTML = clipping(rest);
    else if (type === "steps") rest.split("|").forEach(function (s, i) { board.appendChild(el("div", "padding:4px 0", (i + 1) + ". " + s.trim())); });
    else if (type === "formula") board.appendChild(el("div", "text-align:center;font:italic 20px serif;padding:8px", rest));
    else board.style.display = "none";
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
  function play() { setPlaying(true); run(); }

  function run() {
    halt();
    while (at < cues.length && (cues[at].kind === "show" || cues[at].kind === "draw")) {
      if (cues[at].kind === "show") show(cues[at].text); else draw(cues[at].text);
      at++;
    }
    if (at >= cues.length) { at = 0; cap.textContent = "End of lecture"; setPlaying(false); return; }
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
    if (c.kind === "ask") { pause(); cap.textContent = "Think: " + c.text + "  (press Play when ready)"; }
    else run();
  }

  function build() {
    startBtn = button("\u25B6 Play lecture", function () { startBtn.style.display = "none"; bar.style.display = "block"; silent = false; play(); }, true);
    startBtn.style.cssText += ";position:fixed;right:14px;bottom:16px;z-index:20";
    bar = el("div", "display:none;position:fixed;left:8px;right:8px;bottom:8px;z-index:20;padding:12px;border-radius:18px;background:rgba(15,23,32,.97);border:1px solid rgba(56,189,248,.35);color:#e2e8f0;font:15px/1.5 Roboto,sans-serif");
    board = el("div", "display:none;max-height:30vh;overflow:auto");
    cap = el("div", "max-height:20vh;overflow:auto;margin-bottom:10px");
    var row = el("div", "display:flex;gap:8px;flex-wrap:wrap");
    playBtn = button("Pause", function () { if (playing) pause(); else play(); }, true);
    var speed = button("1x", function () { rate = rate >= 1.5 ? 0.75 : rate + 0.25; speed.textContent = rate + "x"; if (playing) run(); });
    var voice = button("Voice", function () { pause(); silent = false; if (window.WTVoice) window.WTVoice.openVoiceSettings(); });
    var close = button("Close", function () { pause(); at = 0; show("\u0000"); draw("none"); bar.style.display = "none"; startBtn.style.display = ""; });
    [playBtn, speed, voice, close].forEach(function (b) { row.appendChild(b); });
    bar.appendChild(board); bar.appendChild(cap); bar.appendChild(row);
    document.body.appendChild(startBtn); document.body.appendChild(bar);
    document.addEventListener("visibilitychange", function () { if (document.hidden && playing) pause(); });
  }

  window.wtLectureInit = function (src) {
    cues = parse(src);
    if (cues.length && !startBtn) build();
  };
})();
