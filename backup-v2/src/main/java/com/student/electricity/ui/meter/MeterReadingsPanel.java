package com.student.electricity.ui.meter;

import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.models.Customer;
import com.student.electricity.models.MeterReading;
import com.student.electricity.utils.DateUtils;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Meter Reading Management: auto-load previous reading, live unit calculation, duplicate prevention, and history.
 */
public class MeterReadingsPanel extends JPanel {
    private final AppController controller;
    private final JComboBox<Customer> customerBox = new JComboBox<>();
    private final JTextField prevField = new JTextField();
    private final JTextField currField = new JTextField();
    private final JLabel unitsValueLabel = new JLabel("0 kWh");
    private final JTextField monthField = new JTextField(DateUtils.currentBillingMonth());
    private final JTextField dateField = new JTextField(DateUtils.formatIso(LocalDate.now()));
    private final JTextField notesField = new JTextField();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Consumer ID", "Customer", "Billing Month", "Previous", "Current", "Units (kWh)", "Reading Date", "Notes"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<MeterReading> displayedReadings = new ArrayList<>();
    private boolean isRefreshing = false;

    public MeterReadingsPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Left: Entry Form Card
        JPanel formCard = UiUtils.createCard(new GridBagLayout(), 18);
        formCard.setPreferredSize(new Dimension(350, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 4, 7, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        formCard.add(UiUtils.createSectionTitle("Record Meter Reading"), gbc);

        addRow(formCard, gbc, r++, "Customer *", customerBox);
        addRow(formCard, gbc, r++, "Billing Month (YYYY-MM) *", monthField);
        addRow(formCard, gbc, r++, "Reading Date (YYYY-MM-DD) *", dateField);
        addRow(formCard, gbc, r++, "Previous Reading *", prevField);
        addRow(formCard, gbc, r++, "Current Reading *", currField);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = r; gbc.weightx = 0.4;
        formCard.add(new JLabel("Units Consumed:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.6;
        unitsValueLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        unitsValueLabel.setForeground(ThemeManager.primaryAccent());
        formCard.add(unitsValueLabel, gbc);
        r++;

        addRow(formCard, gbc, r++, "Notes", notesField);

        JButton saveBtn = UiUtils.createPrimaryButton("Save Reading");
        saveBtn.addActionListener(e -> saveReading());
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 4, 4, 4);
        formCard.add(saveBtn, gbc);

        gbc.gridy = r; gbc.weighty = 1.0;
        formCard.add(Box.createVerticalGlue(), gbc);

        // Listeners for auto-fill & live unit calculation
        customerBox.addActionListener(e -> onCustomerSelected());
        DocumentListener calcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateLiveUnits(); }
            @Override public void removeUpdate(DocumentEvent e) { updateLiveUnits(); }
            @Override public void changedUpdate(DocumentEvent e) { updateLiveUnits(); }
        };
        prevField.getDocument().addDocumentListener(calcListener);
        currField.getDocument().addDocumentListener(calcListener);

        add(formCard, BorderLayout.WEST);

        // Right: History Table Card
        JPanel tableCard = UiUtils.createCard(new BorderLayout(0, 10), 16);
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.add(UiUtils.createSectionTitle("Meter Reading History"), BorderLayout.WEST);
        JButton deleteBtn = UiUtils.createDangerButton("Delete Selected");
        deleteBtn.addActionListener(e -> deleteSelected());
        headerRow.add(deleteBtn, BorderLayout.EAST);

        tableCard.add(headerRow, BorderLayout.NORTH);
        UiUtils.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        refreshData();
    }

    public void refreshData() {
        isRefreshing = true;
        try {
            UiUtils.styleTable(table);
            Customer selected = (Customer) customerBox.getSelectedItem();
            int selectedId = selected != null ? selected.getId() : -1;

            customerBox.removeAllItems();
            for (Customer c : controller.getCustomerService().getAllCustomers()) {
                customerBox.addItem(c);
                if (c.getId() == selectedId) {
                    customerBox.setSelectedItem(c);
                }
            }
        } finally {
            isRefreshing = false;
        }
        onCustomerSelected();
        loadTable();
    }

    private void onCustomerSelected() {
        if (isRefreshing) return;
        Customer c = (Customer) customerBox.getSelectedItem();
        if (c != null) {
            int suggestedPrev = controller.getMeterReadingService().getSuggestedPreviousReading(c.getId());
            prevField.setText(String.valueOf(suggestedPrev));
            updateLiveUnits();
        }
    }

    private void updateLiveUnits() {
        try {
            int prev = Integer.parseInt(prevField.getText().trim());
            int curr = Integer.parseInt(currField.getText().trim());
            int diff = curr - prev;
            if (diff < 0) {
                unitsValueLabel.setText("Invalid (< prev)");
                unitsValueLabel.setForeground(ThemeManager.dangerColor());
            } else {
                unitsValueLabel.setText(diff + " kWh");
                unitsValueLabel.setForeground(ThemeManager.primaryAccent());
            }
        } catch (NumberFormatException ex) {
            unitsValueLabel.setText("0 kWh");
            unitsValueLabel.setForeground(ThemeManager.textSecondary());
        }
    }

    private void saveReading() {
        try {
            Customer c = (Customer) customerBox.getSelectedItem();
            if (c == null) {
                throw new IllegalArgumentException("Please select a customer.");
            }
            int prev = Integer.parseInt(prevField.getText().trim());
            int curr = Integer.parseInt(currField.getText().trim());

            MeterReading reading = new MeterReading();
            reading.setCustomerId(c.getId());
            reading.setPreviousReading(prev);
            reading.setCurrentReading(curr);
            reading.setBillingMonth(monthField.getText().trim());
            reading.setReadingDate(DateUtils.parseIso(dateField.getText()));
            reading.setNotes(notesField.getText().trim());

            controller.getMeterReadingService().recordReading(reading);
            currField.setText("");
            notesField.setText("");
            controller.notifyDataChanged();
            UiUtils.showInfo(this, "Meter reading recorded successfully (" + reading.getUnitsConsumed() + " kWh).");
        } catch (NumberFormatException ex) {
            UiUtils.showError(this, "Previous and Current readings must be valid whole numbers.");
        } catch (RuntimeException ex) {
            UiUtils.showError(this, ex.getMessage());
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedReadings.size()) {
            UiUtils.showError(this, "Please select a meter reading to delete.");
            return;
        }
        MeterReading r = displayedReadings.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete reading for " + r.getCustomerName() + " (" + r.getBillingMonth() + ")?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            controller.getMeterReadingService().deleteReading(r.getId());
            controller.notifyDataChanged();
        }
    }

    private void loadTable() {
        displayedReadings = controller.getMeterReadingService().getAllReadings();
        tableModel.setRowCount(0);
        for (MeterReading r : displayedReadings) {
            tableModel.addRow(new Object[]{
                    r.getConsumerId(),
                    r.getCustomerName(),
                    r.getBillingMonth(),
                    r.getPreviousReading(),
                    r.getCurrentReading(),
                    r.getUnitsConsumed(),
                    DateUtils.formatDisplay(r.getReadingDate()),
                    r.getNotes() == null ? "" : r.getNotes()
            });
        }
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.42;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.58;
        panel.add(comp, gbc);
    }
}
