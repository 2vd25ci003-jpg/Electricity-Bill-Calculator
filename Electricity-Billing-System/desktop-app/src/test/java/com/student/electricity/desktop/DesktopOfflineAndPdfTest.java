package com.student.electricity.desktop;

import com.student.electricity.desktop.sync.DesktopPdfAndCsvService;
import com.student.electricity.desktop.sync.LocalDatabase;
import com.student.electricity.shared.models.Bill;
import com.student.electricity.shared.models.Customer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DesktopOfflineAndPdfTest {

    @TempDir
    Path tempDir;

    @Test
    void testLocalDatabaseAndPdfCsvExports() throws Exception {
        LocalDatabase db = new LocalDatabase(tempDir.resolve("desktop_test.db"));
        assertFalse(db.getAllCustomers().isEmpty());
        assertFalse(db.getAllBills().isEmpty());

        Customer c = new Customer();
        c.setFullName("Offline Desktop User");
        c.setMobile("9876543210");
        c.setAddress("10 Main St");
        c.setCity("Delhi");
        c.setState("Delhi");
        c.setPinCode("110001");
        db.saveCustomerOffline(c, "{}");
        assertEquals(1, db.getPendingSyncCount());

        DesktopPdfAndCsvService svc = new DesktopPdfAndCsvService();
        Bill b = db.getAllBills().get(0);
        Path pdf = svc.exportBillPdf(b, tempDir.resolve("bill.pdf"));
        Path csv = svc.exportBillsCsv(db.getAllBills(), tempDir.resolve("bills.csv"));
        assertTrue(Files.exists(pdf) && Files.size(pdf) > 500);
        assertTrue(Files.exists(csv) && Files.size(csv) > 50);
    }
}
