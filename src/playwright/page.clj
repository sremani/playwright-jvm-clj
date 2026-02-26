(ns playwright.page
  "Page operations: navigation, properties, JavaScript execution, waiting,
   and locator creation. All functions take a Page instance as the first arg.

   Playwright pages auto-wait for elements by default — no explicit waits
   needed for most click/fill/type operations (that's the Locator's job).
   This namespace provides page-level waiting for load states, URLs, and
   JavaScript conditions."
  (:require [clojure.string :as str])
  (:import [com.microsoft.playwright Page Response Locator
            Page$WaitForFunctionOptions Page$GetByRoleOptions Page$GetByTextOptions]
           [com.microsoft.playwright.options LoadState AriaRole]
           [java.util.function Predicate]))

(set! *warn-on-reflection* true)

;; ---------------------------------------------------------------------------
;; Navigation
;; ---------------------------------------------------------------------------

(defn navigate
  "Navigate to a URL. Returns {:status :url :ok?} or nil if no response."
  [^Page page ^String url]
  (let [^Response resp (.navigate page url)]
    (when resp
      {:status (.status resp)
       :url    (.url resp)
       :ok?    (.ok resp)})))

(defn go-back
  "Navigate back in history. Returns response map or nil."
  [^Page page]
  (let [^Response resp (.goBack page)]
    (when resp
      {:status (.status resp)
       :url    (.url resp)
       :ok?    (.ok resp)})))

(defn go-forward
  "Navigate forward in history. Returns response map or nil."
  [^Page page]
  (let [^Response resp (.goForward page)]
    (when resp
      {:status (.status resp)
       :url    (.url resp)
       :ok?    (.ok resp)})))

(defn reload
  "Reload the current page. Returns response map or nil."
  [^Page page]
  (let [^Response resp (.reload page)]
    (when resp
      {:status (.status resp)
       :url    (.url resp)
       :ok?    (.ok resp)})))

;; ---------------------------------------------------------------------------
;; Properties
;; ---------------------------------------------------------------------------

(defn title
  "Get the page title."
  ^String [^Page page]
  (.title page))

(defn url
  "Get the current page URL."
  ^String [^Page page]
  (.url page))

(defn content
  "Get the full HTML content of the page."
  ^String [^Page page]
  (.content page))

(defn set-content
  "Set the page HTML content."
  [^Page page ^String html]
  (.setContent page html))

;; ---------------------------------------------------------------------------
;; JavaScript execution
;; ---------------------------------------------------------------------------

(defn evaluate
  "Evaluate a JavaScript expression in the page context.
   Returns the deserialized result (strings, numbers, booleans, maps, vectors)."
  [^Page page ^String expression]
  (.evaluate page expression))

(defn evaluate-handle
  "Evaluate JavaScript and return a JSHandle for the result."
  [^Page page ^String expression]
  (.evaluateHandle page expression))

;; ---------------------------------------------------------------------------
;; Load state waiting
;; ---------------------------------------------------------------------------

(defn wait-for-load
  "Wait for a page load state.
   state: :load, :domcontentloaded, or :networkidle"
  [^Page page state]
  (let [ls (case state
             :load             LoadState/LOAD
             :domcontentloaded LoadState/DOMCONTENTLOADED
             :networkidle      LoadState/NETWORKIDLE)]
    (.waitForLoadState page ls)))

;; ---------------------------------------------------------------------------
;; URL waiting
;; ---------------------------------------------------------------------------

