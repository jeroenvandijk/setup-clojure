(ns boot
  (:require ["@actions/core" :as core]
            ["@actions/io" :as io]
            ["@actions/tool-cache" :as tc]
            ["@actions/exec" :as exec]
            ["node:path" :as path]
            ["node:os" :as os]
            ["./fs.js" :as fs]
            ["./utils.js" :as utils]))

(def identifier "Boot")

(defn- temp-directory []
  (if (js/Boolean (.-RUNNER_TEMP js/process.env))
    (.-RUNNER_TEMP js/process.env)
    (let [base (cond (utils/isWindows)
                     (if (js/Boolean (.-USERPROFILE js/process.env))
                       (.-USERPROFILE js/process.env) "C:\\")
                     (= "darwin" (.-platform js/process)) "/Users"
                     :else "/home")]
      (path/join base "actions" "temp"))))

(defn- ^:async set-windows-registry! []
  (let [output (atom "")]
    (await (exec/exec "java -XshowSettings:properties -version" []
                      #js {:listeners #js {:stderr (fn [data] (swap! output str (.toString data)))}}))
    (when-let [match (.match @output (js/RegExp. "^\\s*java\\.version = (.*)$" "m"))]
      (let [version (.trim (aget match 1))
            base "HKLM\\SOFTWARE\\JavaSoft\\Java Runtime Environment"]
        (await (exec/exec (str "reg add \"" base "\" /v CurrentVersion /d " version " /f")))
        (await (exec/exec (str "reg add \"" base "\\" version "\" /v JavaHome /d \""
                              (js/String (.-JAVA_HOME js/process.env)) "\" /f")))))
    js/undefined))

(defn- ^:async install-boot! [script destination version]
  (await (io/mkdirP destination))
  (let [bin (path/normalize script)
        stats (await (fs/stat bin))
        home (path/join destination "boot")
        bin-dir (path/join home "bin")
        extension (if (utils/isWindows) ".exe" "")]
    (when-not (.isFile stats)
      (throw (js/Error. "Not a file")))
    (await (io/mkdirP bin-dir))
    (await (io/mv bin (path/join bin-dir (str "boot" extension))))
    (when-not (utils/isWindows)
      (await (fs/chmod (path/join bin-dir "boot") "0755")))
    (let [env #js {:BOOT_HOME home}]
      (when-not (= version "latest")
        (aset env "BOOT_VERSION" version))
      (utils/inherit-java-env! env)
      (await (exec/exec (str "./boot" extension " " (if (= version "latest") "-u" "-V"))
                        [] #js {:cwd bin-dir :env env})))
    home))

(defn ^:async setup [version github-auth]
  (let [cache-version (utils/getCacheVersionString version)
        cached (tc/find identifier cache-version (os/arch))]
    (when (utils/isWindows)
      (await (set-windows-registry!)))
    (let [tool-path (if (and (js/Boolean cached) (not= version "latest"))
                      (do (core/info (str "Boot found in cache " cached)) cached)
                      (let [url (str "https://github.com/boot-clj/boot-bin/releases/download/latest/boot."
                                     (if (utils/isWindows) "exe" "sh"))
                            script (await (tc/downloadTool url js/undefined github-auth))
                            destination (utils/random-temp-dir (temp-directory))
                            installed (await (install-boot! script destination version))]
                        (core/debug (str "Boot installed to " installed))
                        (await (tc/cacheDir installed identifier cache-version))))]
      (core/exportVariable "BOOT_HOME" tool-path)
      (when-not (= version "latest")
        (core/exportVariable "BOOT_VERSION" version))
      (core/addPath (path/join tool-path "bin"))
      js/undefined)))
