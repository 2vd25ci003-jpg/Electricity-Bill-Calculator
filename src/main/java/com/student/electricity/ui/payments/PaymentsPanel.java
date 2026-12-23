package com.student.electricity.ui.payments;

import com.student.electricity.config.AppConfig;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.models.Bill;
import com.student.electricity.models.Payment;
import com.student.electricity.models.PaymentMethod;
import com.student.electricity.pdf.PdfReportService;
import com.student.electricity.utils.DateUtils;
import com.student.electricity.utils.FormatUtils;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Payment Management screen: full/partial payments, payment methods, receipts, and history.
 */
public class PaymentsPanel extends JPanel {
    private final AppController controller;
    private final PdfReportService pdfService = new PdfReportService();

    private final JComboBox<BillItemWrapper> billBox = new JComboBox<>();
    private final JLabel balanceLabel = new JLabel("0.00");
    private final JTextField amountField = new JTextField();
    private final JComboBox<PaymentMethod> methodBox = new JComboBox<>(PaymentMethod.values());
    private final JTextField refField = new JTextField();
    private final JTextField notesField = new JTextField();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Receipt #", "Bill #", "Customer", "Amount Paid", "Method", "Txn Ref", "Date", "Notes"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<Payment> displayedPayments = new ArrayList<>();
    private boolean isRefreshing = false;

    public PaymentsPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Left: Record Payment Form
        JPanel formCard = UiUtils.createCard(new GridBagLayout(), 18);
        formCard.setPreferredSize(new Dimension(360, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 4, 7, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        formCard.add(UiUtils.createSectionTitle("Record Payment"), gbc);

        addRow(formCard, gbc, r++, "Select Bill *", billBox);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = r; gbc.weightx = 0.42;
        formCard.add(new JLabel("Outstanding Balance:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.58;
        balanceLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        balanceLabel.setForeground(ThemeManager.warningColor());
        formCard.add(balanceLabel, gbc);
        r++;

        addRow(formCard, gbc, r++, "Payment Amount *", amountField);
        addRow(formCard, gbc, r++, "Payment Method *", methodBox);
        addRow(formCard, gbc, r++, "Txn Reference", refField);
        addRow(formCard, gbc, r++, "Notes", notesField);

        JPanel quickFillRow = new JPanel(new GridLayout(1, 2, 8, 0));
        quickFillRow.setOpaque(false);
        JButton fullPayBtn = UiUtils.createSecondaryButton("Full Amount");
        JButton halfPayBtn = UiUtils.createSecondaryButton("50% Partial");
        fullPayBtn.addActionListener(e -> fillAmount(1.0));
        halfPayBtn.addActionListener(e -> fillAmount(0.5));
        quickFillRow.add(fullPayBtn);
        quickFillRow.add(halfPayBtn);
        gbc.gridx = 0; gbc.gridy = r++; gbc.gridwidth = 2;
        formCard.add(quickFillRow, gbc);

        JButton payBtn = UiUtils.createPrimaryButton("Record Payment");
        payBtn.addActionListener(e -> submitPayment());
        gbc.gridy = r++;
        gbc.insets = new Insets(12, 4, 6, 4);
        formCard.add(payBtn, gbc);

        JLabel offlineNote = new JLabel("<html><i>Note: Offline academic system. Payments are recorded locally in SQLite without live bank/UPI processing.</i></html>");
        offlineNote.setFont(new Font("SansSerif", Font.PLAIN, 11));
        offlineNote.setForeground(ThemeManager.textSecondary());
        gbc.gridy = r++;
        formCard.add(offlineNote, gbc);

        gbc.gridy = r; gbc.weighty = 1.0;
        formCard.add(Box.createVerticalGlue(), gbc);

        billBox.addActionListener(e -> onBillSelected());
        methodBox.addActionListener(e -> updateSuggestedRef());
        add(formCard, BorderLayout.WEST);

        // Right: Payment History + Receipt PDF actions
        JPanel tableCard = UiUtils.createCard(new BorderLayout(0, 10), 16);
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.add(UiUtils.createSectionTitle("Payment History & Receipts"), BorderLayout.WEST);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setOpaque(false);
        JButton viewReceiptBtn = UiUtils.createSecondaryButton("View Receipt");
        JButton exportPdfBtn = UiUtils.createSecondaryButton("Export Receipt PDF");
        JButton printPdfBtn = UiUtils.createSecondaryButton("Print Receipt");
        viewReceiptBtn.addActionListener(e -> viewSelectedReceipt());
        exportPdfBtn.addActionListener(e -> exportReceiptPdf(false));
        printPdfBtn.addActionListener(e -> exportReceiptPdf(true));
        btnGroup.add(viewReceiptBtn);
        btnGroup.add(exportPdfBtn);
        btnGroup.add(printPdfBtn);
        headerRow.add(btnGroup, BorderLayout.EAST);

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
            billBox.removeAllItems();
            for (Bill b : controller.getBillingService().getUnpaidOrPartialBills()) {
                billBox.addItem(new BillItemWrapper(b));
            }
        } finally {
            isRefreshing = false;
        }
        onBillSelected();
        updateSuggestedRef();

        displayedPayments = controller.getPaymentService().getAllPayments();
        tableModel.setRowCount(0);
        for (Payment p : displayedPayments) {
            tableModel.addRow(new Object[]{
                    p.getReceiptNumber(),
                    p.getBillNumber(),
                    p.getCustomerName(),
                    FormatUtils.formatCurrency(p.getAmountPaid()),
                    p.getPaymentMethod().getDisplayName(),
                    p.getTransactionRef(),
                    DateUtils.formatDisplay(p.getPaymentDate()),
                    p.getNotes() == null ? "" : p.getNotes()
            });
        }
    }

    private void onBillSelected() {
        if (isRefreshing) return;
        BillItemWrapper w = (BillItemWrapper) billBox.getSelectedItem();
        if (w == null) {
            balanceLabel.setText("No pending bills");
            amountField.setText("");
        } else {
            double rem = w.bill().getRemainingBalance();
            balanceLabel.setText(FormatUtils.formatCurrency(rem));
            amountField.setText(String.format("%.2f", rem));
        }
    }

    private void fillAmount(double factor) {
        BillItemWrapper w = (BillItemWrapper) billBox.getSelectedItem();
        if (w != null) {
            double val = FormatUtils.round2(w.bill().getRemainingBalance() * factor);
            amountField.setText(String.format("%.2f", val));
        }
    }

    private void updateSuggestedRef() {
        PaymentMethod method = (PaymentMethod) methodBox.getSelectedItem();
        if (method != null) {
            refField.setText(controller.getPaymentService().generateTransactionReference(method));
        }
    }

    private void submitPayment() {
        try {
            BillItemWrapper w = (BillItemWrapper) billBox.getSelectedItem();
            if (w == null) {
                throw new IllegalArgumentException("There is no unpaid or partial bill selected.");
            }
            double amount = Double.parseDouble(amountField.getText().trim());
            PaymentMethod method = (PaymentMethod) methodBox.getSelectedItem();
            Payment saved = controller.getPaymentService().recordPayment(
                    w.bill().getId(), amount, method, refField.getText(), notesField.getText()
            );
            notesField.setText("");
            controller.notifyDataChanged();
            UiUtils.showInfo(this, "Payment recorded!\nReceipt #: " + saved.getReceiptNumber()
                    + "\nAmount: " + FormatUtils.formatCurrency(saved.getAmountPaid()));
        } catch (NumberFormatException ex) {
            UiUtils.showError(this, "Please enter a valid payment amount.");
        } catch (RuntimeException ex) {
            UiUtils.showError(this, ex.getMessage());
        }
    }

    private Payment getSelectedPayment() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedPayments.size()) {
            UiUtils.showError(this, "Please select a payment record from the table.");
            return null;
        }
        return displayedPayments.get(row);
    }

