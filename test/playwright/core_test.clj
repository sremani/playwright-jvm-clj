(ns playwright.core-test
  "Smoke tests for the playwright-jvm-clj wrapper.
   Runs headless Chromium to validate lifecycle, navigation, locators,
   JavaScript execution, input, and screenshots."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [playwright.core :as pw]
            [playwright.page :as page]
            [playwright.locator :as loc]
            [playwright.input :as input]
            [playwright.media :as media]
            [playwright.network :as net]))

;; ---------------------------------------------------------------------------
;; Shared Playwright + Browser instance (once per test run)
;; ---------------------------------------------------------------------------

(def ^:dynamic *pw* nil)
(def ^:dynamic *browser* nil)

(defn with-playwright [f]
  (let [pw (pw/create)
        browser (pw/launch pw :chromium {:headless true})]
    (try
      (binding [*pw* pw *browser* browser]
        (f))
      (finally
        (pw/close! browser)
        (pw/close! pw)))))

(use-fixtures :once with-playwright)

;; ---------------------------------------------------------------------------
;; Lifecycle
;; ---------------------------------------------------------------------------

(deftest create-and-launch-test
  (testing "Playwright instance and browser are created"
    (is (some? *pw*))
    (is (some? *browser*))))

(deftest new-context-and-page-test
  (testing "new-context and new-page create valid resources"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (is (some? ctx))
        (is (some? pg))
        (finally
          (pw/close! ctx))))))

(deftest with-setup-macro-test
  (testing "with-setup macro creates and tears down a page via dynamic vars"
    (let [title-captured (atom nil)]
      (pw/with-setup {:browser :chromium :launch {:headless true}}
        (page/navigate pw/*page* "data:text/html,<title>SetupTest</title><h1>Hello</h1>")
        (reset! title-captured (page/title pw/*page*)))
      (is (= "SetupTest" @title-captured)))))

;; ---------------------------------------------------------------------------
;; Page navigation and properties
;; ---------------------------------------------------------------------------

(deftest navigate-and-title-test
  (testing "navigate loads a page and title returns the document title"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<title>Test Page</title><body>hello</body>")
        (is (= "Test Page" (page/title pg)))
        (is (clojure.string/includes? (page/url pg) "data:text/html"))
        (finally
          (pw/close! ctx))))))

(deftest content-test
  (testing "content returns the full HTML of the page"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<title>T</title><body><p>Content</p></body>")
        (let [html (page/content pg)]
          (is (clojure.string/includes? html "<p>Content</p>")))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; Locators
;; ---------------------------------------------------------------------------

(deftest locator-text-content-test
  (testing "locator finds element and text-content returns its text"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<h1>Greeting</h1><p class='msg'>Hello World</p>")
        (let [h1 (page/locator pg "h1")
              msg (page/locator pg ".msg")]
          (is (= "Greeting" (loc/text-content h1)))
          (is (= "Hello World" (loc/text-content msg))))
        (finally
          (pw/close! ctx))))))

(deftest locator-visibility-test
  (testing "visible? and hidden? reflect element state"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<div id='vis'>Visible</div><div id='hid' style='display:none'>Hidden</div>")
        (is (loc/visible? (page/locator pg "#vis")))
        (is (loc/hidden? (page/locator pg "#hid")))
        (finally
          (pw/close! ctx))))))

(deftest locator-count-test
  (testing "count-matches returns number of matching elements"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<ul><li>A</li><li>B</li><li>C</li></ul>")
        (is (= 3 (loc/count-matches (page/locator pg "li"))))
        (finally
          (pw/close! ctx))))))

(deftest locator-get-attribute-test
  (testing "get-attribute returns element attribute value"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<a href='/test' id='link'>Link</a>")
        (is (= "/test" (loc/get-attribute (page/locator pg "#link") "href")))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; JavaScript execution
;; ---------------------------------------------------------------------------

(deftest evaluate-test
  (testing "evaluate executes JavaScript and returns the result"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<title>JS</title>")
        (is (= 42 (page/evaluate pg "2 + 40")))
        (is (= "hello" (page/evaluate pg "'hel' + 'lo'")))
        (finally
          (pw/close! ctx))))))

(deftest has-text-test
  (testing "has-text? checks if page contains text"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<body>Unique Content Here</body>")
        (is (page/has-text? pg "Unique Content"))
        (is (not (page/has-text? pg "Nonexistent Text")))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; Form interaction
;; ---------------------------------------------------------------------------

(deftest fill-and-click-test
  (testing "fill types into input and click submits"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<input id='name' type='text'><button onclick=\"document.title=document.getElementById('name').value\">Go</button>")
        (loc/fill (page/locator pg "#name") "TestValue")
        (is (= "TestValue" (loc/input-value (page/locator pg "#name"))))
        (loc/click (page/locator pg "button"))
        (page/wait-for-function pg "() => document.title === 'TestValue'" 5000)
        (is (= "TestValue" (page/title pg)))
        (finally
          (pw/close! ctx))))))

(deftest keyboard-input-test
  (testing "key-type sends keyboard input to focused element"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<input id='field' type='text' autofocus>")
        (loc/click (page/locator pg "#field"))
        (input/key-type pg "typed text")
        (is (= "typed text" (loc/input-value (page/locator pg "#field"))))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; Screenshots
;; ---------------------------------------------------------------------------

(deftest screenshot-returns-bytes-test
  (testing "screenshot returns a non-empty byte array"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<h1>Screenshot Test</h1>")
        (let [bytes (media/screenshot pg)]
          (is (bytes? bytes))
          (is (pos? (alength ^bytes bytes))))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; Locator composition
;; ---------------------------------------------------------------------------

(deftest sub-locator-test
  (testing "sub-locator narrows search within parent"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<div id='parent'><span class='child'>Inner</span></div><span class='child'>Outer</span>")
        (let [parent (page/locator pg "#parent")
              inner  (loc/sub-locator parent ".child")]
          (is (= 1 (loc/count-matches inner)))
          (is (= "Inner" (loc/text-content inner))))
        (finally
          (pw/close! ctx))))))

(deftest loc-all-test
  (testing "loc-all returns all matching locators"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<ul><li>A</li><li>B</li><li>C</li></ul>")
        (let [items (loc/loc-all (page/locator pg "li"))]
          (is (= 3 (count items)))
          (is (= "A" (loc/text-content (first items))))
          (is (= "C" (loc/text-content (last items)))))
        (finally
          (pw/close! ctx))))))

;; ---------------------------------------------------------------------------
;; Network (basic - using page.evaluate to check response)
;; ---------------------------------------------------------------------------

(deftest page-viewport-test
  (testing "set-viewport and viewport-size round-trip"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/set-viewport pg 800 600)
        (let [{:keys [width height]} (page/viewport-size pg)]
          (is (= 800 width))
          (is (= 600 height)))
        (finally
          (pw/close! ctx))))))

(deftest wait-for-load-test
  (testing "wait-for-load completes for data URI pages"
    (let [ctx (pw/new-context *browser*)
          pg  (pw/new-page ctx)]
      (try
        (page/navigate pg "data:text/html,<p>Loaded</p>")
        (page/wait-for-load pg :load)
        (is (= "Loaded" (loc/text-content (page/locator pg "p"))))
        (finally
          (pw/close! ctx))))))
