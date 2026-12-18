;; Squint tests ported from the upstream MIT-licensed test suite.
(ns zprint-test
  (:require ["vitest" :refer [vi describe it test expect beforeEach afterEach beforeAll afterAll]]
            ["node:os" :as os]
            ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["../lib/zprint.js" :as zprint]))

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

(.mock vi "../lib/fs.js")

(describe "zprint tests"
  (fn []
    (beforeEach
      (fn []
        (.resetAllMocks vi)
        js/undefined))
    (describe "getLatestZprint"
      (fn []
        (it "uses tag_name as latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (zprint/getLatestZprint))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/kkinnear/zprint/releases/latest"
                js/undefined))
            js/undefined))
        (it "supports authorization"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v1.2.3"}})
            (let [res (await (zprint/getLatestZprint "token 123"))]
              (.toBe (expect res) "1.2.3")
              (.toHaveBeenCalledWith
                (expect (.-getJson mocks))
                "https://api.github.com/repos/kkinnear/zprint/releases/latest"
                #js {"Authorization" "token 123"}))
            js/undefined))
        (it "throws on http client error"
          (^:async fn []
            (.mockRejectedValueOnce (.-getJson mocks) (js/Error. "some error"))
            (await (.toThrow (.-rejects (expect (zprint/getLatestZprint))) "some error"))
            js/undefined))
        (it "throws on wrong client answer"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"foo" "bar"}})
            (await (.toThrow (.-rejects (expect (zprint/getLatestZprint))) "Can't obtain latest zprint version"))
            js/undefined))
        js/undefined))
    (describe "getArtifactName"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "zprint-filter-1.2.3"}
           #js {"platform" "darwin" "artifact" "zprintm-1.2.3"}
           #js {"platform" "linux" "artifact" "zprintl-1.2.3"}
           #js {"platform" "foobar" "artifact" "zprintl-1.2.3"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe (expect (zprint/getArtifactName "1.2.3")) artifact)
            js/undefined))
        js/undefined))
    (describe "getArtifactUrl"
      (fn []
        ((.each test
          [#js {"platform" "win32" "artifact" "zprint-filter-1.2.3"}
           #js {"platform" "darwin" "artifact" "zprintm-1.2.3"}
           #js {"platform" "linux" "artifact" "zprintl-1.2.3"}
           #js {"platform" "foobar" "artifact" "zprintl-1.2.3"}])
          "$platform -> $artifact"
          (fn [{:keys [platform artifact]}]
            (.mockReturnValueOnce os/platform platform)
            (.toBe
              (expect (zprint/getArtifactUrl "1.2.3"))
              (str "https://github.com/kkinnear/zprint/releases/download/1.2.3/" artifact))
            js/undefined))
        js/undefined))
    (describe "setup"
      (fn []
        (it "uses cache"
          (^:async fn []
            (.mockReturnValueOnce tc/find "/foo/bar")
            (await (zprint/setup "1.2.3"))
            (.toHaveBeenCalledWith (expect tc/find) "zprint" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/foo/bar")
            js/undefined))
        (it "fetches exact version"
          (^:async fn []
            (.mockResolvedValueOnce tc/downloadTool "/foo/zprint")
            (.mockResolvedValueOnce tc/cacheFile "/bar/zprint")
            (await (zprint/setup "1.2.3" "token 123"))
            (.toHaveBeenCalledWith (expect tc/find) "zprint" "1.2.3")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/kkinnear/zprint/releases/download/1.2.3/zprintl-1.2.3"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheFile) "/foo/zprint" "zprint" "zprint" "1.2.3")
            (.toHaveBeenCalledWith (expect core/addPath) "/bar/zprint")
            js/undefined))
        (it "fetches latest version"
          (^:async fn []
            (.mockResolvedValueOnce (.-getJson mocks) #js {"result" #js {"tag_name" "v9.9.9"}})
            (.mockResolvedValueOnce tc/downloadTool "/foo/zprint")
            (.mockResolvedValueOnce tc/cacheFile "/bar/zprint")
            (await (zprint/setup "latest" "token 123"))
            (.toHaveBeenCalledWith
              (expect (.-getJson mocks))
              "https://api.github.com/repos/kkinnear/zprint/releases/latest"
              #js {"Authorization" "token 123"})
            (.toHaveBeenCalledWith (expect tc/find) "zprint" "9.9.9")
            (.toHaveBeenCalledWith
              (expect tc/downloadTool)
              "https://github.com/kkinnear/zprint/releases/download/9.9.9/zprintl-9.9.9"
              js/undefined
              "token 123")
            (.toHaveBeenCalledWith (expect tc/cacheFile) "/foo/zprint" "zprint" "zprint" "9.9.9")
            (.toHaveBeenCalledWith (expect core/addPath) "/bar/zprint")
            js/undefined))
        js/undefined))
    js/undefined))
