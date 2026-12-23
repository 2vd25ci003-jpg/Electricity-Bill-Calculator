package com.student.electricity.ui.dashboard;

import com.student.electricity.charts.ChartFactoryHelper;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.models.Customer;
import com.student.electricity.models.DashboardStats;
import com.student.electricity.models.Payment;
import com.student.electricity.ui.components.StatCard;
import com.student.electricity.utils.DateUtils;
import com.student.electricity.utils.FormatUtils;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Main Dashboard displaying live SQLite KPIs, JFreeChart charts, and recent activity tables.
 */
public class DashboardPanel extends JPanel {
    private final AppController controller;

    private final StatCard customersCard = new StatCard("TOTAL CUSTOMERS", "0", "Registered accounts", ThemeManager.PRIMARY_ACCENT);
    private final StatCard billsCard = new StatCard("TOTAL BILLS", "0", "Active generated bills", ThemeManager.HIGHLIGHT);
    private final StatCard revenueCard = new StatCard("TOTAL REVENUE", "0.00", "Collected payments", ThemeManager.SECONDARY_ACCENT);
    private final StatCard pendingCard = new StatCard("PENDING PAYMENTS", "0.00", "Unpaid & partial balance", ThemeManager.WARNING);
    private final StatCard consumptionCard = new StatCard("MONTHLY CONSUMPTION", "0 kWh", "Latest billing month", ThemeManager.SUCCESS);

    private final JPanel chartsContainer = new JPanel(new GridLayout(1, 2, 16, 0));
    private final DefaultTableModel recentTxModel = new DefaultTableModel(
            new String[]{"Receipt #", "Customer", "Bill #", "Method", "Amount", "Date"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final DefaultTableModel recentCustomersModel = new DefaultTableModel(
            new String[]{"Consumer ID", "Name", "Type", "City", "Registered"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable txTable = new JTable(recentTxModel);
    private final JTable custTable = new JTable(recentCustomersModel);

    public DashboardPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Top KPI Grid
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(customersCard);
        kpiGrid.add(billsCard);
        kpiGrid.add(revenueCard);
        kpiGrid.add(pendingCard);
        kpiGrid.add(consumptionCard);
        add(kpiGrid, BorderLayout.NORTH);

        // Center: Charts + Tables
        JPanel centerStack = new JPanel(new GridLayout(2, 1, 0, 16));
        centerStack.setOpaque(false);

        chartsContainer.setOpaque(false);
        centerStack.add(chartsContainer);

        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 16, 0));
        tablesRow.setOpaque(false);

        UiUtils.styleTable(txTable);
        JPanel txCard = UiUtils.createCard(new BorderLayout(0, 10), 14);
        txCard.add(UiUtils.createSectionTitle("Recent Transactions"), BorderLayout.NORTH);
        txCard.add(new JScrollPane(txTable), BorderLayout.CENTER);

        UiUtils.styleTable(custTable);
        JPanel custCard = UiUtils.createCard(new BorderLayout(0, 10), 14);
        custCard.add(UiUtils.createSectionTitle("Recent Customers"), BorderLayout.NORTH);
        custCard.add(new JScrollPane(custTable), BorderLayout.CENTER);

        tablesRow.add(txCard);
        tablesRow.add(custCard);
        centerStack.add(tablesRow);

        add(centerStack, BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        UiUtils.styleTable(txTable);
        UiUtils.styleTable(custTable);
        DashboardStats stats = controller.getAnalyticsService().getDashboardStats();
        customersCard.setValue(String.valueOf(stats.getTotalCustomers()));
        billsCard.setValue(String.valueOf(stats.getTotalBills()));
        revenueCard.setValue(FormatUtils.formatCurrency(stats.getTotalRevenue()));
        pendingCard.setValue(FormatUtils.formatCurrency(stats.getPendingPayments()));
        consumptionCard.setValue(stats.getMonthlyConsumption() + " kWh");

        customersCard.refreshColors();
        billsCard.refreshColors();
        revenueCard.refreshColors();
        pendingCard.refreshColors();
        consumptionCard.refreshColors();

        // Charts
        chartsContainer.removeAll();
        JPanel revCard = UiUtils.createCard(new BorderLayout(), 10);
        revCard.add(ChartFactoryHelper.createBarChart(
                "Monthly Revenue", "Month", "Amount",
                controller.getAnalyticsService().getMonthlyRevenue(),
                ThemeManager.PRIMARY_ACCENT), BorderLayout.CENTER);

        JPanel consCard = UiUtils.createCard(new BorderLayout(), 10);
        consCard.add(ChartFactoryHelper.createLineChart(
                "Monthly Consumption (kWh)", "Month", "Units (kWh)",
                controller.getAnalyticsService().getMonthlyConsumption(),
                ThemeManager.SECONDARY_ACCENT), BorderLayout.CENTER);

        chartsContainer.add(revCard);
        chartsContainer.add(consCard);
        chartsContainer.revalidate();
        chartsContainer.repaint();

        // Recent Transactions
        recentTxModel.setRowCount(0);
        List<Payment> payments = controller.getPaymentService().getRecentPayments(6);
        for (Payment p : payments) {
            recentTxModel.addRow(new Object[]{
                    p.getReceiptNumber(),
                    p.getCustomerName(),
                    p.getBillNumber(),
                    p.getPaymentMethod().getDisplayName(),
                    FormatUtils.formatCurrency(p.getAmountPaid()),
                    DateUtils.formatDisplay(p.getPaymentDate())
            });
        }

        // Recent Customers
        recentCustomersModel.setRowCount(0);
        List<Customer> customers = controller.getCustomerService().getRecentCustomers(6);
        for (Customer c : customers) {
            recentCustomersModel.addRow(new Object[]{
                    c.getConsumerId(),
                    c.getFullName(),
                    c.getConnectionType().getDisplayName(),
                    c.getCity(),
                    DateUtils.formatDisplay(c.getRegistrationDate())
            });
        }
    }
}
