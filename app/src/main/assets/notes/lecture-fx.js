/* Lecture effects, loaded after lecture.js by LectureHost. Older app versions ignore these commands.
 *
 * "#@fx item ; item"  builds a new animated scene, canvas 300x160.
 * "#@on item ; item"  draws over the LAST drawing, in that drawing's own coordinates. Each "#@on" replaces the one before.
 *                     Put it just above the spoken line it belongs to. Extra items: "focus n" (keep card / row n, dim the
 *                     others, for flow, table and versus drawings) and "clear".
 * "#@emoji 🤔"        big, fades away, and adds a short thinking pause after that spoken line.
 * Quiz questions (@ask) are centred with a circling gold border and the rest dims until an answer or the play button.
 *
 * Items appear one after another. [c] is an optional colour: gold cyan pink green red violet orange white grey.
 *   line|arrow|flow x1 y1 x2 y2 [c]        curve x1 y1 cx cy x2 y2 [c]     path [c] SVG-path-data
 *   box x y w h [c] [label]                bar x y w h [c] [label]         (bar grows upward, y is its base)
 *   text x y [c] words                     pop x y [c] words               emoji x y symbol
 *   ring x y r [c]   (pulsing highlight)   mark x y w h [c]  (blinking highlighter)
 *   spot x y r       (dims all else)       spin x y r [c]                  orbit x y r [c]
 *   point x1 y1 x2 y2 ...  (a hand visits each spot)     move [c] seconds SVG-path-data  (dot runs along it)
 *   current [c] SVG-path-data  (a stream of charges)     signal x y width amp cycles [c]  (travelling wave)
 *   wait seconds */
