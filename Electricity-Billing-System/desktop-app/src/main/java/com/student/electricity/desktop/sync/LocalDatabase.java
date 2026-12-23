package com.student.electricity.desktop.sync;

import com.student.electricity.shared.models.*;
import com.student.electricity.shared.utilities.DateUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite offline database + pending sync queue for the JavaFX desktop application.
 */
public class LocalDatabase {
    private final Path dbPath;

    public LocalDatabase() {
        this(Paths.get(System.getProperty("user.dir"), "data", "desktop_offline.db"));
    }

    public LocalDatabase(Path dbPath) {
        this.dbPath = dbPath;
        init();
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath.toAbsolutePath());
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    private void init() {
        try {
            if (dbPath.getParent() != null) Files.createDirectories(dbPath.getParent());
            try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                st.execute("""
                    CREATE TABLE IF NOT EXISTS customers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        consumer_id TEXT NOT NULL UNIQUE,
                        full_name TEXT NOT NULL,
                        mobile TEXT NOT NULL,
                        email TEXT,
                        address TEXT NOT NULL,
                        city TEXT NOT NULL,
                        state TEXT NOT NULL,
                        pin_code TEXT NOT NULL,
                        connection_type TEXT NOT NULL,
                        registration_date TEXT NOT NULL,
                        updated_at INTEGER NOT NULL,
                        sync_status TEXT NOT NULL DEFAULT 'SYNCED'
                    );""");
                st.execute("""
                    CREATE TABLE IF NOT EXISTS meter_readings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        customer_id INTEGER NOT NULL,
                        previous_reading INTEGER NOT NULL,
                        current_reading INTEGER NOT NULL,
                        units_consumed INTEGER NOT NULL,
                        reading_date TEXT NOT NULL,
                        billing_month TEXT NOT NULL,
                        notes TEXT,
                        updated_at INTEGER NOT NULL,
                        UNIQUE(customer_id, billing_month)
                    );""");
                st.execute("""
                    CREATE TABLE IF NOT EXISTS bills (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        bill_number TEXT NOT NULL UNIQUE,
                        customer_id INTEGER NOT NULL,
                        customer_name TEXT NOT NULL,
                        consumer_id TEXT NOT NULL,
                        connection_type TEXT NOT NULL,
                        previous_reading INTEGER NOT NULL,
                        current_reading INTEGER NOT NULL,
                        units_consumed INTEGER NOT NULL,
                        energy_charge REAL NOT NULL,
                        fixed_charge REAL NOT NULL,
                        electricity_duty REAL NOT NULL,
                        additional_charges REAL NOT NULL,
                        subsidy_discount REAL NOT NULL,
                        previous_outstanding REAL NOT NULL,
                        total_payable REAL NOT NULL,
                        paid_amount REAL NOT NULL DEFAULT 0,
                        status TEXT NOT NULL,
                        bill_date TEXT NOT NULL,
                        due_date TEXT NOT NULL,
                        billing_month TEXT NOT NULL,
                        updated_at INTEGER NOT NULL
                    );""");
                st.execute("""
                    CREATE TABLE IF NOT EXISTS payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        receipt_number TEXT NOT NULL UNIQUE,
                        bill_id INTEGER NOT NULL,
                        bill_number TEXT NOT NULL,
                        customer_id INTEGER NOT NULL,
                        customer_name TEXT NOT NULL,
                        amount_paid REAL NOT NULL,
                        payment_date TEXT NOT NULL,
                        payment_method TEXT NOT NULL,
                        transaction_ref TEXT NOT NULL,
                        notes TEXT,
                        updated_at INTEGER NOT NULL
                    );""");
                st.execute("""
                    CREATE TABLE IF NOT EXISTS tariffs (
                        connection_type TEXT PRIMARY KEY,
                        slab1_limit INTEGER NOT NULL, slab1_rate REAL NOT NULL,
                        slab2_limit INTEGER NOT NULL, slab2_rate REAL NOT NULL,
                        slab3_limit INTEGER NOT NULL, slab3_rate REAL NOT NULL,
                        slab4_rate REAL NOT NULL,
                        fixed_charge REAL NOT NULL, duty_percent REAL NOT NULL,
                        default_additional_charge REAL NOT NULL, subsidy_percent REAL NOT NULL
                    );""");
                st.execute("""
                    CREATE TABLE IF NOT EXISTS sync_queue (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        entity_type TEXT NOT NULL,
                        local_entity_id INTEGER NOT NULL,
                        operation TEXT NOT NULL,
                        payload_json TEXT NOT NULL,
                        client_updated_at INTEGER NOT NULL,
                        retry_count INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'PENDING'
                    );""");
                seedDefaults(conn);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize local SQLite database", ex);
        }
    }

