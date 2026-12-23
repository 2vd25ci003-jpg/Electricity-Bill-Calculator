package com.student.electricity.ui.settings;

import com.student.electricity.config.AppConfig;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.models.Tariff;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Settings screen: Theme, Currency, Editable Tariffs, Database Backup/Restore, and App Info.
 */
public class SettingsPanel extends JPanel {
    private final AppController controller;
    private final JComboBox<String> themeBox = new JComboBox<>(new String[]{"Graphite Luxe (Dark)", "Ivory Luxe (Light)"});
    private final JComboBox<String> currencyBox = new JComboBox<>(new String[]{"₹ (INR)", "$ (USD)", "€ (EUR)", "£ (GBP)"});
    private final JTextField utilityNameField = new JTextField();

    private final JComboBox<ConnectionType> tariffTypeBox = new JComboBox<>(ConnectionType.values());
    private final JTextField slab1LimitField = new JTextField();
    private final JTextField slab1RateField = new JTextField();
    private final JTextField slab2LimitField = new JTextField();
    private final JTextField slab2RateField = new JTextField();
    private final JTextField slab3LimitField = new JTextField();
    private final JTextField slab3RateField = new JTextField();
    private final JTextField slab4RateField = new JTextField();
    private final JTextField fixedChargeField = new JTextField();
    private final JTextField dutyPercentField = new JTextField();
    private final JTextField addChargeField = new JTextField();
    private final JTextField subsidyPercentField = new JTextField();

