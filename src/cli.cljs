;; Squint port of DeLaGuardo/setup-clojure's src/cli.ts.
;; Source: https://github.com/DeLaGuardo/setup-clojure/blob/main/src/cli.ts
;; Copyright (c) 2018 GitHub, Inc. and contributors
;; SPDX-License-Identifier: MIT
;; Retain the repository's MIT LICENSE when redistributing this port.

(ns cli
  (:require ["@actions/core" :as core]
            ["@actions/io" :as io]
            ["@actions/tool-cache" :as tc]
            ["@actions/exec" :as exec]
            ["@actions/http-client" :refer [HttpClient]]
            ["node:path" :as path]
            ["node:os" :as os]
            ["node:crypto" :as crypto]
            ["./fs.js" :as fs]
            ["./utils.js" :as utils]))

(def identifier "ClojureToolsDeps")

(def ^:private client
  (HttpClient. "actions/setup-clojure"
               js/undefined
               #js {:allowRetries true
                    :maxRetries 1}))

(defn- auth-headers [token]
  (if (js/Boolean token)
    #js {:Authorization token}
    #js {}))

(defn- ^:async tool-version [version github-auth]
  (core/debug "=== Check tool version")
  (if (= "latest" version)
    (let [repo (if (utils/isWindows)
                 "casselc/clj-msi"
                 "clojure/brew-install")
          response (await (.getJson client
                                     (str "https://api.github.com/repos/"
                                          repo "/releases/latest")
                                     (auth-headers github-auth)))
          tag (some-> response .-result .-tag_name)]
      (if (js/Boolean tag)
        (.replace tag #"^v" "")
        (throw (js/Error. "Can't obtain latest Clojure CLI version"))))
    version))

(defn- ^:async download-urls [tag github-auth]
  (core/debug "=== Get download URLs")
  (let [repo-url "https://github.com/clojure/brew-install/releases/download/"
        release-url (str repo-url tag "/")
        posix (str release-url "posix-install.sh")
        response (await (.getJson client
                                   (str "https://api.github.com/repos/clojure/brew-install/releases/tags/"
                                        tag)
                                   (auth-headers github-auth)))
        assets (some-> response .-result .-assets)
        ;; A POSIX release asset indicates the newer GitHub distribution layout.
        posix-available? (some #(= posix (.-browser_download_url %)) assets)
        linux (if posix-available?
                (str release-url "linux-install.sh")
                (str "https://download.clojure.org/install/linux-install-"
                     tag ".sh"))
        windows (str "https://github.com/casselc/clj-msi/releases/tag/v"
                     tag "/clojure-" tag ".msi")]
    {:posix (when posix-available? posix)
     :linux linux
     :windows windows}))

(defn- ^:async install-posix! [script destination]
  (core/debug "=== Install on Linux")
  (await (io/mkdirP destination))
  (await (exec/exec "bash" [(path/normalize script) "--prefix" destination]))
  destination)

(defn- ^:async install-windows! [script destination github-token]
  (core/debug "=== Install on Windows")
  (await (io/mkdirP destination))
  (core/debug (str "installing from " script " to " destination))
  (await (exec/getExecOutput
          "msiexec"
          ["/i" (str "\"" script "\"") "/qn"
           (str "APPLICATIONFOLDER=\"" destination "\"")]
          #js {:env #js {:GH_TOKEN github-token}
               :windowsVerbatimArguments true}))
  destination)

(defn- ^:async prepare-legacy-macos! [script github-token]
  (core/debug "=== Install extra deps for MacOS")
  (let [contents (await (fs/readFile script "utf-8"))
        patched (.replace contents
                          (js/RegExp. "install -D" "gim")
                          "$(brew --prefix coreutils)/bin/ginstall -D")]
    (await (fs/writeFile script patched "utf-8")))
  (await (exec/exec "brew" ["install" "coreutils"]
                    #js {:env #js {:HOMEBREW_GITHUB_API_TOKEN github-token
                                   :HOMEBREW_NO_INSTALL_CLEANUP "true"
                                   :HOME (if (js/Boolean (.-HOME js/process.env))
                                           (.-HOME js/process.env)
                                           "")}}))
  nil)

(defn- ^:async download-installer! [version url github-token]
  (let [output-dir (path/join (utils/getTempDir) (crypto/randomUUID))]
    (if (utils/isWindows)
      (do
        (await (exec/exec "gh"
                          ["release" "-R" "casselc/clj-msi" "download"
                           (str "v" version) "-D" output-dir]
                          #js {:env #js {:GH_TOKEN github-token}}))
        (path/join output-dir (str "clojure-" version ".msi")))
      (let [filename (.pop (.split url "/"))]
        (await (tc/downloadTool url
                                (path/join output-dir (or filename ""))
                                github-token))))))

(defn ^:async setup [requested-version github-token github-auth-token]
  (let [version (await (tool-version requested-version github-auth-token))
        windows? (utils/isWindows)
        install-dir (if windows? "C:\\tools" "/tmp/usr/local/opt")
        destination (path/join install-dir "ClojureTools")
        cache-version (utils/getCacheVersionString version)
        cached (tc/find identifier cache-version (os/arch))]
    (if (js/Boolean cached)
      (do
        (core/info (str "Clojure CLI found in cache " cached))
        (await (fs/mkdir install-dir #js {:recursive true}))
        (await (fs/cp cached destination #js {:recursive true})))
      (let [{:keys [linux posix windows]}
            (await (download-urls version github-auth-token))
            macos? (utils/isMacOS)
            url (cond macos? (or posix linux)
                      windows? windows
                      :else linux)
            script (await (download-installer! version url github-token))]
        (core/debug (str "Finish downloading of installation script to " script))
        (when (and macos? (not posix))
          (await (prepare-legacy-macos! script github-token)))
        (let [installed (if windows?
                          (await (install-windows! script destination github-token))
                          (await (install-posix! script destination)))]
          (core/debug (str "clojure tools deps installed to " installed))
          (await (tc/cacheDir installed identifier cache-version)))))
    (core/exportVariable "CLOJURE_INSTALL_DIR" destination)
    (core/addPath (if windows?
                    destination
                    (path/join destination "bin")))
    ;; The TypeScript API resolves to undefined (Promise<void>).
    js/undefined))

;; Keep the original JavaScript export spelling for existing callers.
(defn ^:async getLatestDepsClj [github-auth]
  (core/debug "=== Fetch latest version of deps clj")
  (let [response (await (.getJson client
                                   "https://api.github.com/repos/borkdude/deps.clj/releases/latest"
                                   #js {:Authorization github-auth}))
        tag (some-> response .-result .-tag_name)
        version (when (js/Boolean tag) (.replace tag #"^v" ""))]
    (if (js/Boolean version)
      version
      (throw (js/Error. "Can't obtain latest deps.clj version")))))
