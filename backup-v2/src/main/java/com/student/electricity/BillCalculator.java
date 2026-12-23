package com.student.electricity;

import java.util.ArrayList;
import java.util.List;

public class BillCalculator {

    public BillResult calculate(int previousReading, int currentReading) {
        if (previousReading < 0 || currentReading < 0) {
            throw new IllegalArgumentException("Meter readings cannot be negative.");
        }
        if (currentReading < previousReading) {
            throw new IllegalArgumentException("Current reading must be greater than or equal to previous reading.");
        }

        int units = currentReading - previousReading;
        int remaining = units;
        int previousLimit = 0;
        double energyCharge = 0.0;
        List<BillResult.SlabCharge> rows = new ArrayList<>();

        for (int i = 0; i < TariffConfig.SLAB_LIMITS.length && remaining > 0; i++) {
            int slabCapacity = TariffConfig.SLAB_LIMITS[i] == Integer.MAX_VALUE
                    ? remaining
                    : TariffConfig.SLAB_LIMITS[i] - previousLimit;
            int slabUnits = Math.min(remaining, slabCapacity);
            double rate = TariffConfig.SLAB_RATES[i];
            double amount = slabUnits * rate;

            rows.add(new BillResult.SlabCharge(
                    TariffConfig.slabDescription(i), slabUnits, rate, amount));
            energyCharge += amount;
            remaining -= slabUnits;
            previousLimit = TariffConfig.SLAB_LIMITS[i];
        }

        double fixed = TariffConfig.FIXED_CHARGE;
        double duty = energyCharge * TariffConfig.DUTY_PERCENT / 100.0;
        double total = energyCharge + fixed + duty;

        return new BillResult(units, List.copyOf(rows), energyCharge, fixed, duty, total);
    }
}
