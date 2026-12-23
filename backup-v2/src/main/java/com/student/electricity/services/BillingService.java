package com.student.electricity.services;

import com.student.electricity.models.*;
import com.student.electricity.repositories.BillRepository;
import com.student.electricity.repositories.CustomerRepository;
import com.student.electricity.repositories.TariffRepository;
import com.student.electricity.utils.ValidationUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class BillingService {
    private final BillRepository billRepository;
    private final CustomerRepository customerRepository;
    private final TariffRepository tariffRepository;
    private final BillingEngine billingEngine;

    public BillingService(
            BillRepository billRepository,
            CustomerRepository customerRepository,
            TariffRepository tariffRepository,
            BillingEngine billingEngine
    ) {
        this.billRepository = billRepository;
        this.customerRepository = customerRepository;
        this.tariffRepository = tariffRepository;
        this.billingEngine = billingEngine;
    }

    public String generateBillNumber(LocalDate billDate) {
        LocalDate date = billDate != null ? billDate : LocalDate.now();
        int seq = billRepository.getNextSequenceNumber();
        return String.format("BILL-%s-%04d", date.format(DateTimeFormatter.ofPattern("yyyyMM")), seq);
    }

    public Bill generateBill(
            int customerId,
            Integer meterReadingId,
            int previousReading,
            int currentReading,
            String billingMonth,
            double additionalCharges,
            double subsidyDiscount,
            boolean includePreviousOutstanding,
            String remarks
    ) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        ValidationUtils.validateBillingMonth(billingMonth);
        if (meterReadingId != null && billRepository.existsActiveBillForReading(meterReadingId)) {
            throw new IllegalStateException("An active bill has already been generated for this meter reading.");
        }

        Tariff tariff = tariffRepository.findByConnectionType(customer.getConnectionType())
                .orElseThrow(() -> new IllegalStateException("Tariff not configured for " + customer.getConnectionType()));

        double prevOutstanding = includePreviousOutstanding
                ? billRepository.sumOutstandingForCustomer(customerId)
                : 0.0;

        BillingEngine.CalculationOutput calc = billingEngine.calculate(
                previousReading,
                currentReading,
                tariff,
                additionalCharges,
                subsidyDiscount,
                prevOutstanding
        );

        LocalDate today = LocalDate.now();
        Bill bill = new Bill();
        bill.setBillNumber(generateBillNumber(today));
        bill.setCustomerId(customer.getId());
        bill.setConsumerId(customer.getConsumerId());
        bill.setCustomerName(customer.getFullName());
        bill.setConnectionType(customer.getConnectionType());
        bill.setMeterReadingId(meterReadingId);
        bill.setPreviousReading(previousReading);
        bill.setCurrentReading(currentReading);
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
        bill.setSlabItems(calc.slabItems());
        bill.setRemarks(remarks == null ? "" : remarks.trim());

        return billRepository.insert(bill);
    }

    public void cancelBill(int billId, String reason) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new IllegalArgumentException("Bill not found."));
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new IllegalStateException("This bill is already cancelled.");
        }
        if (bill.getStatus() == BillStatus.PAID || bill.getPaidAmount() > 0) {
            throw new IllegalStateException("Cannot cancel a bill that already has payments recorded.");
        }
        String cancelRemark = (reason == null || reason.isBlank()) ? "Cancelled by administrator" : "Cancelled: " + reason.trim();
        billRepository.updateStatus(billId, BillStatus.CANCELLED, cancelRemark);
    }

    public Optional<Bill> findById(int id) {
        return billRepository.findById(id);
    }

    public List<Bill> getAllBills() {
        return billRepository.findAll();
    }

    public List<Bill> getUnpaidOrPartialBills() {
        return billRepository.findUnpaidOrPartial();
    }

    public List<Bill> searchAndFilter(String query, BillStatus statusFilter, ConnectionType typeFilter) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return billRepository.findAll().stream()
                .filter(b -> q.isEmpty()
                        || b.getBillNumber().toLowerCase().contains(q)
                        || b.getCustomerName().toLowerCase().contains(q)
                        || b.getConsumerId().toLowerCase().contains(q)
                        || b.getBillingMonth().toLowerCase().contains(q))
                .filter(b -> statusFilter == null || b.getStatus() == statusFilter)
                .filter(b -> typeFilter == null || b.getConnectionType() == typeFilter)
                .collect(Collectors.toList());
    }
}
