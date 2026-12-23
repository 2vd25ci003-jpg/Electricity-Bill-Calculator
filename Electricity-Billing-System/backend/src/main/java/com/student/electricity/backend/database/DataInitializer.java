package com.student.electricity.backend.database;

import com.student.electricity.backend.repositories.BackendRepositories.*;
import com.student.electricity.shared.models.BillStatus;
import com.student.electricity.shared.models.ConnectionType;
import com.student.electricity.shared.models.PaymentMethod;
import com.student.electricity.shared.models.Role;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepo userRepo;
    private final CustomerRepo customerRepo;
    private final MeterReadingRepo meterRepo;
    private final BillRepo billRepo;
    private final PaymentRepo paymentRepo;
    private final TariffRepo tariffRepo;
    private final NotificationRepo notificationRepo;
    private final SettingRepo settingRepo;
    private final PasswordEncoder encoder;

    public DataInitializer(
            UserRepo userRepo, CustomerRepo customerRepo, MeterReadingRepo meterRepo,
            BillRepo billRepo, PaymentRepo paymentRepo, TariffRepo tariffRepo,
            NotificationRepo notificationRepo, SettingRepo settingRepo, PasswordEncoder encoder
    ) {
        this.userRepo = userRepo;
        this.customerRepo = customerRepo;
        this.meterRepo = meterRepo;
        this.billRepo = billRepo;
        this.paymentRepo = paymentRepo;
        this.tariffRepo = tariffRepo;
        this.notificationRepo = notificationRepo;
        this.settingRepo = settingRepo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedTariffs();
        seedSettings();
        if (customerRepo.count() == 0) {
            seedSampleData();
        }
    }

    private void seedUsers() {
        if (userRepo.count() > 0) return;
        saveUser("admin", "Admin@123", "System Administrator", "admin@ebms.local", Role.ADMIN, null);
        saveUser("staff", "Staff@123", "Billing Officer", "staff@ebms.local", Role.STAFF, null);
        saveUser("customer", "Customer@123", "Aarav Sharma", "aarav.sharma@example.com", Role.CUSTOMER, "EB-2026-0001");
    }

    private void saveUser(String username, String rawPass, String fullName, String email, Role role, String consumerId) {
        AppUserEntity u = new AppUserEntity();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(rawPass));
        u.setFullName(fullName);
        u.setEmail(email);
        u.setRole(role);
        u.setLinkedConsumerId(consumerId);
        userRepo.save(u);
    }

    private void seedTariffs() {
        if (tariffRepo.count() > 0) return;
        TariffEntity res = new TariffEntity();
        res.setConnectionType(ConnectionType.RESIDENTIAL);
        res.setSlab1Limit(50); res.setSlab1Rate(4.00);
        res.setSlab2Limit(100); res.setSlab2Rate(5.00);
        res.setSlab3Limit(200); res.setSlab3Rate(6.50);
        res.setSlab4Rate(7.50);
        res.setFixedCharge(75.00);
        res.setDutyPercent(5.0);
        res.setDefaultAdditionalCharge(15.00);
        res.setSubsidyPercent(5.0);
        tariffRepo.save(res);

        TariffEntity com = new TariffEntity();
        com.setConnectionType(ConnectionType.COMMERCIAL);
        com.setSlab1Limit(100); com.setSlab1Rate(6.50);
        com.setSlab2Limit(250); com.setSlab2Rate(8.00);
        com.setSlab3Limit(500); com.setSlab3Rate(9.50);
        com.setSlab4Rate(11.00);
        com.setFixedCharge(250.00);
        com.setDutyPercent(8.0);
        com.setDefaultAdditionalCharge(50.00);
        com.setSubsidyPercent(0.0);
        tariffRepo.save(com);
    }

    private void seedSettings() {
        saveSettingIfMissing("currency_symbol", "₹");
        saveSettingIfMissing("utility_name", "Metro State Electricity Board (V3.0)");
        saveSettingIfMissing("theme", "DARK");
    }

    private void saveSettingIfMissing(String key, String value) {
        if (!settingRepo.existsById(key)) {
            AppSettingEntity s = new AppSettingEntity();
            s.setSettingKey(key);
            s.setSettingValue(value);
            settingRepo.save(s);
        }
    }

    private void seedSampleData() {
        CustomerEntity c1 = createCustomer("EB-2026-0001", "Aarav Sharma", "9876543210", "aarav.sharma@example.com", "14 MG Road", "Bengaluru", "Karnataka", "560038", ConnectionType.RESIDENTIAL);
        CustomerEntity c2 = createCustomer("EB-2026-0002", "Vikram Tech Solutions", "9911223344", "accounts@vikramtech.in", "Plot 88 IT Park", "Pune", "Maharashtra", "411057", ConnectionType.COMMERCIAL);

        MeterReadingEntity mr1 = new MeterReadingEntity();
        mr1.setCustomerId(c1.getId());
        mr1.setPreviousReading(1680);
        mr1.setCurrentReading(1890);
        mr1.setUnitsConsumed(210);
        mr1.setBillingMonth("2026-12");
        mr1.setReadingDate(LocalDate.of(2026, 12, 5));
        mr1 = meterRepo.save(mr1);

        BillEntity b1 = new BillEntity();
        b1.setBillNumber("BILL-202612-0001");
        b1.setCustomerId(c1.getId());
        b1.setMeterReadingId(mr1.getId());
        b1.setPreviousReading(1680);
        b1.setCurrentReading(1890);
        b1.setUnitsConsumed(210);
        b1.setEnergyCharge(1175.00);
        b1.setFixedCharge(75.00);
        b1.setElectricityDuty(58.75);
        b1.setAdditionalCharges(15.00);
        b1.setSubsidyDiscount(58.75);
        b1.setTotalPayable(1265.00);
        b1.setPaidAmount(500.00);
        b1.setStatus(BillStatus.PARTIAL);
        b1.setBillingMonth("2026-12");
        b1.setBillDate(LocalDate.of(2026, 12, 6));
        b1.setDueDate(LocalDate.of(2026, 12, 21));
        b1 = billRepo.save(b1);

        PaymentEntity p1 = new PaymentEntity();
        p1.setReceiptNumber("RCPT-202612-0001");
        p1.setBillId(b1.getId());
        p1.setCustomerId(c1.getId());
        p1.setAmountPaid(500.00);
        p1.setPaymentMethod(PaymentMethod.UPI);
        p1.setTransactionRef("UPI-261208-0001");
        p1.setNotes("Partial payment");
        paymentRepo.save(p1);

        NotificationEntity n1 = new NotificationEntity();
        n1.setTitle("Welcome to EBMS V3.0");
        n1.setMessage("Graphite Luxe cross-platform sync is active for Desktop and Android.");
        n1.setCategory("SYSTEM");
        notificationRepo.save(n1);
    }

    private CustomerEntity createCustomer(String cid, String name, String mobile, String email, String addr, String city, String state, String pin, ConnectionType type) {
        CustomerEntity c = new CustomerEntity();
        c.setConsumerId(cid);
        c.setFullName(name);
        c.setMobile(mobile);
        c.setEmail(email);
        c.setAddress(addr);
        c.setCity(city);
        c.setState(state);
        c.setPinCode(pin);
        c.setConnectionType(type);
        return customerRepo.save(c);
    }
}
