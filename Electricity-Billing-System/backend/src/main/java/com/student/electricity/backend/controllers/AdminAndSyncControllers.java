package com.student.electricity.backend.controllers;

import com.student.electricity.backend.database.*;
import com.student.electricity.backend.repositories.BackendRepositories.*;
import com.student.electricity.backend.services.SyncService;
import com.student.electricity.shared.models.BillStatus;
import com.student.electricity.shared.models.ConnectionType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AdminAndSyncControllers {
    private final TariffRepo tariffRepo;
    private final NotificationRepo notificationRepo;
    private final SettingRepo settingRepo;
    private final CustomerRepo customerRepo;
    private final BillRepo billRepo;
    private final PaymentRepo paymentRepo;
    private final SyncService syncService;

    public AdminAndSyncControllers(
            TariffRepo tariffRepo, NotificationRepo notificationRepo, SettingRepo settingRepo,
            CustomerRepo customerRepo, BillRepo billRepo, PaymentRepo paymentRepo, SyncService syncService
    ) {
        this.tariffRepo = tariffRepo;
        this.notificationRepo = notificationRepo;
        this.settingRepo = settingRepo;
        this.customerRepo = customerRepo;
        this.billRepo = billRepo;
        this.paymentRepo = paymentRepo;
        this.syncService = syncService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "version", "3.0.0", "timestamp", System.currentTimeMillis());
    }

    @GetMapping("/tariffs")
    public List<TariffEntity> getTariffs() {
        return tariffRepo.findAll();
    }

    @PutMapping("/tariffs/{type}")
    @PreAuthorize("hasRole('ADMIN')")
    public TariffEntity updateTariff(@PathVariable ConnectionType type, @RequestBody TariffEntity body) {
        TariffEntity existing = tariffRepo.findByConnectionType(type)
                .orElseThrow(() -> new IllegalArgumentException("Tariff not found."));
        existing.setSlab1Limit(body.getSlab1Limit());
        existing.setSlab1Rate(body.getSlab1Rate());
        existing.setSlab2Limit(body.getSlab2Limit());
        existing.setSlab2Rate(body.getSlab2Rate());
        existing.setSlab3Limit(body.getSlab3Limit());
        existing.setSlab3Rate(body.getSlab3Rate());
        existing.setSlab4Rate(body.getSlab4Rate());
        existing.setFixedCharge(body.getFixedCharge());
        existing.setDutyPercent(body.getDutyPercent());
        existing.setDefaultAdditionalCharge(body.getDefaultAdditionalCharge());
        existing.setSubsidyPercent(body.getSubsidyPercent());
        existing.setUpdatedAt(System.currentTimeMillis());
        return tariffRepo.save(existing);
    }

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public Map<String, Object> summary() {
        double revenue = paymentRepo.findAll().stream().mapToDouble(PaymentEntity::getAmountPaid).sum();
        double pending = billRepo.findAll().stream()
                .filter(b -> b.getStatus() == BillStatus.UNPAID || b.getStatus() == BillStatus.PARTIAL)
                .mapToDouble(b -> Math.max(0.0, b.getTotalPayable() - b.getPaidAmount()))
                .sum();
        int consumption = billRepo.findAll().stream()
                .filter(b -> b.getStatus() != BillStatus.CANCELLED)
                .mapToInt(BillEntity::getUnitsConsumed)
                .sum();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalCustomers", customerRepo.count());
        map.put("totalBills", billRepo.findAll().stream().filter(b -> b.getStatus() != BillStatus.CANCELLED).count());
        map.put("totalRevenue", revenue);
        map.put("pendingPayments", pending);
        map.put("totalConsumption", consumption);
        return map;
    }

    @GetMapping("/notifications")
    public List<NotificationEntity> notifications() {
        return notificationRepo.findAll();
    }

    @GetMapping("/settings")
    public List<AppSettingEntity> settings() {
        return settingRepo.findAll();
    }

    @PutMapping("/settings/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    public AppSettingEntity saveSetting(@PathVariable String key, @RequestBody Map<String, String> body) {
        AppSettingEntity s = new AppSettingEntity();
        s.setSettingKey(key);
        s.setSettingValue(body.getOrDefault("value", ""));
        s.setUpdatedAt(System.currentTimeMillis());
        return settingRepo.save(s);
    }

    @GetMapping("/sync/pull")
    public Map<String, Object> pull(@RequestParam(defaultValue = "0") long since) {
        return syncService.pullChangesSince(since);
    }

    @PostMapping("/sync/customers")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public Map<String, Object> pushCustomer(@RequestBody CustomerEntity incoming) {
        return syncService.pushCustomerUpdate(incoming);
    }
}
