package com.student.electricity.utils;

import java.util.regex.Pattern;

public final class ValidationUtils {
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^[0-9]{10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PIN_PATTERN = Pattern.compile("^[0-9]{6}$");
    private static final Pattern BILLING_MONTH_PATTERN = Pattern.compile("^\\d{4}-(0[1-9]|1[0-2])$");

    private ValidationUtils() {}

    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    public static void validateMobile(String mobile) {
        requireNonBlank(mobile, "Mobile number");
        if (!MOBILE_PATTERN.matcher(mobile.trim()).matches()) {
            throw new IllegalArgumentException("Mobile number must be exactly 10 digits.");
        }
    }

    public static void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return; // optional
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
    }

    public static void validatePinCode(String pinCode) {
        requireNonBlank(pinCode, "PIN code");
        if (!PIN_PATTERN.matcher(pinCode.trim()).matches()) {
            throw new IllegalArgumentException("PIN code must be exactly 6 digits.");
        }
    }

    public static void validateBillingMonth(String billingMonth) {
        requireNonBlank(billingMonth, "Billing month");
        if (!BILLING_MONTH_PATTERN.matcher(billingMonth.trim()).matches()) {
            throw new IllegalArgumentException("Billing month must be in YYYY-MM format (e.g. 2026-12).");
        }
    }
}
