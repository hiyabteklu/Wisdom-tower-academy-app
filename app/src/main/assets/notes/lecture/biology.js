/* biology.punnett a=Aa b=Aa. Parts: c1..c4, ratio
 * biology.foodweb: "#@+ species id=grass level=1 name=Grass", "#@+ eats from=grass to=rabbit" (arrow = energy). Parts: ids, link1..
 * biology.cell type=plant|animal. Parts: membrane nucleus cytoplasm mitochondrion, plant also wall vacuole chloroplast */
(function () {
  var D = wtDraw;
  wtKit("biology.punnett", function (items, o) {
    if (!/^([A-Za-z])\1$/i.test(o.a || "") || !/^([A-Za-z])\1$/i.test(o.b || "") || o.a[0].toLowerCase() !== o.b[0].toLowerCase()) throw new Error("a= and b= are two alleles of one gene, like Aa");
    var seen = {}, out = "", n = 0;
    for (var r = 0; r < 2; r++) {
      out += D.t(82, 58 + r * 46, o.b[r], "#f9a8d4", null, 14) + D.t(128 + r * 60, 24, o.a[r], "#67e8f9", null, 14);
      for (var c = 0; c < 2; c++) {
        var g = [o.a[c], o.b[r]].sort().join("");
        seen[g] = (seen[g] || 0) + 1;
        out += D.part("c" + (++n), '<rect x="' + (100 + c * 60) + '" y="' + (34 + r * 46) + '" width="56" height="42" rx="4" fill="#0f172a" stroke="#94a3b8"/>' + D.t(128 + c * 60, 60 + r * 46, g, null, null, 14));
      }
    }
    return out + D.part("ratio", D.t(160, 146, Object.keys(seen).sort().map(function (g) { return g + " " + seen[g] + "/4"; }).join("   "), "#86efac"));
  });

  wtKit("biology.foodweb", function (items) {
    var sp = items.filter(function (i) { return i._[0] === "species"; }), eats = items.filter(function (i) { return i._[0] === "eats"; }), at = {}, rows = {};
    if (sp.length < 2 || sp.length > 10 || sp.length + eats.length !== items.length) throw new Error("2 to 10 species, then eats lines");
    sp.forEach(function (s) {
      var l = +s.level;
      if (!/^\w+$/.test(s.id || "") || at[s.id] || !(l >= 1 && l <= 4 && l % 1 === 0)) throw new Error("species needs a new id= and level=1..4");
      at[s.id] = s; (rows[l] = rows[l] || []).push(s);
    });
    Object.keys(rows).forEach(function (l) {
      if (rows[l].length > 4) throw new Error("at most 4 species on a level");
      rows[l].forEach(function (s, i) { s.x = 300 * (i + 0.5) / rows[l].length; s.y = 180 - l * 40; });
    });
    return eats.map(function (e, i) {
      var a = at[e.from], b = at[e.to];
      if (!a || !b || b.level <= a.level) throw new Error("eats goes from a lower level to a higher one");
      var y1 = a.y - 11, y2 = b.y + 11, ang = Math.atan2(y2 - y1, b.x - a.x);
      return D.part("link" + (i + 1), D.p(D.xy([[a.x, y1], [b.x, y2]])) + D.p(D.xy([[b.x - 6 * Math.cos(ang - 0.5), y2 - 6 * Math.sin(ang - 0.5)], [b.x, y2], [b.x - 6 * Math.cos(ang + 0.5), y2 - 6 * Math.sin(ang + 0.5)]])));
    }).join("") + sp.map(function (s) { return D.part(s.id, '<rect x="' + (s.x - 34) + '" y="' + (s.y - 11) + '" width="68" height="22" rx="11" fill="#0f172a" stroke="#86efac" stroke-width="2"/>' + D.t(s.x, s.y + 4, String(s.name || s.id).slice(0, 11))); }).join("");
  });

  wtKit("biology.cell", function (items, o) {
    var plant = o.type === "plant";
    if (!plant && o.type !== "animal") throw new Error("type=plant or animal");
    function label(x, y, tx, ty, s) { return D.p(D.xy([[x, y], [tx, ty - 3]]), "#64748b", 1) + D.t(tx, ty, s, null, tx < 150 ? "end" : "start"); }
    function oval(x, y, rx, ry, c, f) { return '<ellipse cx="' + x + '" cy="' + y + '" rx="' + rx + '" ry="' + ry + '" fill="' + (f || "none") + '" stroke="' + c + '" stroke-width="2"/>'; }
    var shape = plant ? '<rect x="85" y="22" width="130" height="116" rx="10" fill="#0f172a" stroke="#67e8f9" stroke-width="2"/>' : oval(150, 80, 70, 60, "#67e8f9", "#0f172a");
    var out = D.part("membrane", shape + label(plant ? 85 : 81, 70, 66, 70, "membrane"));
    if (plant) out += D.part("wall", '<rect x="78" y="15" width="144" height="130" rx="14" fill="none" stroke="#86efac" stroke-width="4"/>' + label(80, 30, 66, 28, "cell wall"));
    out += D.part("cytoplasm", label(105, 112, 66, 118, "cytoplasm"));
    out += D.part("nucleus", oval(plant ? 112 : 130, plant ? 54 : 70, 20, 18, "#f9a8d4") + D.c(plant ? 112 : 130, plant ? 54 : 70, 5, "#f9a8d4", "#f9a8d4") + label(plant ? 112 : 130, plant ? 38 : 54, 232, 14, "nucleus"));
    out += D.part("mitochondrion", oval(180, 108, 17, 9, "#fb923c") + D.p("M168 108l6 -5l6 10l6 -10l6 5", "#fb923c", 1) + label(196, 108, 232, 112, "mitochondrion"));
    if (plant) out += D.part("vacuole", oval(158, 86, 30, 22, "#a78bfa") + label(188, 82, 232, 78, "vacuole")) + D.part("chloroplast", oval(190, 42, 16, 9, "#4ade80", "#14532d") + label(204, 42, 232, 44, "chloroplast"));
    return out;
  });
})();
