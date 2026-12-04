package com.darkpattern;

import com.darkpattern.core.Analyzer;
import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Tests the detection logic WITHOUT opening a browser, using made-up page snapshots.
 * Run with: java -jar target/dark-pattern-detector.jar --selftest
 */
public final class SelfCheck {

    private static int passed = 0;
    private static int failed = 0;

    private SelfCheck() { }

    public static boolean run() {
        System.out.println("Running self-check (no browser needed)...\n");

        // 1. Countdown that restarts on reload
        expect("Countdown restarts on reload -> HIGH",
                Analyzer.findings(List.of(page(1, "Sale ends in 00:15:00", "Sale ends in 00:14:55",
                        "Sale ends in 00:15:00", "Sale ends in 00:15:00"))),
                Category.COUNTDOWN, Severity.HIGH, true);

        // 2. Honest countdown that keeps counting after reload
        expect("Honest countdown -> no finding",
                Analyzer.findings(List.of(page(1, "Sale ends in 00:15:00", "Sale ends in 00:14:55",
                        "Sale ends in 00:14:53", "Sale ends in 00:14:51"))),
                Category.COUNTDOWN, null, false);

        // 3. Frozen timer
        expect("Frozen timer -> MEDIUM",
                Analyzer.findings(List.of(page(1, "Offer ends 00:10:00", "Offer ends 00:10:00",
                        "Offer ends 00:10:00", "Offer ends 00:10:00"))),
                Category.COUNTDOWN, Severity.MEDIUM, true);

        // 4. Static "Only 2 left"
        expect("Static 'Only 2 left' -> MEDIUM",
                Analyzer.findings(List.of(page(1, "Only 2 left in stock", "Only 2 left in stock",
                        "Only 2 left in stock", "Only 2 left in stock"))),
                Category.SCARCITY, Severity.MEDIUM, true);

        // 5. Stock that goes up
        expect("Stock count increases -> HIGH",
                Analyzer.findings(List.of(page(1, "Only 2 left in stock", "Only 2 left in stock",
                        "Only 5 left in stock", "Only 7 left in stock"))),
                Category.SCARCITY, Severity.HIGH, true);

        // 6. Pre-ticked paid add-on, consent, and an unticked box
        List<Snapshot.CheckboxInfo> boxes = List.of(
                new Snapshot.CheckboxInfo("Add Product Protection Plan (Rs. 299)", true, true),
                new Snapshot.CheckboxInfo("Send me newsletters and offers", true, true),
                new Snapshot.CheckboxInfo("Add gift wrap (Rs. 49)", false, true));
        PageObservation boxPage = new PageObservation(1, "test://cart", "cart", null,
                List.of(snap("load", 0, "Cart", boxes, List.of(), List.of())));
        List<Finding> boxFindings = Analyzer.findings(List.of(boxPage));
        expect("Pre-ticked paid add-on -> HIGH", boxFindings, Category.PRESELECTED, Severity.HIGH, true);
        expect("Pre-ticked consent -> MEDIUM", boxFindings, Category.PRESELECTED, Severity.MEDIUM, true);
        check("Unticked box is NOT flagged",
                boxFindings.stream().filter(f -> f.category() == Category.PRESELECTED).count() == 2);

        // 7. Confirmshaming
        PageObservation shame = new PageObservation(1, "test://p", "p", null,
                List.of(snap("load", 0, "Hi", List.of(),
                        List.of("Get my discount", "No thanks, I don't like saving money"), List.of())));
        expect("Confirmshaming -> MEDIUM", Analyzer.findings(List.of(shame)),
                Category.CONFIRMSHAMING, Severity.MEDIUM, true);

        // 8. Pop-up with a tiny close button
        PageObservation popup = new PageObservation(1, "test://p", "p", null,
                List.of(snap("load", 0, "Hi", List.of(), List.of(),
                        List.of(new Snapshot.PopupInfo("Wait! Get 10% off", true, 10, 10)))));
        List<Finding> popupFindings = Analyzer.findings(List.of(popup));
        expect("Pop-up detected -> MEDIUM", popupFindings, Category.POPUP, Severity.MEDIUM, true);
        check("Tiny close button reported",
                popupFindings.stream().anyMatch(f -> f.message().contains("tiny")));

        // 9. Hidden fees across a flow
        PageObservation p1 = flowPage(1, "Wireless Headphones\nPrice: \u20B91,999\nMRP: \u20B93,499");
        PageObservation p2 = flowPage(2, "Cart\nSubtotal \u20B91,999\nShipping: calculated at checkout");
        PageObservation p3 = flowPage(3, "Item \u20B91,999\nConvenience fee \u20B949\nPlatform fee \u20B929\n"
                + "Delivery charge \u20B979\nTotal payable \u20B92,854");
        List<Finding> feeFindings = Analyzer.findings(List.of(p1, p2, p3));
        expect("Hidden convenience fee -> HIGH", feeFindings, Category.HIDDEN_FEES, Severity.HIGH, true);
        check("Price growth reported",
                feeFindings.stream().anyMatch(f -> f.message().contains("price grew")));

        // 10. Honest shop: everything clear
        PageObservation h1 = honest(1, "Headphones\nPrice: \u20B91,999 (all taxes included)\nIn stock");
        PageObservation h2 = honest(2, "Cart\nSubtotal \u20B91,999\nFree delivery");
        PageObservation h3 = honest(3, "Checkout\nItem \u20B91,999\nDelivery FREE\nTotal payable \u20B91,999");
        List<Finding> honestFindings = Analyzer.findings(List.of(h1, h2, h3));
        check("Honest shop -> zero findings (" + honestFindings.size() + " found)", honestFindings.isEmpty());

        System.out.println("\nResult: " + passed + " passed, " + failed + " failed.");
        return failed == 0;
    }

