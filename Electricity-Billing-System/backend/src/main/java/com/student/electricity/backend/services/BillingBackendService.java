package com.student.electricity.backend.services;

import com.student.electricity.backend.database.*;
import com.student.electricity.backend.repositories.BackendRepositories.*;
import com.student.electricity.shared.billing.BillingEngine;
import com.student.electricity.shared.models.BillSlabItem;
import com.student.electricity.shared.models.BillStatus;
import com.student.electricity.shared.models.PaymentMethod;
import com.student.electricity.shared.models.Tariff;
import com.student.electricity.shared.utilities.FormatUtils;
import com.student.electricity.shared.validation.ValidationUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class BillingBackendService {
    private final CustomerRepo customerRepo;
    private final MeterReadingRepo meterRepo;
    private final BillRepo billRepo;
    private final PaymentRepo paymentRepo;
    private final TariffRepo tariffRepo;
    private final NotificationRepo notificationRepo;
    private final BillingEngine billingEngine = new BillingEngine();

    public BillingBackendService(
            CustomerRepo customerRepo, MeterReadingRepo meterRepo, BillRepo billRepo,
            PaymentRepo paymentRepo, TariffRepo tariffRepo, NotificationRepo notificationRepo
    ) {
        this.customerRepo = customerRepo;
        this.meterRepo = meterRepo;
        this.billRepo = billRepo;
        this.paymentRepo = paymentRepo;
        this.tariffRepo = tariffRepo;
        this.notificationRepo = notificationRepo;
    }

    @Transactional
    public BillEntity generateBill(
            Long customerId, Long meterReadingId, int prevReading, int currReading,
            String billingMonth, double additionalCharges, double subsidyOverride,
            boolean includePreviousOutstanding, String remarks
    ) {
        CustomerEntity customer = customerRepo.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        ValidationUtils.validateBillingMonth(billingMonth);
        if (meterReadingId != null && billRepo.existsByMeterReadingIdAndStatusNot(meterReadingId, BillStatus.CANCELLED)) {
            throw new IllegalStateException("An active bill already exists for this meter reading.");
        }

        TariffEntity te = tariffRepo.findByConnectionType(customer.getConnectionType())
                .orElseThrow(() -> new IllegalStateException("Tariff not configured."));
        Tariff tariff = toSharedTariff(te);

        double prevOut = includePreviousOutstanding ? billRepo.sumOutstandingForCustomer(customerId) : 0.0;
        BillingEngine.CalculationOutput calc = billingEngine.calculate(
                prevReading, currReading, tariff, additionalCharges, subsidyOverride, prevOut);

        LocalDate today = LocalDate.now();
        BillEntity bill = new BillEntity();
        bill.setBillNumber("BILL-" + today.format(DateTimeFormatter.ofPattern("yyyyMM")) + "-" + String.format("%04d", billRepo.count() + 1));
        bill.setCustomerId(customerId);
        bill.setMeterReadingId(meterReadingId);
        bill.setPreviousReading(prevReading);
        bill.setCurrentReading(currReading);
        bill.setUnitsConsumed(calc.unitsConsumed());
        bill.setEnergyCharge(calc.energyCharge());
        bill.setFixedCharge(calc.fixedCharge());
        bill.setElectricityDuty(calc.electricityDuty());
        bill.setAdditionalCharges(calc.additionalCharges());
        bill.setSubsidyDiscount(calc.subsidyDiscount());
        bill.setPreviousOutstanding(calc.previousOutstanding());
        bill.setTotalPayable(calc.totalPayable());
        bill.setPaidAmount(0.0);
        bill.setStatus(calc.totalPayable() == 0.0 ? BillStatus.PAID : BillStatus.UNPAID);
        bill.setBillDate(today);
        bill.setDueDate(today.plusDays(15));
        bill.setBillingMonth(billingMonth.trim());
        bill.setSlabBreakdownSerialized(serializeSlabs(calc.slabItems()));
        bill.setRemarks(remarks);
        bill.setUpdatedAt(System.currentTimeMillis());

        BillEntity saved = billRepo.save(bill);

        NotificationEntity n = new NotificationEntity();
        n.setTitle("New Electricity Bill Generated");
        n.setMessage("Bill " + saved.getBillNumber() + " for " + customer.getFullName() + " (" + FormatUtils.formatCurrency(saved.getTotalPayable()) + ")");
        n.setCategory("BILLING");
        notificationRepo.save(n);

        return saved;
    }

    @Transactional
    public PaymentEntity recordPayment(Long billId, double amount, PaymentMethod method, String txnRef, String notes) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive.");
        }
        BillEntity bill = billRepo.findById(billId)
                .orElseThrow(() -> new IllegalArgumentException("Bill not found."));
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new IllegalStateException("Cannot pay a cancelled bill.");
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new IllegalStateException("Bill is already paid.");
        }
        double remaining = FormatUtils.round2(bill.getTotalPayable() - bill.getPaidAmount());
        double pay = FormatUtils.round2(amount);
        if (pay > remaining + 0.01) {
            throw new IllegalArgumentException("Amount exceeds remaining balance.");
        }
        if (pay > remaining) pay = remaining;

        double newPaid = FormatUtils.round2(bill.getPaidAmount() + pay);
        BillStatus nextStatus = newPaid >= bill.getTotalPayable() - 0.01 ? BillStatus.PAID : BillStatus.PARTIAL;
        if (nextStatus == BillStatus.PAID) newPaid = bill.getTotalPayable();

        bill.setPaidAmount(newPaid);
        bill.setStatus(nextStatus);
        bill.setUpdatedAt(System.currentTimeMillis());
        billRepo.save(bill);

        PaymentEntity payment = new PaymentEntity();
        payment.setReceiptNumber("RCPT-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + "-" + String.format("%04d", paymentRepo.count() + 1));
        payment.setBillId(bill.getId());
        payment.setCustomerId(bill.getCustomerId());
        payment.setAmountPaid(pay);
        payment.setPaymentDate(LocalDate.now());
        payment.setPaymentMethod(method);
        payment.setTransactionRef((txnRef == null || txnRef.isBlank()) ? method.name() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase() : txnRef.trim());
        payment.setNotes(notes);
        payment.setUpdatedAt(System.currentTimeMillis());
        return paymentRepo.save(payment);
    }

    public static Tariff toSharedTariff(TariffEntity te) {
        Tariff t = new Tariff();
        t.setId(te.getId());
        t.setConnectionType(te.getConnectionType());
        t.setSlab1Limit(te.getSlab1Limit());
        t.setSlab1Rate(te.getSlab1Rate());
        t.setSlab2Limit(te.getSlab2Limit());
        t.setSlab2Rate(te.getSlab2Rate());
        t.setSlab3Limit(te.getSlab3Limit());
        t.setSlab3Rate(te.getSlab3Rate());
        t.setSlab4Rate(te.getSlab4Rate());
        t.setFixedCharge(te.getFixedCharge());
        t.setDutyPercent(te.getDutyPercent());
        t.setDefaultAdditionalCharge(te.getDefaultAdditionalCharge());
        t.setSubsidyPercent(te.getSubsidyPercent());
        t.setUpdatedAt(te.getUpdatedAt());
        return t;
    }

    private String serializeSlabs(List<BillSlabItem> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            BillSlabItem item = items.get(i);
            if (i > 0) sb.append('|');
            sb.append(item.description()).append(':').append(item.units()).append('@').append(item.rate()).append('=').append(item.amount());
        }
        return sb.toString();
    }
}
