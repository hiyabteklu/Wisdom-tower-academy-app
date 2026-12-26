// Checks a lesson file: node scripts/lecture/check.mjs lesson.wtl
import { readFileSync } from "node:fs";
import vm from "node:vm";

const here = new URL("../../app/src/main/assets/notes/lecture-kits.js", import.meta.url);
const box = {};
vm.createContext(box);
vm.runInContext(readFileSync(here, "utf8"), box);

const src = readFileSync(process.argv[2], "utf8");
const problems = [...box.wtKits.compile(src).errors];
const lines = src.split("\n").map((l) => l.trim());
lines.forEach((l, i) => {
  const say = (message) => problems.push({ line: i + 1, message });
  if (/^@(section|title|write|tex|pop|emoji|choice)\b/.test(l)) say("command without #");
  else if (l && !/^[#@]/.test(l) && /\\[a-z]+|\$|\*\*|[_^]\{?\w/i.test(l)) say("LaTeX or Markdown in a spoken line");
  if (/^@ask\b/.test(l)) {
    const next = lines.slice(i + 1).find((x) => x) || "";
    if (!/^#?@choice\s/.test(next) || next.split("|").filter((c) => /(^|choice\s+)\s*\*/.test(c.trim())).length !== 1)
      say("quiz needs choices with exactly one *");
  }
});
problems.sort((a, b) => a.line - b.line).forEach((p) => console.log(`line ${p.line}: ${p.message}`));
console.log(problems.length ? `${problems.length} problem(s)` : "no problems");
process.exit(problems.length ? 1 : 0);
