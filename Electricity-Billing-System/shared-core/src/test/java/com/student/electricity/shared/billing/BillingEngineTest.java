package com.student.electricity.shared.billing;

import com.student.electricity.shared.models.ConnectionType;
import com.student.electricity.shared.models.Tariff;
import com.student.electricity.shared.validation.ValidationUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BillingEngineTest {

    @Test
    void testProgressiveSlabResidentialAndCommercial() {
        Tariff res = new Tariff();
        res.setConnectionType(ConnectionType.RESIDENTIAL);
        res.setSlab1Limit(50); res.setSlab1Rate(4.0);
        res.setSlab2Limit(100); res.setSlab2Rate(5.0);
        res.setSlab3Limit(200); res.setSlab3Rate(6.5);
        res.setSlab4Rate(7.5);
        res.setFixedCharge(75.0);
        res.setDutyPercent(5.0);
        res.setSubsidyPercent(5.0);

        BillingEngine engine = new BillingEngine();
        BillingEngine.CalculationOutput out = engine.calculate(0, 250, res, 15.0, 0.0, 100.0);
        assertEquals(250, out.unitsConsumed());
        assertEquals(1475.00, out.energyCharge(), 0.01);
        assertEquals(1665.00, out.totalPayable(), 0.01);

        assertThrows(IllegalArgumentException.class, () -> engine.calculate(200, 100, res, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> engine.calculate(0, 100, res, Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.validateMobile("123"));
    }
}
