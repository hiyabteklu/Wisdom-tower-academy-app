/* Lecture effects. A lesson line "#@fx item ; item ; ..." builds one animated scene, canvas 300x160.
 * Items appear one after another. [c] is an optional colour: gold cyan pink green red violet orange white grey.
 *   line|arrow|flow x1 y1 x2 y2 [c]        curve x1 y1 cx cy x2 y2 [c]     path [c] SVG-path-data
 *   box x y w h [c] [label]                bar x y w h [c] [label]         (bar grows upward, y is its base)
 *   text x y [c] words                     pop x y [c] words               emoji x y symbol
 *   ring x y r [c]   (pulsing highlight)   mark x y w h [c]  (blinking highlighter)
 *   spot x y r       (dims all else)       spin x y r [c]                  orbit x y r [c]
 *   point x1 y1 x2 y2 ...  (a hand visits each spot)     move [c] seconds SVG-path-data  (dot runs along it)
 *   wait seconds
 * Loaded after lecture.js by LectureHost. Older app versions ignore "#@fx". */
(function () {
  if (window.wtFxReady || !window.wtLectureInit || !window.wtArtScenes) return;
  window.wtFxReady = true;
  var C = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", red: "#f87171", violet: "#c4b5fd", orange: "#fdba74", white: "#e2e8f0", grey: "#94a3b8" };
  var PATH = /^[MmLlHhVvCcSsQqTtAaZz0-9 .,\-]+$/;
  var COUNT = { line: 4, arrow: 4, flow: 4, curve: 6, path: 0, box: 4, bar: 4, text: 2, pop: 2, emoji: 2, ring: 3, mark: 4, spot: 3, spin: 3, orbit: 3, move: 0, wait: 1 };

  function esc(s) { return s.replace(/&/g, "&amp;").replace(/</g, "&lt;"); }
  function css(name, dur, delay, more) {
    return ' style="animation:' + name + " " + dur + "s ease-out " + delay.toFixed(2) + "s both" + (more || "") + ';transform-box:fill-box;transform-origin:center"';
  }
  function stroke(d, c, delay, w) {
    return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 2.4) + '" stroke-linecap="round" stroke-linejoin="round" pathLength="100" stroke-dasharray="100"' + css("wtdraw", 0.6, delay) + "/>";
  }
  function words(x, y, t, c, size, delay, anim) {
    return '<text x="' + x + '" y="' + y + '" fill="' + c + '" font-size="' + size + '" font-weight="800" text-anchor="middle"' + css(anim || "wtin", 0.45, delay) + ">" + esc(t) + "</text>";
  }
  function loop(d, dur, delay) {
    return '<animateMotion path="' + d + '" dur="' + dur + 's" begin="' + delay.toFixed(2) + 's" repeatCount="indefinite"/>';
  }
  function circlePath(r) { return "M" + -r + " 0a" + r + " " + r + " 0 1 0 " + 2 * r + " 0a" + r + " " + r + " 0 1 0 " + -2 * r + " 0"; }

  function scene(spec) {
    var out = "", t = 0;
    spec.split(";").forEach(function (item) {
      var w = item.trim().split(/\s+/), k = w.shift();
      if (k === "point") {
        var n = w.map(Number).filter(function (x) { return !isNaN(x); });
        if (n.length < 2) return;
        var d = "M" + n[0] + " " + n[1];
        for (var i = 2; i + 1 < n.length; i += 2) d += "L" + n[i] + " " + n[i + 1];
        out += '<text font-size="22" text-anchor="middle" y="20"' + css("wtin", 0.3, t) + ">\uD83D\uDC46" + loop(d, Math.max(2, n.length * 0.7), t) + "</text>";
        t += 0.6;
        return;
      }
      if (!COUNT.hasOwnProperty(k)) return;
      var v = w.splice(0, COUNT[k]).map(Number);
      if (v.length < COUNT[k] || v.some(isNaN)) return;
      var c = C.hasOwnProperty(w[0]) ? C[w.shift()] : C.white;
      var x = v[0], y = v[1], rest = w.join(" ");
      if (k === "wait") { t += x; return; }
      if (k === "line") out += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3], c, t);
      else if (k === "arrow") {
        var a = Math.atan2(v[3] - y, v[2] - x), tip = function (s) { return (v[2] - 9 * Math.cos(a + s)).toFixed(1) + " " + (v[3] - 9 * Math.sin(a + s)).toFixed(1); };
        out += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3] + "M" + tip(0.5) + "L" + v[2] + " " + v[3] + "L" + tip(-0.5), c, t);
      } else if (k === "flow") out += '<path class="live" d="M' + x + " " + y + "L" + v[2] + " " + v[3] + '" fill="none" stroke="' + c + '" stroke-width="3" stroke-dasharray="8 6"/>';
      else if (k === "curve") out += stroke("M" + x + " " + y + "Q" + v[2] + " " + v[3] + " " + v[4] + " " + v[5], c, t);
      else if (k === "path") { if (!PATH.test(rest)) return; out += stroke(rest, c, t); }
      else if (k === "box") out += stroke("M" + x + " " + y + "h" + v[2] + "v" + v[3] + "h" + -v[2] + "Z", c, t) + words(x + v[2] / 2, y + v[3] / 2 + 4, rest, c, 12, t + 0.3);
      else if (k === "bar") out += '<rect x="' + x + '" y="' + (y - v[3]) + '" width="' + v[2] + '" height="' + v[3] + '" rx="4" fill="' + c + '" opacity=".75"' + css("wtzoom", 0.7, t) + "/>" + words(x + v[2] / 2, y + 13, rest, c, 11, t);
      else if (k === "text") out += words(x, y, rest, c, 12, t);
      else if (k === "pop") out += words(x, y, rest, c, 22, t, "wtslam");
      else if (k === "emoji") out += words(x, y, rest, c, 30, t, "wtbounce");
      else if (k === "ring") out += '<circle cx="' + x + '" cy="' + y + '" r="' + v[2] + '" fill="none" stroke="' + c + '" stroke-width="3"' + css("wtzoom", 0.4, t, ",wtpulse 1s ease-in-out " + (t + 0.4).toFixed(2) + "s infinite") + "/>";
      else if (k === "mark") out += '<rect x="' + x + '" y="' + y + '" width="' + v[2] + '" height="' + v[3] + '" rx="4" fill="' + c + '" opacity=".25"' + css("wtin", 0.4, t) + '><animate attributeName="opacity" values=".12;.4;.12" dur="1.4s" repeatCount="indefinite"/></rect>';
      else if (k === "spot") out += '<path fill="#000" opacity=".55" fill-rule="evenodd" d="M0 0H300V160H0ZM' + (x - v[2]) + " " + y + "a" + v[2] + " " + v[2] + " 0 1 0 " + 2 * v[2] + " 0a" + v[2] + " " + v[2] + " 0 1 0 " + -2 * v[2] + ' 0"' + css("wtin", 0.5, t) + "/>";
      else if (k === "spin") out += '<g transform="translate(' + x + " " + y + ')"><circle r="' + v[2] + '" fill="none" stroke="' + c + '" stroke-width="4" stroke-dasharray="10 7"><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="3s" repeatCount="indefinite"/></circle></g>';
      else if (k === "orbit") out += '<g transform="translate(' + x + " " + y + ')"><circle r="' + v[2] + '" fill="none" stroke="' + C.grey + '" opacity=".5"/><circle r="5" fill="' + c + '">' + loop(circlePath(v[2]), 2.5, t) + "</circle></g>";
      else if (k === "move") {
        var dur = parseFloat(w.shift()) || 2, p = w.join(" ");
        if (!PATH.test(p)) return;
        out += '<circle r="5" fill="' + c + '"' + css("wtin", 0.2, t) + ">" + loop(p, dur, t) + "</circle>";
      }
      t += 0.25;
    });
    return out;
  }

  var init = window.wtLectureInit, made = 0;
  window.wtLectureInit = function (src) {
    init(String(src).replace(/^[ \t]*#@fx[ \t]+(.+?)[ \t\r]*$/gm, function (m, spec) {
      var name = "fx-" + (++made);
      window.wtArtScenes[name] = function () { return scene(spec); };
      return "#@art " + name;
    }));
  };
})();
