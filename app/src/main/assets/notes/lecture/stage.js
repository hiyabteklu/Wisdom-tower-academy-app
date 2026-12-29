/* Stage engine: draw and animate anything from the lesson text. Docs: docs/LECTURE_STAGE.md.
 * #@stage ID [upgrade], "#@part NAME KIND key=value" lines, then "#@do ID verb part key=value ; ...".
 * "upgrade" replaces the older #@fx and #@on lines that follow, so older apps still show those.
 * Lesson text never becomes markup: every element is made with DOM calls from checked values. */
(function (root) {
  var init = root.wtLectureInit, scenes = root.wtArtScenes;
  if (root.wtStage || !init || !scenes) return;
  root.wtStage = true;
  var NS = "http://www.w3.org/2000/svg", defs = {}, made = 0, watched = null;
  var COL = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", violet: "#c4b5fd", white: "#e2e8f0", grey: "#94a3b8",
    red: "#f87171", orange: "#fdba74", blue: "#60a5fa", brown: "#a16207", skin: "#e0ac82", dark: "#1e293b", teal: "#155e75" };
  var PATH = /^[MmLlHhVvCcSsQqTtAaZz0-9 .,\-]+$/, KEYS = ["x", "y", "s", "r", "a", "o", "t", "run"];

  function args(s) {
    var o = { _: [] }, re = /(\w+)=("[^"]*"|\S+)|(\S+)/g, m;
    while ((m = re.exec(s))) if (m[1]) o[m[1]] = m[2].replace(/^"|"$/g, ""); else o._.push(m[3]);
    return o;
  }
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function safe(d) { return d && PATH.test(d) ? d : "M0 0"; }
  function compile(src) {
    var out = [], stage = null, upgrade = false;
    String(src).split("\n").forEach(function (raw) {
      var l = raw.trim(), m;
      if ((m = l.match(/^#@stage\s+(\w+)(\s+upgrade)?/))) {
        var key = "stage-" + (++made);
        stage = defs[key] = { id: m[1], parts: [] };
        upgrade = !!m[2];
        scenes[key] = function () { return '<g data-scope="stage" data-stage="' + key + '"></g>'; };
        out.push("#@art " + key);
      } else if (stage && (m = l.match(/^#@part\s+(\w+)\s+(\w+)\s*(.*)$/))) {
        var p = args(m[3]); p.name = m[1]; p.kind = m[2]; stage.parts.push(p);
      } else if ((m = l.match(/^#@do\s+(\w+)\s+(.*)$/))) out.push("#@emoji stage:" + m[1] + " " + m[2]);
      else if (upgrade && /^#@(fx|on)\s/.test(l)) out.push("#@draw none");
      else {
        if (/^#@(title|section|fig)\b|^#@draw\s+(?!none)/.test(l)) upgrade = false;
        out.push(raw);
      }
    });
    return out.join("\n");
  }

  function el(tag, attrs, parent) {
    var e = document.createElementNS(NS, tag);
    for (var k in attrs) e.setAttribute(k, attrs[k]);
    if (parent) parent.appendChild(e);
    return e;
  }
  function stroke(d, c, g, w) { return el("path", { d: d, stroke: c, "stroke-width": w || 3, fill: "none", "stroke-linecap": "round", "stroke-linejoin": "round" }, g); }
  function words(t, x, y, c, g, size) { var e = el("text", { x: x, y: y, fill: c, "font-size": size || 12, "font-weight": 700, "text-anchor": "middle" }, g); e.textContent = t; return e; }

  /* the outline of a part; used twice when it is shaded */
  function shape(p, attrs, g) {
    var w = num(p.w, 70), h = num(p.h, 26);
    if (p.kind === "circle" || p.kind === "ellipse") { attrs.rx = num(p.rx, num(p.radius, 12)); attrs.ry = num(p.ry, attrs.rx); return el("ellipse", attrs, g); }
    if (p.kind === "box") { attrs.x = -w / 2; attrs.y = -h / 2; attrs.width = w; attrs.height = h; attrs.rx = num(p.round, 6); return el("rect", attrs, g); }
    attrs.d = p.kind === "tri" ? "M-22 -28L28 0L-22 28Z" : safe(p.d);
    return el("path", attrs, g);
  }
  function make(p, parent, shine) {
    var g = el("g", {}, parent), inner = el("g", {}, g), c = COL[p.color] || COL.white, v = { p: p, g: g, inner: inner };
    if (/^(path|circle|ellipse|box|tri)$/.test(p.kind)) {
      v.line = shape(p, { stroke: c, "stroke-width": num(p.width, 3), fill: COL[p.fill] || "none", "stroke-linecap": "round", "stroke-linejoin": "round" }, inner);
      if (p.soft === "1") v.gloss = shape(p, { fill: "url(#" + shine + ")" }, inner);
    } else if (p.kind === "cap") {
      stroke("M-18 -8H18M-18 8H18", c, inner, 4);
      v.plus = words("+", -27, -6, COL.gold, inner); v.minus = words("\u2212", -27, 17, COL.gold, inner);
    } else if (p.kind === "coil") {
      v.glow = el("ellipse", { rx: 20, ry: 32, fill: COL.cyan, opacity: 0 }, inner);
      stroke("M0 -24q16 6 0 12q16 6 0 12q16 6 0 12q16 6 0 12", c, inner);
    } else if (p.kind === "swarm") {
      if (p.on) v.way = stroke(safe(p.on), "none", inner);
      v.dots = [];
      for (var i = 0; i < Math.min(40, num(p.n, 12)); i++) v.dots.push(el("circle", { r: num(p.size, 3), fill: c }, inner));
    }
    if (p.label) v.text = words(p.label, num(p.lx, 0), num(p.ly, 4), COL[p.ink] || (p.fill ? COL.white : c), inner, num(p.font, 12));
    if (p.on && !v.dots) v.road = stroke(safe(p.on), "none", parent);
    return v;
  }
  function points(d, probe) {
    probe.setAttribute("d", safe(d));
    var n = probe.getTotalLength(), list = [];
    for (var i = 0; i <= 96; i++) { var q = probe.getPointAtLength(n * i / 96); list.push([q.x, q.y]); }
    return list;
  }

  /* what every part should look like now: the start, then each action on screen, in order */
  function target(st, lesson, clock) {
    var T = {}, focus = "", cam = [0, 0, 300, 220];
    st.def.parts.forEach(function (p) {
      T[p.name] = { x: num(p.x, 0), y: num(p.y, 0), s: num(p.s, 1), r: num(p.r, 0), a: num(p.a, 1), t: num(p.t, 0), o: p.hidden === "1" ? 0 : 1, run: 0, d: p.d, loop: null, say: p.label };
    });
    var head = "stage:" + st.def.id + " ";
    Array.prototype.forEach.call(lesson.querySelectorAll(".beat:not(.ahead) .emoji"), function (node) {
      if (node.textContent.indexOf(head) !== 0 || !(st.pic.compareDocumentPosition(node) & 4)) return;
      if (node.wtAt === undefined) node.wtAt = node.closest(".still") ? -1e9 : clock;
      node.textContent.slice(head.length).split(";").forEach(function (item) {
        var o = args(item.trim()), verb = o._[0], name = o._[1], t = T[name];
        if (clock - node.wtAt < num(o.after, 0)) { st.waiting = true; return; }
        if (verb === "focus") focus = name || "";
        else if (verb === "cam") cam = o._.length > 4 ? o._.slice(1, 5).map(Number) : [0, 0, 300, 220];
        else if (!t) return;
        else if (verb === "show") t.o = 1;
        else if (verb === "hide") t.o = 0;
        else if (verb === "run" || verb === "stop") t.run = verb === "run" ? 1 : 0;
        else if (verb === "loop") t.loop = o._.length > 2 || Object.keys(o).length > 1 ? o : null;
        else if (verb === "say") t.say = o.text;
        else if (verb === "to") { KEYS.forEach(function (k) { t[k] = num(o[k], t[k]); }); if (o.d) t.d = o.d; if (COL[o.color]) t.color = COL[o.color]; }
      });
    });
    st.def.parts.forEach(function (p) { if (focus && p.group && focus.split(",").indexOf(p.group) < 0) T[p.name].o *= 0.2; });
    T["*cam"] = cam;
    return T;
  }

  /* one step of one stage; answers true while something is still moving */
  function step(st, lesson, clock, ease) {
    st.waiting = false;
    var T = target(st, lesson, clock), busy = false, swing = {}, phase = clock * 2.4;
    st.cam = st.cam || T["*cam"].slice();
    st.cam = st.cam.map(function (n, i) { var goal = T["*cam"][i]; if (Math.abs(goal - n) > 0.2) busy = true; return isFinite(goal) ? n + (goal - n) * ease : n; });
    st.art.setAttribute("viewBox", st.cam.join(" "));
    st.parts.forEach(function (v) {
      var t = T[v.p.name], c = v.cur;
      if (!c) { c = v.cur = {}; KEYS.forEach(function (k) { c[k] = t[k]; }); }
      KEYS.forEach(function (k) {
        c[k] += (t[k] - c[k]) * ease;
        if (Math.abs(t[k] - c[k]) > 0.01) busy = true; else c[k] = t[k];
      });
      if (t.loop || c.run > 0) busy = true;
      if (v.dots) swing[v.p.name] = c.a * c.run;
      if (v.line && v.p.kind === "path") {
        if (v.d === undefined) v.d = v.p.d;
        if (t.d !== v.d) { v.from = v.to && v.k < 1 ? v.now : points(v.d, st.probe); v.to = points(t.d, st.probe); v.d = t.d; v.k = 0; v.closed = /z\s*$/i.test(t.d); }
        if (v.to && v.k < 1) {
          v.k = Math.min(1, v.k + ease / 3); busy = true;
          v.now = v.from.map(function (q, i) { return [q[0] + (v.to[i][0] - q[0]) * v.k, q[1] + (v.to[i][1] - q[1]) * v.k]; });
          var d = v.k < 1 ? v.now.map(function (q, i) { return (i ? "L" : "M") + q[0].toFixed(1) + " " + q[1].toFixed(1); }).join("") + (v.closed ? "Z" : "") : v.d;
          v.line.setAttribute("d", safe(d));
          if (v.gloss) v.gloss.setAttribute("d", safe(d));
        }
      }
      if (v.line && t.color) v.line.setAttribute(v.p.fill ? "fill" : "stroke", t.color);
      if (v.text && t.say !== undefined) v.text.textContent = t.say;
      var x = c.x, y = c.y, s = c.s, r = c.r, L = t.loop;
      if (v.road) {
        var long = v.road.getTotalLength(), at = v.road.getPointAtLength((((c.t % 1) + 1) % 1 || (c.t ? 1 : 0)) * long);
        x += at.x; y += at.y;
      }
      if (L) {
        var w = Math.sin(clock * 6.283 / Math.max(0.3, num(L.per, 2)));
        x += num(L.x, 0) * w; y += num(L.y, 0) * w; s += num(L.s, 0) * w; r += num(L.r, 0) * w;
        if (num(L.spin, 0)) r += 360 * clock / num(L.spin, 0);
      }
      v.g.setAttribute("transform", "translate(" + x + " " + y + ") rotate(" + r + ") scale(" + s + ")");
      v.g.setAttribute("opacity", c.o);
    });
    st.parts.forEach(function (v) {
      var c = v.cur, a = swing[v.p.of] || 0, q = Math.cos(phase);
      if (v.dots) {
        var n = v.dots.length, len = v.way && v.way.getTotalLength(), area = String(v.p.area || "0 0 60 60").split(" ").map(Number);
        var shift = v.p.mode === "flow" ? clock * 0.12 * c.run : Math.cos(phase) * 0.09 * c.a * c.run;
        v.dots.forEach(function (dot, i) {
          var at;
          if (v.way) at = v.way.getPointAtLength((((i / n + shift) % 1) + 1) % 1 * len);
          else {
            /* no path: particles wander inside the area, faster when "a" is larger */
            var u = i * 0.618 + clock * 0.11 * c.a * c.run * (1 + i % 3), h = i * 0.414 + clock * 0.13 * c.a * c.run * (1 + i % 2);
            at = { x: area[0] + area[2] * Math.abs(u % 2 - 1), y: area[1] + area[3] * Math.abs(h % 2 - 1) };
          }
          dot.setAttribute("cx", at.x); dot.setAttribute("cy", at.y);
        });
      }
      if (v.plus) {
        v.plus.textContent = q > 0 ? "+" : "\u2212"; v.minus.textContent = q > 0 ? "\u2212" : "+";
        v.plus.setAttribute("opacity", Math.abs(q) * a); v.minus.setAttribute("opacity", Math.abs(q) * a);
      }
      if (v.glow) v.glow.setAttribute("opacity", 0.45 * Math.pow(Math.sin(phase) * a, 2));
    });
    return busy || st.waiting;
  }

  function watch(sr, lesson) {
    var frame = 0, last = 0, clock = 0, count = 0;
    function playing() { return !!sr.querySelector('.main[aria-label="pause"]'); }
    function stages() {
      return Array.prototype.map.call(lesson.querySelectorAll("[data-stage]"), function (g) {
        if (!g.wtStage) {
          var def = defs[g.getAttribute("data-stage")], id = "wtshine" + (++count), named = {};
          var grad = el("linearGradient", { id: id, x1: 0, y1: 0, x2: 0, y2: 1 }, el("defs", {}, g));
          [[0, "#fff", 0.4], [0.5, "#fff", 0], [1, "#000", 0.35]].forEach(function (s) { el("stop", { offset: s[0], "stop-color": s[1], "stop-opacity": s[2] }, grad); });
          var st = g.wtStage = { def: def, pic: g.closest(".pic"), art: g.ownerSVGElement };
          st.probe = stroke("M0 0", "none", g);
          /* in=PARENT makes joints: a child moves and turns with its parent */
          st.parts = def.parts.map(function (p) { var v = make(p, named[p["in"]] ? named[p["in"]].inner : g, id); named[p.name] = v; return v; });
        }
        return g.wtStage;
      });
    }
    /* about 30 frames a second, only while a stage is on screen */
    function loop(now) {
      frame = 0;
      var dt = last ? (now - last) / 1000 : 0.04;
      if (dt < 0.03) { frame = requestAnimationFrame(loop); return; }
      last = now;
      var live = playing(), more = false;
      if (live) clock += Math.min(0.1, dt);
      stages().forEach(function (st) {
        if (st.pic.classList.contains("off") || st.pic.closest(".ahead")) return;
        if (step(st, lesson, clock, live ? Math.min(1, dt * 4) : 1) && live) more = true;
      });
      if (more) frame = requestAnimationFrame(loop); else last = 0;
    }
    function kick() { if (!frame) frame = requestAnimationFrame(loop); }
    new MutationObserver(function (changes) {
      changes.forEach(function (c) {
        Array.prototype.forEach.call(c.addedNodes, function (n) {
          if (n.nodeType === 1 && n.classList.contains("emoji") && n.textContent.indexOf("stage:") === 0) n.style.setProperty("display", "none", "important");
        });
      });
      stages(); kick();
    }).observe(lesson, { childList: true, subtree: true, attributes: true, attributeFilter: ["class"] });
    var main = sr.querySelector(".main");
    if (main) new MutationObserver(kick).observe(main, { attributes: true, attributeFilter: ["aria-label"] });
  }

  root.wtLectureInit = function (src) {
    init(compile(src));
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    var lesson = sr && sr.querySelector(".lesson");
    if (!lesson || lesson === watched) return;
    watched = lesson;
    watch(sr, lesson);
  };
})(typeof window === "undefined" ? globalThis : window);
