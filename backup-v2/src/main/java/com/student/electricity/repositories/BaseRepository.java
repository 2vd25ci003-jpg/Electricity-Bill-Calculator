package com.student.electricity.repositories;

import com.student.electricity.database.DatabaseManager;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Abstract base repository providing shared database access and exception handling.
 */
public abstract class BaseRepository {
    protected final DatabaseManager dbManager;

    protected BaseRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    protected Connection getConnection() throws SQLException {
        return dbManager.getConnection();
    }

    protected RuntimeException wrapSqlException(String operation, SQLException ex) {
        return new IllegalStateException("Database error during " + operation + ": " + ex.getMessage(), ex);
    }
}
