/* More figure kits, loaded after lecture-kits.js: data.bars, graph.market, mechanics.freebody,
 * blocks.compare, blocks.causes, blocks.mindmap.
 *   #@fig data.bars id=b            #@+ bar label=Teff value=30
 *   #@fig graph.market id=m         #@+ demand p=10 slope=-1   #@+ supply p=2 slope=1   #@+ shift curve=demand by=2
 *   #@fig mechanics.freebody id=f   #@+ force angle=270 size=50 label=mg   #@+ resultant
 *   #@fig blocks.compare   #@+ side label=Needs points="food; water"
 *   #@fig blocks.causes    #@+ cause label=..  #@+ event label=..  #@+ effect label=..
 *   #@fig blocks.mindmap   #@+ centre label=..  #@+ branch label=..
 * Part names: side1.., cause1.., event, effect1.., centre, branch1..,
 * bar1.., demand, supply, eq, shifted, eq2, force1.., resultant. #@step works as for other figures. */
(function (root) {
  var INK = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac", "#c4b5fd", "#fdba74"];
  function args(s) {
    var o = { _: [] }, re = /(\w+)=("[^"]*"|\S+)|(\S+)/g, m;
    while ((m = re.exec(s))) if (m[1]) o[m[1]] = m[2].replace(/^"|"$/g, ""); else o._.push(m[3]);
    return o;
  }
  function num(v, what) { if (v === undefined || v === "" || !isFinite(+v)) throw new Error(what + " needs a number"); return +v; }
  function r(v) { return Math.round(v * 10) / 10; }
  function text(x, y, s, c) { return '<text x="' + r(x) + '" y="' + r(y) + '" fill="' + c + '" font-size="10" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function line(x1, y1, x2, y2, c, w) { return '<path d="M' + r(x1) + " " + r(y1) + "L" + r(x2) + " " + r(y2) + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 2.4) + '" stroke-linecap="round" pathLength="100" stroke-dasharray="100" style="animation:wtdraw .8s ease-out both"/>'; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }

  function box(cx, cy, w, h, label, c) {
    var lines = [""], per = Math.floor(w / 5.6);
    String(label || "").split(/\s+/).forEach(function (word) { var l = lines[lines.length - 1]; if (l && (l + " " + word).length > per) lines.push(word); else lines[lines.length - 1] = l ? l + " " + word : word; });
    var long = Math.max.apply(null, lines.map(function (l) { return l.length; })), size = Math.min(10, (w - 4) / (long * 0.56 || 1), (h - 2) / (lines.length * 1.15));
    if (!label || size < 6) throw new Error("label missing or too long: " + label);
    return '<rect x="' + r(cx - w / 2) + '" y="' + r(cy - h / 2) + '" width="' + r(w) + '" height="' + r(h) + '" rx="6" fill="#0f172a" stroke="' + c + '" stroke-width="2"/>' +
      lines.map(function (l, i) { return text(cx, cy + (i - (lines.length - 1) / 2) * size * 1.15 + size * 0.35, l, "#e2e8f0").replace('font-size="10"', 'font-size="' + r(size) + '"'); }).join("");
  }

  var TYPES = {
    "blocks.compare": function (items) {
      if (items.length < 2 || items.length > 3) throw new Error("compare needs 2 or 3 sides");
      var w = 300 / items.length;
      return items.map(function (it, i) {
        if (it._[0] !== "side") throw new Error("unknown item " + it._[0]);
        var x = (i + 0.5) * w, c = INK[i], points = String(it.points || "").split(";").filter(Boolean);
        if (points.length > 4) throw new Error("4 points at most per side");
        return part("side" + (i + 1), box(x, 18, w - 8, 28, it.label, c) + points.map(function (p, j) { return box(x, 52 + j * 30, w - 8, 26, p.trim(), "#475569"); }).join(""));
      }).join("");
    },
    "blocks.causes": function (items) {
      var g = { event: [], cause: [], effect: [] };
      items.forEach(function (it) { if (!g.hasOwnProperty(it._[0])) throw new Error("unknown item " + it._[0]); g[it._[0]].push(it); });
      if (g.event.length !== 1 || g.cause.length > 4 || g.effect.length > 4) throw new Error("need one event, up to 4 causes and 4 effects");
      function side(kind, x, from, to) {
        return g[kind].map(function (it, i) {
          var y = 80 + (i - (g[kind].length - 1) / 2) * 38;
          return part(kind + (i + 1), box(x, y, 84, 32, it.label, kind === "cause" ? INK[0] : INK[3]) + line(from, kind === "cause" ? y : 80, to, kind === "cause" ? 80 : y, "#94a3b8", 1.6));
        }).join("");
      }
      return side("cause", 44, 86, 110) + part("event", box(150, 80, 80, 44, g.event[0].label, INK[1])) + side("effect", 256, 190, 214);
    },
    "blocks.mindmap": function (items) {
      var mid = items.filter(function (it) { return it._[0] === "centre"; }), b = items.filter(function (it) { return it._[0] === "branch"; });
      if (mid.length !== 1 || !b.length || b.length > 6 || b.length + 1 !== items.length) throw new Error("need one centre and 1 to 6 branches");
      return b.map(function (it, i) {
        var a = Math.PI + (i + 0.5) * 2 * Math.PI / b.length, x = 150 + 105 * Math.cos(a), y = 80 + 60 * Math.sin(a);
        return part("branch" + (i + 1), line(150, 80, x, y, INK[i], 1.6) + box(x, y, 84, 30, it.label, INK[i]));
      }).join("") + part("centre", box(150, 80, 78, 36, mid[0].label, "#e2e8f0"));
    },
    "data.bars": function (items) {
      if (!items.length || items.length > 8) throw new Error("use 1 to 8 bars");
      var v = items.map(function (it) { var n = num(it.value, "bar value"); if (n < 0) throw new Error("bar value cannot be negative"); return n; });
      var max = Math.max.apply(null, v) || 1, w = 280 / items.length;
      return line(10, 132, 290, 132, "#94a3b8", 1.4) + items.map(function (it, i) {
        var x = 10 + i * w, h = v[i] / max * 105, c = INK[i % 6];
        return part("bar" + (i + 1), '<rect x="' + r(x + w * 0.15) + '" y="' + r(132 - h) + '" width="' + r(w * 0.7) + '" height="' + r(h) + '" rx="3" fill="' + c + '" style="animation:wtin .5s ease-out both"/>' +
          text(x + w / 2, 127 - h, v[i], c) + text(x + w / 2, 147, it.label || "", "#e2e8f0"));
      }).join("");
    },
    "graph.market": function (items) {
      var c = {}, shift;
      items.forEach(function (it) {
        var k = it._[0];
        if (k === "demand" || k === "supply") c[k] = { p: num(it.p, k + " p"), m: num(it.slope, k + " slope") };
        else if (k === "shift") shift = it; else throw new Error("unknown item " + k);
      });
      var d = c.demand, s = c.supply;
      if (!d || !s || d.m >= 0 || s.m <= 0) throw new Error("need demand with negative slope and supply with positive slope");
      function meet(a, b) { var q = (a.p - b.p) / (b.m - a.m); if (q <= 0 || q > 10) throw new Error("curves must cross between Q=0 and Q=10"); return [q, a.p + a.m * q]; }
      var e = meet(d, s), d2 = d, s2 = s, e2;
      if (shift) {
        if (shift.curve !== "demand" && shift.curve !== "supply") throw new Error("shift curve must be demand or supply");
        var old = c[shift.curve], nw = { p: old.p + num(shift.by, "shift by"), m: old.m };
        if (shift.curve === "demand") d2 = nw; else s2 = nw;
        e2 = meet(d2, s2);
      }
      var top = 1.15 * Math.max(d.p, d2.p, e[1], e2 ? e2[1] : 0);
      function X(q) { return 30 + q * 25; }
      function Y(p) { return 140 - p / top * 128; }
      function curve(k, col, name) {
        var lo = 0, hi = 10, z = -k.p / k.m, t = (top - k.p) / k.m;
        if (k.m < 0) { hi = Math.min(hi, z); lo = Math.max(lo, t); } else { lo = Math.max(lo, z); hi = Math.min(hi, t); }
        return line(X(lo), Y(k.p + k.m * lo), X(hi), Y(k.p + k.m * hi), col) + text(X(hi) + 8, Y(k.p + k.m * hi) + (k.m < 0 ? -4 : 10), name, col);
      }
      function mark(id, pt) {
        return part(id, line(30, Y(pt[1]), X(pt[0]), Y(pt[1]), "#94a3b8", 1) + line(X(pt[0]), Y(pt[1]), X(pt[0]), 140, "#94a3b8", 1) +
          '<circle cx="' + r(X(pt[0])) + '" cy="' + r(Y(pt[1])) + '" r="4" fill="#e2e8f0"/>' + text(16, Y(pt[1]) + 3, r(pt[1]), "#e2e8f0") + text(X(pt[0]), 153, r(pt[0]), "#e2e8f0"));
      }
      var out = line(30, 8, 30, 140, "#94a3b8", 1.4) + line(30, 140, 292, 140, "#94a3b8", 1.4) + text(20, 12, "P", "#94a3b8") + text(294, 153, "Q", "#94a3b8") +
        part("demand", curve(d, INK[0], "D")) + part("supply", curve(s, INK[1], "S")) + mark("eq", e);
      if (shift) out += part("shifted", shift.curve === "demand" ? curve(d2, INK[2], "D2") : curve(s2, INK[2], "S2")) + mark("eq2", e2);
      return out;
    },
    "mechanics.freebody": function (items) {
      var f = [], sum = false;
      items.forEach(function (it) {
        if (it._[0] === "resultant") sum = true;
        else if (it._[0] === "force") { var a = num(it.angle, "force angle") * Math.PI / 180, n = num(it.size, "force size"); if (n <= 0) throw new Error("force size must be above 0"); f.push({ x: n * Math.cos(a), y: n * Math.sin(a), label: it.label || n + " N" }); }
        else throw new Error("unknown item " + it._[0]);
      });
      if (!f.length) throw new Error("add at least one force");
      var X = f.reduce(function (a, v) { return a + v.x; }, 0), Y = f.reduce(function (a, v) { return a + v.y; }, 0);
      var max = Math.max.apply(null, f.map(function (v) { return Math.hypot(v.x, v.y); }).concat(sum ? [Math.hypot(X, Y)] : []));
      function arrow(x, y, col, label) {
        var ex = 150 + x / max * 60, ey = 80 - y / max * 60, a = Math.atan2(ey - 80, ex - 150);
        function tip(t) { return line(ex, ey, ex - 8 * Math.cos(a + t), ey - 8 * Math.sin(a + t), col); }
        return line(150, 80, ex, ey, col) + tip(0.5) + tip(-0.5) + text(ex + 16 * Math.cos(a), ey + 11 * Math.sin(a) + 3, label, col);
      }
      var out = '<rect x="138" y="68" width="24" height="24" rx="4" fill="#475569"/>' + f.map(function (v, i) { return part("force" + (i + 1), arrow(v.x, v.y, INK[i % 6], v.label)); }).join("");
      if (sum) out += part("resultant", Math.hypot(X, Y) < 1e-6 ? text(150, 154, "resultant = 0: balanced", "#f87171") : arrow(X, Y, "#f87171", "R = " + r(Math.hypot(X, Y)) + " N"));
      return out;
    }
  };

  function compile(src) {
    var lines = String(src).split("\n"), out = [], scenes = {}, errors = [], figs = {}, made = 0;
    for (var i = 0; i < lines.length; i++) {
      var l = lines[i].trim(), fig = l.match(/^#@fig\s+(\S+)\s*(.*)$/), step = l.match(/^#@step\s+(\S+)\s+(show|hide|focus|reset)\s*(\S*)$/);
      if (fig && TYPES.hasOwnProperty(fig[1])) {
        var items = [], at = i + 1;
        while (i + 1 < lines.length && /^\s*#@\+/.test(lines[i + 1])) items.push(args(lines[++i].trim().slice(3)));
        try {
          var name = "more-" + (++made), id = args(fig[2]).id || name, body = TYPES[fig[1]](items);
          figs[id] = (body.match(/data-part="[^"]*"/g) || []).map(function (s) { return s.slice(11, -1); });
          scenes[name] = (function (b) { return function () { return b; }; })('<g data-fig="' + id + '">' + body + "</g>");
          out.push("#@art " + name);
        } catch (e) { errors.push({ line: at, message: fig[1] + ": " + e.message }); }
      } else if (step && figs[step[1]]) {
        if (step[2] !== "reset" && figs[step[1]].indexOf(step[3]) < 0) errors.push({ line: i + 1, message: "no part named " + step[3] });
        else out.push("#@emoji kitstep:" + step.slice(1).join(" "));
      } else out.push(lines[i]);
    }
    return { script: out.join("\n"), scenes: scenes, errors: errors };
  }

  root.wtKitsMore = { compile: compile };
  if (!root.wtLectureInit || !root.wtArtScenes || root.wtKitsMoreReady) return;
  root.wtKitsMoreReady = true;
  var init = root.wtLectureInit;
  root.wtLectureInit = function (src) {
    var made = compile(src);
    Object.keys(made.scenes).forEach(function (k) { root.wtArtScenes[k] = made.scenes[k]; });
    init(made.script);
    root.wtKitErrors = (root.wtKitErrors || []).concat(made.errors);
  };
})(typeof window === "undefined" ? globalThis : window);
