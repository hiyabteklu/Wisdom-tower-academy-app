/* mechanics.wave amp=2 cycles=3. Parts: wave wavelength amplitude
 * fields.charges q=1,-1 (one or two charges). Parts: lines q1 q2
 * mechanics.projectile v=20 angle=45. Parts: path apex range velocity
 * mechanics.beam length=6 with "#@+ load at=2 f=10". Parts: beam load1.. ra rb shear */
(function () {
  var D = wtDraw;
  wtKit("mechanics.wave", function (items, o) {
    var n = +o.cycles || 2, A = +o.amp || 1;
    if (!(n >= 1.5 && n <= 6 && A > 0)) throw new Error("cycles 1.5 to 6, amp above 0");
    var pts = [], L = 260 / n;
    for (var x = 0; x <= 260; x += 2) pts.push([20 + x, 80 - 40 * Math.sin(2 * Math.PI * x / L)]);
    return D.p("M20 80H284", "#64748b", 1) + D.part("wave", D.p(D.xy(pts), "#67e8f9")) +
      D.part("wavelength", D.p("M" + (20 + L / 4) + " 30h" + L + "m0 -5v10M" + (20 + L / 4) + " 25v10", "#fde047") + D.t(20 + 0.75 * L, 20, "wavelength", "#fde047")) +
      D.part("amplitude", D.p("M" + (20 + L / 4) + " 80V40", "#f9a8d4") + D.t(24 + L / 4, 96, "amplitude " + A, "#f9a8d4"));
  });

  wtKit("fields.charges", function (items, o) {
    var q = D.nums(o.q);
    if (q.length > 2 || q.some(function (v) { return !v; })) throw new Error("q= one or two non-zero charges");
    var c = q.map(function (v, i) { return { q: v, x: q.length === 1 ? 150 : 100 + i * 100, y: 80 }; });
    var positive = c.filter(function (k) { return k.q > 0; }), from = positive.length ? positive : c, dir = positive.length ? 1 : -1;
    var most = Math.max.apply(null, q.map(Math.abs)), lines = "";
    from.forEach(function (s) {
      var n = Math.max(6, Math.round(12 * Math.abs(s.q) / most));
      for (var i = 0; i < n; i++) {
        var a = 2 * Math.PI * (i + 0.5) / n, x = s.x + 12 * Math.cos(a), y = 80 + 12 * Math.sin(a), pts = [[x, y]];
        for (var k = 0; k < 160; k++) {
          var ex = 0, ey = 0, hit = false;
          c.forEach(function (h) { var dx = x - h.x, dy = y - h.y, r = Math.sqrt(dx * dx + dy * dy); if (r < 11 && h !== s) hit = true; ex += h.q * dx / (r * r * r); ey += h.q * dy / (r * r * r); });
          var m = Math.sqrt(ex * ex + ey * ey);
          if (hit || !m) break;
          x += dir * 3 * ex / m; y += dir * 3 * ey / m;
          if (x < 4 || x > 296 || y < 4 || y > 160) break;
          pts.push([x, y]);
        }
        if (pts.length > 8) {
          var at = Math.min(pts.length - 1, 12), u = pts[at - 1], v = pts[at], ang = Math.atan2(dir * (v[1] - u[1]), dir * (v[0] - u[0]));
          lines += D.p(D.xy(pts), "#67e8f9", 1.2) + D.p(D.xy([[v[0] - 5 * Math.cos(ang - 0.6), v[1] - 5 * Math.sin(ang - 0.6)], v, [v[0] - 5 * Math.cos(ang + 0.6), v[1] - 5 * Math.sin(ang + 0.6)]]), "#67e8f9", 1.2);
        }
      }
    });
    return D.part("lines", lines) + c.map(function (h, i) { return D.part("q" + (i + 1), D.c(h.x, 80, 11, h.q > 0 ? "#f87171" : "#60a5fa") + D.t(h.x, 84, (h.q > 0 ? "+" : "") + h.q)); }).join("");
  });

  wtKit("mechanics.projectile", function (items, o) {
    var v = +o.v, a = +o.angle * Math.PI / 180;
    if (!(v > 0 && +o.angle > 0 && +o.angle < 90)) throw new Error("v above 0 and angle between 0 and 90");
    var g = 9.8, T = 2 * v * Math.sin(a) / g, R = v * Math.cos(a) * T, H = Math.pow(v * Math.sin(a), 2) / (2 * g);
    var s = Math.min(240 / R, 100 / H), pts = [];
    for (var i = 0; i <= 40; i++) { var t = T * i / 40; pts.push([30 + s * v * Math.cos(a) * t, 130 - s * (v * Math.sin(a) * t - g * t * t / 2)]); }
    var mid = 30 + s * R / 2, top = 130 - s * H;
    return D.p("M20 130H285", "#64748b") + D.part("path", D.p(D.xy(pts), "#67e8f9")) +
      D.part("velocity", D.p("M30 130l" + (30 * Math.cos(a)).toFixed(1) + " " + (-30 * Math.sin(a)).toFixed(1), "#fde047", 3) + D.t(8, 146, v + " m/s at " + o.angle + "\u00b0", "#fde047", "start")) +
      D.part("apex", D.p("M" + mid + " " + top + "V130", "#f9a8d4", 1) + D.t(mid, top - 7, "H = " + H.toFixed(1) + " m", "#f9a8d4")) +
      D.part("range", D.t(290, 146, "R = " + R.toFixed(1) + " m, t = " + T.toFixed(2) + " s", "#86efac", "end"));
  });

  wtKit("mechanics.beam", function (items, o) {
    var L = +o.length, total = 0, moment = 0;
    if (!(L > 0) || !items.length || items.length > 4) throw new Error("length= above 0 and 1 to 4 loads");
    var loads = items.map(function (it) {
      var at = +it.at, f = +it.f;
      if (it._[0] !== "load" || !(at >= 0 && at <= L && f > 0)) throw new Error("each line is: load at=.. f=..");
      total += f; moment += f * at;
      return { at: at, f: f };
    });
    var rb = moment / L, ra = total - rb;
    function X(x) { return 30 + 240 * x / L; }
    function r(v) { return +v.toFixed(2); }
    var out = D.part("beam", D.p("M30 50H270", "#e2e8f0", 5));
    out += loads.map(function (l, i) { return D.part("load" + (i + 1), D.p("M" + X(l.at) + " 18V46m-4 -6l4 6l4 -6", "#f87171") + D.t(X(l.at), 13, l.f + " kN", "#f87171")); }).join("");
    out += D.part("ra", D.p("M30 54l-7 11h14Z", "#86efac") + D.t(30, 77, "Ra " + r(ra), "#86efac")) + D.part("rb", D.p("M270 54l-7 11h14Z", "#86efac") + D.t(270, 77, "Rb " + r(rb), "#86efac"));
    var sorted = loads.slice().sort(function (a, b) { return a.at - b.at; }), V = ra, k = 36 / Math.max(ra, rb, 1e-9), pts = [[30, 118], [30, 118 - k * V]];
    sorted.forEach(function (l) { pts.push([X(l.at), 118 - k * V]); V -= l.f; pts.push([X(l.at), 118 - k * V]); });
    pts.push([270, 118 - k * V], [270, 118]);
    return out + D.part("shear", D.p("M30 118H270", "#64748b", 1) + D.p(D.xy(pts), "#fde047") + D.t(150, 162, "shear force (kN)", "#fde047"));
  });
})();
