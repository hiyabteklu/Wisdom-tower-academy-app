// Checks a lesson file: node scripts/lecture/check.mjs lesson.wtl
import { readFileSync } from "node:fs";
import vm from "node:vm";

const notes = new URL("../../app/src/main/assets/notes/", import.meta.url);
const reg = JSON.parse(readFileSync(new URL("lecture/registry.json", notes), "utf8"));
const box = {};
vm.createContext(box);
vm.runInContext(readFileSync(new URL("lecture-kits.js", notes), "utf8"), box);

const src = readFileSync(process.argv[2], "utf8");
const problems = [...box.wtKits.compile(src).errors];
const lines = src.split("\n").map((l) => l.trim());
let kit = null;
lines.forEach((l, i) => {
  const say = (message) => problems.push({ line: i + 1, message });
  const options = (text, allowed) => {
    for (const [, key] of text.replace(/"[^"]*"/g, (q) => q.replace(/=/g, "")).matchAll(/(\w+)=/g))
      if (![...allowed, "id", "hidden"].includes(key)) say(`unknown option ${key}`);
  };
  const cmd = l.match(/^#@(\w+|\+)\s*(.*)$/);
  if (cmd) {
    const [, name, rest] = cmd;
    const first = rest.split(/\s+/)[0];
    if (name === "+") {
      const item = kit && reg.kits[kit].items[first];
      if (!kit) say("#@+ without a figure above it");
      else if (!item) say(`${kit} has no item ${first}`);
      else options(rest, item);
      return;
    }
    kit = null;
    if (!reg.commands.includes(name)) say(`unknown command ${name}`);
    else if (name === "draw" && !reg.draw.includes(first)) say(`unknown drawing ${first}`);
    else if (name === "sfx" && !reg.sfx.includes(first)) say(`unknown sound ${first}`);
    else if (name === "fig" && reg.kits[first]) { kit = first; options(rest, reg.kits[first].options); }
    return;
  }
  kit = null;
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
