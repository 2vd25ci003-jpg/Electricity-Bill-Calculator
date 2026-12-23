package com.student.electricity.backend.database;

import com.student.electricity.shared.models.ConnectionType;
import jakarta.persistence.*;

@Entity
@Table(name = "tariffs")
public class TariffEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "connection_type", nullable = false, unique = true, length = 20)
    private ConnectionType connectionType;

    @Column(name = "slab1_limit", nullable = false)
    private int slab1Limit;

    @Column(name = "slab1_rate", nullable = false)
    private double slab1Rate;

    @Column(name = "slab2_limit", nullable = false)
    private int slab2Limit;

    @Column(name = "slab2_rate", nullable = false)
    private double slab2Rate;

    @Column(name = "slab3_limit", nullable = false)
    private int slab3Limit;

    @Column(name = "slab3_rate", nullable = false)
    private double slab3Rate;

    @Column(name = "slab4_rate", nullable = false)
    private double slab4Rate;

    @Column(name = "fixed_charge", nullable = false)
    private double fixedCharge;

    @Column(name = "duty_percent", nullable = false)
    private double dutyPercent;

    @Column(name = "default_additional_charge", nullable = false)
    private double defaultAdditionalCharge;

    @Column(name = "subsidy_percent", nullable = false)
    private double subsidyPercent;

    @Column(name = "updated_at", nullable = false)
    private long updatedAt = System.currentTimeMillis();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ConnectionType getConnectionType() { return connectionType; }
    public void setConnectionType(ConnectionType connectionType) { this.connectionType = connectionType; }
    public int getSlab1Limit() { return slab1Limit; }
    public void setSlab1Limit(int slab1Limit) { this.slab1Limit = slab1Limit; }
    public double getSlab1Rate() { return slab1Rate; }
    public void setSlab1Rate(double slab1Rate) { this.slab1Rate = slab1Rate; }
    public int getSlab2Limit() { return slab2Limit; }
    public void setSlab2Limit(int slab2Limit) { this.slab2Limit = slab2Limit; }
    public double getSlab2Rate() { return slab2Rate; }
    public void setSlab2Rate(double slab2Rate) { this.slab2Rate = slab2Rate; }
    public int getSlab3Limit() { return slab3Limit; }
    public void setSlab3Limit(int slab3Limit) { this.slab3Limit = slab3Limit; }
    public double getSlab3Rate() { return slab3Rate; }
    public void setSlab3Rate(double slab3Rate) { this.slab3Rate = slab3Rate; }
    public double getSlab4Rate() { return slab4Rate; }
    public void setSlab4Rate(double slab4Rate) { this.slab4Rate = slab4Rate; }
    public double getFixedCharge() { return fixedCharge; }
    public void setFixedCharge(double fixedCharge) { this.fixedCharge = fixedCharge; }
    public double getDutyPercent() { return dutyPercent; }
    public void setDutyPercent(double dutyPercent) { this.dutyPercent = dutyPercent; }
    public double getDefaultAdditionalCharge() { return defaultAdditionalCharge; }
    public void setDefaultAdditionalCharge(double defaultAdditionalCharge) { this.defaultAdditionalCharge = defaultAdditionalCharge; }
    public double getSubsidyPercent() { return subsidyPercent; }
    public void setSubsidyPercent(double subsidyPercent) { this.subsidyPercent = subsidyPercent; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
