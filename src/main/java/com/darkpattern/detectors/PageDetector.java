package com.darkpattern.detectors;

import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;

import java.util.List;

/** A detector that looks at ONE page (using its snapshots over time). */
public interface PageDetector {
    List<Finding> analyze(PageObservation page);
}
