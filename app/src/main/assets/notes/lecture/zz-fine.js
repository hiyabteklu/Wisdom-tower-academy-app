/* Fine lines: loads after the stage files and thins every stage drawing. Docs: docs/LECTURE_FINE.md.
 * Dots become small (radius at most 1.6), strokes become thin (about half), and the original size is kept so nothing is lost.
 * A part can still ask for a size: size= on a swarm or field, width= on a line, but the cap keeps them small. */
(function (root) {
  if (root.wtFine) return;
  var DOT = 1.6, LINE = 0.55, MINLINE = 0.8, MAXLINE = 1.8;
  function thin(host) {
    var scope = host.querySelectorAll ? host.querySelectorAll("[data-stage]") : [];
    Array.prototype.forEach.call(scope, function (g) {
      Array.prototype.forEach.call(g.querySelectorAll("circle"), function (c) {
        var r = +c.getAttribute("r");
        /* a ring or probe has no fill; only solid dots are shrunk */
        if (c.getAttribute("fill") !== "none" && r > DOT) c.setAttribute("r", DOT);
      });
      Array.prototype.forEach.call(g.querySelectorAll("path"), function (p) {
        var w = +p.getAttribute("stroke-width");
        if (!w || p.getAttribute("stroke") === "none") return;
        if (!p.hasAttribute("data-fine")) {
          p.setAttribute("data-fine", w);
          p.setAttribute("stroke-width", Math.max(MINLINE, Math.min(MAXLINE, w * LINE)).toFixed(2));
        }
      });
      Array.prototype.forEach.call(g.querySelectorAll("rect, ellipse"), function (p) {
        var w = +p.getAttribute("stroke-width");
        if (w && !p.hasAttribute("data-fine")) { p.setAttribute("data-fine", w); p.setAttribute("stroke-width", Math.max(MINLINE, Math.min(MAXLINE, w * LINE)).toFixed(2)); }
      });
    });
  }
  root.wtFine = { thin: thin, DOT: DOT };
  var init = root.wtLectureInit, timer = 0;
  if (!init) return;
  root.wtLectureInit = function (src) {
    init(src);
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    if (!sr || timer) return;
    /* about 8 times a second: dots are re-made or re-sized by the engine, so they are thinned again */
    timer = setInterval(function () {
      if (!sr.host.isConnected) { clearInterval(timer); timer = 0; return; }
      thin(sr);
    }, 120);
  };
})(typeof window === "undefined" ? globalThis : window);
