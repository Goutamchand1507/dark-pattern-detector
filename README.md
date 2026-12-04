# DarkGuard – Dark Pattern Detector



**A Selenium + Java consumer-protection tool with a Python-powered web dashboard that detects deceptive website interface patterns.**



DarkGuard behaves like a careful online shopper. It opens shopping pages, waits, reloads, inspects interface elements, and follows checkout flows to identify manipulative design techniques that can influence purchasing decisions.



> **Project pitch:** Search engines index website content. DarkGuard interacts with websites like a shopper. It checks whether countdown timers restart, whether stock numbers behave suspiciously, whether paid add-ons are preselected, and whether extra fees appear during checkout.



---



## 1. Project Overview



DarkGuard combines a Java-based detection engine with a Python web dashboard.



The application allows users to:

- Scan individual website URLs.

- Inspect multi-page shopping and checkout flows.

- Detect seven categories of dark patterns.

- Generate HTML reports with evidence and screenshots.

- View scan history through a web dashboard.

- Compare clean and manipulative demonstration websites.

- View trust scores and detected findings.



## 2. Dark Patterns Detected



| # | Dark pattern | Detection approach | Severity |

|---|---|---|---|

| 1 | Fake countdown timers | Compares timer values before and after waiting and page reloads | High / Medium |

| 2 | Fake scarcity | Checks stock and viewer counters across observations | High / Medium / Low |

| 3 | Fake social proof | Detects suspiciously static or changing viewer counters | Medium / Low |

| 4 | Pre-ticked add-ons | Inspects checkboxes already selected when a page loads | High / Medium / Low |

| 5 | Hidden fees / drip pricing | Compares product prices and checkout totals across a user flow | High |

| 6 | Confirmshaming | Identifies guilt-based wording in buttons and links | Medium |

| 7 | Intrusive pop-ups | Detects overlays and checks for missing or very small close controls | High / Medium |



The application produces an HTML report containing a trust score, findings, evidence, and screenshots.



## 3. Application Architecture



DarkGuard has three main components:



### Java detection engine

- Java 17+

- Selenium WebDriver 4

- Maven

- Browser automation and page inspection

- Seven dark-pattern detection categories

- Trust-score calculation

- HTML report generation



### Python backend

- Python standard library

- HTTP server using `ThreadingHTTPServer`

- SQLite database

- Background scan execution

- Java JAR integration

- Scan history and report delivery



### Web frontend

- HTML5

- CSS3

- JavaScript

- Dashboard statistics

- URL and user-flow scanning

- Clean Demo and Dark Demo

- Scan history and report links



### Architecture flow



```text

&#x20;                USER

&#x20;                  |

&#x20;                  v

&#x20;         DARKGUARD WEB DASHBOARD

&#x20;            HTML / CSS / JS

&#x20;                  |

&#x20;                  v

&#x20;          PYTHON BACKEND

&#x20;            HTTP Server

&#x20;                  |

&#x20;         +--------+--------+

&#x20;         |                 |

&#x20;         v                 v

&#x20;     SQLite DB         Java JAR

&#x20;     Scan History          |

&#x20;                           v

&#x20;                    SELENIUM ENGINE

&#x20;                           |

&#x20;                           v

&#x20;                  Chrome / Firefox / Edge

&#x20;                           |

&#x20;                           v

&#x20;                   WEBSITE INSPECTION

&#x20;                           |

&#x20;                           v

&#x20;                  DARK PATTERN ANALYZER

&#x20;                           |

&#x20;                           v

&#x20;                    TRUST SCORE

&#x20;                           |

&#x20;                           v

&#x20;                     HTML REPORT

&#x20;                           |

&#x20;                           v

&#x20;                   DASHBOARD HISTORY

```



## 4. Requirements



| Requirement | Version / Details |

|---|---|

| Java JDK | 17 or newer |

| Apache Maven | 3.8 or newer |

| Python | Installed and available as `python` |

| Browser | Google Chrome, Firefox, or Microsoft Edge |

| Internet | Required for accessing external websites and initial dependency/browser-driver downloads |



Selenium Manager handles browser-driver management in supported Selenium configurations. A separate manual ChromeDriver installation is generally unnecessary.



## 5. Installation and Setup



### Step 1 – Clone the repository



```bash

git clone https://github.com/YOUR-USERNAME/darkguard.git

cd darkguard

```



Replace `YOUR-USERNAME` with the GitHub account username and `darkguard` with the repository name.



### Step 2 – Build the Java engine



```bash

mvn clean package -DskipTests

```



This generates:



```text

target/dark-pattern-detector.jar

```



### Step 3 – Run the Java self-test



```bash

java -jar target/dark-pattern-detector.jar --selftest

```



Expected result:



```text

Result: 14 passed, 0 failed.

```



### Step 4 – Start the web dashboard



From the project root, run:



```bash

python darkguard-app/backend/server.py

```



Expected startup information:



```text

DarkGuard backend starting...

Java engine found: True

API: http://127.0.0.1:8765

```



### Step 5 – Open the dashboard



