package com.student.electricity.models;

public enum BillStatus {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    CANCELLED("Cancelled");

    private final String displayName;

    BillStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static BillStatus fromString(String value) {
        if (value == null) return UNPAID;
        for (BillStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim()) || status.displayName.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return UNPAID;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
