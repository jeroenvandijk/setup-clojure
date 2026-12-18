import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import * as os from 'node:os';
import * as fs from 'node:fs';
import * as core from '@actions/core';
import * as tc from '@actions/tool-cache';
import * as bb from '../lib/babashka.js';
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
vi.mock("node:fs", (async function () {
return Object.assign(({}), (await vi.importActual("node:fs")), ({"readdirSync": vi.fn()}), ({"existsSync": vi.fn()}));

}));
var mockGlibcSystem = function () {
fs.readdirSync.mockReturnValue(["ld-linux-x86-64.so.2"]);
fs.existsSync.mockReturnValue(true);
return undefined;

};
var mockMuslSystem = function () {
fs.readdirSync.mockReturnValue(["ld-musl-x86_64.so.1"]);
fs.existsSync.mockReturnValue(true);
return undefined;

};
vi.mock("@actions/tool-cache");
vi.mock("@actions/core");
describe("babashka tests", (function () {
beforeEach((function () {
vi.resetAllMocks();
return undefined;

}));
describe("getLatestBabashka", (function () {
it("uses tag_name as latest version", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_1 = (await bb.getLatestBabashka());
expect(res_1).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/babashka/babashka/releases/latest", undefined);
return undefined;

}));
it("supports authorization", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v1.2.3"})}));
const res_2 = (await bb.getLatestBabashka("token 123"));
expect(res_2).toBe("1.2.3");
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/babashka/babashka/releases/latest", ({"Authorization": "token 123"}));
return undefined;

}));
it("throws on http client error", (async function () {
mocks.getJson.mockRejectedValueOnce((new Error("some error")));
(await expect(bb.getLatestBabashka()).rejects.toThrow("some error"));
return undefined;

}));
it("throws on wrong client answer", (async function () {
mocks.getJson.mockResolvedValueOnce(({"result": ({"foo": "bar"})}));
(await expect(bb.getLatestBabashka()).rejects.toThrow("Can't obtain latest Babashka version"));
return undefined;

}));
return undefined;

}));
describe("getArtifactName", (function () {
test.each([({"platform": "win32", "artifact": "babashka-1.2.3-windows-amd64.zip"}), ({"platform": "darwin", "artifact": "babashka-1.2.3-macos-amd64.tar.gz"}), ({"platform": "linux", "artifact": "babashka-1.2.3-linux-amd64.tar.gz"}), ({"platform": "foobar", "artifact": "babashka-1.2.3-linux-amd64.tar.gz"})])("$platform -> $artifact", (function (p__1) {
const map___3_5 = p__1;
const map___3_6 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___3_5))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___3_5))) ? (map___3_5) : (squint_core.seq_to_map_for_destructuring(map___3_5)))) : (map___3_5));
const platform_7 = squint_core.get(map___3_6, "platform");
const artifact_8 = squint_core.get(map___3_6, "artifact");
mockGlibcSystem();
os.platform.mockReturnValueOnce(platform_7);
expect(bb.getArtifactName("1.2.3")).toBe(artifact_8);
return undefined;

}));
it("uses the static artifact on musl", (function () {
mockMuslSystem();
os.platform.mockReturnValueOnce("linux");
expect(bb.getArtifactName("1.2.3")).toBe("babashka-1.2.3-linux-amd64-static.tar.gz");
return undefined;

}));
it("uses the static artifact without the glibc loader", (function () {
fs.readdirSync.mockReturnValue([]);
fs.existsSync.mockReturnValue(false);
os.platform.mockReturnValueOnce("linux");
expect(bb.getArtifactName("1.2.3")).toBe("babashka-1.2.3-linux-amd64-static.tar.gz");
return undefined;

}));
it("uses the static artifact when /lib is unreadable", (function () {
fs.readdirSync.mockImplementation((function () {
throw (new Error("ENOENT"));
return undefined;

}));
os.platform.mockReturnValueOnce("linux");
expect(bb.getArtifactName("1.2.3")).toBe("babashka-1.2.3-linux-amd64-static.tar.gz");
return undefined;

}));
it("uses the static artifact on aarch64", (function () {
mockGlibcSystem();
os.platform.mockReturnValueOnce("linux");
os.arch.mockReturnValueOnce("arm64");
expect(bb.getArtifactName("1.2.3")).toBe("babashka-1.2.3-linux-aarch64-static.tar.gz");
return undefined;

}));
return undefined;

}));
describe("getArtifactUrl", (function () {
test.each([({"platform": "win32", "artifact": "babashka-1.2.3-windows-amd64.zip"}), ({"platform": "darwin", "artifact": "babashka-1.2.3-macos-amd64.tar.gz"}), ({"platform": "linux", "artifact": "babashka-1.2.3-linux-amd64.tar.gz"}), ({"platform": "foobar", "artifact": "babashka-1.2.3-linux-amd64.tar.gz"})])("$platform -> $artifact", (function (p__2) {
const map___9_11 = p__2;
const map___9_12 = ((squint_core.truth_(squint_core.sequential_QMARK_(map___9_11))) ? (((squint_core.truth_(squint_core.vector_QMARK_(map___9_11))) ? (map___9_11) : (squint_core.seq_to_map_for_destructuring(map___9_11)))) : (map___9_11));
const platform_13 = squint_core.get(map___9_12, "platform");
const artifact_14 = squint_core.get(map___9_12, "artifact");
mockGlibcSystem();
os.platform.mockReturnValueOnce(platform_13);
expect(bb.getArtifactUrl("1.2.3")).toBe(`${"https://github.com/babashka/babashka/releases/download/v1.2.3/"}${artifact_14??''}`);
return undefined;

}));
return undefined;

}));
describe("extract", (function () {
it("detects zip", (function () {
bb.extract("foobar.zip");
expect(tc.extractZip).toHaveBeenCalled();
expect(tc.extractTar).not.toHaveBeenCalled();
return undefined;

}));
it("detects tar.gz", (function () {
bb.extract("foobar.tar.gz");
expect(tc.extractZip).not.toHaveBeenCalled();
expect(tc.extractTar).toHaveBeenCalled();
return undefined;

}));
return undefined;

}));
describe("setup", (function () {
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await bb.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("Babashka", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("uses cache", (async function () {
tc.find.mockReturnValueOnce("/foo/bar");
(await bb.setup("1.2.3"));
expect(tc.find).toHaveBeenCalledWith("Babashka", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/foo/bar");
return undefined;

}));
it("fetches exact version", (async function () {
mockGlibcSystem();
tc.downloadTool.mockResolvedValueOnce("/foo/bb.tar.gz");
tc.extractTar.mockResolvedValueOnce("/bar/baz");
(await bb.setup("1.2.3", "token 123"));
expect(tc.find).toHaveBeenCalledWith("Babashka", "1.2.3");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/babashka/babashka/releases/download/v1.2.3/babashka-1.2.3-linux-amd64.tar.gz", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "Babashka", "1.2.3");
expect(core.addPath).toHaveBeenCalledWith("/bar/baz");
return undefined;

}));
it("fetches latest version", (async function () {
mockGlibcSystem();
mocks.getJson.mockResolvedValueOnce(({"result": ({"tag_name": "v9.9.9"})}));
tc.downloadTool.mockResolvedValueOnce("/foo/bb.tar.gz");
tc.extractTar.mockResolvedValueOnce("/bar/baz");
(await bb.setup("latest", "token 123"));
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/babashka/babashka/releases/latest", ({"Authorization": "token 123"}));
expect(tc.find).toHaveBeenCalledWith("Babashka", "9.9.9");
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/babashka/babashka/releases/download/v9.9.9/babashka-9.9.9-linux-amd64.tar.gz", undefined, "token 123");
expect(tc.cacheDir).toHaveBeenCalledWith("/bar/baz", "Babashka", "9.9.9");
expect(core.addPath).toHaveBeenCalledWith("/bar/baz");
return undefined;

}));
return undefined;

}));
return undefined;

}));
