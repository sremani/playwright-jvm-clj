(defproject com.github.sremani/playwright-jvm-clj "0.1.0"
  :description "Idiomatic Clojure wrapper for Playwright Java browser automation"
  :url "https://github.com/sremani/playwright-jvm-clj"
  :license {:name "MIT" :url "https://opensource.org/licenses/MIT"}
  :dependencies [[org.clojure/clojure "1.12.4"]
                 [com.microsoft.playwright/playwright "1.49.0"]]
  :deploy-repositories [["github" {:url "https://maven.pkg.github.com/sremani/playwright-jvm-clj"
                                   :username :env/GITHUB_ACTOR
                                   :password :env/GITHUB_TOKEN
                                   :sign-releases false}]]
  :global-vars {*warn-on-reflection* true}
  :profiles {:dev {:global-vars {*warn-on-reflection* true}}})
