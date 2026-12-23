package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.Payment;
import com.student.electricity.models.PaymentMethod;
import com.student.electricity.utils.DateUtils;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaymentRepository extends BaseRepository {

    public PaymentRepository(DatabaseManager dbManager) {
        super(dbManager);
    }

    public Payment insertWithConnection(Connection conn, Payment payment) throws SQLException {
        String sql = """
            INSERT INTO payments (receipt_number, bill_id, customer_id, amount_paid, payment_date, payment_method, transaction_ref, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, payment.getReceiptNumber());
            ps.setInt(2, payment.getBillId());
            ps.setInt(3, payment.getCustomerId());
            ps.setDouble(4, payment.getAmountPaid());
            ps.setString(5, DateUtils.formatIso(payment.getPaymentDate()));
            ps.setString(6, payment.getPaymentMethod().name());
            ps.setString(7, payment.getTransactionRef());
            ps.setString(8, payment.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    payment.setId(keys.getInt(1));
                }
            }
            return payment;
        }
    }

    public List<Payment> findAll() {
        String sql = """
            SELECT p.*, b.bill_number, c.consumer_id, c.full_name
            FROM payments p
            JOIN bills b ON p.bill_id = b.id
            JOIN customers c ON p.customer_id = c.id
            ORDER BY p.payment_date DESC, p.id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Payment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw wrapSqlException("list payments", ex);
        }
    }

    public List<Payment> findRecent(int limit) {
        String sql = """
            SELECT p.*, b.bill_number, c.consumer_id, c.full_name
            FROM payments p
            JOIN bills b ON p.bill_id = b.id
            JOIN customers c ON p.customer_id = c.id
            ORDER BY p.payment_date DESC, p.id DESC
            LIMIT ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Payment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find recent payments", ex);
        }
    }

    public Optional<Payment> findById(int id) {
        String sql = """
            SELECT p.*, b.bill_number, c.consumer_id, c.full_name
            FROM payments p
            JOIN bills b ON p.bill_id = b.id
            JOIN customers c ON p.customer_id = c.id
            WHERE p.id = ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find payment by id", ex);
        }
    }

    public double sumTotalRevenue() {
        String sql = "SELECT COALESCE(SUM(amount_paid), 0) FROM payments";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        } catch (SQLException ex) {
            throw wrapSqlException("sum total revenue", ex);
        }
    }

    public int getNextSequenceNumber() {
        String seqSql = "SELECT seq + 1 FROM sqlite_sequence WHERE name = 'payments'";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(seqSql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ignored) {
        }
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 FROM payments";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 1;
        } catch (SQLException ex) {
            throw wrapSqlException("get next payment sequence", ex);
        }
    }

    private Payment mapRow(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setReceiptNumber(rs.getString("receipt_number"));
        p.setBillId(rs.getInt("bill_id"));
        p.setBillNumber(rs.getString("bill_number"));
        p.setCustomerId(rs.getInt("customer_id"));
        p.setConsumerId(rs.getString("consumer_id"));
        p.setCustomerName(rs.getString("full_name"));
        p.setAmountPaid(rs.getDouble("amount_paid"));
        p.setPaymentDate(DateUtils.parseIso(rs.getString("payment_date")));
        p.setPaymentMethod(PaymentMethod.fromString(rs.getString("payment_method")));
        p.setTransactionRef(rs.getString("transaction_ref"));
        p.setNotes(rs.getString("notes"));
        return p;
    }
}
