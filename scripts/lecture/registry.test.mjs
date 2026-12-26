// Fails if registry.json and lecture-kits.js list different figure types: node scripts/lecture/registry.test.mjs
import { readFileSync } from "node:fs";
import assert from "node:assert";

const notes = new URL("../../app/src/main/assets/notes/", import.meta.url);
const code = readFileSync(new URL("lecture-kits.js", notes), "utf8");
const table = code.match(/var TYPES = \{([^}]*)\}/)[1];
const inCode = [...table.matchAll(/"([\w.]+)":/g)].map((m) => m[1]).sort();
const inRegistry = Object.keys(JSON.parse(readFileSync(new URL("lecture/registry.json", notes), "utf8")).kits).sort();
assert.deepStrictEqual(inRegistry, inCode);
console.log(`ok: ${inCode.length} figure types match`);
