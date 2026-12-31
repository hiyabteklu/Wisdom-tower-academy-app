/* Polish layer, loaded after zz-live.js. Works on existing lessons; no new commands.
 * Upright serif, left aligned text; gold topics, cyan subtopics; thin smooth lines; figures built part by part
 * in time with the spoken line; labels above moving dots; glides back to an earlier figure when it is referred to. */
(function (root) {
  var init = root.wtLectureInit;
  if (root.wtPolish || !init) return;
  root.wtPolish = true;
  var watched = null, durs = [], says = [];
  var F = "'WT Tinos','Times New Roman',serif";
  var CSS = ".scroll{top:56px}" +
    ".line,.question,.tex,.pop,.title,.section,.wtline{font-family:" + F + "!important;font-style:normal!important;text-align:left!important}" +
    ".line{font-size:20px;line-height:1.55}.dash{margin-left:0}" +
    ".section{font-size:28px;font-weight:700;color:var(--gold);margin:30px 0 12px}" +
    ".title{font-size:24px;font-weight:700;color:var(--cyan);margin:24px 0 14px}.beat:first-child .title{font-size:30px;color:var(--gold)}" +
    ".title i{margin:8px 0 0;width:56px;height:3px}.pop{font-size:26px;text-shadow:none}" +
    ".pic div[style*='align-items:flex-start']{justify-content:flex-start!important}" +
    ".pic text:not([fill='#000']){paint-order:stroke;stroke:#20242a;stroke-width:2.5px;stroke-linejoin:round}.day .pic text:not([fill='#000']){stroke:#faf8f2}" +
    ".beat{animation:none!important}" +
    ".beat:not(.still) .w,.beat:not(.still) .title span,.beat:not(.still) .pop,.beat:not(.still) .pic span[style*=wtbounce]{animation-name:zzshow!important;animation-duration:.3s!important;animation-timing-function:ease-out!important}" +
    "@keyframes zzshow{from{opacity:0}}";

  /* rounds sampled curves; real corners (square waves, clipping) stay sharp */
  function smooth(d) {
    if (!/^M[-\d. ]+(L[-\d. ]+){11,}$/.test(d)) return d;
    var p = d.slice(1).split("L").map(function (s) { return s.trim().split(/\s+/).map(Number); });
    function tan(i) {
      var a = p[i - 1], b = p[i], c = p[i + 1];
      if (!a || !c) return [0, 0];
      var t = Math.abs(Math.atan2(c[1] - b[1], c[0] - b[0]) - Math.atan2(b[1] - a[1], b[0] - a[0]));
      return Math.min(t, 2 * Math.PI - t) > 0.6 ? [0, 0] : [(c[0] - a[0]) / 6, (c[1] - a[1]) / 6];
    }
    var out = "M" + p[0].join(" ");
    for (var i = 0; i + 1 < p.length; i++) {
      var m = tan(i), n = tan(i + 1), q = p[i + 1];
      out += "C" + (p[i][0] + m[0]).toFixed(2) + " " + (p[i][1] + m[1]).toFixed(2) + " " + (q[0] - n[0]).toFixed(2) + " " + (q[1] - n[1]).toFixed(2) + " " + q.join(" ");
    }
    return out;
  }
  function each(node, sel, fn) { Array.prototype.forEach.call(node.querySelectorAll(sel), fn); }

  function refine(art) {
    each(art, "[stroke-width]", function (e) {
      var w = parseFloat(e.getAttribute("stroke-width"));
      if (w <= 8) e.style.strokeWidth = Math.max(0.7, w * 0.65) + "px";
    });
    each(art, "path", function (e) { var d = e.getAttribute("d"), s = d && smooth(d); if (s !== d) e.setAttribute("d", s); });
    /* a dot waiting for its start time sits in the corner: start it mid-cycle instead */
    each(art, "animateMotion", function (m) {
      var b = parseFloat(m.getAttribute("begin")), dur = parseFloat(m.getAttribute("dur"));
      if (b > 0 && dur > 0) m.setAttribute("begin", ((b % dur) - dur).toFixed(2) + "s");
    });
  }

  function build(pic, seconds) {
    pic.style.animation = "none";
    var art = pic.querySelector("svg");
    if (!art) {
      each(pic, "span[style*=wtbounce]", function (e, i) { e.style.animationDelay = (i * Math.min(1.2, seconds / 5)).toFixed(2) + "s"; });
      return;
    }
    var parts = Array.prototype.filter.call(art.querySelectorAll("path,line,rect,circle,ellipse,polygon,polyline,text"), function (e) {
      return !e.closest("[data-scope],clipPath,defs");
    });
    var gap = seconds / Math.max(1, parts.length);
    parts.forEach(function (e, i) {
      var moving = e.querySelector("animateMotion"), at = (moving ? seconds : i * gap).toFixed(2) + "s";
      var flow = e.classList.contains("live") ? ",wtflow .7s linear " + at + " infinite" : "";
      e.style.animation = e.hasAttribute("pathLength")
        ? "wtdraw " + Math.max(0.35, gap * 1.5).toFixed(2) + "s ease-in-out " + at + " both"
        : "zzshow .35s ease-out " + at + " both" + flow;
    });
  }

  root.wtLectureInit = function (src) {
    durs = []; says = [];
    String(src).split("\n").forEach(function (raw) {
      var l = raw.trim();
      if (/^@ask\b/.test(l) || (l && l[0] !== "#" && !/^@(show|draw)\b/.test(l))) { says.push(l); durs.push(0.9 + l.length / 14); }
    });
    init(src);
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    var lesson = sr && sr.querySelector(".lesson");
    if (!lesson || lesson === watched) return;
    watched = lesson;
    var scroller = sr.querySelector(".scroll"), style = document.createElement("style");
    style.textContent = CSS;
    sr.appendChild(style);

    /* glide back to an earlier figure, unless the student is scrolling on their own */
    function lookBack(pic) {
      var live = sr.querySelector(".golive");
      if (!pic || (live && live.style.display === "block")) return;
      setTimeout(function () {
        var v = scroller.getBoundingClientRect(), r = pic.getBoundingClientRect();
        if (r.top < v.top || r.bottom > v.bottom) scroller.scrollBy({ top: r.top - v.top - Math.max(8, (v.height - r.height) / 3), behavior: "smooth" });
      }, 450);
    }
    new MutationObserver(function (changes) {
      changes.forEach(function (c) {
        Array.prototype.forEach.call(c.addedNodes, function (n) {
          if (n.nodeType !== 1) return;
          var beat = n.closest(".beat");
          if (!beat) return;
          var live = !beat.classList.contains("still"), i = beat.dataset.i !== undefined ? Number(beat.dataset.i) : Array.prototype.indexOf.call(lesson.children, beat);
          var dur = durs[i] || 4;
          if (n.classList.contains("fxov")) { refine(n); if (live) lookBack(n.closest(".pic")); }
          else if (n.classList.contains("pic")) {
            each(n, "svg", refine);
            if (live) build(n, Math.min(8, Math.max(1.5, dur * 0.8)));
          } else if (live && n.classList.contains("line")) {
            var words = n.querySelectorAll(".w"), gap = Math.min(0.18, dur * 0.6 / Math.max(1, words.length));
            Array.prototype.forEach.call(words, function (w, k) { w.style.animationDelay = (k * gap).toFixed(2) + "s"; });
            if (/\b(again|remember|recall|back to|earlier)\b/i.test(says[i] || "")) {
              var pics = lesson.querySelectorAll(".beat:not(.ahead) .pic");
              lookBack(pics[pics.length - 1]);
            }
          }
        });
      });
    }).observe(lesson, { childList: true, subtree: true });
  };
})(typeof window === "undefined" ? globalThis : window);
