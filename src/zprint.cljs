(ns zprint
  (:require ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["./fs.js" :as fs]
            ["./releases.js" :as releases]))

(def identifier "zprint")

(defn ^:async getLatestZprint [github-auth]
  (await (releases/latest "kkinnear/zprint" "actions/setup-zprint" github-auth true identifier)))

(defn getArtifactName [version]
  (str (case (os/platform)
         "win32" "zprint-filter-"
         "darwin" (if (= "arm64" (os/arch)) "zprintma-" "zprintm-")
         "zprintl-")
       version))

(defn getArtifactUrl [version]
  (str "https://github.com/kkinnear/zprint/releases/download/" version "/" (getArtifactName version)))

(defn ^:async setup [version github-auth]
  (let [ver (if (= version "latest") (await (getLatestZprint github-auth)) version)
        cached (tc/find identifier ver)
        tool-dir (if (js/Boolean cached)
                   (do (core/info (str "Cached: " cached)) cached)
                   (let [url (getArtifactUrl ver)
                         _ (core/info (str "Artifact: " url))
                         artifact (await (tc/downloadTool url js/undefined github-auth))
                         _ (await (fs/chmod artifact "0755"))
                         saved (await (tc/cacheFile artifact identifier "zprint" ver))]
                     (core/info (str "Saved: " saved))
                     saved))]
    (core/addPath tool-dir)
    js/undefined))
