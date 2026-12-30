/* Stage engine 5a: circuit solver. Docs: docs/LECTURE_STAGE5.md. Needs stage3.js.
 * #@part c1 circuit x= y= nodes="a:0,0;b:100,0;c:100,80;d:0,80" parts="V1 vsource d a 12; R1 resistor a b 100; R2 resistor b c 200; R3 resistor c d 100"
 * Solves DC node voltages by nodal analysis, then draws each part with its current and voltage, and moves charge along wires. */
(function (root) {
  if (root.wtStage5a || !root.wtStage3) return;
  var S3 = root.wtStage3, NS = "http://www.w3.org/2000/svg", C = S3.colours;
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function el(tag, at, g) { var e = document.createElementNS(NS, tag); for (var k in at) e.setAttribute(k, at[k]); g.appendChild(e); return e; }
  function path(g, c, w) { return el("path", { d: "M0 0", stroke: c, "stroke-width": w, fill: "none", "stroke-linecap": "round", "stroke-linejoin": "round" }, g); }
  function text(g, c, s) { return el("text", { fill: c, "font-size": s, "font-weight": 700, "text-anchor": "middle" }, g); }
  function list(s) { return String(s || "").split(";").map(function (t) { return t.trim(); }).filter(Boolean); }

  /* Gaussian elimination with partial pivoting; returns null if the circuit has no unique answer */
  function solve(A, b) {
    var n = b.length, i, j, k;
    for (i = 0; i < n; i++) {
      var p = i; for (j = i + 1; j < n; j++) if (Math.abs(A[j][i]) > Math.abs(A[p][i])) p = j;
      if (Math.abs(A[p][i]) < 1e-12) return null;
      var t = A[i]; A[i] = A[p]; A[p] = t; t = b[i]; b[i] = b[p]; b[p] = t;
      for (j = i + 1; j < n; j++) { var f = A[j][i] / A[i][i]; for (k = i; k < n; k++) A[j][k] -= f * A[i][k]; b[j] -= f * b[i]; }
    }
    var x = new Array(n);
    for (i = n - 1; i >= 0; i--) { var s = b[i]; for (j = i + 1; j < n; j++) s -= A[i][j] * x[j]; x[i] = s / A[i][i]; }
    return x;
  }
  /* modified nodal analysis: unknowns are node voltages (node 0 = ground) then one current per voltage source */
  function analyse(names, parts, ground, state) {
    var idx = {}, n = 0, vs = [], i;
    names.forEach(function (nm) { if (nm !== ground) idx[nm] = n++; });
    parts.forEach(function (p) { if (p.type === "vsource" || p.type === "battery") vs.push(p); });
    var size = n + vs.length, A = [], b = [];
    for (i = 0; i < size; i++) { A.push(new Array(size).fill(0)); b.push(0); }
    function stamp(r, c, v) { if (r >= 0 && c >= 0) A[r][c] += v; }
    function at(nm) { return nm === ground ? -1 : idx[nm]; }
    parts.forEach(function (p) {
      var a = at(p.a), c = at(p.b), g;
      if (p.type === "resistor" || p.type === "lamp") { g = 1 / Math.max(1e-9, p.val); stamp(a, a, g); stamp(c, c, g); stamp(a, c, -g); stamp(c, a, -g); }
      else if (p.type === "switch") { g = state.k > 0 ? 1e-9 : 1e6; stamp(a, a, g); stamp(c, c, g); stamp(a, c, -g); stamp(c, a, -g); }
      else if (p.type === "isource") { if (a >= 0) b[a] -= p.val; if (c >= 0) b[c] += p.val; }
      else if (p.type === "diode" || p.type === "led") { g = state.k > 0 ? 1e-9 : 1e3; stamp(a, a, g); stamp(c, c, g); stamp(a, c, -g); stamp(c, a, -g); }
    });
    vs.forEach(function (p, j) {
      var r = n + j, a = at(p.a), c = at(p.b);
      /* current leaves the part by node b (positive) and returns by node a */
      stamp(a, r, -1); stamp(c, r, 1); stamp(r, a, -1); stamp(r, c, 1); b[r] = 0; A[r][a >= 0 ? a : r] += 0;
      /* branch equation: V(b) - V(a) = value */
      A[r] = new Array(size).fill(0); if (c >= 0) A[r][c] = 1; if (a >= 0) A[r][a] = -1; b[r] = p.val;
    });
    var x = solve(A, b); if (!x) return null;
    var V = {}; names.forEach(function (nm) { V[nm] = nm === ground ? 0 : x[idx[nm]]; });
    var I = {}; vs.forEach(function (p, j) { I[p.id] = x[n + j]; });
    return { V: V, I: I, vs: vs };
  }
  function circuit(p, g, c) {
    var nodes = {}, names = [], parts = [], ground = null;
    list(p.nodes).forEach(function (s) { var m = s.split(":"), xy = (m[1] || "").split(",").map(Number); if (/^\w+$/.test(m[0]) && xy.length === 2 && xy.every(isFinite)) { nodes[m[0]] = xy; names.push(m[0]); } });
    ground = p.ground && nodes[p.ground] ? p.ground : names[0];
    list(p.parts).forEach(function (s) {
      var m = s.split(/\s+/);
      if (m.length >= 4 && nodes[m[2]] && nodes[m[3]]) parts.push({ id: m[0], type: m[1], a: m[2], b: m[3], val: num(m[4], m[1] === "vsource" || m[1] === "battery" ? 5 : 1) });
    });
    var wires = path(g, c, 2), flow = path(g, C.gold, 3), tags = [], dots = [];
    parts.forEach(function (q) { tags.push(text(g, C.white, 9)); });
    for (var i = 0; i < 40; i++) dots.push(el("circle", { r: 2.5, fill: C.gold }, g));
    var lines = [];
    function draw(s, time) {
      var res = analyse(names, parts, ground, s); if (!res) { wires.setAttribute("d", "M0 0"); return; }
      var d = "", segs = [];
      parts.forEach(function (q, j) {
        var A = nodes[q.a], B = nodes[q.b], va = res.V[q.a], vb = res.V[q.b], cur;
        if (res.I[q.id] !== undefined) cur = res.I[q.id];
        else if (q.type === "resistor" || q.type === "lamp") cur = (va - vb) / q.val;
        else if (q.type === "isource") cur = -q.val;
        else if (q.type === "switch") cur = (va - vb) * (s.k > 0 ? 1e-9 : 1e6);
        else cur = (va - vb) * (s.k > 0 ? 1e-9 : 1e3);
        q.cur = cur;
        var dx = B[0] - A[0], dy = B[1] - A[1], L = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / L, uy = dy / L, half = 24, mx = (A[0] + B[0]) / 2, my = (A[1] + B[1]) / 2;
        d += "M" + A[0] + " " + A[1] + "L" + (mx - ux * half).toFixed(1) + " " + (my - uy * half).toFixed(1) + "M" + (mx + ux * half).toFixed(1) + " " + (my + uy * half).toFixed(1) + "L" + B[0] + " " + B[1];
        segs.push({ A: A, B: B, cur: cur });
        var t = tags[j]; t.setAttribute("x", mx - uy * 22); t.setAttribute("y", my + ux * 22 + 3);
        var shown = q.type === "vsource" || q.type === "battery" ? q.val.toFixed(1) + " V" : Math.abs(cur) < 1e-6 ? "0 A" : (Math.abs(cur) < 1 ? (cur * 1000).toFixed(1) + " mA" : cur.toFixed(2) + " A");
        t.textContent = q.id + " " + shown;
      });
      wires.setAttribute("d", d);
      /* charge dots move along each part's wire in the true current direction, speed set by |I| */
      var per = Math.floor(dots.length / Math.max(1, segs.length));
      dots.forEach(function (dot, i) {
        var sg = segs[Math.min(segs.length - 1, Math.floor(i / Math.max(1, per)))]; if (!sg) return;
        var speed = Math.min(1.5, Math.abs(sg.cur) * 3), pos = (((i % Math.max(1, per)) / Math.max(1, per) + (sg.cur >= 0 ? 1 : -1) * time * speed * 0.3) % 1 + 1) % 1;
        dot.setAttribute("cx", (sg.A[0] + (sg.B[0] - sg.A[0]) * pos).toFixed(1)); dot.setAttribute("cy", (sg.A[1] + (sg.B[1] - sg.A[1]) * pos).toFixed(1));
        dot.setAttribute("opacity", Math.abs(sg.cur) < 1e-6 ? 0 : 1);
      });
      lines = res;
    }
    return { line: wires, draw: draw, solve: function (k) { return analyse(names, parts, ground, { k: k }); }, parts: parts, live: false };
  }
  root.wtStage5a = { circuit: circuit, analyse: analyse, solve: solve };
  S3.kinds.circuit = circuit;
})(typeof window === "undefined" ? globalThis : window);