    public SettingsPanel(AppController controller) {
        this.controller = controller;
        setLayout(new GridLayout(1, 2, 16, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        add(buildGeneralAndDatabaseCard());
        add(buildTariffCard());
        refreshData();
    }

    private JPanel buildGeneralAndDatabaseCard() {
        JPanel card = UiUtils.createCard(new GridBagLayout(), 18);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 4, 7, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        card.add(UiUtils.createSectionTitle("Appearance & System Settings"), gbc);

        addRow(card, gbc, r++, "Application Theme", themeBox);
        addRow(card, gbc, r++, "Currency", currencyBox);
        addRow(card, gbc, r++, "Utility Board Name", utilityNameField);

        JButton saveGeneralBtn = UiUtils.createPrimaryButton("Save General Settings");
        saveGeneralBtn.addActionListener(e -> saveGeneralSettings());
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        card.add(saveGeneralBtn, gbc);

        gbc.gridy = r++;
        gbc.insets = new Insets(18, 4, 6, 4);
        card.add(UiUtils.createSectionTitle("Database Backup & Restore"), gbc);
        gbc.insets = new Insets(6, 4, 6, 4);

        JPanel dbBtns = new JPanel(new GridLayout(1, 2, 10, 0));
        dbBtns.setOpaque(false);
        JButton backupBtn = UiUtils.createSecondaryButton("Backup SQLite DB");
        JButton restoreBtn = UiUtils.createDangerButton("Restore SQLite DB");
        backupBtn.addActionListener(e -> backupDb());
        restoreBtn.addActionListener(e -> restoreDb());
        dbBtns.add(backupBtn);
        dbBtns.add(restoreBtn);
        gbc.gridy = r++;
        card.add(dbBtns, gbc);

        gbc.gridy = r++;
        gbc.insets = new Insets(18, 4, 6, 4);
        card.add(UiUtils.createSectionTitle("Application Information"), gbc);

        JTextArea infoArea = new JTextArea(String.format("""
                Application : %s
                Version     : %s
                Tech Stack  : Java 17+, Swing, FlatLaf, SQLite JDBC, JFreeChart, Apache PDFBox
                Database    : %s
                Note        : %s
                """,
                AppConfig.APP_NAME, AppConfig.APP_VERSION,
                controller.getDbManager().getDatabasePath().toAbsolutePath(),
                AppConfig.ACADEMIC_NOTE));
        infoArea.setEditable(false);
        infoArea.setLineWrap(true);
        infoArea.setWrapStyleWord(true);
        infoArea.setOpaque(false);
        infoArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        gbc.gridy = r++;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        card.add(infoArea, gbc);

        return card;
    }

    private JPanel buildTariffCard() {
        JPanel card = UiUtils.createCard(new GridBagLayout(), 18);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        card.add(UiUtils.createSectionTitle("Tariff Rate Configuration"), gbc);

        addRow(card, gbc, r++, "Connection Type", tariffTypeBox);
        addRow(card, gbc, r++, "Slab 1 Upper Limit (units)", slab1LimitField);
        addRow(card, gbc, r++, "Slab 1 Rate / unit", slab1RateField);
        addRow(card, gbc, r++, "Slab 2 Upper Limit (units)", slab2LimitField);
        addRow(card, gbc, r++, "Slab 2 Rate / unit", slab2RateField);
        addRow(card, gbc, r++, "Slab 3 Upper Limit (units)", slab3LimitField);
        addRow(card, gbc, r++, "Slab 3 Rate / unit", slab3RateField);
        addRow(card, gbc, r++, "Slab 4 Rate (Above Slab 3)", slab4RateField);
        addRow(card, gbc, r++, "Fixed Charge", fixedChargeField);
        addRow(card, gbc, r++, "Electricity Duty (%)", dutyPercentField);
        addRow(card, gbc, r++, "Default Additional Charge", addChargeField);
        addRow(card, gbc, r++, "Subsidy / Discount (%)", subsidyPercentField);

        JButton saveTariffBtn = UiUtils.createPrimaryButton("Save Tariff Rates");
        saveTariffBtn.addActionListener(e -> saveTariff());
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        gbc.insets = new Insets(12, 4, 4, 4);
        card.add(saveTariffBtn, gbc);

        gbc.gridy = r; gbc.weighty = 1.0;
        card.add(Box.createVerticalGlue(), gbc);

        tariffTypeBox.addActionListener(e -> loadSelectedTariff());
        return card;
    }

    public void refreshData() {
        themeBox.setSelectedIndex(ThemeManager.isDark() ? 0 : 1);
        String sym = controller.getSettingsService().getCurrencySymbol();
        if ("$".equals(sym)) currencyBox.setSelectedIndex(1);
        else if ("€".equals(sym)) currencyBox.setSelectedIndex(2);
        else if ("£".equals(sym)) currencyBox.setSelectedIndex(3);
        else currencyBox.setSelectedIndex(0);

        utilityNameField.setText(controller.getSettingsService().getUtilityName());
        loadSelectedTariff();
    }

    private void loadSelectedTariff() {
        ConnectionType type = (ConnectionType) tariffTypeBox.getSelectedItem();
        if (type == null) return;
        Tariff t = controller.getSettingsService().getTariff(type);
        slab1LimitField.setText(String.valueOf(t.getSlab1Limit()));
        slab1RateField.setText(String.valueOf(t.getSlab1Rate()));
        slab2LimitField.setText(String.valueOf(t.getSlab2Limit()));
        slab2RateField.setText(String.valueOf(t.getSlab2Rate()));
        slab3LimitField.setText(String.valueOf(t.getSlab3Limit()));
        slab3RateField.setText(String.valueOf(t.getSlab3Rate()));
        slab4RateField.setText(String.valueOf(t.getSlab4Rate()));
        fixedChargeField.setText(String.valueOf(t.getFixedCharge()));
        dutyPercentField.setText(String.valueOf(t.getDutyPercent()));
        addChargeField.setText(String.valueOf(t.getDefaultAdditionalCharge()));
        subsidyPercentField.setText(String.valueOf(t.getSubsidyPercent()));
    }

    private void saveGeneralSettings() {
        ThemeManager.ThemeMode mode = themeBox.getSelectedIndex() == 1
                ? ThemeManager.ThemeMode.LIGHT : ThemeManager.ThemeMode.DARK;
        controller.getSettingsService().saveTheme(mode);

        int idx = currencyBox.getSelectedIndex();
        switch (idx) {
            case 1 -> controller.getSettingsService().saveCurrency("$", "USD");
            case 2 -> controller.getSettingsService().saveCurrency("€", "EUR");
            case 3 -> controller.getSettingsService().saveCurrency("£", "GBP");
            default -> controller.getSettingsService().saveCurrency("₹", "INR");
        }
        controller.getSettingsService().saveUtilityName(utilityNameField.getText());
        controller.notifyDataChanged();
        UiUtils.showInfo(this, "General settings saved.");
    }

    private void saveTariff() {
        try {
            Tariff t = new Tariff();
            t.setConnectionType((ConnectionType) tariffTypeBox.getSelectedItem());
            t.setSlab1Limit(Integer.parseInt(slab1LimitField.getText().trim()));
            t.setSlab1Rate(Double.parseDouble(slab1RateField.getText().trim()));
            t.setSlab2Limit(Integer.parseInt(slab2LimitField.getText().trim()));
            t.setSlab2Rate(Double.parseDouble(slab2RateField.getText().trim()));
            t.setSlab3Limit(Integer.parseInt(slab3LimitField.getText().trim()));
            t.setSlab3Rate(Double.parseDouble(slab3RateField.getText().trim()));
            t.setSlab4Rate(Double.parseDouble(slab4RateField.getText().trim()));
            t.setFixedCharge(Double.parseDouble(fixedChargeField.getText().trim()));
            t.setDutyPercent(Double.parseDouble(dutyPercentField.getText().trim()));
            t.setDefaultAdditionalCharge(Double.parseDouble(addChargeField.getText().trim()));
            t.setSubsidyPercent(Double.parseDouble(subsidyPercentField.getText().trim()));

            controller.getSettingsService().saveTariff(t);
            UiUtils.showInfo(this, "Tariff configuration updated for " + t.getConnectionType().getDisplayName() + ".");
        } catch (NumberFormatException ex) {
            UiUtils.showError(this, "All tariff fields must be valid numbers.");
        } catch (RuntimeException ex) {
            UiUtils.showError(this, ex.getMessage());
        }
    }

    private void backupDb() {
        try {
            JFileChooser chooser = new JFileChooser(AppConfig.getBackupDirectory().toFile());
            Path defaultFile = AppConfig.getBackupDirectory().resolve("ebms_backup_" + LocalDate.now() + ".db");
            chooser.setSelectedFile(defaultFile.toFile());
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

            controller.getSettingsService().backupDatabase(chooser.getSelectedFile().toPath());
            UiUtils.showInfo(this, "Database backup created successfully:\n" + chooser.getSelectedFile());
        } catch (Exception ex) {
            UiUtils.showError(this, "Backup failed: " + ex.getMessage());
        }
    }

    private void restoreDb() {
        JFileChooser chooser = new JFileChooser(AppConfig.getBackupDirectory().toFile());
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Restoring from backup will replace the current database.\nContinue?",
                "Confirm Database Restore", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            controller.getSettingsService().restoreDatabase(chooser.getSelectedFile().toPath());
            controller.notifyDataChanged();
            UiUtils.showInfo(this, "Database restored successfully.");
        } catch (Exception ex) {
            UiUtils.showError(this, "Restore failed: " + ex.getMessage());
        }
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.48;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.52;
        panel.add(comp, gbc);
    }
}
