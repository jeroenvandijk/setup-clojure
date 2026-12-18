(ns build
  (:require ["node:fs" :as fs]
            ["esbuild" :as esbuild]))

(defn ^:async package! []
  ;; Remove old chunks from ncc or a previous esbuild build.
  (fs/rmSync "dist" #js {:recursive true :force true})
  (await (esbuild/build
          #js {:entryPoints ["lib/setup-clojure.js"]
               :bundle true
               :platform "node"
               :target "node24"
               :format "cjs"
               :outfile "dist/index.cjs"
               :sourcemap true
               :legalComments "linked"
               :logLevel "info"})))

(await (package!))
