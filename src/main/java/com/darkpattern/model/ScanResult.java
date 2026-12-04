package com.darkpattern.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Final outcome of a scan: pages seen, findings, and the trust score. */
public record ScanResult(List<PageObservation> pages,
                         List<Finding> findings,
                         int score,
                         String grade,
                         String generatedAt) {

    public static ScanResult of(List<PageObservation> pages, List<Finding> findings) {
        int penalty = 0;
        for (Finding f : findings) {
            penalty += f.severity().penalty();
        }
        // Smooth curve: 0 penalty = 100, grows worse but never goes below 0.
        int score = (int) Math.round(100.0 * Math.exp(-penalty / 70.0));
        String grade;
        if (score >= 85) grade = "Looks honest";
        else if (score >= 60) grade = "Some concerns";
        else if (score >= 35) grade = "Manipulative";
        else grade = "Highly manipulative";
        String when = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss"));
        return new ScanResult(pages, findings, score, grade, when);
    }

    public long count(Severity s) {
        return findings.stream().filter(f -> f.severity() == s).count();
    }
}
