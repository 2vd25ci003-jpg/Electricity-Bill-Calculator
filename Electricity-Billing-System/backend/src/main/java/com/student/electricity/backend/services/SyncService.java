package com.student.electricity.backend.services;

import com.student.electricity.backend.database.*;
import com.student.electricity.backend.repositories.BackendRepositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Handles bi-directional synchronization and conflict detection.
 * Outdated offline updates (clientUpdatedAt < server.updatedAt) are rejected as conflicts so newer records are never overwritten.
 */
@Service
public class SyncService {
    private final CustomerRepo customerRepo;
    private final MeterReadingRepo meterRepo;
    private final BillRepo billRepo;
    private final PaymentRepo paymentRepo;
    private final TariffRepo tariffRepo;

    public SyncService(CustomerRepo customerRepo, MeterReadingRepo meterRepo, BillRepo billRepo, PaymentRepo paymentRepo, TariffRepo tariffRepo) {
        this.customerRepo = customerRepo;
        this.meterRepo = meterRepo;
        this.billRepo = billRepo;
        this.paymentRepo = paymentRepo;
        this.tariffRepo = tariffRepo;
    }

    public Map<String, Object> pullChangesSince(long sinceTimestamp) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("serverTime", System.currentTimeMillis());
        snapshot.put("customers", customerRepo.findAll().stream().filter(c -> c.getUpdatedAt() > sinceTimestamp).toList());
        snapshot.put("meterReadings", meterRepo.findAll().stream().filter(m -> m.getUpdatedAt() > sinceTimestamp).toList());
        snapshot.put("bills", billRepo.findAll().stream().filter(b -> b.getUpdatedAt() > sinceTimestamp).toList());
        snapshot.put("payments", paymentRepo.findAll().stream().filter(p -> p.getUpdatedAt() > sinceTimestamp).toList());
        snapshot.put("tariffs", tariffRepo.findAll().stream().filter(t -> t.getUpdatedAt() > sinceTimestamp).toList());
        return snapshot;
    }

    @Transactional
    public Map<String, Object> pushCustomerUpdate(CustomerEntity incoming) {
        Optional<CustomerEntity> existingOpt = incoming.getConsumerId() != null
                ? customerRepo.findByConsumerId(incoming.getConsumerId())
                : Optional.empty();
        if (existingOpt.isPresent()) {
            CustomerEntity existing = existingOpt.get();
            if (incoming.getUpdatedAt() < existing.getUpdatedAt()) {
                return Map.of(
                        "status", "CONFLICT",
                        "reason", "Server has a newer record (" + existing.getUpdatedAt() + " > " + incoming.getUpdatedAt() + ")",
                        "serverRecord", existing
                );
            }
            existing.setFullName(incoming.getFullName());
            existing.setMobile(incoming.getMobile());
            existing.setEmail(incoming.getEmail());
            existing.setAddress(incoming.getAddress());
            existing.setCity(incoming.getCity());
            existing.setState(incoming.getState());
            existing.setPinCode(incoming.getPinCode());
            existing.setConnectionType(incoming.getConnectionType());
            existing.setUpdatedAt(System.currentTimeMillis());
            return Map.of("status", "SYNCED", "record", customerRepo.save(existing));
        }
        incoming.setId(null);
        incoming.setUpdatedAt(System.currentTimeMillis());
        return Map.of("status", "SYNCED", "record", customerRepo.save(incoming));
    }
}
