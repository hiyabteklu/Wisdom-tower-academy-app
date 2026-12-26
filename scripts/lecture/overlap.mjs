// Reports figure labels that collide or leave the canvas: node scripts/lecture/overlap.mjs lesson.wtl
// Text width is estimated (0.56 of font size per character), so look at anything it reports.
import { readFileSync } from "node:fs";
import { compile } from "./load.mjs";

let count = 0;
const { scenes } = compile(readFileSync(process.argv[2], "utf8"));
for (const [name, scene] of Object.entries(scenes)) {
  const texts = [...scene().matchAll(/<text ([^>]*)>([^<]*)<\/text>/g)]
    .map(([, attrs, t]) => {
      const get = (k) => attrs.match(new RegExp(`(?:^| )${k}="([^"]+)"`))?.[1];
      const x = +get("x"), y = +get("y"), size = +get("font-size"), anchor = get("text-anchor");
      const w = t.replace(/&\w+;/g, "_").length * size * 0.56;
      const left = x - (anchor === "middle" ? w / 2 : anchor === "end" ? w : 0);
      return { t, left, right: left + w, top: y - size * 0.8, bottom: y + size * 0.2 };
    })
    .filter((b) => b.t);
  texts.forEach((a, i) => {
    const say = (m) => { count++; console.log(`${name}: ${m}`); };
    if (a.left < 0 || a.right > 300 || a.top < 0 || a.bottom > 160) say(`"${a.t}" leaves the canvas`);
    for (const b of texts.slice(i + 1))
      if (a.left < b.right - 1 && b.left < a.right - 1 && a.top < b.bottom - 1 && b.top < a.bottom - 1) say(`"${a.t}" overlaps "${b.t}"`);
  });
}
console.log(count ? `${count} label problem(s)` : "no label problems");
process.exit(count ? 1 : 0);
