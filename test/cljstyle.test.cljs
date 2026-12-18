;; Squint tests ported from the upstream MIT-licensed test suite.
(ns cljstyle-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:os" :as os]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["../lib/cljstyle.js" :as cljstyle]))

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

(describe "cljstyle tests"
  (fn []
    (beforeEach
      (fn []
        (.resetAllMocks vi)
        js/undefined))
    (describe "getLatestCljstyle"
      (fn []
        (it "uses tag_name as latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "1.2.3"}})
            (let [res (await (cljstyle/getLatestCljstyle))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/greglook/cljstyle/releases/latest"
                js/undefined))
            js/undefined))
        (it "supports authorization"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "1.2.3"}})
            (let [res (await (cljstyle/getLatestCljstyle "token 123"))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/greglook/cljstyle/releases/latest"
                #js {"Authorization" "token 123"}))
            js/undefined))
        (it "throws on http client error"
          (^:async fn []
            (.mockRejectedValueOnce (.-getJson mocks) (js/Error. "some error"))
            (await (.toThrow (.-rejects (expect (cljstyle/getLatestCljstyle))) "some error"))
            js/undefined))
        (it "throws on wrong client answer"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"foo" "bar"}})
            (await (.toThrow (.-rejects (expect (cljstyle/getLatestCljstyle))) "Can't obtain latest cljstyle version"))
            js/undefined))
        js/undefined))
    (describe "getArtifactName"
      (fn []
        ((.each test
          [#js {"platform" "darwin" "artifact" "cljstyle_1.2.3_macos_amd64.zip"}
           #js {"platform" "linux" "artifact" "cljstyle_1.2.3_linux_amd64.zip"}
           #js {"platform" "foobar" "artifact" "cljstyle_1.2.3_linux_amd64.zip"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe (expect (cljstyle/getArtifactName "1.2.3")) artifact)
            js/undefined))
        js/undefined))
    (describe "getArtifactUrl"
      (fn []
        ((.each test
          [#js {"platform" "darwin" "version" "1.2.3" "artifact" "cljstyle_1.2.3_macos_amd64.zip"}
           #js {"platform" "linux" "version" "1.2.3" "artifact" "cljstyle_1.2.3_linux_amd64.zip"}
           #js {"platform" "foobar" "version" "1.2.3" "artifact" "cljstyle_1.2.3_linux_amd64.zip"}
           #js {"platform" "darwin" "version" "0.15.0" "artifact" "cljstyle_0.15.0_macos.zip"}
           #js {"platform" "linux" "version" "0.15.0" "artifact" "cljstyle_0.15.0_linux.zip"}
           #js {"platform" "foobar" "version" "0.15.0" "artifact" "cljstyle_0.15.0_linux.zip"}])
          "$platform -> $artifact"
          (fn [{:keys [platform version artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe
              (expect (cljstyle/getArtifactUrl version))
              (str "https://github.com/greglook/cljstyle/releases/download/" version "/" artifact))
            js/undefined))
        js/undefined))
    (describe "setup"
      (fn []
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljstyle/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "cljstyle" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (cljstyle/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "cljstyle" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "fetches exact version"
          (^:async fn []
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljstyle.tar.gz")
            (.mockResolvedValueOnce tc/extractZip "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljstyle/setup "1.2.3" "token 123"))
            (.toHaveBeenCalledWith (expect tc/find) "cljstyle" "1.2.3")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/greglook/cljstyle/releases/download/1.2.3/cljstyle_1.2.3_linux_amd64.zip"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "cljstyle" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        (it "fetches latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v9.9.9"}})
            (.mockResolvedValueOnce tc/downloadTool "/foo/cljstyle.tar.gz")
            (.mockResolvedValueOnce tc/extractZip "/bar/baz")
            (.mockResolvedValueOnce tc/cacheDir "/qux")
            (await (cljstyle/setup "latest" "token 123"))
            (.toHaveBeenCalledWith
              (expect (.-getJson mocks))
              "https://api.github.com/repos/greglook/cljstyle/releases/latest"
              #js {"Authorization" "token 123"})
            (.toHaveBeenCalledWith (expect tc/find) "cljstyle" "9.9.9")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/greglook/cljstyle/releases/download/9.9.9/cljstyle_9.9.9_linux_amd64.zip"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheDir) "/bar/baz" "cljstyle" "9.9.9")
            (.toHaveBeenCalledWith (expect core/addPath) "/qux")
            js/undefined))
        js/undefined))
    js/undefined))
