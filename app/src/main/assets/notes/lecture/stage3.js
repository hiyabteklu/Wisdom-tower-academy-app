/* Stage engine 3: graphs from formulas, 3D, phasors, circuit symbols, live values. Docs: docs/LECTURE_STAGE3.md.
 * Adds #@part kinds on top of stage.js (which keeps move, show, draw, to, run). No eval; DOM calls only. */
(function (root) {
  if (root.wtStage3) return;
  var NS = "http://www.w3.org/2000/svg", TAU = 6.283185307;
  var C = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", violet: "#c4b5fd", white: "#e2e8f0", grey: "#94a3b8", red: "#f87171", orange: "#fdba74", blue: "#60a5fa" };
  var F = { sin: Math.sin, cos: Math.cos, tan: Math.tan, exp: Math.exp, ln: Math.log, log: function (v) { return Math.log(v) / Math.LN10; },
    sqrt: Math.sqrt, abs: Math.abs, sign: Math.sign, floor: Math.floor, atan: Math.atan, step: function (v) { return v < 0 ? 0 : 1; },
    sinc: function (v) { return v ? Math.sin(v) / v : 1; } };
  var has = Object.prototype.hasOwnProperty;

  /* formula text to a function of {x,z,a,k,t,p} */
  function expr(src) {
    var s = String(src || "0").replace(/\s+/g, ""), i = 0, bad = false;
    function eat(c) { if (s[i] === c) { i++; return true; } return false; }
    function sum() { var l = prod(); for (;;) { if (eat("+")) l = bin(l, prod(), 0); else if (eat("-")) l = bin(l, prod(), 1); else return l; } }
    function prod() { var l = unary(); for (;;) { if (eat("*")) l = bin(l, unary(), 2); else if (eat("/")) l = bin(l, unary(), 3); else return l; } }
    function unary() { if (eat("-")) { var u = unary(); return function (v) { return -u(v); }; } var b = atom(); return eat("^") ? bin(b, unary(), 4) : b; }
    function bin(a, b, o) { return function (v) { var p = a(v), q = b(v); return o === 0 ? p + q : o === 1 ? p - q : o === 2 ? p * q : o === 3 ? p / q : Math.pow(p, q); }; }
    function atom() {
      var m;
      if (eat("(")) { var e = sum(); if (!eat(")")) bad = true; return e; }
      if ((m = /^\d*\.?\d+/.exec(s.slice(i)))) { i += m[0].length; var n = +m[0]; return function () { return n; }; }
      if ((m = /^[a-z]+/.exec(s.slice(i)))) {
        var w = m[0]; i += w.length;
        if (has.call(F, w)) { var arg = atom(); return function (v) { return F[w](arg(v)); }; }
        if (w === "pi") return function () { return Math.PI; };
        if (w === "e") return function () { return Math.E; };
        return function (v) { return has.call(v, w) ? v[w] : NaN; };
      }
      bad = true; i++; return function () { return NaN; };
    }
    var f = sum();
    return bad || i < s.length ? function () { return NaN; } : f;
  }
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function range(v, a, b) { var m = String(v || "").split(".."); return m.length === 2 && +m[1] > +m[0] ? [+m[0], +m[1]] : [a, b]; }
  function el(tag, at, g) { var e = document.createElementNS(NS, tag); for (var k in at) e.setAttribute(k, at[k]); g.appendChild(e); return e; }
  function path(g, c, w) { return el("path", { d: "M0 0", stroke: c, "stroke-width": w, fill: "none", "stroke-linecap": "round", "stroke-linejoin": "round" }, g); }
  function text(g, c, size) { return el("text", { fill: c, "font-size": size, "font-weight": 700, "text-anchor": "middle" }, g); }
  function put(t, s, x, y) { t.textContent = s; t.setAttribute("x", x); t.setAttribute("y", y); }
  function f1(n) { return n.toFixed(1); }
  function line(pts) { var d = "", up = true; pts.forEach(function (q) { if (!q) { up = true; return; } d += (up ? "M" : "L") + f1(q[0]) + " " + f1(q[1]); up = false; }); return d || "M0 0"; }
  function head(a, b) { var x = b[0] - a[0], y = b[1] - a[1], n = Math.sqrt(x * x + y * y) || 1, u = x / n * 6, v = y / n * 6; return line([a, b, null, [b[0] - u - v * 0.6, b[1] - v + u * 0.6], b, [b[0] - u + v * 0.6, b[1] - v - u * 0.6]]); }

  /* each kind: build(part, g, colour) returns { line, draw(cur, time) }. Origin is the part's x,y */
  function plane(p) {
    var w = num(p.w, 220), h = num(p.h, 120), X = range(p.xr, 0, 10), Y = range(p.yr, -1, 1);
    return { w: w, h: h, X: X, Y: Y, at: function (x, y) { return [(x - X[0]) / (X[1] - X[0]) * w, -(y - Y[0]) / (Y[1] - Y[0]) * h]; } };
  }
  var K = {
    graph: function (p, g, c) {
      var P = plane(p), axes = path(g, c, 1.5), zx = Math.min(Math.max(0, P.X[0]), P.X[1]), zy = Math.min(Math.max(0, P.Y[0]), P.Y[1]), o = P.at(zx, zy), d = head([0, o[1]], [P.w, o[1]]) + head([o[0], 0], [o[0], -P.h]);
      for (var i = 0; i <= 4; i++) {
        var x = P.X[0] + (P.X[1] - P.X[0]) * i / 4, y = P.Y[0] + (P.Y[1] - P.Y[0]) * i / 4, a = P.at(x, zy), b = P.at(zx, y);
        d += line([[a[0], a[1] - 3], [a[0], a[1] + 3]]) + line([[b[0] - 3, b[1]], [b[0] + 3, b[1]]]);
        put(text(g, c, 8), +x.toFixed(2), a[0], a[1] + 12); if (y !== zy) put(text(g, c, 8), +y.toFixed(2), b[0] - 12, b[1] + 3);
      }
      axes.setAttribute("d", d);
      put(text(g, c, 10), p.xl || "", P.w, o[1] - 6); put(text(g, c, 10), p.yl || "", o[0], -P.h - 5);
      return { line: axes, draw: function () {} };
    },
    func: function (p, g, c) {
      var P = plane(p), f = expr(p.f), q = p.g ? expr(p.g) : null, U = range(p.u, P.X[0], P.X[1]);
      var area = el("path", { fill: c, opacity: 0.25 }, g), main = path(g, c, num(p.width, 2.5)), tan = path(g, C.white, 1.5), dot = el("circle", { r: 0, fill: C.white }, g), read = text(g, C.white, 10);
      return { line: main, draw: function (s) {
        var v = { a: s.a, k: s.k, t: s.t, p: s.ph * Math.PI / 180 };
        function at(x) { v.x = x; var y = q ? q(v) : f(v), px = q ? f(v) : x; return isFinite(y) && isFinite(px) && y >= P.Y[0] && y <= P.Y[1] && px >= P.X[0] && px <= P.X[1] ? P.at(px, y) : null; }
        var pts = []; for (var i = 0; i <= 200; i++) pts.push(at(U[0] + (U[1] - U[0]) * i / 200));
        main.setAttribute("d", line(pts));
        /* area under the curve: smooth, or n = cycles rectangles (Riemann sum) */
        if (p.shade && !q) {
          var R = range(p.shade, U[0], U[1]), n = p.rect === "1" ? Math.max(1, Math.round(s.cycles)) : 120, dx = (R[1] - R[0]) / n, d = "", total = 0;
          for (var j = 0; j < n; j++) {
            v.x = R[0] + dx * (j + 0.5); var y = f(v); if (!isFinite(y)) continue; total += y * dx;
            var cl = Math.max(P.Y[0], Math.min(P.Y[1], y)), a = P.at(R[0] + dx * j, cl), b = P.at(R[0] + dx * (j + 1), Math.max(0, P.Y[0]));
            d += "M" + f1(a[0]) + " " + f1(a[1]) + "H" + f1(b[0]) + "V" + f1(b[1]) + "H" + f1(a[0]) + "Z";
          }
          area.setAttribute("d", d || "M0 0"); put(read, "area " + total.toFixed(2), P.w / 2, -P.h - 5);
        }
        /* point and tangent at x = t */
        if ((p.dot === "1" || p.tangent === "1") && !q) {
          var h = (P.X[1] - P.X[0]) / 1000; v.x = s.t; var y0 = f(v); v.x = s.t + h; var yb = f(v); v.x = s.t - h; var m = (yb - f(v)) / (2 * h), o = at(s.t);
          dot.setAttribute("r", o ? 3.5 : 0);
          if (o) { dot.setAttribute("cx", o[0]); dot.setAttribute("cy", o[1]); }
          if (o && p.tangent === "1") {
            var e = P.at(s.t + 1, y0 + m), ux = e[0] - o[0], uy = e[1] - o[1], len = 35 / Math.sqrt(ux * ux + uy * uy);
            tan.setAttribute("d", line([[o[0] - ux * len, o[1] - uy * len], [o[0] + ux * len, o[1] + uy * len]])); put(read, "slope " + m.toFixed(2), P.w / 2, -P.h - 5);
          }
        }
      } };
    },
    /* 3D: ang turns the view; run keeps it turning (speed) or moves the wave */
    solid: function (p, g, c) {
      var sz = num(p.size, 40), tl = num(p.tilt, 22) * Math.PI / 180, f = expr(p.f), main = path(g, c, num(p.width, 1.8)), other = path(g, C[p.color2] || C.cyan, 1.8), names = [text(g, C.white, 10), text(g, C.white, 10), text(g, C.white, 10)];
      return { line: main, draw: function (s, time) {
        var wave = p.shape === "emwave", yaw = (s.ang + (wave ? 0 : time * num(p.speed, 0))) * Math.PI / 180;
        function pr(x, y, z) { var X = x * Math.cos(yaw) - z * Math.sin(yaw), Z = x * Math.sin(yaw) + z * Math.cos(yaw); return [X * sz, -(y * Math.cos(tl) - Z * Math.sin(tl)) * sz]; }
        var d = "", d2 = "", i, j, a, pts;
        function seg(A, B) { return line([pr.apply(null, A), pr.apply(null, B)]); }
        if (p.shape === "axes" || p.shape === "vector") {
          [[1.6, 0, 0], [0, 1.6, 0], [0, 0, 1.6]].forEach(function (e, n) { var q = pr.apply(null, e); d += head(pr(0, 0, 0), q); put(names[n], "xyz"[n], q[0], q[1] - 4); });
          String(p.q || "").split(";").forEach(function (v) { var e = v.split(",").map(Number); if (e.length === 3 && e.every(isFinite)) d2 += head(pr(0, 0, 0), pr.apply(null, e)); });
        } else if (p.shape === "cube") {
          for (i = 0; i < 8; i++) for (j = 0; j < 3; j++) if (!(i >> j & 1)) { a = [i & 1, i >> 1 & 1, i >> 2 & 1].map(function (b) { return b * 2 - 1; }); var b = a.slice(); b[j] = 1; d += seg(a, b); }
        } else if (p.shape === "sphere" || p.shape === "cylinder") {
          var ball = p.shape === "sphere";
          for (j = -2; j <= 2; j++) { pts = []; var la = j * 0.5, r = ball ? Math.cos(la) : 1, y = ball ? Math.sin(la) : j / 2; if (!ball && j % 2) continue; for (i = 0; i <= 36; i++) pts.push(pr(r * Math.cos(i * TAU / 36), y, r * Math.sin(i * TAU / 36))); d += line(pts); }
          for (j = 0; j < 8; j++) { pts = []; var lo = j * TAU / 8; for (i = 0; i <= 18; i++) { var th = -Math.PI / 2 + i * Math.PI / 18, rr = ball ? Math.cos(th) : 1; pts.push(pr(rr * Math.cos(lo), ball ? Math.sin(th) : i / 9 - 1, rr * Math.sin(lo))); } d += line(pts); }
        } else if (p.shape === "surface") {
          for (i = 0; i <= 12; i++) for (var dir = 0; dir < 2; dir++) {
            pts = []; for (j = 0; j <= 30; j++) { var u = i / 6 - 1, w = j / 15 - 1, x = dir ? u : w, z = dir ? w : u, h = f({ x: x, z: z, a: s.a, k: s.k, t: s.t, p: s.ph * Math.PI / 180 }); pts.push(isFinite(h) ? pr(x * 1.5, h, z * 1.5) : null); } d += line(pts);
          }
        } else if (wave || p.shape === "helix") {
          var E = [], B = [], ph = time * num(p.speed, 120) * Math.PI / 180;
          for (i = 0; i <= 120; i++) { var xx = i / 40 - 1.5, an = xx * s.cycles * TAU / 3 - ph; E.push(pr(xx, Math.sin(an), wave ? 0 : Math.cos(an))); B.push(pr(xx, 0, Math.sin(an)));
            if (wave && !(i % 6)) { d += seg([xx, 0, 0], [xx, Math.sin(an), 0]); d2 += seg([xx, 0, 0], [xx, 0, Math.sin(an)]); } }
          d += line(E); d2 += (wave ? line(B) : "") + head(pr(-1.6, 0, 0), pr(1.8, 0, 0));
          if (wave) { var qe = pr(-1.5, 1.2, 0), qb = pr(-1.5, 0, 1.3); put(names[0], "E", qe[0], qe[1]); put(names[1], "B", qb[0], qb[1]); }
        }
        main.setAttribute("d", d || "M0 0"); other.setAttribute("d", d2 || "M0 0");
      } };
    },
    phasor: function (p, g, c) {
      var ring = path(g, C.grey, 1), link = path(g, C.grey, 1), trace = path(g, c, 2), arm = path(g, c, 3);
      return { line: arm, draw: function (s, time) {
        var R = s.radius, a = (s.ang + time * num(p.speed, 60)) * Math.PI / 180, tip = [R * Math.cos(a), -R * Math.sin(a)], o = [], w = [], x0 = R + 15, len = num(p.w, 140);
        for (var i = 0; i <= 90; i++) o.push([R * Math.cos(i * TAU / 90), R * Math.sin(i * TAU / 90)]);
        ring.setAttribute("d", line(o)); arm.setAttribute("d", head([0, 0], tip));
        if (p.wave === "1") {
          for (var j = 0; j <= 120; j++) w.push([x0 + len * j / 120, -R * Math.sin(a - j / 120 * s.cycles * TAU)]);
          trace.setAttribute("d", line(w)); link.setAttribute("d", line([tip, w[0]]));
        }
      } };
    },
    /* circuit symbols, 60 wide, centred; turn with r=. A switch is open when k=1, closed when k=0 */
    symbol: function (p, g, c) {
      var S = { resistor: "M-30 0H-18L-15 -8L-9 8L-3 -8L3 8L9 -8L15 8L18 0H30", inductor: "M-30 0H-20A5 7 0 0 1 -10 0A5 7 0 0 1 0 0A5 7 0 0 1 10 0A5 7 0 0 1 20 0H30",
        capacitor: "M-30 0H-4M-4 -12V12M4 -12V12M4 0H30", battery: "M-30 0H-4M-4 -14V14M4 -7V7M4 0H30", diode: "M-30 0H30M-8 -10V10L8 0ZM8 -10V10",
        zener: "M-30 0H30M-8 -10V10L8 0ZM12 -10H8V10H4", led: "M-30 0H30M-8 -10V10L8 0ZM8 -10V10M2 -12L10 -22M10 -22H5M10 -22V-17", ground: "M0 -15V0M-14 0H14M-9 6H9M-4 12H4",
        vsource: "M-30 0H-14M14 0H30M-14 0A14 14 0 1 0 14 0A14 14 0 1 0 -14 0M-9 0H-3M6 -3V3M3 0H9", acsource: "M-30 0H-14M14 0H30M-14 0A14 14 0 1 0 14 0A14 14 0 1 0 -14 0M-8 0Q-4 -10 0 0T8 0",
        isource: "M-30 0H-14M14 0H30M-14 0A14 14 0 1 0 14 0A14 14 0 1 0 -14 0M-8 0H8L3 -4M8 0L3 4", lamp: "M-30 0H-12M12 0H30M-12 0A12 12 0 1 0 12 0A12 12 0 1 0 -12 0M-8 -8L8 8M8 -8L-8 8",
        npn: "M-30 0H-8M-8 -14V14M-8 -6L14 -20V-30M-8 6L14 20V30M13 20L5 19M13 20L9 13", pnp: "M-30 0H-8M-8 -14V14M-8 -6L14 -20V-30M-8 6L14 20V30M-7 7L1 8M-7 7L-3 14",
        nmos: "M-30 0H-12M-12 -14V14M-6 -16V16M-6 -12H14V-30M-6 12H14V30M-6 0H14V12M-6 0L1 -4M-6 0L1 4", pmos: "M-30 0H-12M-12 -14V14M-6 -16V16M-6 -12H14V-30M-6 12H14V30M-6 0H14V-12M8 0L1 -4M8 0L1 4",
        opamp: "M-18 -24L22 0L-18 24ZM-30 -12H-18M-30 12H-18M22 0H32M-14 -12H-6M-14 12H-6M-10 8V16",
        and: "M-30 -8H-16M-30 8H-16M-16 -18H0A18 18 0 0 1 0 18H-16ZM18 0H30", nand: "M-30 -8H-16M-30 8H-16M-16 -18H0A18 18 0 0 1 0 18H-16ZM18 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M26 0H30",
        or: "M-30 -8H-12M-30 8H-12M-18 -18Q8 -18 20 0Q8 18 -18 18Q-6 0 -18 -18M20 0H30", nor: "M-30 -8H-12M-30 8H-12M-18 -18Q8 -18 18 0Q8 18 -18 18Q-6 0 -18 -18M18 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M26 0H30",
        xor: "M-30 -8H-17M-30 8H-17M-18 -18Q8 -18 20 0Q8 18 -18 18Q-6 0 -18 -18M-24 -18Q-12 0 -24 18M20 0H30", not: "M-30 0H-14M-14 -14L12 0L-14 14ZM12 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M20 0H30" };
      var m = path(g, c, num(p.width, 2.2)), sw = p.type === "switch";
      m.setAttribute("d", has.call(S, p.type) ? S[p.type] : "M-30 0H30");
      return { line: m, draw: function (s) { if (sw) { var a = s.k * 0.6; m.setAttribute("d", "M-30 0H-14M14 0H30M-14 0L" + f1(-14 + 28 * Math.cos(a)) + " " + f1(-28 * Math.sin(a))); } } };
    },
    /* a number that follows the animation: f="12/k" pre="I = " unit=" A" */
    readout: function (p, g, c) {
      var f = expr(p.f), t = text(g, c, num(p.font, 12));
      return { draw: function (s) { var v = f({ a: s.a, k: s.k, t: s.t, p: s.ph * Math.PI / 180 }); t.textContent = (p.pre || "") + (isFinite(v) ? v.toFixed(num(p.places, 2)) : "\u2013") + (p.unit || ""); } };
    }
  };

  root.wtStage3 = { expr: expr, kinds: K, colours: C };
  var init = root.wtLectureInit, timer = 0;
  if (!init) return;
  root.wtLectureInit = function (src) {
    init(src);
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    if (!sr || timer) return;
    var last = Date.now();
    timer = setInterval(function () {
      var now = Date.now(), dt = Math.min(0.1, (now - last) / 1000); last = now;
      if (!sr.host.isConnected) { clearInterval(timer); timer = 0; return; }
      var playing = !!sr.querySelector('.main[aria-label="pause"]');
      Array.prototype.forEach.call(sr.querySelectorAll("[data-stage]"), function (n) {
        var st = n.wtStage;
        if (!st || st.pic.classList.contains("off") || st.pic.closest(".ahead")) return;
        st.parts.forEach(function (v) {
          var s = v.cur, p = v.p;
          if (!s || !has.call(K, p.kind)) return;
          try {
            if (!v.x3) { v.x3 = K[p.kind](p, v.inner, C[p.color] || C.white); if (v.x3.line) v.line = v.x3.line; v.time = 0; }
            if (playing && s.run > 0) v.time += dt * s.run;
            var sig = [s.a, s.k, s.t, s.ang, s.radius, s.cycles, s.ph, v.time].join();
            if (sig !== v.sig) { v.sig = sig; v.x3.draw(s, v.time); }
          } catch (e) { /* one bad part must not stop the lesson */ }
        });
      });
    }, 40);
  };
})(typeof window === "undefined" ? globalThis : window);
