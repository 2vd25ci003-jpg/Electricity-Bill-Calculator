package com.student.electricity.services;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.Bill;
import com.student.electricity.models.BillStatus;
import com.student.electricity.models.Payment;
import com.student.electricity.models.PaymentMethod;
import com.student.electricity.repositories.BillRepository;
import com.student.electricity.repositories.PaymentRepository;
import com.student.electricity.utils.FormatUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public class PaymentService {
    private final DatabaseManager dbManager;
    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;

    public PaymentService(DatabaseManager dbManager, PaymentRepository paymentRepository, BillRepository billRepository) {
        this.dbManager = dbManager;
        this.paymentRepository = paymentRepository;
        this.billRepository = billRepository;
    }

    public String generateReceiptNumber(LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        int seq = paymentRepository.getNextSequenceNumber();
        return String.format("RCPT-%s-%04d", d.format(DateTimeFormatter.ofPattern("yyyyMM")), seq);
    }

    public String generateTransactionReference(PaymentMethod method) {
        String prefix = switch (method) {
            case CASH -> "CASH";
            case UPI -> "UPI";
            case DEBIT_CARD -> "DC";
            case CREDIT_CARD -> "CC";
            case BANK_TRANSFER -> "NEFT";
        };
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return prefix + "-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd")) + "-" + suffix;
    }

    public Payment recordPayment(int billId, double amount, PaymentMethod method, String transactionRef, String notes) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be a valid positive number.");
        }
        if (method == null) {
            throw new IllegalArgumentException("Please select a payment method.");
        }

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new IllegalArgumentException("Selected bill was not found."));

        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new IllegalStateException("Cannot record payment for a cancelled bill.");
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new IllegalStateException("This bill is already fully paid.");
        }

        double remaining = FormatUtils.round2(bill.getRemainingBalance());
        double payAmount = FormatUtils.round2(amount);
        if (payAmount > remaining + 0.01) {
            throw new IllegalArgumentException("Payment amount exceeds remaining balance (" + FormatUtils.formatCurrency(remaining) + ").");
        }
        if (payAmount > remaining) {
            payAmount = remaining;
        }

        double newPaid = FormatUtils.round2(bill.getPaidAmount() + payAmount);
        BillStatus newStatus = (newPaid >= bill.getTotalPayable() - 0.01) ? BillStatus.PAID : BillStatus.PARTIAL;
        if (newStatus == BillStatus.PAID) {
            newPaid = bill.getTotalPayable();
        }

        LocalDate today = LocalDate.now();
        String ref = (transactionRef == null || transactionRef.isBlank())
                ? generateTransactionReference(method)
                : transactionRef.trim();

        Payment payment = new Payment();
        payment.setReceiptNumber(generateReceiptNumber(today));
        payment.setBillId(bill.getId());
        payment.setBillNumber(bill.getBillNumber());
        payment.setCustomerId(bill.getCustomerId());
        payment.setConsumerId(bill.getConsumerId());
        payment.setCustomerName(bill.getCustomerName());
        payment.setAmountPaid(payAmount);
        payment.setPaymentDate(today);
        payment.setPaymentMethod(method);
        payment.setTransactionRef(ref);
        payment.setNotes(notes == null || notes.isBlank() ? "Recorded locally (academic offline)" : notes.trim());

        double finalNewPaid = newPaid;
        return dbManager.executeInTransaction(conn -> {
            Payment saved = paymentRepository.insertWithConnection(conn, payment);
            billRepository.updatePaymentProgress(conn, bill.getId(), finalNewPaid, newStatus);
            return saved;
        });
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public List<Payment> getRecentPayments(int limit) {
        return paymentRepository.findRecent(limit);
    }
}
