# Electricity Billing Management System V2.0 (Java)

A complete, offline desktop application built with **Java 17+**, **Java Swing**, **FlatLaf**, **SQLite (JDBC)**, **JFreeChart**, and **Apache PDFBox**.

## Features
- **Modern Dashboard**: Live SQLite KPIs (Total Customers, Total Bills, Total Revenue, Pending Payments, Monthly Consumption), Revenue & Consumption charts, Recent Transactions, and Recent Customers.
- **Customer Management**: Full CRUD, search, auto-generated Consumer IDs (`EB-YYYY-XXXX`), validation, and detail view.
- **Meter Reading Management**: Auto-loaded previous reading, live unit calculation, duplicate reading prevention per customer/month, and reading history.
- **Billing Engine & Management**: Progressive slab-wise calculations for Residential & Commercial tariffs, fixed charges, electricity duty, additional charges, subsidies/discounts, previous outstanding balance, bill cancellation with validation, and Quick Bill Calculator.
- **Payment Management**: Full & partial payments, 5 payment methods (Cash, UPI, Debit Card, Credit Card, Bank Transfer — recorded locally for academic demonstration), transaction references, and payment history.
- **PDF Generation & Printing**: Professional Electricity Bills and Payment Receipts via Apache PDFBox (save, open, print).
- **Analytics**: 6 interactive JFreeChart visualizations (Monthly Revenue, Monthly Consumption, Payment Methods, Customer Types, Residential vs Commercial Consumption, Outstanding Analysis).
- **Settings & Database**: Dark/Light theme switching, currency configuration, editable tariff rates, SQLite backup & restore.

## Run Instructions
Requires **JDK 17+** and **Apache Maven**.

```bash
mvn clean test
mvn exec:java
```

On Windows, you can also double-click `run.bat`.
