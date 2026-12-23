package com.student.electricity.database;

import com.student.electricity.config.AppConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates all required SQLite tables and seeds default tariffs, settings, and sample academic data.
 */
public final class SchemaInitializer {
    private SchemaInitializer() {}

    public static void initializeSchema(Connection conn, boolean seedSampleData) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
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
                    connection_type TEXT NOT NULL CHECK(connection_type IN ('RESIDENTIAL', 'COMMERCIAL')),
                    registration_date TEXT NOT NULL
                );
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS meter_readings (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    customer_id INTEGER NOT NULL,
                    previous_reading INTEGER NOT NULL CHECK(previous_reading >= 0),
                    current_reading INTEGER NOT NULL CHECK(current_reading >= previous_reading),
                    units_consumed INTEGER NOT NULL CHECK(units_consumed >= 0),
                    reading_date TEXT NOT NULL,
                    billing_month TEXT NOT NULL,
                    notes TEXT,
                    UNIQUE(customer_id, billing_month),
                    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE
                );
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS bills (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    bill_number TEXT NOT NULL UNIQUE,
                    customer_id INTEGER NOT NULL,
                    meter_reading_id INTEGER,
                    previous_reading INTEGER NOT NULL,
                    current_reading INTEGER NOT NULL,
                    units_consumed INTEGER NOT NULL,
                    energy_charge REAL NOT NULL,
                    fixed_charge REAL NOT NULL,
                    electricity_duty REAL NOT NULL,
                    additional_charges REAL NOT NULL DEFAULT 0,
                    subsidy_discount REAL NOT NULL DEFAULT 0,
                    previous_outstanding REAL NOT NULL DEFAULT 0,
                    total_payable REAL NOT NULL,
                    paid_amount REAL NOT NULL DEFAULT 0,
                    status TEXT NOT NULL CHECK(status IN ('UNPAID', 'PARTIAL', 'PAID', 'CANCELLED')),
                    bill_date TEXT NOT NULL,
                    due_date TEXT NOT NULL,
                    billing_month TEXT NOT NULL,
                    slab_breakdown_json TEXT,
                    remarks TEXT,
                    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
                    FOREIGN KEY (meter_reading_id) REFERENCES meter_readings(id) ON DELETE SET NULL
                );
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS payments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    receipt_number TEXT NOT NULL UNIQUE,
                    bill_id INTEGER NOT NULL,
                    customer_id INTEGER NOT NULL,
                    amount_paid REAL NOT NULL CHECK(amount_paid > 0),
                    payment_date TEXT NOT NULL,
                    payment_method TEXT NOT NULL CHECK(payment_method IN ('CASH', 'UPI', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER')),
                    transaction_ref TEXT NOT NULL,
                    notes TEXT,
                    FOREIGN KEY (bill_id) REFERENCES bills(id) ON DELETE CASCADE,
                    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE
                );
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS tariffs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    connection_type TEXT NOT NULL UNIQUE CHECK(connection_type IN ('RESIDENTIAL', 'COMMERCIAL')),
                    slab1_limit INTEGER NOT NULL,
                    slab1_rate REAL NOT NULL,
                    slab2_limit INTEGER NOT NULL,
                    slab2_rate REAL NOT NULL,
                    slab3_limit INTEGER NOT NULL,
                    slab3_rate REAL NOT NULL,
                    slab4_rate REAL NOT NULL,
                    fixed_charge REAL NOT NULL,
                    duty_percent REAL NOT NULL,
                    default_additional_charge REAL NOT NULL DEFAULT 0,
                    subsidy_percent REAL NOT NULL DEFAULT 0
                );
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS app_settings (
                    setting_key TEXT PRIMARY KEY,
                    setting_value TEXT NOT NULL
                );
                """);
        }

        seedDefaultTariffs(conn);
        seedDefaultSettings(conn);
        if (seedSampleData && isTableEmpty(conn, "customers")) {
            seedSampleRecords(conn);
        }
    }

    private static boolean isTableEmpty(Connection conn, String tableName) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static void seedDefaultTariffs(Connection conn) throws SQLException {
        if (!isTableEmpty(conn, "tariffs")) {
            return;
        }
        String sql = """
            INSERT INTO tariffs (
                connection_type, slab1_limit, slab1_rate, slab2_limit, slab2_rate,
                slab3_limit, slab3_rate, slab4_rate, fixed_charge, duty_percent,
                default_additional_charge, subsidy_percent
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // Residential tariff
            ps.setString(1, "RESIDENTIAL");
            ps.setInt(2, 50);
            ps.setDouble(3, 4.00);
            ps.setInt(4, 100);
            ps.setDouble(5, 5.00);
            ps.setInt(6, 200);
            ps.setDouble(7, 6.50);
            ps.setDouble(8, 7.50);
            ps.setDouble(9, 75.00);
            ps.setDouble(10, 5.0);
            ps.setDouble(11, 15.00);
            ps.setDouble(12, 5.0);
            ps.executeUpdate();

            // Commercial tariff
            ps.setString(1, "COMMERCIAL");
            ps.setInt(2, 100);
            ps.setDouble(3, 6.50);
            ps.setInt(4, 250);
            ps.setDouble(5, 8.00);
            ps.setInt(6, 500);
            ps.setDouble(7, 9.50);
            ps.setDouble(8, 11.00);
            ps.setDouble(9, 250.00);
            ps.setDouble(10, 8.0);
            ps.setDouble(11, 50.00);
            ps.setDouble(12, 0.0);
            ps.executeUpdate();
        }
    }

    private static void seedDefaultSettings(Connection conn) throws SQLException {
        String sql = "INSERT OR IGNORE INTO app_settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            insertSetting(ps, "theme", AppConfig.DEFAULT_THEME);
            insertSetting(ps, "currency_symbol", AppConfig.DEFAULT_CURRENCY_SYMBOL);
            insertSetting(ps, "currency_code", AppConfig.DEFAULT_CURRENCY_CODE);
            insertSetting(ps, "utility_name", "Metro State Electricity Board (Academic)");
        }
    }

    private static void insertSetting(PreparedStatement ps, String key, String value) throws SQLException {
        ps.setString(1, key);
        ps.setString(2, value);
        ps.executeUpdate();
    }

    private static void seedSampleRecords(Connection conn) throws SQLException {
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                INSERT INTO customers (consumer_id, full_name, mobile, email, address, city, state, pin_code, connection_type, registration_date) VALUES
                ('EB-2026-0001', 'Aarav Sharma', '9876543210', 'aarav.sharma@example.com', '14 MG Road, Indiranagar', 'Bengaluru', 'Karnataka', '560038', 'RESIDENTIAL', '2026-07-10'),
                ('EB-2026-0002', 'Priya Nair', '9823456789', 'priya.nair@example.com', '22 Marine Drive', 'Kochi', 'Kerala', '682031', 'RESIDENTIAL', '2026-07-18'),
                ('EB-2026-0003', 'Vikram Tech Solutions', '9911223344', 'accounts@vikramtech.in', 'Plot 88 IT Park', 'Pune', 'Maharashtra', '411057', 'COMMERCIAL', '2026-08-05'),
                ('EB-2026-0004', 'Meera Deshmukh', '9765432109', 'meera.d@example.com', '9 Civil Lines', 'Nagpur', 'Maharashtra', '440001', 'RESIDENTIAL', '2026-08-22'),
                ('EB-2026-0005', 'Sunrise Cafe & Bakery', '9898989898', 'billing@sunrisecafe.in', '45 Park Street', 'Kolkata', 'West Bengal', '700016', 'COMMERCIAL', '2026-09-02');
                """);

            stmt.executeUpdate("""
                INSERT INTO meter_readings (customer_id, previous_reading, current_reading, units_consumed, reading_date, billing_month, notes) VALUES
                (1, 1200, 1420, 220, '2026-10-05', '2026-10', 'Routine monthly reading'),
                (1, 1420, 1680, 260, '2026-11-05', '2026-11', 'Routine monthly reading'),
                (1, 1680, 1890, 210, '2026-12-05', '2026-12', 'Winter reading'),
                (2, 850, 990, 140, '2026-10-06', '2026-10', 'Routine reading'),
                (2, 990, 1170, 180, '2026-11-06', '2026-11', 'Routine reading'),
                (2, 1170, 1345, 175, '2026-12-06', '2026-12', 'Routine reading'),
                (3, 5400, 6020, 620, '2026-10-07', '2026-10', 'Commercial 3-phase meter'),
                (3, 6020, 6700, 680, '2026-11-07', '2026-11', 'Commercial 3-phase meter'),
                (3, 6700, 7420, 720, '2026-12-07', '2026-12', 'Commercial 3-phase meter'),
                (4, 300, 410, 110, '2026-11-08', '2026-11', 'Routine reading'),
                (4, 410, 535, 125, '2026-12-08', '2026-12', 'Routine reading'),
                (5, 2100, 2480, 380, '2026-11-09', '2026-11', 'Commercial meter'),
                (5, 2480, 2910, 430, '2026-12-09', '2026-12', 'Commercial meter');
                """);

            stmt.executeUpdate("""
                INSERT INTO bills (bill_number, customer_id, meter_reading_id, previous_reading, current_reading, units_consumed,
                    energy_charge, fixed_charge, electricity_duty, additional_charges, subsidy_discount, previous_outstanding,
                    total_payable, paid_amount, status, bill_date, due_date, billing_month, slab_breakdown_json, remarks) VALUES
                ('BILL-202610-0001', 1, 1, 1200, 1420, 220, 1250.00, 75.00, 62.50, 15.00, 62.50, 0.0, 1340.00, 1340.00, 'PAID', '2026-10-06', '2026-10-21', '2026-10', 'First 50:50@4.00=200.00|Next 50:50@5.00=250.00|Next 100:100@6.50=650.00|Above 200:20@7.50=150.00', 'Paid in full'),
                ('BILL-202610-0002', 3, 7, 5400, 6020, 620, 5545.00, 250.00, 443.60, 50.00, 0.00, 0.0, 6288.60, 6288.60, 'PAID', '2026-10-08', '2026-10-23', '2026-10', 'First 100:100@6.50=650.00|Next 150:150@8.00=1200.00|Next 250:250@9.50=2375.00|Above 500:120@11.00=1320.00', 'Paid via Bank Transfer'),
                ('BILL-202611-0003', 1, 2, 1420, 1680, 260, 1550.00, 75.00, 77.50, 15.00, 77.50, 0.0, 1640.00, 1640.00, 'PAID', '2026-11-06', '2026-11-21', '2026-11', 'First 50:50@4.00=200.00|Next 50:50@5.00=250.00|Next 100:100@6.50=650.00|Above 200:60@7.50=450.00', 'Paid via UPI'),
                ('BILL-202611-0004', 2, 5, 990, 1170, 180, 970.00, 75.00, 48.50, 15.00, 48.50, 0.0, 1060.00, 500.00, 'PARTIAL', '2026-11-07', '2026-11-22', '2026-11', 'First 50:50@4.00=200.00|Next 50:50@5.00=250.00|Next 100:80@6.50=520.00', 'Partial payment received'),
                ('BILL-202611-0005', 3, 8, 6020, 6700, 680, 6205.00, 250.00, 496.40, 50.00, 0.00, 0.0, 7001.40, 7001.40, 'PAID', '2026-11-08', '2026-11-23', '2026-11', 'First 100:100@6.50=650.00|Next 150:150@8.00=1200.00|Next 250:250@9.50=2375.00|Above 500:180@11.00=1980.00', 'Paid in full'),
                ('BILL-202612-0006', 1, 3, 1680, 1890, 210, 1175.00, 75.00, 58.75, 15.00, 58.75, 0.0, 1265.00, 0.00, 'UNPAID', '2026-12-06', '2026-12-21', '2026-12', 'First 50:50@4.00=200.00|Next 50:50@5.00=250.00|Next 100:100@6.50=650.00|Above 200:10@7.50=75.00', 'December billing cycle'),
                ('BILL-202612-0007', 4, 11, 410, 535, 125, 612.50, 75.00, 30.63, 15.00, 30.63, 0.0, 702.50, 702.50, 'PAID', '2026-12-09', '2026-12-24', '2026-12', 'First 50:50@4.00=200.00|Next 50:50@5.00=250.00|Next 100:25@6.50=162.50', 'Paid via Debit Card'),
                ('BILL-202612-0008', 5, 13, 2480, 2910, 430, 3560.00, 250.00, 284.80, 50.00, 0.00, 0.0, 4144.80, 0.00, 'UNPAID', '2026-12-10', '2026-12-25', '2026-12', 'First 100:100@6.50=650.00|Next 150:150@8.00=1200.00|Next 250:180@9.50=1710.00', 'December commercial bill');
                """);

            stmt.executeUpdate("""
                INSERT INTO payments (receipt_number, bill_id, customer_id, amount_paid, payment_date, payment_method, transaction_ref, notes) VALUES
                ('RCPT-202610-0001', 1, 1, 1340.00, '2026-10-12', 'UPI', 'UPI-261012-8841', 'Recorded locally'),
                ('RCPT-202610-0002', 2, 3, 6288.60, '2026-10-15', 'BANK_TRANSFER', 'NEFT-261015-9920', 'Corporate transfer'),
                ('RCPT-202611-0003', 3, 1, 1640.00, '2026-11-11', 'UPI', 'UPI-261111-1104', 'Recorded locally'),
                ('RCPT-202611-0004', 4, 2, 500.00, '2026-11-14', 'CASH', 'CASH-261114-0045', 'Partial cash payment'),
                ('RCPT-202611-0005', 5, 3, 7001.40, '2026-11-18', 'CREDIT_CARD', 'CC-261118-5521', 'Recorded locally'),
                ('RCPT-202612-0006', 7, 4, 702.50, '2026-12-12', 'DEBIT_CARD', 'DC-261212-3319', 'Recorded locally');
                """);
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(prevAutoCommit);
        }
    }
}
