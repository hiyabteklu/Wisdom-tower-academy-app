/* digital.truth f="AB+C'" (up to 3 variables). Parts: row0..
 * digital.kmap vars=4 ones=0,1,4,5 dc=2, then "#@+ group cells=0,1,4,5". Parts: m0.., group1..
 * digital.timing: "#@+ signal name=CLK bits=0101". Parts: sig1..
 * digital.states: "#@+ state id=S0", "#@+ edge from=S0 to=S1 label=1". Parts: state ids, edge1.. */
(function () {
  var INK = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac"];
  function t(x, y, s, c) { return '<text x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="10" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function p(d, c) { return '<path d="' + d + '" fill="none" stroke="' + (c || "#94a3b8") + '" stroke-width="2"/>'; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }
  function list(s) { return s ? String(s).split(",").map(Number) : []; }

  wtKit("digital.truth", function (items, o) {
    var src = String(o.f || "").replace(/\s+/g, ""), i = 0, names = [];
    (src.match(/[A-Z]/g) || []).forEach(function (n) { if (names.indexOf(n) < 0) names.push(n); });
    names.sort();
    if (!names.length || names.length > 3) throw new Error("f needs 1 to 3 variables");
    function or() { var a = and(); while (src[i] === "+") { i++; a = (function (x, y) { return function (v) { return x(v) | y(v); }; })(a, and()); } return a; }
    function and() { var a = not(); while (i < src.length && src[i] !== "+" && src[i] !== ")") a = (function (x, y) { return function (v) { return x(v) & y(v); }; })(a, not()); return a; }
    function not() {
      var c = src[i++], a;
      if (c === "(") { a = or(); if (src[i++] !== ")") throw new Error("missing )"); }
      else if (/^[A-Z]$/.test(c)) a = function (v) { return v[c]; };
      else throw new Error("cannot read f");
      while (src[i] === "'") { i++; a = (function (x) { return function (v) { return 1 - x(v); }; })(a); }
      return a;
    }
    var f = or();
    if (i < src.length) throw new Error("cannot read f");
    var cols = names.concat("F"), w = 40, left = 150 - cols.length * w / 2, rows = 1 << names.length;
    var out = cols.map(function (n, k) { return t(left + (k + 0.5) * w, 14, n, "#fde047"); }).join("") + p("M" + left + " 19h" + cols.length * w);
    for (var r = 0; r < rows; r++) {
      var v = {}, y = 32 + r * 16;
      names.forEach(function (n, k) { v[n] = (r >> (names.length - 1 - k)) & 1; });
      out += part("row" + r, names.map(function (n, k) { return t(left + (k + 0.5) * w, y, v[n]); }).join("") + t(left + (names.length + 0.5) * w, y, f(v), "#67e8f9"));
    }
    return out;
  });

  wtKit("digital.kmap", function (items, o) {
    var n = +o.vars, ones = list(o.ones), dc = list(o.dc), gray = [0, 1, 3, 2];
    if (!(n >= 2 && n <= 4)) throw new Error("vars must be 2, 3 or 4");
    ones.concat(dc).forEach(function (m) { if (!(m >= 0 && m < 1 << n && m % 1 === 0)) throw new Error("no cell " + m); });
    var rb = Math.floor(n / 2), cb = n - rb, rows = 1 << rb, cols = 1 << cb, left = 160 - cols * 20, out = "";
    function xy(m) { return [left + gray.indexOf(m & (cols - 1)) * 40, 30 + gray.indexOf(m >> cb) * 30]; }
    function bits(v, k) { return ("000" + v.toString(2)).slice(-k); }
    for (var c = 0; c < cols; c++) out += t(left + c * 40 + 20, 25, bits(gray[c], cb), "#fde047");
    for (var r = 0; r < rows; r++) out += t(left - 14, 49 + r * 30, bits(gray[r], rb), "#fde047");
    out += t(left - 20, 14, "ABCD".slice(0, rb) + " \\ " + "ABCD".slice(rb, n), "#fde047");
    for (var m = 0; m < 1 << n; m++) {
      var q = xy(m);
      out += part("m" + m, '<rect x="' + q[0] + '" y="' + q[1] + '" width="40" height="30" fill="none" stroke="#94a3b8"/>' + t(q[0] + 20, q[1] + 19, dc.indexOf(m) >= 0 ? "X" : ones.indexOf(m) >= 0 ? 1 : 0));
    }
    items.forEach(function (it, g) {
      var cells = list(it.cells), all = -1, any = 0, free = 0;
      cells.forEach(function (m) {
        if (ones.indexOf(m) < 0 && dc.indexOf(m) < 0) throw new Error("group " + (g + 1) + ": cell " + m + " is 0");
        all &= m; any |= m;
      });
      for (var d = any ^ all; d > 0; d >>= 1) free += d & 1;
      if (it._[0] !== "group" || !cells.length || cells.length !== 1 << free || cells.some(function (m, k) { return cells.indexOf(m) !== k; })) throw new Error("group " + (g + 1) + " is not a valid K-map group");
      var pad = 3 + (g % 3) * 3;
      out += part("group" + (g + 1), cells.map(function (m) { var q = xy(m); return '<rect x="' + (q[0] + pad) + '" y="' + (q[1] + pad) + '" width="' + (40 - 2 * pad) + '" height="' + (30 - 2 * pad) + '" rx="4" fill="none" stroke="' + INK[g % 4] + '" stroke-width="2"/>'; }).join(""));
    });
    return out;
  });

  wtKit("digital.timing", function (items) {
    if (!items.length || items.length > 4) throw new Error("use 1 to 4 signals");
    return items.map(function (it, i) {
      var b = String(it.bits || "");
      if (it._[0] !== "signal" || !/^[01]{2,16}$/.test(b)) throw new Error("each line is: signal name=.. bits=0101 (2 to 16 bits)");
      var w = 240 / b.length, low = 34 + i * 38, d = "M50 " + (low - 20 * b[0]);
      for (var k = 0; k < b.length; k++) d += "V" + (low - 20 * b[k]) + "h" + w.toFixed(2);
      return part("sig" + (i + 1), t(26, low - 6, it.name || "") + p(d, INK[i]));
    }).join("");
  });

  wtKit("digital.states", function (items) {
    var states = items.filter(function (i) { return i._[0] === "state"; }), edges = items.filter(function (i) { return i._[0] === "edge"; }), at = {};
    if (states.length < 2 || states.length > 5 || states.length + edges.length !== items.length) throw new Error("use 2 to 5 states, then edges");
    states.forEach(function (s, i) {
      var a = Math.PI + i * 2 * Math.PI / states.length;
      if (!s.id || at[s.id]) throw new Error("each state needs its own id");
      at[s.id] = [150 + 85 * Math.cos(a), 80 + 48 * Math.sin(a)];
    });
    function head(x, y, a) { return p("M" + (x - 6 * Math.cos(a - 0.5)) + " " + (y - 6 * Math.sin(a - 0.5)) + "L" + x + " " + y + "L" + (x - 6 * Math.cos(a + 0.5)) + " " + (y - 6 * Math.sin(a + 0.5))); }
    var out = edges.map(function (e, i) {
      var A = at[e.from], B = at[e.to], body;
      if (!A || !B) throw new Error("edge needs from= and to= state ids");
      if (e.from === e.to) {
        var o = Math.atan2(A[1] - 80, A[0] - 150), cx = A[0] + 22 * Math.cos(o), cy = A[1] + 22 * Math.sin(o);
        body = '<circle cx="' + cx + '" cy="' + cy + '" r="11" fill="none" stroke="#94a3b8" stroke-width="2"/>' + t(cx + 19 * Math.cos(o), cy + 19 * Math.sin(o) + 3, e.label || "", "#fde047");
      } else {
        var a = Math.atan2(B[1] - A[1], B[0] - A[0]), nx = -Math.sin(a) * 6, ny = Math.cos(a) * 6;
        var x1 = A[0] + 17 * Math.cos(a) + nx, y1 = A[1] + 17 * Math.sin(a) + ny, x2 = B[0] - 17 * Math.cos(a) + nx, y2 = B[1] - 17 * Math.sin(a) + ny;
        body = p("M" + x1 + " " + y1 + "L" + x2 + " " + y2) + head(x2, y2, a) + t((x1 + x2) / 2 + nx * 1.6, (y1 + y2) / 2 + ny * 1.6 + 3, e.label || "", "#fde047");
      }
      return part("edge" + (i + 1), body);
    }).join("");
    return out + states.map(function (s) { var q = at[s.id]; return part(s.id, '<circle cx="' + q[0] + '" cy="' + q[1] + '" r="15" fill="#0f172a" stroke="#67e8f9" stroke-width="2"/>' + t(q[0], q[1] + 4, s.label || s.id)); }).join("");
  });
})();
