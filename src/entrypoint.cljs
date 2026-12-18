(ns entrypoint
  (:require ["@actions/core" :as core]
            ["@actions/cache" :as cache]
            ["./leiningen.js" :as lein]
            ["./boot.js" :as boot]
            ["./cli.js" :as cli]
            ["./babashka.js" :as bb]
            ["./clj-kondo.js" :as clj-kondo]
            ["./cljfmt.js" :as cljfmt]
            ["./cljstyle.js" :as cljstyle]
            ["./zprint.js" :as zprint]
            ["./utils.js" :as utils]
            ["./version.js" :refer [VERSION]]
            ["node:path" :as path]
            ["node:os" :as os]))

(def ^:private cache-dir (or (.-RUNNER_TOOL_CACHE js/process.env) ""))

(defn- cache-key [identifier version]
  (str "setupclojure-" (os/platform) "-" VERSION "-" identifier "-" version))

(defn- cache-paths [identifier]
  [(path/join cache-dir identifier)])

(defn- error-message [err]
  (if (instance? js/Error err) (.-message err) (js/String err)))

(defn- ^:async setup-tool! [identifier version invalidate-cache? setup-fn]
  (let [cache-hit?
        (try
          (if (and (not= version "latest") (not invalidate-cache?))
            (not (undefined? (await (cache/restoreCache (cache-paths identifier)
                                                      (cache-key identifier version)))))
            false)
          (catch :default err
            (core/debug (error-message err))
            false))]
    (await (setup-fn))
    (when (and (not cache-hit?) (not= version "latest"))
      (try
        (await (cache/saveCache (cache-paths identifier) (cache-key identifier version)))
        (catch :default err
          (core/debug (error-message err)))))
    js/undefined))

(defn ^:async main []
  (let [lein-version (core/getInput "lein")
        boot-version (core/getInput "boot")
        tdeps-version (core/getInput "tools-deps")
        cli-version (core/getInput "cli")
        bb-version (core/getInput "bb")
        kondo-version (core/getInput "clj-kondo")
        fmt-version (core/getInput "cljfmt")
        style-version (core/getInput "cljstyle")
        zprint-version (core/getInput "zprint")
        _ (core/getInput "deps.exe") ; retained legacy input lookup
        invalidate-cache? (core/getBooleanInput "invalidate-cache")
        github-token (core/getInput "github-token")
        github-auth (if (js/Boolean github-token) (str "Bearer " github-token) js/undefined)
        codeberg-token (core/getInput "codeberg-token")
        codeberg-auth (if (js/Boolean codeberg-token) (str "token " codeberg-token) js/undefined)
        effective-cli (if (js/Boolean cli-version) cli-version tdeps-version)
        tools []]
    (try
      ;; Each descriptor contains an identifier, requested version and deferred setup.
      ;; Starting the promises in order preserves the upstream concurrent setup.
      (doseq [[id version setup-fn]
              [[lein/identifier lein-version #(lein/setup lein-version github-auth codeberg-auth)]
               [boot/identifier boot-version #(boot/setup boot-version github-auth)]
               [cli/identifier effective-cli #(cli/setup effective-cli github-token github-auth)]
               [bb/identifier bb-version #(bb/setup bb-version github-auth)]
               [clj-kondo/identifier kondo-version #(clj-kondo/setup kondo-version github-auth)]
               [cljfmt/identifier fmt-version #(cljfmt/setup fmt-version github-auth)]
               [cljstyle/identifier style-version #(cljstyle/setup style-version github-auth)]
               [zprint/identifier zprint-version #(zprint/setup zprint-version github-auth)]]]
        (when (js/Boolean version)
          (when (and (= id cljstyle/identifier) (utils/isWindows))
            (throw (js/Error. "cljstyle on windows is not supported yet.")))
          (.push tools (setup-tool! id version invalidate-cache? setup-fn))))
      (when (zero? (.-length tools))
        (throw (js/Error. "You must specify at least one clojure tool.")))
      (await (js/Promise.all tools))
      (catch :default err
        (let [message (error-message err)]
          (core/debug message)
          (core/setFailed message))))
    js/undefined))
