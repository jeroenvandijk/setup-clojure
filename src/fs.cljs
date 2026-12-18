(ns fs
  (:require ["node:fs/promises" :as fsp]))
(def stat fsp/stat)
(def chmod fsp/chmod)
(def readFile fsp/readFile)
(def writeFile fsp/writeFile)
(def cp fsp/cp)
(def mkdir fsp/mkdir)
(def readdir fsp/readdir)
