/* optics.lens f=10 u=30 h=8  (thin lens; f below 0 is diverging). Parts: lens, object, rays, image.
 * thermo.pv: "#@+ state label=A v=1 p=4 to=isothermal" (to = line, isothermal or adiabatic, the path to the next state).
 * close=yes on the figure joins the last state to the first. Parts: state1.., path1.. */
(function () {
  function t(x, y, s, c) { return '<text x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="10" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function p(pts, c, dash) { return '<path d="M' + pts.map(function (q) { return q[0].toFixed(1) + " " + q[1].toFixed(1); }).join("L") + '" fill="none" stroke="' + c + '" stroke-width="2"' + (dash ? ' stroke-dasharray="4 3"' : "") + "/>"; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }
  wtKit("optics.lens", function (items, o) {
    var f = +o.f, u = +o.u, h = +o.h || 1;
    if (!(u > 0) || !f || u === f) throw new Error("need f (not 0) and u above 0, with u different from f");
    var v = 1 / (1 / f - 1 / u), m = -v / u, hi = m * h;
    var kx = 135 / Math.max(u, Math.abs(v), Math.abs(f)), ky = 60 / Math.max(h, Math.abs(hi));
    function at(x, y) { return [150 + x * kx, 80 - y * ky]; }
    var tip = at(-u, h), img = at(v, hi), top = at(0, h);
    function arrow(x, y, c) { var a = at(x, 0), b = at(x, y), d = y > 0 ? 6 : -6; return p([a, b], c) + p([[b[0] - 4, b[1] + d], b, [b[0] + 4, b[1] + d]], c); }
    var far = v > 0 ? img : [2 * top[0] - img[0], 2 * top[1] - img[1]];
    var rays = p([tip, top, far], "#fde047") + p([tip, at(0, 0), v > 0 ? img : at(u, -h)], "#f9a8d4");
    if (v < 0) rays += p([top, img], "#fde047", true) + p([tip, img], "#f9a8d4", true);
    var lens = p([at(0, 0).map(function (n, i) { return i ? 10 : n; }), [150, 150]], "#94a3b8") + p([[4, 80], [296, 80]], "#475569") +
      t(at(f, 0)[0], 92, "F") + t(at(-f, 0)[0], 92, "F");
    return part("lens", lens) + part("object", arrow(-u, h, "#67e8f9")) + part("rays", rays) +
      part("image", arrow(v, hi, "#86efac") + t(150, 158, "v = " + Math.round(v * 100) / 100 + ", m = " + Math.round(m * 100) / 100, "#86efac"));
  });
  wtKit("thermo.pv", function (items, o) {
    var s = items.map(function (it) {
      var v = +it.v, pr = +it.p;
      if (it._[0] !== "state" || !(v > 0) || !(pr > 0)) throw new Error("each line is: state v=.. p=..");
      return { v: v, p: pr, to: it.to || "line", label: it.label || "" };
    });
    if (s.length < 2 || s.length > 6) throw new Error("use 2 to 6 states");
    var V = 1.15 * Math.max.apply(null, s.map(function (a) { return a.v; })), P = 1.15 * Math.max.apply(null, s.map(function (a) { return a.p; }));
    function at(v, pr) { return [30 + v / V * 260, 140 - pr / P * 128]; }
    var out = p([[30, 8], [30, 140], [292, 140]], "#94a3b8") + t(20, 14, "P") + t(294, 153, "V");
    s.forEach(function (a, i) {
      var b = s[i + 1] || (o.close === "yes" && s[0]);
      if (!b) return;
      var n = a.to === "isothermal" ? 1 : a.to === "adiabatic" ? 1.4 : 0;
      if (!n && a.to !== "line") throw new Error("unknown path " + a.to);
      if (n && Math.abs(b.p * Math.pow(b.v, n) / (a.p * Math.pow(a.v, n)) - 1) > 0.02) throw new Error("state " + (i + 1) + " to the next is not " + a.to);
      var pts = [];
      for (var k = 0; k <= 30; k++) { var v = a.v + (b.v - a.v) * k / 30; pts.push(at(v, a.p * Math.pow(a.v / v, n))); }
      out += part("path" + (i + 1), p(n ? pts : [at(a.v, a.p), at(b.v, b.p)], "#67e8f9"));
    });
    return out + s.map(function (a, i) {
      var q = at(a.v, a.p);
      return part("state" + (i + 1), '<circle cx="' + q[0].toFixed(1) + '" cy="' + q[1].toFixed(1) + '" r="3.5" fill="#fde047"/>' + t(q[0] + 9, q[1] - 6, a.label, "#fde047"));
    }).join("");
  });
})();
