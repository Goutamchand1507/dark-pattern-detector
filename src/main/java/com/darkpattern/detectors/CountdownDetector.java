package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;
import com.darkpattern.util.TextUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds fake countdown timers.
 *
 * Idea: a REAL deadline keeps counting down even if you reload the page.
 * A FAKE one restarts (or never moves). We read the timer after load, again a few
 * seconds later, and again after each reload, and compare with what a real clock would show.
 */
public final class CountdownDetector implements PageDetector {

    /** Seconds of difference we accept before calling it a reset (page load jitter). */
    private static final long TOLERANCE = 3;

    @Override
    public List<Finding> analyze(PageObservation page) {
        List<Finding> out = new ArrayList<>();
        List<Snapshot> snaps = page.snapshots();
        if (snaps.size() < 2) return out;

        Snapshot first = snaps.get(0);
        Snapshot second = snaps.get(1);
        List<TextUtil.Timer> t0 = TextUtil.parseTimers(first.bodyText());
        List<TextUtil.Timer> t1 = TextUtil.parseTimers(second.bodyText());
        int n = Math.min(t0.size(), t1.size());
        long gap = (second.takenAtMillis() - first.takenAtMillis()) / 1000;

        for (int i = 0; i < n; i++) {
            long v0 = t0.get(i).seconds();
            long v1 = t1.get(i).seconds();
            String line = TextUtil.shorten(t0.get(i).line(), 90);

            if (v1 == v0 && gap >= 2) {
                out.add(new Finding(Severity.MEDIUM, Category.COUNTDOWN, page.step(), page.url(),
                        "A timer on this page is frozen: it showed " + TextUtil.formatDuration(v0)
                                + " and the same value " + gap + " seconds later.",
                        "Page text: \"" + line + "\""));
                continue;
            }
            if (v1 > v0) continue; // counting up, not a countdown

            int resets = 0;
            int reloads = 0;
            String evidence = null;
            for (int k = 2; k < snaps.size(); k++) {
                List<TextUtil.Timer> tk = TextUtil.parseTimers(snaps.get(k).bodyText());
                if (tk.size() <= i) continue;
                reloads++;
                long elapsed = (snaps.get(k).takenAtMillis() - first.takenAtMillis()) / 1000;
                long expected = Math.max(0, v0 - elapsed);
                long actual = tk.get(i).seconds();
                if (actual > expected + TOLERANCE && actual > v1 + 2) {
                    resets++;
                    if (evidence == null) {
                        evidence = "Timer showed " + TextUtil.formatDuration(v0) + " at the start and "
                                + TextUtil.formatDuration(v1) + " after " + gap + "s. After a reload "
                                + elapsed + "s from the start it showed " + TextUtil.formatDuration(actual)
                                + " (a real countdown would show about " + TextUtil.formatDuration(expected) + ").";
                    }
                }
            }
            if (resets > 0) {
                out.add(new Finding(Severity.HIGH, Category.COUNTDOWN, page.step(), page.url(),
                        "The countdown restarts when the page is reloaded (" + resets + " of " + reloads
                                + " reloads). A genuine deadline does not reset.",
                        evidence));
            }
        }
        return out;
    }
}
