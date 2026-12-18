;; Squint tests ported from the upstream MIT-licensed test suite.
(ns leiningen-test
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
            ["../lib/leiningen.js" :as leiningen]))

;; Equivalent to Vitest's clearMocks option for every test.
(beforeEach (fn [] (.clearAllMocks vi) js/undefined))

(def ^:private test-dir (dirname (fileURLToPath js/import.meta.url)))

(def ^:private toolPath (join test-dir "runner" "tools" "leiningen"))

(def ^:private tempPath (join test-dir "runner" "temp" "leiningen"))

(def ^:private downloadPath (join test-dir "runner" "download"))

(def ^:private jarDownloadPath (join test-dir "runner" "download" "leiningen.jar"))

(def ^:private zipDownloadPath (join test-dir "runner" "download" "leiningen.zip"))

(def ^:private cachePath (join test-dir "runner" "cache"))

(defn- httpError [statusCode]
  (js/Object.assign (js/Error. (str "Unexpected HTTP response: " statusCode)) #js {"httpStatusCode" statusCode}))

(.mock vi "@actions/core")

(.mock vi "@actions/exec")

(.mock vi "@actions/io")

(.mock vi "@actions/tool-cache")

(.mock vi "node:os")

(.mock vi "../lib/fs.js")

(describe "leiningen tests"
  (fn []
    (beforeEach
      (^:async fn []
        (aset js/process.env "RUNNER_TOOL_CACHE" toolPath)
        (aset js/process.env "RUNNER_TEMP" tempPath)
        (.mockReturnValue os/arch "x64")
        (.mockReturnValue os/platform "linux")
        (.mockReturnValue (.spyOn vi js/global.Math "random") 1)
        js/undefined))
    (afterEach
      (^:async fn []
        (.mockRestore (.spyOn vi js/global.Math "random"))
        (.resetAllMocks vi)
        (aset js/global "fetch" js/undefined)
        (js-delete js/process.env "RUNNER_TOOL_CACHE")
        (js-delete js/process.env "RUNNER_TEMP")
        js/undefined))
    (it "Throws if invalid version"
      (^:async fn []
        (let [msg "Unexpected HTTP response: 403"]
          (.mockRejectedValueOnce tc/downloadTool (js/Error. msg))
          (await (.toThrow (.-rejects (expect (leiningen/setup "1000"))) msg)))
        js/undefined))
    (it "Install leiningen with normal version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "2.9.1"))
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          1
          "https://raw.githubusercontent.com/technomancy/leiningen/2.9.1/bin/lein"
          (join tempPath "lein")
          js/undefined)
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar"
          (.any expect js/String)
          js/undefined)
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 1 (join tempPath "temp_2000000000"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 2 (join tempPath "temp_2000000000" "leiningen" "bin"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 3 (join tempPath "temp_2000000000" "leiningen" "self-installs"))
        (.toHaveBeenCalledWith
          (expect io/mv)
          jarDownloadPath
          (join tempPath "temp_2000000000" "leiningen" "self-installs" "leiningen-2.9.1-standalone.jar"))
        (.toMatchObject
          (expect (aget (.-calls (.-mock exec/exec)) 0))
          ["./lein version" [] #js {"cwd" (join tempPath "temp_2000000000" "leiningen" "bin")
               "env" #js {"LEIN_HOME" (join tempPath "temp_2000000000" "leiningen")}}])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          (join tempPath "temp_2000000000" "leiningen")
          "Leiningen"
          (str "2.9.1-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "LEIN_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    (it "Install latest leiningen"
      (^:async fn []
        (aset
          js/global
          "fetch"
          (.mockResolvedValue (.fn vi) #js {"ok" true "json" (.mockResolvedValue (.fn vi) #js {"tag_name" "2.12.0"})}))
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "latest"))
        (.toHaveBeenCalledWith
          (expect js/global.fetch)
          "https://api.github.com/repos/technomancy/leiningen/releases/latest"
          (.any expect js/Object))
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          "https://github.com/technomancy/leiningen/releases/download/2.12.0/leiningen-2.12.0-standalone.jar"
          (.any expect js/String)
          js/undefined)
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 1 (join tempPath "temp_2000000000"))
        (.toHaveBeenNthCalledWith (expect io/mkdirP) 2 (join tempPath "temp_2000000000" "leiningen" "bin"))
        (.toMatchObject
          (expect (aget (.-calls (.-mock exec/exec)) 0))
          ["./lein version" [] #js {"cwd" (join tempPath "temp_2000000000" "leiningen" "bin")
               "env" #js {"LEIN_HOME" (join tempPath "temp_2000000000" "leiningen")}}])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          (join tempPath "temp_2000000000" "leiningen")
          "Leiningen"
          (str "latest.0.0-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "LEIN_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    (it "Falls back to zip artifact when jar returns 404"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockRejectedValueOnce tc/downloadTool (httpError 404))
        (.mockResolvedValueOnce tc/downloadTool zipDownloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "2.9.1"))
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          2
          "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar"
          (join tempPath "leiningen-2.9.1-standalone.jar")
          js/undefined)
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          3
          "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.zip"
          (join tempPath "leiningen-2.9.1-standalone.zip")
          js/undefined)
        (.toHaveBeenCalledWith (expect io/mv) zipDownloadPath (join tempPath "leiningen-2.9.1-standalone.jar"))
        (.toHaveBeenCalledWith
          (expect io/mv)
          (join tempPath "leiningen-2.9.1-standalone.jar")
          (join tempPath "temp_2000000000" "leiningen" "self-installs" "leiningen-2.9.1-standalone.jar"))
        js/undefined))
    (it "Fails when both jar and zip artifacts return 404"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockRejectedValueOnce tc/downloadTool (httpError 404))
        (.mockRejectedValueOnce tc/downloadTool (httpError 404))
        (await (.toThrow (.-rejects (expect (leiningen/setup "2.9.1"))) "Unexpected HTTP response: 404"))
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          2
          "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.jar"
          (join tempPath "leiningen-2.9.1-standalone.jar")
          js/undefined)
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          3
          "https://github.com/technomancy/leiningen/releases/download/2.9.1/leiningen-2.9.1-standalone.zip"
          (join tempPath "leiningen-2.9.1-standalone.zip")
          js/undefined)
        js/undefined))
    (it "Fetches lein 2.13.0 script from the Codeberg API"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "2.13.0" "Bearer gh" "token cb"))
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          1
          "https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0"
          (join tempPath "lein")
          "token cb")
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          2
          "https://github.com/technomancy/leiningen/releases/download/2.13.0/leiningen-2.13.0-standalone.jar"
          (join tempPath "leiningen-2.13.0-standalone.jar")
          "Bearer gh")
        js/undefined))
    (it "Uses Codeberg for latest when it resolves to 2.13.0+"
      (^:async fn []
        (aset
          js/global
          "fetch"
          (.mockResolvedValue (.fn vi) #js {"ok" true "json" (.mockResolvedValue (.fn vi) #js {"tag_name" "2.13.0"})}))
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "latest" "Bearer gh" "token cb"))
        (.toHaveBeenNthCalledWith
          (expect tc/downloadTool)
          1
          "https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0"
          (join tempPath "lein")
          "token cb")
        js/undefined))
    (it "Accepts a launcher script declaring the requested version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce fs/readFile "export LEIN_VERSION=\"2.13.0\"\n")
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "2.13.0"))
        (.toHaveBeenCalledWith (expect fs/readFile) downloadPath "utf8")
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          (join tempPath "temp_2000000000" "leiningen")
          "Leiningen"
          (str "2.13.0-" VERSION))
        js/undefined))
    (it "Fails when the launcher script is for another version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce fs/readFile "export LEIN_VERSION=\"2.12.1-SNAPSHOT\"\n")
        (await
          (.toThrow
            (.-rejects (expect (leiningen/setup "2.13.0")))
            "Leiningen launcher script downloaded from https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/lein?ref=2.13.0 is for version 2.12.1-SNAPSHOT, but version 2.13.0 was requested"))
        (.toHaveBeenCalledTimes (expect tc/downloadTool) 1)
        (.toHaveBeenCalled (.-not (expect exec/exec)))
        (.toHaveBeenCalled (.-not (expect tc/cacheDir)))
        js/undefined))
    ((.each it ["export LEIN_VERSION=\"2.9.1\"" "set LEIN_VERSION=2.9.1" "    $env:LEIN_VERSION = '2.9.1'"])
      "Reads the script version from: %s"
      (^:async fn [line]
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce fs/readFile (str "rem header\r\n" line "\r\n"))
        (await
          (.toThrow
            (.-rejects (expect (leiningen/setup "2.9.2")))
            "is for version 2.9.1, but version 2.9.2 was requested"))
        js/undefined))
    (it "Skips the version check when the script declares no version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/downloadTool jarDownloadPath)
        (.mockResolvedValueOnce fs/readFile "#!/bin/sh\necho \"lein\"\n")
        (.mockResolvedValueOnce
          fs/stat
          #js {"isFile" (fn []
            true)})
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (leiningen/setup "2.9.1"))
        (.toHaveBeenCalledTimes (expect tc/downloadTool) 2)
        (.toHaveBeenCalled (expect tc/cacheDir))
        js/undefined))
    (it "Uses version of leiningen installed in cache"
      (^:async fn []
        (.mockReturnValue tc/find cachePath)
        (await (leiningen/setup "2.9.1"))
        (.toHaveBeenCalledWith (expect core/exportVariable) "LEIN_HOME" (join cachePath))
        (.toHaveBeenCalledWith (expect core/addPath) (join cachePath "bin"))
        js/undefined))
    js/undefined))
