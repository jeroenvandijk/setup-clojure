;; Squint tests ported from the upstream MIT-licensed test suite.
(ns fs-test
  (:require ["vitest" :refer [expect it]]
            ["../lib/fs.js" :as fs]
            ["node:fs/promises" :as fsp]))

(it "forwards the filesystem API without changing functions"
  (fn []
    (doseq [name ["stat" "chmod" "readFile" "writeFile" "cp" "mkdir" "readdir"]]
      (.toBe (expect (aget fs name)) (aget fsp name)))
    js/undefined))
