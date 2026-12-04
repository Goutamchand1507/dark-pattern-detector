package com.darkpattern.model;

/** How serious a finding is. The penalty is used to compute the 0-100 trust score. */
public enum Severity {
    HIGH(15, "High"),
    MEDIUM(8, "Medium"),
    LOW(3, "Low");

    private final int penalty;
    private final String label;

    Severity(int penalty, String label) {
        this.penalty = penalty;
        this.label = label;
    }

    public int penalty() { return penalty; }
    public String label() { return label; }
}
