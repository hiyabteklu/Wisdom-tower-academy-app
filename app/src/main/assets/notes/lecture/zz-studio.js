/* Studio commands, loaded after zz-polish.js. Syntax: docs/LECTURE_STYLE.md. Older apps ignore them. */
(function (root) {
  var init = root.wtLectureInit, scenes = root.wtArtScenes;
  if (root.wtStudio || !init || !scenes) return;
  root.wtStudio = true;
  var made = 0, watched = null;

  function num(s, d) {
    var m = /^([\d.]+)([pnumkM]?)$/.exec(s || ""), u = { p: 1e-12, n: 1e-9, u: 1e-6, m: 1e-3, k: 1e3, M: 1e6 };
    return m && +m[1] > 0 ? +m[1] * (u[m[2]] || 1) : d;
  }
  /* waveforms are calculated from the component values, never sketched */
  function sim(spec) {
    var w = spec.trim().split(/\s+/), type = w.shift(), o = {};
    w.forEach(function (p) { var s = p.split("="); o[s[0]] = s[1]; });
    var f = num(o.f, 1000), A = num(o.vin, 1), sat = num(o.vsat, 13), R = num(o.r, 1e4), C = num(o.c, 1e-8);
    var r1 = num(o.r1, 1e4), rf = num(o.rf, 1e5), sr = num(o.sr, 0.5) * 1e6, square = o.wave === "square";
    var N = 400, dt = 1 / f / N, v = 0, a = [], b = [], i, k;
    function vin(j) { var s = Math.sin(2 * Math.PI * j / N); return A * (square ? (s >= 0 ? 1 : -1) : s); }
    function clamp(x) { return Math.max(-sat, Math.min(sat, x)); }
    /* settle first, then keep the last two periods */
    var warm = type === "lowpass" ? Math.min(200, Math.ceil(8 * R * C * f) + 2) : 2;
    for (i = 0; i < (warm + 2) * N; i++) {
      var x = vin(i + 0.5);
      if (type === "lowpass") v = x + (v - x) * Math.exp(-dt / (R * C));
      else if (type === "integrator") v -= x * dt / (R * C);
      else if (type === "slew") v += Math.max(-sr * dt, Math.min(sr * dt, x - v));
      else v = clamp(type === "inverting" ? -rf / r1 * x : type === "noninverting" ? (1 + rf / r1) * x : x);
      if (i >= warm * N) { a.push(vin(i)); b.push(v); }
    }
    if (type === "integrator") {
      var mid = (Math.max.apply(null, b) + Math.min.apply(null, b)) / 2;
      b = b.map(function (y) { return clamp(y - mid); });
    }
    var peak = b.reduce(function (m, y) { return Math.max(m, Math.abs(y)); }, 0), top = Math.max(A, peak) || 1;
    function d(list) {
      var s = "";
      for (k = 0; k < list.length; k += 4) s += (k ? "L" : "M") + (20 + 270 * k / list.length).toFixed(2) + " " + (80 - 55 * list[k] / top).toFixed(2);
      return s;
    }
    function line(p, c, wide) { return '<path d="' + p + '" fill="none" stroke="' + c + '" stroke-width="' + (wide || 2.4) + '" pathLength="100" stroke-dasharray="100"/>'; }
    function text(x, y, t, c) { return '<text x="' + x + '" y="' + y + '" fill="' + c + '" font-size="10" font-weight="700">' + t + '</text>'; }
    var ms = 2000 / f;
    return line("M20 15V145M20 80H290", "#94a3b8", 1) + line(d(a), "#fde047") + line(d(b), "#67e8f9") +
      '<path d="M20 20V140" stroke="#f9a8d4" stroke-width="1"><animateTransform attributeName="transform" type="translate" from="0 0" to="270 0" dur="5s" repeatCount="indefinite"/></path>' +
      text(24, 12, "Vin peak " + +A.toPrecision(3) + " V", "#fde047") + text(170, 12, "Vo peak " + +peak.toPrecision(3) + " V", "#67e8f9") +
      text(232, 156, +ms.toPrecision(3) + " ms", "#94a3b8");
  }

  var COL = { def: ["Definition", "#67e8f9"], example: ["Worked example", "#86efac"], mistake: ["Common mistake", "#f87171"], tip: ["Exam tip", "#fde047"] };

  function watch(lesson, scroller) {
    var target = null;
    function lastPic() { var p = lesson.querySelectorAll(".beat:not(.ahead) .pic"); return p[p.length - 1]; }
    function camera(art, to, live) {
      var from = art.getAttribute("viewBox").split(/\s+/).map(Number), t0 = null;
      art.style.overflow = "hidden";
      if (!live) return art.setAttribute("viewBox", to.join(" "));
      requestAnimationFrame(function step(t) {
        t0 = t0 || t;
        var q = Math.min(1, (t - t0) / 1100), e = q * q * (3 - 2 * q);
        art.setAttribute("viewBox", from.map(function (n, i) { return n + (to[i] - n) * e; }).join(" "));
        if (q < 1) requestAnimationFrame(step);
      });
    }
    function show(pic) {
      var live = scroller.parentNode.querySelector(".golive");
      if (live && live.style.display === "block") return;
      var v = scroller.getBoundingClientRect(), r = pic.getBoundingClientRect();
      scroller.scrollBy({ top: r.top - v.top - Math.max(8, (v.height - r.height) / 3), behavior: "smooth" });
    }
    function run(cmd, rest, node) {
      var beat = node.parentNode, live = !beat.classList.contains("still");
      if (cmd === "card") {
        var w = rest.split(/\s+/), kind = COL[w[0]] ? w.shift() : "def", c = document.createElement("div"), body = document.createElement("div");
        c.style.cssText = "border-left:3px solid " + COL[kind][1] + ";padding:4px 0 4px 12px;margin:0 0 22px;text-align:left;font:19px/1.5 'WT Tinos',serif";
        c.innerHTML = '<b style="color:' + COL[kind][1] + '">' + COL[kind][0] + "</b>";
        try { body.innerHTML = root.WTRich.render(w.join(" ")); } catch (e) { body.textContent = w.join(" "); }
        c.appendChild(body);
        return beat.insertBefore(c, node);
      }
      if (cmd === "back") {
        var pics = lesson.querySelectorAll(".beat:not(.ahead) .pic");
        for (var i = pics.length - 1; i >= 0; i--) if (pics[i].textContent.toLowerCase().indexOf(rest.toLowerCase()) >= 0) { target = pics[i]; break; }
        if (target && live) show(target);
        return;
      }
      var pic = target || lastPic(), art = pic && pic.querySelector("svg");
      if (!art) return;
      if (!art.getAttribute("data-vb")) art.setAttribute("data-vb", art.getAttribute("viewBox"));
      var p = rest.split(/\s+/), n = p.map(Number);
      if (live) show(pic);
      if (cmd === "cam") {
        var to = rest === "reset" ? art.getAttribute("data-vb").split(/\s+/).map(Number) : n.slice(0, 4);
        if (to.length === 4 && to.every(isFinite) && to[2] > 0 && to[3] > 0) camera(art, to, live);
      } else if (cmd === "call" && n.slice(0, 4).every(isFinite) && p.length > 4) {
        var g = document.createElementNS("http://www.w3.org/2000/svg", "g");
        g.innerHTML = '<circle cx="' + n[0] + '" cy="' + n[1] + '" r="2.5" fill="#fde047"/><path d="M' + n[0] + " " + n[1] + "L" + n[2] + " " + n[3] + '" stroke="#fde047" stroke-width="1"/>' +
          '<text x="' + n[2] + '" y="' + (n[3] - 3) + '" text-anchor="' + (n[2] > 150 ? "end" : "start") + '" fill="#fde047" font-size="10" font-weight="700"></text>';
        g.lastChild.textContent = p.slice(4).join(" ");
        if (live) g.style.animation = "zzshow .5s ease-out both";
        art.appendChild(g);
      }
    }
    new MutationObserver(function (changes) {
      changes.forEach(function (c) {
        Array.prototype.forEach.call(c.addedNodes, function (node) {
          if (node.nodeType !== 1) return;
          if (node.classList.contains("pic")) target = null;
          var m = node.classList.contains("emoji") && /^zz:(\w+)\s+(.*)$/.exec(node.textContent);
          if (!m) return;
          node.style.setProperty("display", "none", "important");
          run(m[1], m[2].trim(), node);
        });
      });
    }).observe(lesson, { childList: true, subtree: true });
  }

  root.wtLectureInit = function (src) {
    init(String(src)
      .replace(/^[ \t]*#@sim[ \t]+(.+?)[ \t\r]*$/gm, function (m, spec) {
        var name = "sim-" + (++made);
        scenes[name] = function () { return sim(spec); };
        return "#@art " + name;
      })
      .replace(/^[ \t]*#@(cam|call|back|card)[ \t]+(.+?)[ \t\r]*$/gm, "#@emoji zz:$1 $2"));
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    var lesson = sr && sr.querySelector(".lesson");
    if (!lesson || lesson === watched) return;
    watched = lesson;
    watch(lesson, sr.querySelector(".scroll"));
  };
})(typeof window === "undefined" ? globalThis : window);
