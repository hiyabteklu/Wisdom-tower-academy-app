/* computing.array: "#@+ cell value=5", 1 to 10 cells. Parts: cell1, cell2.. */
wtKit("computing.array", function (items) {
  if (!items.length || items.length > 10) throw new Error("use 1 to 10 cells");
  var w = Math.min(44, 290 / items.length), left = 150 - w * items.length / 2;
  return items.map(function (it, i) {
    var v = String(it.value === undefined ? "" : it.value).replace(/&/g, "&amp;").replace(/</g, "&lt;");
    if (it._[0] !== "cell" || !v || v.length > 4) throw new Error("each line is: cell value=.. (4 characters at most)");
    var x = left + i * w, mid = x + w / 2;
    return '<g data-part="cell' + (i + 1) + '"><rect x="' + x + '" y="60" width="' + w + '" height="36" fill="none" stroke="#67e8f9" stroke-width="2"/>' +
      '<text x="' + mid + '" y="82" fill="#e2e8f0" font-size="11" font-weight="700" text-anchor="middle">' + v + "</text>" +
      '<text x="' + mid + '" y="112" fill="#94a3b8" font-size="10" font-weight="700" text-anchor="middle">' + i + "</text></g>";
  }).join("");
});
