/* chemistry.atom z=11 (1-20). Parts: nucleus, shell1..
 * chemistry.molecule centre=O lone=2 with "#@+ bond atom=H order=1". Parts: centre, bond1.., lone1.., shape
 * chemistry.reaction left="2H2+O2" right="2H2O" : must balance. Parts: left, right, el1.. */
(function () {
  var D = wtDraw;
  var EL = "H He Li Be B C N O F Ne Na Mg Al Si P S Cl Ar K Ca".split(" ");
  wtKit("chemistry.atom", function (items, o) {
    var z = +o.z, left = z, out = "";
    if (!(z >= 1 && z <= 20 && z % 1 === 0)) throw new Error("z is 1 to 20");
    [2, 8, 8, 2].forEach(function (max, s) {
      var n = Math.min(max, left), r = 24 + s * 17, dots = "";
      if (!n) return;
      left -= n;
      for (var i = 0; i < n; i++) { var a = 2 * Math.PI * i / n - Math.PI / 2; dots += D.c(150 + r * Math.cos(a), 80 + r * Math.sin(a), 3.5, "#fde047", "#fde047"); }
      out += D.part("shell" + (s + 1), D.c(150, 80, r, "#64748b", "none") + dots + D.t(150 + r, 156, n, "#fde047"));
    });
    return D.part("nucleus", D.c(150, 80, 14, "#f87171") + D.t(150, 84, EL[z - 1])) + out + D.t(40, 20, "Z = " + z);
  });

  wtKit("chemistry.molecule", function (items, o) {
    var b = items.length, l = +o.lone || 0, key = b + "," + l;
    var shapes = { "1,0": "linear", "2,0": "linear", "3,0": "trigonal planar", "2,1": "bent", "4,0": "tetrahedral", "3,1": "trigonal pyramidal", "2,2": "bent" };
    if (!o.centre || !shapes[key]) throw new Error("centre= and a normal set of bonds and lone= pairs");
    var angles = { "1,0": [0], "2,0": [180, 0], "3,0": [-90, 150, 30], "2,1": [150, 30, -90], "4,0": [-90, 0, 90, 180], "3,1": [160, 90, 20, -90], "2,2": [142, 38, -125, -55] }[key];
    function at(a, r) { return [150 + r * Math.cos(a * Math.PI / 180), 80 + r * Math.sin(a * Math.PI / 180)]; }
    var out = items.map(function (it, i) {
      var n = +it.order || 1, a = angles[i], end = at(a, 55), s = "";
      if (it._[0] !== "bond" || !it.atom || n < 1 || n > 3) throw new Error("each line is: bond atom=.. order=1..3");
      for (var k = 0; k < n; k++) {
        var off = (k - (n - 1) / 2) * 5, dx = -Math.sin(a * Math.PI / 180) * off, dy = Math.cos(a * Math.PI / 180) * off, f = at(a, 16), t = at(a, 41);
        s += D.p(D.xy([[f[0] + dx, f[1] + dy], [t[0] + dx, t[1] + dy]]));
      }
      return D.part("bond" + (i + 1), s + D.c(end[0], end[1], 13) + D.t(end[0], end[1] + 4, it.atom));
    }).join("");
    for (var i = 0; i < l; i++) {
      var a = angles[b + i], q = at(a, 24), ox = -Math.sin(a * Math.PI / 180) * 4, oy = Math.cos(a * Math.PI / 180) * 4;
      out += D.part("lone" + (i + 1), D.c(q[0] + ox, q[1] + oy, 2, "#f9a8d4", "#f9a8d4") + D.c(q[0] - ox, q[1] - oy, 2, "#f9a8d4", "#f9a8d4"));
    }
    return out + D.part("centre", D.c(150, 80, 15, "#fde047") + D.t(150, 84, o.centre)) + D.part("shape", D.t(150, 160, shapes[key], "#86efac"));
  });

  function count(side) {
    var total = {};
    String(side).replace(/\s/g, "").split("+").forEach(function (term) {
      var m = term.match(/^(\d*)((?:[A-Z][a-z]?|\(|\)|\d)+)$/);
      if (!m) throw new Error("cannot read " + term);
      var stack = [{}], re = /([A-Z][a-z]?)(\d*)|(\()|\)(\d*)/g, x;
      function add(to, el, n) { to[el] = (to[el] || 0) + n; }
      while ((x = re.exec(m[2]))) {
        if (x[1]) add(stack[stack.length - 1], x[1], +x[2] || 1);
        else if (x[3]) stack.push({});
        else { if (stack.length < 2) throw new Error("bracket mismatch"); var g = stack.pop(); for (var e in g) add(stack[stack.length - 1], e, g[e] * (+x[4] || 1)); }
      }
      if (stack.length > 1) throw new Error("bracket mismatch");
      for (var k in stack[0]) add(total, k, stack[0][k] * (+m[1] || 1));
    });
    return total;
  }
  wtKit("chemistry.reaction", function (items, o) {
    if (!o.left || !o.right) throw new Error("needs left= and right=");
    var a = count(o.left), b = count(o.right), els = Object.keys(a);
    Object.keys(b).forEach(function (e) { if (els.indexOf(e) < 0) els.push(e); });
    els.forEach(function (e) { if (a[e] !== b[e]) throw new Error(e + " does not balance"); });
    if (els.length > 6) throw new Error("at most 6 elements");
    return D.part("left", D.t(75, 24, o.left, "#67e8f9", null, 13)) + D.t(150, 24, "\u2192", null, null, 16) + D.part("right", D.t(225, 24, o.right, "#86efac", null, 13)) +
      els.map(function (e, i) { var y = 52 + i * 19; return D.part("el" + (i + 1), D.t(75, y, a[e], "#67e8f9") + D.t(150, y, e) + D.t(225, y, b[e], "#86efac")); }).join("");
  });
})();
