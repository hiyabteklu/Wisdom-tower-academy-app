/* computing.flowchart: "#@+ step id=t type=decision label="n > 0?" no=end" (type: start process decision end), top to bottom, 2 to 5.
 * computing.code: "#@+ line text="x = 0" indent=1", 1 to 9 lines; focus a line to trace it. Parts: line1..
 * computing.list: "#@+ node value=5", 1 to 5. Parts: node1.., null
 * computing.tree values=50,30,70 : binary search tree built by inserting in order. Parts: n50..
 * computing.network path=A-C : "#@+ node id=A", "#@+ link from=A to=B cost=4"; shortest path is calculated. Parts: ids, link1.., path */
(function () {
  function t(x, y, s, c, a) { return '<text x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="10" font-weight="700" text-anchor="' + (a || "middle") + '">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function p(d, c, w) { return '<path d="' + d + '" fill="none" stroke="' + (c || "#94a3b8") + '" stroke-width="' + (w || 2) + '"/>'; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }
  function box(x, y, w, h, r, c) { return '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h + '" rx="' + r + '" fill="#0f172a" stroke="' + (c || "#67e8f9") + '" stroke-width="2"/>'; }
  function id(s) { if (!/^\w+$/.test(s || "")) throw new Error("ids use letters and numbers only"); return s; }

  wtKit("computing.flowchart", function (items) {
    if (items.length < 2 || items.length > 5) throw new Error("use 2 to 5 steps");
    var at = {};
    items.forEach(function (it, i) { it.key = id(it.id || "step" + (i + 1)); if (at[it.key] !== undefined) throw new Error(it.key + " used twice"); at[it.key] = 18 + i * 31; });
    return items.map(function (it, i) {
      var y = at[it.key], s = it.label || "", out = "";
      if (it._[0] !== "step" || !/^(start|process|decision|end)$/.test(it.type) || !s || s.length > 22) throw new Error("each line is: step type=.. label=.. (22 characters at most)");
      if (i) out += p("M150 " + (y - 20) + "V" + (y - 11) + "M146 " + (y - 15) + "l4 4l4 -4");
      if (it.type === "decision") {
        out += '<path d="M70 ' + y + "L150 " + (y - 11) + "L230 " + y + "L150 " + (y + 11) + 'Z" fill="#0f172a" stroke="#fde047" stroke-width="2"/>';
        if (it.no) {
          if (at[it.no] === undefined || it.no === it.key) throw new Error("no= must name another step");
          out += p("M230 " + y + "H262V" + at[it.no] + "H214m5 -4l-5 4l5 4", "#f9a8d4") + t(246, y - 4, "no", "#f9a8d4") + t(162, y + 19, "yes", "#86efac");
        }
      } else out += box(90, y - 11, 120, 22, it.type === "process" ? 3 : 11);
      return part(it.key, out + t(150, y + 4, s));
    }).join("");
  });

  wtKit("computing.code", function (items) {
    if (!items.length || items.length > 9) throw new Error("use 1 to 9 lines");
    return items.map(function (it, i) {
      var s = String(it.text || ""), x = 30 + 14 * (+it.indent || 0), y = 18 + i * 16;
      if (it._[0] !== "line" || !s || x + s.length * 5.6 > 296) throw new Error("each line is: line text=.. (keep it short)");
      return part("line" + (i + 1), t(14, y, i + 1, "#94a3b8") + t(x, y, s, "#e2e8f0", "start"));
    }).join("");
  });

  wtKit("computing.list", function (items) {
    if (!items.length || items.length > 5) throw new Error("use 1 to 5 nodes");
    var out = items.map(function (it, i) {
      var v = String(it.value === undefined ? "" : it.value), x = 6 + i * 54;
      if (it._[0] !== "node" || !v || v.length > 3) throw new Error("each line is: node value=.. (3 characters at most)");
      return part("node" + (i + 1), box(x, 66, 36, 28, 3) + p("M" + (x + 25) + " 66v28") + t(x + 13, 84, v) + p("M" + (x + 31) + " 80h23m-5 -4l5 4l-5 4", "#fde047"));
    }).join("");
    return out + part("null", t(6 + items.length * 54 + 12, 84, "null", "#f87171"));
  });

  wtKit("computing.tree", function (items, o) {
    var values = String(o.values || "").split(",").map(Number), root = null, out = "";
    if (!o.values || values.length > 15 || values.some(function (v) { return !(Math.abs(v) < 1000) || v % 1 !== 0 || v < 0; })) throw new Error("values: up to 15 whole numbers from 0 to 999");
    values.forEach(function (v) {
      var node = { v: v, d: 0, x: 150 }, at = root;
      if (!at) { root = node; return; }
      for (;;) {
        if (v === at.v) throw new Error(v + " appears twice");
        var side = v < at.v ? "l" : "r";
        if (!at[side]) break;
        at = at[side];
      }
      node.d = at.d + 1;
      if (node.d > 3) throw new Error("tree is deeper than 4 levels");
      node.x = at.x + (side === "l" ? -1 : 1) * 150 / Math.pow(2, node.d);
      node.up = at; at[side] = node;
    });
    (function draw(n) {
      if (!n) return;
      var y = 18 + n.d * 40;
      out += part("n" + n.v, (n.up ? p("M" + n.up.x + " " + (y - 28) + "L" + n.x + " " + (y - 11)) : "") + '<circle cx="' + n.x + '" cy="' + y + '" r="12" fill="#0f172a" stroke="#67e8f9" stroke-width="2"/>' + t(n.x, y + 4, n.v));
      draw(n.l); draw(n.r);
    })(root);
    return out;
  });

  wtKit("computing.network", function (items, o) {
    var nodes = items.filter(function (i) { return i._[0] === "node"; }), links = items.filter(function (i) { return i._[0] === "link"; }), at = {};
    if (nodes.length < 2 || nodes.length > 8 || nodes.length + links.length !== items.length) throw new Error("use 2 to 8 nodes, then links");
    nodes.forEach(function (n, i) {
      var a = Math.PI + i * 2 * Math.PI / nodes.length;
      if (at[id(n.id)]) throw new Error(n.id + " used twice");
      at[n.id] = [150 + 110 * Math.cos(a), 80 + 62 * Math.sin(a)];
    });
    function seg(a, b) { return "M" + at[a][0] + " " + at[a][1] + "L" + at[b][0] + " " + at[b][1]; }
    var out = links.map(function (l, i) {
      if (!at[l.from] || !at[l.to] || (l.cost !== undefined && !(+l.cost > 0))) throw new Error("link needs from=, to= and a cost above 0");
      var A = at[l.from], B = at[l.to];
      return part("link" + (i + 1), p(seg(l.from, l.to)) + (l.cost ? t((A[0] + B[0]) / 2, (A[1] + B[1]) / 2 - 3 - (i % 5) * 8, l.cost, "#fde047") : ""));
    }).join("");
    if (o.path) {
      var ends = o.path.split("-"), dist = {}, prev = {}, left = nodes.map(function (n) { return n.id; });
      if (!at[ends[0]] || !at[ends[1]]) throw new Error("path=A-B needs two node ids");
      dist[ends[0]] = 0;
      while (left.length) {
        left.sort(function (a, b) { return (a in dist ? dist[a] : 1e18) - (b in dist ? dist[b] : 1e18); });
        var u = left.shift();
        if (!(u in dist)) break;
        links.forEach(function (l) {
          var v = l.from === u ? l.to : l.to === u ? l.from : null, d = dist[u] + (+l.cost || 1);
          if (v && (!(v in dist) || d < dist[v])) { dist[v] = d; prev[v] = u; }
        });
      }
      if (!(ends[1] in dist)) throw new Error("no route from " + ends[0] + " to " + ends[1]);
      var d = "";
      for (var k = ends[1]; k !== ends[0]; k = prev[k]) d += seg(prev[k], k);
      out += part("path", p(d, "#86efac", 4) + t(150, 157, "shortest " + ends[0] + " to " + ends[1] + " = " + dist[ends[1]], "#86efac"));
    }
    return out + nodes.map(function (n) { var q = at[n.id]; return part(n.id, '<circle cx="' + q[0] + '" cy="' + q[1] + '" r="11" fill="#0f172a" stroke="#67e8f9" stroke-width="2"/>' + t(q[0], q[1] + 4, n.id)); }).join("");
  });
})();
