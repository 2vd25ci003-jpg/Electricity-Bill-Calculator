package com.student.electricity.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Application-wide constants and configuration defaults.
 */
public final class AppConfig {
    private AppConfig() {}

    public static final String APP_NAME = "Electricity Billing Management System";
    public static final String APP_SHORT_NAME = "EBMS";
    public static final String APP_VERSION = "2.0.0";
    public static final String ACADEMIC_NOTE =
            "Offline Academic Project • Local SQLite Storage • Simulated Payment Recording";

    public static final String DATA_DIR_NAME = "data";
    public static final String DB_FILE_NAME = "electricity_billing.db";
    public static final String BACKUP_DIR_NAME = "backups";
    public static final String EXPORT_DIR_NAME = "exports";

    public static final String DEFAULT_CURRENCY_SYMBOL = "₹";
    public static final String DEFAULT_CURRENCY_CODE = "INR";
    public static final String DEFAULT_THEME = "DARK";

    public static Path getDataDirectory() {
        return Paths.get(System.getProperty("user.dir"), DATA_DIR_NAME);
    }

    public static Path getDefaultDatabasePath() {
        return getDataDirectory().resolve(DB_FILE_NAME);
    }

    public static Path getBackupDirectory() {
        return getDataDirectory().resolve(BACKUP_DIR_NAME);
    }

    public static Path getExportDirectory() {
        return getDataDirectory().resolve(EXPORT_DIR_NAME);
    }
}
