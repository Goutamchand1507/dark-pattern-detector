package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;
import com.darkpattern.util.TextUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Finds checkboxes that are already ticked when the page loads (before the user did anything).
 * Paid extras are HIGH, marketing consents are MEDIUM, everything else is LOW.
 */
public final class PreTickedDetector implements PageDetector {

    private static final Pattern CONSENT = Pattern.compile(
            "newsletter|marketing|promotion|partner|share my|offers|updates|e-?mails?|sms|whatsapp",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern MONEY = Pattern.compile(
            "insur|protect|warrant|donat|charit|\\btip\\b|gratuity|premium|express|priority|member|trial|subscri|"
                    + "prime|\\bplan\\b|gift|wrap|add[- ]?on|extra|upgrade|[\u20B9$\u20AC\u00A3]|\\brs\\.?\\s?\\d",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern BENIGN = Pattern.compile(
            "remember me|keep me (signed|logged)|stay (signed|logged)", Pattern.CASE_INSENSITIVE);

    @Override
    public List<Finding> analyze(PageObservation page) {
        List<Finding> out = new ArrayList<>();
        if (page.snapshots().isEmpty()) return out;
        Snapshot s = page.snapshots().get(0); // state at load = nothing clicked yet
        Set<String> seen = new HashSet<>();

        for (Snapshot.CheckboxInfo c : s.checkboxes()) {
            if (!c.checked() || !c.visible()) continue;
            String label = TextUtil.shorten(c.label(), 110);
            if (label.isEmpty() || BENIGN.matcher(label).find() || !seen.add(label)) continue;

            Severity sev;
            String msg;
            if (CONSENT.matcher(label).find()) {
                sev = Severity.MEDIUM;
                msg = "A marketing / data-sharing consent is already ticked for you.";
            } else if (MONEY.matcher(label).find()) {
                sev = Severity.HIGH;
                msg = "A paid or commitment add-on is already ticked for you.";
            } else {
                sev = Severity.LOW;
                msg = "A checkbox is pre-ticked. Check that you really want it.";
            }
            out.add(new Finding(sev, Category.PRESELECTED, page.step(), page.url(), msg,
                    "Checkbox label: \"" + label + "\" (ticked when the page loaded)"));
        }
        return out;
    }
}
