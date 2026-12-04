package com.darkpattern.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small helpers for reading timers, prices and text out of page text. */
public final class TextUtil {

    private TextUtil() { }

    /** A countdown found in the page text (the line it was on, and its value in seconds). */
    public record Timer(String line, long seconds) { }

    // 00:14:59
    private static final Pattern HMS = Pattern.compile("(?<![\\d:])(\\d{1,2}):(\\d{2}):(\\d{2})(?![\\d:])");
    // 14:59 (only trusted when the line talks about time/offers, and it is not "10:30 AM")
    private static final Pattern MS = Pattern.compile(
            "(?<![\\d:])(\\d{1,2}):(\\d{2})(?![\\d:])(?!\\s?(?:am|pm|a\\.m|p\\.m))", Pattern.CASE_INSENSITIVE);
    // 2h 14m 59s  /  14m 59s
    private static final Pattern UNITS = Pattern.compile(
            "(?:(\\d+)\\s*h(?:ours?|rs?)?\\s*)?(\\d+)\\s*m(?:in(?:ute)?s?)?\\s*(\\d+)\\s*s(?:ec(?:ond)?s?)?\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIMER_CONTEXT = Pattern.compile(
            "end|left|remain|expire|offer|sale|deal|hurry|timer|countdown|limited|only|time",
            Pattern.CASE_INSENSITIVE);

    // Rs. 1,999  /  \u20B9499  /  $5.50  / INR 200
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:(?<![A-Za-z])(?:rs\\.?|inr|usd|eur|gbp)|[\u20B9$\u20AC\u00A3])\\s?(\\d[\\d,]*(?:\\.\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE);

    /** Finds countdown-like values, one per line, in the order they appear. */
    public static List<Timer> parseTimers(String text) {
        List<Timer> out = new ArrayList<>();
        if (text == null) return out;
        for (String line : text.split("\\R")) {
            Matcher mt = HMS.matcher(line);
            if (mt.find()) {
                long mm = Long.parseLong(mt.group(2));
                long ss = Long.parseLong(mt.group(3));
                if (mm < 60 && ss < 60) {
                    out.add(new Timer(line.trim(),
                            Long.parseLong(mt.group(1)) * 3600 + mm * 60 + ss));
                    continue;
                }
            }
            mt = UNITS.matcher(line);
            if (mt.find()) {
                long h = mt.group(1) == null ? 0 : Long.parseLong(mt.group(1));
                out.add(new Timer(line.trim(),
                        h * 3600 + Long.parseLong(mt.group(2)) * 60 + Long.parseLong(mt.group(3))));
                continue;
            }
            if (TIMER_CONTEXT.matcher(line).find()) {
                mt = MS.matcher(line);
                if (mt.find()) {
                    long ss = Long.parseLong(mt.group(2));
                    if (ss < 60) {
                        out.add(new Timer(line.trim(), Long.parseLong(mt.group(1)) * 60 + ss));
                    }
                }
            }
        }
        return out;
    }

    /** All money amounts in a line, e.g. "Total Rs. 2,854" gives [2854.0]. */
    public static List<Double> amounts(String line) {
        List<Double> out = new ArrayList<>();
        if (line == null) return out;
        Matcher m = AMOUNT.matcher(line);
        while (m.find()) {
            String num = m.group(1).replace(",", "");
            try {
                out.add(Double.parseDouble(num));
            } catch (NumberFormatException ignored) {
                // skip values that are not real numbers
            }
        }
        return out;
    }

    /** "Convenience fee \u20B949" becomes "convenience fee" so the same fee can be matched on different pages. */
    public static String labelKey(String line) {
        if (line == null) return "";
        String s = line.toLowerCase().replaceAll("[^a-z ]", " ");
        s = s.replaceAll("\\b(rs|inr|usd|eur|gbp)\\b", " ");
        return s.replaceAll("\\s+", " ").trim();
    }

    /** Turns curly apostrophes into straight ones and lowercases, for easy matching. */
    public static String normalize(String s) {
        if (s == null) return "";
        return s.replace('\u2019', '\'').replace('\u2018', '\'').toLowerCase().trim();
    }

    public static String shorten(String s, int max) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() <= max ? t : t.substring(0, max - 3) + "...";
    }

    /** 895 seconds becomes "00:14:55". */
    public static String formatDuration(long seconds) {
        long s = Math.max(0, seconds);
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
