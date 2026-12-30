/* Stage engine 7: time circuits, AC, transistor load line, unit circle, medium waves. Docs: docs/LECTURE_STAGE7.md. Needs stage3.js.
 * Progress: #@do ID run part (plays and repeats) or #@do ID to part t=1 (one pass). */
(function (root) {
  if (root.wtStage7 || !root.wtStage3) return;
  var S3 = root.wtStage3, NS = "http://www.w3.org/2000/svg", TAU = Math.PI * 2;
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function el(tag, at, g) { var e = document.createElementNS(NS, tag); for (var k in at) e.setAttribute(k, at[k]); g.appendChild(e); return e; }
  function line(g, c, w) { return el("path", { fill: "none", stroke: c, "stroke-width": w || 2, "stroke-linecap": "round" }, g); }
  function dot(g, c) { return el("circle", { r: 3.5, fill: c }, g); }
  function text(g, x, y, c) { return el("text", { x: x, y: y, fill: c, "font-size": 9, "font-weight": 700 }, g); }
  function put(c, x, y) { c.setAttribute("cx", x.toFixed(1)); c.setAttribute("cy", y.toFixed(1)); }
  function path(f, n, upto) { var d = "", m = Math.round(n * upto); for (var i = 0; i <= m; i++) { var q = f(i / n); d += (i ? "L" : "M") + q[0].toFixed(1) + " " + q[1].toFixed(1); } return d || "M0 0"; }
  function clock(s, time, per) { return s.run > 0 ? (time % per) / per : Math.max(0, Math.min(1, num(s.t, 0))); }
  function part(draw) { return { line: null, draw: draw, live: false, continuous: true }; }

  /* series step response. type=rc|rl|rlc, volt, res (ohm), cap (F), ind (H) */
  function step(type, V, R, C, L) {
    if (type === "rl") return { tau: L / R, end: 5 * L / R, y: function (t) { return V / R * (1 - Math.exp(-t * R / L)); }, top: V / R, unit: "A", name: "i" };
    if (type === "rlc") {
      var a = R / (2 * L), w0 = 1 / Math.sqrt(L * C), end = Math.max(6 / a, 3 * TAU / w0);
      var y = function (t) {
        if (a < w0 * 0.999) { var wd = Math.sqrt(w0 * w0 - a * a); return V * (1 - Math.exp(-a * t) * (Math.cos(wd * t) + a / wd * Math.sin(wd * t))); }
        if (a <= w0 * 1.001) return V * (1 - Math.exp(-a * t) * (1 + a * t));
        var k = Math.sqrt(a * a - w0 * w0), s1 = -a + k, s2 = -a - k; return V * (1 + (s2 * Math.exp(s1 * t) - s1 * Math.exp(s2 * t)) / (s1 - s2));
      };
      if (a > w0) end = 6 / (a - Math.sqrt(a * a - w0 * w0));
      return { end: end, y: y, top: a < w0 ? 2 * V : V, unit: "V", name: "vC" };
    }
    return { tau: R * C, end: 5 * R * C, y: function (t) { return V * (1 - Math.exp(-t / (R * C))); }, top: V, unit: "V", name: "vC" };
  }
  function transient(p, g) {
    var w = num(p.w, 150), h = num(p.h, 80), m = step(p.type || "rc", num(p.volt, 10), num(p.res, 1000), num(p.cap, 1e-6), num(p.ind, 0.01));
    function f(u) { return [u * w, -m.y(u * m.end) / m.top * h]; }
    line(g, "#94a3b8", 1).setAttribute("d", "M0 " + -h + "L0 0L" + w + " 0");
    var c = line(g, "#22d3ee"), d = dot(g, "#fbbf24"), t = text(g, 4, -h - 4, "#e2e8f0");
    return part(function (s, time) {
      var u = clock(s, time, 5), q = f(u); c.setAttribute("d", path(f, 90, u)); put(d, q[0], q[1]);
      t.textContent = m.name + " = " + m.y(u * m.end).toFixed(2) + " " + m.unit + (m.tau ? "   t = " + (u * m.end / m.tau).toFixed(1) + " tau" : "");
    });
  }

  /* series RLC on AC: source voltage and current with the true phase. res, ind, cap, freq */
  function impedance(R, L, C, f) { var X = TAU * f * L - (C > 0 ? 1 / (TAU * f * C) : 0); return { z: Math.hypot(R, X), phi: Math.atan2(X, R) }; }
  function ac(p, g) {
    var w = num(p.w, 180), h = num(p.h, 35), z = impedance(num(p.res, 100), num(p.ind, 0), num(p.cap, 0), num(p.freq, 50));
    line(g, "#94a3b8", 1).setAttribute("d", "M0 0L" + w + " 0");
    var v = line(g, "#fbbf24"), i = line(g, "#22d3ee"), dv = dot(g, "#fbbf24"), di = dot(g, "#22d3ee");
    var deg = z.phi * 180 / Math.PI;
    text(g, 0, h + 14, "#e2e8f0").textContent = Math.abs(deg) < 1 ? "current in phase" : "current " + (deg > 0 ? "lags " : "leads ") + Math.abs(deg).toFixed(0) + " deg";
    return part(function (s, time) {
      var ph = s.run > 0 ? time * 2.5 : num(s.t, 0) * TAU;
      function fv(u) { return [u * w, -h * Math.sin(u * 2 * TAU - ph)]; }
      function fi(u) { return [u * w, -h * 0.65 * Math.sin(u * 2 * TAU - ph - z.phi)]; }
      v.setAttribute("d", path(fv, 100, 1)); i.setAttribute("d", path(fi, 100, 1));
      put(dv, w / 2, fv(0.5)[1]); put(di, w / 2, fi(0.5)[1]);
    });
  }

  /* common emitter load line. vcc, rc (ohm), beta, ib (uA), swing (uA) */
  function qpoint(vcc, rc, beta, ib) { var sat = vcc / rc, ic = Math.max(0, Math.min(sat, beta * ib * 1e-6)); return { ic: ic, vce: vcc - ic * rc, sat: sat, region: ib <= 0 ? "cut-off" : ic >= sat ? "saturation" : "active" }; }
  function bjt(p, g) {
    var w = num(p.w, 150), h = num(p.h, 90), V = num(p.vcc, 12), R = num(p.rc, 2000), B = num(p.beta, 100), sat = V / R;
    line(g, "#94a3b8", 1).setAttribute("d", "M0 " + (-h - 8) + "L0 0L" + (w + 8) + " 0");
    line(g, "#a78bfa").setAttribute("d", "M0 " + -h + "L" + w + " 0");
    var d = dot(g, "#fbbf24"), drop = line(g, "#fbbf24", 1), t = text(g, 10, -h - 8, "#e2e8f0");
    drop.setAttribute("stroke-dasharray", "3 3");
    return part(function (s, time) {
      var ib = num(p.ib, 30) + (s.run > 0 ? Math.sin(time * 2) * num(p.swing, 0) : 0), q = qpoint(V, R, B, ib);
      var x = q.vce / V * w, y = -q.ic / sat * h; put(d, x, y); drop.setAttribute("d", "M0 " + y + "L" + x + " " + y + "L" + x + " 0");
      t.textContent = "IC " + (q.ic * 1000).toFixed(2) + " mA  VCE " + q.vce.toFixed(1) + " V  " + q.region;
    });
  }

  /* unit circle tracing sine and cosine. size = radius */
  function unit(p, g) {
    var R = num(p.size, 35), W = num(p.w, 120);
    el("circle", { r: R, fill: "none", stroke: "#94a3b8" }, g);
    line(g, "#64748b", 1).setAttribute("d", "M" + -R + " 0L" + (R + 12 + W) + " 0M0 " + -R + "L0 " + R);
    var arm = line(g, "#e2e8f0"), sn = line(g, "#22d3ee", 3), cs = line(g, "#f472b6", 3), wave = line(g, "#22d3ee"), d = dot(g, "#fbbf24"), t = text(g, -R, R + 14, "#e2e8f0");
    return part(function (s, time) {
      var u = clock(s, time, 6), a = u * TAU, x = R * Math.cos(a), y = -R * Math.sin(a);
      arm.setAttribute("d", "M0 0L" + x + " " + y); sn.setAttribute("d", "M" + x + " 0L" + x + " " + y); cs.setAttribute("d", "M0 0L" + x + " 0"); put(d, x, y);
      wave.setAttribute("d", path(function (v) { return [R + 12 + v * W, -R * Math.sin(v * TAU)]; }, 80, u));
      t.textContent = Math.round(u * 360) + " deg   sin " + Math.sin(a).toFixed(2) + "   cos " + Math.cos(a).toFixed(2);
    });
  }

  /* particles in a medium. mode=transverse|long */
  function medium(p, g) {
    var w = num(p.w, 220), amp = num(p.amp, 12), n = 33, dots = [];
    for (var i = 0; i < n; i++) dots.push(dot(g, i === 16 ? "#fbbf24" : "#22d3ee"));
    return part(function (s, time) {
      var ph = s.run > 0 ? time * 4 : num(s.t, 0) * TAU;
      dots.forEach(function (d, i) { var x = i * w / (n - 1), o = amp * Math.sin(x / w * 3 * TAU - ph); if (p.mode === "long") put(d, x + o * 0.6, 0); else put(d, x, o); });
    });
  }

  root.wtStage7 = { step: step, impedance: impedance, qpoint: qpoint };
  S3.kinds.transient = transient; S3.kinds.ac = ac; S3.kinds.bjt = bjt; S3.kinds.unitcircle = unit; S3.kinds.medium = medium;
})(typeof window === "undefined" ? globalThis : window);
