/* Shared SVG helpers for kits. */
(function (root) {
  function esc(s) { return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/"/g, "&quot;"); }
  root.wtDraw = {
    esc: esc,
    t: function (x, y, s, c, a, z) { return '<text x="' + (+x).toFixed(1) + '" y="' + (+y).toFixed(1) + '" fill="' + (c || "#e2e8f0") + '" font-size="' + (z || 10) + '" font-weight="700" text-anchor="' + (a || "middle") + '">' + esc(s) + "</text>"; },
    p: function (d, c, w, f) { return '<path d="' + d + '" fill="' + (f || "none") + '" stroke="' + (c || "#94a3b8") + '" stroke-width="' + (w || 2) + '"/>'; },
    c: function (x, y, r, c, f) { return '<circle cx="' + (+x).toFixed(1) + '" cy="' + (+y).toFixed(1) + '" r="' + r + '" fill="' + (f || "#0f172a") + '" stroke="' + (c || "#67e8f9") + '" stroke-width="2"/>'; },
    part: function (id, body) { return '<g data-part="' + esc(id) + '">' + body + "</g>"; },
    nums: function (s) { var a = String(s === undefined ? "" : s).split(",").map(function (v) { return v.trim() === "" ? NaN : Number(v); }); if (a.some(function (v) { return !isFinite(v); })) throw new Error("expected numbers separated by commas"); return a; },
    xy: function (pts) { return "M" + pts.map(function (q) { return q[0].toFixed(1) + " " + q[1].toFixed(1); }).join("L"); }
  };
})(typeof window === "undefined" ? globalThis : window);
