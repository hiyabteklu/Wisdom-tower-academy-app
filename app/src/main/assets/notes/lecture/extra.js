/* geometry.angle deg=60. Parts: angle rays
 * math.probtree a=0.6 b=0.5 c=0.2 : P(A), P(B|A), P(B|not A). Parts: p1..p4
 * circuit.phasor: "#@+ phasor label=V mag=10 deg=0". Parts: ph1..
 * computing.memory: "#@+ cell name=x value=5 addr=100". Parts: m1..
 * chemistry.periodic mark=11 : first 20 elements. Parts: e1..e20 */
(function () {
  var D = wtDraw;
  function arrow(x0, y0, x, y, c) { var a = Math.atan2(y - y0, x - x0); return D.p(D.xy([[x0, y0], [x, y]]), c, 2.5) + D.p(D.xy([[x - 8 * Math.cos(a - 0.4), y - 8 * Math.sin(a - 0.4)], [x, y], [x - 8 * Math.cos(a + 0.4), y - 8 * Math.sin(a + 0.4)]]), c, 2.5); }
  wtKit("geometry.angle", function (items, o) {
    var d = +o.deg, a = d * Math.PI / 180;
    if (!(d > 0 && d < 360)) throw new Error("deg between 0 and 360");
    return D.part("rays", D.p("M150 85h110", "#e2e8f0") + D.p("M150 85l" + (70 * Math.cos(a)) + " " + (-70 * Math.sin(a)), "#e2e8f0")) +
      D.part("angle", D.p("M180 85A30 30 0 " + (d > 180 ? 1 : 0) + " 0 " + (150 + 30 * Math.cos(a)) + " " + (85 - 30 * Math.sin(a)), "#fde047") + D.t(150 + 46 * Math.cos(a / 2), 89 - 46 * Math.sin(a / 2), d + "\u00b0", "#fde047", null, 12));
  });

  wtKit("math.probtree", function (items, o) {
    var v = [+o.a, +o.b, +o.c];
    if ([o.a, o.b, o.c].indexOf(undefined) >= 0 || v.some(function (p) { return !(p >= 0 && p <= 1); })) throw new Error("a= b= c= between 0 and 1");
    function r(p) { return +p.toFixed(3); }
    var A = v[0], out = D.p("M16 80L90 42M16 80L90 118") + D.t(100, 46, "A") + D.t(100, 122, "A'") + D.t(46, 52, r(A), "#fde047") + D.t(46, 118, r(1 - A), "#fde047");
    [[42, A, v[1], "A"], [118, 1 - A, v[2], "A'"]].forEach(function (n, i) {
      [[-22, n[2], "B"], [22, 1 - n[2], "B'"]].forEach(function (k, j) {
        var y = n[0] + k[0];
        out += D.part("p" + (i * 2 + j + 1), D.p("M112 " + n[0] + "L175 " + y) + D.t(145, (n[0] + y) / 2 - 3, r(k[1]), "#fde047") + D.t(190, y + 4, k[2]) + D.t(294, y + 4, "P = " + r(n[1] * k[1]), "#86efac", "end"));
      });
    });
    return out;
  });

  wtKit("circuit.phasor", function (items) {
    var col = ["#67e8f9", "#f9a8d4", "#86efac", "#fde047"];
    if (!items.length || items.length > 4) throw new Error("use 1 to 4 phasors");
    var max = Math.max.apply(null, items.map(function (i) { if (i._[0] !== "phasor" || !(+i.mag > 0) || !isFinite(+i.deg)) throw new Error("each line is: phasor label=.. mag=.. deg=.."); return +i.mag; }));
    return D.p("M60 82H240M150 8V156", "#64748b", 1) + items.map(function (it, i) {
      var a = +it.deg * Math.PI / 180, r = 68 * it.mag / max, x = 150 + r * Math.cos(a), y = 82 - r * Math.sin(a);
      return D.part("ph" + (i + 1), arrow(150, 82, x, y, col[i]) + D.t(6, 18 + i * 15, (it.label || "V") + " = " + it.mag + " \u2220 " + it.deg + "\u00b0", col[i], "start"));
    }).join("");
  });

  wtKit("computing.memory", function (items) {
    if (!items.length || items.length > 6) throw new Error("use 1 to 6 cells");
    return items.map(function (it, i) {
      var y = 6 + i * 26;
      if (it._[0] !== "cell" || it.value === undefined || !it.name) throw new Error("each line is: cell name=.. value=.. addr=..");
      return D.part("m" + (i + 1), '<rect x="110" y="' + y + '" width="90" height="22" fill="#0f172a" stroke="#67e8f9"/>' + D.t(155, y + 15, it.value) + D.t(102, y + 15, it.name, "#fde047", "end") + D.t(208, y + 15, it.addr || "", "#94a3b8", "start"));
    }).join("");
  });

  wtKit("chemistry.periodic", function (items, o) {
    var mark = +o.mark || 0;
    var cols = [1, 8, 1, 2, 3, 4, 5, 6, 7, 8, 1, 2, 3, 4, 5, 6, 7, 8, 1, 2], rows = [1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 4, 4];
    return "H He Li Be B C N O F Ne Na Mg Al Si P S Cl Ar K Ca".split(" ").map(function (s, i) {
      var x = 6 + (cols[i] - 1) * 36, y = 8 + (rows[i] - 1) * 38, on = mark === i + 1;
      return D.part("e" + (i + 1), '<rect x="' + x + '" y="' + y + '" width="33" height="34" rx="4" fill="' + (on ? "#854d0e" : "#0f172a") + '" stroke="#67e8f9"/>' + D.t(x + 4, y + 10, i + 1, "#94a3b8", "start", 8) + D.t(x + 16, y + 27, s, null, null, 13));
    }).join("");
  });
})();
