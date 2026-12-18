(ns leiningen
  (:require ["@actions/core" :as core]
            ["@actions/io" :as io]
            ["@actions/tool-cache" :as tc]
            ["@actions/exec" :as exec]
            ["node:path" :as path]
            ["node:os" :as os]
            ["./fs.js" :as fs]
            ["./utils.js" :as utils]))

(def identifier "Leiningen")
(def ^:private jar-base "https://github.com/technomancy/leiningen/releases/download")
(def ^:private codeberg-script-version "2.13.0")

(defn- ^:async download-standalone-jar! [version github-auth]
  (let [filename (str "leiningen-" version "-standalone.jar")
        jar-path (path/join (utils/getTempDir) filename)
        url (str jar-base "/" version "/" filename)]
    (core/info (str "Downloading Leiningen JAR from " url))
    (try
      (await (tc/downloadTool url jar-path github-auth))
      (catch :default error
        (when-not (and (some? error) (= 404 (.-httpStatusCode error)))
          (throw error))
        (let [zip-name (.replace filename #"\.jar$" ".zip")
              zip-url (str jar-base "/" version "/" zip-name)
              zip-path (path/join (utils/getTempDir) zip-name)]
          (core/info (str "Leiningen JAR returned 404, retrying ZIP artifact from " zip-url))
          (let [downloaded (await (tc/downloadTool zip-url zip-path github-auth))]
            (await (io/mv downloaded jar-path))
            jar-path))))))

(defn- bin-script-url [version file codeberg?]
  (if codeberg?
    (str "https://codeberg.org/api/v1/repos/leiningen/leiningen/raw/bin/" file "?ref=" version)
    (str "https://raw.githubusercontent.com/technomancy/leiningen/" version "/bin/" file)))

(defn- ^:async verify-bin-version! [script url version]
  (let [content (await (fs/readFile script "utf8"))
        match (.exec #"LEIN_VERSION\s*=\s*[\"']?([^\"'\s]+)" content)
        script-version (when match (aget match 1))]
    (cond
      (nil? script-version)
      (core/debug (str "No LEIN_VERSION found in " url ", skipping version check"))
      (not= script-version version)
      (throw (js/Error. (str "Leiningen launcher script downloaded from " url
                            " is for version " script-version ", but version " version " was requested"))))
    js/undefined))

(defn- ^:async download-bin-script! [version file codeberg? auth]
  (let [url (bin-script-url version file codeberg?)
        script (await (tc/downloadTool url (path/join (utils/getTempDir) file) auth))]
    (await (verify-bin-version! script url version))
    script))

(defn- ^:async latest-version [github-auth]
  (let [response (await (js/fetch "https://api.github.com/repos/technomancy/leiningen/releases/latest"
                                  #js {:headers (if (js/Boolean github-auth)
                                                  #js {:Authorization github-auth}
                                                  #js {})}))]
    (when-not (.-ok response)
      (throw (js/Error. (str "Failed to fetch latest Leiningen version: " (.-statusText response)))))
    (.-tag_name (await (.json response)))))

(defn- ^:async install-leiningen! [scripts jar-path version destination]
  (await (io/mkdirP destination))
  (let [tool-dir (path/join destination "leiningen")
        bin-dir (path/join tool-dir "bin")]
    (doseq [script scripts]
      (let [bin (path/normalize script)
            stats (await (fs/stat bin))]
        (when-not (.isFile stats)
          (throw (js/Error. "Not a file")))
        (await (io/mkdirP bin-dir))
        (await (io/mv bin (path/join bin-dir (path/basename bin))))
        (when-not (utils/isWindows)
          (await (fs/chmod (path/join bin-dir "lein") "0755")))))
    (let [self-installs (path/join tool-dir "self-installs")
          filename (str "leiningen-" version "-standalone.jar")
          env (utils/inherit-java-env! #js {:LEIN_HOME tool-dir})]
      (await (io/mkdirP self-installs))
      (await (io/mv jar-path (path/join self-installs filename)))
      (await (exec/exec (if (utils/isWindows) "powershell .\\lein.ps1 version" "./lein version")
                        [] #js {:cwd bin-dir :env env})))
    tool-dir))

(defn- ^:async leiningen-jar [tool-path]
  (let [directory (path/join tool-path "self-installs")
        files (await (fs/readdir directory))]
    (when-let [file (some #(when (.endsWith % ".jar") %) files)]
      (path/join directory file))))

(defn ^:async setup [version github-auth codeberg-auth]
  (let [cache-version (utils/getCacheVersionString version)
        cached (tc/find identifier cache-version (os/arch))
        tool-path
        (if (and (js/Boolean cached) (not= version "latest"))
          (do (core/info (str "Leiningen found in cache " cached)) cached)
          (let [resolved (if (= version "latest") (await (latest-version github-auth)) version)
                codeberg? (utils/versionGte resolved codeberg-script-version)
                bin-auth (if codeberg? codeberg-auth github-auth)
                filenames (if (utils/isWindows) ["lein.ps1" "lein.bat"] ["lein"])
                scripts []]
            ;; Keep the downloads sequential, including on Windows.
            (doseq [filename filenames]
              (.push scripts (await (download-bin-script! resolved filename codeberg? bin-auth))))
            (let [jar-path (await (download-standalone-jar! resolved github-auth))
                  destination (utils/random-temp-dir (utils/getTempDir))
                  installed (await (install-leiningen! scripts jar-path resolved destination))]
              (core/debug (str "Leiningen installed to " installed))
              (await (tc/cacheDir installed identifier cache-version)))))]
    (when-let [jar (await (leiningen-jar tool-path))]
      (core/exportVariable "LEIN_JAR" jar))
    (core/exportVariable "LEIN_HOME" tool-path)
    (core/addPath (path/join tool-path "bin"))
    js/undefined))
