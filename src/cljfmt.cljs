(ns cljfmt
  (:require ["node:os" :as os]
            ["./releases.js" :as releases]))

(def identifier "cljfmt")

(defn ^:async getLatestCljFmt [github-auth]
  (await (releases/latest "weavejester/cljfmt" "actions/setup-cljfmt" github-auth false identifier)))

(defn getArtifactName [version]
  (let [platform (os/platform)
        os-name (case platform "win32" "win" "darwin" "darwin" "linux")]
    (str identifier "-" version "-" os-name "-" (releases/arch-name)
         (if (= platform "win32") ".zip" ".tar.gz"))))

(defn getArtifactUrl [version]
  (str "https://github.com/weavejester/cljfmt/releases/download/" version "/" (getArtifactName version)))

(defn ^:async extract [source]
  (await (releases/extract source)))

(defn ^:async setup [version github-auth]
  (await (releases/setup-archive! identifier version github-auth getLatestCljFmt getArtifactUrl extract)))