Open the following address in your browser:



```text

http://127.0.0.1:8765/

```



Keep the backend terminal running while using the dashboard.



## 6. Dashboard Features



### Dashboard overview



The dashboard displays:

- Total scans

- Completed scans

- Patterns detected

- Average trust score



### Website URL scanning



Enter an individual website URL to start an analysis.



### User-flow scanning



Enter multiple URLs in sequence, such as:



```text

https://shop.example/product

https://shop.example/cart

https://shop.example/checkout

```



This allows DarkGuard to compare information across shopping and checkout pages.



### Demonstration scans



Two built-in demonstrations are available:



| Demo | Purpose |

|---|---|

| Clean Demo | Demonstrates an honest shopping experience |

| Dark Demo | Demonstrates multiple manipulative interface patterns |



### Scan history



The dashboard displays:

- Scan ID

- Scan type

- Date

- Status

- Trust score

- Grade

- HTML report link



Completed reports can be opened directly from the dashboard.



## 7. Java Scanner Usage



The Java scanner can also be used independently of the web dashboard.



### Interactive menu



Windows:



```bash

run.bat

```



Linux / macOS:



```bash

./run.sh

```



### Available scan modes



| Command | Description |

|---|---|

| `--demo` | Scans the built-in manipulative demonstration shop |

| `--demo-clean` | Scans the built-in honest demonstration shop |

| `--url <page>` | Scans an individual website page |

| `--flow <u1,u2,u3>` | Scans multiple pages in sequence |

| `--manual` | Allows the user to navigate a website manually |



### Available options



| Option | Description |

|---|---|

| `--browser chrome\\|firefox\\|edge` | Selects the browser |

| `--headless` | Runs without displaying the browser window |

| `--wait <sec>` | Sets the observation period |

| `--reload` | Enables page reload checks |

| `--no-reload` | Disables reload checks |

| `--out <folder>` | Selects the report output directory |

| `--no-open` | Prevents automatic report opening |

| `--selftest` | Runs browser-free detection tests |

| `--help` | Displays command-line help |



### Examples



```bash

java -jar target/dark-pattern-detector.jar --demo



java -jar target/dark-pattern-detector.jar --demo-clean



java -jar target/dark-pattern-detector.jar --url https://example.com --headless



java -jar target/dark-pattern-detector.jar --flow https://shop.example/product,https://shop.example/cart,https://shop.example/checkout



java -jar target/dark-pattern-detector.jar --manual --url https://shop.example

```



### Manual scanning



Manual mode is useful for websites requiring login or a shopping-cart session.



1\. Start the scanner in manual mode.

2\. Open the product page in the browser.

3\. Press ENTER in the terminal to capture the page.

4\. Navigate to the cart and press ENTER again.

5\. Navigate to checkout and capture the final page.

6\. Type `done` to generate the report.



Reloading is disabled by default in manual mode to reduce the risk of resubmitting checkout forms.



## 8. Understanding the Trust Score



DarkGuard generates a score from 0 to 100.



| Score | Grade |

|---|---|

| 85–100 | Looks honest |

| 60–84 | Some concerns |

| 35–59 | Manipulative |

| Below 35 | Highly manipulative |



Findings are assigned severity levels:

- High

- Medium

- Low



Each finding contributes a penalty to the trust-score calculation.



A high score indicates fewer suspicious patterns were detected. It does not prove that a website is completely trustworthy.



## 9. Built-in Demonstration Websites



DarkGuard includes two local demonstration shops.



| Demo | Behaviour |

|---|---|

| Manipulative shop (`/dark`) | Contains restarting countdowns, suspicious scarcity messages, preselected add-ons, intrusive pop-ups, confirmshaming and checkout fees |

| Honest shop (`/clean`) | Contains a fixed-deadline timer, no preselected add-ons and a clear total price |



The demonstration pages are included in:



```text

src/main/resources/demo/

```



Typical demonstration results:

- Manipulative shop: approximately 5/100.

- Honest shop: 100/100.



Actual results depend on the detector implementation and should be verified by running the demonstrations.



## 10. Backend API



The Python backend provides local HTTP endpoints.



| Method | Endpoint | Purpose |

|---|---|---|

| GET | `/api/health` | Checks backend, database and Java engine status |

| GET | `/api/history` | Retrieves recent scan history |

| GET | `/api/scan/{id}` | Retrieves an individual scan's status and results |

| POST | `/api/scan` | Starts a new scan |

| GET | `/reports/{id}` | Opens a generated HTML report |



The scan endpoint accepts JSON containing the scan mode and target.



Example:



```json

{

&#x20; "mode": "url",

&#x20; "target": "https://example.com"

}

```



Supported scan modes include `url`, `flow`, `clean`, and `demo`.



The backend validates scan modes and URL schemes and executes scans in background threads.



## 11. Data Storage



DarkGuard uses SQLite to store scan information.



Database location:



```text

darkguard-app/data/darkguard.db

```



The backend stores scan details such as:

- Scan ID

- Scan mode

- Status

- Trust score

