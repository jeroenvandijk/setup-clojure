import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import * as core from '@actions/core';
import * as cache from '@actions/cache';
import * as lein from '../lib/leiningen.js';
import * as boot from '../lib/boot.js';
import * as cli from '../lib/cli.js';
import * as bb from '../lib/babashka.js';
import * as cljKondo from '../lib/clj-kondo.js';
import * as cljfmt from '../lib/cljfmt.js';
import * as cljstyle from '../lib/cljstyle.js';
import * as zprint from '../lib/zprint.js';
import * as utils from '../lib/utils.js';
import { main } from '../lib/entrypoint.js';
beforeEach((function () {
vi.clearAllMocks();
return undefined;

}));
vi.mock("@actions/core");
vi.mock("@actions/cache");
vi.mock("../lib/leiningen.js");
vi.mock("../lib/boot.js");
vi.mock("../lib/cli.js");
vi.mock("../lib/babashka.js");
vi.mock("../lib/clj-kondo.js");
vi.mock("../lib/cljfmt.js");
vi.mock("../lib/cljstyle.js");
vi.mock("../lib/zprint.js");
vi.mock("../lib/utils.js");
describe("setup-clojure", (function () {
const inputs_1 = squint_core.atom(({}));
beforeEach((function () {
vi.resetAllMocks();
squint_core.reset_BANG_(inputs_1, ({}));
core.getInput.mockImplementation((function (key) {
return squint_core.deref(inputs_1)[key];

}));
core.getState.mockImplementation((function () {
return "main";

}));
cache.restoreCache.mockImplementation((async function (_paths, _primaryKey, _restoreKeys, _options, _enableCrossOsArchive) {
return Promise.resolve("");

}));
cache.saveCache.mockImplementation((async function (_paths, _key, _enableCrossOsArchive, _options) {
return Promise.resolve(0);

}));
return undefined;

}));
it("sets up Leiningen", (async function () {
(squint_core.deref(inputs_1)["lein"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(lein.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc", undefined);
return undefined;

}));
it("forwards the codeberg token to Leiningen setup", (async function () {
(squint_core.deref(inputs_1)["lein"] = "2.13.0");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(squint_core.deref(inputs_1)["codeberg-token"] = "cbtoken");
(await main());
expect(lein.setup).toHaveBeenCalledWith("2.13.0", "Bearer abc", "token cbtoken");
return undefined;

}));
it("sets up Boot", (async function () {
(squint_core.deref(inputs_1)["boot"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(boot.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
it("sets up Clojure CLI tools from deprecated `tools-deps` option", (async function () {
(squint_core.deref(inputs_1)["tools-deps"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "auth token");
(await main());
expect(cli.setup).toHaveBeenCalledWith("1.2.3", "auth token", "Bearer auth token");
return undefined;

}));
it("sets up Clojure CLI tools", (async function () {
(squint_core.deref(inputs_1)["cli"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "auth token");
(await main());
expect(cli.setup).toHaveBeenCalledWith("1.2.3", "auth token", "Bearer auth token");
return undefined;

}));
it("sets up Babashka", (async function () {
(squint_core.deref(inputs_1)["bb"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(bb.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
it("sets up clj-kondo", (async function () {
(squint_core.deref(inputs_1)["clj-kondo"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(cljKondo.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
it("sets up cljfmt", (async function () {
(squint_core.deref(inputs_1)["cljfmt"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(cljfmt.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
it("sets up cljstyle", (async function () {
(squint_core.deref(inputs_1)["cljstyle"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(cljstyle.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
it("throws on cljstyle setup in Windows", (async function () {
(squint_core.deref(inputs_1)["cljstyle"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
utils.isWindows.mockReturnValue(true);
(await main());
expect(core.setFailed).toHaveBeenCalledWith("cljstyle on windows is not supported yet.");
return undefined;

}));
it("throws if none of Clojure tools is specified", (async function () {
(await main());
expect(core.setFailed).toHaveBeenCalledWith("You must specify at least one clojure tool.");
return undefined;

}));
it("coerce non-Error exception to string", (async function () {
(squint_core.deref(inputs_1)["bb"] = "1.2.3");
bb.setup.mockRejectedValueOnce("Unknown failure");
(await main());
expect(core.setFailed).toHaveBeenCalledWith("Unknown failure");
return undefined;

}));
it("sets up zprint", (async function () {
(squint_core.deref(inputs_1)["zprint"] = "1.2.3");
(squint_core.deref(inputs_1)["github-token"] = "abc");
(await main());
expect(zprint.setup).toHaveBeenCalledWith("1.2.3", "Bearer abc");
return undefined;

}));
return undefined;

}));
