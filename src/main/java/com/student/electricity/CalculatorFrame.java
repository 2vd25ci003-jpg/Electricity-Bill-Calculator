package com.student.electricity;

import com.student.electricity.config.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

public class CalculatorFrame extends JFrame {
    private final JTextField nameField = new JTextField();
    private final JTextField consumerField = new JTextField();
    private final JTextField previousField = new JTextField();
    private final JTextField currentField = new JTextField();
    private final JTextArea billArea = new JTextArea();
    private final JLabel unitsLabel = new JLabel("Units: —");
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    public CalculatorFrame() {
        setTitle("Electricity Bill Calculator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 650);
        setMinimumSize(new Dimension(680, 580));
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(new EmptyBorder(20, 22, 20, 22));
        root.setBackground(ThemeManager.MAIN_BG);
        setContentPane(root);

        JLabel title = new JLabel("Electricity Bill Calculator");
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(ThemeManager.PRIMARY_TEXT);
        JLabel subtitle = new JLabel("Residential usage • Slab-wise billing • Academic demo tariff");
        subtitle.setForeground(ThemeManager.SECONDARY_TEXT);

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);
        root.add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.add(buildInputPanel());
        content.add(buildResultPanel());
        root.add(content, BorderLayout.CENTER);

        JLabel footer = new JLabel("Note: Sample rates are illustrative. Edit TariffConfig.java to change the tariff.");
        footer.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.setForeground(ThemeManager.SECONDARY_TEXT);
        root.add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildInputPanel() {
        JPanel panel = cardPanel();
        panel.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 7, 7, 7);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel section = new JLabel("Customer details");
        section.setFont(new Font("SansSerif", Font.BOLD, 18));
        addRow(panel, c, 0, section, null);
        addRow(panel, c, 1, new JLabel("Customer name"), nameField);
        addRow(panel, c, 2, new JLabel("Consumer number"), consumerField);
        addRow(panel, c, 3, new JLabel("Previous meter reading"), previousField);
        addRow(panel, c, 4, new JLabel("Current meter reading"), currentField);

        unitsLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        unitsLabel.setForeground(ThemeManager.SECONDARY_ACCENT);
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2;
        panel.add(unitsLabel, c);

        JButton calculate = new JButton("Calculate bill");
        calculate.setFont(new Font("SansSerif", Font.BOLD, 14));
        calculate.setBackground(ThemeManager.PRIMARY_ACCENT);
        calculate.setForeground(ThemeManager.MAIN_BG);
        calculate.setFocusPainted(false);
        calculate.addActionListener(e -> calculateBill());

        JButton reset = new JButton("Reset");
        reset.addActionListener(e -> resetForm());

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(calculate);
        buttons.add(reset);
        c.gridy = 6;
        panel.add(buttons, c);

        JLabel tariff = new JLabel("<html><b>Demo tariff</b><br>0–50: ₹4/unit<br>51–100: ₹5/unit<br>101–200: ₹6.50/unit<br>Above 200: ₹7.50/unit<br>Fixed charge: ₹75 • Duty: 5%</html>");
        tariff.setForeground(ThemeManager.SECONDARY_TEXT);
        c.gridy = 7;
        panel.add(tariff, c);
        return panel;
    }

    private JPanel buildResultPanel() {
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(8, 8));
        JLabel heading = new JLabel("Bill summary");
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        panel.add(heading, BorderLayout.NORTH);

        billArea.setEditable(false);
        billArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        billArea.setText("Enter the customer details and meter readings,\nthen click Calculate bill.");
        billArea.setLineWrap(false);
        JScrollPane scroll = new JScrollPane(billArea);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel cardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(ThemeManager.CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER),
                new EmptyBorder(14, 14, 14, 14)));
        return panel;
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row, JComponent label, JTextField field) {
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = row; c.weightx = 0.9;
        panel.add(label, c);
        if (field != null) {
            field.setColumns(12);
            c.gridx = 1; c.weightx = 1.1;
            panel.add(field, c);
        } else {
            c.gridx = 1; c.weightx = 1.1;
            panel.add(Box.createHorizontalStrut(1), c);
        }
    }

    private void calculateBill() {
        try {
            String customer = nameField.getText().trim();
            String consumer = consumerField.getText().trim();
            if (customer.isEmpty() || consumer.isEmpty()) {
                throw new IllegalArgumentException("Please enter the customer name and consumer number.");
            }
            int previous = Integer.parseInt(previousField.getText().trim());
            int current = Integer.parseInt(currentField.getText().trim());

            BillResult result = new BillCalculator().calculate(previous, current);
            unitsLabel.setText("Units consumed: " + result.units());

            StringBuilder out = new StringBuilder();
            out.append("ELECTRICITY BILL\n");
            out.append("================================\n");
            out.append("Customer : ").append(customer).append('\n');
            out.append("Consumer : ").append(consumer).append('\n');
            out.append("Previous : ").append(previous).append(" units\n");
            out.append("Current  : ").append(current).append(" units\n");
            out.append("--------------------------------\n");
            out.append(String.format("%-18s %5s %8s %10s%n", "Slab", "Units", "Rate", "Amount"));
            out.append("--------------------------------\n");
            for (BillResult.SlabCharge row : result.slabCharges()) {
                out.append(String.format("%-18s %5d %7.2f %10s%n",
                        row.description(), row.units(), row.rate(), currency.format(row.amount())));
            }
            out.append("--------------------------------\n");
            out.append(String.format("%-20s %12s%n", "Energy charge", currency.format(result.energyCharge())));
            out.append(String.format("%-20s %12s%n", "Fixed charge", currency.format(result.fixedCharge())));
            out.append(String.format("%-20s %12s%n", "Electricity duty", currency.format(result.duty())));
            out.append("================================\n");
            out.append(String.format("%-20s %12s%n", "TOTAL DUE", currency.format(result.total())));
            out.append("\nTariff: illustrative academic/demo values.");
            billArea.setText(out.toString());
            billArea.setCaretPosition(0);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Please enter valid whole-number meter readings.", "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Check input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void resetForm() {
        nameField.setText("");
        consumerField.setText("");
        previousField.setText("");
        currentField.setText("");
        unitsLabel.setText("Units: —");
        billArea.setText("Enter the customer details and meter readings,\nthen click Calculate bill.");
    }
}