(function () {
  if (window.wtFxReady || !window.wtLectureInit || !window.wtArtScenes) return;
  window.wtFxReady = true;
  var C = { gold: "#fde047", cyan: "#67e8f9", pink: "#f9a8d4", green: "#86efac", red: "#f87171", violet: "#c4b5fd", orange: "#fdba74", white: "#e2e8f0", grey: "#94a3b8" };
  var PATH = /^[MmLlHhVvCcSsQqTtAaZz0-9 .,\-]+$/;
  var COUNT = { line: 4, arrow: 4, flow: 4, curve: 6, path: 0, box: 4, bar: 4, text: 2, pop: 2, emoji: 2, ring: 3, mark: 4, spot: 3, spin: 3, orbit: 3, move: 0, current: 0, signal: 5, wait: 1 };

  function esc(s) { return s.replace(/&/g, "&amp;").replace(/</g, "&lt;"); }
  function css(name, dur, delay, more) {
    return ' style="animation:' + name + " " + dur + "s ease-out " + delay.toFixed(2) + "s both" + (more || "") + ';transform-box:fill-box;transform-origin:center"';
  }
  function stroke(d, c, delay, w) {
    return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="' + (w || 2.4) + '" stroke-linecap="round" stroke-linejoin="round" pathLength="100" stroke-dasharray="100"' + css("wtdraw", 0.6, delay) + "/>";
  }
  function words(x, y, t, c, size, delay, anim) {
    return '<text x="' + x + '" y="' + y + '" fill="' + c + '" font-size="' + size + '" font-weight="800" text-anchor="middle"' + css(anim || "wtin", 0.45, delay) + ">" + esc(t) + "</text>";
  }
  function loop(d, dur, delay) {
    return '<animateMotion path="' + d + '" dur="' + dur + 's" begin="' + delay.toFixed(2) + 's" repeatCount="indefinite"/>';
  }
  function circlePath(r) { return "M" + -r + " 0a" + r + " " + r + " 0 1 0 " + 2 * r + " 0a" + r + " " + r + " 0 1 0 " + -2 * r + " 0"; }

  function scene(spec) {
    var out = "", t = 0;
    spec.split(";").forEach(function (item) {
      var w = item.trim().split(/\s+/), k = w.shift();
      if (k === "point") {
        var n = w.map(Number).filter(function (x) { return !isNaN(x); });
        if (n.length < 2) return;
        var d = "M" + n[0] + " " + n[1];
        for (var i = 2; i + 1 < n.length; i += 2) d += "L" + n[i] + " " + n[i + 1];
        out += '<text font-size="22" text-anchor="middle" y="20"' + css("wtin", 0.3, t) + ">\uD83D\uDC46" + loop(d, Math.max(2, n.length * 0.7), 0) + "</text>";
        t += 0.6;
        return;
      }
      if (!COUNT.hasOwnProperty(k)) return;
      var v = w.splice(0, COUNT[k]).map(Number);
      if (v.length < COUNT[k] || v.some(isNaN)) return;
      var c = C.hasOwnProperty(w[0]) ? C[w.shift()] : C.white;
      var x = v[0], y = v[1], rest = w.join(" ");
      if (k === "wait") { t += x; return; }
      if (k === "line") out += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3], c, t);
      else if (k === "arrow") {
        var a = Math.atan2(v[3] - y, v[2] - x), tipAt = function (s) { return (v[2] - 9 * Math.cos(a + s)).toFixed(1) + " " + (v[3] - 9 * Math.sin(a + s)).toFixed(1); };
        out += stroke("M" + x + " " + y + "L" + v[2] + " " + v[3] + "M" + tipAt(0.5) + "L" + v[2] + " " + v[3] + "L" + tipAt(-0.5), c, t);
      } else if (k === "flow") out += '<path class="live" d="M' + x + " " + y + "L" + v[2] + " " + v[3] + '" fill="none" stroke="' + c + '" stroke-width="3" stroke-dasharray="8 6"/>';
      else if (k === "curve") out += stroke("M" + x + " " + y + "Q" + v[2] + " " + v[3] + " " + v[4] + " " + v[5], c, t);
      else if (k === "path") { if (!PATH.test(rest)) return; out += stroke(rest, c, t); }
      else if (k === "box") out += stroke("M" + x + " " + y + "h" + v[2] + "v" + v[3] + "h" + -v[2] + "Z", c, t) + words(x + v[2] / 2, y + v[3] / 2 + 4, rest, c, 12, t + 0.3);
      else if (k === "bar") out += '<rect x="' + x + '" y="' + (y - v[3]) + '" width="' + v[2] + '" height="' + v[3] + '" rx="4" fill="' + c + '" opacity=".75"' + css("wtzoom", 0.7, t) + "/>" + words(x + v[2] / 2, y + 13, rest, c, 11, t);
      else if (k === "text") out += words(x, y, rest, c, 12, t);
      else if (k === "pop") out += words(x, y, rest, c, 22, t, "wtslam");
      else if (k === "emoji") out += words(x, y, rest, c, 30, t, "wtbounce");
      else if (k === "ring") out += '<circle cx="' + x + '" cy="' + y + '" r="' + v[2] + '" fill="none" stroke="' + c + '" stroke-width="3"' + css("wtzoom", 0.4, t, ",wtpulse 1s ease-in-out " + (t + 0.4).toFixed(2) + "s infinite") + "/>";
      else if (k === "mark") out += '<rect x="' + x + '" y="' + y + '" width="' + v[2] + '" height="' + v[3] + '" rx="4" fill="' + c + '" opacity=".25"' + css("wtin", 0.4, t) + '><animate attributeName="opacity" values=".12;.4;.12" dur="1.4s" repeatCount="indefinite"/></rect>';
      else if (k === "spot") out += '<path fill="#000" opacity=".6" fill-rule="evenodd" d="M-20 -20H320V260H-20ZM' + (x - v[2]) + " " + y + "a" + v[2] + " " + v[2] + " 0 1 0 " + 2 * v[2] + " 0a" + v[2] + " " + v[2] + " 0 1 0 " + -2 * v[2] + ' 0"' + css("wtin", 0.5, t) + "/>";
      else if (k === "spin") out += '<g transform="translate(' + x + " " + y + ')"><circle r="' + v[2] + '" fill="none" stroke="' + c + '" stroke-width="4" stroke-dasharray="10 7"><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="3s" repeatCount="indefinite"/></circle></g>';
      else if (k === "orbit") out += '<g transform="translate(' + x + " " + y + ')"><circle r="' + v[2] + '" fill="none" stroke="' + C.grey + '" opacity=".5"/><circle r="5" fill="' + c + '">' + loop(circlePath(v[2]), 2.5, t) + "</circle></g>";
      else if (k === "move") {
        var dur = parseFloat(w.shift()) || 2, p = w.join(" ");
        if (!PATH.test(p)) return;
        out += '<circle r="5" fill="' + c + '"' + css("wtin", 0.2, t) + ">" + loop(p, dur, t) + "</circle>";
      } else if (k === "current") {
        if (!PATH.test(rest)) return;
        out += '<path d="' + rest + '" fill="none" stroke="' + c + '" opacity=".35" stroke-width="2"/>';
        for (var j = 0; j < 5; j++) out += '<circle r="3.5" fill="' + c + '">' + loop(rest, 2.5, j * 0.5) + "</circle>";
      } else if (k === "signal") {
        var width = v[2], amp = v[3], cycles = Math.max(0.5, v[4]), len = width / cycles, wave = "";
        for (var s = 0; s <= width + len; s += 3) wave += (s ? "L" : "M") + (x + s) + " " + (y - amp * Math.sin(s / len * 2 * Math.PI)).toFixed(1);
        var id = "wtclip" + Math.round(Math.random() * 1e9);
        out += '<clipPath id="' + id + '"><rect x="' + x + '" y="' + (y - amp - 3) + '" width="' + width + '" height="' + (2 * amp + 6) + '"/></clipPath><g clip-path="url(#' + id + ')"><path d="' + wave + '" fill="none" stroke="' + c + '" stroke-width="2.4"><animateTransform attributeName="transform" type="translate" from="0 0" to="' + -len + ' 0" dur="1.2s" repeatCount="indefinite"/></path></g>';
      }
      t += 0.25;
    });
    return out;
  }

  /* ---- working on what is already on the screen ---- */
  var lesson = null, scroller = null, tip = null, think = false, quiz = null;

  function overlay(spec) {
    var pics = lesson.querySelectorAll(".pic"), pic = pics[pics.length - 1];
    if (!pic) return;
    Array.prototype.forEach.call(lesson.querySelectorAll(".fxov"), function (g) { g.remove(); });
    var cards = pic.querySelectorAll('span[style*="wtbounce"],tr,div[style*="flex:1;border"]');
    Array.prototype.forEach.call(cards, function (e) { e.style.opacity = ""; e.style.outline = ""; });
    var focus = spec.match(/(?:^|;)\s*focus\s+(\d+)/);
    if (focus && cards.length) Array.prototype.forEach.call(cards, function (e, i) {
      var on = i === Number(focus[1]) - 1;
      /* the entry animation holds opacity, so it is removed first */
      e.style.animation = "none";
      e.style.opacity = on ? "1" : ".25";
      e.style.outline = on ? "3px solid #fde047" : "";
    });
    var art = pic.querySelector("svg");
    if (!art) return;
    var g = document.createElementNS("http://www.w3.org/2000/svg", "g");
    g.setAttribute("class", "fxov");
    g.innerHTML = scene(spec);
    art.appendChild(g);
  }

  /* keep the newest thing a little below the middle, without pushing the drawing being explained off the top;
   * an open quiz is put in the middle */
  function aim(original) {
    return function (options) {
      var target = quiz && quiz.isConnected ? quiz : tip;
      if (!target || !target.isConnected) return original(options);
      var h = scroller.clientHeight, base = scroller.getBoundingClientRect().top - scroller.scrollTop;
      var box = target.getBoundingClientRect(), bottom = box.bottom - base, want = bottom - h * 0.62;
      if (target === quiz) {
        want = box.top - base - Math.max(60, (h - box.height) / 2);
      } else {
        var pics = lesson.querySelectorAll(".beat:not(.ahead) .pic"), pic = pics[pics.length - 1];
        if (pic) {
          var top = pic.getBoundingClientRect().top - base;
          if (bottom - top <= h - 90) want = Math.min(want, top - 60);
        }
        want = Math.max(want, bottom - h + 90);
      }
      original({ top: Math.max(0, want), behavior: "smooth" });
    };
  }

  /* the quiz spotlight: question and choices in one frame, the rest of the screen dimmed */
  function clearQuiz() {
    if (quiz) quiz.classList.remove("on");
    quiz = null;
  }
  function frameQuiz(choices) {
    var question = choices.previousElementSibling;
    if (!question || !question.classList.contains("question")) return;
    clearQuiz();
    var frame = document.createElement("div");
    frame.className = "wtquiz on";
    choices.parentNode.insertBefore(frame, question);
    frame.appendChild(question);
    frame.appendChild(choices);
    frame.insertAdjacentHTML("beforeend", '<svg class="ring" aria-hidden="true"><rect pathLength="100" rx="18"/></svg>');
    quiz = tip = frame;
    requestAnimationFrame(function () { scroller.scrollTo({}); });
  }

  function seen(node) {
    if (node.nodeType !== 1 || !node.parentNode || !node.parentNode.classList || !node.parentNode.classList.contains("beat")) return;
    if (node.classList.contains("wtquiz")) return;
    if (!node.classList.contains("emoji")) {
      if (node.classList.contains("choices")) { frameQuiz(node); return; }
      if (!node.classList.contains("question")) clearQuiz();
      tip = node;
      return;
    }
    var text = node.textContent, live = !node.parentNode.classList.contains("still");
    if (text.indexOf("fxon:") === 0) {
      node.style.display = "none";
      if (live) overlay(text.slice(5));
    } else if (live && text.indexOf("\uD83E\uDD14") >= 0) think = true;
  }

  function hook() {
    var host = document.getElementById("wtlecture");
    if (lesson || !host || !host.shadowRoot) return;
    lesson = host.shadowRoot.querySelector(".lesson");
    scroller = host.shadowRoot.querySelector(".scroll");
    var style = document.createElement("style");
    /* pixels, not vh: some web views read vh as 0 */
    style.textContent = ".lesson{padding:120px 0 520px!important}" +
      ".emoji{position:fixed!important;left:0;right:0;top:30%;margin:0!important;z-index:5;pointer-events:none;font-size:140px!important;animation:wtfxemoji 2s ease-out both!important}" +
      ".still .emoji{display:none!important}" +
      "@keyframes wtfxemoji{0%{opacity:0;transform:scale(.2)}18%{opacity:1;transform:scale(1.25)}30%,70%{opacity:1;transform:scale(1)}100%{opacity:0;transform:translateY(-70px) scale(1.1)}}" +
      ".wtquiz{position:relative;padding:16px 14px 4px;margin:10px 0 24px;border-radius:18px}" +
      ".wtquiz .ring{display:none;position:absolute;left:0;top:0;width:100%;height:100%;overflow:visible;pointer-events:none;filter:drop-shadow(0 0 6px #fde047) drop-shadow(0 0 14px #f59e0b)}" +
      ".wtquiz .ring rect{x:2px;y:2px;width:calc(100% - 4px);height:calc(100% - 4px);fill:none;stroke:#fde047;stroke-width:4px;stroke-linecap:round;stroke-dasharray:30 20}" +
      ".wtquiz.on{z-index:4;box-shadow:0 0 0 4000px rgba(0,0,0,.74),inset 0 0 0 1px rgba(253,224,71,.45)}" +
      ".wtquiz.on .ring{display:block}" +
      ".wtquiz.on .ring rect{animation:wtfxrun 2.4s linear infinite!important}" +
      /* the dimmed surround is dark by day too, so the frame keeps a solid page colour of its own */
      ".day .wtquiz.on{background:#faf8f2}" +
      "@keyframes wtfxrun{to{stroke-dashoffset:-100}}";
    host.shadowRoot.appendChild(style);
    scroller.scrollTo = aim(scroller.scrollTo.bind(scroller));
    /* an answer, the play button or close lifts the dimming */
    host.shadowRoot.addEventListener("click", function (e) {
      if (e.target.closest && e.target.closest('.choices button,.main,[aria-label="Close lecture"]')) clearQuiz();
    }, true);
    new MutationObserver(function (changes) {
      changes.forEach(function (c) { Array.prototype.forEach.call(c.addedNodes, seen); });
    }).observe(lesson, { childList: true, subtree: true });
  }

  /* the thinking pause: the "line finished" call from the voice is held back after a thinking emoji */
  var voiceDone = null;
  Object.defineProperty(window, "wtVoiceDone", {
    configurable: true,
    set: function (fn) { voiceDone = fn; },
    get: function () {
      return voiceDone && function (id, ok) {
        var fn = voiceDone, wait = think ? 1800 : 0;
        think = false;
        if (wait) setTimeout(function () { fn(id, ok); }, wait); else fn(id, ok);
      };
    }
  });

  var init = window.wtLectureInit, made = 0;
  window.wtLectureInit = function (src) {
    init(String(src)
      .replace(/^[ \t]*#@fx[ \t]+(.+?)[ \t\r]*$/gm, function (m, spec) {
        var name = "fx-" + (++made);
        window.wtArtScenes[name] = function () { return scene(spec); };
        return "#@art " + name;
      })
      .replace(/^[ \t]*#@on[ \t]+(.+?)[ \t\r]*$/gm, "#@emoji fxon:$1"));
    hook();
  };
})();
