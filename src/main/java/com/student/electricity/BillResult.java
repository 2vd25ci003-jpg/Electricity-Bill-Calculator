package com.student.electricity;

import java.util.List;

public record BillResult(
        int units,
        List<SlabCharge> slabCharges,
        double energyCharge,
        double fixedCharge,
        double duty,
        double total
) {
    public record SlabCharge(String description, int units, double rate, double amount) {}
}
