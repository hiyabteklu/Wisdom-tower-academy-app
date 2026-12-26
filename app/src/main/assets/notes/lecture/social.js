/* geography.climate temp=12 values rain=12 values. Parts: temp rain
 * geography.layers : layers of the earth. Parts: crust mantle outer inner
 * language.tense: "#@+ event when=past label=ate" (past, now, future). Parts: e1..
 * language.dialogue: "#@+ say who=A text=\"Hello\"". Parts: m1.. */
(function () {
  var D = wtDraw;
  wtKit("geography.climate", function (items, o) {
    var t = D.nums(o.temp), r = D.nums(o.rain);
    if (t.length !== 12 || r.length !== 12 || r.some(function (v) { return v < 0; })) throw new Error("temp= and rain= need 12 values");
    var rm = Math.max.apply(null, r) || 1, lo = Math.min.apply(null, t.concat(0)), hi = Math.max.apply(null, t.concat(1));
    var rain = r.map(function (v, i) { var h = 100 * v / rm; return '<rect x="' + (32 + i * 20) + '" y="' + (135 - h) + '" width="14" height="' + h + '" fill="#3b82f6"/>'; }).join("");
    var pts = t.map(function (v, i) { return [39 + i * 20, 130 - 100 * (v - lo) / (hi - lo)]; });
    return D.p("M28 135H274", "#64748b", 1) + "JFMAMJJASOND".split("").map(function (m, i) { return D.t(39 + i * 20, 147, m); }).join("") +
      D.part("rain", rain + D.t(32, 162, "rain, max " + rm + " mm", "#60a5fa", "start")) +
      D.part("temp", D.p(D.xy(pts), "#f87171", 2.5) + D.t(272, 162, "temp " + Math.min.apply(null, t) + " to " + Math.max.apply(null, t) + " \u00b0C", "#f87171", "end"));
  });

  wtKit("geography.layers", function () {
    return [["crust", 74, "#92400e", "crust"], ["mantle", 70, "#c2410c", "mantle"], ["outer", 40, "#f59e0b", "outer core (liquid)"], ["inner", 20, "#fde047", "inner core (solid)"]].map(function (l, i) {
      var y = 24 + i * 36;
      return D.part(l[0], D.c(100, 82, l[1], l[2], l[2]) + D.p("M" + 100 + " " + (82 - l[1] + (i < 3 ? 4 : 14)) + "L188 " + y, "#e2e8f0", 1) + D.t(192, y + 4, l[3], null, "start"));
    }).join("");
  });

  wtKit("language.tense", function (items) {
    var x = { past: 60, now: 150, future: 240 }, n = {};
    if (!items.length || items.length > 6) throw new Error("use 1 to 6 events");
    return D.p("M12 90H288m-7 -5l7 5l-7 5") + Object.keys(x).map(function (k) { return D.p("M" + x[k] + " 84v12") + D.t(x[k], 112, k.toUpperCase(), "#94a3b8"); }).join("") +
      items.map(function (it, i) {
        var k = it.when;
        if (it._[0] !== "event" || !x.hasOwnProperty(k) || !it.label || it.label.length > 14) throw new Error("each line is: event when=past|now|future label=..");
        var row = n[k] = (n[k] || 0) + 1;
        if (row > 2) throw new Error("at most 2 events at one time");
        var y = row === 1 ? 55 : 30;
        return D.part("e" + (i + 1), D.c(x[k], 90, 4, "#fde047", "#fde047") + D.t(x[k], y, it.label, "#fde047", null, 11));
      }).join("");
  });

  wtKit("language.dialogue", function (items) {
    var first = items[0] && items[0].who;
    if (!items.length || items.length > 5) throw new Error("use 1 to 5 lines");
    return items.map(function (it, i) {
      var s = it.text || "", left = it.who === first, y = 6 + i * 32, w = Math.min(230, s.length * 5.8 + 20), x = left ? 30 : 270 - w;
      if (it._[0] !== "say" || !it.who || !s || s.length > 36) throw new Error("each line is: say who=.. text=.. (36 characters at most)");
      return D.part("m" + (i + 1), '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="26" rx="13" fill="' + (left ? "#1e293b" : "#164e63") + '"/>' + D.t(x + w / 2, y + 17, s) + D.t(left ? 16 : 284, y + 17, it.who.slice(0, 3), "#fde047"));
    }).join("");
  });
})();
