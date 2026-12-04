package com.darkpattern.detectors;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Severity;
import com.darkpattern.model.Snapshot;
import com.darkpattern.util.TextUtil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Finds decline buttons/links written to make the user feel guilty. */
public final class ConfirmshamingDetector implements PageDetector {

    private static final List<Pattern> SHAMING = List.of(
            Pattern.compile("\\b(no|nope)\\b[, ]+(thanks?)?.{0,25}\\b(i (don't|do not) (want|like|care|need)|i hate|i prefer|i'd rather|i'm not|i am not)"),
            Pattern.compile("\\bi (don't|do not) (want|like|care about) (to )?(save|saving|discount|deal|money|offer|miss|be smart|get)"),
            Pattern.compile("\\bi('d| would)? rather (pay|miss|not save|stay|lose)"),
            Pattern.compile("\\b(no|nope)\\b,? i('ll| will)? (like|prefer|enjoy|love) (paying|full price|losing|missing|wasting)"),
            Pattern.compile("\\bi('m| am) (fine|ok|okay|happy) (with )?(paying|missing|losing|wasting)"));

    @Override
    public List<Finding> analyze(PageObservation page) {
        List<Finding> out = new ArrayList<>();
        Set<String> candidates = new LinkedHashSet<>();
        for (Snapshot s : page.snapshots()) {
            candidates.addAll(s.actionTexts());
        }
        Set<String> flagged = new LinkedHashSet<>();
        for (String raw : candidates) {
            String norm = TextUtil.normalize(raw).replaceAll("\\s+", " ");
            for (Pattern p : SHAMING) {
                if (p.matcher(norm).find() && flagged.add(norm)) {
                    out.add(new Finding(Severity.MEDIUM, Category.CONFIRMSHAMING, page.step(), page.url(),
                            "A decline option is worded to make you feel bad for saying no.",
                            "Button/link text: \"" + TextUtil.shorten(raw, 100) + "\""));
                    break;
                }
            }
        }
        return out;
    }
}
