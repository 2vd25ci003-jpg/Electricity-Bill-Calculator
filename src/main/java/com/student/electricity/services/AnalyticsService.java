package com.student.electricity.services;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.DashboardStats;
import com.student.electricity.repositories.BillRepository;
import com.student.electricity.repositories.CustomerRepository;
import com.student.electricity.repositories.PaymentRepository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public class AnalyticsService {
    private final DatabaseManager dbManager;
    private final CustomerRepository customerRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;

    public AnalyticsService(
            DatabaseManager dbManager,
            CustomerRepository customerRepository,
            BillRepository billRepository,
            PaymentRepository paymentRepository
    ) {
        this.dbManager = dbManager;
        this.customerRepository = customerRepository;
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
    }

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        stats.setTotalCustomers(customerRepository.countAll());
        stats.setTotalBills(billRepository.countAll());
        stats.setTotalRevenue(paymentRepository.sumTotalRevenue());
        stats.setPendingPayments(billRepository.sumTotalPending());
        stats.setMonthlyConsumption(getLatestMonthConsumption());
        return stats;
    }

    private int getLatestMonthConsumption() {
        String sql = """
            SELECT COALESCE(SUM(units_consumed), 0)
            FROM meter_readings
            WHERE billing_month = (SELECT MAX(billing_month) FROM meter_readings)
            """;
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            return 0;
        }
    }

    public Map<String, Double> getMonthlyRevenue() {
        String sql = """
            SELECT substr(payment_date, 1, 7) AS ym, COALESCE(SUM(amount_paid), 0) AS total
            FROM payments
            GROUP BY ym
            ORDER BY ym ASC
            """;
        Map<String, Double> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("ym"), rs.getDouble("total"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load monthly revenue", ex);
        }
        return map;
    }

    public Map<String, Integer> getMonthlyConsumption() {
        String sql = """
            SELECT billing_month, COALESCE(SUM(units_consumed), 0) AS units
            FROM meter_readings
            GROUP BY billing_month
            ORDER BY billing_month ASC
            """;
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("billing_month"), rs.getInt("units"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load monthly consumption", ex);
        }
        return map;
    }

    public Map<String, Double> getPaymentMethodBreakdown() {
        String sql = """
            SELECT payment_method, COALESCE(SUM(amount_paid), 0) AS total
            FROM payments
            GROUP BY payment_method
            """;
        Map<String, Double> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("payment_method"), rs.getDouble("total"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load payment statistics", ex);
        }
        return map;
    }

    public Map<String, Integer> getCustomerTypeBreakdown() {
        String sql = "SELECT connection_type, COUNT(*) AS cnt FROM customers GROUP BY connection_type";
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("connection_type"), rs.getInt("cnt"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load customer statistics", ex);
        }
        return map;
    }

    public Map<String, Integer> getConsumptionByConnectionType() {
        String sql = """
            SELECT c.connection_type, COALESCE(SUM(b.units_consumed), 0) AS units
            FROM bills b
            JOIN customers c ON b.customer_id = c.id
            WHERE b.status != 'CANCELLED'
            GROUP BY c.connection_type
            """;
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("connection_type"), rs.getInt("units"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load residential vs commercial consumption", ex);
        }
        return map;
    }

    public Map<String, Double> getOutstandingByStatus() {
        String sql = """
            SELECT status, COALESCE(SUM(CASE WHEN status = 'PAID' THEN paid_amount ELSE (total_payable - paid_amount) END), 0) AS amt
            FROM bills
            WHERE status != 'CANCELLED'
            GROUP BY status
            """;
        Map<String, Double> map = new LinkedHashMap<>();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("status"), rs.getDouble("amt"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load outstanding analysis", ex);
        }
        return map;
    }
}
