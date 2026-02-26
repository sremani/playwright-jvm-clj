# playwright-jvm-clj

Idiomatic Clojure wrapper for [Playwright Java](https://playwright.dev/java/) browser automation.

Provides functional, composable APIs for browser lifecycle, page navigation, element interaction, assertions, screenshots, tracing, and network inspection &mdash; with full type hints and zero reflection warnings.

## Installation

### GitHub Packages (Maven)

Add the repository and dependency to your `project.clj`:

```clojure
:repositories [["github-playwright" {:url "https://maven.pkg.github.com/sremani/playwright-jvm-clj"
                                      :username :env/GITHUB_ACTOR
                                      :password :env/GITHUB_TOKEN}]]

:dependencies [[com.github.sremani/playwright-jvm-clj "0.1.0"]]
```

Then install Playwright browsers:

```bash
npx playwright install chromium
# or: mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"
```

## Namespaces

| Namespace | Purpose |
|-----------|---------|
| `playwright.core` | Lifecycle: create Playwright, launch browser, new context/page, close. Dynamic vars + `with-*` macros |
| `playwright.page` | Navigation, properties, JavaScript execution, waiting, locator creation |
| `playwright.locator` | Element actions (click, fill, type), text retrieval, state checking, composition |
| `playwright.input` | Keyboard and mouse input |
| `playwright.media` | Tracing, video recording, screenshots, PDF generation |
| `playwright.network` | HTTP response inspection (status, headers, body) |

## Quick Start

```clojure
(require '[playwright.core :as pw]
         '[playwright.page :as page]
         '[playwright.locator :as loc])

;; Full lifecycle with convenience macro
(pw/with-setup [page {:browser :chromium :headless true}]
  (page/navigate page "https://example.com")
  (println "Title:" (page/title page))
  (let [heading (page/locator page "h1")]
    (println "Heading:" (loc/text-content heading))))
```

### Explicit lifecycle (more control)

```clojure
(let [pw      (pw/create)
      browser (pw/launch pw :chromium {:headless true})
      context (pw/new-context browser)
      page    (pw/new-page context)]
  (try
    (page/navigate page "https://example.com")
    (println (page/title page))
    (finally
      (pw/close! context)
      (pw/close! browser)
      (pw/close! pw))))
```

### Form interaction

```clojure
(pw/with-setup [page {:browser :chromium}]
  (page/navigate page "https://example.com/login")
  (let [username (page/get-by-label page "Username")
        password (page/get-by-label page "Password")
        submit   (page/get-by-role page :button {:name "Sign in"})]
    (loc/fill username "admin")
    (loc/fill password "secret")
    (loc/click submit)
    (page/wait-for-url-containing page "/dashboard")))
```

### Screenshots and tracing

```clojure
(require '[playwright.media :as media])

(pw/with-setup [page {:browser :chromium}]
  (page/navigate page "https://example.com")
  ;; Full-page screenshot
  (media/screenshot page {:path "screenshot.png" :full-page true})
  ;; PDF (Chromium only)
  (media/pdf page {:path "page.pdf"}))
```

## API Design

- **First-arg convention**: All functions take the resource (`page`, `locator`, `browser`, etc.) as the first argument
- **Dynamic vars**: `*playwright*`, `*browser*`, `*context*`, `*page*` bound by `with-*` macros for REPL convenience
- **Clojure maps**: Options are Clojure maps, converted to Java builders internally
- **Type hints**: Full `^Page`, `^Locator`, `^Browser` hints throughout; `*warn-on-reflection*` enabled globally
- **No Clojure dependencies**: Only Playwright Java + Clojure core

## Development

```bash
# Install Playwright browsers
npx playwright install chromium

# Run tests
lein test

# Deploy to GitHub Packages (CI does this on tags)
lein deploy github
```

## License

MIT
