(ns setup-clojure
  (:require ["./entrypoint.js" :refer [main]]))

(defn- ^:async run []
  (await (main))
  (js/process.exit))

(run)
