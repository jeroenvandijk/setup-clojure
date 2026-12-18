;; Squint tests ported from the upstream MIT-licensed test suite.
(ns cljfmt-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:os" :as os]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["../lib/cljfmt.js" :as cljfmt]))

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

(describe "cljfmt tests"
  (fn []
    (beforeEach
      (fn []
        (.resetAllMocks vi)
        js/undefined))
    (describe "getLatestCljFmt"
      (fn []
        (it "uses tag_name as latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "1.2.3"}})
            (let [res (await (cljfmt/getLatestCljFmt))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/weavejester/cljfmt/releases/latest"
                js/undefined))
            js/undefined))
        (it "supports authorization"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "1.2.3"}})
            (let [res (await (cljfmt/getLatestCljFmt "token 123"))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/weavejester/cljfmt/releases/latest"
                #js {"Authorization" "token 123"}))
            js/undefined))
        (it "throws on http client error"
          (^:async fn []
            (.mockRejectedValueOnce (.-getJson mocks) (js/Error. "some error"))
            (await (.toThrow (.-rejects (expect (cljfmt/getLatestCljFmt))) "some error"))
            js/undefined))
        (it "throws on wrong client answer"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"foo" "bar"}})
            (await (.toThrow (.-rejects (expect (cljfmt/getLatestCljFmt))) "Can't obtain latest cljfmt version"))
            js/undefined))
        js/undefined))
    (describe "getArtifactName"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "cljfmt-1.2.3-win-amd64.zip"}
           #js {"platform" "darwin" "artifact" "cljfmt-1.2.3-darwin-amd64.tar.gz"}
           #js {"platform" "linux" "artifact" "cljfmt-1.2.3-linux-amd64.tar.gz"}
           #js {"platform" "foobar" "artifact" "cljfmt-1.2.3-linux-amd64.tar.gz"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe (expect (cljfmt/getArtifactName "1.2.3")) artifact)
            js/undefined))
        js/undefined))
    (describe "getArtifactUrl"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "cljfmt-1.2.3-win-amd64.zip"}
           #js {"platform" "darwin" "artifact" "cljfmt-1.2.3-darwin-amd64.tar.gz"}
           #js {"platform" "linux" "artifact" "cljfmt-1.2.3-linux-amd64.tar.gz"}
           #js {"platform" "foobar" "artifact" "cljfmt-1.2.3-linux-amd64.tar.gz"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe
              (expect (cljfmt/getArtifactUrl "1.2.3"))
              (str "https://github.com/weavejester/cljfmt/releases/download/1.2.3/" artifact))
            js/undefined))
        js/undefined))
    (describe "setup"
      (fn []
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljfmt/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "cljfmt" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljfmt/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "cljfmt" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "fetches exact version"
          (^:async fn []
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljfmt.tar.gz")
            (.mockResolvedValueOnce tc/extractTar "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljfmt/setup "1.2.3" "token 123"))
            (.toHaveBeenCalledWith (expect tc/find) "cljfmt" "1.2.3")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/weavejester/cljfmt/releases/download/1.2.3/cljfmt-1.2.3-linux-amd64.tar.gz"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "cljfmt" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        (it "fetches latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "9.9.9"}})
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljfmt.tar.gz")
            (.mockResolvedValueOnce tc/extractTar "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljfmt/setup "latest" "token 123"))
            (.toHaveBeenCalledWith
              (expect (.-getJson mocks))
              "https://api.github.com/repos/weavejester/cljfmt/releases/latest"
              #js {"Authorization" "token 123"})
            (.toHaveBeenCalledWith (expect tc/find) "cljfmt" "9.9.9")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/weavejester/cljfmt/releases/download/9.9.9/cljfmt-9.9.9-linux-amd64.tar.gz"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "cljfmt" "9.9.9")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        js/undefined))
    js/undefined))
