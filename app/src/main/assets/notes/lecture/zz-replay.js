/* Clean replay: nothing after the current line stays on screen, and a Restart button under the progress bar.
 * lecture.js marks later beats "ahead" (it used to fade them). They are hidden here; each one is cleared
 * and drawn again, animated, when the lecture reaches it. */
(function () {
  var root = window, init = root.wtLectureInit;
  if (!init || root.wtReplayReady) return;
  root.wtReplayReady = true;

  root.wtLectureInit = function (src) {
    init(src);
    var host = document.getElementById("wtlecture"), sr = host && host.shadowRoot;
    if (!sr || sr.querySelector(".restart")) return;
    var lesson = sr.querySelector(".lesson"), bar = sr.querySelector(".bar"), times = sr.querySelector(".times"), main = sr.querySelector(".main");
    if (!lesson || !bar || !times || !main) return;

    var css = document.createElement("style");
    css.textContent = ".stage .beat.ahead{display:none!important}.stage .times{align-items:center}" +
      ".stage .restart{border:1px solid var(--line);background:var(--dock);color:var(--ink);border-radius:16px;height:30px;padding:0 14px;margin-top:4px;font:700 12px Roboto,sans-serif}";
    sr.appendChild(css);

    /* a circle, underline or cross-out made by a later line must leave when the student jumps back */
    function sweep() {
      var last = lesson.querySelectorAll(".beat:not(.ahead)").length - 1;
      Array.prototype.forEach.call(lesson.querySelectorAll(".hand"), function (h) {
        if (h.wtAt === undefined) h.wtAt = last;
        else if (h.wtAt > last) h.remove();
      });
      Array.prototype.forEach.call(lesson.querySelectorAll(".wtline"), function (t) {
        if (!t.style.textDecoration) t.wtAt = undefined;
        else if (t.wtAt === undefined) t.wtAt = last;
        else if (t.wtAt > last) t.style.textDecoration = "";
      });
    }
    if (root.MutationObserver) new MutationObserver(sweep).observe(lesson, { childList: true, subtree: true, attributes: true, attributeFilter: ["class", "style"] });

    /* jump to the very start through the progress bar, then make sure it plays */
    function restart() {
      var x = bar.getBoundingClientRect().left;
      bar.setPointerCapture = function () {};
      ["pointerdown", "pointermove", "pointerup"].forEach(function (type) {
        bar.dispatchEvent(new PointerEvent(type, { clientX: x, pointerId: 1 }));
      });
      delete bar.setPointerCapture;
      if (main.getAttribute("aria-label") !== "pause") main.click();
    }

    var b = document.createElement("button");
    b.className = "restart";
    b.textContent = "\u21BA Restart";
    b.setAttribute("aria-label", "Restart from the beginning");
    b.onclick = function (e) { e.stopPropagation(); restart(); };
    times.insertBefore(b, times.lastChild);
  };
})();
