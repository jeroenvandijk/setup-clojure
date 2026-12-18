(ns utils
  (:require ["node:path" :as path]
            ["@actions/core" :refer [platform]]
            ["./version.js" :refer [VERSION]]))

(defn getCacheVersionString [version]
  (let [parts (.split version ".")
        major (aget parts 0)
        minor (if (> (.-length parts) 1) (aget parts 1) "0")
        patch (if (> (.-length parts) 2)
                (.join (.slice parts 2) "-")
                "0")]
    (str major "." minor "." patch "-" VERSION)))

(defn isWindows [] (.-isWindows platform))
(defn isMacOS [] (.-isMacOS platform))

(defn getTempDir []
  (let [temp-dir (.-RUNNER_TEMP js/process.env)]
    (if (undefined? temp-dir)
      (let [base (cond (isWindows) (if (js/Boolean (.-USERPROFILE js/process.env))
                                     (.-USERPROFILE js/process.env) "C:\\")
                       (isMacOS) "/Users"
                       :else "/home")]
        (path/join base "actions" "temp"))
      temp-dir)))

(defn- parse-version [v]
  (mapv #(let [n (js/parseInt % 10)]
           (if (js/Boolean n) n 0))
        (.split v ".")))

(defn versionGte [a b]
  (let [pa (parse-version a)
        pb (parse-version b)
        n (max (count pa) (count pb))]
    (loop [i 0]
      (if (= i n)
        true
        (let [x (get pa i 0) y (get pb i 0)]
          (if (= x y)
            (recur (inc i))
            (> x y)))))))

(defn error-message [err]
  (if (instance? js/Error err) (.-message err) (js/String err)))

(defn inherit-java-env! [env]
  (doseq [k ["PATH" "JAVA_CMD"]]
    (when (js/Boolean (aget js/process.env k))
      (aset env k (aget js/process.env k))))
  env)

(defn random-temp-dir [base]
  (path/join base (str "temp_" (js/Math.floor (* (js/Math.random) 2000000000)))))
