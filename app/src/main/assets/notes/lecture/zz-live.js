/* Live drawing. Loaded last (sorted name), so it only adds to the player and overrides signals.plot.
 * 1. signals.plot is an oscilloscope: the beam sweeps left to right in real time.
 * 2. Drawings are built stroke by stroke, the current starts after the wiring, and no whole-picture entrance. */
(function (root) {
  if (root.wtLive || !root.wtKit) return;
  root.wtLive = true;
  var made = 0;
  var COLOR = { sine: "#39ff88", square: "#ffe600", triangle: "#00e5ff", ramp: "#ff5ecb" };
  var NAME = { ramp: "SAWTOOTH" };

  /* corners of the wave as [periods, value]; straight edges stay perfectly sharp */
  function corners(shape, n) {
    var p = [], k, a, b, v, u, m;
    if (shape === "square") {
      for (k = 0; k / 2 < n; k++) { v = k % 2 ? -1 : 1; p.push([k / 2, v], [Math.min(n, (k + 1) / 2), v]); }
    } else if (shape === "triangle") {
      p.push([0, 0]);
      for (k = 0, a = 0.25; a < n; k++, a += 0.5) p.push([a, k % 2 ? -1 : 1]);
      u = ((n % 1) + 1) % 1;
      p.push([n, u < 0.25 ? 4 * u : u < 0.75 ? 2 - 4 * u : 4 * u - 4]);
    } else if (shape === "ramp") {
      for (k = 0; k < n; k++) { b = Math.min(n, k + 1); p.push([k, -1], [b, -1 + 2 * (b - k)]); }
    } else if (shape === "step") p = [[0, 0], [n * 0.2, 0], [n * 0.2, 1], [n, 1]];
    else if (shape === "impulse") p = [[0, 0], [n / 2, 0], [n / 2, 1], [n / 2, 0], [n, 0]];
    else {
      m = Math.max(48, Math.ceil(48 * n));
      for (k = 0; k <= m; k++) { u = k / m; p.push([u * n, shape === "exp" ? Math.exp(-3 * u) : Math.sin(u * n * 2 * Math.PI)]); }
    }
    return p;
  }

  root.wtKit("signals.plot", function (items, o) {
    var shape = o.shape || "sine", n = +o.cycles > 0 ? +o.cycles : 2, A = o.amp === undefined ? 1 : +o.amp;
    var color = COLOR[shape] || "#39ff88", id = "wtscope" + (++made), sweep = 3, i;
    var pts = corners(shape, n).map(function (c) {
      return [14 + 272 * c[0] / n, 80 - 48 * c[1] * A / Math.max(1, Math.abs(A))];
    });
    var len = [0];
    for (i = 1; i < pts.length; i++) len.push(len[i - 1] + Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]));
    var total = len[len.length - 1] || 1;
    var d = pts.map(function (q, j) { return (j ? "L" : "M") + q[0].toFixed(2) + " " + q[1].toFixed(2); }).join("");
    /* the beam is timed by x (time), not by the length of the line */
    var times = pts.map(function (q) { return Math.min(1, Math.max(0, (q[0] - 14) / 272)).toFixed(4); });
    var places = len.map(function (l) { return (l / total).toFixed(4); });
    times[0] = places[0] = "0";
    times[times.length - 1] = places[places.length - 1] = "1";
    var grid = "";
    for (i = 0; i <= 10; i++) grid += "M" + (14 + i * 27.2) + " 16V144";
    for (i = 0; i <= 8; i++) grid += "M14 " + (16 + i * 16) + "H286";
    var rep = 'dur="' + sweep + 's" repeatCount="indefinite"';
    function trace(extra) { return '<path d="' + d + '" fill="none" stroke="' + color + '" stroke-linejoin="round" ' + extra + '/>'; }
    return '<g data-scope="1" data-part="signal"><rect x="8" y="6" width="284" height="150" rx="10" fill="#03110b" stroke="#2f5d4a" stroke-width="2"/>' +
      '<path d="' + grid + '" fill="none" stroke="#17392b" stroke-width=".7"/><path d="M14 80H286M150 16V144" fill="none" stroke="#2f6b52" stroke-width="1"/>' +
      '<clipPath id="' + id + '"><rect x="12" y="8" width="0" height="146"><animate attributeName="width" from="0" to="276" ' + rep + '/></rect></clipPath>' +
      trace('stroke-width="1.6" opacity=".22"') +
      '<g clip-path="url(#' + id + ')">' + trace('stroke-width="6" opacity=".25"') + trace('stroke-width="2"') + '</g>' +
      '<circle r="3.5" fill="#f4fff9"><animateMotion path="' + d + '" keyTimes="' + times.join(";") + '" keyPoints="' + places.join(";") + '" calcMode="linear" ' + rep + '/></circle>' +
      '<text x="18" y="13.5" font-size="8" font-weight="700" fill="' + color + '">CH1  ' + (NAME[shape] || shape.toUpperCase()).replace(/[^A-Z ]/g, "") + '</text></g>';
  });

  /* ---- build every drawing one stroke after another ---- */
  function show(el, at, more) { el.style.animation = "wtshow .25s linear " + at.toFixed(2) + "s both" + (more || ""); }
  function live(pic) {
    if (!pic.isConnected || pic.closest(".still")) return;
    var art = pic.querySelector("svg");
    if (!art) return;
    pic.style.animation = "none";
    var all = Array.prototype.filter.call(art.querySelectorAll("path,text,circle"), function (e) { return !e.closest("[data-scope],clipPath"); });
    var strokes = all.filter(function (e) { return e.hasAttribute("pathLength"); }).length;
    if (!strokes) return;
    var step = Math.min(0.45, 5.5 / strokes), end = strokes * step + 0.3, i = 0;
    all.forEach(function (e) {
      var tag = e.tagName.toLowerCase();
      if (tag === "path" && e.hasAttribute("pathLength")) {
        e.style.animation = "wtdraw " + Math.max(0.35, step * 1.3).toFixed(2) + "s linear " + (i++ * step).toFixed(2) + "s both";
      } else if (tag === "path") {
        if (e.getAttribute("fill") && e.getAttribute("fill") !== "none") return;
        show(e, end, e.classList.contains("live") ? ",wtflow .7s linear infinite" : "");
      } else if (tag === "circle" && e.querySelector("animateMotion")) show(e, end);
      else show(e, i * step);
    });
  }

  var init = root.wtLectureInit, watched = null;
  if (!init) return;
  root.wtLectureInit = function (src) {
    init(src);
    var host = document.getElementById("wtlecture");
    var lesson = host && host.shadowRoot && host.shadowRoot.querySelector(".lesson");
    if (!lesson || lesson === watched) return;
    watched = lesson;
    var style = document.createElement("style");
    style.textContent = "@keyframes wtshow{from{opacity:0}to{opacity:1}}";
    host.shadowRoot.appendChild(style);
    new MutationObserver(function (changes) {
      changes.forEach(function (c) {
        Array.prototype.forEach.call(c.addedNodes, function (n) { if (n.nodeType === 1 && n.classList.contains("pic")) live(n); });
      });
    }).observe(lesson, { childList: true, subtree: true });
  };
})(typeof window === "undefined" ? globalThis : window);
