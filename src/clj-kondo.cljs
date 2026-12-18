(ns clj-kondo
  (:require ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["./releases.js" :as releases]))

(def identifier "clj-kondo")

(defn ^:async getLatestCljKondo [github-auth]
  (await (releases/latest "clj-kondo/clj-kondo" "actions/setup-clj-kondo" github-auth true identifier)))

(defn getArtifactName [version]
  (let [platform (case (os/platform)
                   "win32" "windows"
                   "darwin" "macos"
                   "linux")]
    (str identifier "-" version "-" platform "-" (releases/arch-name) ".zip")))

(defn getArtifactUrl [version]
  (str "https://github.com/clj-kondo/clj-kondo/releases/download/v" version "/" (getArtifactName version)))

(defn ^:async setup [version github-auth]
  (await (releases/setup-archive! identifier version github-auth getLatestCljKondo getArtifactUrl tc/extractZip)))
