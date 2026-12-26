// All figure types draw, steps find their parts, errors keep their line: node scripts/lecture/engine.test.mjs
import { readFileSync, readdirSync } from "node:fs";
import assert from "node:assert";
import { compile } from "./load.mjs";

const src = readdirSync(new URL(".", import.meta.url)).filter((f) => f.endsWith(".wtl")).sort()
  .map((f) => readFileSync(new URL(f, import.meta.url), "utf8")).join("");
const reg = JSON.parse(readFileSync(new URL("../../app/src/main/assets/notes/lecture/registry.json", import.meta.url), "utf8"));
const good = compile(src);
assert.deepStrictEqual(good.errors, []);
const types = Object.keys(reg.kits).length;
assert.strictEqual(Object.keys(good.scenes).length, types);
assert.strictEqual((good.script.match(/kitstep:/g) || []).length, types);
assert.deepStrictEqual(compile(src + "#@fig geometry.venn\n#@+ set\nSpoken.\n#@fig bad.type").errors.map((e) => e.line - src.split("\n").length), [0, 3]);

for (const bad of ["#@fig graph.nothing", "#@fig geometry.triangle a=1 b=1 c=9", "#@step f13 label a", "#@step f7 spin demand", "#@step f0 focus nowhere"]) {
  const found = compile(src + bad).errors;
  assert.strictEqual(found.length, 1, bad);
  assert.strictEqual(found[0].line, src.split("\n").length, bad);
}
console.log(`ok: ${types} figure types`);
