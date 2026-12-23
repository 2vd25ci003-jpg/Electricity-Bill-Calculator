package com.student.electricity.shared.models;

public enum BillStatus {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    CANCELLED("Cancelled");

    private final String displayName;

    BillStatus(String displayName) { this.displayName = displayName; }
    public String getDisplayName() { return displayName; }

    public static BillStatus fromString(String value) {
        if (value == null) return UNPAID;
        for (BillStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim()) || s.displayName.equalsIgnoreCase(value.trim())) return s;
        }
        return UNPAID;
    }

    @Override
    public String toString() { return displayName; }
}
