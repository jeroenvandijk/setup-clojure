;; Squint tests ported from the upstream MIT-licensed test suite.
(ns boot-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:url" :refer [fileURLToPath]]
            ["node:path" :refer [dirname]]
            ["@actions/core" :as core]
            ["@actions/exec" :as exec]
            ["@actions/io" :as io]
            ["../lib/fs.js" :as fs]
            ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["path" :refer [join]]
            ["../lib/version.js" :refer [VERSION]]
            ["../lib/boot.js" :as boot]))

;; Equivalent to Vitest's clearMocks option for every test.
(beforeEach (fn [] (.clearAllMocks vi) js/undefined))

(def ^:private test-dir (dirname (fileURLToPath js/import.meta.url)))

(def ^:private toolPath (join test-dir "runner" "tools" "boot"))

(def ^:private tempPath (join test-dir "runner" "temp" "boot"))

(def ^:private downloadPath (join test-dir "runner" "download"))

(def ^:private cachePath (join test-dir "runner" "cache"))

(.mock vi "@actions/core")

(.mock vi "@actions/exec")

(.mock vi "@actions/io")

(.mock vi "@actions/tool-cache")

(.mock vi "node:os")

(.mock vi "../lib/fs.js")

(describe "boot tests"
  (fn []
    (beforeAll
      (^:async fn []
        (aset js/process.env "RUNNER_TOOL_CACHE" toolPath)
        (aset js/process.env "RUNNER_TEMP" tempPath)
        (.mockReturnValue os/arch "x64")
        (.mockReturnValue os/platform "linux")
        (.mockReturnValue (.spyOn vi js/global.Math "random") 1)
        js/undefined))
    (afterAll
      (^:async fn []
        (.mockRestore (.spyOn vi js/global.Math "random"))
        (.resetAllMocks vi)
        (js-delete js/process.env "RUNNER_TOOL_CACHE")
        (js-delete js/process.env "RUNNER_TEMP")
        js/undefined))
    (it "Throws if invalid version"
      (^:async fn []
        (let [msg "Unexpected HTTP response: 403"]
          (.mockRejectedValueOnce tc/downloadTool (js/Error. msg))
          (await (.toThrow (.-rejects (expect (boot/setup "1000"))) msg)))
        js/undefined))
    (it "Install boot with normal version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (boot/setup "2.8.3"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 1 (join tempPath "temp_2000000000"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 2 (join tempPath "temp_2000000000" "boot" "bin"))
        (.toMatchObject
          (expect (aget (.-calls (.-mock exec/exec)) 0))
          ["./boot -V" [] #js {"cwd" (join tempPath "temp_2000000000" "boot" "bin")
               "env" #js {"BOOT_HOME" (join tempPath "temp_2000000000" "boot") "BOOT_VERSION" "2.8.3"}}])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          (join tempPath "temp_2000000000" "boot")
          "Boot"
          (str "2.8.3-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "BOOT_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    (it "Install latest boot"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (boot/setup "latest"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 1 (join tempPath "temp_2000000000"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 2 (join tempPath "temp_2000000000" "boot" "bin"))
        (.toMatchObject
          (expect (aget (.-calls (.-mock exec/exec)) 0))
          ["./boot -u" [] #js {"cwd" (join tempPath "temp_2000000000" "boot" "bin")
               "env" #js {"BOOT_HOME" (join tempPath "temp_2000000000" "boot")}}])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          (join tempPath "temp_2000000000" "boot")
          "Boot"
          (str "latest.0.0-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "BOOT_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    (it "Uses version of boot installed in cache"
      (^:async fn []
        (.mockReturnValue tc/find cachePath)
        (await (boot/setup "2.8.3"))
        (.toHaveBeenCalledWith (expect core/exportVariable) "BOOT_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    js/undefined))
