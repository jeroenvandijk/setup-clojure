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
import * as boot from '../lib/boot.js';
beforeEach((function () {
vi.clearAllMocks();
return undefined;

}));
var test_dir = dirname(fileURLToPath(import.meta.url));
var toolPath = join(test_dir, "runner", "tools", "boot");
var tempPath = join(test_dir, "runner", "temp", "boot");
var downloadPath = join(test_dir, "runner", "download");
var cachePath = join(test_dir, "runner", "cache");
vi.mock("@actions/core");
vi.mock("@actions/exec");
vi.mock("@actions/io");
vi.mock("@actions/tool-cache");
vi.mock("node:os");
vi.mock("../lib/fs.js");
describe("boot tests", (function () {
beforeAll((async function () {
(process.env["RUNNER_TOOL_CACHE"] = toolPath);
(process.env["RUNNER_TEMP"] = tempPath);
os.arch.mockReturnValue("x64");
os.platform.mockReturnValue("linux");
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
(await expect(boot.setup("1000")).rejects.toThrow(msg_1));
return undefined;

}));
it("Install boot with normal version", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await boot.setup("2.8.3"));
expect(io.mkdirP).toHaveBeenNthCalledWith(1, join(tempPath, "temp_2000000000"));
expect(io.mkdirP).toHaveBeenNthCalledWith(2, join(tempPath, "temp_2000000000", "boot", "bin"));
expect(exec.exec.mock.calls[0]).toMatchObject(["./boot -V", [], ({"cwd": join(tempPath, "temp_2000000000", "boot", "bin"), "env": ({"BOOT_HOME": join(tempPath, "temp_2000000000", "boot"), "BOOT_VERSION": "2.8.3"})})]);
expect(tc.cacheDir).toHaveBeenCalledWith(join(tempPath, "temp_2000000000", "boot"), "Boot", `${"2.8.3-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("BOOT_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
it("Install latest boot", (async function () {
tc.downloadTool.mockResolvedValueOnce(downloadPath);
fs.stat.mockResolvedValueOnce(({"isFile": (function () {
return true;

})}));
tc.cacheDir.mockResolvedValueOnce(cachePath);
(await boot.setup("latest"));
expect(io.mkdirP).toHaveBeenNthCalledWith(1, join(tempPath, "temp_2000000000"));
expect(io.mkdirP).toHaveBeenNthCalledWith(2, join(tempPath, "temp_2000000000", "boot", "bin"));
expect(exec.exec.mock.calls[0]).toMatchObject(["./boot -u", [], ({"cwd": join(tempPath, "temp_2000000000", "boot", "bin"), "env": ({"BOOT_HOME": join(tempPath, "temp_2000000000", "boot")})})]);
expect(tc.cacheDir).toHaveBeenCalledWith(join(tempPath, "temp_2000000000", "boot"), "Boot", `${"latest.0.0-"}${VERSION??''}`);
expect(core.exportVariable).toHaveBeenCalledWith("BOOT_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
it("Uses version of boot installed in cache", (async function () {
tc.find.mockReturnValue(cachePath);
(await boot.setup("2.8.3"));
expect(core.exportVariable).toHaveBeenCalledWith("BOOT_HOME", join(cachePath));
expect(core.addPath).toHaveBeenCalledWith(join(cachePath, "bin"));
return undefined;

}));
return undefined;

}));
