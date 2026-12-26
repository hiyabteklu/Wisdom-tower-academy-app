/* circuit.net: any connections. "#@+ comp id=R1 type=resistor from=a to=0 label=R1". Node 0 is ground.
 * Types: resistor capacitor inductor lamp switch vsource isource. For sources, from= is the + end (arrow tip for isource is to=).
 * Up to 4 nodes above ground, placed in order of first use. Parts: component ids, node names. */
wtKit("circuit.net", function (items) {
  var D = wtDraw, nodes = [], uses = {}, used = {}, below = {}, rows = [], wires = "", body = "";
  if (items.length < 2 || items.length > 9) throw new Error("use 2 to 9 components");
  items.forEach(function (c) {
    if (c._[0] !== "comp" || !/^\w+$/.test(c.id || "") || !/^(resistor|capacitor|inductor|lamp|switch|vsource|isource)$/.test(c.type) || !c.from || !c.to || c.from === c.to) throw new Error("each line is: comp id=.. type=.. from=.. to=..");
    if (used[c.id]) throw new Error(c.id + " used twice");
    used[c.id] = true;
    [c.from, c.to].forEach(function (n) {
      if (!/^\w+$/.test(n)) throw new Error("node names use letters and numbers");
      uses[n] = (uses[n] || 0) + 1;
      if (n !== "0" && nodes.indexOf(n) < 0) nodes.push(n);
    });
  });
  if (!uses["0"]) throw new Error("one node must be 0 (ground)");
  Object.keys(uses).forEach(function (n) { if (uses[n] < 2) throw new Error("node " + n + " is left open"); if (n !== "0" && used[n]) throw new Error(n + " names both a node and a component"); });
  if (nodes.length > 4) throw new Error("at most 4 nodes above ground");
  var gap = nodes.length > 1 ? 220 / (nodes.length - 1) : 0;
  function X(n) { return nodes.length === 1 ? 110 : 34 + nodes.indexOf(n) * gap; }
  function sym(c, flip) {
    var k = c.type, a = "M-16 0";
    if (k === "resistor") return D.p(a + "l4 -6l6 12l6 -12l6 12l6 -12l4 6", "#67e8f9");
    if (k === "capacitor") return D.p(a + "h12m0 -9v18m8 -18v18m0 -9h12", "#67e8f9");
    if (k === "inductor") return D.p(a + "a4 4 0 0 1 8 0a4 4 0 0 1 8 0a4 4 0 0 1 8 0a4 4 0 0 1 8 0", "#67e8f9");
    if (k === "switch") return D.p(a + "h6l18 -10m2 10h6", "#f9a8d4");
    var ring = D.p(a + "h5m22 0h5", "#94a3b8") + D.c(0, 0, 11, "#fde047", "none");
    if (k === "lamp") return ring + D.p("M-6 -6L6 6M6 -6L-6 6", "#fde047");
    var s = flip ? -1 : 1;
    if (k === "vsource") return ring + D.p("M" + (-8 * s) + " 0h6m-3 -3v6M" + (3 * s) + " 0h5", "#fde047", 1.5);
    return ring + D.p("M" + (-7 * s) + " 0H" + (7 * s) + "m" + (-4 * s) + " -4l" + (4 * s) + " 4l" + (-4 * s) + " 4", "#fde047", 1.5);
  }
  items.forEach(function (c) {
    var label = c.label || c.id;
    if (c.from === "0" || c.to === "0") {
      var n = c.from === "0" ? c.to : c.from, k = below[n] || 0, x = X(n) + k * 28;
      if (k > 1) throw new Error("at most 2 components from node " + n + " to ground");
      below[n] = k + 1;
      if (k) wires += D.p("M" + X(n) + " 58H" + x);
      wires += D.p("M" + x + " 58V84M" + x + " 116V142");
      // +90 degrees turns the left end upward: that end is the node unless from is ground
      body += D.part(c.id, '<g transform="translate(' + x + ' 100) rotate(90)">' + sym(c, c.from === "0") + "</g>" + D.t(x + (x > 250 ? -13 : 13), 96 + k * 16, label, null, x > 250 ? "end" : "start"));
    } else {
      var a = X(c.from), b = X(c.to), lo = Math.min(a, b), hi = Math.max(a, b), level = 0;
      while ((rows[level] || []).some(function (r) { return lo < r[1] && hi > r[0]; })) level++;
      if (level > 2) throw new Error("too many components between the same nodes");
      (rows[level] = rows[level] || []).push([lo, hi]);
      var y = 58 - level * 23, m = (lo + hi) / 2;
      wires += D.p("M" + lo + " 58V" + y + "H" + (m - 16) + "M" + (m + 16) + " " + y + "H" + hi + "V58");
      body += D.part(c.id, '<g transform="translate(' + m + " " + y + ')">' + sym(c, a > b) + "</g>" + D.t(m, y - 13, label));
    }
  });
  var right = 0;
  Object.keys(below).forEach(function (n) { right = Math.max(right, X(n) + (below[n] - 1) * 28); });
  var first = Math.min.apply(null, Object.keys(below).map(X));
  wires += D.p("M" + first + " 142H" + right) + D.p("M" + (first - 9) + " 148h18m-14 4h10m-7 4h4") + D.p("M" + first + " 142v6");
  return wires + body + nodes.map(function (n) { return D.part(n, D.c(X(n), 58, 3, "#86efac", "#86efac") + D.t(X(n) - 8, 72, n, "#86efac")); }).join("");
});
