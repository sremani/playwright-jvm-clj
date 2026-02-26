(ns playwright.media
  "Tracing, video recording, and screenshots — Playwright's differentiators.

   Video recording is configured at context creation time (via :video-dir in core opts).
   Tracing is started/stopped on a BrowserContext.
   Screenshots are taken on a Page or Locator."
  (:import [com.microsoft.playwright BrowserContext Page Tracing
            Tracing$StartOptions Tracing$StopOptions
            Page$ScreenshotOptions Page$PdfOptions]
           [java.nio.file Paths Path]))

(set! *warn-on-reflection* true)

;; ---------------------------------------------------------------------------
;; Tracing (on BrowserContext)
;; ---------------------------------------------------------------------------

(defn start-tracing
  "Start recording a trace on the browser context.
   opts: {:screenshots true  ;; capture screenshots during tracing
          :snapshots true    ;; capture DOM snapshots
          :sources true      ;; include source files
          :name \"trace-name\"}

   View traces with: npx playwright show-trace trace.zip"
  ([^BrowserContext context]
   (start-tracing context {}))
  ([^BrowserContext context opts]
   (let [trace-opts (Tracing$StartOptions.)]
     (when (contains? opts :screenshots)
       (.setScreenshots trace-opts (boolean (:screenshots opts))))
     (when (contains? opts :snapshots)
       (.setSnapshots trace-opts (boolean (:snapshots opts))))
     (when (contains? opts :sources)
       (.setSources trace-opts (boolean (:sources opts))))
     (when-let [n (:name opts)]
       (.setName trace-opts ^String n))
     (.start (.tracing context) trace-opts))))

(defn stop-tracing
  "Stop tracing and save the trace to the given file path.
   path: string path to save (e.g. \"target/traces/trace.zip\")"
  [^BrowserContext context ^String path]
  (.stop (.tracing context)
    (doto (Tracing$StopOptions.)
      (.setPath (Paths/get path (into-array String []))))))

;; ---------------------------------------------------------------------------
;; Video (configured on context creation via :video-dir)
;; ---------------------------------------------------------------------------

(defn video-path
  "Get the path to the video file for this page.
   The video file is finalized when the context is closed.
   Returns a java.nio.file.Path."
  ^Path [^Page page]
  (when-let [video (.video page)]
    (.path video)))

(defn save-video
  "Save (copy) the video to a destination path.
   The video must be finalized first (close the context)."
  [^Page page ^String dest-path]
  (when-let [video (.video page)]
    (.saveAs video (Paths/get dest-path (into-array String [])))))

;; ---------------------------------------------------------------------------
;; Page screenshots
;; ---------------------------------------------------------------------------

(defn screenshot
  "Take a screenshot of the page. Returns a byte array (PNG).
   opts: {:full-page true   ;; capture the full scrollable page
          :path \"file.png\"} ;; also save to file"
  (^bytes [^Page page]
   (.screenshot page))
  (^bytes [^Page page opts]
   (let [ss-opts (Page$ScreenshotOptions.)]
     (when (:full-page opts)
       (.setFullPage ss-opts true))
     (when-let [p (:path opts)]
       (.setPath ss-opts (Paths/get ^String p (into-array String []))))
     (.screenshot page ss-opts))))

;; ---------------------------------------------------------------------------
;; PDF (Chromium only)
;; ---------------------------------------------------------------------------

(defn pdf
  "Generate a PDF of the page (Chromium only). Returns a byte array.
   opts: {:path \"file.pdf\"}"
  (^bytes [^Page page]
   (.pdf page))
  (^bytes [^Page page opts]
   (let [pdf-opts (Page$PdfOptions.)]
     (when-let [p (:path opts)]
       (.setPath pdf-opts (Paths/get ^String p (into-array String []))))
     (.pdf page pdf-opts))))
