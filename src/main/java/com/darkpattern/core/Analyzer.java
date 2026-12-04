package com.darkpattern.core;

import com.darkpattern.detectors.ConfirmshamingDetector;
import com.darkpattern.detectors.CountdownDetector;
import com.darkpattern.detectors.FlowDetector;
import com.darkpattern.detectors.HiddenFeeDetector;
import com.darkpattern.detectors.PageDetector;
import com.darkpattern.detectors.PopupDetector;
import com.darkpattern.detectors.PreTickedDetector;
import com.darkpattern.detectors.ScarcityDetector;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.ScanResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Runs every detector on the observed pages and builds the final result. Needs no browser. */
public final class Analyzer {

    private static final List<PageDetector> PAGE_DETECTORS = List.of(
            new CountdownDetector(),
            new ScarcityDetector(),
            new PreTickedDetector(),
            new ConfirmshamingDetector(),
            new PopupDetector());

    private static final List<FlowDetector> FLOW_DETECTORS = List.of(new HiddenFeeDetector());

    private Analyzer() { }

    public static List<Finding> findings(List<PageObservation> pages) {
        List<Finding> all = new ArrayList<>();
        for (PageObservation page : pages) {
            for (PageDetector d : PAGE_DETECTORS) {
                all.addAll(d.analyze(page));
            }
        }
        for (FlowDetector d : FLOW_DETECTORS) {
            all.addAll(d.analyze(pages));
        }
        all.sort(Comparator.comparingInt(Finding::step).thenComparing(Finding::severity));
        return all;
    }

    public static ScanResult analyze(List<PageObservation> pages) {
        return ScanResult.of(pages, findings(pages));
    }
}