- Grade

- Findings

- Report location

- Creation and completion timestamps

- Error information when applicable



Generated dashboard reports are stored under:



```text

darkguard-app/reports/

```



Standalone Java scanner reports are stored under:



```text

reports/

```



The database and generated reports are local runtime data. They are intentionally excluded from GitHub.



## 12. Project Structure



```text

dark-pattern-detector/

|

|-- darkguard-app/

|   |

|   |-- backend/

|   |   `-- server.py

|   |

|   |-- frontend/

|   |   |-- index.html

|   |   `-- assets/

|   |       |-- style.css

|   |       `-- app.js

|   |

|   |-- data/              Runtime SQLite database

|   `-- reports/           Generated dashboard reports

|

|-- src/

|   `-- main/

|       |-- java/com/darkpattern/

|       |   |-- Main.java

|       |   |-- SelfCheck.java

|       |   |-- core/

|       |   |-- detectors/

|       |   |-- model/

|       |   |-- report/

|       |   |-- demo/

|       |   `-- util/

|       |

|       `-- resources/demo/

|

|-- pom.xml

|-- README.md

|-- .gitignore

|-- run.bat

|-- run.sh

|-- run-demo.bat

`-- run-demo.sh

```



Generated files such as the Maven `target/` directory, SQLite database, reports, and local backups are excluded from version control.



## 13. Testing



DarkGuard includes browser-free self-tests for the detection logic.



Run:



```bash

java -jar target/dark-pattern-detector.jar --selftest

```



The test suite covers:

- Restarting countdowns

- Honest countdowns

- Frozen timers

- Static scarcity

- Increasing stock counts

- Pre-ticked paid add-ons

- Pre-ticked consent

- Unticked checkboxes

- Confirmshaming

- Pop-up detection

- Tiny close buttons

- Hidden convenience fees

- Price growth

- Honest shopping behaviour



**Verified development result:** 14 tests passed and 0 failed.



## 14. Troubleshooting



| Problem | Possible solution |

|---|---|

| `mvn` is not recognized | Install Apache Maven and configure its `bin` directory in PATH |

| Java version error | Install JDK 17 or newer and check `java -version` |

| Java engine not found | Build the project using `mvn clean package -DskipTests` |

| Dashboard does not start | Check Python installation and whether port 8765 is already occupied |

| Dashboard cannot connect | Confirm the Python backend is running |

| Browser does not launch | Update the browser and check Selenium Manager's driver downloads |

| External site does not scan | Check network access, login requirements and automated-access restrictions |

| Report is unavailable | Check that the scan completed and its report file exists |



The dashboard requires the Java JAR to be built before it can execute scans.



## 15. Security and Responsible Use



- The dashboard server binds to `127.0.0.1`, making it a local development application.

- Scan only websites you are authorized to inspect.

- Do not automate real purchases or payment submissions.

- Avoid repeatedly scanning websites in a way that could disrupt their services.

- Treat automated findings as indicators that require human review.

- Do not interpret a trust score as legal proof or a guarantee of website safety.



DarkGuard is a prototype and is not presented as a production-secure public service.



## 16. Known Limitations



- Detection uses heuristics and may produce false positives or miss patterns.

- Some timers are rendered as images or split across multiple elements and may not be detected.

- Some websites require authentication, cookies, location or JavaScript interactions.

- Reloading checkout pages can affect shopping sessions.

- Fee detection relies on recognized English-language keywords.

- A static stock message may be legitimate; suspicious static counters are not automatically proof of deception.

- A scan examines the pages and interactions it actually visits, not an entire website.



## 17. Future Improvements



Possible extensions include:

1\. Additional dark-pattern detectors.

2\. PDF report export.

3\. Trust-score comparison across multiple shopping websites.

4\. Scheduled website monitoring.

5\. Multi-language detection.

6\. Browser extension integration.

7\. More advanced analytics and dashboard visualizations.



## 18. Viva Preparation



**Q: What problem does DarkGuard solve?**



It helps identify deceptive website design patterns that may pressure consumers into purchasing products or accepting unwanted options.



**Q: Why use Selenium?**



Selenium allows the application to interact with websites through a real browser, observe JavaScript-driven behaviour and capture screenshots.



**Q: Why use both Java and Python?**



Java handles browser automation and detection. Python provides the dashboard backend, scan orchestration and SQLite history.



**Q: Why use SQLite?**



SQLite provides lightweight local storage without requiring a separate database server.



**Q: How does DarkGuard detect fake countdowns?**



It compares timer values across observation periods and page reloads to identify suspicious resets or frozen timers.



**Q: How do you test the detection logic?**



The built-in `--selftest` command runs 14 browser-free tests covering suspicious and honest behaviour.



**Q: Does a high trust score guarantee a website is safe?**



No. It only indicates that fewer suspicious patterns were detected by the implemented checks.



---



## Author



**Goutam Chand Honnamude**



Project: DarkGuard – Dark Pattern Detector



Technology: Java, Selenium, Maven, Python, SQLite, HTML, CSS and JavaScript.




