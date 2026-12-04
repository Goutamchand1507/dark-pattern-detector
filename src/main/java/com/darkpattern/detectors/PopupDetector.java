package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;
import com.darkpattern.util.TextUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Finds pop-ups/overlays that interrupt the page, and checks how easy they are to close. */
public final class PopupDetector implements PageDetector {

    /** A close button smaller than this (both width and height, in pixels) is "hard to see". */
    private static final int TINY_CLOSE_PX = 16;

    @Override
    public List<Finding> analyze(PageObservation page) {
        List<Finding> out = new ArrayList<>();
        // key = start of the pop-up text, value = how many snapshots contained it
        Map<String, Integer> appearances = new LinkedHashMap<>();
        Map<String, Snapshot.PopupInfo> sample = new LinkedHashMap<>();

        for (Snapshot s : page.snapshots()) {
            for (Snapshot.PopupInfo p : s.popups()) {
                String key = TextUtil.shorten(p.text(), 60);
                appearances.merge(key, 1, Integer::sum);
                sample.putIfAbsent(key, p);
            }
        }

        for (Map.Entry<String, Snapshot.PopupInfo> e : sample.entrySet()) {
            Snapshot.PopupInfo p = e.getValue();
            int times = appearances.get(e.getKey());
            String again = times >= 3 ? " It shows up again after every reload." : "";
            String text = "Pop-up text: \"" + TextUtil.shorten(p.text(), 100) + "\"";

            out.add(new Finding(Severity.MEDIUM, Category.POPUP, page.step(), page.url(),
                    "A pop-up covers the page without you asking for it." + again, text));

            if (!p.hasCloseControl()) {
                out.add(new Finding(Severity.HIGH, Category.POPUP, page.step(), page.url(),
                        "The pop-up has no visible close button, so you are pushed into its offer.", text));
            } else if (p.closeWidth() < TINY_CLOSE_PX && p.closeHeight() < TINY_CLOSE_PX) {
                out.add(new Finding(Severity.MEDIUM, Category.POPUP, page.step(), page.url(),
                        "The pop-up's close button is tiny (" + p.closeWidth() + "x" + p.closeHeight()
                                + " px) and easy to miss.", text));
            }
        }
        return out;
    }
}
