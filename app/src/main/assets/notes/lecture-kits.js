/* Figure kits, loaded after lecture-fx.js. The lesson says what to show; this file works out where it goes.
 *   #@fig kit.type id=name options        then one "#@+ item" line per part
 *   #@step name show|hide|focus|reset part
 * Kits: graph.function, math.numberline, blocks.flow|cycle|tree|timeline. Canvas 300x160. */
(function (root) {
  var C = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", red: "#f87171", violet: "#c4b5fd", orange: "#fdba74", white: "#e2e8f0", grey: "#94a3b8" };
  var INK = [C.cyan, C.gold, C.pink, C.green, C.violet, C.orange];
  var TYPES = { "graph.function": graph, "math.numberline": numberline, "blocks.flow": flow, "blocks.cycle": cycle, "blocks.tree": tree, "blocks.timeline": timeline };

  /* ---- maths expressions, read by hand (no eval) ---- */
  function expr(src) {
    var t = String(src).replace(/\s+/g, "").match(/\d+\.?\d*|\.\d+|[a-z]+|[-+*\/^()]|./g) || [], i = 0;
    var F = { sin: Math.sin, cos: Math.cos, tan: Math.tan, sqrt: Math.sqrt, abs: Math.abs, ln: Math.log, log: Math.log10, exp: Math.exp };
    function sum() { var a = product(); while (t[i] === "+" || t[i] === "-") { a = join(t[i++], a, product()); } return a; }
    function product() {
      var a = unary();
      while (i < t.length && t[i] !== "+" && t[i] !== "-" && t[i] !== ")") {
        var op = t[i] === "*" || t[i] === "/" ? t[i++] : "*";
        a = join(op, a, unary());
      }
      return a;
    }
    function unary() { if (t[i] === "-") { i++; var a = unary(); return function (x) { return -a(x); }; } return power(); }
    function power() { var a = atom(); if (t[i] === "^") { i++; a = join("^", a, unary()); } return a; }
    function atom() {
      var k = t[i++];
      if (k === "(") { var a = sum(); if (t[i++] !== ")") throw new Error("missing )"); return a; }
      if (/^[\d.]/.test(k)) return function () { return Number(k); };
      if (k === "x") return function (x) { return x; };
      if (k === "pi") return function () { return Math.PI; };
      if (k === "e") return function () { return Math.E; };
      if (F.hasOwnProperty(k)) { var b = atom(); return function (x) { return F[k](b(x)); }; }
      throw new Error("cannot read '" + k + "'");
    }
    function join(op, a, b) {
      return function (x) { var p = a(x), q = b(x); return op === "+" ? p + q : op === "-" ? p - q : op === "*" ? p * q : op === "/" ? p / q : Math.pow(p, q); };
    }
    var f = sum();
    if (i < t.length) throw new Error("cannot read '" + t[i] + "'");
    return f;
  }

  /* ---- small drawing helpers ---- */
  function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/"/g, "&quot;"); }
  function args(line) {
    var o = { _: [] }, re = /(\w+)=("[^"]*"|\S+)|("[^"]*"|\S+)/g, m;
    while ((m = re.exec(line))) if (m[1]) o[m[1]] = m[2].replace(/^"|"$/g, ""); else o._.push(m[3].replace(/^"|"$/g, ""));
    return o;
  }
  function colour(name, i) { return C[name] || INK[i % INK.length]; }
  function path(d, c, w) { return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 2.4) + '" stroke-linecap="round" stroke-linejoin="round" pathLength="100" stroke-dasharray="100" style="animation:wtdraw .8s ease-out both"/>'; }
  function text(x, y, s, c, size, anchor) { return '<text x="' + n(x) + '" y="' + n(y) + '" fill="' + (c || C.white) + '" font-size="' + (size || 10) + '" font-weight="700" text-anchor="' + (anchor || "middle") + '" style="animation:wtin .4s ease-out both">' + esc(s) + "</text>"; }
  function part(id, body, hidden) { return '<g data-part="' + esc(id) + '"' + (hidden ? ' style="display:none"' : "") + ">" + body + "</g>"; }
  function n(v) { return Math.round(v * 10) / 10; }
  function num(v, what) { var x = Number(v); if (v === undefined || v === "" || !isFinite(x)) throw new Error(what + " needs a number"); return x; }
  function range(s) { var r = String(s).split(".."); var a = num(r[0], "range"), b = num(r[1], "range"); if (b <= a) throw new Error("range must go up"); return [a, b]; }
  function ids() {
    var seen = {}, count = {};
    return function (want, kind) {
      var id = want || kind + (count[kind] = (count[kind] || 0) + 1);
      if (seen[id]) throw new Error("part name '" + id + "' used twice");
      seen[id] = true;
      return id;
    };
  }

  /* ---- graph.function ---- */
  function graph(o, items) {
    var x = range(o.x || "-5..5"), name = ids(), curves = [];
    items.forEach(function (it) { if (it._[0] === "curve") curves.push({ it: it, f: expr(it.f), id: name(it.id, "curve") }); });
    if (!curves.length) throw new Error("graph.function needs a curve");
    var ys = [];
    curves.forEach(function (c) { for (var i = 0; i <= 100; i++) { var v = c.f(x[0] + (x[1] - x[0]) * i / 100); if (isFinite(v)) ys.push(v); } });
    ys.sort(function (a, b) { return a - b; });
    if (!ys.length) throw new Error("curve has no values in this range");
    var y = o.y ? range(o.y) : [Math.min(0, ys[0]), Math.max(0, ys[ys.length - 1])];
    if (y[0] === y[1]) y = [y[0] - 1, y[1] + 1];
    function px(v) { return 24 + (v - x[0]) / (x[1] - x[0]) * 264; }
    function py(v) { return 144 - (v - y[0]) / (y[1] - y[0]) * 132; }
    function draw(f, a, b) {
      var d = "", pen = false;
      for (var i = 0; i <= 160; i++) {
        var u = a + (b - a) * i / 160, v = f(u), ok = isFinite(v) && v >= y[0] - 1e-9 && v <= y[1] + 1e-9;
        if (ok) d += (pen ? "L" : "M") + n(px(u)) + " " + n(py(v));
        pen = ok;
      }
      return d;
    }
    var ax = py(Math.max(y[0], Math.min(y[1], 0))), ay = px(Math.max(x[0], Math.min(x[1], 0)));
    var out = path("M24 " + n(ax) + "H288M" + n(ay) + " 12V144", C.grey, 1.4) + text(24, 157, n(x[0]), C.grey) + text(288, 157, n(x[1]), C.grey) +
      text(20, 12, n(y[1]), C.grey, 9, "end") + text(20, 146, n(y[0]), C.grey, 9, "end") + text(296, ax + 3, "x", C.grey) + text(ay + 8, 10, "y", C.grey);
    curves.forEach(function (c, i) {
      var col = colour(c.it.color, i);
      out += part(c.id, path(draw(c.f, x[0], x[1]), col) + (c.it.label ? text(286, 14 + i * 12, c.it.label, col, 10, "end") : ""), c.it.hidden);
    });
    items.forEach(function (it) {
      var kind = it._[0];
      if (kind === "curve") return;
      var c = it.on ? curves.filter(function (k) { return k.id === it.on; })[0] : curves[0];
      if (!c) throw new Error("no curve named " + it.on);
      var col = it.color ? colour(it.color, 0) : C.gold;
      function dot(u, label, id) {
        var v = c.f(u);
        if (!isFinite(v) || u < x[0] || u > x[1] || v < y[0] || v > y[1]) throw new Error("point at x=" + n(u) + " is outside the graph");
        out += part(id, '<circle cx="' + n(px(u)) + '" cy="' + n(py(v)) + '" r="4" fill="' + col + '"/>' + text(px(u), py(v) - 8, label, col), it.hidden);
      }
      if (kind === "point" && it._[1] === "roots") {
        var prev = c.f(x[0]), pu = x[0], found = 0, last = null;
        for (var i = 1; i <= 400; i++) {
          var u = x[0] + (x[1] - x[0]) * i / 400, v = c.f(u);
          if (v === 0 || prev * v < 0) {
            var lo = pu, hi = u;
            for (var k = 0; k < 40; k++) { var mid = (lo + hi) / 2; if (c.f(lo) * c.f(mid) <= 0) hi = mid; else lo = mid; }
            var z = v === 0 ? u : (lo + hi) / 2;
            if (Math.abs(c.f(z)) < 1e-6 && (last === null || z - last > 1e-6)) { dot(z, "x = " + Math.round(z * 100) / 100, name(null, "root")); last = z; found++; }
          }
          prev = v; pu = u;
        }
        if (!found) throw new Error("this curve does not cross zero here");
      } else if (kind === "point") {
        var at = num(it.x, "point x");
        dot(at, it.label || "(" + n(at) + ", " + Math.round(c.f(at) * 100) / 100 + ")", name(it.id, "point"));
      } else if (kind === "tangent") {
        var a = num(it.x, "tangent x"), h = 1e-5, m = (c.f(a + h) - c.f(a - h)) / (2 * h), fa = c.f(a);
        out += part(name(it.id, "tangent"), path(draw(function (u) { return fa + m * (u - a); }, x[0], x[1]), col, 1.8) + text(px(a), py(fa) + 16, it.label || "slope " + Math.round(m * 100) / 100, col), it.hidden);
      } else if (kind === "area") {
        var from = num(it.from, "area from"), to = num(it.to, "area to"), d = "M" + n(px(from)) + " " + n(ax);
        for (var j = 0; j <= 60; j++) { var w = from + (to - from) * j / 60; d += "L" + n(px(w)) + " " + n(py(Math.max(y[0], Math.min(y[1], c.f(w))))); }
        out += part(name(it.id, "area"), '<path d="' + d + "L" + n(px(to)) + " " + n(ax) + 'Z" fill="' + col + '" opacity=".3"/>' + text(px((from + to) / 2), ax - 6, it.label || "", col), it.hidden);
      } else throw new Error("unknown graph item '" + kind + "'");
    });
    return out;
  }

  /* ---- math.numberline ---- */
  function numberline(o, items) {
    var x = range(o.x || "-5..5"), name = ids(), step = o.step ? num(o.step, "step") : Math.max(1, Math.round((x[1] - x[0]) / 10));
    if (step <= 0 || (x[1] - x[0]) / step > 40) throw new Error("too many ticks, use a bigger step");
    function px(v) { if (v < x[0] || v > x[1]) throw new Error(v + " is outside the line"); return 16 + (v - x[0]) / (x[1] - x[0]) * 268; }
    var out = path("M10 90H290", C.grey);
    for (var v = x[0]; v <= x[1] + 1e-9; v += step) out += path("M" + n(px(Math.min(v, x[1]))) + " 85v10", C.grey, 1.4) + text(px(Math.min(v, x[1])), 110, Math.round(v * 100) / 100, C.grey);
    items.forEach(function (it, i) {
      var col = colour(it.color, i);
      if (it._[0] === "point") { var a = num(it.x, "point x"); out += part(name(it.id, "point"), '<circle cx="' + n(px(a)) + '" cy="90" r="6" fill="' + col + '"/>' + text(px(a), 70, it.label || a, col, 12), it.hidden); }
      else if (it._[0] === "range") { var f = num(it.from, "from"), t = num(it.to, "to"); out += part(name(it.id, "range"), path("M" + n(px(f)) + " 90H" + n(px(t)), col, 7) + text((px(f) + px(t)) / 2, 52 - (i % 2) * 14, it.label || "", col, 11), it.hidden); }
      else throw new Error("unknown number line item '" + it._[0] + "'");
    });
    return out;
  }

  /* ---- blocks ---- */
  function box(cx, cy, w, h, it, col) {
    var words = String((it.icon ? it.icon + " " : "") + (it.label || "")).split(/\s+/), per = Math.max(4, Math.floor(w / 6)), lines = [""];
    words.forEach(function (s) { var l = lines[lines.length - 1]; if (l && (l + " " + s).length > per) lines.push(s); else lines[lines.length - 1] = l ? l + " " + s : s; });
    var max = Math.max.apply(null, lines.map(function (l) { return l.length; }));
    var size = Math.min(11, (w - 6) / (max * 0.56), (h - 4) / (lines.length * 1.15));
    if (size < 6) throw new Error("label too long: " + it.label);
    var out = '<rect x="' + n(cx - w / 2) + '" y="' + n(cy - h / 2) + '" width="' + n(w) + '" height="' + n(h) + '" rx="7" fill="none" stroke="' + col + '" stroke-width="2" style="animation:wtin .4s ease-out both"/>';
    lines.forEach(function (l, i) { out += text(cx, cy + (i - (lines.length - 1) / 2) * size * 1.15 + size * 0.35, l, C.white, n(size)); });
    return out;
  }
  function arrow(x1, y1, x2, y2) {
    var a = Math.atan2(y2 - y1, x2 - x1), tip = function (s) { return n(x2 - 6 * Math.cos(a + s)) + " " + n(y2 - 6 * Math.sin(a + s)); };
    return path("M" + n(x1) + " " + n(y1) + "L" + n(x2) + " " + n(y2) + "M" + tip(0.5) + "L" + n(x2) + " " + n(y2) + "L" + tip(-0.5), C.grey, 1.6);
  }
  function nodes(items, most) {
    var name = ids();
    var list = items.map(function (it) { if (it._[0] !== "node") throw new Error("unknown item '" + it._[0] + "'"); it.id = name(it.id || it._[1], "node"); return it; });
    if (list.length < 2 || list.length > most) throw new Error("use 2 to " + most + " nodes");
    return list;
  }
  function flow(o, items) {
    var list = nodes(items, 9), per = list.length <= 4 ? list.length : Math.ceil(list.length / Math.ceil(list.length / 3));
    var rows = Math.ceil(list.length / per), w = 300 / per - 16, h = Math.min(56, 150 / rows - 16), out = "";
    var at = list.map(function (it, i) { return [(i % per + 0.5) * 300 / per, 80 + (Math.floor(i / per) - (rows - 1) / 2) * (h + 20)]; });
    list.forEach(function (it, i) {
      var p = at[i], q = at[i - 1], link = "";
      if (i) link = p[1] === q[1] ? arrow(q[0] + w / 2, q[1], p[0] - w / 2, p[1]) : arrow(q[0], q[1] + h / 2, p[0], p[1] - h / 2);
      out += part(it.id, link + box(p[0], p[1], w, h, it, colour(it.color, i)), it.hidden);
    });
    return out;
  }
  function cycle(o, items) {
    var list = nodes(items, 6), w = 80, h = 34, out = "";
    var at = list.map(function (it, i) { var a = -Math.PI / 2 + i * 2 * Math.PI / list.length; return [150 + 105 * Math.cos(a), 80 + 60 * Math.sin(a)]; });
    list.forEach(function (it, i) {
      var p = at[i], q = at[(i + 1) % list.length], dx = q[0] - p[0], dy = q[1] - p[1];
      var cut = Math.min(0.42, Math.min(w / 2 / (Math.abs(dx) || 1e-9), h / 2 / (Math.abs(dy) || 1e-9)) + 0.03);
      out += part(it.id, box(p[0], p[1], w, h, it, colour(it.color, i)) + arrow(p[0] + dx * cut, p[1] + dy * cut, q[0] - dx * cut, q[1] - dy * cut), it.hidden);
    });
    return out;
  }
  function tree(o, items) {
    var list = nodes(items, 12), by = {}, leaves = 0, deep = 0, out = "";
    list.forEach(function (it) { it.kids = []; by[it.id] = it; });
    var tops = list.filter(function (it) {
      if (!it.parent) return true;
      if (!by[it.parent]) throw new Error("no node named " + it.parent);
      by[it.parent].kids.push(it);
      return false;
    });
    if (tops.length !== 1) throw new Error("a tree needs exactly one node with no parent");
    var seen = 0;
    (function place(it, d) {
      seen++; it.d = d; deep = Math.max(deep, d);
      it.kids.forEach(function (k) { place(k, d + 1); });
      it.slot = it.kids.length ? (it.kids[0].slot + it.kids[it.kids.length - 1].slot) / 2 : leaves++;
    })(tops[0], 0);
    if (seen !== list.length) throw new Error("some nodes are not joined to the top");
    var w = Math.min(96, 300 / leaves - 6), h = Math.min(34, 150 / (deep + 1) - 14);
    function xy(it) { return [(it.slot + 0.5) * 300 / leaves, 80 + (it.d - deep / 2) * (h + 22)]; }
    list.forEach(function (it, i) {
      var p = xy(it), q = it.parent && xy(by[it.parent]);
      out += part(it.id, (q ? path("M" + n(q[0]) + " " + n(q[1] + h / 2) + "L" + n(p[0]) + " " + n(p[1] - h / 2), C.grey, 1.6) : "") + box(p[0], p[1], w, h, it, colour(it.color, it.d)), it.hidden);
    });
    return out;
  }
  function timeline(o, items) {
    var list = nodes(items, 6), w = 300 / list.length, out = path("M6 80H294", C.grey);
    list.forEach(function (it, i) {
      var x = (i + 0.5) * w, up = i % 2 === 0, col = colour(it.color, i);
      out += part(it.id, '<circle cx="' + n(x) + '" cy="80" r="5" fill="' + col + '"/>' + path("M" + n(x) + " " + (up ? 75 : 85) + "V" + (up ? 62 : 98), col, 1.4) +
        box(x, up ? 40 : 120, Math.min(90, w * 1.7), 40, it, col) + (it.date ? text(x, up ? 96 : 70, it.date, col) : ""), it.hidden);
    });
    return out;
  }

  /* ---- reading the lesson ---- */
  function compile(src) {
    var lines = String(src).split("\n"), out = [], scenes = {}, errors = [], figs = {}, made = 0;
    for (var i = 0; i < lines.length; i++) {
      /* a command written without "#" would be read aloud */
      var line = lines[i].trim().replace(/^@(section|title|write|tex|pop|emoji|choice)\b/, "#@$1");
      var fig = line.match(/^#@fig\s+(\S+)\s*(.*)$/), step = line.match(/^#@step\s+(.*)$/);
      if (fig) {
        var items = [], at = i + 1;
        while (i + 1 < lines.length && /^\s*#@\+/.test(lines[i + 1])) items.push(args(lines[++i].trim().slice(3)));
        try {
          if (!TYPES.hasOwnProperty(fig[1])) throw new Error("unknown figure type " + fig[1]);
          var o = args(fig[2]), id = o.id || "fig" + (made + 1), name = "kit-" + (++made);
          var body = '<g data-fig="' + esc(id) + '">' + TYPES[fig[1]](o, items) + "</g>";
          figs[id] = (body.match(/data-part="[^"]*"/g) || []).map(function (s) { return s.slice(11, -1); });
          scenes[name] = (function (b) { return function () { return b; }; })(body);
          out.push("#@art " + name);
        } catch (e) { errors.push({ line: at, message: fig[1] + ": " + e.message }); }
      } else if (step) {
        var w = step[1].trim().split(/\s+/);
        if (!figs[w[0]]) errors.push({ line: i + 1, message: "no figure named " + w[0] });
        else if (!/^(show|hide|focus|reset)$/.test(w[1])) errors.push({ line: i + 1, message: "unknown step " + w[1] });
        else if (w[1] !== "reset" && figs[w[0]].indexOf(esc(w[2])) < 0) errors.push({ line: i + 1, message: "no part named " + w[2] + " (parts: " + figs[w[0]].join(", ") + ")" });
        else out.push("#@emoji kitstep:" + w.join(" "));
      } else out.push(line);
    }
    return { script: out.join("\n"), scenes: scenes, errors: errors };
  }

  root.wtKits = { compile: compile, expr: expr };
  if (!root.wtLectureInit || !root.wtArtScenes || root.wtKitsReady) return;
  root.wtKitsReady = true;

  var lesson = null;
  function apply(spec) {
    var w = spec.split(" "), all = lesson.querySelectorAll("[data-fig]"), fig = null;
    Array.prototype.forEach.call(all, function (f) { if (f.getAttribute("data-fig") === w[0]) fig = f; });
    if (!fig) return;
    Array.prototype.forEach.call(fig.querySelectorAll("[data-part]"), function (p) {
      var on = p.getAttribute("data-part") === w[2];
      if (w[1] === "reset") p.style.opacity = "";
      else if (w[1] === "focus") { p.style.opacity = on ? "1" : ".25"; if (on) p.style.display = ""; }
      else if (on) p.style.display = w[1] === "hide" ? "none" : "";
    });
  }
  function seen(node) {
    if (node.nodeType !== 1 || !node.classList.contains("emoji") || node.textContent.indexOf("kitstep:") !== 0) return;
    node.style.setProperty("display", "none", "important");
    apply(node.textContent.slice(8));
  }
  var init = root.wtLectureInit;
  root.wtLectureInit = function (src) {
    var made = compile(src);
    Object.keys(made.scenes).forEach(function (k) { root.wtArtScenes[k] = made.scenes[k]; });
    root.wtKitErrors = made.errors;
    init(made.script);
    var host = document.getElementById("wtlecture");
    if (!lesson && host && host.shadowRoot) {
      lesson = host.shadowRoot.querySelector(".lesson");
      new MutationObserver(function (changes) {
        changes.forEach(function (c) { Array.prototype.forEach.call(c.addedNodes, seen); });
      }).observe(lesson, { childList: true, subtree: true });
    }
  };
})(typeof window === "undefined" ? globalThis : window);
