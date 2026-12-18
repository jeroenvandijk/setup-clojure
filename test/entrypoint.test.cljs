;; Squint tests ported from the upstream MIT-licensed test suite.
(ns entrypoint-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["@actions/core" :as core]
            ["@actions/cache" :as cache]
            ["../lib/leiningen.js" :as lein]
            ["../lib/boot.js" :as boot]
            ["../lib/cli.js" :as cli]
            ["../lib/babashka.js" :as bb]
            ["../lib/clj-kondo.js" :as cljKondo]
            ["../lib/cljfmt.js" :as cljfmt]
            ["../lib/cljstyle.js" :as cljstyle]
            ["../lib/zprint.js" :as zprint]
            ["../lib/utils.js" :as utils]
            ["../lib/entrypoint.js" :refer [main]]))

;; Equivalent to Vitest's clearMocks option for every test.
(beforeEach (fn [] (.clearAllMocks vi) js/undefined))

(.mock vi "@actions/core")

(.mock vi "@actions/cache")

(.mock vi "../lib/leiningen.js")

(.mock vi "../lib/boot.js")

(.mock vi "../lib/cli.js")

(.mock vi "../lib/babashka.js")

(.mock vi "../lib/clj-kondo.js")

(.mock vi "../lib/cljfmt.js")

(.mock vi "../lib/cljstyle.js")

(.mock vi "../lib/zprint.js")

(.mock vi "../lib/utils.js")

(describe "setup-clojure"
  (fn []
    (let [inputs (atom #js {})]
      (beforeEach
        (fn []
          (.resetAllMocks vi)
          (reset! inputs #js {})
          (.mockImplementation
            core/getInput
            (fn [key]
              (aget @inputs key)))
          (.mockImplementation
            core/getState
            (fn []
              "main"))
          (.mockImplementation
            cache/restoreCache
            (^:async fn [_paths _primaryKey _restoreKeys _options _enableCrossOsArchive]
              (js/Promise.resolve "")))
          (.mockImplementation
            cache/saveCache
            (^:async fn [_paths _key _enableCrossOsArchive _options]
              (js/Promise.resolve 0)))
          js/undefined))
      (it "sets up Leiningen"
        (^:async fn []
          (aset @inputs "lein" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect lein/setup) "1.2.3" "Bearer abc" js/undefined)
          js/undefined))
      (it "forwards the codeberg token to Leiningen setup"
        (^:async fn []
          (aset @inputs "lein" "2.13.0")
          (aset @inputs "github-token" "abc")
          (aset @inputs "codeberg-token" "cbtoken")
          (await (main))
          (.toHaveBeenCalledWith (expect lein/setup) "2.13.0" "Bearer abc" "token cbtoken")
          js/undefined))
      (it "sets up Boot"
        (^:async fn []
          (aset @inputs "boot" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect boot/setup) "1.2.3" "Bearer abc")
          js/undefined))
      (it "sets up Clojure CLI tools from deprecated `tools-deps` option"
        (^:async fn []
          (aset @inputs "tools-deps" "1.2.3")
          (aset @inputs "github-token" "auth token")
          (await (main))
          (.toHaveBeenCalledWith (expect cli/setup) "1.2.3" "auth token" "Bearer auth token")
          js/undefined))
      (it "sets up Clojure CLI tools"
        (^:async fn []
          (aset @inputs "cli" "1.2.3")
          (aset @inputs "github-token" "auth token")
          (await (main))
          (.toHaveBeenCalledWith (expect cli/setup) "1.2.3" "auth token" "Bearer auth token")
          js/undefined))
      (it "sets up Babashka"
        (^:async fn []
          (aset @inputs "bb" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect bb/setup) "1.2.3" "Bearer abc")
          js/undefined))
      (it "sets up clj-kondo"
        (^:async fn []
          (aset @inputs "clj-kondo" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect cljKondo/setup) "1.2.3" "Bearer abc")
          js/undefined))
      (it "sets up cljfmt"
        (^:async fn []
          (aset @inputs "cljfmt" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect cljfmt/setup) "1.2.3" "Bearer abc")
          js/undefined))
      (it "sets up cljstyle"
        (^:async fn []
          (aset @inputs "cljstyle" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect cljstyle/setup) "1.2.3" "Bearer abc")
          js/undefined))
      (it "throws on cljstyle setup in Windows"
        (^:async fn []
          (aset @inputs "cljstyle" "1.2.3")
          (aset @inputs "github-token" "abc")
          (.mockReturnValue utils/isWindows true)
          (await (main))
          (.toHaveBeenCalledWith (expect core/setFailed) "cljstyle on windows is not supported yet.")
          js/undefined))
      (it "throws if none of Clojure tools is specified"
        (^:async fn []
          (await (main))
          (.toHaveBeenCalledWith (expect core/setFailed) "You must specify at least one clojure tool.")
          js/undefined))
      (it "coerce non-Error exception to string"
        (^:async fn []
          (aset @inputs "bb" "1.2.3")
          (.mockRejectedValueOnce bb/setup "Unknown failure")
          (await (main))
          (.toHaveBeenCalledWith (expect core/setFailed) "Unknown failure")
          js/undefined))
      (it "sets up zprint"
        (^:async fn []
          (aset @inputs "zprint" "1.2.3")
          (aset @inputs "github-token" "abc")
          (await (main))
          (.toHaveBeenCalledWith (expect zprint/setup) "1.2.3" "Bearer abc")
          js/undefined)))
    js/undefined))
