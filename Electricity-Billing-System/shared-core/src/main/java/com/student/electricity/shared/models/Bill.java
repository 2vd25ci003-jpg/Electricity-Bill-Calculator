package com.student.electricity.shared.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Bill {
    private Long id;
    private String billNumber;
    private Long customerId;
    private String consumerId;
    private String customerName;
    private ConnectionType connectionType = ConnectionType.RESIDENTIAL;
    private Long meterReadingId;
    private int previousReading;
    private int currentReading;
    private int unitsConsumed;
    private double energyCharge;
    private double fixedCharge;
    private double electricityDuty;
    private double additionalCharges;
    private double subsidyDiscount;
    private double previousOutstanding;
    private double totalPayable;
    private double paidAmount;
    private BillStatus status = BillStatus.UNPAID;
    private LocalDate billDate = LocalDate.now();
    private LocalDate dueDate = LocalDate.now().plusDays(15);
    private String billingMonth;
    private String slabBreakdownSerialized;
    private String remarks;
    private List<BillSlabItem> slabItems = new ArrayList<>();
    private long updatedAt = System.currentTimeMillis();
    private SyncStatus syncStatus = SyncStatus.SYNCED;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBillNumber() { return billNumber; }
    public void setBillNumber(String billNumber) { this.billNumber = billNumber; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getConsumerId() { return consumerId; }
    public void setConsumerId(String consumerId) { this.consumerId = consumerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public ConnectionType getConnectionType() { return connectionType; }
    public void setConnectionType(ConnectionType connectionType) { this.connectionType = connectionType; }

    public Long getMeterReadingId() { return meterReadingId; }
    public void setMeterReadingId(Long meterReadingId) { this.meterReadingId = meterReadingId; }

    public int getPreviousReading() { return previousReading; }
    public void setPreviousReading(int previousReading) { this.previousReading = previousReading; }

    public int getCurrentReading() { return currentReading; }
    public void setCurrentReading(int currentReading) { this.currentReading = currentReading; }

    public int getUnitsConsumed() { return unitsConsumed; }
    public void setUnitsConsumed(int unitsConsumed) { this.unitsConsumed = unitsConsumed; }

    public double getEnergyCharge() { return energyCharge; }
    public void setEnergyCharge(double energyCharge) { this.energyCharge = energyCharge; }

    public double getFixedCharge() { return fixedCharge; }
    public void setFixedCharge(double fixedCharge) { this.fixedCharge = fixedCharge; }

    public double getElectricityDuty() { return electricityDuty; }
    public void setElectricityDuty(double electricityDuty) { this.electricityDuty = electricityDuty; }

    public double getAdditionalCharges() { return additionalCharges; }
    public void setAdditionalCharges(double additionalCharges) { this.additionalCharges = additionalCharges; }

    public double getSubsidyDiscount() { return subsidyDiscount; }
    public void setSubsidyDiscount(double subsidyDiscount) { this.subsidyDiscount = subsidyDiscount; }

    public double getPreviousOutstanding() { return previousOutstanding; }
    public void setPreviousOutstanding(double previousOutstanding) { this.previousOutstanding = previousOutstanding; }

    public double getTotalPayable() { return totalPayable; }
    public void setTotalPayable(double totalPayable) { this.totalPayable = totalPayable; }

    public double getPaidAmount() { return paidAmount; }
    public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }

    public double getRemainingBalance() { return Math.max(0.0, totalPayable - paidAmount); }

    public BillStatus getStatus() { return status; }
    public void setStatus(BillStatus status) { this.status = status; }

    public LocalDate getBillDate() { return billDate; }
    public void setBillDate(LocalDate billDate) { this.billDate = billDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public String getBillingMonth() { return billingMonth; }
    public void setBillingMonth(String billingMonth) { this.billingMonth = billingMonth; }

    public String getSlabBreakdownSerialized() { return slabBreakdownSerialized; }
    public void setSlabBreakdownSerialized(String slabBreakdownSerialized) { this.slabBreakdownSerialized = slabBreakdownSerialized; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public List<BillSlabItem> getSlabItems() { return slabItems; }
    public void setSlabItems(List<BillSlabItem> slabItems) { this.slabItems = slabItems != null ? slabItems : new ArrayList<>(); }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public SyncStatus getSyncStatus() { return syncStatus; }
    public void setSyncStatus(SyncStatus syncStatus) { this.syncStatus = syncStatus; }
}
