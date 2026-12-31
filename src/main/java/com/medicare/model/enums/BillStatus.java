package com.medicare.model.enums;

/**
 * Settlement status for generated appointment invoices.
 */
public enum BillStatus {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    REFUNDED("Refunded");

    private final String displayName;

    BillStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
