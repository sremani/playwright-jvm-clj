(ns playwright.input
  "Keyboard and mouse input — thin wrappers for low-level input control.
   For most interactions, prefer Locator actions (click, fill, press) which
   auto-wait for elements. Use these for global keyboard/mouse operations."
  (:import [com.microsoft.playwright Page Keyboard Mouse]))

(set! *warn-on-reflection* true)

;; ---------------------------------------------------------------------------
;; Keyboard
;; ---------------------------------------------------------------------------

(defn key-press
  "Press a keyboard key (keydown + keyup).
   key: key name like \"Enter\", \"Escape\", \"Tab\", or combo like \"Control+a\"."
  [^Page page ^String key]
  (.press (.keyboard page) key))

(defn key-type
  "Type text character by character with keydown/keypress/keyup events.
   Useful for triggering per-character event handlers."
  [^Page page ^String text]
  (.type (.keyboard page) text))

(defn key-down
  "Press and hold a key (keydown only)."
  [^Page page ^String key]
  (.down (.keyboard page) key))

(defn key-up
  "Release a key (keyup only)."
  [^Page page ^String key]
  (.up (.keyboard page) key))

(defn key-insert-text
  "Insert text directly (dispatches only input event, no keydown/keypress/keyup).
   Fastest method for inserting text, but doesn't trigger key events."
  [^Page page ^String text]
  (.insertText (.keyboard page) text))

;; ---------------------------------------------------------------------------
;; Mouse
;; ---------------------------------------------------------------------------

(defn mouse-click
  "Click at absolute page coordinates."
  [^Page page x y]
  (.click (.mouse page) (double x) (double y)))

(defn mouse-dblclick
  "Double-click at absolute page coordinates."
  [^Page page x y]
  (.dblclick (.mouse page) (double x) (double y)))

(defn mouse-move
  "Move the mouse to absolute page coordinates."
  [^Page page x y]
  (.move (.mouse page) (double x) (double y)))

(defn mouse-down
  "Press and hold the mouse button at current position."
  [^Page page]
  (.down (.mouse page)))

(defn mouse-up
  "Release the mouse button at current position."
  [^Page page]
  (.up (.mouse page)))
