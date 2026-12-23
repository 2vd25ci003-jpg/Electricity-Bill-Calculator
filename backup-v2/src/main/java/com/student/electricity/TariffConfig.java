package com.student.electricity;

/**
 * Editable sample tariff for this academic demonstration.
 * These values are illustrative, not an official utility tariff.
 */
public final class TariffConfig {
    private TariffConfig() {}

    // Each rate applies only to the units within that slab.
    public static final int[] SLAB_LIMITS = {50, 100, 200, Integer.MAX_VALUE};
    public static final double[] SLAB_RATES = {4.00, 5.00, 6.50, 7.50};
    public static final double FIXED_CHARGE = 75.00;
    public static final double DUTY_PERCENT = 5.0;

    public static String slabDescription(int index) {
        return switch (index) {
            case 0 -> "First 50 units";
            case 1 -> "Next 50 units";
            case 2 -> "Next 100 units";
            default -> "Above 200 units";
        };
    }
}