(defn wait-for-url
  "Wait for the page URL to match a glob pattern.
   Pattern uses Playwright glob syntax: ** matches path segments.
   Example: (wait-for-url page \"**/login\")"
  [^Page page ^String url-glob]
  (.waitForURL page url-glob))

(defn wait-for-url-containing
  "Wait until the page URL contains the given substring.
   More flexible than glob patterns for partial matching."
  ([^Page page ^String substring]
   (wait-for-url-containing page substring 30000))
  ([^Page page ^String substring timeout-ms]
   (let [pred (reify Predicate
                (test [_ url] (str/includes? (str url) substring)))]
     (.waitForURL page pred))))

;; ---------------------------------------------------------------------------
;; JavaScript condition waiting
;; ---------------------------------------------------------------------------

(defn wait-for-function
  "Wait for a JavaScript expression to return a truthy value.
   Expression should be a function body like \"() => document.title === 'Done'\".

   Example:
     (wait-for-function page \"() => !!window.htmx\")"
  ([^Page page ^String expression]
   (.waitForFunction page expression))
  ([^Page page ^String expression timeout-ms]
   (.waitForFunction page expression nil
     (doto (Page$WaitForFunctionOptions.)
       (.setTimeout (double timeout-ms))))))

(defn wait-for-timeout
  "Hard wait for the specified number of milliseconds.
   Use sparingly — prefer auto-waiting or condition-based waiting."
  [^Page page ^long ms]
  (.waitForTimeout page (double ms)))

;; ---------------------------------------------------------------------------
;; Clojure predicate waiting (not JS-based)
;; ---------------------------------------------------------------------------

(defn wait-for-condition
  "Poll a Clojure predicate function until it returns truthy.
   Useful for conditions that can't easily be expressed in JavaScript.
   Throws ExceptionInfo if timeout exceeded."
  ([pred-fn]
   (wait-for-condition pred-fn 30000))
  ([pred-fn timeout-ms]
   (let [start    (System/currentTimeMillis)
         deadline (+ start (long timeout-ms))]
     (loop []
       (if (pred-fn)
         true
         (if (> (System/currentTimeMillis) deadline)
           (throw (ex-info "wait-for-condition timed out"
                    {:timeout-ms timeout-ms}))
           (do (Thread/sleep 100)
               (recur))))))))

;; ---------------------------------------------------------------------------
;; Viewport
;; ---------------------------------------------------------------------------

(defn set-viewport
  "Set the page viewport size."
  [^Page page w h]
  (.setViewportSize page (int w) (int h)))

(defn viewport-size
  "Get the current viewport size as {:width :height}."
  [^Page page]
  (let [vs (.viewportSize page)]
    (when vs
      {:width  (.width vs)
       :height (.height vs)})))

;; ---------------------------------------------------------------------------
;; Locator creation — returns Playwright Locator instances
;; ---------------------------------------------------------------------------

(defn locator
  "Create a Locator from a CSS or Playwright selector string.
   The Locator is lazy — no DOM query until an action or assertion."
  ^Locator [^Page page ^String selector]
  (.locator page selector))

(defn get-by-role
  "Locate by ARIA role.
   role: :button, :checkbox, :heading, :link, :textbox, etc.
   opts: {:name \"text\"} to also match by accessible name."
  (^Locator [^Page page role]
   (let [aria-role (case role
                     :button   AriaRole/BUTTON
                     :checkbox AriaRole/CHECKBOX
                     :heading  AriaRole/HEADING
                     :link     AriaRole/LINK
                     :textbox  AriaRole/TEXTBOX
                     :radio    AriaRole/RADIO
                     :combobox AriaRole/COMBOBOX
                     :listbox  AriaRole/LISTBOX
                     :option   AriaRole/OPTION
                     :tab      AriaRole/TAB
                     :navigation AriaRole/NAVIGATION)]
     (.getByRole page aria-role)))
  (^Locator [^Page page role opts]
   (let [aria-role (case role
                     :button   AriaRole/BUTTON
                     :checkbox AriaRole/CHECKBOX
                     :heading  AriaRole/HEADING
                     :link     AriaRole/LINK
                     :textbox  AriaRole/TEXTBOX
                     :radio    AriaRole/RADIO
                     :combobox AriaRole/COMBOBOX
                     :listbox  AriaRole/LISTBOX
                     :option   AriaRole/OPTION
                     :tab      AriaRole/TAB
                     :navigation AriaRole/NAVIGATION)
         page-opts (doto (Page$GetByRoleOptions.)
                     (.setName ^String (:name opts)))]
     (.getByRole page aria-role page-opts))))

(defn get-by-text
  "Locate by text content. Matches substring by default.
   opts: {:exact true} for exact match."
  (^Locator [^Page page ^String text]
   (.getByText page text))
  (^Locator [^Page page ^String text opts]
   (if (:exact opts)
     (.getByText page text (doto (Page$GetByTextOptions.)
                             (.setExact true)))
     (.getByText page text))))

(defn get-by-test-id
  "Locate by data-testid attribute."
  ^Locator [^Page page ^String test-id]
  (.getByTestId page test-id))

(defn get-by-label
  "Locate by associated label text."
  ^Locator [^Page page ^String text]
  (.getByLabel page text))

(defn get-by-placeholder
  "Locate by placeholder text."
  ^Locator [^Page page ^String text]
  (.getByPlaceholder page text))

;; ---------------------------------------------------------------------------
;; Convenience: page-level text check
;; ---------------------------------------------------------------------------

(defn has-text?
  "Check if the page body contains the given text.
   Equivalent to Etaoin's `has-text?` — checks the full page content."
  [^Page page ^String text]
  (let [body-text (.textContent (.locator page "body"))]
    (and body-text (str/includes? body-text text))))
