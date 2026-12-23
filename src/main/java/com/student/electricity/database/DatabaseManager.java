package com.student.electricity.database;

import com.student.electricity.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite JDBC connections, schema initialization, transactions, and backup/restore.
 */
public class DatabaseManager {
    private static DatabaseManager instance;
    private final Path databasePath;

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath;
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager(AppConfig.getDefaultDatabasePath());
            instance.initialize(true);
        }
        return instance;
    }

    public void initialize(boolean seedSampleData) {
        try {
            Path parent = databasePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Connection conn = getConnection()) {
                SchemaInitializer.initializeSchema(conn, seedSampleData);
            }
        } catch (IOException | SQLException ex) {
            throw new IllegalStateException("Failed to initialize SQLite database at " + databasePath, ex);
        }
    }

    public Connection getConnection() throws SQLException {
        String url = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        Connection conn = DriverManager.getConnection(url);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public <T> T executeInTransaction(TransactionCallback<T> callback) {
        try (Connection conn = getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = callback.execute(conn);
                conn.commit();
                return result;
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new IllegalStateException("Transaction failed: " + ex.getMessage(), ex);
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Database connection error: " + ex.getMessage(), ex);
        }
    }

    public void backupDatabase(Path destination) throws IOException, SQLException {
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        Files.deleteIfExists(destination);
        String escaped = destination.toAbsolutePath().toString().replace("'", "''");
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("VACUUM INTO '" + escaped + "';");
        }
    }

    public void restoreDatabase(Path source) throws IOException, SQLException {
        if (source == null || !Files.exists(source)) {
            throw new IllegalArgumentException("Backup file does not exist.");
        }
        if (Files.size(source) < 100) {
            throw new IllegalArgumentException("Selected file is not a valid SQLite database.");
        }
        byte[] header = new byte[16];
        try (var in = Files.newInputStream(source)) {
            int read = in.read(header);
            String magic = new String(header, 0, Math.max(0, read), java.nio.charset.StandardCharsets.US_ASCII);
            if (!magic.startsWith("SQLite format 3")) {
                throw new IllegalArgumentException("Selected file is not a valid SQLite database (invalid header).");
            }
        }
        Path parent = databasePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.deleteIfExists(Path.of(databasePath.toString() + "-wal"));
        Files.deleteIfExists(Path.of(databasePath.toString() + "-shm"));
        Files.copy(source, databasePath, StandardCopyOption.REPLACE_EXISTING);
        try (Connection conn = getConnection()) {
            SchemaInitializer.initializeSchema(conn, false);
        }
    }

    @FunctionalInterface
    public interface TransactionCallback<T> {
        T execute(Connection conn) throws Exception;
    }
}
