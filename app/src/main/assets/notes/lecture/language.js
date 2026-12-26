/* language.sentence: "#@+ word text=Abebe role=subject", 1 to 6 words or phrases. Parts: word1, word2.. */
wtKit("language.sentence", function (items) {
  if (!items.length || items.length > 6) throw new Error("use 1 to 6 words");
  var w = 300 / items.length, colours = ["#67e8f9", "#fde047", "#f9a8d4", "#86efac", "#c4b5fd", "#fdba74"];
  function t(x, y, s, c) {
    var size = Math.min(12, (w - 6) / (s.length * 0.56 || 1));
    if (size < 6) throw new Error("too long: " + s);
    return '<text x="' + x + '" y="' + y + '" fill="' + c + '" font-size="' + size.toFixed(1) + '" font-weight="700" text-anchor="middle">' + s.replace(/&/g, "&amp;").replace(/</g, "&lt;") + "</text>";
  }
  return items.map(function (it, i) {
    if (it._[0] !== "word" || !it.text) throw new Error("each line is: word text=.. role=..");
    var x = (i + 0.5) * w, c = colours[i];
    return '<g data-part="word' + (i + 1) + '">' + t(x, 70, it.text, "#e2e8f0") + '<path d="M' + (x - w / 2 + 4) + " 80H" + (x + w / 2 - 4) + '" stroke="' + c + '" stroke-width="3"/>' + t(x, 100, it.role || "", c) + "</g>";
  }).join("");
});
