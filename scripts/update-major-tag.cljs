(ns update-major-tag
  (:require ["node:child_process" :refer [execFileSync]]))

(defn- git [args]
  (.trim (execFileSync "git" args #js {:encoding "utf8"})))

(defn- update-major-tag! [tag]
  (when-not (and (string? tag) (re-matches #"\d+\.\d+\.\d+" tag))
    (throw (js/Error. "Expected a full x.y.z release tag.")))
  (let [major (first (.split tag "."))
        commit (git ["rev-list" "-n" "1" (str "refs/tags/" tag)])]
    (println (str "Updating major tag " major " to " tag " (" commit ")"))
    (git ["config" "user.name" "github-actions[bot]"])
    (git ["config" "user.email" "github-actions[bot]@users.noreply.github.com"])
    (git ["tag" "-f" major commit])
    (git ["push" "origin" (str "refs/tags/" major) "--force"])
    (println (str "Successfully updated " major " to " tag))))

(update-major-tag! (.-RELEASE_TAG js/process.env))
