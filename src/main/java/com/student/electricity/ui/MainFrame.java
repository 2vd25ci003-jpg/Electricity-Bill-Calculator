package com.student.electricity.ui;

import com.student.electricity.config.AppConfig;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.controllers.AppController;
import com.student.electricity.ui.billing.BillingPanel;
import com.student.electricity.ui.components.SidebarPanel;
import com.student.electricity.ui.components.TopBarPanel;
import com.student.electricity.ui.customers.CustomersPanel;
import com.student.electricity.ui.dashboard.DashboardPanel;
import com.student.electricity.ui.meter.MeterReadingsPanel;
import com.student.electricity.ui.payments.PaymentsPanel;
import com.student.electricity.ui.reports.AnalyticsPanel;
import com.student.electricity.ui.settings.SettingsPanel;

import javax.swing.*;
import java.awt.*;

/**
 * Main application window for Electricity Billing Management System V2.0.
 */
public class MainFrame extends JFrame {
    private final AppController controller;
    private final SidebarPanel sidebar;
    private final TopBarPanel topBar;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);

    private final DashboardPanel dashboardPanel;
    private final CustomersPanel customersPanel;
    private final MeterReadingsPanel meterPanel;
    private final BillingPanel billingPanel;
    private final PaymentsPanel paymentsPanel;
    private final AnalyticsPanel analyticsPanel;
    private final SettingsPanel settingsPanel;

    public MainFrame(AppController controller) {
        this.controller = controller;
        setTitle(AppConfig.APP_NAME + " V" + AppConfig.APP_VERSION);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);

        this.sidebar = new SidebarPanel(this::navigateTo);
        this.topBar = new TopBarPanel(this::toggleTheme, () -> BillingPanel.showQuickCalculatorDialog(this, controller));

        this.dashboardPanel = new DashboardPanel(controller);
        this.customersPanel = new CustomersPanel(controller);
        this.meterPanel = new MeterReadingsPanel(controller);
        this.billingPanel = new BillingPanel(controller);
        this.paymentsPanel = new PaymentsPanel(controller);
        this.analyticsPanel = new AnalyticsPanel(controller);
        this.settingsPanel = new SettingsPanel(controller);

        contentArea.setOpaque(true);
        contentArea.setBackground(ThemeManager.windowBg());
        contentArea.add(dashboardPanel, "DASHBOARD");
        contentArea.add(customersPanel, "CUSTOMERS");
        contentArea.add(meterPanel, "METER");
        contentArea.add(billingPanel, "BILLING");
        contentArea.add(paymentsPanel, "PAYMENTS");
        contentArea.add(analyticsPanel, "ANALYTICS");
        contentArea.add(settingsPanel, "SETTINGS");

        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.add(topBar, BorderLayout.NORTH);
        rightContainer.add(contentArea, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(rightContainer, BorderLayout.CENTER);

        controller.addDataChangeListener(this::refreshAllPanels);
        ThemeManager.addThemeListener(this::applyThemeColors);
    }

    private void navigateTo(String route) {
        cardLayout.show(contentArea, route);
        switch (route) {
            case "DASHBOARD" -> {
                topBar.setHeader("Dashboard", "Overview of customers, billing, revenue, and consumption");
                dashboardPanel.refreshData();
            }
            case "CUSTOMERS" -> {
                topBar.setHeader("Customer Management", "Add, edit, search, and manage consumer accounts");
                customersPanel.refreshData();
            }
            case "METER" -> {
                topBar.setHeader("Meter Reading Management", "Record monthly readings with duplicate prevention");
                meterPanel.refreshData();
            }
            case "BILLING" -> {
                topBar.setHeader("Bill Management & Generation", "Generate slab-wise bills, export PDFs, and print");
                billingPanel.refreshData();
            }
            case "PAYMENTS" -> {
                topBar.setHeader("Payment Management & Receipts", "Record full or partial payments and issue PDF receipts");
                paymentsPanel.refreshData();
            }
            case "ANALYTICS" -> {
                topBar.setHeader("Analytics & Reports", "Visual insights powered by JFreeChart");
                analyticsPanel.refreshData();
            }
            case "SETTINGS" -> {
                topBar.setHeader("Settings & Database", "Configure theme, currency, tariffs, and SQLite backup/restore");
                settingsPanel.refreshData();
            }
        }
    }

    private void toggleTheme() {
        ThemeManager.ThemeMode next = ThemeManager.isDark()
                ? ThemeManager.ThemeMode.LIGHT
                : ThemeManager.ThemeMode.DARK;
        controller.getSettingsService().saveTheme(next);
    }

    private void applyThemeColors() {
        contentArea.setBackground(ThemeManager.windowBg());
        sidebar.refreshTheme();
        topBar.refreshTheme();
        refreshAllPanels();
    }

    private void refreshAllPanels() {
        dashboardPanel.refreshData();
        customersPanel.refreshData();
        meterPanel.refreshData();
        billingPanel.refreshData();
        paymentsPanel.refreshData();
        analyticsPanel.refreshData();
        settingsPanel.refreshData();
    }
}
