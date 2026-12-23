package com.student.electricity.ui.billing;

import com.student.electricity.config.AppConfig;
import com.student.electricity.controllers.AppController;
import com.student.electricity.models.*;
import com.student.electricity.pdf.PdfReportService;
import com.student.electricity.services.BillingEngine;
import com.student.electricity.utils.DateUtils;
import com.student.electricity.utils.FormatUtils;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Bill Management & Generation screen: generate bills, search/filter, view details, export/print PDF, cancel bills.
 */
public class BillingPanel extends JPanel {
    private final AppController controller;
    private final PdfReportService pdfService = new PdfReportService();

    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All Statuses", "UNPAID", "PARTIAL", "PAID", "CANCELLED"});
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All Types", "RESIDENTIAL", "COMMERCIAL"});

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Bill #", "Consumer ID", "Customer", "Type", "Month", "Units", "Total", "Paid", "Balance", "Status", "Due Date"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<Bill> displayedBills = new ArrayList<>();

    public BillingPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Top Action & Filter Toolbar
        JPanel toolbar = UiUtils.createCard(new BorderLayout(12, 8), 14);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search bill #, customer, month...");
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        };
        searchField.getDocument().addDocumentListener(dl);
        statusFilter.addActionListener(e -> applyFilters());
        typeFilter.addActionListener(e -> applyFilters());

        filters.add(new JLabel("Search:"));
        filters.add(searchField);
        filters.add(statusFilter);
        filters.add(typeFilter);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton generateBtn = UiUtils.createPrimaryButton("+ Generate Bill");
        JButton viewBtn = UiUtils.createSecondaryButton("View Details");
        JButton pdfBtn = UiUtils.createSecondaryButton("Export PDF");
        JButton printBtn = UiUtils.createSecondaryButton("Print Bill");
        JButton cancelBtn = UiUtils.createDangerButton("Cancel Bill");

        generateBtn.addActionListener(e -> openGenerateBillDialog());
        viewBtn.addActionListener(e -> viewSelectedBill());
        pdfBtn.addActionListener(e -> exportSelectedPdf(false));
        printBtn.addActionListener(e -> exportSelectedPdf(true));
        cancelBtn.addActionListener(e -> cancelSelectedBill());

        actions.add(generateBtn);
        actions.add(viewBtn);
        actions.add(pdfBtn);
        actions.add(printBtn);
        actions.add(cancelBtn);

        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        // Table Card
        JPanel tableCard = UiUtils.createCard(new BorderLayout(0, 10), 14);
        tableCard.add(UiUtils.createSectionTitle("Generated Electricity Bills"), BorderLayout.NORTH);
        UiUtils.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        refreshData();
    }

    public void refreshData() {
        UiUtils.styleTable(table);
        applyFilters();
    }

    private void applyFilters() {
        BillStatus st = statusFilter.getSelectedIndex() > 0
                ? BillStatus.fromString((String) statusFilter.getSelectedItem()) : null;
        ConnectionType ct = typeFilter.getSelectedIndex() > 0
                ? ConnectionType.fromString((String) typeFilter.getSelectedItem()) : null;

        displayedBills = controller.getBillingService().searchAndFilter(searchField.getText(), st, ct);
        tableModel.setRowCount(0);
        for (Bill b : displayedBills) {
            tableModel.addRow(new Object[]{
                    b.getBillNumber(),
                    b.getConsumerId(),
                    b.getCustomerName(),
                    b.getConnectionType().getDisplayName(),
                    b.getBillingMonth(),
                    b.getUnitsConsumed() + " kWh",
                    FormatUtils.formatCurrency(b.getTotalPayable()),
                    FormatUtils.formatCurrency(b.getPaidAmount()),
                    FormatUtils.formatCurrency(b.getRemainingBalance()),
                    b.getStatus().getDisplayName(),
                    DateUtils.formatDisplay(b.getDueDate())
            });
        }
    }

    private Bill getSelectedBill() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedBills.size()) {
            UiUtils.showError(this, "Please select a bill from the table first.");
            return null;
        }
        return displayedBills.get(row);
    }

    private void viewSelectedBill() {
        Bill b = getSelectedBill();
        if (b == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("BILL NUMBER       : ").append(b.getBillNumber()).append('\n');
        sb.append("STATUS            : ").append(b.getStatus().getDisplayName()).append('\n');
        sb.append("CUSTOMER          : ").append(b.getCustomerName()).append(" (").append(b.getConsumerId()).append(")\n");
        sb.append("CONNECTION TYPE   : ").append(b.getConnectionType().getDisplayName()).append('\n');
        sb.append("BILLING MONTH     : ").append(b.getBillingMonth()).append('\n');
        sb.append("BILL / DUE DATE   : ").append(DateUtils.formatDisplay(b.getBillDate()))
          .append(" / ").append(DateUtils.formatDisplay(b.getDueDate())).append('\n');
        sb.append("METER READINGS    : ").append(b.getPreviousReading()).append(" -> ").append(b.getCurrentReading())
          .append(" (").append(b.getUnitsConsumed()).append(" kWh)\n");
        sb.append("----------------------------------------------------------\n");
        for (BillSlabItem item : b.getSlabItems()) {
            sb.append(String.format("%-22s %5d kWh x %7.2f = %12s%n",
                    item.description(), item.units(), item.rate(), FormatUtils.formatCurrency(item.amount())));
        }
        sb.append("----------------------------------------------------------\n");
        sb.append(String.format("%-32s %16s%n", "Energy Charge:", FormatUtils.formatCurrency(b.getEnergyCharge())));
        sb.append(String.format("%-32s %16s%n", "Fixed Charge:", FormatUtils.formatCurrency(b.getFixedCharge())));
        sb.append(String.format("%-32s %16s%n", "Electricity Duty:", FormatUtils.formatCurrency(b.getElectricityDuty())));
        sb.append(String.format("%-32s %16s%n", "Additional Charges:", FormatUtils.formatCurrency(b.getAdditionalCharges())));
        sb.append(String.format("%-32s %16s%n", "Subsidy / Discount (-):", FormatUtils.formatCurrency(b.getSubsidyDiscount())));
        sb.append(String.format("%-32s %16s%n", "Previous Outstanding:", FormatUtils.formatCurrency(b.getPreviousOutstanding())));
        sb.append("==========================================================\n");
        sb.append(String.format("%-32s %16s%n", "TOTAL PAYABLE:", FormatUtils.formatCurrency(b.getTotalPayable())));
        sb.append(String.format("%-32s %16s%n", "PAID AMOUNT:", FormatUtils.formatCurrency(b.getPaidAmount())));
        sb.append(String.format("%-32s %16s%n", "REMAINING BALANCE:", FormatUtils.formatCurrency(b.getRemainingBalance())));
        if (b.getRemarks() != null && !b.getRemarks().isBlank()) {
            sb.append("\nRemarks: ").append(b.getRemarks()).append('\n');
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Bill Details - " + b.getBillNumber(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportSelectedPdf(boolean printAfter) {
        Bill b = getSelectedBill();
        if (b == null) return;
        try {
            Customer customer = controller.getCustomerService().findById(b.getCustomerId()).orElse(null);
            String utilityName = controller.getSettingsService().getUtilityName();
            Path defaultPath = AppConfig.getExportDirectory().resolve(b.getBillNumber() + ".pdf");

            if (!printAfter) {
                JFileChooser chooser = new JFileChooser(AppConfig.getExportDirectory().toFile());
                chooser.setSelectedFile(defaultPath.toFile());
                if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return;
                }
                Path saved = pdfService.generateBillPdf(b, customer, utilityName, chooser.getSelectedFile().toPath());
                int open = JOptionPane.showConfirmDialog(this,
                        "PDF saved to:\n" + saved + "\n\nOpen PDF now?",
                        "PDF Exported", JOptionPane.YES_NO_OPTION);
                if (open == JOptionPane.YES_OPTION) {
                    pdfService.openPdf(saved);
                }
            } else {
                Path tempPdf = pdfService.generateBillPdf(b, customer, utilityName, defaultPath);
                pdfService.printPdf(tempPdf);
            }
        } catch (Exception ex) {
            UiUtils.showError(this, "PDF operation failed: " + ex.getMessage());
        }
    }

    private void cancelSelectedBill() {
        Bill b = getSelectedBill();
        if (b == null) return;
        String reason = JOptionPane.showInputDialog(this,
                "Enter cancellation reason for " + b.getBillNumber() + ":", "Cancel Bill", JOptionPane.WARNING_MESSAGE);
        if (reason == null) return;
        try {
            controller.getBillingService().cancelBill(b.getId(), reason);
            controller.notifyDataChanged();
            UiUtils.showInfo(this, "Bill " + b.getBillNumber() + " has been cancelled.");
        } catch (RuntimeException ex) {
            UiUtils.showError(this, ex.getMessage());
        }
    }

    private void openGenerateBillDialog() {
        List<Customer> customers = controller.getCustomerService().getAllCustomers();
        if (customers.isEmpty()) {
            UiUtils.showError(this, "Please add at least one customer first.");
            return;
        }

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Generate Electricity Bill", true);
        dialog.setSize(520, 480);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Customer> custBox = new JComboBox<>(customers.toArray(new Customer[0]));
        JComboBox<MeterReading> readingBox = new JComboBox<>();
        readingBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == null) {
                    setText("-- Manual Entry --");
                }
                return this;
            }
        });
        JTextField monthField = new JTextField(DateUtils.currentBillingMonth());
        JTextField prevField = new JTextField("0");
        JTextField currField = new JTextField("0");
        JTextField addChargesField = new JTextField("0");
        JTextField subsidyField = new JTextField("0");
        JCheckBox includeOutstanding = new JCheckBox("Include previous unpaid balance", true);
        JTextField remarksField = new JTextField();

        Runnable loadReadings = () -> {
            readingBox.removeAllItems();
            readingBox.addItem(null); // Manual entry option
            Customer c = (Customer) custBox.getSelectedItem();
            if (c != null) {
                Tariff t = controller.getSettingsService().getTariff(c.getConnectionType());
                addChargesField.setText(String.valueOf(t.getDefaultAdditionalCharge()));
                for (MeterReading mr : controller.getMeterReadingService().getReadingsForCustomer(c.getId())) {
                    readingBox.addItem(mr);
                }
                if (readingBox.getItemCount() > 1) {
                    readingBox.setSelectedIndex(1);
                }
            }
        };

        readingBox.addActionListener(e -> {
            MeterReading mr = (MeterReading) readingBox.getSelectedItem();
            if (mr != null) {
                prevField.setText(String.valueOf(mr.getPreviousReading()));
                currField.setText(String.valueOf(mr.getCurrentReading()));
                monthField.setText(mr.getBillingMonth());
            }
        });
        custBox.addActionListener(e -> loadReadings.run());
        loadReadings.run();

        int r = 0;
        addFormRow(form, gbc, r++, "Customer *", custBox);
        addFormRow(form, gbc, r++, "From Meter Reading", readingBox);
        addFormRow(form, gbc, r++, "Billing Month (YYYY-MM) *", monthField);
        addFormRow(form, gbc, r++, "Previous Reading *", prevField);
        addFormRow(form, gbc, r++, "Current Reading *", currField);
        addFormRow(form, gbc, r++, "Additional Charges", addChargesField);
        addFormRow(form, gbc, r++, "Subsidy Override (0 = tariff %)", subsidyField);
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        form.add(includeOutstanding, gbc);
        addFormRow(form, gbc, r++, "Remarks", remarksField);

        JButton genBtn = UiUtils.createPrimaryButton("Generate & Save Bill");
        JButton cancelBtn = UiUtils.createSecondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        genBtn.addActionListener(e -> {
            try {
                Customer c = (Customer) custBox.getSelectedItem();
                MeterReading mr = (MeterReading) readingBox.getSelectedItem();
                int prev = Integer.parseInt(prevField.getText().trim());
                int curr = Integer.parseInt(currField.getText().trim());
                double addChg = Double.parseDouble(addChargesField.getText().trim());
                double sub = Double.parseDouble(subsidyField.getText().trim());

                Bill bill = controller.getBillingService().generateBill(
                        c.getId(),
                        mr != null ? mr.getId() : null,
                        prev, curr,
                        monthField.getText().trim(),
                        addChg, sub,
                        includeOutstanding.isSelected(),
                        remarksField.getText().trim()
                );
                controller.notifyDataChanged();
                dialog.dispose();
                UiUtils.showInfo(this, "Bill generated: " + bill.getBillNumber()
                        + "\nTotal Payable: " + FormatUtils.formatCurrency(bill.getTotalPayable()));
            } catch (NumberFormatException ex) {
                UiUtils.showError(dialog, "Please enter valid numeric values.");
            } catch (RuntimeException ex) {
                UiUtils.showError(dialog, ex.getMessage());
            }
        });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.add(cancelBtn);
        btnRow.add(genBtn);
        gbc.gridx = 0; gbc.gridy = r; gbc.gridwidth = 2;
        form.add(btnRow, gbc);

        dialog.setContentPane(form);
        dialog.setVisible(true);
    }

    public static void showQuickCalculatorDialog(Component parent, AppController controller) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(parent), "Quick Electricity Bill Calculator", true);
        dialog.setSize(640, 470);
        dialog.setLocationRelativeTo(parent);

        JPanel root = new JPanel(new GridLayout(1, 2, 14, 0));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel left = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        JComboBox<ConnectionType> typeBox = new JComboBox<>(ConnectionType.values());
        JTextField prevField = new JTextField("0");
        JTextField currField = new JTextField("250");
        JTextField addField = new JTextField("0");
        JTextField subField = new JTextField("0");
        JTextField outField = new JTextField("0");

        int r = 0;
        addStaticRow(left, gbc, r++, "Connection Type", typeBox);
        addStaticRow(left, gbc, r++, "Previous Reading", prevField);
        addStaticRow(left, gbc, r++, "Current Reading", currField);
        addStaticRow(left, gbc, r++, "Additional Charges", addField);
        addStaticRow(left, gbc, r++, "Subsidy Override", subField);
        addStaticRow(left, gbc, r++, "Previous Balance", outField);

        JTextArea resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JButton calcBtn = UiUtils.createPrimaryButton("Calculate");
        calcBtn.addActionListener(e -> {
            try {
                ConnectionType ct = (ConnectionType) typeBox.getSelectedItem();
                Tariff tariff = controller.getSettingsService().getTariff(ct);
                BillingEngine.CalculationOutput out = controller.getBillingEngine().calculate(
                        Integer.parseInt(prevField.getText().trim()),
                        Integer.parseInt(currField.getText().trim()),
                        tariff,
                        Double.parseDouble(addField.getText().trim()),
                        Double.parseDouble(subField.getText().trim()),
                        Double.parseDouble(outField.getText().trim())
                );
                StringBuilder sb = new StringBuilder();
                sb.append("QUICK BILL ESTIMATE (" + ct.getDisplayName() + ")\n");
                sb.append("=====================================\n");
                sb.append("Units Consumed   : ").append(out.unitsConsumed()).append(" kWh\n\n");
                for (BillSlabItem item : out.slabItems()) {
                    sb.append(String.format("%-16s %4d x %5.2f = %s%n",
                            item.description(), item.units(), item.rate(), FormatUtils.formatCurrency(item.amount())));
                }
                sb.append("-------------------------------------\n");
                sb.append(String.format("Energy Charge    : %s%n", FormatUtils.formatCurrency(out.energyCharge())));
                sb.append(String.format("Fixed Charge     : %s%n", FormatUtils.formatCurrency(out.fixedCharge())));
                sb.append(String.format("Electricity Duty : %s%n", FormatUtils.formatCurrency(out.electricityDuty())));
                sb.append(String.format("Additional Chg   : %s%n", FormatUtils.formatCurrency(out.additionalCharges())));
                sb.append(String.format("Subsidy (-)      : %s%n", FormatUtils.formatCurrency(out.subsidyDiscount())));
                sb.append(String.format("Prev Outstanding : %s%n", FormatUtils.formatCurrency(out.previousOutstanding())));
                sb.append("=====================================\n");
                sb.append(String.format("TOTAL PAYABLE    : %s%n", FormatUtils.formatCurrency(out.totalPayable())));
                resultArea.setText(sb.toString());
            } catch (Exception ex) {
                UiUtils.showError(dialog, ex.getMessage());
            }
        });

        gbc.gridx = 0; gbc.gridy = r; gbc.gridwidth = 2;
        left.add(calcBtn, gbc);

        root.add(left);
        root.add(new JScrollPane(resultArea));
        dialog.setContentPane(root);
        calcBtn.doClick();
        dialog.setVisible(true);
    }

    private static void addStaticRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent c) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.45;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.55;
        p.add(c, gbc);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.42;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.58;
        panel.add(comp, gbc);
    }
}
