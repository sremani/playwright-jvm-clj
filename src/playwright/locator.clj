(ns playwright.locator
  "Locator API: actions, text retrieval, state checking, waiting, composition.
   All Locator actions auto-wait for the element to be actionable (visible,
   enabled, stable) before executing — this is Playwright's killer feature.

   All functions take a Locator instance as the first arg."
  (:import [com.microsoft.playwright Locator
            Locator$WaitForOptions Locator$FilterOptions]
           [com.microsoft.playwright.options WaitForSelectorState]))

(set! *warn-on-reflection* true)

;; ---------------------------------------------------------------------------
;; Actions (all auto-wait for actionability)
;; ---------------------------------------------------------------------------

(defn click
  "Click the element. Auto-waits for element to be visible and stable."
  [^Locator loc]
  (.click loc))

(defn dblclick
  "Double-click the element."
  [^Locator loc]
  (.dblclick loc))

(defn fill
  "Clear the input and fill with the given value.
   Works on <input>, <textarea>, and [contenteditable] elements."
  [^Locator loc ^String value]
  (.fill loc value))

(defn type-text
  "Type text character by character (triggers keydown/keypress/keyup events).
   Unlike `fill`, this does NOT clear existing content first."
  [^Locator loc ^String text]
  (.type loc text))

(defn check
  "Check a checkbox or radio button."
  [^Locator loc]
  (.check loc))

(defn uncheck
  "Uncheck a checkbox."
  [^Locator loc]
  (.uncheck loc))

(defn select-option
  "Select an <option> by value string.
   For multiple values, pass a vector of strings."
  [^Locator loc value]
  (if (string? value)
    (.selectOption loc ^String value)
    (.selectOption loc ^"[Ljava.lang.String;" (into-array String value))))

(defn press
  "Press a keyboard key on the focused element.
   key: key name like \"Enter\", \"Tab\", \"ArrowDown\", or combo like \"Control+a\"."
  [^Locator loc ^String key]
  (.press loc key))

(defn hover
  "Hover over the element."
  [^Locator loc]
  (.hover loc))

(defn focus
  "Focus the element."
  [^Locator loc]
  (.focus loc))

(defn clear
  "Clear the input field."
  [^Locator loc]
  (.clear loc))

;; ---------------------------------------------------------------------------
;; Text retrieval
;; ---------------------------------------------------------------------------

(defn inner-html
  "Get the inner HTML of the element."
  ^String [^Locator loc]
  (.innerHTML loc))

(defn inner-text
  "Get the inner text of the element (rendered text, respects CSS)."
  ^String [^Locator loc]
  (.innerText loc))

(defn text-content
  "Get the text content of the element (raw text, ignores CSS)."
  [^Locator loc]
  (.textContent loc))

(defn input-value
  "Get the current value of an <input>, <textarea>, or <select>."
  ^String [^Locator loc]
  (.inputValue loc))

(defn get-attribute
  "Get the value of an attribute on the element."
  [^Locator loc ^String attr-name]
  (.getAttribute loc attr-name))

;; ---------------------------------------------------------------------------
;; State checking
;; ---------------------------------------------------------------------------

(defn visible?
  "Check if the element is visible. Does NOT auto-wait."
  [^Locator loc]
  (.isVisible loc))

(defn hidden?
  "Check if the element is hidden. Does NOT auto-wait."
  [^Locator loc]
  (.isHidden loc))

(defn enabled?
  "Check if the element is enabled. Does NOT auto-wait."
  [^Locator loc]
  (.isEnabled loc))

(defn disabled?
  "Check if the element is disabled. Does NOT auto-wait."
  [^Locator loc]
  (.isDisabled loc))

(defn checked?
  "Check if a checkbox/radio is checked. Does NOT auto-wait."
  [^Locator loc]
  (.isChecked loc))

(defn count-matches
  "Count the number of elements matching this locator."
  ^long [^Locator loc]
  (.count loc))

;; ---------------------------------------------------------------------------
;; Waiting
;; ---------------------------------------------------------------------------

(defn wait-for
  "Wait for the element to reach a specific state.
   state: :visible (default), :hidden, :attached, or :detached"
  ([^Locator loc]
   (.waitFor loc))
  ([^Locator loc state]
   (let [wfs (case state
               :visible  WaitForSelectorState/VISIBLE
               :hidden   WaitForSelectorState/HIDDEN
               :attached WaitForSelectorState/ATTACHED
               :detached WaitForSelectorState/DETACHED)]
     (.waitFor loc (doto (Locator$WaitForOptions.)
                     (.setState wfs))))))

;; ---------------------------------------------------------------------------
;; Composition — building complex locators from simple ones
;; ---------------------------------------------------------------------------

(defn sub-locator
  "Create a child Locator scoped to the parent Locator.
   Equivalent to `parent.locator(selector)`."
  ^Locator [^Locator parent ^String selector]
  (.locator parent selector))

(defn filter-loc
  "Filter a Locator by additional criteria.
   opts: {:has-text \"...\"} to filter by text content
         {:has locator} to filter by containing another locator"
  ^Locator [^Locator loc opts]
  (let [filter-opts (Locator$FilterOptions.)]
    (when-let [text (:has-text opts)]
      (.setHasText filter-opts ^String text))
    (when-let [child-loc (:has opts)]
      (.setHas filter-opts ^Locator child-loc))
    (.filter loc filter-opts)))

(defn loc-first
  "Get the first matching element."
  ^Locator [^Locator loc]
  (.first loc))

(defn loc-last
  "Get the last matching element."
  ^Locator [^Locator loc]
  (.last loc))

(defn loc-nth
  "Get the nth matching element (0-indexed)."
  ^Locator [^Locator loc ^long n]
  (.nth loc (int n)))

(defn loc-all
  "Return all matching elements as a sequence of Locators.
   Unlike other Locator methods, this immediately resolves the DOM."
  [^Locator loc]
  (seq (.all loc)))

;; ---------------------------------------------------------------------------
;; Element screenshot
;; ---------------------------------------------------------------------------

(defn screenshot-element
  "Take a screenshot of this specific element. Returns a byte array (PNG)."
  ^bytes [^Locator loc]
  (.screenshot loc))
