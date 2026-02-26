(ns playwright.network
  "Network response reading — thin wrappers over Playwright Response.
   Useful for inspecting responses returned by navigation or waited actions."
  (:import [com.microsoft.playwright Response]))

(set! *warn-on-reflection* true)

(defn response-status
  "Get the HTTP status code of a Response."
  ^long [^Response resp]
  (.status resp))

(defn response-url
  "Get the URL of a Response."
  ^String [^Response resp]
  (.url resp))

(defn response-ok?
  "Check if the Response status is in 200-299 range."
  [^Response resp]
  (.ok resp))

(defn response-text
  "Get the Response body as a string."
  ^String [^Response resp]
  (.text resp))

(defn response-headers
  "Get all Response headers as a Clojure map."
  [^Response resp]
  (into {} (.headers resp)))

(defn response-body
  "Get the Response body as a byte array."
  ^bytes [^Response resp]
  (.body resp))
