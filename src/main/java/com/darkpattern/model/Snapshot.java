package com.darkpattern.model;

import java.util.List;

/**
 * Everything the tool "saw" on a page at one moment in time.
 * The detectors compare several snapshots (after load, after waiting, after reloads)
 * to find things that behave suspiciously.
 */
public record Snapshot(String phase,
                       long takenAtMillis,
                       String bodyText,
                       List<CheckboxInfo> checkboxes,
                       List<String> actionTexts,
                       List<PopupInfo> popups) {

    /** A checkbox on the page, its label, and whether it was already ticked. */
    public record CheckboxInfo(String label, boolean checked, boolean visible) { }

    /** A pop-up / overlay, and what its close control looked like. */
    public record PopupInfo(String text, boolean hasCloseControl, int closeWidth, int closeHeight) { }
}
