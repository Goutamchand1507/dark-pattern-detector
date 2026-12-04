package com.darkpattern;

import com.darkpattern.core.Analyzer;
import com.darkpattern.core.BrowserFactory;
import com.darkpattern.core.PageScanner;
import com.darkpattern.demo.DemoServer;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.ScanResult;
import com.darkpattern.report.ConsoleReporter;
import com.darkpattern.report.HtmlReportWriter;
import org.openqa.selenium.WebDriver;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Pop-up and Dark Pattern Detector - entry point.
 *
 *   java -jar target/dark-pattern-detector.jar            (interactive menu)
 *   java -jar target/dark-pattern-detector.jar --demo     (built-in manipulative shop)
 *   java -jar target/dark-pattern-detector.jar --help
 */
public final class Main {

    private static final class Options {
        String mode;                       // demo, demo-clean, url, flow, manual
        List<String> urls = new ArrayList<>();
        boolean headless = false;
        int wait = 5;
        String browser = "chrome";
        String out = "reports";
        boolean noOpen = false;
        Boolean reload = null;             // null = decide by mode
        boolean selfTest = false;
        boolean help = false;
    }

    public static void main(String[] args) {
        Options o;
        try {
            o = parse(args);
        } catch (IllegalArgumentException e) {
            System.out.println("Problem with the options: " + e.getMessage());
            System.out.println("Use --help to see how to run the tool.");
            System.exit(2);
            return;
        }

        if (o.help) { printHelp(); System.exit(0); }
        if (o.selfTest) { System.exit(SelfCheck.run() ? 0 : 1); }

        banner();
        java.util.Scanner in = new java.util.Scanner(System.in);
        if (o.mode == null) {
            askMode(o, in);
        }

        DemoServer server = null;
        WebDriver driver = null;
        int exit = 0;
        try {
            List<String> urls = new ArrayList<>(o.urls);
            if (o.mode.startsWith("demo")) {
                server = DemoServer.start();
                String shop = o.mode.equals("demo") ? "dark" : "clean";
                String base = server.baseUrl() + "/" + shop + "/";
                urls = List.of(base + "index.html", base + "cart.html", base + "checkout.html");
                System.out.println("Demo shop started at " + server.baseUrl() + "  (" + (shop.equals("dark")
                        ? "manipulative shop" : "honest shop") + ")");
            }

            System.out.println("Starting " + o.browser + (o.headless ? " (headless)" : "") + "...");
            driver = BrowserFactory.create(o.browser, o.headless && !o.mode.equals("manual"));
            PageScanner scanner = new PageScanner(driver, o.wait);
            List<PageObservation> pages = new ArrayList<>();

            if (o.mode.equals("manual")) {
                runManual(o, driver, scanner, pages, in);
            } else {
                boolean reload = o.reload == null || o.reload;
                int step = 1;
                for (String url : urls) {
                    System.out.println("\n[Step " + step + " of " + urls.size() + "]");
                    pages.add(scanner.observe(step++, url, reload));
                }
            }

            if (pages.isEmpty()) {
                System.out.println("Nothing was scanned.");
            } else {
                System.out.println("\nAnalysing what was seen...");
                ScanResult result = Analyzer.analyze(pages);
                Path report = HtmlReportWriter.write(result, Paths.get(o.out));
                ConsoleReporter.print(result, report);
                openReport(report, o.noOpen);
            }
        } catch (Exception e) {
            exit = 1;
            System.out.println("\nSomething went wrong: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            System.out.println("Common fixes: install Google Chrome (or use --browser firefox / edge), "
                    + "check your internet connection (Selenium downloads the driver the first time), "
                    + "and make sure the URL starts with http:// or https://");
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception ignored) { /* already closed */ }
            }
            if (server != null) server.stop();
        }
        System.exit(exit);
    }

    // ------------------------------------------------------------------ manual mode

    private static void runManual(Options o, WebDriver driver, PageScanner scanner,
                                  List<PageObservation> pages, java.util.Scanner in) throws Exception {
        boolean reload = o.reload != null && o.reload;
        if (!o.urls.isEmpty()) {
            driver.get(o.urls.get(0));
        }
        System.out.println("\nMANUAL MODE: use the browser window that just opened.");
        System.out.println("Go to the page you want to check (log in, add a product to the cart, open checkout...).");
        System.out.println("Then come back here and press ENTER to capture the page. Type 'done' when finished.\n");
        int step = 1;
        while (true) {
            System.out.print("Step " + step + " > press ENTER to capture this page (or type done): ");
            String line = in.hasNextLine() ? in.nextLine().trim() : "done";
            if (line.equalsIgnoreCase("done") || line.equalsIgnoreCase("d")) break;
            pages.add(scanner.observe(step++, null, reload));
            System.out.println("  Captured. Now go to the NEXT step in the browser.\n");
        }
    }

    // ------------------------------------------------------------------ menu and options

    private static void askMode(Options o, java.util.Scanner in) {
        System.out.println("What do you want to do?");
        System.out.println("  1) Demo - manipulative shop (see the tool find dark patterns)   <- start here");
        System.out.println("  2) Demo - honest shop (see that it does not raise false alarms)");
        System.out.println("  3) Scan ONE page (enter a URL)");
        System.out.println("  4) Scan a shopping FLOW (several URLs: product, cart, checkout)");
        System.out.println("  5) Manual mode (you click through a real site, the tool captures each step)");
        System.out.print("Choose 1-5: ");
        String c = in.hasNextLine() ? in.nextLine().trim() : "1";
        switch (c) {
            case "2" -> o.mode = "demo-clean";
            case "3" -> {
                o.mode = "url";
                System.out.print("Enter the page URL: ");
                o.urls.add(fixUrl(in.nextLine().trim()));
            }
            case "4" -> {
                o.mode = "flow";
                System.out.print("Enter the URLs in order, separated by commas: ");
                for (String u : in.nextLine().split(",")) {
                    if (!u.isBlank()) o.urls.add(fixUrl(u.trim()));
                }
            }
            case "5" -> {
                o.mode = "manual";
                System.out.print("Starting URL (or press ENTER to start with a blank page): ");
                String u = in.nextLine().trim();
                if (!u.isEmpty()) o.urls.add(fixUrl(u));
            }
            default -> o.mode = "demo";
        }
        if (o.mode.equals("url") || o.mode.equals("flow")) {
            if (o.urls.isEmpty()) throw new IllegalArgumentException("no URL entered");
        }
    }

    private static Options parse(String[] a) {
        Options o = new Options();
        for (int i = 0; i < a.length; i++) {
            switch (a[i]) {
                case "--demo" -> o.mode = "demo";
                case "--demo-clean" -> o.mode = "demo-clean";
                case "--url" -> {
                    if (o.mode == null) o.mode = "url";
                    o.urls.add(fixUrl(need(a, ++i, "--url")));
                }
                case "--flow" -> {
                    o.mode = "flow";
                    for (String u : need(a, ++i, "--flow").split(",")) {
                        if (!u.isBlank()) o.urls.add(fixUrl(u.trim()));
                    }
                }
                case "--manual" -> o.mode = "manual";
                case "--headless" -> o.headless = true;
                case "--no-open" -> o.noOpen = true;
                case "--reload" -> o.reload = true;
                case "--no-reload" -> o.reload = false;
                case "--wait" -> o.wait = Math.max(2, Integer.parseInt(need(a, ++i, "--wait")));
                case "--browser" -> o.browser = need(a, ++i, "--browser");
                case "--out" -> o.out = need(a, ++i, "--out");
                case "--selftest" -> o.selfTest = true;
                case "--help", "-h" -> o.help = true;
                default -> throw new IllegalArgumentException("unknown option " + a[i]);
            }
        }
        if (o.mode != null && (o.mode.equals("url") || o.mode.equals("flow")) && o.urls.isEmpty()) {
            throw new IllegalArgumentException("please give at least one URL");
        }
        return o;
    }

    private static String need(String[] a, int i, String flag) {
        if (i >= a.length) throw new IllegalArgumentException(flag + " needs a value");
        return a[i];
    }

    private static String fixUrl(String u) {
        if (u.startsWith("http://") || u.startsWith("https://") || u.startsWith("file:")) return u;
        return "https://" + u;
    }

    private static void openReport(Path report, boolean noOpen) {
        if (noOpen || GraphicsEnvironment.isHeadless()) return;
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(report.toUri());
            }
        } catch (Exception e) {
            System.out.println("(Could not open the report automatically. Open the file above in your browser.)");
        }
    }

    private static void banner() {
        System.out.println("""
                ================================================================
                  POP-UP AND DARK PATTERN DETECTOR   (Selenium + Java)
                  Finds fake timers, fake scarcity, hidden fees, pre-ticked
                  add-ons, guilt-trip buttons and intrusive pop-ups.
                ================================================================
                """);
    }

    private static void printHelp() {
        System.out.println("""
                Pop-up and Dark Pattern Detector

                USAGE
                  java -jar target/dark-pattern-detector.jar [options]
                  (no options = interactive menu)

                MODES
                  --demo                  Scan the built-in MANIPULATIVE demo shop
                  --demo-clean            Scan the built-in HONEST demo shop
                  --url <page>            Scan one page
                  --flow <u1,u2,u3>       Scan a flow in order (product, cart, checkout)
                  --manual                You click through a site; ENTER captures each step
                                          (add --url <start> to open a starting page)

                OPTIONS
                  --browser <name>        chrome (default), firefox or edge
                  --headless              Run without showing the browser window
                  --wait <seconds>        How long to watch each page (default 5, minimum 2)
                  --reload / --no-reload  Force or skip the reload checks
                  --out <folder>          Where reports are saved (default: reports)
                  --no-open               Do not open the report automatically
                  --selftest              Test the detection logic without a browser
                  --help                  Show this help

                EXAMPLES
                  java -jar target/dark-pattern-detector.jar --demo
                  java -jar target/dark-pattern-detector.jar --url https://example.com --headless
                  java -jar target/dark-pattern-detector.jar --flow https://shop.test/p,https://shop.test/cart
                  java -jar target/dark-pattern-detector.jar --manual --url https://shop.test
                """);
    }

    private Main() { }
}
