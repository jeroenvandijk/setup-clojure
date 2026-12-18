import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import { fileURLToPath } from 'node:url';
import { dirname } from 'node:path';
import * as core from '@actions/core';
import * as exec from '@actions/exec';
import * as io from '@actions/io';
import * as tc from '@actions/tool-cache';
import * as os from 'node:os';
import * as crypto from 'node:crypto';
import * as fs from '../lib/fs.js';
import * as utils from '../lib/utils.js';
import { join } from 'path';
import { VERSION } from '../lib/version.js';
import * as tdeps from '../lib/cli.js';
beforeEach((function () {
vi.clearAllMocks();
return undefined;

}));
var test_dir = dirname(fileURLToPath(import.meta.url));
var toolPath = join(test_dir, "runner", "tools", "tdeps");
var tempPath = join(test_dir, "runner", "temp", "tdeps");
var downloadPath = join(test_dir, "runner", "download");
var cachePath = join(test_dir, "runner", "cache");
vi.mock("@actions/core");
vi.mock("@actions/exec");
vi.mock("@actions/io");
vi.mock("@actions/tool-cache");
vi.mock("../lib/fs.js");
vi.mock("node:os");
vi.mock("../lib/utils.js", (async function () {
return Object.assign(({}), (await vi.importActual("../lib/utils.js")), ({"getTempDir": vi.fn()}), ({"isMacOS": vi.fn()}));

}));
vi.mock("@actions/http-client", (function () {
return ({"HttpClient": vi.fn().mockImplementation((function () {
return ({"getJson": vi.fn().mockImplementation((function () {
return ({"result": ({"tag_name": "1.2.3"})});

}))});

}))});

}));
vi.mock("node:crypto");
describe("tdeps tests", (function () {
beforeAll((async function () {
(process.env["RUNNER_TOOL_CACHE"] = toolPath);
(process.env["RUNNER_TEMP"] = tempPath);
os.arch.mockReturnValue("x64");
os.platform.mockReturnValue("linux");
utils.getTempDir.mockReturnValue(tempPath);
crypto.randomUUID.mockReturnValue("123-123-123-123-123");
vi.spyOn(global.Math, "random").mockReturnValue(1);
return undefined;

}));
afterAll((async function () {
vi.spyOn(global.Math, "random").mockRestore();
vi.resetAllMocks();
delete process.env["RUNNER_TOOL_CACHE"];
delete process.env["RUNNER_TEMP"];
return undefined;

}));
it("Throws if invalid version", (async function () {
const msg_1 = "Unexpected HTTP response: 403";
tc.downloadTool.mockRejectedValueOnce((new Error(msg_1)));
(await expect(tdeps.setup("1000", "auth token")).rejects.toThrow(msg_1));
return undefined;

}));
it("Install clojure tools deps with normal version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await tdeps.setup("1.10.1.469", "auth token", "Bearer auth token"));
expect(tc.downloadTool).toHaveBeenCalledWith("https://download.clojure.org/install/linux-install-1.10.1.469.sh", join(tempPath, "123-123-123-123-123", "linux-install-1.10.1.469.sh"), "auth token");
expect(io.mkdirP).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools");
expect(exec.exec).toHaveBeenCalledWith("bash", [downloadPath, "--prefix", "/tmp/usr/local/opt/ClojureTools"]);
expect(tc.cacheDir).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools", "ClojureToolsDeps", `${"1.10.1-469-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("CLOJURE_INSTALL_DIR", "/tmp/usr/local/opt/ClojureTools");
expect(core.addPath).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools/bin");
return undefined;

}));
it("Install latest clojure tools deps", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await tdeps.setup("latest", "auth token"));
expect(tc.downloadTool).toHaveBeenCalledWith("https://download.clojure.org/install/linux-install-1.2.3.sh", join(tempPath, "123-123-123-123-123", "linux-install-1.2.3.sh"), "auth token");
expect(io.mkdirP).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools");
expect(exec.exec).toHaveBeenCalledWith("bash", [downloadPath, "--prefix", "/tmp/usr/local/opt/ClojureTools"]);
expect(tc.cacheDir).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools", "ClojureToolsDeps", `${"1.2.3-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("CLOJURE_INSTALL_DIR", "/tmp/usr/local/opt/ClojureTools");
expect(core.addPath).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools/bin");
return undefined;

}));
it("Supports macOS", (async function () {
utils.isMacOS.mockReturnValue(true);
fs.readFile.mockResolvedValueOnce("install -D");
fs.writeFile.mockResolvedValueOnce();
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await tdeps.setup("latest", "foo"));
expect(tc.downloadTool).toHaveBeenCalledWith("https://download.clojure.org/install/linux-install-1.2.3.sh", join(tempPath, "123-123-123-123-123", "linux-install-1.2.3.sh"), "foo");
expect(io.mkdirP).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools");
expect(fs.writeFile).toHaveBeenCalledWith(join(test_dir, "runner/download"), "$(brew --prefix coreutils)/bin/ginstall -D", "utf-8");
expect(exec.exec).toHaveBeenCalledWith("bash", [downloadPath, "--prefix", "/tmp/usr/local/opt/ClojureTools"]);
expect(tc.cacheDir).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools", "ClojureToolsDeps", `${"1.2.3-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("CLOJURE_INSTALL_DIR", "/tmp/usr/local/opt/ClojureTools");
expect(core.addPath).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools/bin");
return undefined;

}));
it("Uses version of clojure tools-deps installed in cache", (async function () {
tc.find.mockReturnValue(cachePath);
(await tdeps.setup("1.10.1.469", "auth token"));
expect(core.exportVariable).toHaveBeenCalledWith("CLOJURE_INSTALL_DIR", "/tmp/usr/local/opt/ClojureTools");
expect(core.addPath).toHaveBeenCalledWith("/tmp/usr/local/opt/ClojureTools/bin");
return undefined;

}));
return undefined;

}));
