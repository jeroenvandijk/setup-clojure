(ns cljstyle
  (:require ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["./releases.js" :as releases]))

(def identifier "cljstyle")

(defn ^:async getLatestCljstyle [github-auth]
  (await (releases/latest "greglook/cljstyle" "actions/setup-clojure" github-auth true identifier)))

(defn getArtifactName [version]
  (let [[major minor] (mapv #(js/parseInt %) (.split version "."))
        platform (if (= "darwin" (os/platform)) "macos" "linux")
        arch (if (= "arm64" (os/arch)) "arm64" "amd64")
        prefix (str "cljstyle_" version "_" platform)]
    (if (or (> major 0) (> minor 15))
      (str prefix "_" arch ".zip")
      (if (= arch "amd64")
        (str prefix ".zip")
        (throw (js/Error. "This cljstyle version only supports x86-64 architecture."))))))

(defn getArtifactUrl [version]
  (str "https://github.com/greglook/cljstyle/releases/download/" version "/" (getArtifactName version)))

(defn ^:async setup [version github-auth]
  (await (releases/setup-archive! identifier version github-auth getLatestCljstyle getArtifactUrl tc/extractZip)))
