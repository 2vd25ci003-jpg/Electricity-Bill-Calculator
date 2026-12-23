package com.student.electricity.desktop.javafx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.electricity.desktop.sync.DesktopPdfAndCsvService;
import com.student.electricity.desktop.sync.LocalDatabase;
import com.student.electricity.desktop.sync.SyncClient;
import com.student.electricity.shared.billing.BillingEngine;
import com.student.electricity.shared.models.*;
import com.student.electricity.shared.utilities.DateUtils;
import com.student.electricity.shared.utilities.FormatUtils;
import com.student.electricity.shared.validation.ValidationUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * Main JavaFX Shell implementing Dashboard, Customers, Billing & Calculator, Payments, Reports, and Sync Settings.
 */
public class MainShellView extends BorderPane {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final LocalDatabase db;
    private final SyncClient syncClient;
    private final BillingEngine billingEngine = new BillingEngine();
    private final DesktopPdfAndCsvService exportService = new DesktopPdfAndCsvService();

    private final StackPane contentArea = new StackPane();
    private final Label titleLabel = new Label("Dashboard");
    private final Label syncBadge = new Label("Offline SQLite Ready");

    public MainShellView(LocalDatabase db, SyncClient syncClient) {
        this.db = db;
        this.syncClient = syncClient;
        setLeft(buildSidebar());
        setTop(buildTopBar());
        setCenter(contentArea);
        showDashboard();
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(235);

        Label brand = new Label("EBMS V3.0");
        brand.getStyleClass().add("heading-lg");
        Label sub = new Label("Graphite Luxe • JavaFX");
        sub.setStyle("-fx-text-fill: #D9A441; -fx-font-size: 11px;");
        VBox brandBox = new VBox(2, brand, sub);
        brandBox.setPadding(new Insets(0, 6, 18, 6));

        Button navDash = navBtn("Dashboard", this::showDashboard);
        Button navCust = navBtn("Customers", this::showCustomers);
        Button navBill = navBtn("Billing & Calculator", this::showBilling);
        Button navPay = navBtn("Payments", this::showPayments);
        Button navRep = navBtn("Reports & Sync", this::showReportsAndSettings);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label footer = new Label("Windows Desktop • Offline + Sync");
        footer.getStyleClass().add("text-muted");

        sidebar.getChildren().addAll(brandBox, navDash, navCust, navBill, navPay, navRep, spacer, footer);
        return sidebar;
    }