    private void viewSelectedReceipt() {
        Payment p = getSelectedPayment();
        if (p == null) return;
        String text = String.format("""
                OFFICIAL PAYMENT RECEIPT
                ==========================================
                Receipt Number   : %s
                Payment Date     : %s
                Customer         : %s (%s)
                Bill Number      : %s
                Payment Method   : %s
                Transaction Ref  : %s
                Amount Paid      : %s
                Notes            : %s
                ==========================================
                %s
                """,
                p.getReceiptNumber(), DateUtils.formatDisplay(p.getPaymentDate()),
                p.getCustomerName(), p.getConsumerId(), p.getBillNumber(),
                p.getPaymentMethod().getDisplayName(), p.getTransactionRef(),
                FormatUtils.formatCurrency(p.getAmountPaid()),
                p.getNotes(), AppConfig.ACADEMIC_NOTE);

        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Receipt - " + p.getReceiptNumber(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportReceiptPdf(boolean printAfter) {
        Payment p = getSelectedPayment();
        if (p == null) return;
        try {
            Bill bill = controller.getBillingService().findById(p.getBillId()).orElse(null);
            String utilityName = controller.getSettingsService().getUtilityName();
            Path defaultPath = AppConfig.getExportDirectory().resolve(p.getReceiptNumber() + ".pdf");

            if (!printAfter) {
                JFileChooser chooser = new JFileChooser(AppConfig.getExportDirectory().toFile());
                chooser.setSelectedFile(defaultPath.toFile());
                if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
                Path saved = pdfService.generateReceiptPdf(p, bill, utilityName, chooser.getSelectedFile().toPath());
                int open = JOptionPane.showConfirmDialog(this,
                        "Receipt PDF saved to:\n" + saved + "\n\nOpen PDF now?",
                        "Receipt Exported", JOptionPane.YES_NO_OPTION);
                if (open == JOptionPane.YES_OPTION) pdfService.openPdf(saved);
            } else {
                Path tempPdf = pdfService.generateReceiptPdf(p, bill, utilityName, defaultPath);
                pdfService.printPdf(tempPdf);
            }
        } catch (Exception ex) {
            UiUtils.showError(this, "Receipt PDF error: " + ex.getMessage());
        }
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.42;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.58;
        panel.add(comp, gbc);
    }

    private record BillItemWrapper(Bill bill) {
        @Override
        public String toString() {
            return bill.getBillNumber() + " - " + bill.getCustomerName()
                    + " (Bal: " + FormatUtils.formatCurrency(bill.getRemainingBalance()) + ")";
        }
    }
}
