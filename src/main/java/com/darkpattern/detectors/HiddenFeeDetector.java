package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.util.TextUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Finds drip pricing: fees that were not shown on earlier steps and the price growth from the
 * first page to the final total. Needs at least two pages (for example product, cart, checkout).
 */
public final class HiddenFeeDetector implements FlowDetector {

    private static final Pattern FEE_WORD = Pattern.compile(
            "\\b(?:fees?|charges?|handling|convenience|platform|service|packing|surcharge|processing|surge|delivery|shipping|tax(?:es)?|gst|vat|cess)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STRONG_FEE = Pattern.compile(
            "\\b(?:fees?|handling|convenience|platform|packing|surcharge|processing|surge|service)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NOT_A_FEE = Pattern.compile(
            "discount|save|saving|coupon|off\\b|cashback|total|payable|mrp|was\\b|refund",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TOTAL_LINE = Pattern.compile(
            "total|payable|amount due|you pay|to pay", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOT_TOTAL = Pattern.compile("sub-?total|item total", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOT_PRICE = Pattern.compile(
            "mrp|\\bwas\\b|original|save|\\boff\\b|discount|emi|/\\s?month|per month", Pattern.CASE_INSENSITIVE);

    private record FeeLine(String line, String key, double amount) { }

    @Override
    public List<Finding> analyze(List<PageObservation> flow) {
        List<Finding> out = new ArrayList<>();
        if (flow.size() < 2) return out;

        Set<String> alreadySeen = new HashSet<>();
        for (FeeLine f : feeLines(flow.get(0))) alreadySeen.add(f.key());

        for (int i = 1; i < flow.size(); i++) {
            PageObservation page = flow.get(i);
            List<FeeLine> fees = feeLines(page);
            for (FeeLine f : fees) {
                if (alreadySeen.contains(f.key())) continue;
                Severity sev = STRONG_FEE.matcher(f.line()).find() ? Severity.HIGH : Severity.MEDIUM;
                out.add(new Finding(sev, Category.HIDDEN_FEES, page.step(), page.url(),
                        "An extra charge appears for the first time at step " + page.step() + " of " + flow.size()
                                + ". It was not shown on the earlier page(s).",
                        "Line: \"" + TextUtil.shorten(f.line(), 90) + "\""));
            }
            for (FeeLine f : fees) alreadySeen.add(f.key());
        }

        Double advertised = advertisedPrice(flow.get(0));
        PageObservation last = flow.get(flow.size() - 1);
        Double fin = finalTotal(last);
        if (advertised != null && fin != null && advertised > 0 && fin > advertised) {
            double growth = (fin - advertised) / advertised;
            if (growth > 0.03) {
                Severity sev = growth > 0.10 ? Severity.HIGH : Severity.MEDIUM;
                out.add(new Finding(sev, Category.HIDDEN_FEES, last.step(), last.url(),
                        String.format(Locale.ROOT, "The price grew by %.1f%% between the first page and the final total.",
                                growth * 100),
                        String.format(Locale.ROOT, "First page price: %.2f  ->  final total: %.2f  (+%.2f)",
                                advertised, fin, fin - advertised)));
            }
        }
        return out;
    }

    private List<FeeLine> feeLines(PageObservation page) {
        List<FeeLine> out = new ArrayList<>();
        if (page.snapshots().isEmpty()) return out;
        for (String line : page.snapshots().get(0).bodyText().split("\\R")) {
            if (!FEE_WORD.matcher(line).find() || NOT_A_FEE.matcher(line).find()) continue;
            List<Double> amounts = TextUtil.amounts(line);
            if (amounts.isEmpty() || amounts.get(0) <= 0) continue;
            String key = TextUtil.labelKey(line);
            if (!key.isEmpty()) out.add(new FeeLine(line.trim(), key, amounts.get(0)));
        }
        return out;
    }

    private Double advertisedPrice(PageObservation page) {
        if (page.snapshots().isEmpty()) return null;
        String[] lines = page.snapshots().get(0).bodyText().split("\\R");
        for (String line : lines) { // first choice: a line that says "price"
            if (line.toLowerCase().contains("price") && !NOT_PRICE.matcher(line).find()) {
                List<Double> a = TextUtil.amounts(line);
                if (!a.isEmpty()) return a.get(0);
            }
        }
        for (String line : lines) { // fallback: first money amount on the page
            if (NOT_PRICE.matcher(line).find()) continue;
            List<Double> a = TextUtil.amounts(line);
            if (!a.isEmpty()) return a.get(0);
        }
        return null;
    }

    private Double finalTotal(PageObservation page) {
        if (page.snapshots().isEmpty()) return null;
        Double result = null;
        for (String line : page.snapshots().get(0).bodyText().split("\\R")) {
            if (TOTAL_LINE.matcher(line).find() && !NOT_TOTAL.matcher(line).find()) {
                List<Double> a = TextUtil.amounts(line);
                if (!a.isEmpty()) result = a.get(a.size() - 1);
            }
        }
        return result;
    }
}
