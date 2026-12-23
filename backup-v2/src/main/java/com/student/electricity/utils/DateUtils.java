package com.student.electricity.utils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class DateUtils {
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private DateUtils() {}

    public static String formatIso(LocalDate date) {
        return date == null ? "" : date.format(ISO_DATE);
    }

    public static String formatDisplay(LocalDate date) {
        return date == null ? "-" : date.format(DISPLAY_DATE);
    }

    public static LocalDate parseIso(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), ISO_DATE);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Date must be in YYYY-MM-DD format: " + text);
        }
    }

    public static String currentBillingMonth() {
        return YearMonth.now().format(MONTH_FORMAT);
    }
}