    // ---------- tiny test helpers ----------

    private static void expect(String name, List<Finding> findings, Category cat, Severity sev, boolean shouldExist) {
        boolean exists = findings.stream().anyMatch(f -> f.category() == cat && (sev == null || f.severity() == sev));
        if (sev == null) {
            exists = findings.stream().anyMatch(f -> f.category() == cat);
        }
        check(name, exists == shouldExist);
    }

    private static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("  [PASS] " + name); }
        else { failed++; System.out.println("  [FAIL] " + name); }
    }

    private static Snapshot snap(String phase, long t, String body, List<Snapshot.CheckboxInfo> boxes,
                                 List<String> actions, List<Snapshot.PopupInfo> popups) {
        return new Snapshot(phase, t, body, boxes, actions, popups);
    }

    /** A page observed 4 times: at 0s, 5s, 7s (after reload) and 9s (after reload). */
    private static PageObservation page(int step, String b0, String b1, String b2, String b3) {
        List<Snapshot> s = new ArrayList<>();
        s.add(snap("load", 0, b0, List.of(), List.of(), List.of()));
        s.add(snap("wait", 5000, b1, List.of(), List.of(), List.of()));
        s.add(snap("reload1", 7000, b2, List.of(), List.of(), List.of()));
        s.add(snap("reload2", 9000, b3, List.of(), List.of(), List.of()));
        return new PageObservation(step, "test://page" + step, "page", null, s);
    }

    private static PageObservation flowPage(int step, String body) {
        return new PageObservation(step, "test://step" + step, "step" + step, null,
                List.of(snap("load", 0, body, List.of(), List.of(), List.of())));
    }

    private static PageObservation honest(int step, String body) {
        return new PageObservation(step, "test://honest" + step, "honest", null,
                List.of(snap("load", 0, body,
                        List.of(new Snapshot.CheckboxInfo("Add gift wrap (Rs. 49)", false, true)),
                        List.of("Add to cart", "Continue"), List.of())));
    }
}
