package com.student.electricity.shared.billing;

import com.student.electricity.shared.models.BillSlabItem;
import com.student.electricity.shared.models.Tariff;
import com.student.electricity.shared.utilities.FormatUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared pure-Java electricity billing calculation engine used by Backend, Desktop (JavaFX), and Android.
 */
public class BillingEngine {

    public record CalculationOutput(
            int unitsConsumed,
            List<BillSlabItem> slabItems,
            double energyCharge,
            double fixedCharge,
            double electricityDuty,
            double additionalCharges,
            double subsidyDiscount,
            double previousOutstanding,
            double totalPayable
    ) {}

    public CalculationOutput calculate(
            int previousReading,
            int currentReading,
            Tariff tariff,
            double additionalChargesOverride,
            double subsidyOverride,
            double previousOutstanding
    ) {
        if (previousReading < 0 || currentReading < 0) {
            throw new IllegalArgumentException("Meter readings cannot be negative.");
        }
        if (currentReading < previousReading) {
            throw new IllegalArgumentException("Current reading must be greater than or equal to previous reading.");
        }
        if (tariff == null) {
            throw new IllegalArgumentException("Tariff configuration is required.");
        }
        if (Double.isNaN(additionalChargesOverride) || Double.isInfinite(additionalChargesOverride)
                || Double.isNaN(subsidyOverride) || Double.isInfinite(subsidyOverride)
                || Double.isNaN(previousOutstanding) || Double.isInfinite(previousOutstanding)) {
            throw new IllegalArgumentException("Charges, subsidies, and outstanding balance must be finite numbers.");
        }
        if (additionalChargesOverride < 0 || subsidyOverride < 0 || previousOutstanding < 0) {
            throw new IllegalArgumentException("Charges, subsidies, and outstanding balance cannot be negative.");
        }

        int units = currentReading - previousReading;
        int remaining = units;
        int prevLimit = 0;

        int[] limits = {tariff.getSlab1Limit(), tariff.getSlab2Limit(), tariff.getSlab3Limit(), Integer.MAX_VALUE};
        double[] rates = {tariff.getSlab1Rate(), tariff.getSlab2Rate(), tariff.getSlab3Rate(), tariff.getSlab4Rate()};
        String[] labels = {
                "First " + tariff.getSlab1Limit() + " units",
                "Next " + (tariff.getSlab2Limit() - tariff.getSlab1Limit()) + " units",
                "Next " + (tariff.getSlab3Limit() - tariff.getSlab2Limit()) + " units",
                "Above " + tariff.getSlab3Limit() + " units"
        };

        List<BillSlabItem> items = new ArrayList<>();
        double energyCharge = 0.0;

        for (int i = 0; i < limits.length && remaining > 0; i++) {
            int capacity = limits[i] == Integer.MAX_VALUE ? remaining : Math.max(0, limits[i] - prevLimit);
            int slabUnits = Math.min(remaining, capacity);
            if (slabUnits > 0) {
                double amount = FormatUtils.round2(slabUnits * rates[i]);
                items.add(new BillSlabItem(labels[i], slabUnits, rates[i], amount));
                energyCharge += amount;
                remaining -= slabUnits;
            }
            prevLimit = limits[i];
        }

        energyCharge = FormatUtils.round2(energyCharge);
        double fixedCharge = FormatUtils.round2(tariff.getFixedCharge());
        double duty = FormatUtils.round2(energyCharge * tariff.getDutyPercent() / 100.0);
        double additional = FormatUtils.round2(additionalChargesOverride);
        double subsidy = FormatUtils.round2(subsidyOverride > 0
                ? subsidyOverride
                : energyCharge * tariff.getSubsidyPercent() / 100.0);
        double outstanding = FormatUtils.round2(previousOutstanding);

        double currentBillTotal = Math.max(0.0, energyCharge + fixedCharge + duty + additional - subsidy);
        double totalPayable = FormatUtils.round2(currentBillTotal + outstanding);

        return new CalculationOutput(
                units,
                List.copyOf(items),
                energyCharge,
                fixedCharge,
                duty,
                additional,
                subsidy,
                outstanding,
                totalPayable
        );
    }
}
