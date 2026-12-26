/* circuit.loop: one source and a loop. "#@+ source label=12V", then "#@+ comp id=R1 type=resistor label=R1".
 * Types: resistor capacitor inductor lamp switch. Components with the same group= are in parallel. */
wtKit("circuit.loop", function (items) {
  var source = "", groups = [], byName = {}, used = { V: true };
  function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/"/g, "&quot;"); }
  function p(d, c) { return '<path d="' + d + '" fill="none" stroke="' + (c || "#94a3b8") + '" stroke-width="2"/>'; }
  function t(x, y, s, a) { return '<text x="' + x + '" y="' + y + '" fill="#e2e8f0" font-size="10" font-weight="700" text-anchor="' + (a || "middle") + '">' + esc(s) + "</text>"; }
  items.forEach(function (it) {
    if (it._[0] === "source") { source = it.label || "V"; return; }
    if (it._[0] !== "comp" || !/^(resistor|capacitor|inductor|lamp|switch)$/.test(it.type) || !it.id) throw new Error("each line is: comp id=.. type=..");
    if (used[it.id]) throw new Error(it.id + " used twice");
    used[it.id] = true;
    if (it.group && byName[it.group]) byName[it.group].push(it);
    else { groups.push([it]); if (it.group) byName[it.group] = groups[groups.length - 1]; }
  });
  if (!source || !groups.length || groups.length > 4 || groups.some(function (g) { return g.length > 3; })) throw new Error("need a source, 1 to 4 places and at most 3 in parallel");
  function symbol(type, x, y) {
    var a = "M" + (x - 16) + " " + y;
    if (type === "resistor") return p(a + "l4 -6l6 12l6 -12l6 12l6 -12l4 6", "#67e8f9");
    if (type === "capacitor") return p(a + "h12m0 -9v18m8 -18v18m0 -9h12", "#67e8f9");
    if (type === "inductor") return p(a + "a4 4 0 0 1 8 0a4 4 0 0 1 8 0a4 4 0 0 1 8 0a4 4 0 0 1 8 0", "#67e8f9");
    if (type === "lamp") return p(a + "h8a8 8 0 1 0 16 0a8 8 0 1 0 -16 0m3 -5l10 10m0 -10l-10 10m13 -5h8", "#fde047");
    return p(a + "h6l18 -10m2 10h6", "#f9a8d4");
  }
  var out = p("M24 40V74M24 86V128H284V40") + p("M14 74H34M19 86H29", "#fde047"), end = 24, slot = 240 / groups.length;
  var body = '<g data-part="V">' + t(36, 96, source, "start") + "</g>";
  groups.forEach(function (g, i) {
    var x = 36 + (i + 0.5) * slot;
    out += p("M" + end + " 40H" + (x - 22)) + p("M" + (x - 22) + " 40V" + (40 + 30 * (g.length - 1)) + "M" + (x + 22) + " 40V" + (40 + 30 * (g.length - 1)));
    g.forEach(function (c, k) {
      var y = 40 + 30 * k;
      body += '<g data-part="' + esc(c.id) + '">' + p("M" + (x - 22) + " " + y + "h6M" + (x + 16) + " " + y + "h6") + symbol(c.type, x, y) + t(x, y - 11, c.label || c.id) + "</g>";
    });
    end = x + 22;
  });
  return out + p("M" + end + " 40H284") + body;
});
