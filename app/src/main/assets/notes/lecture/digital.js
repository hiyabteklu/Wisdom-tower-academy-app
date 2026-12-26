/* digital.gates: "#@+ gate id=g1 type=and in=A,B". Types: and or not nand nor xor. An input that is not a gate id is a signal. */
wtKit("digital.gates", function (items) {
  var KINDS = /^(and|or|not|nand|nor|xor)$/, gates = {}, signals = [], order = [];
  items.forEach(function (it) {
    if (it._[0] !== "gate" || !it.id || !KINDS.test(it.type) || !it["in"]) throw new Error("each line is: gate id=.. type=.. in=..");
    var ins = it["in"].split(",");
    if (ins.length !== (it.type === "not" ? 1 : 2)) throw new Error(it.id + ": wrong number of inputs");
    var level = 1;
    ins.forEach(function (n) {
      if (gates[n]) level = Math.max(level, gates[n].level + 1);
      else if (signals.indexOf(n) < 0) signals.push(n);
    });
    if (gates[it.id]) throw new Error(it.id + " used twice");
    gates[it.id] = { id: it.id, type: it.type, ins: ins, level: level };
    order.push(gates[it.id]);
  });
  if (!order.length || order.length > 6 || signals.length > 6) throw new Error("use 1 to 6 gates and at most 6 signals");
  var deep = Math.max.apply(null, order.map(function (g) { return g.level; })), count = {}, at = {};
  signals.forEach(function (s, i) { at[s] = [22, (i + 0.5) * 160 / signals.length]; });
  order.forEach(function (g) { count[g.level] = (count[g.level] || 0) + 1; });
  var seen = {};
  order.forEach(function (g) {
    seen[g.level] = (seen[g.level] || 0) + 1;
    g.x = 30 + g.level * 240 / (deep + 0.5) - 20;
    g.y = (seen[g.level] - 0.5) * 160 / count[g.level];
    at[g.id] = [g.x + 18, g.y];
  });
  function p(d, c) { return '<path d="' + d + '" fill="none" stroke="' + c + '" stroke-width="2"/>'; }
  function t(x, y, s) { return '<text x="' + x + '" y="' + y + '" fill="#e2e8f0" font-size="10" font-weight="700" text-anchor="middle">' + String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>"; }
  var out = signals.map(function (s) { return t(10, at[s][1] + 3, s); }).join("");
  order.forEach(function (g) {
    var x = g.x, y = g.y, body, wires = "";
    g.ins.forEach(function (n, i) {
      var iy = g.ins.length === 1 ? y : y + (i ? 6 : -6), from = at[n], mid = x - 24 + i * 6;
      wires += p("M" + from[0] + " " + from[1] + "H" + mid + "V" + iy + "H" + (x - 12), "#94a3b8");
    });
    if (g.type === "not") body = "M" + (x - 12) + " " + (y - 10) + "L" + (x + 10) + " " + y + "L" + (x - 12) + " " + (y + 10) + "Z";
    else if (/and$/.test(g.type)) body = "M" + (x - 12) + " " + (y - 12) + "h12a12 12 0 0 1 0 24h-12Z";
    else body = "M" + (x - 14) + " " + (y - 12) + "Q" + (x + 4) + " " + (y - 12) + " " + (x + 12) + " " + y + "Q" + (x + 4) + " " + (y + 12) + " " + (x - 14) + " " + (y + 12) + "Q" + (x - 6) + " " + y + " " + (x - 14) + " " + (y - 12) + "Z";
    if (g.type === "xor") body += "M" + (x - 18) + " " + (y - 12) + "q8 12 0 24";
    var bubble = /^(not|nand|nor)$/.test(g.type) ? '<circle cx="' + (x + 15) + '" cy="' + y + '" r="3" fill="none" stroke="#fde047" stroke-width="2"/>' : p("M" + (x + 12) + " " + y + "h6", "#94a3b8");
    out += '<g data-part="' + g.id + '">' + wires + p(body, "#67e8f9") + bubble + t(x, y - 15, g.type.toUpperCase()) + "</g>";
  });
  var last = order[order.length - 1];
  return out + p("M" + (last.x + 18) + " " + last.y + "H286", "#fde047") + t(293, last.y + 3, "Y");
});
