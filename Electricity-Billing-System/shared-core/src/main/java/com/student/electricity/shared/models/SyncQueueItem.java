package com.student.electricity.shared.models;

public class SyncQueueItem {
    private Long id;
    private String entityType; // CUSTOMER, METER_READING, BILL, PAYMENT
    private Long localEntityId;
    private String operation; // CREATE, UPDATE
    private String payloadJson;
    private long clientUpdatedAt;
    private int retryCount;
    private String status; // PENDING, FAILED, CONFLICT

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public Long getLocalEntityId() { return localEntityId; }
    public void setLocalEntityId(Long localEntityId) { this.localEntityId = localEntityId; }

    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }

    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }

    public long getClientUpdatedAt() { return clientUpdatedAt; }
    public void setClientUpdatedAt(long clientUpdatedAt) { this.clientUpdatedAt = clientUpdatedAt; }

    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
