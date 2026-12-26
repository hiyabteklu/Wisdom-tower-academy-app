/* control.bode gain=10 poles=1,100 zeros=10 : gain*(1+s/z)/(1+s/p); 0 means a pole or zero at s=0. Parts: mag, phase.
 * control.loop g=G(s) h=H(s) : negative feedback loop. Parts: input, sum, forward, output, feedback. */
(function () {
  function t(x, y, s, c) { return '<text x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="10" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function p(d, c) { return '<path d="' + d + '" fill="none" stroke="' + (c || "#94a3b8") + '" stroke-width="2"/>'; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }

  wtKit("control.bode", function (items, o) {
    var K = o.gain === undefined ? 1 : +o.gain;
    var zeros = o.zeros === undefined ? [] : String(o.zeros).split(",").map(Number), poles = o.poles === undefined ? [] : String(o.poles).split(",").map(Number);
    var all = zeros.concat(poles);
    if (!K || !all.length || all.some(function (c) { return !(c >= 0); })) throw new Error("need a gain and corner frequencies of 0 or more");
    var corners = all.filter(function (c) { return c > 0; });
    var lo = Math.floor(Math.log10(corners.length ? Math.min.apply(null, corners) : 1)) - 1, hi = Math.ceil(Math.log10(corners.length ? Math.max.apply(null, corners) : 1)) + 1;
    var mag = [], ph = [];
    for (var i = 0; i <= 120; i++) {
      var w = Math.pow(10, lo + (hi - lo) * i / 120), m = 20 * Math.log10(Math.abs(K)), a = K < 0 ? 180 : 0;
      [[zeros, 1], [poles, -1]].forEach(function (g) {
        g[0].forEach(function (c) {
          m += g[1] * 20 * Math.log10(c ? Math.hypot(1, w / c) : w);
          a += g[1] * (c ? Math.atan(w / c) * 180 / Math.PI : 90);
        });
      });
      mag.push(m); ph.push(a);
    }
    function x(e) { return 40 + (e - lo) / (hi - lo) * 250; }
    function plot(id, v, top, c, unit) {
      var min = Math.min.apply(null, v), max = Math.max.apply(null, v), span = max - min || 1;
      var d = "M" + v.map(function (y, i) { return (40 + i * 250 / 120).toFixed(1) + " " + (top + 56 - (y - min) / span * 52).toFixed(1); }).join("L");
      return part(id, p("M40 " + top + "v60h250") + p(d, c) + t(18, top + 10, Math.round(max), c) + t(18, top + 58, Math.round(min), c) + t(18, top + 34, unit, c));
    }
    var marks = corners.map(function (c) { var X = x(Math.log10(c)).toFixed(1); return '<path d="M' + X + ' 6V140" stroke="#475569" stroke-dasharray="3 3"/>' + t(+X, 156, c); }).join("");
    return marks + plot("mag", mag, 6, "#67e8f9", "dB") + plot("phase", ph, 80, "#f9a8d4", "deg");
  });

  wtKit("control.loop", function (items, o) {
    function block(y, label) { return '<rect x="115" y="' + y + '" width="80" height="30" rx="5" fill="none" stroke="#67e8f9" stroke-width="2"/>' + t(155, y + 19, label); }
    var g = o.g || "G", h = o.h || "H";
    if (g.length > 12 || h.length > 12) throw new Error("block labels: 12 characters at most");
    return part("input", p("M16 50H58M52 46l6 4l-6 4") + t(20, 42, "R")) +
      part("sum", '<circle cx="70" cy="50" r="11" fill="none" stroke="#fde047" stroke-width="2"/>' + t(70, 54, "Σ") + t(55, 66, "+") + t(82, 72, "−")) +
      part("forward", p("M81 50H115M109 46l6 4l-6 4M195 50H240") + block(35, g)) +
      part("output", p("M240 50H282M276 46l6 4l-6 4") + t(276, 42, "Y")) +
      part("feedback", p("M240 50V110H195M201 106l-6 4l6 4M115 110H70V61M66 67l4 -6l4 6") + block(95, h)) +
      t(150, 150, "Y/R = " + g + " / (1 + " + g + "·" + h + ")", "#86efac");
  });
})();
