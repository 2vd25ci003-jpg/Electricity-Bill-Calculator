package com.student.electricity.ui.customers;

import com.student.electricity.controllers.AppController;
import com.student.electricity.models.ConnectionType;
import com.student.electricity.models.Customer;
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
 * Customer Management screen: CRUD, search, consumer ID generation, details view, and validation.
 */
public class CustomersPanel extends JPanel {
    private final AppController controller;
    private final JTextField searchField = new JTextField(22);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Consumer ID", "Full Name", "Mobile", "Email", "City", "State", "Type", "Registered"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<Customer> displayedCustomers = new ArrayList<>();

    public CustomersPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Toolbar Card
        JPanel toolbar = UiUtils.createCard(new BorderLayout(12, 0), 14);
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search by ID, name, mobile, city...");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshTable(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshTable(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        searchBox.add(new JLabel("Search:"));
        searchBox.add(searchField);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setOpaque(false);
        JButton addBtn = UiUtils.createPrimaryButton("+ Add Customer");
        JButton viewBtn = UiUtils.createSecondaryButton("View Details");
        JButton editBtn = UiUtils.createSecondaryButton("Edit");
        JButton deleteBtn = UiUtils.createDangerButton("Delete");

        addBtn.addActionListener(e -> openCustomerDialog(null));
        viewBtn.addActionListener(e -> viewSelectedCustomer());
        editBtn.addActionListener(e -> editSelectedCustomer());
        deleteBtn.addActionListener(e -> deleteSelectedCustomer());

        btnGroup.add(addBtn);
        btnGroup.add(viewBtn);
        btnGroup.add(editBtn);
        btnGroup.add(deleteBtn);

        toolbar.add(searchBox, BorderLayout.WEST);
        toolbar.add(btnGroup, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        // Table Card
        JPanel tableCard = UiUtils.createCard(new BorderLayout(0, 10), 14);
        tableCard.add(UiUtils.createSectionTitle("Customer Directory"), BorderLayout.NORTH);
        UiUtils.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        refreshData();
    }

    public void refreshData() {
        UiUtils.styleTable(table);
        refreshTable();
    }

    private void refreshTable() {
        String query = searchField.getText();
        displayedCustomers = controller.getCustomerService().searchCustomers(query);
        tableModel.setRowCount(0);
        for (Customer c : displayedCustomers) {
            tableModel.addRow(new Object[]{
                    c.getConsumerId(),
                    c.getFullName(),
                    c.getMobile(),
                    c.getEmail() == null ? "-" : c.getEmail(),
                    c.getCity(),
                    c.getState(),
                    c.getConnectionType().getDisplayName(),
                    DateUtils.formatDisplay(c.getRegistrationDate())
            });
        }
    }

    private Customer getSelectedCustomer() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedCustomers.size()) {
            UiUtils.showError(this, "Please select a customer from the table first.");
            return null;
        }
        return displayedCustomers.get(row);
    }

    private void viewSelectedCustomer() {
        Customer c = getSelectedCustomer();
        if (c == null) return;

        String info = String.format("""
                Consumer ID      : %s
                Full Name        : %s
                Connection Type  : %s
                Mobile           : %s
                Email            : %s
                Address          : %s
                City / State     : %s, %s
                PIN Code         : %s
                Registration Date: %s
                """,
                c.getConsumerId(), c.getFullName(), c.getConnectionType().getDisplayName(),
                c.getMobile(), c.getEmail(), c.getAddress(), c.getCity(), c.getState(),
                c.getPinCode(), DateUtils.formatDisplay(c.getRegistrationDate()));

        JTextArea area = new JTextArea(info);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Customer Details - " + c.getConsumerId(), JOptionPane.INFORMATION_MESSAGE);
    }

    private void editSelectedCustomer() {
        Customer c = getSelectedCustomer();
        if (c != null) {
            openCustomerDialog(c);
        }
    }

    private void deleteSelectedCustomer() {
        Customer c = getSelectedCustomer();
        if (c == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete customer " + c.getFullName() + " (" + c.getConsumerId() + ")?\nAll associated meter readings, bills, and payments will also be removed.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            controller.getCustomerService().deleteCustomer(c.getId());
            controller.notifyDataChanged();
        }
    }

    private void openCustomerDialog(Customer existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Customer" : "Add New Customer", true);
        dialog.setSize(480, 520);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField consumerIdField = new JTextField(isEdit ? existing.getConsumerId() : controller.getCustomerService().generateConsumerId());
        consumerIdField.setEditable(false);
        JTextField nameField = new JTextField(isEdit ? existing.getFullName() : "");
        JTextField mobileField = new JTextField(isEdit ? existing.getMobile() : "");
        JTextField emailField = new JTextField(isEdit && existing.getEmail() != null ? existing.getEmail() : "");
        JTextField addressField = new JTextField(isEdit ? existing.getAddress() : "");
        JTextField cityField = new JTextField(isEdit ? existing.getCity() : "");
        JTextField stateField = new JTextField(isEdit ? existing.getState() : "");
        JTextField pinField = new JTextField(isEdit ? existing.getPinCode() : "");
        JComboBox<ConnectionType> typeBox = new JComboBox<>(ConnectionType.values());
        if (isEdit) typeBox.setSelectedItem(existing.getConnectionType());
        JTextField regDateField = new JTextField(isEdit ? DateUtils.formatIso(existing.getRegistrationDate()) : DateUtils.formatIso(LocalDate.now()));

        int r = 0;
        addFormRow(form, gbc, r++, "Consumer ID", consumerIdField);
        addFormRow(form, gbc, r++, "Full Name *", nameField);
        addFormRow(form, gbc, r++, "Mobile (10 digits) *", mobileField);
        addFormRow(form, gbc, r++, "Email", emailField);
        addFormRow(form, gbc, r++, "Address *", addressField);
        addFormRow(form, gbc, r++, "City *", cityField);
        addFormRow(form, gbc, r++, "State *", stateField);
        addFormRow(form, gbc, r++, "PIN Code (6 digits) *", pinField);
        addFormRow(form, gbc, r++, "Connection Type *", typeBox);
        addFormRow(form, gbc, r++, "Reg. Date (YYYY-MM-DD)", regDateField);

        JButton saveBtn = UiUtils.createPrimaryButton(isEdit ? "Update Customer" : "Save Customer");
        JButton cancelBtn = UiUtils.createSecondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        saveBtn.addActionListener(e -> {
            try {
                Customer c = isEdit ? existing : new Customer();
                c.setConsumerId(consumerIdField.getText().trim());
                c.setFullName(nameField.getText().trim());
                c.setMobile(mobileField.getText().trim());
                c.setEmail(emailField.getText().trim());
                c.setAddress(addressField.getText().trim());
                c.setCity(cityField.getText().trim());
                c.setState(stateField.getText().trim());
                c.setPinCode(pinField.getText().trim());
                c.setConnectionType((ConnectionType) typeBox.getSelectedItem());
                c.setRegistrationDate(DateUtils.parseIso(regDateField.getText()));

                if (isEdit) {
                    controller.getCustomerService().updateCustomer(c);
                } else {
                    controller.getCustomerService().createCustomer(c);
                }
                controller.notifyDataChanged();
                dialog.dispose();
            } catch (IllegalArgumentException ex) {
                UiUtils.showError(dialog, ex.getMessage());
            }
        });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        gbc.gridx = 0; gbc.gridy = r; gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 6, 4, 6);
        form.add(btnRow, gbc);

        dialog.setContentPane(form);
        dialog.setVisible(true);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.38;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 0.62;
        panel.add(comp, gbc);
    }
}
