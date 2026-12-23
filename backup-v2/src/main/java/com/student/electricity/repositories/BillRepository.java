package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.Bill;
import com.student.electricity.models.BillSlabItem;
import com.student.electricity.models.BillStatus;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.utils.DateUtils;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BillRepository extends BaseRepository {

    public BillRepository(DatabaseManager dbManager) {
        super(dbManager);
    }

    public Bill insert(Bill bill) {
        return dbManager.executeInTransaction(conn -> insertWithConnection(conn, bill));
    }

    public Bill insertWithConnection(Connection conn, Bill bill) throws SQLException {
        String sql = """
            INSERT INTO bills (
                bill_number, customer_id, meter_reading_id, previous_reading, current_reading, units_consumed,
                energy_charge, fixed_charge, electricity_duty, additional_charges, subsidy_discount, previous_outstanding,
                total_payable, paid_amount, status, bill_date, due_date, billing_month, slab_breakdown_json, remarks
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, bill.getBillNumber());
            ps.setInt(2, bill.getCustomerId());
            if (bill.getMeterReadingId() != null) {
                ps.setInt(3, bill.getMeterReadingId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setInt(4, bill.getPreviousReading());
            ps.setInt(5, bill.getCurrentReading());
            ps.setInt(6, bill.getUnitsConsumed());
            ps.setDouble(7, bill.getEnergyCharge());
            ps.setDouble(8, bill.getFixedCharge());
            ps.setDouble(9, bill.getElectricityDuty());
            ps.setDouble(10, bill.getAdditionalCharges());
            ps.setDouble(11, bill.getSubsidyDiscount());
            ps.setDouble(12, bill.getPreviousOutstanding());
            ps.setDouble(13, bill.getTotalPayable());
            ps.setDouble(14, bill.getPaidAmount());
            ps.setString(15, bill.getStatus().name());
            ps.setString(16, DateUtils.formatIso(bill.getBillDate()));
            ps.setString(17, DateUtils.formatIso(bill.getDueDate()));
            ps.setString(18, bill.getBillingMonth());
            ps.setString(19, serializeSlabs(bill.getSlabItems()));
            ps.setString(20, bill.getRemarks());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    bill.setId(keys.getInt(1));
                }
            }
            return bill;
        }
    }

    public void updatePaymentProgress(Connection conn, int billId, double paidAmount, BillStatus status) throws SQLException {
        String sql = "UPDATE bills SET paid_amount = ?, status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, paidAmount);
            ps.setString(2, status.name());
            ps.setInt(3, billId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(int billId, BillStatus status, String remarks) {
        String sql = "UPDATE bills SET status = ?, remarks = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, remarks);
            ps.setInt(3, billId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw wrapSqlException("update bill status", ex);
        }
    }

    public Optional<Bill> findById(int id) {
        String sql = """
            SELECT b.*, c.consumer_id, c.full_name, c.connection_type
            FROM bills b
            JOIN customers c ON b.customer_id = c.id
            WHERE b.id = ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find bill by id", ex);
        }
    }

    public List<Bill> findAll() {
        String sql = """
            SELECT b.*, c.consumer_id, c.full_name, c.connection_type
            FROM bills b
            JOIN customers c ON b.customer_id = c.id
            ORDER BY b.bill_date DESC, b.id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Bill> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw wrapSqlException("list bills", ex);
        }
    }

    public List<Bill> findUnpaidOrPartial() {
        String sql = """
            SELECT b.*, c.consumer_id, c.full_name, c.connection_type
            FROM bills b
            JOIN customers c ON b.customer_id = c.id
            WHERE b.status IN ('UNPAID', 'PARTIAL')
            ORDER BY b.bill_date DESC, b.id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Bill> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw wrapSqlException("list unpaid bills", ex);
        }
    }

    public double sumOutstandingForCustomer(int customerId) {
        String sql = """
            SELECT COALESCE(SUM(total_payable - paid_amount), 0)
            FROM bills
            WHERE customer_id = ? AND status IN ('UNPAID', 'PARTIAL')
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(0.0, rs.getDouble(1)) : 0.0;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("sum customer outstanding", ex);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM bills WHERE status != 'CANCELLED'";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw wrapSqlException("count bills", ex);
        }
    }

    public double sumTotalPending() {
        String sql = "SELECT COALESCE(SUM(total_payable - paid_amount), 0) FROM bills WHERE status IN ('UNPAID', 'PARTIAL')";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? Math.max(0.0, rs.getDouble(1)) : 0.0;
        } catch (SQLException ex) {
            throw wrapSqlException("sum pending payments", ex);
        }
    }

    public boolean existsActiveBillForReading(int meterReadingId) {
        String sql = "SELECT COUNT(*) FROM bills WHERE meter_reading_id = ? AND status != 'CANCELLED'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, meterReadingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("check duplicate bill for meter reading", ex);
        }
    }

    public int getNextSequenceNumber() {
        String seqSql = "SELECT seq + 1 FROM sqlite_sequence WHERE name = 'bills'";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(seqSql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ignored) {
        }
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 FROM bills";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 1;
        } catch (SQLException ex) {
            throw wrapSqlException("get next bill sequence", ex);
        }
    }

    private Bill mapRow(ResultSet rs) throws SQLException {
        Bill b = new Bill();
        b.setId(rs.getInt("id"));
        b.setBillNumber(rs.getString("bill_number"));
        b.setCustomerId(rs.getInt("customer_id"));
        b.setConsumerId(rs.getString("consumer_id"));
        b.setCustomerName(rs.getString("full_name"));
        b.setConnectionType(ConnectionType.fromString(rs.getString("connection_type")));
        int mrId = rs.getInt("meter_reading_id");
        b.setMeterReadingId(rs.wasNull() ? null : mrId);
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
        String json = rs.getString("slab_breakdown_json");
        b.setSlabBreakdownJson(json);
        b.setSlabItems(deserializeSlabs(json));
        b.setRemarks(rs.getString("remarks"));
        return b;
    }

    public static String serializeSlabs(List<BillSlabItem> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            BillSlabItem item = items.get(i);
            if (i > 0) sb.append('|');
            sb.append(item.description()).append(':')
              .append(item.units()).append('@')
              .append(item.rate()).append('=')
              .append(item.amount());
        }
        return sb.toString();
    }

    public static List<BillSlabItem> deserializeSlabs(String serialized) {
        List<BillSlabItem> items = new ArrayList<>();
        if (serialized == null || serialized.isBlank()) return items;
        for (String part : serialized.split("\\|")) {
            try {
                int colon = part.indexOf(':');
                int at = part.indexOf('@');
                int eq = part.indexOf('=');
                if (colon > 0 && at > colon && eq > at) {
                    String desc = part.substring(0, colon);
                    int units = Integer.parseInt(part.substring(colon + 1, at));
                    double rate = Double.parseDouble(part.substring(at + 1, eq));
                    double amount = Double.parseDouble(part.substring(eq + 1));
                    items.add(new BillSlabItem(desc, units, rate, amount));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return items;
    }
}
