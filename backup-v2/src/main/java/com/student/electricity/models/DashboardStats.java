package com.student.electricity.models;

public class DashboardStats {
    private int totalCustomers;
    private int totalBills;
    private double totalRevenue;
    private double pendingPayments;
    private int monthlyConsumption;

    public int getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(int totalCustomers) { this.totalCustomers = totalCustomers; }

    public int getTotalBills() { return totalBills; }
    public void setTotalBills(int totalBills) { this.totalBills = totalBills; }

    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }

    public double getPendingPayments() { return pendingPayments; }
    public void setPendingPayments(double pendingPayments) { this.pendingPayments = pendingPayments; }

    public int getMonthlyConsumption() { return monthlyConsumption; }
    public void setMonthlyConsumption(int monthlyConsumption) { this.monthlyConsumption = monthlyConsumption; }
}
