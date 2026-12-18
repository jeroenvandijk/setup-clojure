import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import * as os from 'node:os';
import * as core from '@actions/core';
import * as tc from '@actions/tool-cache';
import * as cljKondo from '../lib/clj-kondo.js';
beforeEach((function () {
vi.clearAllMocks();
return undefined;

}));
var mocks = vi.hoisted((function () {
return ({"getJson": vi.fn()});

}));
vi.mock("@actions/http-client", (function () {
return ({"HttpClient": (function () {
return ({"getJson": mocks.getJson});

})});

}));
vi.mock("node:os");
vi.mock("@actions/tool-cache");
vi.mock("@actions/core");
describe("clj-kondo tests", (function () {
beforeEach((function () {
vi.resetAllMocks();
return undefined;

}));
describe("getLatestCljKondo", (function () {
it("uses tag_name as latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_1 = (await cljKondo.getLatestCljKondo());
expect(res_1).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest", undefined);
return undefined;

}));
it("supports authorization", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_2 = (await cljKondo.getLatestCljKondo("token 123"));
expect(res_2).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest", ({"Authorization": "token 123"}));
return undefined;

}));
it("throws on http client error", (async function () {
mocks.getJson.mockRejectedValueOnce((new Error("some error")));
(await expect(cljKondo.getLatestCljKondo()).rejects.toThrow("some error"));
return undefined;

}));
it("throws on wrong client answer", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"foo": "bar"})}));
(await expect(cljKondo.getLatestCljKondo()).rejects.toThrow("Can't obtain latest clj-kondo version"));
return undefined;

}));
return undefined;

}));
describe("getArtifactName", (function () {
test.each([({"platform": "win32", "artifact": "clj-kondo-1.2.3-windows-amd64.zip"}), ({"platform": "darwin", "artifact": "clj-kondo-1.2.3-macos-amd64.zip"}), ({"platform": "linux", "artifact": "clj-kondo-1.2.3-linux-amd64.zip"}), ({"platform": "foobar", "artifact": "clj-kondo-1.2.3-linux-amd64.zip"})])("$platform -> $artifact", (function (p__3) {
const map___3_5 = p__3;
const map___3_6 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___3_5))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___3_5))) ? (map___3_5) : (squint_core.seq_to_map_for_destructuring(map___3_5)))) : (map___3_5));
const platform_7 = squint_core.get(map___3_6, "platform");
const artifact_8 = squint_core.get(map___3_6, "artifact");
os.platform.mockReturnValueOnce(platform_7);
expect(cljKondo.getArtifactName("1.2.3")).toBe(artifact_8);
return undefined;

}));
return undefined;

}));
describe("getArtifactUrl", (function () {
test.each([({"platform": "win32", "artifact": "clj-kondo-1.2.3-windows-amd64.zip"}), ({"platform": "darwin", "artifact": "clj-kondo-1.2.3-macos-amd64.zip"}), ({"platform": "linux", "artifact": "clj-kondo-1.2.3-linux-amd64.zip"}), ({"platform": "foobar", "artifact": "clj-kondo-1.2.3-linux-amd64.zip"})])("$platform -> $artifact", (function (p__4) {
const map___9_11 = p__4;
const map___9_12 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___9_11))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___9_11))) ? (map___9_11) : (squint_core.seq_to_map_for_destructuring(map___9_11)))) : (map___9_11));
const platform_13 = squint_core.get(map___9_12, "platform");
const artifact_14 = squint_core.get(map___9_12, "artifact");
os.platform.mockReturnValueOnce(platform_13);
expect(cljKondo.getArtifactUrl("1.2.3")).toBe(`${"https://github.com/clj-kondo/clj-kondo/releases/download/v1.2.3/"}${artifact_14??''}`);
return undefined;

}));
return undefined;

}));
describe("setup", (function () {
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await cljKondo.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("clj-kondo", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await cljKondo.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("clj-kondo", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("fetches exact version", (async function () {
tc.downloadTool.mockResolvedValueOnce("/foo/cljKondo.tar.gz");
tc.extractZip.mockResolvedValueOnce("/bar/baz");
tc.cacheDir.mockResolvedValueOnce("/qux");
(await cljKondo.setup("1.2.3", "token 123"));
expect(tc.find).toHaveBeenCalledWith("clj-kondo", "1.2.3");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/clj-kondo/clj-kondo/releases/download/v1.2.3/clj-kondo-1.2.3-linux-amd64.zip", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "clj-kondo", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/qux");
return undefined;

}));
it("fetches latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v9.9.9"})}));
tc.downloadTool.mockResolvedValueOnce("/foo/cljKondo.tar.gz");
tc.extractZip.mockResolvedValueOnce("/bar/baz");
tc.cacheDir.mockResolvedValueOnce("/qux");
(await cljKondo.setup("latest", "token 123"));
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest", ({"Authorization": "token 123"}));
expect(tc.find).toHaveBeenCalledWith("clj-kondo", "9.9.9");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/clj-kondo/clj-kondo/releases/download/v9.9.9/clj-kondo-9.9.9-linux-amd64.zip", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "clj-kondo", "9.9.9");
expect(core.addPath).toHaveBeenCalledWith("/qux");
return undefined;

}));
return undefined;

}));
return undefined;

}));
