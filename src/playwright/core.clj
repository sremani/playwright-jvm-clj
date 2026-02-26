(ns playwright.core
  "Playwright Java lifecycle management: create, launch, context, page.
   Provides dynamic vars and with-* macros for clean resource management.

   Design:
   - All functions take the resource as the first arg (explicit, like Etaoin's driver)
   - Dynamic vars (*playwright*, *browser*, etc.) bound by with-* macros for convenience
   - Clojure maps converted to Java options internally — users never touch Java builders

   Zero Chengis dependencies — pure Playwright wrapper, extractable to Clojars."
  (:import [com.microsoft.playwright Playwright Browser BrowserType BrowserContext Page
            BrowserType$LaunchOptions Browser$NewContextOptions]
           [com.microsoft.playwright.options ColorScheme]
           [java.nio.file Paths]))

(set! *warn-on-reflection* true)

;; ---------------------------------------------------------------------------
;; Dynamic vars — bound by with-* macros
;; ---------------------------------------------------------------------------

(def ^:dynamic *playwright*
  "The current Playwright instance, bound by `with-playwright`."
  nil)

(def ^:dynamic *browser*
  "The current Browser instance, bound by `with-browser`."
  nil)

(def ^:dynamic *context*
  "The current BrowserContext, bound by `with-context`."
  nil)

(def ^:dynamic *page*
  "The current Page, bound by `with-page`."
  nil)

;; ---------------------------------------------------------------------------
;; Options converters (Clojure map -> Java options objects)
;; ---------------------------------------------------------------------------

(defn- ->launch-options
  "Convert a Clojure map to BrowserType$LaunchOptions.
   Supported keys:
     :headless          - boolean (default true)
     :slow-mo           - double, ms to slow down operations
     :channel           - string, browser channel (e.g. \"chrome\", \"msedge\")
     :chromium-sandbox   - boolean, enable Chromium sandbox
     :timeout           - double, ms launch timeout"
  ^BrowserType$LaunchOptions [opts]
  (let [lo (BrowserType$LaunchOptions.)]
    (when (contains? opts :headless)
      (.setHeadless lo (boolean (:headless opts))))
    (when-let [sm (:slow-mo opts)]
      (.setSlowMo lo (double sm)))
    (when-let [ch (:channel opts)]
      (.setChannel lo ^String ch))
    (when (contains? opts :chromium-sandbox)
      (.setChromiumSandbox lo (boolean (:chromium-sandbox opts))))
    (when-let [t (:timeout opts)]
      (.setTimeout lo (double t)))
    lo))

(defn- ->context-options
  "Convert a Clojure map to Browser$NewContextOptions.
   Supported keys:
     :viewport           - [width height] vector
     :video-dir          - string, directory for video recording
     :video-size         - [width height] vector for video dimensions
     :base-url           - string, base URL for relative navigation
     :color-scheme       - :dark, :light, or :no-preference
     :ignore-https-errors - boolean"
  ^Browser$NewContextOptions [opts]
  (let [co (Browser$NewContextOptions.)]
    (when-let [[w h] (:viewport opts)]
      (.setViewportSize co (int w) (int h)))
    (when-let [dir (:video-dir opts)]
      (.setRecordVideoDir co (Paths/get ^String dir (into-array String []))))
    (when-let [[w h] (:video-size opts)]
      (.setRecordVideoSize co (int w) (int h)))
    (when-let [url (:base-url opts)]
      (.setBaseURL co ^String url))
    (when-let [scheme (:color-scheme opts)]
      (.setColorScheme co (case scheme
                            :dark ColorScheme/DARK
                            :light ColorScheme/LIGHT
                            :no-preference ColorScheme/NO_PREFERENCE)))
    (when (contains? opts :ignore-https-errors)
      (.setIgnoreHTTPSErrors co (boolean (:ignore-https-errors opts))))
    co))

;; ---------------------------------------------------------------------------
;; Lifecycle functions
;; ---------------------------------------------------------------------------

(defn create
  "Create a new Playwright instance. Must be closed when done.
   Prefer using `with-playwright` macro for automatic cleanup."
  ^Playwright []
  (Playwright/create))

(defn launch
  "Launch a browser instance.
   browser-kw: :chromium, :firefox, or :webkit
   opts: launch options map (see ->launch-options for keys)"
  (^Browser [^Playwright pw browser-kw]
   (launch pw browser-kw {}))
  (^Browser [^Playwright pw browser-kw opts]
   (let [^BrowserType browser-type (case browser-kw
                                     :chromium (.chromium pw)
                                     :firefox (.firefox pw)
                                     :webkit (.webkit pw))]
     (if (seq opts)
       (.launch browser-type (->launch-options opts))
       (.launch browser-type)))))

(defn new-context
  "Create a new isolated browser context.
   opts: context options map (see ->context-options for keys)"
  (^BrowserContext [^Browser browser]
   (.newContext browser))
  (^BrowserContext [^Browser browser opts]
   (if (seq opts)
     (.newContext browser (->context-options opts))
     (.newContext browser))))

(defn new-page
  "Create a new page in the given browser context."
  ^Page [^BrowserContext context]
  (.newPage context))

(defn close!
  "Close a Playwright resource (Playwright, Browser, BrowserContext, or Page).
   Safe to call on nil — returns nil."
  [resource]
  (when resource
    (cond
      (instance? Playwright resource)     (.close ^Playwright resource)
      (instance? Browser resource)        (.close ^Browser resource)
      (instance? BrowserContext resource)  (.close ^BrowserContext resource)
      (instance? Page resource)           (.close ^Page resource)
      :else (throw (IllegalArgumentException.
                     (str "Cannot close unknown resource type: " (type resource)))))))

;; ---------------------------------------------------------------------------
;; Resource management macros
;; ---------------------------------------------------------------------------

(defmacro with-playwright
  "Create a Playwright instance, bind to sym and *playwright*, auto-close on exit."
  [sym & body]
  `(let [~sym (create)]
     (try
       (binding [*playwright* ~sym]
         ~@body)
       (finally
         (close! ~sym)))))

(defmacro with-browser
  "Launch a browser, bind to sym and *browser*, auto-close on exit."
  [sym pw browser-kw opts & body]
  `(let [~sym (launch ~pw ~browser-kw ~opts)]
     (try
       (binding [*browser* ~sym]
         ~@body)
       (finally
         (close! ~sym)))))

(defmacro with-context
  "Create a browser context, bind to sym and *context*, auto-close on exit."
  [sym browser opts & body]
  `(let [~sym (new-context ~browser ~opts)]
     (try
       (binding [*context* ~sym]
         ~@body)
       (finally
         (close! ~sym)))))

(defmacro with-page
  "Create a page, bind to sym and *page*, auto-close on exit."
  [sym context & body]
  `(let [~sym (new-page ~context)]
     (try
       (binding [*page* ~sym]
         ~@body)
       (finally
         (close! ~sym)))))

(defmacro with-setup
  "All-in-one setup: Playwright -> Browser -> Context -> Page.
   Binds *playwright*, *browser*, *context*, *page* and cleans up on exit.

   opts: {:browser  :chromium   ;; :chromium, :firefox, :webkit (default :chromium)
          :launch   {}          ;; launch options map
          :context  {}}         ;; context options map

   Example:
     (with-setup {:browser :chromium
                  :launch {:headless false :slow-mo 100}
                  :context {:viewport [1280 800] :video-dir \"target/videos/\"}}
       (page/navigate *page* \"http://localhost:8080\")
       (locator/click (page/locator *page* \"#login-btn\")))"
  [opts & body]
  `(let [opts# ~opts]
     (with-playwright pw#
       (with-browser browser# pw# (or (:browser opts#) :chromium) (or (:launch opts#) {})
         (with-context ctx# browser# (or (:context opts#) {})
           (with-page page# ctx#
             ~@body))))))
