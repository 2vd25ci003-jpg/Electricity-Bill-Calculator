package com.student.electricity.ui.reports;

import com.student.electricity.charts.ChartFactoryHelper;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.services.AnalyticsService;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Analytics & Reports screen powered by JFreeChart.
 */
public class AnalyticsPanel extends JPanel {
    private final AppController controller;
    private final JPanel grid = new JPanel(new GridLayout(2, 3, 14, 14));

    public AnalyticsPanel(AppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel topBar = UiUtils.createCard(new BorderLayout(), 12);
        topBar.add(UiUtils.createSectionTitle("Energy & Financial Analytics (JFreeChart)"), BorderLayout.WEST);
        JButton refreshBtn = UiUtils.createPrimaryButton("Refresh Charts");
        refreshBtn.addActionListener(e -> refreshData());
        topBar.add(refreshBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        grid.setOpaque(false);
        add(grid, BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        grid.removeAll();
        AnalyticsService analytics = controller.getAnalyticsService();

        grid.add(wrapChartCard(ChartFactoryHelper.createBarChart(
                "Monthly Revenue", "Month", "Amount",
                analytics.getMonthlyRevenue(), ThemeManager.PRIMARY_ACCENT)));

        grid.add(wrapChartCard(ChartFactoryHelper.createLineChart(
                "Monthly Consumption (kWh)", "Month", "Units",
                analytics.getMonthlyConsumption(), ThemeManager.SECONDARY_ACCENT)));

        grid.add(wrapChartCard(ChartFactoryHelper.createPieChart(
                "Payment Methods", analytics.getPaymentMethodBreakdown())));

        grid.add(wrapChartCard(ChartFactoryHelper.createPieChart(
                "Customer Connection Types", analytics.getCustomerTypeBreakdown())));

        grid.add(wrapChartCard(ChartFactoryHelper.createBarChart(
                "Residential vs Commercial (kWh)", "Type", "Units (kWh)",
                analytics.getConsumptionByConnectionType(), ThemeManager.SECONDARY_ACCENT)));

        grid.add(wrapChartCard(ChartFactoryHelper.createBarChart(
                "Bill Status & Outstanding", "Status", "Amount",
                analytics.getOutstandingByStatus(), ThemeManager.DANGER)));

        grid.revalidate();
        grid.repaint();
    }

    private JPanel wrapChartCard(JPanel chartPanel) {
        JPanel card = UiUtils.createCard(new BorderLayout(), 10);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }
}
