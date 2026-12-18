;; Squint tests ported from the upstream MIT-licensed test suite.
(ns regressions-test
  (:require ["vitest" :refer [describe it expect vi beforeEach]]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["@actions/exec" :as exec]
            ["@actions/io" :as io]
            ["../lib/fs.js" :as fs]
            ["../lib/utils.js" :as utils]
            ["../lib/cli.js" :as cli]
            ["node:path" :refer [join]]))

;; Equivalent to Vitest's clearMocks option for every test.
(beforeEach (fn [] (.clearAllMocks vi) js/undefined))

(def
  ^:private mocks
  (.hoisted
    vi
    (fn []
      #js {"getJson" (.fn vi)})))

(.mock
  vi
  "@actions/http-client"
  (fn []
    #js {"HttpClient" (fn []
      #js {"getJson" (.-getJson mocks)})}))

(.mock vi "@actions/core")

(.mock vi "@actions/tool-cache")

(.mock vi "@actions/exec")

(.mock vi "@actions/io")

(.mock vi "../lib/fs.js")

(.mock
  vi
  "../lib/utils.js"
  (^:async fn []
    (js/Object.assign
      #js {}
      (await (.importActual vi "../lib/utils.js"))
      #js {"isMacOS" (.fn vi)}
      #js {"isWindows" (.fn vi)}
      #js {"getTempDir" (.fn vi)})))

(.mock
  vi
  "node:crypto"
  (fn []
    #js {"randomUUID" (fn []
      "fixed-uuid")}))

(def ^:private version "1.12.0.1530")

(def ^:private release (str (str "https://github.com/clojure/brew-install/releases/download/" version) "/"))

(def ^:private posix (str release "posix-install.sh"))

(beforeEach
  (fn []
    (.resetAllMocks vi)
    (.mockReturnValue utils/getTempDir "/runner/temp")
    (.mockReturnValue tc/find "")
    (.mockResolvedValue tc/downloadTool "/installer.sh")
    (.mockResolvedValue tc/cacheDir "/cached")
    js/undefined))

(describe "CLI release formats"
  (fn []
    (it "uses the GitHub-hosted Linux installer when POSIX exists"
      (^:async fn []
        (.mockResolvedValue (.-getJson mocks) #js {"result" #js {"assets" [#js {"browser_download_url" posix}]}})
        (await (cli/setup version "download-token" "Bearer api-token"))
        (.toHaveBeenCalledWith
          (expect (.-getJson mocks))
          (str "https://api.github.com/repos/clojure/brew-install/releases/tags/" version)
          #js {"Authorization" "Bearer api-token"})
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          (str release "linux-install.sh")
          (join "/runner/temp" "fixed-uuid" "linux-install.sh")
          "download-token")
        (.toHaveBeenCalledWith
          (expect exec/exec)
          "bash"
          ["/installer.sh" "--prefix" (join "/tmp/usr/local/opt" "ClojureTools")])
        js/undefined))
    (it "uses the modern POSIX installer on macOS without patching it"
      (^:async fn []
        (.mockReturnValue utils/isMacOS true)
        (.mockResolvedValue (.-getJson mocks) #js {"result" #js {"assets" [#js {"browser_download_url" posix}]}})
        (await (cli/setup version "token"))
        (.toHaveBeenCalledWith
          (expect tc/downloadTool)
          posix
          (join "/runner/temp" "fixed-uuid" "posix-install.sh")
          "token")
        (.toHaveBeenCalled (.-not (expect fs/readFile)))
        (.toHaveBeenCalledWith (.-not (expect exec/exec)) "brew" (.anything expect) (.anything expect))
        js/undefined))
    (it "uses gh and msiexec on Windows with the raw GitHub token"
      (^:async fn []
        (.mockReturnValue utils/isWindows true)
        (.mockResolvedValue (.-getJson mocks) #js {"result" #js {"assets" []}})
        (await (cli/setup version "raw-token" "Bearer api-token"))
        (let [output (join "/runner/temp" "fixed-uuid")]
          (let [destination (join "C:\\tools" "ClojureTools")]
            (.toHaveBeenCalledWith
              (expect exec/exec)
              "gh"
              ["release" "-R" "casselc/clj-msi" "download" (str "v" version) "-D" output]
              #js {"env" #js {"GH_TOKEN" "raw-token"}})
            (.toHaveBeenCalledWith
              (expect exec/getExecOutput)
              "msiexec"
              ["/i" (str (str "\"" (join output (str (str "clojure-" version) ".msi"))) "\"") "/qn" (str (str "APPLICATIONFOLDER=\"" destination) "\"")]
              #js {"env" #js {"GH_TOKEN" "raw-token"} "windowsVerbatimArguments" true})
            (.toHaveBeenCalled (.-not (expect tc/downloadTool)))
            (.toHaveBeenCalledWith (expect io/mkdirP) destination)
            (.toHaveBeenCalledWith (expect core/addPath) destination)))
        js/undefined))
    (it "uses latest tag from the Windows installer repository"
      (^:async fn []
        (.mockReturnValue utils/isWindows true)
        (.mockReturnValue tc/find "/cached")
        (.mockResolvedValue (.-getJson mocks) #js {"result" #js {"tag_name" (str "v" version)}})
        (await (cli/setup "latest" "token" "Bearer token"))
        (.toHaveBeenCalledWith
          (expect (.-getJson mocks))
          "https://api.github.com/repos/casselc/clj-msi/releases/latest"
          #js {"Authorization" "Bearer token"})
        (.toHaveBeenCalledWith
          (expect tc/find)
          "ClojureToolsDeps"
          (utils/getCacheVersionString version)
          (.any expect js/String))
        (.toHaveBeenCalled (expect fs/cp))
        js/undefined))
    (it "rejects missing latest tags"
      (^:async fn []
        (.mockResolvedValue (.-getJson mocks) #js {"result" nil})
        (await (.toThrow (.-rejects (expect (cli/setup "latest" "token"))) "Can't obtain latest Clojure CLI version"))
        (.toHaveBeenCalled (.-not (expect tc/find)))
        js/undefined))
    (it "strips the v prefix from deps.clj tags"
      (^:async fn []
        (.mockResolvedValue (.-getJson mocks) #js {"result" #js {"tag_name" "v0.1.2"}})
        (.toBe (expect (await (cli/getLatestDepsClj "Bearer t"))) "0.1.2")
        js/undefined))
    (it "rejects a missing deps.clj release tag"
      (^:async fn []
        (.mockResolvedValue (.-getJson mocks) #js {"result" nil})
        (await (.toThrow (.-rejects (expect (cli/getLatestDepsClj "Bearer t"))) "Can't obtain latest deps.clj version"))
        js/undefined))
    js/undefined))

(describe "version comparison"
  (fn []
    ((.each
      it
      [["2.13.0" "2.13.0" true] ["2.12.9" "2.13.0" false] ["2.13.1" "2.13.0" true] ["2.13" "2.13.0" true] ["2.13.0-SNAPSHOT" "2.13.0" true] ["3.0" "2.13.99" true] ["2.1" "2.1.1" false]])
      "%s >= %s is %s"
      (fn [a b expected]
        (.toBe (expect (utils/versionGte a b)) expected)
        js/undefined))
    js/undefined))
