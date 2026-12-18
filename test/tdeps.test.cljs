;; Squint tests ported from the upstream MIT-licensed test suite.
(ns tdeps-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:url" :refer [fileURLToPath]]
            ["node:path" :refer [dirname]]
            ["@actions/core" :as core]
            ["@actions/exec" :as exec]
            ["@actions/io" :as io]
            ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["node:crypto" :as crypto]
            ["../lib/fs.js" :as fs]
            ["../lib/utils.js" :as utils]
            ["path" :refer [join]]
            ["../lib/version.js" :refer [VERSION]]
            ["../lib/cli.js" :as tdeps]))

;; Equivalent to Vitest's clearMocks option for every test.
(beforeEach (fn [] (.clearAllMocks vi) js/undefined))

(def ^:private test-dir (dirname (fileURLToPath js/import.meta.url)))

(def ^:private toolPath (join test-dir "runner" "tools" "tdeps"))

(def ^:private tempPath (join test-dir "runner" "temp" "tdeps"))

(def ^:private downloadPath (join test-dir "runner" "download"))

(def ^:private cachePath (join test-dir "runner" "cache"))

(.mock vi "@actions/core")

(.mock vi "@actions/exec")

(.mock vi "@actions/io")

(.mock vi "@actions/tool-cache")

(.mock vi "../lib/fs.js")

(.mock vi "node:os")

(.mock
  vi
  "../lib/utils.js"
  (^:async fn []
    (js/Object.assign
      #js {}
      (await (.importActual vi "../lib/utils.js"))
      #js {"getTempDir" (.fn vi)}
      #js {"isMacOS" (.fn vi)})))

(.mock
  vi
  "@actions/http-client"
  (fn []
    #js {"HttpClient" (.mockImplementation
      (.fn vi)
      (fn []
        #js {"getJson" (.mockImplementation
          (.fn vi)
          (fn []
            #js {"result" #js {"tag_name" "1.2.3"}}))}))}))

(.mock vi "node:crypto")

(describe "tdeps tests"
  (fn []
    (beforeAll
      (^:async fn []
        (aset js/process.env "RUNNER_TOOL_CACHE" toolPath)
        (aset js/process.env "RUNNER_TEMP" tempPath)
        (.mockReturnValue os/arch "x64")
        (.mockReturnValue os/platform "linux")
        (.mockReturnValue utils/getTempDir tempPath)
        (.mockReturnValue crypto/randomUUID "123-123-123-123-123")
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
          (await (.toThrow (.-rejects (expect (tdeps/setup "1000" "auth token"))) msg)))
        js/undefined))
    (it "Install clojure tools deps with normal version"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (tdeps/setup "1.10.1.469" "auth token" "Bearer auth token"))
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          "https://download.clojure.org/install/linux-install-1.10.1.469.sh"
          (join tempPath "123-123-123-123-123" "linux-install-1.10.1.469.sh")
          "auth token")
        (.toHaveBeenCalledWith (expect io/mkdirP) "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect exec/exec) "bash" [downloadPath "--prefix" "/tmp/usr/local/opt/ClojureTools"])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          "/tmp/usr/local/opt/ClojureTools"
          "ClojureToolsDeps"
          (str "1.10.1-469-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "CLOJURE_INSTALL_DIR" "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect core/addPath) "/tmp/usr/local/opt/ClojureTools/bin")
        js/undefined))
    (it "Install latest clojure tools deps"
      (^:async fn []
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (tdeps/setup "latest" "auth token"))
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          "https://download.clojure.org/install/linux-install-1.2.3.sh"
          (join tempPath "123-123-123-123-123" "linux-install-1.2.3.sh")
          "auth token")
        (.toHaveBeenCalledWith (expect io/mkdirP) "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect exec/exec) "bash" [downloadPath "--prefix" "/tmp/usr/local/opt/ClojureTools"])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          "/tmp/usr/local/opt/ClojureTools"
          "ClojureToolsDeps"
          (str "1.2.3-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "CLOJURE_INSTALL_DIR" "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect core/addPath) "/tmp/usr/local/opt/ClojureTools/bin")
        js/undefined))
    (it "Supports macOS"
      (^:async fn []
        (.mockReturnValue utils/isMacOS true)
        (.mockResolvedValueOnce fs/readFile "install -D")
        (.mockResolvedValueOnce fs/writeFile)
        (.mockResolvedValueOnce tc/downloadTool downloadPath)
        (.mockResolvedValueOnce tc/cacheDir cachePath)
        (await (tdeps/setup "latest" "foo"))
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          "https://download.clojure.org/install/linux-install-1.2.3.sh"
          (join tempPath "123-123-123-123-123" "linux-install-1.2.3.sh")
          "foo")
        (.toHaveBeenCalledWith (expect io/mkdirP) "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith
          (expect fs/writeFile)
          (join test-dir "runner/download")
          "$(brew --prefix coreutils)/bin/ginstall -D"
          "utf-8")
        (.toHaveBeenCalledWith (expect exec/exec) "bash" [downloadPath "--prefix" "/tmp/usr/local/opt/ClojureTools"])
        (.toHaveBeenCalledWith
          (expect tc/cacheDir)
          "/tmp/usr/local/opt/ClojureTools"
          "ClojureToolsDeps"
          (str "1.2.3-" VERSION))
        (.toHaveBeenCalledWith (expect core/exportVariable) "CLOJURE_INSTALL_DIR" "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect core/addPath) "/tmp/usr/local/opt/ClojureTools/bin")
        js/undefined))
    (it "Uses version of clojure tools-deps installed in cache"
      (^:async fn []
        (.mockReturnValue tc/find cachePath)
        (await (tdeps/setup "1.10.1.469" "auth token"))
        (.toHaveBeenCalledWith (expect core/exportVariable) "CLOJURE_INSTALL_DIR" "/tmp/usr/local/opt/ClojureTools")
        (.toHaveBeenCalledWith (expect core/addPath) "/tmp/usr/local/opt/ClojureTools/bin")
        js/undefined))
    js/undefined))
