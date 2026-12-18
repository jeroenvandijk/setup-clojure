(ns check-bundle
  (:require ["node:child_process" :refer [spawnSync]]))

(let [env #js {}
      ;; Preserve only system settings needed to start Node, never workflow tokens.
      _ (doseq [key ["PATH" "Path" "SystemRoot" "WINDIR" "HOME" "USERPROFILE"]]
          (when-let [value (aget js/process.env key)]
            (aset env key value)))
      _ (aset env "INPUT_INVALIDATE-CACHE" "false")
      result (spawnSync (.-execPath js/process)
                        ["dist/index.cjs"]
                        #js {:encoding "utf8" :env env})
      output (str (.-stdout result) (.-stderr result))]
  (when (.-error result)
    (throw (.-error result)))
  (print output)
  (when-not (and (= 1 (.-status result))
                 (.includes output "You must specify at least one clojure tool."))
    (throw (js/Error. "Bundled action failed the startup check.")))
  (println "Bundle startup check passed."))
