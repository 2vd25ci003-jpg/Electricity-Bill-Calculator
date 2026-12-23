package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.models.Tariff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class TariffRepository extends BaseRepository {

    public TariffRepository(DatabaseManager dbManager) {
        super(dbManager);
    }

    public Optional<Tariff> findByConnectionType(ConnectionType type) {
        String sql = "SELECT * FROM tariffs WHERE connection_type = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find tariff", ex);
        }
    }

    public void update(Tariff tariff) {
        String sql = """
            UPDATE tariffs
            SET slab1_limit = ?, slab1_rate = ?, slab2_limit = ?, slab2_rate = ?,
                slab3_limit = ?, slab3_rate = ?, slab4_rate = ?,
                fixed_charge = ?, duty_percent = ?, default_additional_charge = ?, subsidy_percent = ?
            WHERE connection_type = ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tariff.getSlab1Limit());
            ps.setDouble(2, tariff.getSlab1Rate());
            ps.setInt(3, tariff.getSlab2Limit());
            ps.setDouble(4, tariff.getSlab2Rate());
            ps.setInt(5, tariff.getSlab3Limit());
            ps.setDouble(6, tariff.getSlab3Rate());
            ps.setDouble(7, tariff.getSlab4Rate());
            ps.setDouble(8, tariff.getFixedCharge());
            ps.setDouble(9, tariff.getDutyPercent());
            ps.setDouble(10, tariff.getDefaultAdditionalCharge());
            ps.setDouble(11, tariff.getSubsidyPercent());
            ps.setString(12, tariff.getConnectionType().name());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw wrapSqlException("update tariff", ex);
        }
    }

    private Tariff mapRow(ResultSet rs) throws SQLException {
        Tariff t = new Tariff();
        t.setId(rs.getInt("id"));
        t.setConnectionType(ConnectionType.fromString(rs.getString("connection_type")));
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
