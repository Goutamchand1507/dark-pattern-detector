package com.darkpattern.model;

/** One detected problem, tied to the page (step) where it was seen. */
public record Finding(Severity severity,
                      Category category,
                      int step,
                      String url,
                      String message,
                      String evidence) {
}
