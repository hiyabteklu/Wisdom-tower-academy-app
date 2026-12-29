/* Stage engine: parts keep their identity and move, morph and swarm in step with the voice.
 * #@stage ID, then "#@part NAME KIND key=value" lines, then "#@do ID verb part key=value ; ...". Docs: docs/LECTURE_STAGE.md.
 * Lesson text never becomes markup: every element is made with DOM calls from checked values. */
(function (root) {
  var init = root.wtLectureInit, scenes = root.wtArtScenes;
  if (root.wtStage || !init || !scenes) return;
  root.wtStage = true;
  var NS = "http://www.w3.org/2000/svg", defs = {}, made = 0, watched = null;
  var COL = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", violet: "#c4b5fd", white: "#e2e8f0", grey: "#94a3b8" };
  var PATH = /^[MmLlHhVvCcSsQqTtAaZz0-9 .,\-]+$/;

  function args(s) {
    var o = { _: [] }, re = /(\w+)=("[^"]*"|\S+)|(\S+)/g, m;
    while ((m = re.exec(s))) if (m[1]) o[m[1]] = m[2].replace(/^"|"$/g, ""); else o._.push(m[3]);
    return o;
  }
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function compile(src) {
    var out = [], stage = null;
    String(src).split("\n").forEach(function (raw) {
      var l = raw.trim(), m;
      if ((m = l.match(/^#@stage\s+(\w+)/))) {
        var key = "stage-" + (++made);
        stage = defs[key] = { id: m[1], parts: [] };
        scenes[key] = function () { return '<g data-scope="stage" data-stage="' + key + '"></g>'; };
        out.push("#@art " + key);
      } else if (stage && (m = l.match(/^#@part\s+(\w+)\s+(\w+)\s*(.*)$/))) {
        var p = args(m[3]); p.name = m[1]; p.kind = m[2]; stage.parts.push(p);
      } else if ((m = l.match(/^#@do\s+(\w+)\s+(.*)$/))) out.push("#@emoji stage:" + m[1] + " " + m[2]);
      else out.push(raw);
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
  function words(t, x, y, c, g) { var e = el("text", { x: x, y: y, fill: c, "font-size": 12, "font-weight": 700, "text-anchor": "middle" }, g); e.textContent = t; return e; }
  function safe(d) { return d && PATH.test(d) ? d : "M0 0"; }

  function make(p, art) {
    var g = el("g", {}, art), c = COL[p.color] || COL.white, v = { p: p, g: g };
    if (p.kind === "path") v.line = stroke(safe(p.d), c, g);
    else if (p.kind === "box") { var w = num(p.w, 70), h = num(p.h, 26); el("rect", { x: -w / 2, y: -h / 2, width: w, height: h, rx: 6, fill: "none", stroke: c, "stroke-width": 3 }, g); }
    else if (p.kind === "tri") el("path", { d: "M-22 -28L28 0L-22 28Z", fill: "#155e75", stroke: c, "stroke-width": 3 }, g);
    else if (p.kind === "cap") {
      stroke("M-18 -8H18M-18 8H18", c, g, 4);
      v.plus = words("+", -27, -6, COL.gold, g); v.minus = words("\u2212", -27, 17, COL.gold, g);
    } else if (p.kind === "coil") {
      v.glow = el("ellipse", { rx: 20, ry: 32, fill: COL.cyan, opacity: 0 }, g);
      stroke("M0 -24q16 6 0 12q16 6 0 12q16 6 0 12q16 6 0 12", c, g);
    } else if (p.kind === "swarm") {
      v.way = stroke(safe(p.on), "none", g); v.dots = [];
      for (var i = 0; i < Math.min(30, num(p.n, 12)); i++) v.dots.push(el("circle", { r: 3, fill: c }, g));
    }
    if (p.label) words(p.label, num(p.lx, 0), num(p.ly, 4), c, g);
    return v;
  }
  function points(d, probe) {
    probe.setAttribute("d", safe(d));
    var n = probe.getTotalLength(), list = [];
    for (var i = 0; i <= 64; i++) { var q = probe.getPointAtLength(n * i / 64); list.push([q.x, q.y]); }
    return list;
  }
  function join(list) { return list.map(function (q, i) { return (i ? "L" : "M") + q[0].toFixed(1) + " " + q[1].toFixed(1); }).join(""); }

  /* what every part should look like now: the start, then each action on screen, in order */
  function target(st, lesson, clock) {
    var T = {}, focus = "";
    st.def.parts.forEach(function (p) {
      T[p.name] = { x: num(p.x, 0), y: num(p.y, 0), s: num(p.s, 1), a: num(p.a, 1), o: p.hidden === "1" ? 0 : 1, run: 0, d: p.d };
    });
    var head = "stage:" + st.def.id + " ";
    Array.prototype.forEach.call(lesson.querySelectorAll(".beat:not(.ahead) .emoji"), function (node) {
      if (node.textContent.indexOf(head) !== 0 || !(st.pic.compareDocumentPosition(node) & 4)) return;
      if (node.wtAt === undefined) node.wtAt = node.closest(".still") ? -1e9 : clock;
      node.textContent.slice(head.length).split(";").forEach(function (item) {
        var o = args(item.trim()), verb = o._[0], name = o._[1], t = T[name];
        if (clock - node.wtAt < num(o.after, 0)) { st.waiting = true; return; }
        if (verb === "focus") focus = name || "";
        else if (!t) return;
        else if (verb === "show") t.o = 1;
        else if (verb === "hide") t.o = 0;
        else if (verb === "run" || verb === "stop") t.run = verb === "run" ? 1 : 0;
        else if (verb === "to") { ["x", "y", "s", "a"].forEach(function (k) { t[k] = num(o[k], t[k]); }); if (o.d) t.d = o.d; }
      });
    });
    st.def.parts.forEach(function (p) { if (focus && focus.split(",").indexOf(p.group) < 0) T[p.name].o *= 0.2; });
    return T;
  }

  /* one step of one stage; answers true while something is still on its way */
  function step(st, lesson, clock, ease) {
    st.waiting = false;
    var T = target(st, lesson, clock), busy = false, swing = {};
    var phase = clock * 2.4;
    st.parts.forEach(function (v) {
      var t = T[v.p.name], c = v.cur || (v.cur = { x: t.x, y: t.y, s: t.s, a: t.a, o: t.o, run: t.run });
      ["x", "y", "s", "a", "o", "run"].forEach(function (k) {
        c[k] += (t[k] - c[k]) * ease;
        if (Math.abs(t[k] - c[k]) > 0.01) busy = true; else c[k] = t[k];
      });
      if (v.p.kind === "swarm") swing[v.p.name] = c.a * c.run;
      if (v.line) {
        if (v.d === undefined) v.d = v.p.d;
        if (t.d !== v.d) { v.from = v.to && v.k < 1 ? v.now : points(v.d, st.probe); v.to = points(t.d, st.probe); v.d = t.d; v.k = 0; }
        if (v.to && v.k < 1) {
          v.k = Math.min(1, v.k + ease / 3); busy = true;
          v.now = v.from.map(function (q, i) { return [q[0] + (v.to[i][0] - q[0]) * v.k, q[1] + (v.to[i][1] - q[1]) * v.k]; });
          v.line.setAttribute("d", join(v.now));
        }
      }
    });
    st.parts.forEach(function (v) {
      var c = v.cur, a = swing[v.p.of] || 0;
      v.g.setAttribute("transform", "translate(" + c.x + " " + c.y + ") scale(" + c.s + ")");
      v.g.setAttribute("opacity", c.o);
      if (v.dots) {
        /* "swing": charge sloshes to and fro. "flow": it goes one way round. */
        var len = v.way.getTotalLength(), shift = v.p.mode === "flow" ? clock * 0.12 * c.run : Math.cos(phase) * 0.09 * c.a * c.run;
        v.dots.forEach(function (dot, i) {
          var q = v.way.getPointAtLength((((i / v.dots.length + shift) % 1) + 1) % 1 * len);
          dot.setAttribute("cx", q.x); dot.setAttribute("cy", q.y);
        });
      }
      if (v.plus) {
        var q = Math.cos(phase);
        v.plus.textContent = q > 0 ? "+" : "\u2212"; v.minus.textContent = q > 0 ? "\u2212" : "+";
        v.plus.setAttribute("opacity", Math.abs(q) * a); v.minus.setAttribute("opacity", Math.abs(q) * a);
      }
      if (v.glow) v.glow.setAttribute("opacity", 0.45 * Math.pow(Math.sin(phase) * a, 2));
    });
    return busy || st.waiting;
  }

  function watch(sr, lesson) {
    var frame = 0, last = 0, clock = 0;
    function playing() { return !!sr.querySelector('.main[aria-label="pause"]'); }
    function stages() {
      return Array.prototype.map.call(lesson.querySelectorAll("[data-stage]"), function (g) {
        if (!g.wtStage) {
          var def = defs[g.getAttribute("data-stage")];
          g.ownerSVGElement.setAttribute("viewBox", "0 0 300 220");
          var st = g.wtStage = { def: def, pic: g.closest(".pic") };
          st.probe = stroke("M0 0", "none", g);
          st.parts = def.parts.map(function (p) { return make(p, g); });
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
        if (step(st, lesson, clock, live ? Math.min(1, dt * 5) : 1) && live) more = true;
        else if (live && st.parts.some(function (v) { return v.cur.run > 0; })) more = true;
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
