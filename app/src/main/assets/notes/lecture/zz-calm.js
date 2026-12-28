/* Less heat, a floating settings button, the app's colours and a quiet "Back to where it is playing" button.
 * Loaded after lecture.js. Drawings that are no longer current stop moving after 4 seconds (all of them when paused). */
(function () {
if (window.wtCalm || !window.wtLectureInit) return;
window.wtCalm = true;
var init = window.wtLectureInit;
window.wtLectureInit = function (src) { init(src); setup(); };

/* ".stage" first, so these win over styles that other layers add later */
var CSS = ".stage .pic.calm *{animation-play-state:paused!important}" +
  ".stage .scroll{top:0}" +
  ".stage .top{z-index:6;display:flex;flex-direction:column;align-items:flex-end;gap:8px;padding:10px 12px;background:transparent}" +
  ".stage .top.open{opacity:1!important;pointer-events:auto!important}" +
  ".stage .gear{width:42px;height:42px;border-radius:50%;display:flex;align-items:center;justify-content:center;border:1px solid rgba(103,232,249,.35);background:rgba(9,11,15,.45);color:#67e8f9;padding:0}" +
  ".stage .menu{display:none;flex-direction:column;gap:4px;min-width:200px;padding:8px;border-radius:18px;border:1px solid rgba(103,232,249,.25);background:rgba(9,14,22,.94)}" +
  ".stage .top.open .menu{display:flex}" +
  ".stage .menu .chip{border:0;background:transparent;color:#eef1f6;text-align:left;height:44px;border-radius:12px;font-size:14px}" +
  ".stage .menu .chip:active{background:rgba(103,232,249,.16)}" +
  ".stage .main{background:rgba(34,225,255,.16);border:1.5px solid rgba(103,232,249,.6);color:#67e8f9}" +
  ".stage .golive{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.22);color:#eef1f6;-webkit-backdrop-filter:blur(14px) saturate(1.4);backdrop-filter:blur(14px) saturate(1.4);box-shadow:0 4px 18px rgba(0,0,0,.28);transition:opacity .18s}" +
  ".stage .golive.gone{opacity:0;pointer-events:none}" +
  ".stage.day .golive{background:rgba(255,255,255,.55);border-color:rgba(11,27,51,.14);color:#0b1b33}" +
  ".stage.day .gear{background:rgba(250,248,242,.8);color:#0369a1;border-color:rgba(3,105,161,.35)}" +
  ".stage.day .main{background:rgba(3,105,161,.12);border-color:rgba(3,105,161,.55);color:#0369a1}";

var GEAR = '<svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M19.4 13a7.6 7.6 0 0 0 0-2l2.1-1.6-2-3.4-2.5 1a7.4 7.4 0 0 0-1.7-1L15 3.3h-4l-.4 2.700a7.4 7.4 0 0 0-1.700 1l-2.500-1-2 3.400L6.500 11a7.6 7.6 0 0 0 0 2l-2.100 1.600 2 3.400 2.500-1a7.4 7.4 0 0 0 1.700 1l.4 2.700h4l.4-2.700a7.4 7.4 0 0 0 1.700-1l2.500 1 2-3.400zM13 15.500a3.500 3.500 0 1 1 0-7 3.500 3.500 0 0 1 0 7z"/></svg>';

/* the button shows when the student scrolls away during playback, and leaves after 5 seconds without a touch */
function quietLive(ui) {
  var live = ui.querySelector(".golive"), scroll = ui.querySelector(".scroll"), main = ui.querySelector(".main");
  if (!live || !scroll || !main) return;
  var timer = 0;
  function playing() { return main.getAttribute("aria-label") === "pause"; }
  function leave() { clearTimeout(timer); live.classList.add("gone"); }
  function peek() {
    if (live.style.display !== "block") return;
    if (!playing()) return leave();
    live.classList.remove("gone");
    clearTimeout(timer);
    timer = setTimeout(leave, 5000);
  }
  ["touchstart", "touchmove", "touchend", "wheel"].forEach(function (name) {
    scroll.addEventListener(name, peek, { passive: true });
  });
  new MutationObserver(peek).observe(live, { attributes: true, attributeFilter: ["style"] });
  new MutationObserver(function () { if (!playing()) leave(); }).observe(main, { attributes: true, attributeFilter: ["aria-label"] });
}

function setup() {
  var host = document.getElementById("wtlecture");
  if (!host || host.wtCalm) return;
  host.wtCalm = true;
  var ui = host.shadowRoot;
  var style = document.createElement("style");
  style.textContent = CSS;
  ui.appendChild(style);
  quietLive(ui);

  var start = document.getElementById("wtplay");
  if (start) {
    start.style.background = "rgba(8,60,72,.94)";
    start.style.color = "#a5f3fc";
    start.style.border = "1px solid rgba(103,232,249,.6)";
  }

  /* one gear floating at the top right; the voice choices live inside it */
  var chip = null, top = ui.querySelector(".top");
  if (top) {
    var voice = top.querySelector(".chip");
    var gear = document.createElement("button");
    gear.className = "gear";
    gear.setAttribute("aria-label", "Lecture settings");
    gear.innerHTML = GEAR;
    var menu = document.createElement("div");
    menu.className = "menu";
    if (voice) menu.appendChild(voice);
    if (window.WTVoice && window.WTVoice.prepare) {
      chip = document.createElement("button");
      chip.className = "chip";
      chip.textContent = "Generate audio";
      chip.onclick = function (e) { e.stopPropagation(); window.WTVoice.prepare(); };
      menu.appendChild(chip);
    }
    top.appendChild(gear);
    top.appendChild(menu);
    gear.onclick = function (e) {
      e.stopPropagation();
      top.classList.toggle("open");
      if (chip) chip.textContent = window.WTVoice.prepareState();
    };
    if (voice) voice.addEventListener("click", function () { top.classList.remove("open"); });
    ui.querySelector(".scroll").addEventListener("click", function () { top.classList.remove("open"); });
  }

  setInterval(function () {
    if (host.style.display === "none") return;
    if (chip && top.classList.contains("open")) chip.textContent = window.WTVoice.prepareState();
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
