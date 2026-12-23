package com.student.electricity.controllers;

import com.student.electricity.database.DatabaseManager;
import com.student.electricity.repositories.*;
import com.student.electricity.services.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Central application controller wiring repositories, services, and UI refresh notifications.
 */
public class AppController {
    private final DatabaseManager dbManager;
    private final CustomerService customerService;
    private final MeterReadingService meterReadingService;
    private final BillingEngine billingEngine;
    private final BillingService billingService;
    private final PaymentService paymentService;
    private final AnalyticsService analyticsService;
    private final SettingsService settingsService;
    private final List<Runnable> dataChangeListeners = new ArrayList<>();

    public AppController() {
        this(DatabaseManager.getInstance());
    }

    public AppController(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        CustomerRepository customerRepo = new CustomerRepository(dbManager);
        MeterReadingRepository meterRepo = new MeterReadingRepository(dbManager);
        BillRepository billRepo = new BillRepository(dbManager);
        PaymentRepository paymentRepo = new PaymentRepository(dbManager);
        TariffRepository tariffRepo = new TariffRepository(dbManager);
        SettingsRepository settingsRepo = new SettingsRepository(dbManager);

        this.billingEngine = new BillingEngine();
        this.customerService = new CustomerService(customerRepo);
        this.meterReadingService = new MeterReadingService(meterRepo);
        this.billingService = new BillingService(billRepo, customerRepo, tariffRepo, billingEngine);
        this.paymentService = new PaymentService(dbManager, paymentRepo, billRepo);
        this.analyticsService = new AnalyticsService(dbManager, customerRepo, billRepo, paymentRepo);
        this.settingsService = new SettingsService(dbManager, settingsRepo, tariffRepo);

        // Initialize currency symbol from saved settings
        this.settingsService.getCurrencySymbol();
    }

    public DatabaseManager getDbManager() { return dbManager; }
    public CustomerService getCustomerService() { return customerService; }
    public MeterReadingService getMeterReadingService() { return meterReadingService; }
    public BillingEngine getBillingEngine() { return billingEngine; }
    public BillingService getBillingService() { return billingService; }
    public PaymentService getPaymentService() { return paymentService; }
    public AnalyticsService getAnalyticsService() { return analyticsService; }
    public SettingsService getSettingsService() { return settingsService; }

    public void addDataChangeListener(Runnable listener) {
        if (listener != null && !dataChangeListeners.contains(listener)) {
            dataChangeListeners.add(listener);
        }
    }

    public void notifyDataChanged() {
        for (Runnable listener : List.copyOf(dataChangeListeners)) {
            listener.run();
        }
    }
}
