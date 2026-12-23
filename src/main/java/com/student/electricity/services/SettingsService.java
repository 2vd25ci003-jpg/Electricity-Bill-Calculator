package com.student.electricity.services;

import com.student.electricity.config.AppConfig;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.database.DatabaseManager;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.models.Tariff;
import com.student.electricity.repositories.SettingsRepository;
import com.student.electricity.repositories.TariffRepository;
import com.student.electricity.utils.FormatUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;

public class SettingsService {
    private final DatabaseManager dbManager;
    private final SettingsRepository settingsRepository;
    private final TariffRepository tariffRepository;

    public SettingsService(DatabaseManager dbManager, SettingsRepository settingsRepository, TariffRepository tariffRepository) {
        this.dbManager = dbManager;
        this.settingsRepository = settingsRepository;
        this.tariffRepository = tariffRepository;
    }

    public ThemeManager.ThemeMode getSavedTheme() {
        String val = settingsRepository.getValue("theme").orElse(AppConfig.DEFAULT_THEME);
        return "DARK".equalsIgnoreCase(val) ? ThemeManager.ThemeMode.DARK : ThemeManager.ThemeMode.LIGHT;
    }

    public void saveTheme(ThemeManager.ThemeMode mode) {
        settingsRepository.setValue("theme", mode.name());
        ThemeManager.applyTheme(mode);
    }

    public String getCurrencySymbol() {
        String sym = settingsRepository.getValue("currency_symbol").orElse(AppConfig.DEFAULT_CURRENCY_SYMBOL);
        FormatUtils.setCurrencySymbol(sym);
        return sym;
    }

    public void saveCurrency(String symbol, String code) {
        settingsRepository.setValue("currency_symbol", symbol);
        settingsRepository.setValue("currency_code", code);
        FormatUtils.setCurrencySymbol(symbol);
    }

    public String getUtilityName() {
        return settingsRepository.getValue("utility_name").orElse("Metro State Electricity Board (Academic)");
    }

    public void saveUtilityName(String name) {
        if (name != null && !name.isBlank()) {
            settingsRepository.setValue("utility_name", name.trim());
        }
    }

    public Tariff getTariff(ConnectionType type) {
        return tariffRepository.findByConnectionType(type)
                .orElseThrow(() -> new IllegalStateException("Tariff not found for " + type));
    }

    public void saveTariff(Tariff tariff) {
        if (tariff.getSlab1Limit() <= 0 || tariff.getSlab2Limit() <= tariff.getSlab1Limit()
                || tariff.getSlab3Limit() <= tariff.getSlab2Limit()) {
            throw new IllegalArgumentException("Slab limits must be strictly increasing positive numbers.");
        }
        double[] numericFields = {
                tariff.getSlab1Rate(), tariff.getSlab2Rate(), tariff.getSlab3Rate(), tariff.getSlab4Rate(),
                tariff.getFixedCharge(), tariff.getDutyPercent(),
                tariff.getDefaultAdditionalCharge(), tariff.getSubsidyPercent()
        };
        for (double val : numericFields) {
            if (Double.isNaN(val) || Double.isInfinite(val) || val < 0) {
                throw new IllegalArgumentException("Tariff rates and charges must be valid non-negative numbers.");
            }
        }
        tariffRepository.update(tariff);
    }

    public void backupDatabase(Path destination) throws IOException, SQLException {
        dbManager.backupDatabase(destination);
    }

    public void restoreDatabase(Path source) throws IOException, SQLException {
        dbManager.restoreDatabase(source);
    }
}
