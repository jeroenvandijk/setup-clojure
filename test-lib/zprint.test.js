import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import * as os from 'node:os';
import * as core from '@actions/core';
import * as tc from '@actions/tool-cache';
import * as zprint from '../lib/zprint.js';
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
vi.mock("../lib/fs.js");
describe("zprint tests", (function () {
beforeEach((function () {
vi.resetAllMocks();
return undefined;

}));
describe("getLatestZprint", (function () {
it("uses tag_name as latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_1 = (await zprint.getLatestZprint());
expect(res_1).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/kkinnear/zprint/releases/latest", undefined);
return undefined;

}));
it("supports authorization", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_2 = (await zprint.getLatestZprint("token 123"));
expect(res_2).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/kkinnear/zprint/releases/latest", ({"Authorization": "token 123"}));
return undefined;

}));
it("throws on http client error", (async function () {
mocks.getJson.mockRejectedValueOnce((new Error("some error")));
(await expect(zprint.getLatestZprint()).rejects.toThrow("some error"));
return undefined;

}));
it("throws on wrong client answer", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"foo": "bar"})}));
(await expect(zprint.getLatestZprint()).rejects.toThrow("Can't obtain latest zprint version"));
return undefined;

}));
return undefined;

}));
describe("getArtifactName", (function () {
test.each([({"platform": "win32", "artifact": "zprint-filter-1.2.3"}), ({"platform": "darwin", "artifact": "zprintm-1.2.3"}), ({"platform": "linux", "artifact": "zprintl-1.2.3"}), ({"platform": "foobar", "artifact": "zprintl-1.2.3"})])("$platform -> $artifact", (function (p__9) {
const map___3_5 = p__9;
const map___3_6 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___3_5))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___3_5))) ? (map___3_5) : (squint_core.seq_to_map_for_destructuring(map___3_5)))) : (map___3_5));
const platform_7 = squint_core.get(map___3_6, "platform");
const artifact_8 = squint_core.get(map___3_6, "artifact");
os.platform.mockReturnValueOnce(platform_7);
expect(zprint.getArtifactName("1.2.3")).toBe(artifact_8);
return undefined;

}));
return undefined;

}));
describe("getArtifactUrl", (function () {
test.each([({"platform": "win32", "artifact": "zprint-filter-1.2.3"}), ({"platform": "darwin", "artifact": "zprintm-1.2.3"}), ({"platform": "linux", "artifact": "zprintl-1.2.3"}), ({"platform": "foobar", "artifact": "zprintl-1.2.3"})])("$platform -> $artifact", (function (p__10) {
const map___9_11 = p__10;
const map___9_12 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___9_11))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___9_11))) ? (map___9_11) : (squint_core.seq_to_map_for_destructuring(map___9_11)))) : (map___9_11));
const platform_13 = squint_core.get(map___9_12, "platform");
const artifact_14 = squint_core.get(map___9_12, "artifact");
os.platform.mockReturnValueOnce(platform_13);
expect(zprint.getArtifactUrl("1.2.3")).toBe(`${"https://github.com/kkinnear/zprint/releases/download/1.2.3/"}${artifact_14??''}`);
return undefined;

}));
return undefined;

}));
describe("setup", (function () {
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await zprint.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("zprint", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("fetches exact version", (async function () {
tc.downloadTool.mockResolvedValueOnce("/foo/zprint");
tc.cacheFile.mockResolvedValueOnce("/bar/zprint");
(await zprint.setup("1.2.3", "token 123"));
expect(tc.find).toHaveBeenCalledWith("zprint", "1.2.3");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/kkinnear/zprint/releases/download/1.2.3/zprintl-1.2.3", undefined, "token 123");
expect(tc.cacheFile).toHaveBeenCalledWith("/foo/zprint", "zprint", "zprint", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/bar/zprint");
return undefined;

}));
it("fetches latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v9.9.9"})}));
tc.downloadTool.mockResolvedValueOnce("/foo/zprint");
tc.cacheFile.mockResolvedValueOnce("/bar/zprint");
(await zprint.setup("latest", "token 123"));
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/kkinnear/zprint/releases/latest", ({"Authorization": "token 123"}));
expect(tc.find).toHaveBeenCalledWith("zprint", "9.9.9");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/kkinnear/zprint/releases/download/9.9.9/zprintl-9.9.9", undefined, "token 123");
expect(tc.cacheFile).toHaveBeenCalledWith("/foo/zprint", "zprint", "zprint", "9.9.9");
expect(core.addPath).toHaveBeenCalledWith("/bar/zprint");
return undefined;

}));
return undefined;

}));
return undefined;

}));