    private void seedDefaults(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM tariffs")) {
            if (rs.next() && rs.getInt(1) == 0) {
                st.executeUpdate("""
                    INSERT INTO tariffs VALUES
                    ('RESIDENTIAL', 50, 4.0, 100, 5.0, 200, 6.5, 7.5, 75.0, 5.0, 15.0, 5.0),
                    ('COMMERCIAL', 100, 6.5, 250, 8.0, 500, 9.5, 11.0, 250.0, 8.0, 50.0, 0.0);
                    """);
            }
        }
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM customers")) {
            if (rs.next() && rs.getInt(1) == 0) {
                long now = System.currentTimeMillis();
                st.executeUpdate("INSERT INTO customers (consumer_id, full_name, mobile, email, address, city, state, pin_code, connection_type, registration_date, updated_at, sync_status) VALUES " +
                        "('EB-2026-0001','Aarav Sharma','9876543210','aarav@example.com','14 MG Road','Bengaluru','Karnataka','560038','RESIDENTIAL','2026-10-01'," + now + ",'SYNCED')," +
                        "('EB-2026-0002','Vikram Tech Solutions','9911223344','accounts@vikramtech.in','Plot 88 IT Park','Pune','Maharashtra','411057','COMMERCIAL','2026-10-15'," + now + ",'SYNCED');");
                st.executeUpdate("INSERT INTO bills (bill_number, customer_id, customer_name, consumer_id, connection_type, previous_reading, current_reading, units_consumed, energy_charge, fixed_charge, electricity_duty, additional_charges, subsidy_discount, previous_outstanding, total_payable, paid_amount, status, bill_date, due_date, billing_month, updated_at) VALUES " +
                        "('BILL-202612-0001',1,'Aarav Sharma','EB-2026-0001','RESIDENTIAL',1680,1890,210,1175.0,75.0,58.75,15.0,58.75,0.0,1265.0,500.0,'PARTIAL','2026-12-06','2026-12-21','2026-12'," + now + ");");
                st.executeUpdate("INSERT INTO payments (receipt_number, bill_id, bill_number, customer_id, customer_name, amount_paid, payment_date, payment_method, transaction_ref, notes, updated_at) VALUES " +
                        "('RCPT-202612-0001',1,'BILL-202612-0001',1,'Aarav Sharma',500.0,'2026-12-10','UPI','UPI-261210-8841','Offline sample'," + now + ");");
            }
        }
    }

    public List<Customer> getAllCustomers() {
        List<Customer> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM customers ORDER BY id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Customer c = new Customer();
                c.setId(rs.getLong("id"));
                c.setConsumerId(rs.getString("consumer_id"));
                c.setFullName(rs.getString("full_name"));
                c.setMobile(rs.getString("mobile"));
                c.setEmail(rs.getString("email"));
                c.setAddress(rs.getString("address"));
                c.setCity(rs.getString("city"));
                c.setState(rs.getString("state"));
                c.setPinCode(rs.getString("pin_code"));
                c.setConnectionType(ConnectionType.fromString(rs.getString("connection_type")));
                c.setRegistrationDate(DateUtils.parseIso(rs.getString("registration_date")));
                c.setUpdatedAt(rs.getLong("updated_at"));
                c.setSyncStatus(SyncStatus.valueOf(rs.getString("sync_status")));
                list.add(c);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
        return list;
    }

    public Customer saveCustomerOffline(Customer c, String payloadJson) {
        try (Connection conn = getConnection()) {
            long now = System.currentTimeMillis();
            if (c.getConsumerId() == null || c.getConsumerId().isBlank()) {
                c.setConsumerId("EB-2026-" + String.format("%04d", getAllCustomers().size() + 10));
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO customers (consumer_id, full_name, mobile, email, address, city, state, pin_code, connection_type, registration_date, updated_at, sync_status) VALUES (?,?,?,?,?,?,?,?,?,?,?,'PENDING_CREATE')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, c.getConsumerId());
                ps.setString(2, c.getFullName());
                ps.setString(3, c.getMobile());
                ps.setString(4, c.getEmail());
                ps.setString(5, c.getAddress());
                ps.setString(6, c.getCity());
                ps.setString(7, c.getState());
                ps.setString(8, c.getPinCode());
                ps.setString(9, c.getConnectionType().name());
                ps.setString(10, DateUtils.formatIso(c.getRegistrationDate() != null ? c.getRegistrationDate() : LocalDate.now()));
                ps.setLong(11, now);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) c.setId(keys.getLong(1));
                }
            }
            try (PreparedStatement q = conn.prepareStatement(
                    "INSERT INTO sync_queue (entity_type, local_entity_id, operation, payload_json, client_updated_at, status) VALUES ('CUSTOMER', ?, 'CREATE', ?, ?, 'PENDING')")) {
                q.setLong(1, c.getId());
                q.setString(2, payloadJson);
                q.setLong(3, now);
                q.executeUpdate();
            }
            c.setUpdatedAt(now);
            c.setSyncStatus(SyncStatus.PENDING_CREATE);
            return c;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to save offline customer: " + ex.getMessage(), ex);
        }
    }

    public int getPendingSyncCount() {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sync_queue WHERE status = 'PENDING'")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            return 0;
        }
    }

    public Tariff getTariff(ConnectionType type) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM tariffs WHERE connection_type = ?")) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Tariff t = new Tariff();
                    t.setConnectionType(type);
                    t.setSlab1Limit(rs.getInt("slab1_limit"));
                    t.setSlab1Rate(rs.getDouble("slab1_rate"));
                    t.setSlab2Limit(rs.getInt("slab2_limit"));
                    t.setSlab2Rate(rs.getDouble("slab2_rate"));
                    t.setSlab3Limit(rs.getInt("slab3_limit"));
                    t.setSlab3Rate(rs.getDouble("slab3_rate"));
                    t.setSlab4Rate(rs.getDouble("slab4_rate"));
                    t.setFixedCharge(rs.getDouble("fixed_charge"));
                    t.setDutyPercent(rs.getDouble("duty_percent"));
                    t.setDefaultAdditionalCharge(rs.getDouble("default_additional_charge"));
                    t.setSubsidyPercent(rs.getDouble("subsidy_percent"));
                    return t;
                }
            }
        } catch (SQLException ignored) {
        }
        throw new IllegalStateException("Tariff not found for " + type);
    }

    public List<Bill> getAllBills() {
        List<Bill> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM bills ORDER BY id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Bill b = new Bill();
                b.setId(rs.getLong("id"));
                b.setBillNumber(rs.getString("bill_number"));
                b.setCustomerId(rs.getLong("customer_id"));
                b.setCustomerName(rs.getString("customer_name"));
                b.setConsumerId(rs.getString("consumer_id"));
                b.setConnectionType(ConnectionType.fromString(rs.getString("connection_type")));
                b.setPreviousReading(rs.getInt("previous_reading"));
                b.setCurrentReading(rs.getInt("current_reading"));
                b.setUnitsConsumed(rs.getInt("units_consumed"));
                b.setEnergyCharge(rs.getDouble("energy_charge"));
                b.setFixedCharge(rs.getDouble("fixed_charge"));
                b.setElectricityDuty(rs.getDouble("electricity_duty"));
                b.setAdditionalCharges(rs.getDouble("additional_charges"));
                b.setSubsidyDiscount(rs.getDouble("subsidy_discount"));
                b.setPreviousOutstanding(rs.getDouble("previous_outstanding"));
                b.setTotalPayable(rs.getDouble("total_payable"));
                b.setPaidAmount(rs.getDouble("paid_amount"));
                b.setStatus(BillStatus.fromString(rs.getString("status")));
                b.setBillDate(DateUtils.parseIso(rs.getString("bill_date")));
                b.setDueDate(DateUtils.parseIso(rs.getString("due_date")));
                b.setBillingMonth(rs.getString("billing_month"));
                list.add(b);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
        return list;
    }

    public void saveBill(Bill b) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO bills (bill_number, customer_id, customer_name, consumer_id, connection_type, previous_reading, current_reading, units_consumed, energy_charge, fixed_charge, electricity_duty, additional_charges, subsidy_discount, previous_outstanding, total_payable, paid_amount, status, bill_date, due_date, billing_month, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setString(1, b.getBillNumber());
            ps.setLong(2, b.getCustomerId());
            ps.setString(3, b.getCustomerName());
            ps.setString(4, b.getConsumerId());
            ps.setString(5, b.getConnectionType().name());
            ps.setInt(6, b.getPreviousReading());
            ps.setInt(7, b.getCurrentReading());
            ps.setInt(8, b.getUnitsConsumed());
            ps.setDouble(9, b.getEnergyCharge());
            ps.setDouble(10, b.getFixedCharge());
            ps.setDouble(11, b.getElectricityDuty());
            ps.setDouble(12, b.getAdditionalCharges());
            ps.setDouble(13, b.getSubsidyDiscount());
            ps.setDouble(14, b.getPreviousOutstanding());
            ps.setDouble(15, b.getTotalPayable());
            ps.setDouble(16, b.getPaidAmount());
            ps.setString(17, b.getStatus().name());
            ps.setString(18, DateUtils.formatIso(b.getBillDate()));
            ps.setString(19, DateUtils.formatIso(b.getDueDate()));
            ps.setString(20, b.getBillingMonth());
            ps.setLong(21, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to save bill: " + ex.getMessage(), ex);
        }
    }

    public List<Payment> getAllPayments() {
        List<Payment> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM payments ORDER BY id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Payment p = new Payment();
                p.setId(rs.getLong("id"));
                p.setReceiptNumber(rs.getString("receipt_number"));
                p.setBillId(rs.getLong("bill_id"));
                p.setBillNumber(rs.getString("bill_number"));
                p.setCustomerId(rs.getLong("customer_id"));
                p.setCustomerName(rs.getString("customer_name"));
                p.setAmountPaid(rs.getDouble("amount_paid"));
                p.setPaymentDate(DateUtils.parseIso(rs.getString("payment_date")));
                p.setPaymentMethod(PaymentMethod.fromString(rs.getString("payment_method")));
                p.setTransactionRef(rs.getString("transaction_ref"));
                p.setNotes(rs.getString("notes"));
                list.add(p);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
        return list;
    }

    public void recordPayment(Bill bill, double amount, PaymentMethod method, String ref) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                double newPaid = bill.getPaidAmount() + amount;
                BillStatus status = newPaid >= bill.getTotalPayable() - 0.01 ? BillStatus.PAID : BillStatus.PARTIAL;
                if (status == BillStatus.PAID) newPaid = bill.getTotalPayable();

                try (PreparedStatement upd = conn.prepareStatement("UPDATE bills SET paid_amount = ?, status = ?, updated_at = ? WHERE id = ?")) {
                    upd.setDouble(1, newPaid);
                    upd.setString(2, status.name());
                    upd.setLong(3, System.currentTimeMillis());
                    upd.setLong(4, bill.getId());
                    upd.executeUpdate();
                }

                String rcpt = "RCPT-" + LocalDate.now().toString().replace("-", "").substring(0, 6) + "-" + String.format("%04d", getAllPayments().size() + 1);
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO payments (receipt_number, bill_id, bill_number, customer_id, customer_name, amount_paid, payment_date, payment_method, transaction_ref, notes, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
                    ins.setString(1, rcpt);
                    ins.setLong(2, bill.getId());
                    ins.setString(3, bill.getBillNumber());
                    ins.setLong(4, bill.getCustomerId());
                    ins.setString(5, bill.getCustomerName());
                    ins.setDouble(6, amount);
                    ins.setString(7, DateUtils.formatIso(LocalDate.now()));
                    ins.setString(8, method.name());
                    ins.setString(9, ref);
                    ins.setString(10, "Recorded locally");
                    ins.setLong(11, System.currentTimeMillis());
                    ins.executeUpdate();
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Payment error: " + ex.getMessage(), ex);
        }
    }
}
