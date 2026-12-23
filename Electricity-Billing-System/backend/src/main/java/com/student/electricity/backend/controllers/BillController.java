package com.student.electricity.backend.controllers;

import com.student.electricity.backend.database.BillEntity;
import com.student.electricity.backend.repositories.BackendRepositories.BillRepo;
import com.student.electricity.backend.repositories.BackendRepositories.CustomerRepo;
import com.student.electricity.backend.services.BillingBackendService;
import com.student.electricity.shared.models.BillStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bills")
public class BillController {
    private final BillRepo billRepo;
    private final CustomerRepo customerRepo;
    private final BillingBackendService billingService;

    public BillController(BillRepo billRepo, CustomerRepo customerRepo, BillingBackendService billingService) {
        this.billRepo = billRepo;
        this.customerRepo = customerRepo;
        this.billingService = billingService;
    }

    public record GenerateBillRequest(
            Long customerId, Long meterReadingId, int previousReading, int currentReading,
            String billingMonth, double additionalCharges, double subsidyOverride,
            boolean includePreviousOutstanding, String remarks
    ) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','CUSTOMER')")
    public List<BillEntity> list(Authentication auth) {
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"))) {
            @SuppressWarnings("unchecked")
            Map<String, Object> claims = (Map<String, Object>) auth.getCredentials();
            String cid = claims != null ? (String) claims.get("cid") : null;
            if (cid != null) {
                return customerRepo.findByConsumerId(cid)
                        .map(c -> billRepo.findByCustomerIdOrderByBillDateDesc(c.getId()))
                        .orElse(List.of());
            }
            return List.of();
        }
        return billRepo.findAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public BillEntity generate(@RequestBody GenerateBillRequest req) {
        return billingService.generateBill(
                req.customerId(), req.meterReadingId(), req.previousReading(), req.currentReading(),
                req.billingMonth(), req.additionalCharges(), req.subsidyOverride(),
                req.includePreviousOutstanding(), req.remarks());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public BillEntity cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        BillEntity bill = billRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Bill not found."));
        if (bill.getStatus() == BillStatus.PAID || bill.getPaidAmount() > 0) {
            throw new IllegalStateException("Cannot cancel a bill with payments.");
        }
        bill.setStatus(BillStatus.CANCELLED);
        bill.setRemarks(body != null ? body.getOrDefault("reason", "Cancelled") : "Cancelled");
        bill.setUpdatedAt(System.currentTimeMillis());
        return billRepo.save(bill);
    }
}
