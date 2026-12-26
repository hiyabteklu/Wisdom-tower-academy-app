// Fails if registry.json and the kit files list different figure types: node scripts/lecture/registry.test.mjs
import { readFileSync, readdirSync } from "node:fs";
import assert from "node:assert";

const notes = new URL("../../app/src/main/assets/notes/", import.meta.url);
const read = (f) => readFileSync(new URL(f, notes), "utf8");
const types = (code, re) => [...code.matchAll(re)].map((m) => m[1]);
const inCode = [
  ...types(read("lecture-kits.js").match(/var TYPES = \{([^}]*)\}/)[1], /"([\w.]+)":/g),
  ...types(read("lecture-kits-more.js"), /^    "([\w.]+)": function/gm),
  ...readdirSync(new URL("lecture/", notes)).filter((f) => f.endsWith(".js"))
    .flatMap((f) => types(read(`lecture/${f}`), /^\s*wtKit\("([\w.]+)"/gm)),
].sort();
const inRegistry = Object.keys(JSON.parse(read("lecture/registry.json")).kits).sort();
assert.deepStrictEqual(inRegistry, inCode);
console.log(`ok: ${inCode.length} figure types match`);
