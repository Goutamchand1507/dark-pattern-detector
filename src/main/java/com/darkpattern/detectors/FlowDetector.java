package com.darkpattern.detectors;

import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;

import java.util.List;

/** A detector that compares SEVERAL pages of the same shopping flow (product, cart, checkout). */
public interface FlowDetector {
    List<Finding> analyze(List<PageObservation> flow);
}
