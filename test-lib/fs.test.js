import * as squint_core from 'squint-cljs/core.js';
import { expect, it } from 'vitest';
import * as fs from '../lib/fs.js';
import * as fsp from 'node:fs/promises';
it("forwards the filesystem API without changing functions", (function () {
for (let G__1 of squint_core.iterable(["stat", "chmod", "readFile", "writeFile", "cp", "mkdir", "readdir"])) {
const name_2 = G__1;
expect(fs[name_2]).toBe(fsp[name_2])
};
return undefined;

}));
