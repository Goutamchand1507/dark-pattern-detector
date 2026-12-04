package com.darkpattern.report;

import com.darkpattern.model.Finding;
import com.darkpattern.model.ScanResult;
import com.darkpattern.model.Severity;

import java.nio.file.Path;

/** Prints a short summary in the terminal. */
public final class ConsoleReporter {

    private ConsoleReporter() { }

    public static void print(ScanResult r, Path reportFile) {
        String line = "=".repeat(64);
        System.out.println();
        System.out.println(line);
        System.out.println(" DARK PATTERN SCAN RESULT");
        System.out.println(line);
        System.out.println(" Pages scanned : " + r.pages().size());
        System.out.println(" Trust score   : " + r.score() + " / 100   (" + r.grade() + ")");
        System.out.println(" Findings      : " + r.findings().size()
                + "   [High " + r.count(Severity.HIGH)
                + " | Medium " + r.count(Severity.MEDIUM)
                + " | Low " + r.count(Severity.LOW) + "]");
        System.out.println(line);

        int lastStep = -1;
        for (Finding f : r.findings()) {
            if (f.step() != lastStep) {
                lastStep = f.step();
                System.out.println("\n Step " + f.step() + " - " + f.url());
            }
            System.out.printf("   [%-6s] %-30s %s%n", f.severity().label().toUpperCase(),
                    f.category().title(), f.message());
        }
        if (r.findings().isEmpty()) {
            System.out.println("\n No dark patterns detected.");
        }
        System.out.println();
        System.out.println(" Full report with screenshots: " + reportFile.toAbsolutePath());
        System.out.println(line);
    }
}
