package com.student.electricity.shared.utilities;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class FormatUtils {
    private static String currencySymbol = "₹";

    private FormatUtils() {}

    public static void setCurrencySymbol(String symbol) {
        if (symbol != null && !symbol.trim().isEmpty()) {
            currencySymbol = symbol.trim();
        }
    }

    public static String getCurrencySymbol() {
        return currencySymbol;
    }

    public static String formatCurrency(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return currencySymbol + " " + df.format(amount);
    }

    public static String formatCurrencyAscii(double amount) {
        String prefix = switch (currencySymbol) {
            case "₹" -> "Rs.";
            case "€" -> "EUR";
            case "£" -> "GBP";
            case "$" -> "$";
            default -> currencySymbol;
        };
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return prefix + " " + df.format(amount);
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
