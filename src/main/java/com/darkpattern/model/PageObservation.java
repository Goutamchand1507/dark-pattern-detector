package com.darkpattern.model;

import java.util.List;

/** All snapshots taken of one page (one step of the shopping flow) plus a screenshot. */
public record PageObservation(int step,
                              String url,
                              String title,
                              String screenshotBase64,
                              List<Snapshot> snapshots) {
}
