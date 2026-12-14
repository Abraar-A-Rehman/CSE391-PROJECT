package com.clientapp.entity;

/**
 * The stages a case moves through, in order. Progress is derived from the stage, so the
 * client portal and the staff screens always show the same percentage.
 */
public enum CaseStatus {
    OPEN("Open"),
    IN_PROGRESS("In progress"),
    AWAITING_CLIENT("Awaiting client"),
    COMPLETED("Completed");

    private final String label;

    CaseStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 25, 50, 75 or 100. */
    public int progressPercent() {
        return (ordinal() + 1) * 100 / values().length;
    }
}
