// Loads every kit file the app loads, and compiles a lesson in the app's order.
import { readFileSync, readdirSync } from "node:fs";
import vm from "node:vm";

const notes = new URL("../../app/src/main/assets/notes/", import.meta.url);
const box = {};
vm.createContext(box);
const folder = readdirSync(new URL("lecture/", notes)).filter((f) => f.endsWith(".js")).sort();
for (const f of ["lecture-kits.js", "lecture-kits-more.js", ...folder.map((f) => `lecture/${f}`)])
  vm.runInContext(readFileSync(new URL(f, notes), "utf8"), box, { filename: f });

export function compile(src) {
  // label, value, move and flow steps are checked as "show" steps, which keeps one line per line
  const actions = box.wtActions.compile(src);
  let script = actions.check, from = src.split("\n").map((_, i) => i + 1);
  const scenes = {}, errors = [...actions.errors];
  for (const kit of [box.wtKitBase, box.wtKitsMore, box.wtKits]) {
    const out = kit.compile(script), input = script.split("\n"), next = [];
    const bad = new Set(out.errors.map((e) => e.line)), made = out.script.split("\n");
    errors.push(...out.errors.map((e) => ({ ...e, line: from[e.line - 1] })));
    // a compiled figure swallows its "#@+" lines, so remember where each output line came from
    for (let i = 0; i < input.length; i++) {
      const fig = /^\s*#@fig\s/.test(input[i]);
      const drawn = fig && !bad.has(i + 1) && made[next.length]?.startsWith("#@art ");
      if (!bad.has(i + 1)) next.push(from[i]);
      if (fig && (drawn || bad.has(i + 1))) while (/^\s*#@\+/.test(input[i + 1] ?? "")) i++;
    }
    script = out.script;
    from = next;
    Object.assign(scenes, out.scenes);
  }
  // one clear message for a step action the player does not have
  actions.check.split("\n").forEach((l, i) => {
    const m = l.trim().match(/^#@step\s+\S+\s+(\S+)/);
    if (!m || /^(show|hide|focus|reset)$/.test(m[1])) return;
    for (let k = errors.length - 1; k >= 0; k--) if (errors[k].line === i + 1) errors.splice(k, 1);
    errors.push({ line: i + 1, message: `unknown step ${m[1]}` });
  });
  return { script, scenes, errors };
}
