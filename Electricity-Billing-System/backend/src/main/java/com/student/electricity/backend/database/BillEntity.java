package com.student.electricity.backend.database;

import com.student.electricity.shared.models.BillStatus;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bills")
public class BillEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bill_number", nullable = false, unique = true, length = 40)
    private String billNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "meter_reading_id")
    private Long meterReadingId;

    @Column(name = "previous_reading", nullable = false)
    private int previousReading;

    @Column(name = "current_reading", nullable = false)
    private int currentReading;

    @Column(name = "units_consumed", nullable = false)
    private int unitsConsumed;

    @Column(name = "energy_charge", nullable = false)
    private double energyCharge;

    @Column(name = "fixed_charge", nullable = false)
    private double fixedCharge;

    @Column(name = "electricity_duty", nullable = false)
    private double electricityDuty;

    @Column(name = "additional_charges", nullable = false)
    private double additionalCharges;

    @Column(name = "subsidy_discount", nullable = false)
    private double subsidyDiscount;

    @Column(name = "previous_outstanding", nullable = false)
    private double previousOutstanding;

    @Column(name = "total_payable", nullable = false)
    private double totalPayable;

    @Column(name = "paid_amount", nullable = false)
    private double paidAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillStatus status = BillStatus.UNPAID;

    @Column(name = "bill_date", nullable = false)
    private LocalDate billDate = LocalDate.now();

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate = LocalDate.now().plusDays(15);

    @Column(name = "billing_month", nullable = false, length = 7)
    private String billingMonth;

    @Column(name = "slab_breakdown_serialized", columnDefinition = "TEXT")
    private String slabBreakdownSerialized;

    private String remarks;

    @Column(name = "updated_at", nullable = false)
    private long updatedAt = System.currentTimeMillis();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBillNumber() { return billNumber; }
    public void setBillNumber(String billNumber) { this.billNumber = billNumber; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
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
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