    private Button navBtn(String text, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> action.run());
        return b;
    }

    private HBox buildTopBar() {
        HBox top = new HBox(12);
        top.getStyleClass().add("topbar");
        top.setAlignment(Pos.CENTER_LEFT);
        titleLabel.getStyleClass().add("heading-lg");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        syncBadge.setStyle("-fx-text-fill: #D9A441; -fx-font-weight: bold;");
        Button syncNowBtn = new Button("Sync Pending (" + db.getPendingSyncCount() + ")");
        syncNowBtn.getStyleClass().add("btn-gold");
        syncNowBtn.setOnAction(e -> {
            try {
                int pushed = syncClient.pushPendingQueue(db);
                syncBadge.setText("Synced " + pushed + " item(s)");
                syncNowBtn.setText("Sync Pending (" + db.getPendingSyncCount() + ")");
            } catch (Exception ex) {
                showAlert("Sync Status", "Backend offline or unauthenticated: " + ex.getMessage());
            }
        });
        top.getChildren().addAll(titleLabel, spacer, syncBadge, syncNowBtn);
        return top;
    }

    private void setView(String title, Node node) {
        titleLabel.setText(title);
        contentArea.getChildren().setAll(node);
    }

    private void showDashboard() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(18));

        List<Customer> customers = db.getAllCustomers();
        List<Bill> bills = db.getAllBills();
        List<Payment> payments = db.getAllPayments();
        double revenue = payments.stream().mapToDouble(Payment::getAmountPaid).sum();
        double pending = bills.stream().mapToDouble(Bill::getRemainingBalance).sum();

        HBox kpis = new HBox(14,
                statCard("TOTAL CUSTOMERS", String.valueOf(customers.size()), "#10B981"),
                statCard("TOTAL BILLS", String.valueOf(bills.size()), "#F5F1E8"),
                statCard("TOTAL REVENUE", FormatUtils.formatCurrency(revenue), "#D9A441"),
                statCard("PENDING BALANCE", FormatUtils.formatCurrency(pending), "#EF6461")
        );

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Bill Amounts by Consumer");
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Total Payable");
        for (Bill b : bills) {
            series.getData().add(new XYChart.Data<>(b.getBillNumber(), b.getTotalPayable()));
        }
        chart.getData().add(series);
        VBox chartCard = new VBox(chart);
        chartCard.getStyleClass().add("card");
        VBox.setVgrow(chartCard, Priority.ALWAYS);

        root.getChildren().addAll(kpis, chartCard);
        setView("Dashboard", root);
    }

    private VBox statCard(String title, String val, String accentHex) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        Label t = new Label(title);
        t.setStyle("-fx-text-fill: " + accentHex + "; -fx-font-size: 11px; -fx-font-weight: bold;");
        Label v = new Label(val);
        v.getStyleClass().add("stat-value");
        card.getChildren().addAll(t, v);
        return card;
    }

    private void showCustomers() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18));

        TableView<Customer> table = new TableView<>();
        table.getColumns().add(col("Consumer ID", c -> c.getConsumerId()));
        table.getColumns().add(col("Full Name", c -> c.getFullName()));
        table.getColumns().add(col("Mobile", c -> c.getMobile()));
        table.getColumns().add(col("City", c -> c.getCity()));
        table.getColumns().add(col("Type", c -> c.getConnectionType().getDisplayName()));
        table.getColumns().add(col("Sync", c -> c.getSyncStatus().name()));
        table.getItems().setAll(db.getAllCustomers());

        TextField nameF = new TextField(); nameF.setPromptText("Full Name");
        TextField mobF = new TextField(); mobF.setPromptText("10-digit Mobile");
        TextField addrF = new TextField(); addrF.setPromptText("Address");
        TextField cityF = new TextField(); cityF.setPromptText("City");
        TextField stateF = new TextField(); stateF.setPromptText("State");
        TextField pinF = new TextField(); pinF.setPromptText("6-digit PIN");
        ComboBox<ConnectionType> typeBox = new ComboBox<>();
        typeBox.getItems().setAll(ConnectionType.values());
        typeBox.setValue(ConnectionType.RESIDENTIAL);

        Button addBtn = new Button("+ Add Customer");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> {
            try {
                ValidationUtils.requireNonBlank(nameF.getText(), "Name");
                ValidationUtils.validateMobile(mobF.getText());
                ValidationUtils.requireNonBlank(addrF.getText(), "Address");
                ValidationUtils.requireNonBlank(cityF.getText(), "City");
                ValidationUtils.requireNonBlank(stateF.getText(), "State");
                ValidationUtils.validatePinCode(pinF.getText());

                Customer c = new Customer();
                c.setFullName(nameF.getText().trim());
                c.setMobile(mobF.getText().trim());
                c.setAddress(addrF.getText().trim());
                c.setCity(cityF.getText().trim());
                c.setState(stateF.getText().trim());
                c.setPinCode(pinF.getText().trim());
                c.setConnectionType(typeBox.getValue());
                db.saveCustomerOffline(c, MAPPER.writeValueAsString(c));
                table.getItems().setAll(db.getAllCustomers());
                nameF.clear(); mobF.clear(); addrF.clear(); cityF.clear(); stateF.clear(); pinF.clear();
            } catch (Exception ex) {
                showAlert("Validation", ex.getMessage());
            }
        });

        Button csvBtn = new Button("Export CSV");
        csvBtn.getStyleClass().add("btn-gold");
        csvBtn.setOnAction(e -> {
            try {
                Path p = exportService.exportCustomersCsv(db.getAllCustomers(), Paths.get("exports", "customers.csv"));
                showAlert("CSV Exported", "Saved to: " + p.toAbsolutePath());
            } catch (Exception ex) {
                showAlert("Export Error", ex.getMessage());
            }
        });

        HBox form = new HBox(8, nameF, mobF, addrF, cityF, stateF, pinF, typeBox, addBtn, csvBtn);
        form.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(form, table);
        setView("Customer Management", root);
    }

    private void showBilling() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18));

        ComboBox<Customer> custBox = new ComboBox<>();
        custBox.getItems().setAll(db.getAllCustomers());
        if (!custBox.getItems().isEmpty()) custBox.setValue(custBox.getItems().get(0));

        TextField prevF = new TextField("0");
        TextField currF = new TextField("220");
        TextField monthF = new TextField(DateUtils.currentBillingMonth());

        TableView<Bill> table = new TableView<>();
        table.getColumns().add(col("Bill #", Bill::getBillNumber));
        table.getColumns().add(col("Customer", Bill::getCustomerName));
        table.getColumns().add(col("Month", Bill::getBillingMonth));
        table.getColumns().add(col("Units", b -> b.getUnitsConsumed() + " kWh"));
        table.getColumns().add(col("Total", b -> FormatUtils.formatCurrency(b.getTotalPayable())));
        table.getColumns().add(col("Status", b -> b.getStatus().getDisplayName()));
        table.getItems().setAll(db.getAllBills());

        Button genBtn = new Button("Calculate & Generate Bill");
        genBtn.getStyleClass().add("btn-primary");
        genBtn.setOnAction(e -> {
            try {
                Customer c = custBox.getValue();
                if (c == null) throw new IllegalArgumentException("Select a customer.");
                int prev = Integer.parseInt(prevF.getText().trim());
                int curr = Integer.parseInt(currF.getText().trim());
                ValidationUtils.validateBillingMonth(monthF.getText());
                Tariff tariff = db.getTariff(c.getConnectionType());
                BillingEngine.CalculationOutput out = billingEngine.calculate(prev, curr, tariff, tariff.getDefaultAdditionalCharge(), 0, 0);

                Bill bill = new Bill();
                bill.setBillNumber("BILL-" + LocalDate.now().toString().replace("-", "").substring(0, 6) + "-" + String.format("%04d", db.getAllBills().size() + 1));
                bill.setCustomerId(c.getId());
                bill.setCustomerName(c.getFullName());
                bill.setConsumerId(c.getConsumerId());
                bill.setConnectionType(c.getConnectionType());
                bill.setPreviousReading(prev);
                bill.setCurrentReading(curr);
                bill.setUnitsConsumed(out.unitsConsumed());
                bill.setEnergyCharge(out.energyCharge());
                bill.setFixedCharge(out.fixedCharge());
                bill.setElectricityDuty(out.electricityDuty());
                bill.setAdditionalCharges(out.additionalCharges());
                bill.setSubsidyDiscount(out.subsidyDiscount());
                bill.setPreviousOutstanding(out.previousOutstanding());
                bill.setTotalPayable(out.totalPayable());
                bill.setBillingMonth(monthF.getText().trim());
                db.saveBill(bill);
                table.getItems().setAll(db.getAllBills());
            } catch (Exception ex) {
                showAlert("Billing Error", ex.getMessage());
            }
        });

        Button pdfBtn = new Button("Export Selected PDF");
        pdfBtn.getStyleClass().add("btn-gold");
        pdfBtn.setOnAction(e -> {
            Bill b = table.getSelectionModel().getSelectedItem();
            if (b == null) { showAlert("Select Bill", "Select a bill row first."); return; }
            try {
                Path p = exportService.exportBillPdf(b, Paths.get("exports", b.getBillNumber() + ".pdf"));
                showAlert("PDF Saved", "Exported to: " + p.toAbsolutePath());
            } catch (Exception ex) {
                showAlert("PDF Error", ex.getMessage());
            }
        });

        HBox bar = new HBox(10, custBox, new Label("Prev:"), prevF, new Label("Curr:"), currF, new Label("Month:"), monthF, genBtn, pdfBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(bar, table);
        setView("Billing & Shared Calculator", root);
    }

    private void showPayments() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18));

        TableView<Payment> table = new TableView<>();
        table.getColumns().add(col("Receipt #", Payment::getReceiptNumber));
        table.getColumns().add(col("Bill #", Payment::getBillNumber));
        table.getColumns().add(col("Customer", Payment::getCustomerName));
        table.getColumns().add(col("Amount", p -> FormatUtils.formatCurrency(p.getAmountPaid())));
        table.getColumns().add(col("Method", p -> p.getPaymentMethod().getDisplayName()));
        table.getColumns().add(col("Date", p -> DateUtils.formatDisplay(p.getPaymentDate())));
        table.getItems().setAll(db.getAllPayments());

        ComboBox<Bill> billBox = new ComboBox<>();
        billBox.getItems().setAll(db.getAllBills().stream().filter(b -> b.getRemainingBalance() > 0).toList());
        if (!billBox.getItems().isEmpty()) billBox.setValue(billBox.getItems().get(0));
        TextField amtF = new TextField("500");
        ComboBox<PaymentMethod> methodBox = new ComboBox<>();
        methodBox.getItems().setAll(PaymentMethod.values());
        methodBox.setValue(PaymentMethod.UPI);

        Button payBtn = new Button("Record Payment");
        payBtn.getStyleClass().add("btn-primary");
        payBtn.setOnAction(e -> {
            try {
                Bill b = billBox.getValue();
                if (b == null) throw new IllegalArgumentException("No unpaid bill selected.");
                double amt = Double.parseDouble(amtF.getText().trim());
                db.recordPayment(b, amt, methodBox.getValue(), "LOCAL-" + System.currentTimeMillis());
                table.getItems().setAll(db.getAllPayments());
                billBox.getItems().setAll(db.getAllBills().stream().filter(x -> x.getRemainingBalance() > 0).toList());
            } catch (Exception ex) {
                showAlert("Payment Error", ex.getMessage());
            }
        });

        HBox bar = new HBox(10, billBox, amtF, methodBox, payBtn);
        bar.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(bar, table);
        setView("Payments & Receipts", root);
    }

    private void showReportsAndSettings() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18));

        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        TextField urlField = new TextField(syncClient.getBaseUrl());
        TextField userField = new TextField("admin");
        PasswordField passField = new PasswordField();
        passField.setPromptText("Backend Password");
        Button connectBtn = new Button("Connect & Authenticate Backend");
        connectBtn.getStyleClass().add("btn-primary");
        Label statusLbl = new Label("Status: Local Offline Mode");
        connectBtn.setOnAction(e -> {
            try {
                syncClient.setBaseUrl(urlField.getText());
                syncClient.login(userField.getText().trim(), passField.getText());
                statusLbl.setText("Connected & Authenticated to " + syncClient.getBaseUrl());
                syncBadge.setText("Online • Authenticated");
            } catch (Exception ex) {
                statusLbl.setText("Connection failed: " + ex.getMessage());
            }
        });

        Button csvBillsBtn = new Button("Export Bills CSV");
        csvBillsBtn.getStyleClass().add("btn-gold");
        csvBillsBtn.setOnAction(e -> {
            try {
                Path p = exportService.exportBillsCsv(db.getAllBills(), Paths.get("exports", "bills.csv"));
                showAlert("CSV Exported", "Saved to: " + p.toAbsolutePath());
            } catch (Exception ex) {
                showAlert("Export Error", ex.getMessage());
            }
        });

        card.getChildren().addAll(
                new Label("Centralized Spring Boot Backend Synchronization"),
                new HBox(10, new Label("Server URL:"), urlField, new Label("User:"), userField, passField, connectBtn),
                statusLbl,
                csvBillsBtn
        );
        root.getChildren().add(card);
        setView("Reports & Synchronization Settings", root);
    }

    private <T> TableColumn<T, String> col(String title, java.util.function.Function<T, String> mapper) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(data -> new SimpleStringProperty(mapper.apply(data.getValue())));
        return c;
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }
}
