package com.student.electricity;

import com.student.electricity.controllers.AppController;
import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.*;
import com.student.electricity.pdf.PdfReportService;
import com.student.electricity.services.BillingEngine;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ElectricityBillingSystemTest {

    @TempDir
    static Path tempDir;

    private static Path dbPath;
    private static DatabaseManager dbManager;
    private static AppController controller;

    @BeforeAll
    static void setupDatabase() {
        dbPath = tempDir.resolve("test_ebms.db");
        dbManager = new DatabaseManager(dbPath);
        dbManager.initialize(false);
        controller = new AppController(dbManager);
    }

    @Test
    @Order(1)
    void testCustomerCrudAndValidation() {
        Customer c = new Customer();
        c.setFullName("Rohan Verma");
        c.setMobile("9876543210");
        c.setEmail("rohan@example.com");
        c.setAddress("120 Lake View");
        c.setCity("Jaipur");
        c.setState("Rajasthan");
        c.setPinCode("302001");
        c.setConnectionType(ConnectionType.RESIDENTIAL);
        c.setRegistrationDate(LocalDate.of(2026, 12, 1));

        Customer saved = controller.getCustomerService().createCustomer(c);
        assertTrue(saved.getId() > 0);
        assertTrue(saved.getConsumerId().startsWith("EB-"));

        // Search & Update
        List<Customer> found = controller.getCustomerService().searchCustomers("Rohan");
        assertEquals(1, found.size());

        saved.setCity("Udaipur");
        controller.getCustomerService().updateCustomer(saved);
        assertEquals("Udaipur", controller.getCustomerService().findById(saved.getId()).orElseThrow().getCity());

        // Validation check
        Customer invalid = new Customer();
        invalid.setFullName("Bad Mobile");
        invalid.setMobile("123");
        invalid.setAddress("Addr");
        invalid.setCity("City");
        invalid.setState("State");
        invalid.setPinCode("123456");
        assertThrows(IllegalArgumentException.class, () -> controller.getCustomerService().createCustomer(invalid));
    }

    @Test
    @Order(2)
    void testMeterReadingCalculationAndDuplicatePrevention() {
        Customer customer = controller.getCustomerService().getAllCustomers().get(0);

        MeterReading r1 = new MeterReading();
        r1.setCustomerId(customer.getId());
        r1.setPreviousReading(100);
        r1.setCurrentReading(350);
        r1.setBillingMonth("2026-11");
        r1.setReadingDate(LocalDate.of(2026, 11, 5));

        MeterReading saved = controller.getMeterReadingService().recordReading(r1);
        assertEquals(250, saved.getUnitsConsumed());
        assertEquals(350, controller.getMeterReadingService().getSuggestedPreviousReading(customer.getId()));

        // Duplicate reading for same customer + billing month must fail
        MeterReading dup = new MeterReading();
        dup.setCustomerId(customer.getId());
        dup.setPreviousReading(350);
        dup.setCurrentReading(400);
        dup.setBillingMonth("2026-11");
        assertThrows(IllegalStateException.class, () -> controller.getMeterReadingService().recordReading(dup));
    }

    @Test
    @Order(3)
    void testProgressiveSlabCalculationsResidentialAndCommercial() {
        Tariff res = controller.getSettingsService().getTariff(ConnectionType.RESIDENTIAL);
        // 250 units: 50*4 (200) + 50*5 (250) + 100*6.5 (650) + 50*7.5 (375) = 1475.00
        BillingEngine.CalculationOutput out = controller.getBillingEngine().calculate(0, 250, res, 15.0, 0.0, 100.0);
        assertEquals(250, out.unitsConsumed());
        assertEquals(1475.00, out.energyCharge(), 0.01);
        assertEquals(75.00, out.fixedCharge(), 0.01);
        assertEquals(73.75, out.electricityDuty(), 0.01);
        assertEquals(73.75, out.subsidyDiscount(), 0.01);
        assertEquals(100.00, out.previousOutstanding(), 0.01);
        // 1475 + 75 + 73.75 + 15 - 73.75 + 100 = 1665.00
        assertEquals(1665.00, out.totalPayable(), 0.01);

        Tariff com = controller.getSettingsService().getTariff(ConnectionType.COMMERCIAL);
        BillingEngine.CalculationOutput comOut = controller.getBillingEngine().calculate(100, 200, com, 0.0, 0.0, 0.0);
        assertEquals(100, comOut.unitsConsumed());
        assertEquals(650.00, comOut.energyCharge(), 0.01);
        assertEquals(250.00, comOut.fixedCharge(), 0.01);
    }

    @Test
    @Order(4)
    void testBillGenerationPartialAndFullPaymentsAndCancellation() {
        Customer customer = controller.getCustomerService().getAllCustomers().get(0);
        MeterReading mr = controller.getMeterReadingService().getLatestReading(customer.getId()).orElseThrow();

        Bill bill = controller.getBillingService().generateBill(
                customer.getId(), mr.getId(), mr.getPreviousReading(), mr.getCurrentReading(),
                mr.getBillingMonth(), 15.0, 0.0, false, "Unit test bill");
        assertTrue(bill.getBillNumber().startsWith("BILL-"));
        assertEquals(BillStatus.UNPAID, bill.getStatus());

        // Partial payment
        Payment p1 = controller.getPaymentService().recordPayment(
                bill.getId(), 500.0, PaymentMethod.UPI, null, "First installment");
        assertTrue(p1.getReceiptNumber().startsWith("RCPT-"));

        Bill afterPartial = controller.getBillingService().findById(bill.getId()).orElseThrow();
        assertEquals(BillStatus.PARTIAL, afterPartial.getStatus());
        assertEquals(500.0, afterPartial.getPaidAmount(), 0.01);

        // Cannot cancel bill with payments
        assertThrows(IllegalStateException.class, () -> controller.getBillingService().cancelBill(bill.getId(), "Test"));

        // Full remaining payment
        double remaining = afterPartial.getRemainingBalance();
        controller.getPaymentService().recordPayment(bill.getId(), remaining, PaymentMethod.CASH, null, "Final");
        Bill afterFull = controller.getBillingService().findById(bill.getId()).orElseThrow();
        assertEquals(BillStatus.PAID, afterFull.getStatus());
        assertEquals(0.0, afterFull.getRemainingBalance(), 0.01);

        // Generate another bill and cancel it cleanly
        Bill cancelable = controller.getBillingService().generateBill(
                customer.getId(), null, 350, 420, "2026-12", 0.0, 0.0, false, "To cancel");
        controller.getBillingService().cancelBill(cancelable.getId(), "Duplicate entry");
        assertEquals(BillStatus.CANCELLED, controller.getBillingService().findById(cancelable.getId()).orElseThrow().getStatus());
    }

    @Test
    @Order(5)
    void testPdfGenerationForBillAndReceipt() throws Exception {
        PdfReportService pdfService = new PdfReportService();
        Customer customer = controller.getCustomerService().getAllCustomers().get(0);
        Bill bill = controller.getBillingService().getAllBills().get(0);
        Payment payment = controller.getPaymentService().getAllPayments().get(0);

        Path billPdf = pdfService.generateBillPdf(bill, customer, "Test Utility", tempDir.resolve("bill.pdf"));
        Path rcptPdf = pdfService.generateReceiptPdf(payment, bill, "Test Utility", tempDir.resolve("receipt.pdf"));

        assertTrue(Files.exists(billPdf) && Files.size(billPdf) > 1000);
        assertTrue(Files.exists(rcptPdf) && Files.size(rcptPdf) > 1000);
    }

    @Test
    @Order(6)
    void testDatabasePersistenceRestartAndBackupRestore() throws Exception {
        Path backupFile = tempDir.resolve("backup.db");
        controller.getSettingsService().backupDatabase(backupFile);
        assertTrue(Files.exists(backupFile) && Files.size(backupFile) > 1000);

        // Simulate application restart by creating a new DatabaseManager & AppController on the same DB file
        DatabaseManager restartedDb = new DatabaseManager(dbPath);
        restartedDb.initialize(false);
        AppController restartedController = new AppController(restartedDb);

        assertEquals(1, restartedController.getCustomerService().getAllCustomers().size());
        assertFalse(restartedController.getBillingService().getAllBills().isEmpty());
        assertFalse(restartedController.getPaymentService().getAllPayments().isEmpty());

        // Delete customer and restore from backup
        int custId = restartedController.getCustomerService().getAllCustomers().get(0).getId();
        restartedController.getCustomerService().deleteCustomer(custId);
        assertEquals(0, restartedController.getCustomerService().getAllCustomers().size());

        restartedController.getSettingsService().restoreDatabase(backupFile);
        assertEquals(1, restartedController.getCustomerService().getAllCustomers().size());
    }

    @Test
    @Order(7)
    void testEdgeCasesAndBugFixes() throws Exception {
        // 1. Reject NaN / Infinity in billing, payment, and tariff settings
        Tariff res = controller.getSettingsService().getTariff(ConnectionType.RESIDENTIAL);
        assertThrows(IllegalArgumentException.class,
                () -> controller.getBillingEngine().calculate(0, 100, res, Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> controller.getPaymentService().recordPayment(1, Double.POSITIVE_INFINITY, PaymentMethod.CASH, null, ""));

        // 2. Prevent duplicate active bill for the same meter reading
        Customer customer = controller.getCustomerService().getAllCustomers().get(0);
        MeterReading mr = controller.getMeterReadingService().getLatestReading(customer.getId()).orElseThrow();
        assertThrows(IllegalStateException.class, () -> controller.getBillingService().generateBill(
                customer.getId(), mr.getId(), mr.getPreviousReading(), mr.getCurrentReading(),
                mr.getBillingMonth(), 0.0, 0.0, false, "Duplicate bill attempt"));

        // 3. Reject non-SQLite file during database restore
        Path fakeBackup = tempDir.resolve("not_sqlite.db");
        Files.writeString(fakeBackup, "This is definitely not a SQLite database file, even if it is over 100 bytes long................................");
        assertThrows(IllegalArgumentException.class, () -> controller.getSettingsService().restoreDatabase(fakeBackup));

        // 4. Sequence number monotonicity after deleting latest customer
        Customer tempCust = new Customer();
        tempCust.setFullName("Temp User");
        tempCust.setMobile("9123456789");
        tempCust.setAddress("1 Test Way");
        tempCust.setCity("Pune");
        tempCust.setState("MH");
        tempCust.setPinCode("411001");
        tempCust.setConnectionType(ConnectionType.RESIDENTIAL);
        Customer created = controller.getCustomerService().createCustomer(tempCust);
        String firstGeneratedId = created.getConsumerId();
        controller.getCustomerService().deleteCustomer(created.getId());

        String nextId = controller.getCustomerService().generateConsumerId();
        assertNotEquals(firstGeneratedId, nextId);
    }
}
