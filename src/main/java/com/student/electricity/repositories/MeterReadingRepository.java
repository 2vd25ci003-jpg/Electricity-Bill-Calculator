package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.MeterReading;
import com.student.electricity.utils.DateUtils;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MeterReadingRepository extends BaseRepository {

    public MeterReadingRepository(DatabaseManager dbManager) {
        super(dbManager);
    }

    public MeterReading insert(MeterReading reading) {
        String sql = """
            INSERT INTO meter_readings (customer_id, previous_reading, current_reading, units_consumed, reading_date, billing_month, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, reading.getCustomerId());
            ps.setInt(2, reading.getPreviousReading());
            ps.setInt(3, reading.getCurrentReading());
            ps.setInt(4, reading.getUnitsConsumed());
            ps.setString(5, DateUtils.formatIso(reading.getReadingDate()));
            ps.setString(6, reading.getBillingMonth());
            ps.setString(7, reading.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    reading.setId(keys.getInt(1));
                }
            }
            return reading;
        } catch (SQLException ex) {
            throw wrapSqlException("insert meter reading", ex);
        }
    }

    public boolean existsForCustomerAndMonth(int customerId, String billingMonth) {
        String sql = "SELECT COUNT(*) FROM meter_readings WHERE customer_id = ? AND billing_month = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setString(2, billingMonth);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("check duplicate meter reading", ex);
        }
    }

    public Optional<MeterReading> findLatestByCustomerId(int customerId) {
        String sql = """
            SELECT mr.*, c.consumer_id, c.full_name
            FROM meter_readings mr
            JOIN customers c ON mr.customer_id = c.id
            WHERE mr.customer_id = ?
            ORDER BY mr.billing_month DESC, mr.id DESC
            LIMIT 1
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find latest meter reading", ex);
        }
    }

    public List<MeterReading> findAll() {
        String sql = """
            SELECT mr.*, c.consumer_id, c.full_name
            FROM meter_readings mr
            JOIN customers c ON mr.customer_id = c.id
            ORDER BY mr.reading_date DESC, mr.id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MeterReading> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw wrapSqlException("list meter readings", ex);
        }
    }

    public List<MeterReading> findByCustomerId(int customerId) {
        String sql = """
            SELECT mr.*, c.consumer_id, c.full_name
            FROM meter_readings mr
            JOIN customers c ON mr.customer_id = c.id
            WHERE mr.customer_id = ?
            ORDER BY mr.billing_month DESC, mr.id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MeterReading> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("list customer meter readings", ex);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM meter_readings WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw wrapSqlException("delete meter reading", ex);
        }
    }

    private MeterReading mapRow(ResultSet rs) throws SQLException {
        MeterReading r = new MeterReading();
        r.setId(rs.getInt("id"));
        r.setCustomerId(rs.getInt("customer_id"));
        r.setConsumerId(rs.getString("consumer_id"));
        r.setCustomerName(rs.getString("full_name"));
        r.setPreviousReading(rs.getInt("previous_reading"));
        r.setCurrentReading(rs.getInt("current_reading"));
        r.setUnitsConsumed(rs.getInt("units_consumed"));
        r.setReadingDate(DateUtils.parseIso(rs.getString("reading_date")));
        r.setBillingMonth(rs.getString("billing_month"));
        r.setNotes(rs.getString("notes"));
        return r;
    }
}
