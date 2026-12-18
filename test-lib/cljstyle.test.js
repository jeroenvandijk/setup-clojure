import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import * as os from 'node:os';
import * as core from '@actions/core';
import * as tc from '@actions/tool-cache';
import * as cljstyle from '../lib/cljstyle.js';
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
describe("cljstyle tests", (function () {
beforeEach((function () {
vi.resetAllMocks();
return undefined;

}));
describe("getLatestCljstyle", (function () {
it("uses tag_name as latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "1.2.3"})}));
const res_1 = (await cljstyle.getLatestCljstyle());
expect(res_1).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/greglook/cljstyle/releases/latest", undefined);
return undefined;

}));
it("supports authorization", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "1.2.3"})}));
const res_2 = (await cljstyle.getLatestCljstyle("token 123"));
expect(res_2).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/greglook/cljstyle/releases/latest", ({"Authorization": "token 123"}));
return undefined;

}));
it("throws on http client error", (async function () {
mocks.getJson.mockRejectedValueOnce((new Error("some error")));
(await expect(cljstyle.getLatestCljstyle()).rejects.toThrow("some error"));
return undefined;

}));
it("throws on wrong client answer", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"foo": "bar"})}));
(await expect(cljstyle.getLatestCljstyle()).rejects.toThrow("Can't obtain latest cljstyle version"));
return undefined;

}));
return undefined;

}));
describe("getArtifactName", (function () {
test.each([({"platform": "darwin", "artifact": "cljstyle_1.2.3_macos_amd64.zip"}), ({"platform": "linux", "artifact": "cljstyle_1.2.3_linux_amd64.zip"}), ({"platform": "foobar", "artifact": "cljstyle_1.2.3_linux_amd64.zip"})])("$platform -> $artifact", (function (p__7) {
const map___3_5 = p__7;
const map___3_6 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___3_5))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___3_5))) ? (map___3_5) : (squint_core.seq_to_map_for_destructuring(map___3_5)))) : (map___3_5));
const platform_7 = squint_core.get(map___3_6, "platform");
const artifact_8 = squint_core.get(map___3_6, "artifact");
os.platform.mockReturnValueOnce(platform_7);
expect(cljstyle.getArtifactName("1.2.3")).toBe(artifact_8);
return undefined;

}));
return undefined;

}));
describe("getArtifactUrl", (function () {
test.each([({"platform": "darwin", "version": "1.2.3", "artifact": "cljstyle_1.2.3_macos_amd64.zip"}), ({"platform": "linux", "version": "1.2.3", "artifact": "cljstyle_1.2.3_linux_amd64.zip"}), ({"platform": "foobar", "version": "1.2.3", "artifact": "cljstyle_1.2.3_linux_amd64.zip"}), ({"platform": "darwin", "version": "0.15.0", "artifact": "cljstyle_0.15.0_macos.zip"}), ({"platform": "linux", "version": "0.15.0", "artifact": "cljstyle_0.15.0_linux.zip"}), ({"platform": "foobar", "version": "0.15.0", "artifact": "cljstyle_0.15.0_linux.zip"})])("$platform -> $artifact", (function (p__8) {
const map___9_11 = p__8;
const map___9_12 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___9_11))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___9_11))) ? (map___9_11) : (squint_core.seq_to_map_for_destructuring(map___9_11)))) : (map___9_11));
const platform_13 = squint_core.get(map___9_12, "platform");
const version_14 = squint_core.get(map___9_12, "version");
const artifact_15 = squint_core.get(map___9_12, "artifact");
os.platform.mockReturnValueOnce(platform_13);
expect(cljstyle.getArtifactUrl(version_14)).toBe(`${"https://github.com/greglook/cljstyle/releases/download/"}${version_14??''}${"/"}${artifact_15??''}`);
return undefined;

}));
return undefined;

}));
describe("setup", (function () {
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await cljstyle.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("cljstyle", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await cljstyle.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("cljstyle", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("fetches exact version", (async function () {
tc.downloadTool.mockResolvedValueOnce("/foo/cljstyle.tar.gz");
tc.extractZip.mockResolvedValueOnce("/bar/baz");
tc.cacheDir.mockResolvedValueOnce("/qux");
(await cljstyle.setup("1.2.3", "token 123"));
expect(tc.find).toHaveBeenCalledWith("cljstyle", "1.2.3");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/greglook/cljstyle/releases/download/1.2.3/cljstyle_1.2.3_linux_amd64.zip", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "cljstyle", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/qux");
return undefined;

}));
it("fetches latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v9.9.9"})}));
tc.downloadTool.mockResolvedValueOnce("/foo/cljstyle.tar.gz");
tc.extractZip.mockResolvedValueOnce("/bar/baz");
tc.cacheDir.mockResolvedValueOnce("/qux");
(await cljstyle.setup("latest", "token 123"));
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/greglook/cljstyle/releases/latest", ({"Authorization": "token 123"}));
expect(tc.find).toHaveBeenCalledWith("cljstyle", "9.9.9");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/greglook/cljstyle/releases/download/9.9.9/cljstyle_9.9.9_linux_amd64.zip", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "cljstyle", "9.9.9");
expect(core.addPath).toHaveBeenCalledWith("/qux");
return undefined;

}));
return undefined;

}));
return undefined;

}));
