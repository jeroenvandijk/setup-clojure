(ns releases
  (:require ["@actions/core" :as core]
            ["@actions/http-client" :refer [HttpClient]]
            ["@actions/tool-cache" :as tc]
            ["node:os" :as os]))

(defn ^:async latest [repo agent github-auth strip-v? display-name]
  (let [client (HttpClient. agent js/undefined #js {:allowRetries true :maxRetries 1})
        response (await (.getJson client
                                  (str "https://api.github.com/repos/" repo "/releases/latest")
                                  (if (js/Boolean github-auth)
                                    #js {:Authorization github-auth}
                                    js/undefined)))
        tag (some-> response .-result .-tag_name)
        version (if (and strip-v? (some? tag)) (.replace tag #"^v" "") tag)]
    (if (js/Boolean version)
      version
      (throw (js/Error. (str "Can't obtain latest " display-name " version"))))))

(defn arch-name []
  (if (= "arm64" (os/arch)) "aarch64" "amd64"))

(defn ^:async extract [source]
  (if (.endsWith source ".zip")
    (await (tc/extractZip source))
    (await (tc/extractTar source))))

(defn ^:async setup-archive! [identifier version github-auth latest-version artifact-url extract-fn]
  (let [ver (if (= version "latest") (await (latest-version github-auth)) version)
        cached (tc/find identifier ver)
        tool-dir (if (js/Boolean cached)
                   (do (core/info (str "Using cached directory: " cached)) cached)
                   (let [url (artifact-url ver)
                         _ (core/info (str "Downloading: " url))
                         artifact (await (tc/downloadTool url js/undefined github-auth))
                         extracted (await (extract-fn artifact))
                         saved (await (tc/cacheDir extracted identifier ver))]
                     (core/info (str "Caching directory: " saved))
                     saved))]
    (core/addPath tool-dir)
    js/undefined))
