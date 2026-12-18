(ns babashka
  (:require ["@actions/core" :as core]
            ["@actions/tool-cache" :as tc]
            ["node:os" :as os]
            ["node:fs" :as fs]
            ["./releases.js" :as releases]))

(def identifier "Babashka")

(defn linuxCanRunDynamic []
  (try
    (if (some #(.startsWith % "ld-musl-") (fs/readdirSync "/lib"))
      false
      (fs/existsSync "/lib64/ld-linux-x86-64.so.2"))
    (catch :default _ false)))

(defn ^:async getLatestBabashka [github-auth]
  (await (releases/latest "babashka/babashka" "actions/setup-clojure" github-auth true "Babashka")))

(defn getArtifactName [version]
  (let [platform (os/platform)
        arch (releases/arch-name)
        prefix (str "babashka-" version "-")]
    (case platform
      "win32" (str prefix "windows-" arch ".zip")
      "darwin" (str prefix "macos-" arch ".tar.gz")
      (str prefix "linux-" arch
           (if (and (= arch "amd64") (linuxCanRunDynamic)) ".tar.gz" "-static.tar.gz")))))

(defn getArtifactUrl [version]
  (str "https://github.com/babashka/babashka/releases/download/v" version "/" (getArtifactName version)))

(defn ^:async extract [source]
  (await (releases/extract source)))

(defn ^:async setup [version github-auth]
  (let [ver (if (= version "latest") (await (getLatestBabashka github-auth)) version)
        cached (tc/find identifier ver)
        tool-dir (if (js/Boolean cached)
                   cached
                   (let [archive (await (tc/downloadTool (getArtifactUrl ver) js/undefined github-auth))
                         extracted (await (extract archive))]
                     (await (tc/cacheDir extracted identifier ver))
                     extracted))]
    (core/addPath tool-dir)
    js/undefined))
