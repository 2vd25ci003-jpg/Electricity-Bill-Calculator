package com.student.electricity.backend.controllers;

import com.student.electricity.backend.database.MeterReadingEntity;
import com.student.electricity.backend.repositories.BackendRepositories.MeterReadingRepo;
import com.student.electricity.shared.validation.ValidationUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meter-readings")
public class MeterReadingController {
    private final MeterReadingRepo meterRepo;

    public MeterReadingController(MeterReadingRepo meterRepo) {
        this.meterRepo = meterRepo;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public List<MeterReadingEntity> list(@RequestParam(required = false) Long customerId) {
        return customerId != null
                ? meterRepo.findByCustomerIdOrderByBillingMonthDesc(customerId)
                : meterRepo.findAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public MeterReadingEntity create(@RequestBody MeterReadingEntity r) {
        if (r.getCustomerId() == null) throw new IllegalArgumentException("customerId is required.");
        if (r.getPreviousReading() < 0 || r.getCurrentReading() < r.getPreviousReading()) {
            throw new IllegalArgumentException("Invalid meter readings.");
        }
        ValidationUtils.validateBillingMonth(r.getBillingMonth());
        if (meterRepo.existsByCustomerIdAndBillingMonth(r.getCustomerId(), r.getBillingMonth())) {
            throw new IllegalStateException("Duplicate reading for customer in " + r.getBillingMonth());
        }
        r.setUnitsConsumed(r.getCurrentReading() - r.getPreviousReading());
        r.setUpdatedAt(System.currentTimeMillis());
        return meterRepo.save(r);
    }
}
