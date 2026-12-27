/* First lesson only: dim the page and point at the Play lecture button. */
(function () {
  if (window.wtTourShow) return;
  window.wtTourShow = function () {
    var app = window.WTVoice, play = document.getElementById("wtplay");
    if (!play || !app || !app.needsTour || !app.needsTour() || document.getElementById("wttour")) return;
    var r = play.getBoundingClientRect();
    var tour = document.createElement("div");
    tour.id = "wttour";
    tour.style.cssText = "position:fixed;left:0;top:0;right:0;bottom:0;z-index:40;touch-action:none";
    var spot = tour.appendChild(document.createElement("button"));
    spot.setAttribute("aria-label", "Play lecture");
    spot.style.cssText = "position:fixed;border:3px solid #22e1ff;border-radius:32px;background:transparent;box-shadow:0 0 0 200vmax rgba(0,0,0,.8);" +
      "left:" + (r.left - 6) + "px;top:" + (r.top - 6) + "px;width:" + (r.width + 12) + "px;height:" + (r.height + 12) + "px";
    var tip = tour.appendChild(document.createElement("div"));
    tip.style.cssText = "position:fixed;left:20px;right:20px;top:" + Math.max(16, r.top - 170) + "px;text-align:center;color:#fff;font:700 19px/1.6 Roboto,sans-serif;pointer-events:none";
    tip.innerText = "Tap here to watch this lesson\nትምህርቱን ለመከታተል እዚህ ይንኩ\n\u2193";
    spot.onclick = function (e) {
      e.stopPropagation();
      app.tourDone();
      tour.remove();
      play.click();
    };
    document.body.appendChild(tour);
  };
})();
