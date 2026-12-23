package com.student.electricity.models;

public enum PaymentMethod {
    CASH("Cash"),
    UPI("UPI"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    BANK_TRANSFER("Bank Transfer");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static PaymentMethod fromString(String value) {
        if (value == null) return CASH;
        for (PaymentMethod method : values()) {
            if (method.name().equalsIgnoreCase(value.trim()) || method.displayName.equalsIgnoreCase(value.trim())) {
                return method;
            }
        }
        return CASH;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
