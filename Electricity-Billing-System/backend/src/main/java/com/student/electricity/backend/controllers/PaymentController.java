package com.student.electricity.backend.controllers;

import com.student.electricity.backend.database.PaymentEntity;
import com.student.electricity.backend.repositories.BackendRepositories.CustomerRepo;
import com.student.electricity.backend.repositories.BackendRepositories.PaymentRepo;
import com.student.electricity.backend.services.BillingBackendService;
import com.student.electricity.shared.models.PaymentMethod;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentRepo paymentRepo;
    private final CustomerRepo customerRepo;
    private final BillingBackendService billingService;

    public PaymentController(PaymentRepo paymentRepo, CustomerRepo customerRepo, BillingBackendService billingService) {
        this.paymentRepo = paymentRepo;
        this.customerRepo = customerRepo;
        this.billingService = billingService;
    }

    public record RecordPaymentRequest(Long billId, double amount, PaymentMethod paymentMethod, String transactionRef, String notes) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','CUSTOMER')")
    public List<PaymentEntity> list(Authentication auth) {
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"))) {
            @SuppressWarnings("unchecked")
            Map<String, Object> claims = (Map<String, Object>) auth.getCredentials();
            String cid = claims != null ? (String) claims.get("cid") : null;
            if (cid != null) {
                return customerRepo.findByConsumerId(cid)
                        .map(c -> paymentRepo.findByCustomerIdOrderByPaymentDateDesc(c.getId()))
                        .orElse(List.of());
            }
            return List.of();
        }
        return paymentRepo.findAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public PaymentEntity record(@RequestBody RecordPaymentRequest req) {
        return billingService.recordPayment(req.billId(), req.amount(), req.paymentMethod(), req.transactionRef(), req.notes());
    }
}
