/* Less heat: drawings that are no longer the current one stop moving after 4 seconds (all of them when paused).
 * Also adds the "Generate audio" button. Loaded after lecture.js. */
(function () {
if (window.wtCalm || !window.wtLectureInit) return;
window.wtCalm = true;
var init = window.wtLectureInit;
window.wtLectureInit = function (src) { init(src); setup(); };

function setup() {
  var host = document.getElementById("wtlecture");
  if (!host || host.wtCalm) return;
  host.wtCalm = true;
  var ui = host.shadowRoot;
  var style = document.createElement("style");
  style.textContent = ".stage .pic.calm *{animation-play-state:paused!important}";
  ui.appendChild(style);

  var chip = null, top = ui.querySelector(".top");
  if (top && window.WTVoice && window.WTVoice.prepare) {
    chip = document.createElement("button");
    chip.className = "chip";
    chip.style.marginRight = "8px";
    chip.textContent = "Generate audio";
    chip.onclick = function (e) { e.stopPropagation(); window.WTVoice.prepare(); };
    top.insertBefore(chip, top.firstChild);
  }

  setInterval(function () {
    if (host.style.display === "none") return;
    if (chip) chip.textContent = window.WTVoice.prepareState();
    var playing = !!ui.querySelector('.main[aria-label="pause"]');
    var pics = Array.prototype.slice.call(ui.querySelectorAll(".pic"));
    var shown = pics.filter(function (p) { return !p.closest(".ahead"); });
    var current = shown[shown.length - 1], now = Date.now();
    pics.forEach(function (p) {
      if (playing && p === current) p.wtSince = 0;
      else if (!p.wtSince) p.wtSince = now;
      var calm = !!p.wtSince && now - p.wtSince >= 4000;
      p.classList.toggle("calm", calm);
      Array.prototype.forEach.call(p.querySelectorAll("svg"), function (v) {
        if (!v.pauseAnimations) return;
        if (calm) v.pauseAnimations();
        else if (!p.classList.contains("off")) v.unpauseAnimations();
      });
    });
  }, 2000);
}
})();
