import * as squint_core from 'squint-cljs/core.js';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import * as core from '@actions/core';
import * as tc from '@actions/tool-cache';
import * as exec from '@actions/exec';
import * as io from '@actions/io';
import * as fs from '../lib/fs.js';
import * as utils from '../lib/utils.js';
import * as cli from '../lib/cli.js';
import { join } from 'node:path';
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
vi.mock("@actions/core");
vi.mock("@actions/tool-cache");
vi.mock("@actions/exec");
vi.mock("@actions/io");
vi.mock("../lib/fs.js");
vi.mock("../lib/utils.js", (async function () {
return Object.assign(({}), (await vi.importActual("../lib/utils.js")), ({"isMacOS": vi.fn()}), ({"isWindows": vi.fn()}), ({"getTempDir": vi.fn()}));

}));
vi.mock("node:crypto", (function () {
return ({"randomUUID": (function () {
return "fixed-uuid";

})});

}));
var version = "1.12.0.1530";
var release = `${`${"https://github.com/clojure/brew-install/releases/download/"}${version??''}`}${"/"}`;
var posix = `${release??''}${"posix-install.sh"}`;
beforeEach((function () {
vi.resetAllMocks();
utils.getTempDir.mockReturnValue("/runner/temp");
tc.find.mockReturnValue("");
tc.downloadTool.mockResolvedValue("/installer.sh");
tc.cacheDir.mockResolvedValue("/cached");
return undefined;

}));
describe("CLI release formats", (function () {
it("uses the GitHub-hosted Linux installer when POSIX exists", (async function () {
mocks.getJson.mockResolvedValue(({"result": ({"assets": [({"browser_download_url": posix})]})}));
(await cli.setup(version, "download-token", "Bearer api-token"));
expect(mocks.getJson).toHaveBeenCalledWith(`${"https://api.github.com/repos/clojure/brew-install/releases/tags/"}${version??''}`, ({"Authorization": "Bearer api-token"}));
expect(tc.downloadTool).toHaveBeenCalledWith(`${release??''}${"linux-install.sh"}`, join("/runner/temp", "fixed-uuid", "linux-install.sh"), "download-token");
expect(exec.exec).toHaveBeenCalledWith("bash", ["/installer.sh", "--prefix", join("/tmp/usr/local/opt", "ClojureTools")]);
return undefined;

}));
it("uses the modern POSIX installer on macOS without patching it", (async function () {
utils.isMacOS.mockReturnValue(true);
mocks.getJson.mockResolvedValue(({"result": ({"assets": [({"browser_download_url": posix})]})}));
(await cli.setup(version, "token"));
expect(tc.downloadTool).toHaveBeenCalledWith(posix, join("/runner/temp", "fixed-uuid", "posix-install.sh"), "token");
expect(fs.readFile).not.toHaveBeenCalled();
expect(exec.exec).not.toHaveBeenCalledWith("brew", expect.anything(), expect.anything());
return undefined;

}));
it("uses gh and msiexec on Windows with the raw GitHub token", (async function () {
utils.isWindows.mockReturnValue(true);
mocks.getJson.mockResolvedValue(({"result": ({"assets": []})}));
(await cli.setup(version, "raw-token", "Bearer api-token"));
const output_1 = join("/runner/temp", "fixed-uuid");
const destination_2 = join("C:\\tools", "ClojureTools");
expect(exec.exec).toHaveBeenCalledWith("gh", ["release", "-R", "casselc/clj-msi", "download", `v${version??''}`, "-D", output_1], ({"env": ({"GH_TOKEN": "raw-token"})}));
expect(exec.getExecOutput).toHaveBeenCalledWith("msiexec", ["/i", `${`${"\""}${join(output_1, `${`clojure-${version??''}`}${".msi"}`)??''}`}${"\""}`, "/qn", `${`${"APPLICATIONFOLDER=\""}${destination_2??''}`}${"\""}`], ({"env": ({"GH_TOKEN": "raw-token"}), "windowsVerbatimArguments": true}));
expect(tc.downloadTool).not.toHaveBeenCalled();
expect(io.mkdirP).toHaveBeenCalledWith(destination_2);
expect(core.addPath).toHaveBeenCalledWith(destination_2);
return undefined;

}));
it("uses latest tag from the Windows installer repository", (async function () {
utils.isWindows.mockReturnValue(true);
tc.find.mockReturnValue("/cached");
mocks.getJson.mockResolvedValue(({"result": ({"tag_name": `v${version??''}`})}));
(await cli.setup("latest", "token", "Bearer token"));
expect(mocks.getJson).toHaveBeenCalledWith("https://api.github.com/repos/casselc/clj-msi/releases/latest", ({"Authorization": "Bearer token"}));
expect(tc.find).toHaveBeenCalledWith("ClojureToolsDeps", utils.getCacheVersionString(version), expect.any(String));
expect(fs.cp).toHaveBeenCalled();
return undefined;

}));
it("rejects missing latest tags", (async function () {
mocks.getJson.mockResolvedValue(({"result": null}));
(await expect(cli.setup("latest", "token")).rejects.toThrow("Can't obtain latest Clojure CLI version"));
expect(tc.find).not.toHaveBeenCalled();
return undefined;

}));
it("strips the v prefix from deps.clj tags", (async function () {
mocks.getJson.mockResolvedValue(({"result": ({"tag_name": "v0.1.2"})}));
expect((await cli.getLatestDepsClj("Bearer t"))).toBe("0.1.2");
return undefined;

}));
it("rejects a missing deps.clj release tag", (async function () {
mocks.getJson.mockResolvedValue(({"result": null}));
(await expect(cli.getLatestDepsClj("Bearer t")).rejects.toThrow("Can't obtain latest deps.clj version"));
return undefined;

}));
return undefined;

}));
describe("version comparison", (function () {
it.each([["2.13.0", "2.13.0", true], ["2.12.9", "2.13.0", false], ["2.13.1", "2.13.0", true], ["2.13", "2.13.0", true], ["2.13.0-SNAPSHOT", "2.13.0", true], ["3.0", "2.13.99", true], ["2.1", "2.1.1", false]])("%s >= %s is %s", (function (a, b, expected) {
expect(utils.versionGte(a, b)).toBe(expected);
return undefined;

}));
return undefined;

}));
