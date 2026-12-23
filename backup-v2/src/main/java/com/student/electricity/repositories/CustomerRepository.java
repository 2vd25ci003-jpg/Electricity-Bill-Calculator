package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.models.Customer;
import com.student.electricity.utils.DateUtils;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerRepository extends BaseRepository {

    public CustomerRepository(DatabaseManager dbManager) {
        super(dbManager);
    }

    public Customer insert(Customer customer) {
        String sql = """
            INSERT INTO customers (consumer_id, full_name, mobile, email, address, city, state, pin_code, connection_type, registration_date)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getConsumerId());
            ps.setString(2, customer.getFullName());
            ps.setString(3, customer.getMobile());
            ps.setString(4, customer.getEmail());
            ps.setString(5, customer.getAddress());
            ps.setString(6, customer.getCity());
            ps.setString(7, customer.getState());
            ps.setString(8, customer.getPinCode());
            ps.setString(9, customer.getConnectionType().name());
            ps.setString(10, DateUtils.formatIso(customer.getRegistrationDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    customer.setId(keys.getInt(1));
                }
            }
            return customer;
        } catch (SQLException ex) {
            throw wrapSqlException("insert customer", ex);
        }
    }

    public void update(Customer customer) {
        String sql = """
            UPDATE customers
            SET full_name = ?, mobile = ?, email = ?, address = ?, city = ?, state = ?, pin_code = ?, connection_type = ?, registration_date = ?
            WHERE id = ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getMobile());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getAddress());
            ps.setString(5, customer.getCity());
            ps.setString(6, customer.getState());
            ps.setString(7, customer.getPinCode());
            ps.setString(8, customer.getConnectionType().name());
            ps.setString(9, DateUtils.formatIso(customer.getRegistrationDate()));
            ps.setInt(10, customer.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw wrapSqlException("update customer", ex);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM customers WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw wrapSqlException("delete customer", ex);
        }
    }

    public Optional<Customer> findById(int id) {
        String sql = "SELECT * FROM customers WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find customer by id", ex);
        }
    }

    public List<Customer> findAll() {
        String sql = "SELECT * FROM customers ORDER BY id DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Customer> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw wrapSqlException("list customers", ex);
        }
    }

    public List<Customer> search(String query) {
        String like = "%" + (query == null ? "" : query.trim()) + "%";
        String sql = """
            SELECT * FROM customers
            WHERE consumer_id LIKE ? OR full_name LIKE ? OR mobile LIKE ? OR city LIKE ? OR email LIKE ?
            ORDER BY id DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Customer> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("search customers", ex);
        }
    }

    public List<Customer> findRecent(int limit) {
        String sql = "SELECT * FROM customers ORDER BY id DESC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Customer> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw wrapSqlException("find recent customers", ex);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM customers";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw wrapSqlException("count customers", ex);
        }
    }

    public int getNextSequenceNumber() {
        String seqSql = "SELECT seq + 1 FROM sqlite_sequence WHERE name = 'customers'";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(seqSql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ignored) {
        }
        String fallbackSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM customers";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(fallbackSql)) {
            return rs.next() ? rs.getInt(1) : 1;
        } catch (SQLException ex) {
            throw wrapSqlException("get next customer sequence", ex);
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setId(rs.getInt("id"));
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
        return c;
    }
}
