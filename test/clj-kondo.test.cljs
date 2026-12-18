;; Squint tests ported from the upstream MIT-licensed test suite.
(ns clj-kondo-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:os" :as os]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["../lib/clj-kondo.js" :as cljKondo]))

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

(.mock vi "@actions/tool-cache")

(.mock vi "@actions/core")

(describe "clj-kondo tests"
  (fn []
    (beforeEach
      (fn []
        (.resetAllMocks vi)
        js/undefined))
    (describe "getLatestCljKondo"
      (fn []
        (it "uses tag_name as latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (cljKondo/getLatestCljKondo))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest"
                js/undefined))
            js/undefined))
        (it "supports authorization"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (cljKondo/getLatestCljKondo "token 123"))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest"
                #js {"Authorization" "token 123"}))
            js/undefined))
        (it "throws on http client error"
          (^:async fn []
            (.mockRejectedValueOnce (.-getJson mocks) (js/Error. "some error"))
            (await (.toThrow (.-rejects (expect (cljKondo/getLatestCljKondo))) "some error"))
            js/undefined))
        (it "throws on wrong client answer"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"foo" "bar"}})
            (await (.toThrow (.-rejects (expect (cljKondo/getLatestCljKondo))) "Can't obtain latest clj-kondo version"))
            js/undefined))
        js/undefined))
    (describe "getArtifactName"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "clj-kondo-1.2.3-windows-amd64.zip"}
           #js {"platform" "darwin" "artifact" "clj-kondo-1.2.3-macos-amd64.zip"}
           #js {"platform" "linux" "artifact" "clj-kondo-1.2.3-linux-amd64.zip"}
           #js {"platform" "foobar" "artifact" "clj-kondo-1.2.3-linux-amd64.zip"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe (expect (cljKondo/getArtifactName "1.2.3")) artifact)
            js/undefined))
        js/undefined))
    (describe "getArtifactUrl"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "clj-kondo-1.2.3-windows-amd64.zip"}
           #js {"platform" "darwin" "artifact" "clj-kondo-1.2.3-macos-amd64.zip"}
           #js {"platform" "linux" "artifact" "clj-kondo-1.2.3-linux-amd64.zip"}
           #js {"platform" "foobar" "artifact" "clj-kondo-1.2.3-linux-amd64.zip"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe
              (expect (cljKondo/getArtifactUrl "1.2.3"))
              (str "https://github.com/clj-kondo/clj-kondo/releases/download/v1.2.3/" artifact))
            js/undefined))
        js/undefined))
    (describe "setup"
      (fn []
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljKondo/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "clj-kondo" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljKondo/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "clj-kondo" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "fetches exact version"
          (^:async fn []
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljKondo.tar.gz")
            (.mockResolvedValueOnce tc/extractZip "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljKondo/setup "1.2.3" "token 123"))
            (.toHaveBeenCalledWith (expect tc/find) "clj-kondo" "1.2.3")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/clj-kondo/clj-kondo/releases/download/v1.2.3/clj-kondo-1.2.3-linux-amd64.zip"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "clj-kondo" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        (it "fetches latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v9.9.9"}})
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljKondo.tar.gz")
            (.mockResolvedValueOnce tc/extractZip "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljKondo/setup "latest" "token 123"))
            (.toHaveBeenCalledWith
              (expect (.-getJson mocks))
              "https://api.github.com/repos/clj-kondo/clj-kondo/releases/latest"
              #js {"Authorization" "token 123"})
            (.toHaveBeenCalledWith (expect tc/find) "clj-kondo" "9.9.9")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/clj-kondo/clj-kondo/releases/download/v9.9.9/clj-kondo-9.9.9-linux-amd64.zip"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "clj-kondo" "9.9.9")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        js/undefined))
    js/undefined))
