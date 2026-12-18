;; Squint tests ported from the upstream MIT-licensed test suite.
(ns babashka-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:os" :as os]
            ["node:fs" :as fs]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["../lib/babashka.js" :as bb]))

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

(.mock vi "node:os")

(.mock
  vi
  "node:fs"
  (^:async fn []
    (js/Object.assign
      #js {}
      (await (.importActual vi "node:fs"))
      #js {"readdirSync" (.fn vi)}
      #js {"existsSync" (.fn vi)})))

(defn- mockGlibcSystem []
  (.mockReturnValue fs/readdirSync ["ld-linux-x86-64.so.2"])
  (.mockReturnValue fs/existsSync true)
  js/undefined)

(defn- mockMuslSystem []
  (.mockReturnValue fs/readdirSync ["ld-musl-x86_64.so.1"])
  (.mockReturnValue fs/existsSync true)
  js/undefined)

(.mock vi "@actions/tool-cache")

(.mock vi "@actions/core")

(describe "babashka tests"
  (fn []
    (beforeEach
      (fn []
        (.resetAllMocks vi)
        js/undefined))
    (describe "getLatestBabashka"
      (fn []
        (it "uses tag_name as latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (bb/getLatestBabashka))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/babashka/babashka/releases/latest"
                js/undefined))
            js/undefined))
        (it "supports authorization"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (bb/getLatestBabashka "token 123"))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/babashka/babashka/releases/latest"
                #js {"Authorization" "token 123"}))
            js/undefined))
        (it "throws on http client error"
          (^:async fn []
            (.mockRejectedValueOnce (.-getJson mocks) (js/Error. "some error"))
            (await (.toThrow (.-rejects (expect (bb/getLatestBabashka))) "some error"))
            js/undefined))
        (it "throws on wrong client answer"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"foo" "bar"}})
            (await (.toThrow (.-rejects (expect (bb/getLatestBabashka))) "Can't obtain latest Babashka version"))
            js/undefined))
        js/undefined))
    (describe "getArtifactName"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "babashka-1.2.3-windows-amd64.zip"}
           #js {"platform" "darwin" "artifact" "babashka-1.2.3-macos-amd64.tar.gz"}
           #js {"platform" "linux" "artifact" "babashka-1.2.3-linux-amd64.tar.gz"}
           #js {"platform" "foobar" "artifact" "babashka-1.2.3-linux-amd64.tar.gz"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (mockGlibcSystem)
            (.mockReturnValueOnce os/platform platform)
            (.toBe (expect (bb/getArtifactName "1.2.3")) artifact)
            js/undefined))
        (it "uses the static artifact on musl"
          (fn []
            (mockMuslSystem)
            (.mockReturnValueOnce os/platform "linux")
            (.toBe (expect (bb/getArtifactName "1.2.3")) "babashka-1.2.3-linux-amd64-static.tar.gz")
            js/undefined))
        (it "uses the static artifact without the glibc loader"
          (fn []
            (.mockReturnValue fs/readdirSync [])
            (.mockReturnValue fs/existsSync false)
            (.mockReturnValueOnce os/platform "linux")
            (.toBe (expect (bb/getArtifactName "1.2.3")) "babashka-1.2.3-linux-amd64-static.tar.gz")
            js/undefined))
        (it "uses the static artifact when /lib is unreadable"
          (fn []
            (.mockImplementation
              fs/readdirSync
              (fn []
                (throw (js/Error. "ENOENT"))
                js/undefined))
            (.mockReturnValueOnce os/platform "linux")
            (.toBe (expect (bb/getArtifactName "1.2.3")) "babashka-1.2.3-linux-amd64-static.tar.gz")
            js/undefined))
        (it "uses the static artifact on aarch64"
          (fn []
            (mockGlibcSystem)
            (.mockReturnValueOnce os/platform "linux")
            (.mockReturnValueOnce os/arch "arm64")
            (.toBe (expect (bb/getArtifactName "1.2.3")) "babashka-1.2.3-linux-aarch64-static.tar.gz")
            js/undefined))
        js/undefined))
    (describe "getArtifactUrl"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "babashka-1.2.3-windows-amd64.zip"}
           #js {"platform" "darwin" "artifact" "babashka-1.2.3-macos-amd64.tar.gz"}
           #js {"platform" "linux" "artifact" "babashka-1.2.3-linux-amd64.tar.gz"}
           #js {"platform" "foobar" "artifact" "babashka-1.2.3-linux-amd64.tar.gz"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (mockGlibcSystem)
            (.mockReturnValueOnce os/platform platform)
            (.toBe
              (expect (bb/getArtifactUrl "1.2.3"))
              (str "https://github.com/babashka/babashka/releases/download/v1.2.3/" artifact))
            js/undefined))
        js/undefined))
    (describe "extract"
      (fn []
        (it "detects zip"
          (fn []
            (bb/extract "foobar.zip")
            (.toHaveBeenCalled (expect tc/extractZip))
            (.toHaveBeenCalled (.-not (expect tc/extractTar)))
            js/undefined))
        (it "detects tar.gz"
          (fn []
            (bb/extract "foobar.tar.gz")
            (.toHaveBeenCalled (.-not (expect tc/extractZip)))
            (.toHaveBeenCalled (expect tc/extractTar))
            js/undefined))
        js/undefined))
    (describe "setup"
      (fn []
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (bb/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "Babashka" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (bb/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "Babashka" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "fetches exact version"
          (^:async fn []
            (mockGlibcSystem)
            (.mockResolvedValueOnce tc/downloadTool "/foo/bb.tar.gz")
            (.mockResolvedValueOnce tc/extractTar "/bar/baz")
            (await (bb/setup "1.2.3" "token 123"))
            (.toHaveBeenCalledWith (expect tc/find) "Babashka" "1.2.3")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/babashka/babashka/releases/download/v1.2.3/babashka-1.2.3-linux-amd64.tar.gz"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "Babashka" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/bar/baz")
            js/undefined))
        (it "fetches latest version"
          (^:async fn []
            (mockGlibcSystem)
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v9.9.9"}})
            (.mockResolvedValueOnce tc/downloadTool "/foo/bb.tar.gz")
            (.mockResolvedValueOnce tc/extractTar "/bar/baz")
            (await (bb/setup "latest" "token 123"))
            (.toHaveBeenCalledWith
              (expect (.-getJson mocks))
              "https://api.github.com/repos/babashka/babashka/releases/latest"
              #js {"Authorization" "token 123"})
            (.toHaveBeenCalledWith (expect tc/find) "Babashka" "9.9.9")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/babashka/babashka/releases/download/v9.9.9/babashka-9.9.9-linux-amd64.tar.gz"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "Babashka" "9.9.9")
            (.toHaveBeenCalledWith (expect core/addPath) "/bar/baz")
            js/undefined))
        js/undefined))
    js/undefined))
