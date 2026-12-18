import * as squint_core from 'squint-cljs/core.js';
import { vi, describe, it, test, expect, beforeEach, afterEach, beforeAll, afterAll } from 'vitest';
import { fileURLToPath } from 'node:url';
import { dirname } from 'node:path';
import * as core from '@actions/core';
import * as exec from '@actions/exec';
import * as io from '@actions/io';
import * as fs from '../lib/fs.js';
import * as tc from '@actions/tool-cache';
import * as os from 'node:os';
import { join } from 'path';
import { VERSION } from '../lib/version.js';
import * as leiningen from '../lib/leiningen.js';
beforeEach((function () {
vi.clearAllMocks();
return undefined;

}));
var test_dir = dirname(fileURLToPath(import.meta.url));
var toolPath = join(test_dir, "runner", "tools", "leiningen");
var tempPath = join(test_dir, "runner", "temp", "leiningen");
var downloadPath = join(test_dir, "runner", "download");
var jarDownloadPath = join(test_dir, "runner", "download", "leiningen.jar");
var zipDownloadPath = join(test_dir, "runner", "download", "leiningen.zip");
var cachePath = join(test_dir, "runner", "cache");
var httpError = function (statusCode) {
return Object.assign((new Error(`${"Unexpected HTTP response: "}${statusCode??''}`)), ({"httpStatusCode": statusCode}));

};
vi.mock("@actions/core");
vi.mock("@actions/exec");
vi.mock("@actions/io");
vi.mock("@actions/tool-cache");
vi.mock("node:os");
vi.mock("../lib/fs.js");
describe("leiningen tests", (function () {
beforeEach((async function () {
(process.env["RUNNER_TOOL_CACHE"] = toolPath);
(process.env["RUNNER_TEMP"] = tempPath);
os.arch.mockReturnValue("x64");
os.platform.mockReturnValue("linux");
vi.spyOn(global.Math, "random").mockReturnValue(1);
return undefined;

}));
afterEach((async function () {
vi.spyOn(global.Math, "random").mockRestore();
vi.resetAllMocks();
(global["fetch"] = undefined);
delete process.env["RUNNER_TOOL_CACHE"];
delete process.env["RUNNER_TEMP"];
return undefined;

}));
it("Throws if invalid version", (async function () {
const msg_1 = "Unexpected HTTP response: 403";
tc.downloadTool.mockRejectedValueOnce((new Error(msg_1)));
(await expect(leiningen.setup("1000")).rejects.toThrow(msg_1));
return undefined;

}));
it("Install leiningen with normal version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("2.9.1"));
expect(tc.downloadTool).toHaveBeenNthCalledWith(1, "https://raw.githubusercontent.com/technomancy/leiningen/2.9.1/bin/lein", join(tempPath, "lein"), undefined);
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar", expect.any(String), undefined);
expect(io.mkdirP).toHaveBeenNthCalledWith(1, join(tempPath, "temp_2000000000"));
expect(io.mkdirP).toHaveBeenNthCalledWith(2, join(tempPath, "temp_2000000000", "leiningen", "bin"));
expect(io.mkdirP).toHaveBeenNthCalledWith(3, join(tempPath, "temp_2000000000", "leiningen", "self-installs"));
expect(io.mv).toHaveBeenCalledWith(jarDownloadPath, join(tempPath, "temp_2000000000", "leiningen", "self-installs", "leiningen-2.9.1-standalone.jar"));
expect(exec.exec.mock.calls[0]).toMatchObject(["./lein version", [], ({"cwd": join(tempPath, "temp_2000000000", "leiningen", "bin"), "env": ({"LEIN_HOME": join(tempPath, "temp_2000000000", "leiningen")})})]);
expect(tc.cacheDir).toHaveBeenCalledWith(join(tempPath, "temp_2000000000", "leiningen"), "Leiningen", `${"2.9.1-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("LEIN_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
it("Install latest leiningen", (async function () {
(global["fetch"] = vi.fn().mockResolvedValue(({"ok": true, "json": vi.fn().mockResolvedValue(({"tag_name": "2.12.0"}))})));
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("latest"));
expect(global.fetch).toHaveBeenCalledWith("https://api.github.com/repos/technomancy/leiningen/releases/latest", expect.any(Object));
expect(tc.downloadTool).toHaveBeenCalledWith("https://github.com/technomancy/leiningen/releases/download/2.12.0/leiningen-2.12.0-standalone.jar", expect.any(String), undefined);
expect(io.mkdirP).toHaveBeenNthCalledWith(1, join(tempPath, "temp_2000000000"));
expect(io.mkdirP).toHaveBeenNthCalledWith(2, join(tempPath, "temp_2000000000", "leiningen", "bin"));
expect(exec.exec.mock.calls[0]).toMatchObject(["./lein version", [], ({"cwd": join(tempPath, "temp_2000000000", "leiningen", "bin"), "env": ({"LEIN_HOME": join(tempPath, "temp_2000000000", "leiningen")})})]);
expect(tc.cacheDir).toHaveBeenCalledWith(join(tempPath, "temp_2000000000", "leiningen"), "Leiningen", `${"latest.0.0-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("LEIN_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
it("Falls back to zip artifact when jar returns 404", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockRejectedValueOnce(httpError(404));
tc.downloadTool.mockResolvedValueOnce(zipDownloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("2.9.1"));
expect(tc.downloadTool).toHaveBeenNthCalledWith(2, "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar", join(tempPath, "leiningen-2.9.1-standalone.jar"), undefined);
expect(tc.downloadTool).toHaveBeenNthCalledWith(3, "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.zip", join(tempPath, "leiningen-2.9.1-standalone.zip"), undefined);
expect(io.mv).toHaveBeenCalledWith(zipDownloadPath, join(tempPath, "leiningen-2.9.1-standalone.jar"));
expect(io.mv).toHaveBeenCalledWith(join(tempPath, "leiningen-2.9.1-standalone.jar"), join(tempPath, "temp_2000000000", "leiningen", "self-installs", "leiningen-2.9.1-standalone.jar"));
return undefined;

}));
it("Fails when both jar and zip artifacts return 404", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockRejectedValueOnce(httpError(404));
tc.downloadTool.mockRejectedValueOnce(httpError(404));
(await expect(leiningen.setup("2.9.1")).rejects.toThrow("Unexpected HTTP response: 404"));
expect(tc.downloadTool).toHaveBeenNthCalledWith(2, "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar", join(tempPath, "leiningen-2.9.1-standalone.jar"), undefined);
expect(tc.downloadTool).toHaveBeenNthCalledWith(3, "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.zip", join(tempPath, "leiningen-2.9.1-standalone.zip"), undefined);
return undefined;

}));
it("Fetches lein 2.13.0 script from the Codeberg API", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("2.13.0", "Bearer gh", "token cb"));
expect(tc.downloadTool).toHaveBeenNthCalledWith(1, "https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0", join(tempPath, "lein"), "token cb");
expect(tc.downloadTool).toHaveBeenNthCalledWith(2, "https://github.com/technomancy/leiningen/releases/download/2.13.0/leiningen-2.13.0-standalone.jar", join(tempPath, "leiningen-2.13.0-standalone.jar"), "Bearer gh");
return undefined;

}));
it("Uses Codeberg for latest when it resolves to 2.13.0+", (async function () {
(global["fetch"] = vi.fn().mockResolvedValue(({"ok": true, "json": vi.fn().mockResolvedValue(({"tag_name": "2.13.0"}))})));
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("latest", "Bearer gh", "token cb"));
expect(tc.downloadTool).toHaveBeenNthCalledWith(1, "https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0", join(tempPath, "lein"), "token cb");
return undefined;

}));
it("Accepts a launcher script declaring the requested version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.readFile.mockResolvedValueOnce("export LEIN_VERSION=\"2.13.0\"\n");
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("2.13.0"));
expect(fs.readFile).toHaveBeenCalledWith(downloadPath, "utf8");
expect(tc.cacheDir).toHaveBeenCalledWith(join(tempPath, "temp_2000000000", "leiningen"), "Leiningen", `${"2.13.0-"}${VERSION??''}`);
return undefined;

}));
it("Fails when the launcher script is for another version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
fs.readFile.mockResolvedValueOnce("export LEIN_VERSION=\"2.12.1-SNAPSHOT\"\n");
(await expect(leiningen.setup("2.13.0")).rejects.toThrow("Leiningen launcher script downloaded from https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0 is for version 2.12.1-SNAPSHOT, but version 2.13.0 was requested"));
expect(tc.downloadTool).toHaveBeenCalledTimes(1);
expect(exec.exec).not.toHaveBeenCalled();
expect(tc.cacheDir).not.toHaveBeenCalled();
return undefined;

}));
it.each(["export LEIN_VERSION=\"2.9.1\"", "set LEIN_VERSION=2.9.1", "    $env:LEIN_VERSION = '2.9.1'"])("Reads the script version from: %s", (async function (line) {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
fs.readFile.mockResolvedValueOnce(`${"rem header\r\n"}${line??''}${"\r\n"}`);
(await expect(leiningen.setup("2.9.2")).rejects.toThrow("is for version 2.9.1, but version 2.9.2 was requested"));
return undefined;

}));
it("Skips the version check when the script declares no version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
tc.downloadTool.mockResolvedValueOnce(jarDownloadPath);
fs.readFile.mockResolvedValueOnce("#!/bin/sh\necho \"lein\"\n");
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await leiningen.setup("2.9.1"));
expect(tc.downloadTool).toHaveBeenCalledTimes(2);
expect(tc.cacheDir).toHaveBeenCalled();
return undefined;

}));
it("Uses version of leiningen installed in cache", (async function () {
tc.find.mockReturnValue(cachePath);
(await leiningen.setup("2.9.1"));
expect(core.exportVariable).toHaveBeenCalledWith("LEIN_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
return undefined;

}));
