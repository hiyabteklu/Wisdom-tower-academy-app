/* signals.plot shape=sine|square|triangle|step|impulse|ramp|exp amp=1 cycles=2 (time plot). Parts: signal
 * signals.spectrum f=1,3,5 a=1,0.33,0.2. Parts: s1..
 * signals.conv x=1,1,1 h=1,2 : discrete convolution, calculated. Parts: x h y
 * control.rlocus poles=0,-2,-4 zeros=-5 : real poles and zeros. Parts: locus poles zeros */
(function () {
  var D = wtDraw;
  wtKit("signals.plot", function (items, o) {
    var n = +o.cycles || 2, A = o.amp === undefined ? 1 : +o.amp, s = o.shape, pts = [];
    var f = {
      sine: function (u) { return Math.sin(2 * Math.PI * n * u); },
      square: function (u) { return (n * u) % 1 < 0.5 ? 1 : -1; },
      triangle: function (u) { var p = (n * u + 0.25) % 1; return 1 - 4 * Math.abs(p - 0.5); },
      step: function (u) { return u < 0.3 ? 0 : 1; },
      ramp: function (u) { return u < 0.3 ? 0 : (u - 0.3) / 0.7; },
      exp: function (u) { return Math.exp(-4 * u); }
    }[s];
    if (!(A > 0 && n > 0 && n <= 8) || (!f && s !== "impulse")) throw new Error("shape= a known signal, amp above 0");
    var out = D.p("M24 80H290M24 14V146", "#64748b", 1) + D.t(290, 94, "t") + D.t(20, 34, +A, null, "end");
    if (s === "impulse") return out + D.part("signal", D.p("M24 80H280M110 80V30m-5 8l5 -8l5 8", "#67e8f9", 2.5));
    for (var i = 0; i <= 520; i++) pts.push([24 + i / 2, 80 - 50 * f(i / 520)]);
    return out + D.part("signal", D.p(D.xy(pts), "#67e8f9"));
  });

  function stems(v, x0, width, base, high, color) {
    var m = Math.max.apply(null, v.map(Math.abs)) || 1, gap = width / v.length;
    return D.p("M" + x0 + " " + base + "h" + width, "#64748b", 1) + v.map(function (y, i) {
      var x = x0 + gap * (i + 0.5), top = base - high * y / m;
      return D.p("M" + x + " " + base + "V" + top, color) + D.c(x, top, 2.5, color, color) + D.t(x, y < 0 ? top + 12 : top - 5, +y.toFixed(2), color);
    }).join("");
  }
  wtKit("signals.conv", function (items, o) {
    var x = D.nums(o.x), h = D.nums(o.h), y = [];
    if (x.length > 6 || h.length > 6) throw new Error("at most 6 samples each");
    x.forEach(function (a, i) { h.forEach(function (b, j) { y[i + j] = (y[i + j] || 0) + a * b; }); });
    return D.part("x", stems(x, 14, 120, 58, 34, "#67e8f9") + D.t(74, 72, "x[n]")) + D.part("h", stems(h, 166, 120, 58, 34, "#f9a8d4") + D.t(226, 72, "h[n]")) +
      D.part("y", stems(y, 14, 272, 136, 40, "#86efac") + D.t(150, 156, "y[n] = x[n] * h[n]", "#86efac"));
  });

  wtKit("signals.spectrum", function (items, o) {
    var f = D.nums(o.f), a = D.nums(o.a);
    if (f.length !== a.length || f.length > 7 || f.some(function (v) { return v < 0; }) || a.some(function (v) { return v < 0; })) throw new Error("f= and a= need the same count, up to 7");
    var top = Math.max.apply(null, f) || 1, m = Math.max.apply(null, a) || 1;
    return D.p("M24 130H290M24 20V130", "#64748b", 1) + D.t(282, 156, "frequency", null, "end") + f.map(function (v, i) {
      var x = 40 + 230 * v / top, y = 130 - 95 * a[i] / m;
      return D.part("s" + (i + 1), D.p("M" + x + " 130V" + y, "#67e8f9", 4) + D.t(x, y - 5, a[i]) + D.t(x, 143, v));
    }).join("");
  });

  // roots of den + K num (monic den), by Durand-Kerner
  function poly(r) { var c = [1]; r.forEach(function (a) { var n = c.concat(0); for (var i = 1; i < n.length; i++) n[i] -= a * c[i - 1]; c = n; }); return c; }
  function roots(c) {
    var n = c.length - 1, z = [], i, k, it;
    for (i = 0; i < n; i++) z.push([3 * Math.cos(2 * Math.PI * i / n + 0.4), 3 * Math.sin(2 * Math.PI * i / n + 0.4)]);
    for (it = 0; it < 200; it++) for (i = 0; i < n; i++) {
      var vr = c[0], vi = 0, dr = c[0], di = 0, t;
      for (k = 1; k <= n; k++) { t = vr * z[i][0] - vi * z[i][1] + c[k]; vi = vr * z[i][1] + vi * z[i][0]; vr = t; }
      for (k = 0; k < n; k++) if (k !== i) { var ar = z[i][0] - z[k][0], ai = z[i][1] - z[k][1]; t = dr * ar - di * ai; di = dr * ai + di * ar; dr = t; }
      var den = dr * dr + di * di || 1e-12;
      z[i] = [z[i][0] - (vr * dr + vi * di) / den, z[i][1] - (vi * dr - vr * di) / den];
    }
    return z;
  }
  wtKit("control.rlocus", function (items, o) {
    var p = D.nums(o.poles), z = o.zeros ? D.nums(o.zeros) : [];
    if (p.length > 4 || z.length >= p.length || p.concat(z).some(function (v) { return Math.abs(v) > 20; })) throw new Error("1 to 4 poles, fewer zeros, within -20..20");
    var den = poly(p), num = poly(z), R = Math.max.apply(null, p.concat(z).map(Math.abs).concat(2)) * 1.4, s = 70 / R, dots = "";
    function X(v) { return 180 + v * s; }
    function Y(v) { return 80 - v * s; }
    for (var i = 0; i <= 260; i++) {
      var K = Math.pow(10, -2 + 6 * i / 260), c = den.slice();
      for (var k = 0; k < num.length; k++) c[c.length - num.length + k] += K * num[k];
      roots(c).forEach(function (r) { if (X(r[0]) > 4 && X(r[0]) < 296 && Y(r[1]) > 4 && Y(r[1]) < 160) dots += "M" + X(r[0]).toFixed(1) + " " + Y(r[1]).toFixed(1) + "h.1"; });
    }
    return D.p("M10 80H292M180 6V156", "#64748b", 1) + D.t(292, 94, "Re", null, "end") + D.t(188, 14, "Im", null, "start") +
      D.part("locus", '<path d="' + dots + '" stroke="#67e8f9" stroke-width="2" stroke-linecap="round" fill="none"/>') +
      D.part("poles", p.map(function (v) { return D.p("M" + (X(v) - 4) + " 76l8 8m0 -8l-8 8", "#f87171", 2.5) + D.t(X(v), 98, v, "#f87171"); }).join("")) +
      D.part("zeros", z.map(function (v) { return D.c(X(v), 80, 4.5, "#86efac", "none") + D.t(X(v), 68, v, "#86efac"); }).join(""));
  });
})();
