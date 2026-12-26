/* geometry.triangle a=3 b=4 c=5 (angles are calculated). geometry.venn with "#@+ set label=.." twice and "#@+ both label=..". */
(function () {
  function t(x, y, s, c) { return '<text x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="11" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  function part(id, body) { return '<g data-part="' + id + '">' + body + "</g>"; }
  wtKit("geometry.triangle", function (items, o) {
    var a = +o.a, b = +o.b, c = +o.c;
    if (!(a > 0 && b > 0 && c > 0 && a + b > c && a + c > b && b + c > a)) throw new Error("a, b, c must be sides that make a triangle");
    var x = (b * b + c * c - a * a) / (2 * c), y = Math.sqrt(b * b - x * x), lo = Math.min(0, x), hi = Math.max(c, x);
    var k = Math.min(220 / (hi - lo), 110 / y), left = 150 - (hi - lo) * k / 2;
    var A = [left - lo * k, 135], B = [A[0] + c * k, 135], C = [A[0] + x * k, 135 - y * k];
    var mid = [(A[0] + B[0] + C[0]) / 3, (A[1] + B[1] + C[1]) / 3];
    function side(id, P, Q, len) {
      var mx = (P[0] + Q[0]) / 2, my = (P[1] + Q[1]) / 2, d = Math.hypot(mx - mid[0], my - mid[1]) || 1;
      return part(id, '<path d="M' + P[0].toFixed(1) + " " + P[1].toFixed(1) + "L" + Q[0].toFixed(1) + " " + Q[1].toFixed(1) + '" stroke="#67e8f9" stroke-width="2.4"/>' + t(mx + (mx - mid[0]) / d * 12, my + (my - mid[1]) / d * 12 + 4, id + " = " + len));
    }
    function angle(id, P, opp, s1, s2) {
      var deg = Math.acos((s1 * s1 + s2 * s2 - opp * opp) / (2 * s1 * s2)) * 180 / Math.PI, d = Math.hypot(P[0] - mid[0], P[1] - mid[1]) || 1;
      return part(id, t(P[0] + (P[0] - mid[0]) / d * 14, P[1] + (P[1] - mid[1]) / d * 14 + 4, id + " " + Math.round(deg * 10) / 10 + "°", "#fde047"));
    }
    return side("a", B, C, a) + side("b", A, C, b) + side("c", A, B, c) + angle("A", A, a, b, c) + angle("B", B, b, a, c) + angle("C", C, c, a, b);
  });
  wtKit("geometry.venn", function (items) {
    var sets = items.filter(function (i) { return i._[0] === "set"; }), both = items.filter(function (i) { return i._[0] === "both"; });
    if (sets.length !== 2 || both.length > 1 || sets.length + both.length !== items.length) throw new Error("need two sets and at most one both");
    return sets.map(function (s, i) {
      var cx = i ? 185 : 115, col = i ? "#f9a8d4" : "#67e8f9";
      return part("set" + (i + 1), '<circle cx="' + cx + '" cy="85" r="62" fill="' + col + '" fill-opacity=".15" stroke="' + col + '" stroke-width="2"/>' + t(i ? 215 : 85, 89, s.label || "", col));
    }).join("") + (both.length ? part("both", t(150, 89, both[0].label || "", "#fde047")) : "");
  });
})();
