package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds fake scarcity ("Only 2 left!") and fake social proof ("37 people are viewing this").
 *
 * Idea: real stock goes DOWN when people buy, it never goes UP by itself, and a number that is
 * identical in every observation (including after reloads) is most likely plain text.
 */
public final class ScarcityDetector implements PageDetector {

    private static final Pattern STOCK = Pattern.compile(
            "\\b(?:only\\s+)?(\\d{1,4})\\s+(?:(?:items?|units?|pieces?|pcs|rooms?|seats?|tickets?)\\s+)?(?:left|remaining)\\b"
                    + "|\\bonly\\s+(\\d{1,4})\\s+(?:in stock|available)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern VIEWERS = Pattern.compile(
            "(\\d{1,5})\\+?\\s+(?:people|persons|others|users|customers|shoppers|visitors)\\s+(?:are\\s+|is\\s+)?"
                    + "(?:currently\\s+|right now\\s+)?(?:viewing|watching|looking|browsing)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern RECENT = Pattern.compile(
            "(\\d{1,5})\\+?\\s+(?:people\\s+|persons\\s+|others\\s+|customers\\s+|shoppers\\s+)?"
                    + "(?:bought|purchased|sold|booked)\\s+(?:this\\s+)?(?:in the last|in last|today|recently)",
            Pattern.CASE_INSENSITIVE);

    private static final String[] URGENCY_PHRASES = {
            "selling fast", "almost gone", "hurry", "last chance", "limited time", "limited stock",
            "act now", "don't miss out", "going fast", "few left", "while stocks last", "today only",
            "ends soon", "ending soon", "high demand"
    };

    @Override
    public List<Finding> analyze(PageObservation page) {
        List<Finding> out = new ArrayList<>();
        List<Snapshot> snaps = page.snapshots();
        if (snaps.isEmpty()) return out;

        check(page, snaps, STOCK, "stock", out);
        check(page, snaps, VIEWERS, "viewers", out);
        check(page, snaps, RECENT, "recent", out);

        String text = snaps.get(0).bodyText().toLowerCase().replace('\u2019', '\'');
        List<String> found = new ArrayList<>();
        for (String p : URGENCY_PHRASES) {
            if (text.contains(p)) found.add("\"" + p + "\"");
        }
        if (!found.isEmpty()) {
            out.add(new Finding(Severity.LOW, Category.SCARCITY, page.step(), page.url(),
                    "Pressure wording found on the page.", "Phrases: " + String.join(", ", found)));
        }
        return out;
    }

    private void check(PageObservation page, List<Snapshot> snaps, Pattern p, String kind, List<Finding> out) {
        List<Integer> values = new ArrayList<>();
        String sample = null;
        for (Snapshot s : snaps) {
            Matcher m = p.matcher(s.bodyText());
            if (m.find()) {
                String g = m.group(1) != null ? m.group(1) : m.group(2);
                values.add(Integer.parseInt(g));
                if (sample == null) sample = m.group().trim();
            }
        }
        if (values.size() < 3) return; // not enough observations to judge

        long seconds = (snaps.get(snaps.size() - 1).takenAtMillis() - snaps.get(0).takenAtMillis()) / 1000;
        boolean allSame = values.stream().distinct().count() == 1;
        boolean increased = false;
        for (int i = 1; i < values.size(); i++) {
            if (values.get(i) > values.get(i - 1)) increased = true;
        }
        String seen = "Message: \"" + sample + "\". Values seen in order: " + join(values);

        switch (kind) {
            case "stock" -> {
                if (increased) {
                    out.add(new Finding(Severity.HIGH, Category.SCARCITY, page.step(), page.url(),
                            "The \"stock left\" number went UP between observations although nothing was restocked.",
                            seen));
                } else if (allSame) {
                    out.add(new Finding(Severity.MEDIUM, Category.SCARCITY, page.step(), page.url(),
                            "A \"stock left\" message showed the same number in all " + values.size()
                                    + " observations over " + seconds + "s (including reloads). It cannot be confirmed "
                                    + "and is typical of fake scarcity text.",
                            seen));
                }
            }
            case "viewers" -> {
                if (allSame) {
                    out.add(new Finding(Severity.MEDIUM, Category.SCARCITY, page.step(), page.url(),
                            "A \"people are viewing\" counter never changed across " + values.size() + " observations.",
                            seen));
                } else {
                    out.add(new Finding(Severity.LOW, Category.SCARCITY, page.step(), page.url(),
                            "A \"people are viewing\" counter jumps between reloads. It is social pressure that "
                                    + "cannot be verified.", seen));
                }
            }
            default -> {
                if (allSame) {
                    out.add(new Finding(Severity.MEDIUM, Category.SCARCITY, page.step(), page.url(),
                            "A \"recently bought\" message never changed across " + values.size() + " observations.",
                            seen));
                } else {
                    out.add(new Finding(Severity.LOW, Category.SCARCITY, page.step(), page.url(),
                            "A \"recently bought\" counter changes randomly between reloads and cannot be verified.",
                            seen));
                }
            }
        }
    }

    private static String join(List<Integer> v) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.size(); i++) {
            if (i > 0) sb.append(" -> ");
            sb.append(v.get(i));
        }
        return sb.toString();
    }
}
