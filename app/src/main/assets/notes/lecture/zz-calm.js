/* Less heat, one settings button, the app's colours and a quiet "Back to where it is playing" button.
 * Loaded after lecture.js. Drawings that are no longer current stop moving after 4 seconds (all of them when paused). */
(function () {
if (window.wtCalm || !window.wtLectureInit) return;
window.wtCalm = true;
var init = window.wtLectureInit;
window.wtLectureInit = function (src) { init(src); setup(); };

/* ".stage" first, so these win over styles that other layers add later */
var CSS = ".stage .pic.calm *{animation-play-state:paused!important}" +
  ".stage .scroll{top:0}" +
  ".stage .top{z-index:6;padding:10px 12px;background:transparent}" +
  ".stage .top.open{opacity:1!important;pointer-events:auto!important}" +
  ".stage .gear{width:46px;height:46px;border-radius:50%;display:flex;align-items:center;justify-content:center;border:1px solid rgba(103,232,249,.45);background:rgba(9,11,15,.55);color:#67e8f9;padding:0}" +
  ".stage .spot{position:absolute;inset:0;z-index:20}" +
  ".stage .spot button{position:absolute;border-radius:50%;background:transparent;border:3px solid #22e0ff;box-shadow:0 0 0 200vmax rgba(0,0,0,.78);padding:0}" +
  ".stage .spot div{position:absolute;right:16px;left:16px;text-align:right;white-space:pre-line;color:#fff;font:700 20px/1.6 Roboto,sans-serif;pointer-events:none}" +
  ".stage .main{background:rgba(10,30,44,.86);border:1.5px solid rgba(95,198,214,.6);color:#8fd6e0;box-shadow:0 6px 22px rgba(0,0,0,.35)}" +
  ".stage .golive{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.22);color:#eef1f6;-webkit-backdrop-filter:blur(14px) saturate(1.4);backdrop-filter:blur(14px) saturate(1.4);box-shadow:0 4px 18px rgba(0,0,0,.28);transition:opacity .18s}" +
  ".stage .golive.gone{opacity:0;pointer-events:none}" +
  ".stage.day .golive{background:rgba(255,255,255,.55);border-color:rgba(11,27,51,.14);color:#0b1b33}" +
  ".stage.day .gear{background:rgba(250,248,242,.8);color:#0369a1;border-color:rgba(3,105,161,.35)}" +
  ".stage.day .main{background:rgba(3,105,161,.12);border-color:rgba(3,105,161,.55);color:#0369a1}";

var GEAR = '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M19.4 13a7.6 7.6 0 0 0 0-2l2.1-1.6-2-3.4-2.5 1a7.4 7.4 0 0 0-1.7-1L15 3.3h-4l-.4 2.700a7.4 7.4 0 0 0-1.700 1l-2.500-1-2 3.400L6.500 11a7.6 7.6 0 0 0 0 2l-2.100 1.600 2 3.400 2.500-1a7.4 7.4 0 0 0 1.700 1l.4 2.700h4l.4-2.700a7.4 7.4 0 0 0 1.700-1l2.500 1 2-3.400zM13 15.500a3.500 3.500 0 1 1 0-7 3.500 3.500 0 0 1 0 7z"/></svg>';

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

/* every time a lesson opens without the downloaded voice: dim the screen and point at the gear */
function spotlight(host, ui, top, gear) {
  var shown = false;
  function check() {
    var visible = host.style.display !== "none";
    if (visible === shown) return;
    shown = visible;
    var old = ui.querySelector(".spot");
    if (old) old.remove();
    top.classList.remove("open");
    var app = window.WTVoice;
    if (!visible || !app || !app.wantsBetterVoice || !app.wantsBetterVoice()) return;
    top.classList.add("open");
    setTimeout(function () {
      if (host.style.display === "none" || ui.querySelector(".spot")) return;
      var stage = ui.querySelector(".stage"), s = stage.getBoundingClientRect(), r = gear.getBoundingClientRect();
      var spot = stage.appendChild(document.createElement("div"));
      spot.className = "spot";
      var ring = spot.appendChild(document.createElement("button"));
      ring.setAttribute("aria-label", "Download better voice");
      ring.style.cssText = "left:" + (r.left - s.left - 7) + "px;top:" + (r.top - s.top - 7) + "px;width:" + (r.width + 14) + "px;height:" + (r.height + 14) + "px";
      var tip = spot.appendChild(document.createElement("div"));
      tip.style.top = (r.bottom - s.top + 18) + "px";
      tip.textContent = "\u2191\nDownload better voice\n\u12e8\u1270\u123b\u1208 \u12f5\u121d\u1345 \u12eb\u12cd\u122d\u12f1";
      function away() { spot.remove(); top.classList.remove("open"); }
      spot.onclick = function (e) { e.stopPropagation(); away(); };
      ring.onclick = function (e) { e.stopPropagation(); away(); gear.click(); };
    }, 400);
  }
  new MutationObserver(check).observe(host, { attributes: true, attributeFilter: ["style"] });
  check();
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

  /* one gear at the top right: it pauses and opens the app's lecture settings screen */
  var top = ui.querySelector(".top");
  if (top) {
    /* "Change voice" is the last chip. Any chip before it (listen mode) is removed. */
    var chips = Array.prototype.slice.call(top.querySelectorAll(".chip"));
    var voice = chips.pop();
    chips.forEach(function (c) { c.remove(); });
    var gear = document.createElement("button");
    gear.className = "gear";
    gear.setAttribute("aria-label", "Lecture settings");
    gear.innerHTML = GEAR;
    if (voice) voice.style.display = "none";
    top.appendChild(gear);
    gear.onclick = function (e) {
      e.stopPropagation();
      if (voice) voice.click();
    };
    spotlight(host, ui, top, gear);
  }

  setInterval(function () {
    if (host.style.display === "none") return;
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
