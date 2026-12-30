/* Stage engine 4: general physics simulator and freeform drawing. Docs: docs/LECTURE_STAGE4.md.
 * Needs stage3.js (uses its formula parser). Any law becomes a script: the script gives the equations, the engine solves them.
 * No eval; DOM calls only. */
(function (root) {
  if (root.wtStage4 || !root.wtStage3) return;
  var S3 = root.wtStage3, NS = "http://www.w3.org/2000/svg", TAU = 6.283185307, has = Object.prototype.hasOwnProperty, C = S3.colours;
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function el(tag, at, g) { var e = document.createElementNS(NS, tag); for (var k in at) e.setAttribute(k, at[k]); g.appendChild(e); return e; }
  function path(g, c, w) { return el("path", { d: "M0 0", stroke: c, "stroke-width": w, fill: "none", "stroke-linecap": "round", "stroke-linejoin": "round" }, g); }
  function text(g, c, size) { return el("text", { fill: c, "font-size": size, "font-weight": 700, "text-anchor": "middle" }, g); }
  function f1(n) { return (+n).toFixed(1); }
  function line(pts) { var d = "", up = true; pts.forEach(function (q) { if (!q) { up = true; return; } d += (up ? "M" : "L") + f1(q[0]) + " " + f1(q[1]); up = false; }); return d || "M0 0"; }
  function arrow(a, b, h) { var x = b[0] - a[0], y = b[1] - a[1], n = Math.sqrt(x * x + y * y); if (n < 1) return "M0 0"; h = Math.min(h || 7, n * 0.6); var u = x / n * h, v = y / n * h; return line([a, b, null, [b[0] - u - v * 0.5, b[1] - v + u * 0.5], b, [b[0] - u + v * 0.5, b[1] - v - u * 0.5]]); }
  function list(s) { return String(s || "").split(";").map(function (t) { return t.trim(); }).filter(Boolean); }
  function pairs(s) { var o = {}; String(s || "").split(",").forEach(function (t) { var m = t.split("="); if (m.length === 2 && /^\w+$/.test(m[0].trim()) && isFinite(+m[1])) o[m[0].trim()] = +m[1]; }); return o; }

  /* a body is "name:x,y,m" in physics units (x right, y up, 50 canvas px = 1 unit) */
  function sim(p, g, c) {
    var UNIT = num(p.unit, 50), bodies = [], bi = {}, laws = [], ties = [], cons = pairs(p.consts), trailOn = p.trail === "1";
    list(p.bodies).forEach(function (b) {
      var m = b.split(":"), v = (m[1] || "0,0,1").split(",").map(Number), name = m[0];
      if (!/^\w+$/.test(name) || v.length < 3 || !v.every(isFinite)) return;
      bi[name] = bodies.length;
      bodies.push({ n: name, x0: v[0], y0: v[1], vx0: v[3] || 0, vy0: v[4] || 0, m: Math.max(1e-6, v[2]), x: v[0], y: v[1], vx: v[3] || 0, vy: v[4] || 0, pin: false });
    });
    list(p.pin).forEach(function (n) { if (has.call(bi, n)) bodies[bi[n]].pin = true; });
    /* force laws: "body: fx_expr , fy_expr" (formula of x y vx vy m t and any const) */
    list(p.force).forEach(function (l) {
      var m = l.split(":"), who = m[0].trim(), xy = (m[1] || "0,0").split(",");
      if (has.call(bi, who) || who === "all") laws.push({ who: who, fx: S3.expr(xy[0]), fy: S3.expr(xy[1] || "0") });
    });
    /* ties: "a-b spring k L damp", "a-b rod L", "a-b gravity G", "a-b coulomb K", "a-b repel K" */
    list(p.link).forEach(function (l) {
      var m = l.split(/\s+/), ab = (m[0] || "").split("-");
      if (has.call(bi, ab[0]) && (has.call(bi, ab[1]) || ab[1] === "ground")) ties.push({ a: bi[ab[0]], b: ab[1] === "ground" ? -1 : bi[ab[1]], kind: m[1], p1: num(m[2], 1), p2: num(m[3], 1), p3: num(m[4], 0), gx: num(m[5], 0), gy: num(m[6], 0) });
    });
    var drag = num(p.drag, 0), grav = num(p.g, 0), wall = p.walls === "1", bounce = num(p.bounce, 0.9), box = String(p.box || "-3 -2 3 2").split(" ").map(Number);
    var trails = [], dots = [], tags = [], links = path(g, C[p.linkcolor] || C.grey, num(p.linkwidth, 2)), vecs = path(g, C.gold, 2), vcols = [];
    bodies.forEach(function (b, i) {
      trails.push({ d: [], el: path(g, C[p.trailcolor] || C.cyan, 1.5) });
      dots.push(el("circle", { r: num(p.size, 8) * Math.min(2, Math.cbrt(b.m)), fill: C[p.color] || C.white, opacity: 0.95 }, g));
      var t = text(g, C.white, 9); tags.push(t); t.textContent = p.names === "1" ? b.n : "";
    });
    var acc = 0;
    function reset() { bodies.forEach(function (b) { b.x = b.x0; b.y = b.y0; b.vx = b.vx0; b.vy = b.vy0; }); trails.forEach(function (t) { t.d = []; }); acc = 0; }
    function accel(b, i, t) {
      var fx = 0, fy = -grav * b.m - drag * b.vx, scope = { x: b.x, y: b.y, vx: b.vx, vy: b.vy, m: b.m, t: t };
      fy = -grav * b.m - drag * b.vy; fx = -drag * b.vx;
      for (var k in cons) scope[k] = cons[k];
      laws.forEach(function (L) { if (L.who === "all" || L.who === b.n) { var ax = L.fx(scope), ay = L.fy(scope); if (isFinite(ax)) fx += ax; if (isFinite(ay)) fy += ay; } });
      ties.forEach(function (T) {
        if (T.a !== i && T.b !== i) return;
        var o = T.b === -1 ? { x: T.gx, y: T.gy, vx: 0, vy: 0 } : bodies[T.a === i ? T.b : T.a], me = b;
        var dx = o.x - me.x, dy = o.y - me.y, d = Math.max(0.05, Math.sqrt(dx * dx + dy * dy)), ux = dx / d, uy = dy / d, f = 0;
        if (T.kind === "spring") f = T.p1 * (d - T.p2) + T.p3 * ((o.vx - me.vx) * ux + (o.vy - me.vy) * uy);
        else if (T.kind === "rod") f = 4000 * (d - T.p1) + 40 * ((o.vx - me.vx) * ux + (o.vy - me.vy) * uy);
        else if (T.kind === "gravity") f = T.p1 * me.m * (T.b === -1 ? 1 : o.m) / (d * d);
        else if (T.kind === "coulomb") f = -T.p1 / (d * d);
        else if (T.kind === "repel") f = -T.p1 / (d * d);
        fx += f * ux; fy += f * uy;
      });
      return [fx / b.m, fy / b.m];
    }
    /* velocity Verlet in small steps: stable for springs, orbits, pendulums */
    function advance(dt, t) {
      var n = Math.max(1, Math.ceil(dt / 0.004)), h = dt / n;
      for (var s = 0; s < n; s++) {
        var A = bodies.map(function (b, i) { return accel(b, i, t); });
        bodies.forEach(function (b, i) { if (b.pin) return; b.x += b.vx * h + 0.5 * A[i][0] * h * h; b.y += b.vy * h + 0.5 * A[i][1] * h * h; });
        var B = bodies.map(function (b, i) { return accel(b, i, t); });
        bodies.forEach(function (b, i) {
          if (b.pin) { b.vx = b.vy = 0; return; }
          b.vx += 0.5 * (A[i][0] + B[i][0]) * h; b.vy += 0.5 * (A[i][1] + B[i][1]) * h;
          if (wall) {
            if (b.x < box[0]) { b.x = box[0]; b.vx = Math.abs(b.vx) * bounce; } if (b.x > box[2]) { b.x = box[2]; b.vx = -Math.abs(b.vx) * bounce; }
            if (b.y < box[1]) { b.y = box[1]; b.vy = Math.abs(b.vy) * bounce; } if (b.y > box[3]) { b.y = box[3]; b.vy = -Math.abs(b.vy) * bounce; }
          }
        });
        t += h;
      }
    }
    function render() {
      var d = [], v = [];
      bodies.forEach(function (b, i) {
        var X = b.x * UNIT, Y = -b.y * UNIT; dots[i].setAttribute("cx", f1(X)); dots[i].setAttribute("cy", f1(Y)); tags[i].setAttribute("x", f1(X)); tags[i].setAttribute("y", f1(Y - 12));
        if (trailOn) { var T = trails[i]; T.d.push([X, Y]); if (T.d.length > num(p.tail, 160)) T.d.shift(); T.el.setAttribute("d", line(T.d)); }
        if (p.vectors === "1") v.push(arrow([X, Y], [X + b.vx * UNIT * 0.4, Y - b.vy * UNIT * 0.4], 6));
      });
      ties.forEach(function (T) {
        var a = bodies[T.a], b = T.b === -1 ? { x: T.gx, y: T.gy } : bodies[T.b], A = [a.x * UNIT, -a.y * UNIT], B = [b.x * UNIT, -b.y * UNIT];
        if (T.kind === "spring") {
          var dx = B[0] - A[0], dy = B[1] - A[1], n = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / n, uy = dy / n, pts = [A], i;
          for (i = 1; i < 14; i++) { var s = (i % 2 ? 1 : -1) * 7, f = i / 14; pts.push([A[0] + dx * f - uy * s, A[1] + dy * f + ux * s]); }
          pts.push(B); d.push(line(pts));
        } else if (T.kind === "rod") d.push(line([A, B]));
      });
      links.setAttribute("d", d.join("") || "M0 0"); vecs.setAttribute("d", v.join("") || "M0 0");
    }
    reset(); render();
    return { line: links, draw: function () {}, step: function (dt, t, s) {
      if (s.a === 0 && s.k === 0) return; /* k=1 reset */
      advance(dt * (s.a || 1), t); render();
    }, reset: function () { reset(); render(); }, bodies: bodies, live: true };
  }

  /* freeform shape: any outline from points or formulas, with fill, dashes, hatch and arrowheads */
  var K = {
    sim: sim,
    shape: function (p, g, c) {
      var pts = String(p.pts || "").trim().split(/\s+/).map(function (s) { var m = s.split(",").map(Number); return m.length === 2 && m.every(isFinite) ? m : null; }).filter(Boolean);
      var m = path(g, c, num(p.width, 2.5)), f = C[p.fill];
      if (f) { m.setAttribute("fill", f); m.setAttribute("fill-opacity", num(p.fo, 0.3)); }
      if (p.dash) m.setAttribute("stroke-dasharray", p.dash === "1" ? "5 4" : String(p.dash).replace(/,/g, " "));
      var cl = p.closed === "1";
      return { line: m, draw: function () { m.setAttribute("d", line(pts) + (cl && pts.length ? "Z" : "")); } };
    },
    /* parametric outline: x=f(u) y=g(u), u from u0 to u1 (use for spirals, ellipses, orbits, lissajous, any named curve) */
    curve: function (p, g, c) {
      var fx = S3.expr(p.fx), fy = S3.expr(p.fy), u = String(p.u || "0..6.2832").split(".."), a = num(u[0], 0), b = num(u[1], 6.2832), n = Math.min(600, num(p.n, 240));
      var m = path(g, c, num(p.width, 2.5)), head = path(g, C.white, 2), ar = p.arrow === "1";
      if (p.dash) m.setAttribute("stroke-dasharray", "5 4");
      return { line: m, draw: function (s) {
        var pts = [], v = { a: s.a, k: s.k, t: s.t, p: s.ph * Math.PI / 180 }, i;
        for (i = 0; i <= n; i++) { v.u = a + (b - a) * i / n; v.x = v.u; var X = fx(v), Y = fy(v); pts.push(isFinite(X) && isFinite(Y) ? [X, -Y] : null); }
        m.setAttribute("d", line(pts));
        if (ar && pts.length > 3) { var q = pts[pts.length - 1], r = pts[pts.length - 4]; if (q && r) head.setAttribute("d", arrow(r, q, 8)); }
      } };
    },
    /* force or velocity arrows on a body of a sim: of=SIM body=name mode=force|vel|acc */
    arrows: function (p, g, c) {
      var ar = path(g, c, num(p.width, 2.5)), lab = text(g, c, 10), f = S3.expr(p.fx || "0"), h = S3.expr(p.fy || "0");
      return { line: ar, draw: function (s) {
        var v = { a: s.a, k: s.k, t: s.t, p: s.ph * Math.PI / 180, x: 0 }, x = f(v) * num(p.scale, 30), y = h(v) * num(p.scale, 30);
        ar.setAttribute("d", arrow([0, 0], [x, -y], 9)); lab.textContent = p.text || ""; lab.setAttribute("x", x + num(p.lx, 0)); lab.setAttribute("y", -y + num(p.ly, -6));
      } };
    },
    /* a ruler, protractor arc, dimension line or angle mark: type=dim|arc|brace|tick */
    mark: function (p, g, c) {
      var m = path(g, c, 1.8), lab = text(g, C.white, 10);
      return { line: m, draw: function (s) {
        var w = num(p.w, 60), a = s.ang, R = s.radius;
        if (p.type === "arc") { var pts = [], i, n = 30, an = a * Math.PI / 180; for (i = 0; i <= n; i++) pts.push([R * Math.cos(an * i / n), -R * Math.sin(an * i / n)]); m.setAttribute("d", line(pts)); lab.setAttribute("x", (R + 14) * Math.cos(an / 2)); lab.setAttribute("y", -(R + 14) * Math.sin(an / 2) + 3); }
        else if (p.type === "brace") { m.setAttribute("d", "M0 0Q" + w / 4 + " 8 " + w / 2 + " 8Q" + w * 0.75 + " 8 " + w + " 0"); lab.setAttribute("x", w / 2); lab.setAttribute("y", 20); }
        else { m.setAttribute("d", arrow([w / 2, 0], [0, 0], 6) + arrow([w / 2, 0], [w, 0], 6)); lab.setAttribute("x", w / 2); lab.setAttribute("y", -6); }
        lab.textContent = p.text || "";
      } };
    },
    /* a data table that fills in: rows="a,b;c,d" */
    table: function (p, g, c) {
      var rows = list(p.rows).map(function (r) { return r.split(","); }), cw = num(p.cw, 50), rh = num(p.rh, 16), m = path(g, c, 1.2), cells = [];
      rows.forEach(function (r, i) { r.forEach(function (v, j) { var t = text(g, i ? C.white : c, 10); t.setAttribute("x", j * cw + cw / 2); t.setAttribute("y", i * rh + 12); t.textContent = v.trim(); cells.push({ t: t, i: i, j: j }); }); });
      return { line: m, draw: function (s) {
        var shown = s.t > 0 ? Math.min(rows.length, Math.floor(s.t)) : rows.length, d = "";
        for (var i = 0; i <= shown; i++) d += "M0 " + i * rh + "H" + (rows[0] ? rows[0].length : 1) * cw;
        for (var j = 0; j <= (rows[0] ? rows[0].length : 0); j++) d += "M" + j * cw + " 0V" + shown * rh;
        m.setAttribute("d", d || "M0 0"); cells.forEach(function (q) { q.t.setAttribute("opacity", q.i < shown ? 1 : 0); });
      } };
    }
  };

  root.wtStage4 = { kinds: K };
  /* register the kinds with stage3's table so the same loop drives them */
  for (var k in K) if (!has.call(S3.kinds, k)) S3.kinds[k] = K[k];
  /* simulation clock: stage3 calls draw() on change; sims also need a step every frame */
  var host = null;
  function pump() {
    host = host || document.getElementById("wtlecture"); var sr = host && host.shadowRoot; if (!sr) return;
    var playing = !!sr.querySelector('.main[aria-label="pause"]');
    Array.prototype.forEach.call(sr.querySelectorAll("[data-stage]"), function (n) {
      var st = n.wtStage; if (!st || st.pic.classList.contains("off") || st.pic.closest(".ahead")) return;
      st.parts.forEach(function (v) {
        if (!v.x3 || !v.x3.live || !v.cur) return;
        var now = Date.now(), dt = v.last ? Math.min(0.05, (now - v.last) / 1000) : 0; v.last = now;
        if (v.cur.k > 0 && v.cur.k !== v.lastK) { v.x3.reset(); } v.lastK = v.cur.k;
        if (playing && v.cur.run > 0) { v.t4 = (v.t4 || 0) + dt; v.x3.step(dt, v.t4, v.cur); }
      });
    });
  }
  setInterval(function () { try { pump(); } catch (e) {} }, 33);
})(typeof window === "undefined" ? globalThis : window);
